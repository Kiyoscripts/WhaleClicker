package com.lcs.tapper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import com.lcs.tapper.inject.ShellGuard;
import com.lcs.tapper.inject.ShizukuShell;
import z.AbstractC0000a;
import z.DialogInterfaceOnClickListenerC0007h;
import z.DialogInterfaceOnClickListenerC0009j;
import z.InterfaceC0010k;
import z.RunnableC0002c;
import z.RunnableC0003d;
import z.ViewOnClickListenerC0006g;
import z.ViewOnClickListenerC0008i;

/* JADX INFO: loaded from: classes.dex */
public class MainActivity extends Activity {
    public static final int ACCENT = -15047937;
    public static final int BG = -854793;
    public static final int CARD = -1;
    public static final int GREEN = 0xFF0A7D4A; // #0A7D4A (WCAG AA 5.2:1 with white)
    public static final int SUB = 0xFF5F6672;   // #5F6672 (WCAG AA 5.7:1 on white)
    public static final int TXT = -15658216;
    public static boolean sAutoApplied = false;
    public Button batteryBtn;
    public Button openBtn;
    public SharedPreferences sp;
    public TextView statusIcon;
    public TextView statusSub;
    public TextView statusTitle;
    public android.widget.ImageView statusIconImg;
    public TextView pillOverlay;
    public TextView pillShizuku;
    public TextView pillBattery;
    public TextView pillWatchdog;
    public int runMode = 0;
    public long lastRevive = 0;
    /* [INTEGRATION] injection-mode UI + one-time Shizuku permission request state. */
    public Button injectBtn;
    public static boolean sShizukuReqDone = false;
    public static final int SHIZUKU_REQ = 0x5A17;
    /* [WAVE5] B14: single main-looper handler whose callbacks can be cancelled in onPause/onDestroy. */
    public final Handler ui = new Handler(Looper.getMainLooper());
    /* [WAVE5] Shizuku watchdog toggle button. */
    public Button watchdogBtn;
    /* [UX-V2] JSON backup/restore via Storage Access Framework (no storage permission needed). */
    public static final int REQ_EXPORT_JSON = 0x5A21;
    public static final int REQ_IMPORT_JSON = 0x5A22;

    /** Card exposing JSON Export, JSON Import, and Quick Copy backup actions. */
    public LinearLayout backupCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        ThemePalette tp = ThemePalette.of(this);
        card.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        card.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.topMargin = dp(12.0f);
        card.setLayoutParams(cardLp);

        card.addView(tv("Profiles backup (JSON)", 15.0f, tp.txt, true));
        TextView desc = tv("SAF export/import + clipboard copy & share (schema v1)", 12.0f, tp.sub, false);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(-1, -2);
        descLp.topMargin = dp(3.0f);
        card.addView(desc, descLp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = dp(12.0f);
        card.addView(row, rowLp);

        Button exportBtn = new Button(this);
        exportBtn.setText("Export");
        exportBtn.setAllCaps(false);
        exportBtn.setTextSize(13.0f);
        exportBtn.setTextColor(0xFFFFFFFF);
        exportBtn.setTypeface(Typeface.DEFAULT_BOLD);
        exportBtn.setBackground(round(tp.accent, 14.0f));
        exportBtn.setOnClickListener(v -> startExportJson());
        LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        eLp.rightMargin = dp(8.0f);
        row.addView(exportBtn, eLp);

        Button importBtn = new Button(this);
        importBtn.setText("Import");
        importBtn.setAllCaps(false);
        importBtn.setTextSize(13.0f);
        importBtn.setTextColor(tp.accent);
        importBtn.setTypeface(Typeface.DEFAULT_BOLD);
        importBtn.setBackground(round(tp.accentSoft, 14.0f));
        importBtn.setOnClickListener(v -> startImportJson());
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        iLp.rightMargin = dp(8.0f);
        row.addView(importBtn, iLp);

        Button copyBtn = new Button(this);
        copyBtn.setText("Copy");
        copyBtn.setAllCaps(false);
        copyBtn.setTextSize(13.0f);
        copyBtn.setTextColor(tp.txt);
        copyBtn.setTypeface(Typeface.DEFAULT_BOLD);
        copyBtn.setBackground(round(tp.chip, 14.0f));
        copyBtn.setOnClickListener(v -> copyJsonToClipboard());
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, dp(46.0f), 0.78f);
        cLp.rightMargin = dp(8.0f);
        row.addView(copyBtn, cLp);

        Button shareBtn = new Button(this);
        shareBtn.setText("Share");
        shareBtn.setAllCaps(false);
        shareBtn.setTextSize(13.0f);
        shareBtn.setTextColor(tp.txt);
        shareBtn.setTypeface(Typeface.DEFAULT_BOLD);
        shareBtn.setBackground(round(tp.chip, 14.0f));
        shareBtn.setOnClickListener(v -> shareJsonBackup());
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(46.0f), 0.82f);
        row.addView(shareBtn, sLp);

        return card;
    }

    private void shareJsonBackup() {
        try {
            String json = ProfileJsonCodec.exportAll(this);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/json");
            send.putExtra(Intent.EXTRA_SUBJECT, "Whale Clicker Backup");
            send.putExtra(Intent.EXTRA_TEXT, json);
            startActivity(Intent.createChooser(send, "Share backup JSON"));
        } catch (Throwable t) {
            Toast.makeText(this, "Share failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** [V2] Unified Appearance & Power-User Features card. */
    public LinearLayout featuresCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        ThemePalette tp = ThemePalette.of(this);
        card.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        card.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12.0f);
        card.setLayoutParams(lp);

        card.addView(tv("Sidebar, Humanizer & Diagnostics", 15.0f, tp.txt, true));
        TextView stats = tv(com.lcs.tapper.inject.LatencyTracker.summary(), 12.0f, tp.sub, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(4.0f);
        card.addView(stats, slp);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r1lp = new LinearLayout.LayoutParams(-1, -2);
        r1lp.topMargin = dp(12.0f);
        card.addView(row1, r1lp);

        Button themeBtn = new Button(this);
        themeBtn.setAllCaps(false);
        themeBtn.setTextSize(13.0f);
        themeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        themeBtn.setTextColor(tp.txt);
        themeBtn.setBackground(round(tp.chip, 14.0f));
        updateThemeBtnLabel(themeBtn);
        themeBtn.setOnClickListener(v -> {
            SharedPreferences p = getSharedPreferences("tap", MODE_PRIVATE);
            int next = (p.getInt(ThemePalette.PREF_THEME, 0) + 1) % 3;
            p.edit().putInt(ThemePalette.PREF_THEME, next).apply();
            updateThemeBtnLabel(themeBtn);
            recreate();
        });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        tlp.rightMargin = dp(8.0f);
        row1.addView(themeBtn, tlp);

        Button presetBtn = new Button(this);
        presetBtn.setAllCaps(false);
        presetBtn.setTextSize(13.0f);
        presetBtn.setTypeface(Typeface.DEFAULT_BOLD);
        presetBtn.setTextColor(tp.accent);
        presetBtn.setBackground(round(tp.accentSoft, 14.0f));
        updatePresetBtnLabel(presetBtn);
        presetBtn.setOnClickListener(v -> {
            SharedPreferences p = getSharedPreferences("tap", MODE_PRIVATE);
            com.lcs.tapper.human.HumanizerPreset cur =
                    com.lcs.tapper.human.HumanizerPreset.fromId(p.getInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, 2));
            com.lcs.tapper.human.HumanizerPreset next = cur.next();
            p.edit().putInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, next.id).apply();
            updatePresetBtnLabel(presetBtn);
        });
        row1.addView(presetBtn, new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(-1, -2);
        r2lp.topMargin = dp(8.0f);
        card.addView(row2, r2lp);

        Button timerBtn = new Button(this);
        timerBtn.setAllCaps(false);
        timerBtn.setTextSize(13.0f);
        timerBtn.setTypeface(Typeface.DEFAULT_BOLD);
        timerBtn.setTextColor(tp.txt);
        timerBtn.setBackground(round(tp.chip, 14.0f));
        updateTimerBtnLabel(timerBtn);
        timerBtn.setOnClickListener(v -> {
            SharedPreferences p = getSharedPreferences("tap", MODE_PRIVATE);
            int cur = p.getInt(AutoStopController.PREF_MINUTES, 0);
            int idx = 0;
            for (int k = 0; k < AutoStopController.MINUTE_PRESETS.length; k++) {
                if (AutoStopController.MINUTE_PRESETS[k] == cur) {
                    idx = k;
                    break;
                }
            }
            int next = AutoStopController.MINUTE_PRESETS[(idx + 1) % AutoStopController.MINUTE_PRESETS.length];
            p.edit().putInt(AutoStopController.PREF_MINUTES, next).apply();
            updateTimerBtnLabel(timerBtn);
        });
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        aLp.rightMargin = dp(8.0f);
        row2.addView(timerBtn, aLp);

        Button hapticBtn = new Button(this);
        hapticBtn.setAllCaps(false);
        hapticBtn.setTextSize(13.0f);
        hapticBtn.setTypeface(Typeface.DEFAULT_BOLD);
        hapticBtn.setTextColor(tp.txt);
        hapticBtn.setBackground(round(tp.chip, 14.0f));
        updateHapticBtnLabel(hapticBtn);
        hapticBtn.setOnClickListener(v -> {
            SharedPreferences p = getSharedPreferences("tap", MODE_PRIVATE);
            boolean next = !p.getBoolean(HapticHelper.PREF_ENABLED, true);
            p.edit().putBoolean(HapticHelper.PREF_ENABLED, next).apply();
            updateHapticBtnLabel(hapticBtn);
            if (next) HapticHelper.tick(hapticBtn);
        });
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        hLp.rightMargin = dp(8.0f);
        row2.addView(hapticBtn, hLp);

        Button logBtn = new Button(this);
        logBtn.setText("Logs");
        logBtn.setAllCaps(false);
        logBtn.setTextSize(13.0f);
        logBtn.setTypeface(Typeface.DEFAULT_BOLD);
        logBtn.setTextColor(tp.txt);
        logBtn.setBackground(round(tp.chip, 14.0f));
        logBtn.setOnClickListener(v -> CrashLogStore.share(this));
        row2.addView(logBtn, new LinearLayout.LayoutParams(0, dp(46.0f), 0.7f));

        // [V9] Row 3: Schedule Start, Per-App Auto-Hide, Macro Script JSON Import
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r3lp = new LinearLayout.LayoutParams(-1, -2);
        r3lp.topMargin = dp(8.0f);
        card.addView(row3, r3lp);

        Button schedBtn = new Button(this);
        schedBtn.setText("Start in 1m");
        schedBtn.setAllCaps(false);
        schedBtn.setTextSize(12.5f);
        schedBtn.setTypeface(Typeface.DEFAULT_BOLD);
        schedBtn.setTextColor(tp.txt);
        schedBtn.setBackground(round(tp.chip, 14.0f));
        schedBtn.setOnClickListener(v -> {
            MacroScheduler.scheduleStartAfter(this, 60_000L);
            Toast.makeText(this, "Scheduled clicker start in 1 minute", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        scLp.rightMargin = dp(8.0f);
        row3.addView(schedBtn, scLp);

        Button autoHideBtn = new Button(this);
        autoHideBtn.setAllCaps(false);
        autoHideBtn.setTextSize(12.5f);
        autoHideBtn.setTypeface(Typeface.DEFAULT_BOLD);
        autoHideBtn.setTextColor(tp.txt);
        autoHideBtn.setBackground(round(tp.chip, 14.0f));
        autoHideBtn.setText(AppProfileRouter.isAutoHideEnabled(this) ? "Auto-hide: On" : "Auto-hide: Off");
        autoHideBtn.setOnClickListener(v -> {
            boolean next = !AppProfileRouter.isAutoHideEnabled(this);
            AppProfileRouter.setAutoHideEnabled(this, next);
            autoHideBtn.setText(next ? "Auto-hide: On" : "Auto-hide: Off");
        });
        LinearLayout.LayoutParams ahLp = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        ahLp.rightMargin = dp(8.0f);
        row3.addView(autoHideBtn, ahLp);

        Button scriptBtn = new Button(this);
        scriptBtn.setText("Script");
        scriptBtn.setAllCaps(false);
        scriptBtn.setTextSize(12.5f);
        scriptBtn.setTypeface(Typeface.DEFAULT_BOLD);
        scriptBtn.setTextColor(tp.accent);
        scriptBtn.setBackground(round(tp.accentSoft, 14.0f));
        scriptBtn.setOnClickListener(v -> importMacroScriptFromClipboard());
        row3.addView(scriptBtn, new LinearLayout.LayoutParams(0, dp(46.0f), 0.72f));

        return card;
    }

    private void importMacroScriptFromClipboard() {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip().getItemCount() == 0) {
                Toast.makeText(this, "Copy a Macro Script JSON to clipboard first", Toast.LENGTH_SHORT).show();
                return;
            }
            CharSequence cs = cm.getPrimaryClip().getItemAt(0).getText();
            if (cs == null) {
                Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show();
                return;
            }
            java.util.List<MacroScriptCodec.Step> steps = MacroScriptCodec.parse(cs.toString());
            String blob = MacroScriptCodec.toProfileBlob(steps);
            if (blob.isEmpty()) {
                Toast.makeText(this, "No runnable tap/swipe/long_press steps found", Toast.LENGTH_SHORT).show();
                return;
            }
            SharedPreferences sp = getSharedPreferences("tap", MODE_PRIVATE);
            String names = sp.getString("prof_names", "");
            if (!names.contains("Script|")) {
                names = names + "Script|";
            }
            sp.edit().putString("prof_Script", blob).putString("prof_names", names).apply();
            Toast.makeText(this, "Imported " + steps.size() + " step(s) as profile 'Script'", Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Script import failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateThemeBtnLabel(Button b) {
        int t = getSharedPreferences("tap", MODE_PRIVATE).getInt(ThemePalette.PREF_THEME, 0);
        b.setText(t == 2 ? "Theme: Dark" : t == 1 ? "Theme: Light" : "Theme: Auto");
    }

    private void updatePresetBtnLabel(Button b) {
        com.lcs.tapper.human.HumanizerPreset p =
                com.lcs.tapper.human.HumanizerPreset.fromId(getSharedPreferences("tap", MODE_PRIVATE).getInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, 2));
        b.setText(p.label);
    }

    private void updateTimerBtnLabel(Button b) {
        int m = getSharedPreferences("tap", MODE_PRIVATE).getInt(AutoStopController.PREF_MINUTES, 0);
        b.setText(m > 0 ? "Auto-stop: " + m + "m" : "Auto-stop: Off");
    }

    private void updateHapticBtnLabel(Button b) {
        boolean on = getSharedPreferences("tap", MODE_PRIVATE).getBoolean(HapticHelper.PREF_ENABLED, true);
        b.setText(on ? "Haptics: On" : "Haptics: Off");
    }

    private void startExportJson() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "whale-clicker-backup.json");
            startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot open file saver: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void startImportJson() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain"});
            startActivityForResult(intent, REQ_IMPORT_JSON);
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot open file picker: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void copyJsonToClipboard() {
        try {
            String json = ProfileJsonCodec.exportAll(this);
            android.content.ClipboardManager cm =
                    (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Whale Clicker Backup", json));
                Toast.makeText(this, "Backup JSON copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Export failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_JSON) {
            try (java.io.OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) {
                    throw new java.io.IOException("Output stream unavailable");
                }
                String json = ProfileJsonCodec.exportAll(this);
                os.write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                os.flush();
                Toast.makeText(this, "Backup exported successfully", Toast.LENGTH_SHORT).show();
            } catch (Throwable t) {
                Toast.makeText(this, "Export failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_IMPORT_JSON) {
            try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    throw new java.io.IOException("Input stream unavailable");
                }
                java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int n;
                while ((n = is.read(chunk)) != -1) {
                    buf.write(chunk, 0, n);
                }
                String json = new String(buf.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
                int count = ProfileJsonCodec.importAll(this, json);
                Toast.makeText(this, count > 0
                        ? "Imported " + count + " profile(s) / combo(s)"
                        : "No valid profiles found in file", Toast.LENGTH_LONG).show();
            } catch (Throwable t) {
                Toast.makeText(this, "Import failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    public void applyHighRefresh(Window window) {
        try {
            float refreshRate = 0.0f;
            for (Display.Mode mode : window.getWindowManager().getDefaultDisplay().getSupportedModes()) {
                if (mode.getRefreshRate() > refreshRate) {
                    refreshRate = mode.getRefreshRate();
                }
            }
            if (refreshRate <= 0.0f) {
                refreshRate = 120.0f;
            }
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.preferredRefreshRate = refreshRate;
            window.setAttributes(attributes);
        } catch (Throwable unused) {
        }
    }

    public void askNumber(String str, int i, int i2, int i3, InterfaceC0010k interfaceC0010k) {
        EditText editText = new EditText(this);
        editText.setInputType(2);
        editText.setText(String.valueOf(i));
        editText.setSelection(editText.getText().length());
        editText.setPadding(dp(20.0f), dp(12.0f), dp(20.0f), dp(12.0f));
        new AlertDialog.Builder(this).setTitle(str).setView(editText).setPositiveButton("OK", new DialogInterfaceOnClickListenerC0007h(editText, i2, i3)).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    public void autoApplyOnLaunch() {
        if (sAutoApplied) {
            return;
        }
        sAutoApplied = true;
        // [WAVE4] was: RunnableC0002c(this,2) → hasRoot() → su-based auto-enable of accessibility.
        // Now: if Shizuku is ready, bring up the no-accessibility overlay host.
        ensureFloatService();
    }

    public LinearLayout contactRow() {
        ThemePalette tp = ThemePalette.of(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(18.0f);
        layoutParams.bottomMargin = dp(8.0f);
        linearLayout.setLayoutParams(layoutParams);
        TextView textViewTv = tv("Contact", 13.0f, tp.accent, true);
        textViewTv.setGravity(17);
        textViewTv.setPadding(dp(14.0f), dp(8.0f), dp(14.0f), dp(8.0f));
        textViewTv.setOnClickListener(new ViewOnClickListenerC0006g(this, 4));
        linearLayout.addView(textViewTv);
        TextView textViewTv2 = tv("If bug or want a new feature, tap above to contact me", 11.0f, tp.sub, false);
        textViewTv2.setGravity(17);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(2.0f);
        linearLayout.addView(textViewTv2, layoutParams2);
        return linearLayout;
    }

    public LinearLayout defaultParamCard() {
        ThemePalette tp = ThemePalette.of(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        linearLayout.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(12.0f);
        linearLayout.setLayoutParams(layoutParams);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.addView(tv("Advanced", 16.0f, TXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textViewTv = tv("▾", 16.0f, SUB, false);
        linearLayout2.addView(textViewTv);
        linearLayout.addView(linearLayout2);
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(1);
        linearLayout3.setVisibility(8);
        TextView textViewTv2 = tv("Settings", 15.0f, TXT, true);
        textViewTv2.setGravity(17);
        textViewTv2.setBackground(round(BG, 20.0f));
        textViewTv2.setPadding(0, dp(14.0f), 0, dp(14.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(CARD, -2);
        layoutParams2.topMargin = dp(12.0f);
        linearLayout3.addView(textViewTv2, layoutParams2);
        textViewTv2.setOnClickListener(new ViewOnClickListenerC0006g(this, 3));
        linearLayout.addView(linearLayout3);
        linearLayout2.setOnClickListener(new ViewOnClickListenerC0008i(this, linearLayout3, textViewTv, 0));
        return linearLayout;
    }

    /* [WAVE4] su-based accessibility toggling removed (Shizuku-only, no root). */
    public void disableA11yWithRoot() {
        // no-op
    }

    public int dp(float f) {
        return (int) ((f * getResources().getDisplayMetrics().density) + 0.5f);
    }

    /* [WAVE4] su-based a11y enable removed (Shizuku-only, no root). */
    public void enableA11yWithRoot() {
        // no-op
    }

    public void ensureAccessibilityWithRoot() {
        // [WAVE4] no-op: root is gone. Users enable the accessibility service from system settings,
        // or (preferred) run Shizuku mode with no accessibility service at all.
    }

    public EditText field(LinearLayout linearLayout, String str, int i) {
        View viewTv = tv(str, 12.0f, SUB, false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(CARD, -2);
        layoutParams.topMargin = dp(10.0f);
        linearLayout.addView(viewTv, layoutParams);
        EditText editText = new EditText(this);
        editText.setInputType(2);
        editText.setText(String.valueOf(i));
        editText.setTextSize(16.0f);
        editText.setSingleLine(true);
        editText.setPadding(dp(14.0f), dp(10.0f), dp(14.0f), dp(10.0f));
        editText.setBackground(round(BG, 14.0f));
        linearLayout.addView(editText, new LinearLayout.LayoutParams(CARD, -2));
        return editText;
    }

    /* [WAVE4] Root probe HARD-DISABLED: this build is Shizuku-only and must never run `su`.
       Kept returning false so the legacy z/* callers still compile. */
    public boolean hasRoot() {
        return false;
    }

    public boolean ignoringBattery() {
        try {
            PowerManager powerManager = (PowerManager) getSystemService("power");
            return powerManager != null && powerManager.isIgnoringBatteryOptimizations(getPackageName());
        } catch (Throwable unused) {
            return false;
        }
    }

    public android.graphics.drawable.GradientDrawable roundStroke(int fill, float r, int stroke) {
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(r));
        gd.setStroke(dp(1.0f), stroke);
        return gd;
    }

    private TextView makeCheckPill(String label) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(11.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(17);
        t.setPadding(dp(10.0f), dp(8.0f), dp(10.0f), dp(8.0f));
        return t;
    }

    private void styleCheckPill(TextView pill, String name, boolean ok, ThemePalette tp) {
        if (pill == null) {
            return;
        }
        pill.setText(name + "  ·  " + (ok ? "OK" : "OFF"));
        pill.setTextColor(ok ? tp.green : tp.red);
        pill.setBackground(round(ok ? tp.greenSoft : tp.redSoft, 10.0f));
    }

    public boolean isServiceOn() {
        try {
            ComponentName componentName = new ComponentName(this, (Class<?>) TapService.class);
            String string = Settings.Secure.getString(getContentResolver(), "enabled_accessibility_services");
            if (TextUtils.isEmpty(string)) {
                return false;
            }
            String strFlattenToString = componentName.flattenToString();
            for (String str : string.split(":")) {
                if (str.equalsIgnoreCase(strFlattenToString)) {
                    return true;
                }
            }
            return string.toLowerCase().contains("com.lcs.tapper/");
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* [WAVE5] stays public: z/ViewOnClickListenerC0006g calls openBatterySettings(). */
    public void openBatterySettings() {
        // [WAVE5] Request the exemption only when it is NOT already held, then fall back through the
        // optimisation-settings list to app details. Never regress an already-granted exemption.
        try {
            if (!ignoringBattery()) {
                try {
                    Intent request = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    request.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(request);
                    return;
                } catch (Throwable ignored) {
                }
            }
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                return;
            } catch (Throwable ignored) {
            }
            Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            details.setData(Uri.parse("package:" + getPackageName()));
            startActivity(details);
        } catch (Throwable unused) {
            Toast.makeText(this, "Set the battery policy to 'Unrestricted' in system settings", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openParamDialog() {
        SharedPreferences sharedPreferences = getSharedPreferences("tap", 0);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(20.0f), dp(8.0f), dp(20.0f), dp(8.0f));
        new AlertDialog.Builder(this).setTitle("Settings").setView(linearLayout).setPositiveButton("Save", new DialogInterfaceOnClickListenerC0009j(this, field(linearLayout, "Speed ms(20–20000)", sharedPreferences.getInt("defSpeed", 50)), field(linearLayout, "Count(0 = run forever)", sharedPreferences.getInt("defTimes", 0)), field(linearLayout, "Touch ms(1–2000)", sharedPreferences.getInt("defTouch", 10)), field(linearLayout, "Random deviation px(0-200)", sharedPreferences.getInt("defJitter", 3)), sharedPreferences)).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    public TextView paramBtn(String str) {
        TextView textViewTv = tv(str, 14.0f, TXT, true);
        textViewTv.setGravity(17);
        textViewTv.setBackground(round(BG, 20.0f));
        textViewTv.setPadding(0, dp(10.0f), 0, dp(10.0f));
        return textViewTv;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int parseInt(EditText editText, int i, int i2, int i3) {
        try {
            return Math.max(i2, Math.min(i3, Integer.parseInt(editText.getText().toString().trim())));
        } catch (Throwable unused) {
            return i;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pollServiceAlive(int i) {
        if (i <= 0) {
            return;
        }
        refresh();
        if (TapService.isConnected()) {
            return;
        }
        // [WAVE5] B14: post on the cancellable main handler (removed in onPause/onDestroy).
        this.ui.postDelayed(new RunnableC0003d(this, i), 350L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* [WAVE5] stays public: z/RunnableC0002c calls mainActivity.refresh(). */
    public void refresh() {
        Button button;
        String str;
        // [WAVE5] B14: a queued poll/animation callback can fire after the activity is finished —
        // never dereference null status views.
        if (this.statusIcon == null || this.statusTitle == null || this.statusSub == null
                || this.openBtn == null) {
            return;
        }
        ThemePalette tp = ThemePalette.of(this);
        boolean zIsConnected = TapService.isConnected();
        boolean zIsServiceOn = isServiceOn();
        boolean zIsRunning = RootFloatService.isRunning();
        boolean zShizuku = shizukuReady();
        boolean zOverlay = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this);
        boolean zBattery = ignoringBattery();
        boolean zWatchdog = watchdogEnabled();
        int mode = getSharedPreferences("tap", 0).getInt("injectMode", 0);

        styleCheckPill(this.pillOverlay, "Overlay", zOverlay, tp);
        styleCheckPill(this.pillShizuku, "Shizuku", zShizuku, tp);
        styleCheckPill(this.pillBattery, "Battery", zBattery, tp);
        styleCheckPill(this.pillWatchdog, "Watchdog", zWatchdog, tp);

        if (this.batteryBtn != null) {
            this.batteryBtn.setText(zBattery ? "Battery unrestricted · OK" : "Allow background running");
            this.batteryBtn.setTextColor(zBattery ? tp.green : tp.amber);
            this.batteryBtn.setBackground(round(zBattery ? tp.greenSoft : tp.chip, 14.0f));
        }
        if (zIsRunning) {
            this.statusIcon.setBackground(round(tp.green, 14.0f));
            this.statusIcon.setText("");
            if (this.statusIconImg != null) {
                this.statusIconImg.setImageDrawable(ThemePalette.tintedIcon(this, R.drawable.ic_check, 0xFFFFFFFF));
            }
            this.statusTitle.setText("Ready on Shizuku");
            this.statusTitle.setTextColor(tp.txt);
            this.statusSub.setText("Persistent shell active · edge sidebar ready");
            this.openBtn.setText("Running · Back to background");
            this.openBtn.setBackground(round(tp.accentSoft, 14.0f));
            this.openBtn.setTextColor(tp.accent);
            return;
        }
        if (zIsConnected) {
            this.statusIcon.setBackground(round(tp.green, 14.0f));
            this.statusIcon.setText("");
            if (this.statusIconImg != null) {
                this.statusIconImg.setImageDrawable(ThemePalette.tintedIcon(this, R.drawable.ic_check, 0xFFFFFFFF));
            }
            this.statusTitle.setText("Ready (Accessibility)");
            this.statusTitle.setTextColor(tp.txt);
            this.statusSub.setText("Edge sidebar is active on screen");
            this.openBtn.setText("Enabled · Modify settings");
            this.openBtn.setBackground(round(tp.accentSoft, 14.0f));
            this.openBtn.setTextColor(tp.accent);
            return;
        }
        if (zShizuku && mode != 3) {
            this.statusIcon.setBackground(round(tp.green, 14.0f));
            this.statusIcon.setText("");
            if (this.statusIconImg != null) {
                this.statusIconImg.setImageDrawable(ThemePalette.tintedIcon(this, R.drawable.ic_play, 0xFFFFFFFF));
            }
            this.statusTitle.setText("Shizuku Ready");
            this.statusTitle.setTextColor(tp.txt);
            this.statusSub.setText("No root · tap below to launch edge sidebar");
            button = this.openBtn;
            str = "Launch Floating Bar";
        } else if (zIsServiceOn) {
            this.statusIcon.setBackground(round(tp.amber, 14.0f));
            this.statusIcon.setText("…");
            if (this.statusIconImg != null) {
                this.statusIconImg.setImageDrawable(null);
            }
            this.statusTitle.setText("Connecting");
            this.statusTitle.setTextColor(tp.txt);
            this.statusSub.setText("Enabled, connecting (usually 1–3 s)");
            button = this.openBtn;
            str = "View accessibility settings";
        } else {
            this.statusIcon.setBackground(round(tp.red, 14.0f));
            this.statusIcon.setText("!");
            if (this.statusIconImg != null) {
                this.statusIconImg.setImageDrawable(null);
            }
            this.statusTitle.setText("Setup needed");
            this.statusTitle.setTextColor(tp.txt);
            this.statusSub.setText("Start Shizuku & grant permission, or enable Accessibility");
            button = this.openBtn;
            str = "Setup / Open settings";
        }
        button.setText(str);
        this.openBtn.setBackground(round(tp.accent, 14.0f));
        this.openBtn.setTextColor(0xFFFFFFFF);
    }

    public void reviveIfDead() {
        // [WAVE10] do not auto-revive while the user has explicitly closed the app.
        if (ShellGuard.isUserClosed(this)) {
            return;
        }
        if (TapService.isConnected() || isServiceOn() || RootFloatService.isRunning() || sAutoApplied) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastRevive < 8000) {
            return;
        }
        this.lastRevive = jCurrentTimeMillis;
        // [WAVE4] was: RunnableC0002c(this,1) → hasRoot() → su-based a11y revive. Root is gone:
        // revive by (re)starting the Shizuku overlay host when Shizuku is ready.
        ensureFloatService();
    }

    public GradientDrawable round(int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(f));
        return gradientDrawable;
    }

    public LinearLayout section(String str, String str2) {
        return section(str, str2, TXT, SUB);
    }

    public LinearLayout section(String str, String str2, int i, int i2) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(round(CARD, 26.0f));
        linearLayout.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(18.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(CARD, -2);
        layoutParams.topMargin = dp(14.0f);
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.addView(tv(str, 16.0f, i, true));
        TextView textViewTv = tv(str2, 14.0f, i2, false);
        textViewTv.setLineSpacing(dp(5.0f), 1.0f);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.topMargin = dp(10.0f);
        linearLayout.addView(textViewTv, layoutParams2);
        return linearLayout;
    }

    public void startRootService() {
        try {
            Intent intent = new Intent(this, (Class<?>) RootFloatService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopRootService() {
        try {
            stopService(new Intent(this, (Class<?>) RootFloatService.class));
        } catch (Throwable unused) {
        }
    }

    /* ============ [WAVE4] Shizuku-first, no-root orchestration ============ */

    /** True when Shizuku (adb backend, uid 2000) is installed, running and authorised. */
    public boolean shizukuReady() {
        try {
            return ShizukuShell.check(this).ready;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Starts the no-accessibility overlay host ({@link RootFloatService}) when Shizuku is ready.
     * Skips when the user has explicitly chosen the accessibility backend (mode 3) — that host is
     * {@link TapService}. The legacy root value (mode 2) is migrated to Shizuku so an old pref can
     * never strand the user on the removed {@code su} backend.
     */
    public void ensureFloatService() {
        // [WAVE10] never (re)start the overlay host while the user has explicitly closed the app;
        // the flag is cleared on an explicit launch, so opening the app normally still works.
        if (ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "MainActivity.ensureFloatService: skip - userClosed");
            return;
        }
        if (RootFloatService.isRunning()) {
            return;
        }
        if (!shizukuReady()) {
            return;
        }
        int mode = getSharedPreferences("tap", 0).getInt("injectMode", 0);
        if (mode == 3) {
            return; // accessibility host (TapService), not this one
        }
        if (mode == 2) {
            mode = 1;
            getSharedPreferences("tap", 0).edit().putInt("injectMode", 1).apply();
        }
        startRootService();
    }

    /** Main button: Shizuku ready → start/foreground the overlay; else guide to Shizuku perms / a11y. */
    public void onMainAction() {
        boolean shizuku = shizukuReady();
        int mode = getSharedPreferences("tap", 0).getInt("injectMode", 0);
        if (shizuku && mode != 3) {
            if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Grant 'Display over other apps' permission to show the floating ball", Toast.LENGTH_LONG).show();
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                } catch (Throwable ignored) {
                    startActivity(new Intent("android.settings.SETTINGS"));
                }
                return;
            }
            ensureFloatService();
            moveTaskToBack(true);
            return;
        }
        // Shizuku installed + running but not yet authorised → offer the permission request.
        try {
            if (ShizukuShell.isInstalled(this) && ShizukuShell.isBinderRunning() && !ShizukuShell.isPermissionGranted()) {
                ShizukuShell.requestPermission(SHIZUKU_REQ);
                Toast.makeText(this, "Allow Whale Clicker in Shizuku, then retry", Toast.LENGTH_LONG).show();
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            startActivity(new Intent("android.settings.ACCESSIBILITY_SETTINGS"));
        } catch (Exception e) {
            startActivity(new Intent("android.settings.SETTINGS"));
        }
    }

    public LinearLayout ticketCard() {
        ThemePalette tp = ThemePalette.of(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        linearLayout.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(12.0f);
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.addView(tv("Ticket mode", 15.0f, tp.txt, true));
        TextView textViewTv = tv("Draw recognition areas — when the keyword appears in a box it taps the box centre; you can add several", 12.0f, tp.sub, false);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(4.0f);
        linearLayout.addView(textViewTv, layoutParams2);
        Button button = new Button(this);
        button.setText("Open ticket panel");
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(0xFFFFFFFF);
        button.setBackground(round(tp.accent, 14.0f));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams3.topMargin = dp(12.0f);
        linearLayout.addView(button, layoutParams3);
        button.setOnClickListener(new ViewOnClickListenerC0006g(this, 2));
        return linearLayout;
    }

    public TextView tv(String str, float f, int i, boolean z2) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(f);
        textView.setTextColor(i);
        if (z2) {
            textView.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return textView;
    }

    /* ===================== [INTEGRATION] injection-mode control ===================== */

    public String injectModeName(int mode) {
        switch (mode) {
            case 1:
                return "Shizuku";
            case 2:
                // [WAVE4] legacy root value → Shizuku (root removed from the runtime path)
                return "Shizuku";
            case 3:
                return "Accessibility";
            default:
                return "Auto";
        }
    }

    public LinearLayout injectionCard() {
        ThemePalette tp = ThemePalette.of(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        linearLayout.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(12.0f);
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.addView(tv("Injection mode", 15.0f, tp.txt, true));
        linearLayout.addView(tv("Which backend injects taps: Auto prefers Shizuku (no root, recommended) → Accessibility", 12.0f, tp.sub, false));
        Button button = new Button(this);
        this.injectBtn = button;
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(0xFFFFFFFF);
        button.setBackground(round(tp.accent, 14.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(button, layoutParams2);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                openInjectModeDialog();
            }
        });
        updateInjectBtn();
        return linearLayout;
    }

    private void updateInjectBtn() {
        Button b = this.injectBtn;
        if (b == null) {
            return;
        }
        int mode = getSharedPreferences("tap", 0).getInt("injectMode", 0);
        b.setText("Current:" + injectModeName(mode) + " · Tap to switch");
    }

    private void openInjectModeDialog() {
        // [WAVE4] Root option removed. modes[] maps the visible entries to the pref values so the
        // legacy 2=Root value is never offered (and is migrated to Shizuku on selection).
        final String[] names = {"Auto (Shizuku → Accessibility)", "Shizuku (no root, recommended)", "Accessibility (needs the accessibility service)"};
        final int[] modes = {0, 1, 3};
        int cur = getSharedPreferences("tap", 0).getInt("injectMode", 0);
        if (cur == 2) {
            cur = 1; // legacy root → Shizuku
        }
        int checked = 0;
        for (int i = 0; i < modes.length; i++) {
            if (modes[i] == cur) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Injection mode")
                .setSingleChoiceItems(names, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int which) {
                        applyInjectMode(modes[which]);
                        dialogInterface.dismiss();
                    }
                })
                .setNegativeButton("Cancel", (DialogInterface.OnClickListener) null)
                .show();
    }

    private void applyInjectMode(int mode) {
        getSharedPreferences("tap", 0).edit().putInt("injectMode", mode).apply();
        TapService.setInjectMode(mode);
        RootFloatService.setInjectMode(mode); // [WAVE4] also apply to the Shizuku overlay host
        updateInjectBtn();
        String detail = "";
        try {
            if (mode == 0 || mode == 1) {
                detail = ShizukuShell.check(this).detail();
            }
        } catch (Throwable ignored) {
        }
        Toast.makeText(this, "Injection mode set to:" + injectModeName(mode) + (detail.length() == 0 ? "" : "\n" + detail), Toast.LENGTH_LONG).show();
    }

    /** One-time Shizuku permission prompt when the manager is installed but not yet granted. */
    private void maybeRequestShizuku() {
        if (sShizukuReqDone) {
            return;
        }
        sShizukuReqDone = true;
        try {
            if (ShizukuShell.isInstalled(this) && ShizukuShell.isBinderRunning() && !ShizukuShell.isPermissionGranted()) {
                ShizukuShell.requestPermission(SHIZUKU_REQ);
            }
        } catch (Throwable ignored) {
        }
    }

    /* ===================== [WAVE5] Shizuku background watchdog ===================== */

    /** True when the user has enabled the Shizuku watchdog in prefs. */
    public boolean watchdogEnabled() {
        return ShellGuard.isEnabled(this);
    }

    public LinearLayout watchdogCard() {
        ThemePalette tp = ThemePalette.of(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        linearLayout.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(12.0f);
        linearLayout.setLayoutParams(layoutParams);
        linearLayout.addView(tv("Background watchdog (Shizuku)", 15.0f, tp.txt, true));
        linearLayout.addView(tv("A detached shell loop revives the clicker a few seconds after the system kills it. Requires Shizuku; turning it off stops the loop.", 12.0f, tp.sub, false));
        Button button = new Button(this);
        this.watchdogBtn = button;
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setTextColor(0xFFFFFFFF);
        button.setBackground(round(tp.accent, 14.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(button, layoutParams2);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                toggleWatchdog();
            }
        });
        updateWatchdogBtn();
        return linearLayout;
    }

    private void updateWatchdogBtn() {
        Button b = this.watchdogBtn;
        if (b == null) {
            return;
        }
        boolean enabled = watchdogEnabled();
        b.setText("Watchdog: " + (enabled ? "ON" : "OFF") + " · tap to " + (enabled ? "disable" : "enable"));
        b.setBackground(round(enabled ? GREEN : ACCENT, 24.0f));
    }

    private void toggleWatchdog() {
        boolean enable = !watchdogEnabled();
        if (enable && !shizukuReady()) {
            Toast.makeText(this, "The watchdog needs Shizuku (adb backend) running and authorised", Toast.LENGTH_LONG).show();
            return;
        }
        ShellGuard.setEnabled(this, enable);
        updateWatchdogBtn();
        Toast.makeText(this, enable ? "Shizuku watchdog enabled" : "Shizuku watchdog disabled", Toast.LENGTH_SHORT).show();
    }

    /** [WAVE5] Silent revival used by the watchdog launch: bring the overlay host back, draw no UI. */
    public void reviveForWatchdog() {
        // [WAVE10] the silent watchdog revive must never resurrect an app the user closed.
        if (ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "MainActivity.reviveForWatchdog: skip - userClosed");
            return;
        }
        try {
            ensureFloatService();
        } catch (Throwable ignored) {
        }
        ShellGuard.rearmIfEnabled(this);
    }

    @Override // android.app.Activity
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        boolean watchdogLaunch = intent != null && intent.getBooleanExtra("watchdog", false);
        if (watchdogLaunch) {
            // [WAVE10] the silent watchdog revive must bail when the user closed the app.
            if (ShellGuard.isUserClosed(this)) {
                Log.i("WhaleGuard", "MainActivity.onNewIntent: watchdog launch ignored - userClosed");
                finish();
                return;
            }
            // The activity was already alive; revive and get out of the way without drawing UI.
            reviveForWatchdog();
            finish();
            return;
        }
        // [WAVE10] explicit (launcher) re-open clears the flag so the app works normally again.
        if (ShellGuard.isUserClosed(this)) {
            ShellGuard.setUserClosed(this, false);
            Log.i("WhaleGuard", "MainActivity.onNewIntent: explicit launch -> cleared userClosed");
        }
    }

    @Override // android.app.Activity
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        CrashLogStore.install(this);
        if (!AbstractC0000a.a(this)) {
            finish();
            return;
        }
        // [WAVE10] Note the launcher-vs-watchdog intent distinction: the Shizuku shell loop launches
        // us with the "watchdog" extra purely to bring the overlay host back after a kill. That MUST
        // NOT clear the userClosed flag (and must bail when it is set). An explicit launcher launch
        // (no watchdog extra) DOES clear it, so the app opens normally again next time.
        Intent launchIntent = getIntent();
        boolean watchdogLaunch = launchIntent != null && launchIntent.getBooleanExtra("watchdog", false);
        if (watchdogLaunch) {
            if (ShellGuard.isUserClosed(this)) {
                Log.i("WhaleGuard", "MainActivity: watchdog launch ignored - userClosed is set");
                finish();
                return;
            }
            Log.i("WhaleGuard", "MainActivity: watchdog launch -> revive host + finish (no UI)");
            reviveForWatchdog();
            finish();
            return;
        }
        if (ShellGuard.isUserClosed(this)) {
            ShellGuard.setUserClosed(this, false);
            Log.i("WhaleGuard", "MainActivity: explicit launch -> cleared userClosed");
        }
        int i = 0;
        SharedPreferences sharedPreferences = getSharedPreferences("tap", 0);
        this.sp = sharedPreferences;
        this.runMode = sharedPreferences.getInt("runMode", 0);
        ThemePalette tp = ThemePalette.of(this);
        Window window = getWindow();
        applyHighRefresh(window);
        window.setStatusBarColor(tp.bg);
        window.setNavigationBarColor(tp.bg);
        if (tp.dark) {
            window.getDecorView().setSystemUiVisibility(0);
        } else {
            window.getDecorView().setSystemUiVisibility(Build.VERSION.SDK_INT >= 26 ? 8208 : 8192);
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(tp.bg);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        final int padH = dp(16.0f);
        final int padTopBase = dp(24.0f);
        final int padBotBase = dp(32.0f);
        linearLayout.setPadding(padH, padTopBase, padH, padBotBase);
        if (Build.VERSION.SDK_INT >= 30) {
            scrollView.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets sys = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                linearLayout.setPadding(padH + sys.left, padTopBase + sys.top, padH + sys.right, padBotBase + sys.bottom);
                return insets;
            });
        }
        scrollView.addView(linearLayout);
        linearLayout.addView(tv("Whale Clicker", 28.0f, tp.txt, true));
        View viewTv = tv("Shizuku edge-sidebar auto-clicker · v2", 13.0f, tp.sub, false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.topMargin = dp(4.0f);
        layoutParams.bottomMargin = dp(16.0f);
        linearLayout.addView(viewTv, layoutParams);

        // [V4] Status Hero Card matching panel-mock-v2.html (vector badge + 2x2 checklist + CTA)
        LinearLayout statusCard = new LinearLayout(this);
        statusCard.setOrientation(1);
        statusCard.setBackground(roundStroke(tp.surface, 20.0f, tp.border));
        statusCard.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(0);
        statusRow.setGravity(16);

        android.widget.FrameLayout badgeWrap = new android.widget.FrameLayout(this);
        TextView textView = new TextView(this);
        this.statusIcon = textView;
        textView.setGravity(17);
        this.statusIcon.setTextSize(17.0f);
        this.statusIcon.setTextColor(0xFFFFFFFF);
        this.statusIcon.setTypeface(Typeface.DEFAULT_BOLD);
        badgeWrap.addView(this.statusIcon, new android.widget.FrameLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        this.statusIconImg = new android.widget.ImageView(this);
        this.statusIconImg.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        this.statusIconImg.setPadding(dp(11.0f), dp(11.0f), dp(11.0f), dp(11.0f));
        badgeWrap.addView(this.statusIconImg, new android.widget.FrameLayout.LayoutParams(dp(44.0f), dp(44.0f)));

        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f));
        badgeLp.rightMargin = dp(12.0f);
        statusRow.addView(badgeWrap, badgeLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(1);
        this.statusTitle = tv("Checking", 16.0f, tp.txt, true);
        this.statusSub = tv("", 12.0f, tp.sub, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-2, -2);
        subLp.topMargin = dp(2.0f);
        titleCol.addView(this.statusTitle);
        titleCol.addView(this.statusSub, subLp);
        statusRow.addView(titleCol, new LinearLayout.LayoutParams(0, -2, 1.0f));
        statusCard.addView(statusRow);

        // 2x2 checklist pills matching the v2 mockup
        LinearLayout checkR1 = new LinearLayout(this);
        checkR1.setOrientation(0);
        LinearLayout.LayoutParams cr1Lp = new LinearLayout.LayoutParams(-1, -2);
        cr1Lp.topMargin = dp(12.0f);
        this.pillOverlay = makeCheckPill("Overlay");
        this.pillOverlay.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            }
        });
        this.pillShizuku = makeCheckPill("Shizuku");
        this.pillShizuku.setOnClickListener(v -> maybeRequestShizuku());
        LinearLayout.LayoutParams p1Lp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        p1Lp.rightMargin = dp(6.0f);
        checkR1.addView(this.pillOverlay, p1Lp);
        checkR1.addView(this.pillShizuku, new LinearLayout.LayoutParams(0, -2, 1.0f));
        statusCard.addView(checkR1, cr1Lp);

        LinearLayout checkR2 = new LinearLayout(this);
        checkR2.setOrientation(0);
        LinearLayout.LayoutParams cr2Lp = new LinearLayout.LayoutParams(-1, -2);
        cr2Lp.topMargin = dp(6.0f);
        this.pillBattery = makeCheckPill("Battery");
        this.pillBattery.setOnClickListener(v -> openBatterySettings());
        this.pillWatchdog = makeCheckPill("Watchdog");
        this.pillWatchdog.setOnClickListener(v -> toggleWatchdog());
        LinearLayout.LayoutParams p2Lp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        p2Lp.rightMargin = dp(6.0f);
        checkR2.addView(this.pillBattery, p2Lp);
        checkR2.addView(this.pillWatchdog, new LinearLayout.LayoutParams(0, -2, 1.0f));
        statusCard.addView(checkR2, cr2Lp);

        Button button = new Button(this);
        this.openBtn = button;
        button.setText("Launch Floating Bar");
        this.openBtn.setAllCaps(false);
        this.openBtn.setTextSize(15.0f);
        this.openBtn.setTextColor(0xFFFFFFFF);
        this.openBtn.setTypeface(Typeface.DEFAULT_BOLD);
        this.openBtn.setBackground(round(tp.accent, 14.0f));
        this.openBtn.setOnClickListener(new ViewOnClickListenerC0006g(this, i));
        LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(-1, dp(50.0f));
        ctaLp.topMargin = dp(12.0f);
        statusCard.addView(this.openBtn, ctaLp);

        linearLayout.addView(statusCard);

        Button button2 = new Button(this);
        this.batteryBtn = button2;
        button2.setAllCaps(false);
        this.batteryBtn.setTextSize(13.0f);
        this.batteryBtn.setTypeface(Typeface.DEFAULT_BOLD);
        this.batteryBtn.setOnClickListener(new ViewOnClickListenerC0006g(this, 1));
        LinearLayout.LayoutParams batLp = new LinearLayout.LayoutParams(-1, dp(46.0f));
        batLp.topMargin = dp(10.0f);
        linearLayout.addView(this.batteryBtn, batLp);

        linearLayout.addView(backupCard());
        linearLayout.addView(featuresCard());
        linearLayout.addView(ticketCard());
        linearLayout.addView(defaultParamCard());
        linearLayout.addView(injectionCard());
        linearLayout.addView(watchdogCard());
        linearLayout.addView(section("Gestures & control", "· Tap the edge sidebar handle: expand / collapse rail\n· Drag the handle vertically: reposition (rotation-safe)\n· Drag across the center: flip Left / Right edge\n· Long-press handle 0.6 s: emergency stop\n\nTicket mode\n1  Open Settings (sliders icon) and tap 'Ticket' in the header (Accessibility host)\n2  '+ Recognition area': drag a rectangle where you want to recognise; it taps only when the keyword appears in the box\n3  Keywords need at least two characters\n4  '+ Tap': add a point — ignores the keyword and taps directly each round", tp.accent, tp.sub));
        View viewTv2 = tv("Whale Clicker · v2", 12.0f, tp.sub, false);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams6.topMargin = dp(20.0f);
        layoutParams6.gravity = 1;
        linearLayout.addView(viewTv2, layoutParams6);
        linearLayout.addView(contactRow());
        setContentView(scrollView);
        boolean animOn = android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled();
        if (animOn) {
            while (i < linearLayout.getChildCount()) {
                View childAt = linearLayout.getChildAt(i);
                childAt.setAlpha(0.0f);
                childAt.setTranslationY(dp(22.0f));
                childAt.animate().alpha(1.0f).translationY(0.0f).setStartDelay(((long) i) * 45).setDuration(340L).setInterpolator(new DecelerateInterpolator(1.4f)).start();
                i++;
            }
        }
    }

    @Override // android.app.Activity
    public void onResume() {
        super.onResume();
        com.lcs.tapper.inject.ShizukuLifecycleMonitor.register((alive, granted) -> {
            refresh();
            updateInjectBtn();
            updateWatchdogBtn();
        });
        refresh();
        updateInjectBtn();
        updateWatchdogBtn();
        maybeRequestShizuku();
        autoApplyOnLaunch();
        reviveIfDead();
        // [WAVE5] if the watchdog toggle is on, (re)arm the detached loop for this session.
        ShellGuard.rearmIfEnabled(this);
        this.ui.postDelayed(new RunnableC0002c(this, 5), 1200L);
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        // [WAVE5] B14: cancel every queued poll/animation callback so none fires on a dead activity.
        this.ui.removeCallbacksAndMessages(null);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        com.lcs.tapper.inject.ShizukuLifecycleMonitor.unregister();
        this.ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
