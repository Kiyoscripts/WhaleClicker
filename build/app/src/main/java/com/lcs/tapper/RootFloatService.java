package com.lcs.tapper;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentCallbacks;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.view.Display;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import com.lcs.tapper.human.Humanizer;
import com.lcs.tapper.inject.InputInjector;
import com.lcs.tapper.inject.InputInjectorFactory;
import com.lcs.tapper.inject.ShizukuShell;
import z.A;
import z.AbstractC0000a;
import z.AbstractC0001b;
import z.AbstractC0015p;
import z.B;
import z.C;
import z.D;
import z.E;
import z.F;
import z.G;
import z.H;
import z.I;
import z.J;
import z.RunnableC0004e;
import z.RunnableC0012m;
import z.RunnableC0014o;
import z.RunnableC0016q;
import z.RunnableC0023y;
import z.T;
import z.ViewOnClickListenerC0008i;
import z.ViewOnClickListenerC0017s;
import z.ViewOnClickListenerC0018t;
import z.ViewOnClickListenerC0019u;
import z.ViewOnClickListenerC0020v;
import z.ViewOnClickListenerC0021w;
import z.r;

/* JADX INFO: loaded from: classes.dex */
public class RootFloatService extends Service implements RunState.Host, OverlayHostController {
    private final ActionHistory actionHistory = new ActionHistory(32);
    private boolean restoringHistory = false;

    @Override public int windowType() { return 2038; }
    @Override public String hostName() { return "root"; }
    @Override public InputInjectorFactory.Preference mapLegacyInjectMode(int mode) {
        if (mode == 1) return InputInjectorFactory.Preference.SHIZUKU;
        if (mode == 3) return InputInjectorFactory.Preference.ACCESSIBILITY;
        return InputInjectorFactory.Preference.AUTO;
    }
    @Override public void startRun() { startTap(); }
    @Override public void stopRun() { stopTap(true); }
    @Override public void closeApp() { closeAppNow(); }
    public static final int A_BACK = 6;
    public static final int A_CLICK = 0;
    public static final int A_DOUBLE = 2;
    public static final int A_HOME = 5;
    public static final int A_LONG = 3;
    public static final int A_LONG10 = 4;
    public static final int A_NOTIFY = 7;
    public static final int A_SWIPE = 1;
    public static volatile RootFloatService INSTANCE;
    public static final String[] NAMES = {"Tap", "Swipe", "Double tap", "long-press", "Long press 10s", "Home key", "Back key", "Open notification shade"};
    public View ball;
    public WindowManager.LayoutParams ballLp;
    public TextView fJitterTv;
    public TextView fSpeedTv;
    public TextView fTimesTv;
    public TextView fTouchTv;
    public TextView info;
    public LinearLayout listBox;
    public View marksView;
    public FrameLayout menu;
    public LinearLayout panel;
    public TextView pickTip;
    public FrameLayout picker;
    public FrameLayout pointPanel;
    public FrameLayout profLayer;
    public FrameLayout recDetailLayer;
    public FrameLayout recLayer;
    public FrameLayout recParamLayer;
    public TextView recTip;
    public FrameLayout renameLayer;
    public SharedPreferences sp;
    public View tipView;
    public WindowManager wm;
    public Thread worker;
    public final Handler ui = new Handler(Looper.getMainLooper());
    public final List<View> markDots = new ArrayList();
    public final List<WindowManager.LayoutParams> dotLps = new ArrayList();
    public final List<View> lineViews = new ArrayList();
    public final Map<Integer, I> lineMap = new HashMap();
    public final Map<Integer, WindowManager.LayoutParams> lineLpMap = new HashMap();
    public boolean longFired = false;
    public boolean showMarks = true;
    public int selected = -1;
    public int interval = 500;
    public int offsetX = 0;
    public int offsetY = 0;
    public boolean correctOffset = false;
    public volatile boolean running = false;
    public volatile boolean picking = false;
    public int pendingType = -1;
    public final List<int[]> pending = new ArrayList();
    public final List<H> acts = new ArrayList();
    public final Runnable longPressRunnable = new RunnableC0016q(this, 8);
    public int editField = 0;
    public String editBuf = "";
    public final float[] SCALES = {0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f, 10.0f};
    public final int[] LOOPS = {0, 1, 2, 3, 5, 10, 20, 50};
    public int currentPanelIndex = -1;
    public boolean renamingRec = false;
    public int execMode = 0;
    /* [WAVE4] Injection backend (Shizuku-first, no root) + mode.
       injectMode: 0 = AUTO (Shizuku→a11y), 1 = SHIZUKU, 3 = ACCESSIBILITY; 2 = legacy root → Shizuku. */
    public volatile InputInjector injector;
    public int injectMode = 0;
    public float speedScale = 1.0f;
    public int loopTotal = 0;
    public boolean recording = false;
    public final List<H> recBuf = new ArrayList();
    public long recLast = 0;
    public final Random rng = new Random();
    public final BroadcastReceiver cmdReceiver = new F(this, 0);
    /** B2: signature-level permission the cmdReceiver is registered under (see AndroidManifest). */
    public static final String CMD_PERMISSION = "com.lcs.tapper.permission.CMD";
    /* [INTEGRATION] per-run humanisation session (see INTEGRATION.md). */
    public volatile Humanizer humanizer;
    /** B4: capped floating-ball add retries. */
    public int ballRetries = 0;

    /* [WAVE6] responsive-panel state (geometry recomputed on every config/display change). */
    public WindowManager.LayoutParams panelLp;
    public OverlayBounds bounds;
    private LinearLayout panelBody;
    private LinearLayout panelColA;
    private LinearLayout panelColB;
    private ScrollView panelScroll;
    private Button panelStartBtn;
    private ComponentCallbacks configCb;
    private android.hardware.display.DisplayManager displayManager;
    private android.hardware.display.DisplayManager.DisplayListener displayListener;

    /* ===== [WAVE7] compact edge-docked strip + on-demand settings sheet ===== */
    /** Which strip layout is mounted: true = landscape single toolbar row, false = portrait 3 rows. */
    private boolean stripLandscape = false;
    /** Was the strip open when pick mode began (so it can be restored on tap/cancel). */
    private boolean pickerHadPanel = false;
    /** Marks are currently faded + non-touchable (pick / record mode). */
    private boolean marksHidden = false;
    /** Live counter / interval / marks glyph inside the strip (null while collapsed). */
    public TextView stripCounterTv;
    public TextView stripIntervalTv;
    /** Live tap counter + run timing (updated by {@link #counterTick}). */
    public volatile long tapCount = 0;
    public volatile long runStartMs = 0;
    public volatile long lastElapsedMs = 0;
    public volatile int loopPass = 0;
    private final Runnable counterTick = new Runnable() {
        @Override
        public void run() {
            updateCounter();
            if (running) {
                ui.postDelayed(this, 500L);
            }
        }
    };
    /** The ⚙ settings sheet layer + its card (all "heavy" controls live here). */
    public FrameLayout sheet;
    private LinearLayout sheetCard;

    public void addAct(int i, int i2, int i3, int i4, int i5) {
        addAct(i, i2, i3, i4, i5, 0, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addAct(int i, int i2, int i3, int i4, int i5, int i6, int i7) {
        synchronized (this.acts) {
            this.acts.add(new H(i, i2, i3, i4, i5, i6, i7));
            this.selected = this.acts.size() - 1;
        }
        save();
        refreshMarks();
    }

    public void addAct(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
        synchronized (this.acts) {
            this.acts.add(new H(i, i2, i3, i4, i5, i6, i7, 0, i8));
            this.selected = this.acts.size() - 1;
        }
        save();
        refreshMarks();
    }

    public void addCell(LinearLayout linearLayout, View view) {
        // [WAVE6] 48dp minimum touch target (was 44dp) — padding may shrink, the target may not.
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(48.0f), 1.0f);
        layoutParams.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout.addView(view, layoutParams);
    }

    /* JADX WARN: Type inference incomplete: some casts might be missing */
    public void addDot(int i, int i2, int i3, String str, int i4, int i5) {
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(11.0f);
        textView.setTextColor(-218103809);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(i3);
        gradientDrawable.setStroke(dp(3.0f), -1426063361);
        textView.setBackground(gradientDrawable);
        int iDp = dp(36.0f);
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(iDp, iDp, 2038, 264, -3);
        layoutParams.gravity = 8388659;
        int i6 = iDp / 2;
        layoutParams.x = i - i6;
        layoutParams.y = i2 - i6;
        textView.setOnTouchListener(new G(this, layoutParams, ViewConfiguration.get(this).getScaledTouchSlop(), i4, iDp, i5, 0));
        if (this.running) {
            layoutParams.flags |= 16;
        }
        try {
            this.wm.addView(textView, layoutParams);
            this.markDots.add(textView);
            this.dotLps.add(layoutParams);
        } catch (Throwable unused) {
        }
    }

    public void addLine(H h, int i) {
        int iDp = dp(3.0f);
        int iMin = Math.min(h.b, h.d);
        int iMin2 = Math.min(h.c, h.e);
        int i2 = iDp * 2;
        int iMax = Math.max(dp(12.0f), Math.abs(h.d - h.b) + i2);
        int iMax2 = Math.max(dp(12.0f), Math.abs(h.e - h.c) + i2);
        I i3 = new I(this, this);
        int i4 = iMin - iDp;
        float f = h.b - i4;
        int i5 = iMin2 - iDp;
        float f2 = h.c - i5;
        float f3 = h.d - i4;
        float f4 = h.e - i5;
        i3.b = f;
        i3.c = f2;
        i3.d = f3;
        i3.e = f4;
        i3.invalidate();
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(iMax, iMax2, 2038, 280, -3);
        layoutParams.gravity = 8388659;
        layoutParams.x = i4;
        layoutParams.y = i5;
        try {
            this.wm.addView(i3, layoutParams);
            this.lineViews.add(i3);
            this.lineMap.put(Integer.valueOf(i), i3);
            this.lineLpMap.put(Integer.valueOf(i), layoutParams);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void afterRename() {
        if (!this.renamingRec) {
            openProfiles();
        } else {
            this.renamingRec = false;
            openRecParams();
        }
    }

    public void applyRate(WindowManager.LayoutParams layoutParams) {
        float refreshRate;
        try {
            Display defaultDisplay = this.wm.getDefaultDisplay();
            if (defaultDisplay != null) {
                refreshRate = 0.0f;
                for (Display.Mode mode : defaultDisplay.getSupportedModes()) {
                    if (mode.getRefreshRate() > refreshRate) {
                        refreshRate = mode.getRefreshRate();
                    }
                }
            } else {
                refreshRate = 0.0f;
            }
            if (refreshRate <= 0.0f) {
                refreshRate = 120.0f;
            }
            layoutParams.preferredRefreshRate = refreshRate;
        } catch (Throwable unused) {
        }
    }

    public Button btn(String str, int i, int i2) {
        Button button = new Button(this);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(14.0f);
        button.setTextColor(i2);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setBackground(round(i, 22.0f));
        button.setPadding(dp(4.0f), 0, dp(4.0f), 0);
        button.setMinHeight(0);
        button.setMinWidth(0);
        button.setMinimumHeight(0);
        button.setMinimumWidth(0);
        return button;
    }

    /* ============ [WAVE4] injection-backend plumbing (Shizuku-first, no root) ============ */

    /** Persist + apply a new injection mode (called from MainActivity). Safe if the service is down. */
    public static void setInjectMode(int mode) {
        RootFloatService s = INSTANCE;
        if (s == null) {
            return;
        }
        s.injectMode = mode;
        try {
            s.sp.edit().putInt("injectMode", mode).apply();
        } catch (Throwable ignored) {
        }
        s.startInjectorSetup();
    }

    /** (Re)build the InputInjector off the UI thread (the Shizuku readiness probe is not UI-safe). */
    public void startInjectorSetup() {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                rebuildInjector();
                final String label = injectModeLabel();
                try {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            toast(label);
                        }
                    });
                } catch (Throwable ignored) {
                }
            }
        }, "injector-setup");
        t.setDaemon(true);
        t.start();
    }

    /**
     * Creates the injector for the current {@link #injectMode}. <b>Root is never selected</b>: the
     * legacy {@code injectMode==2} maps to AUTO (Shizuku → accessibility) so an old pref can't strand
     * the user on the removed {@code su} backend.
     */
    public void rebuildInjector() {
        InputInjectorFactory.Preference pref;
        switch (this.injectMode) {
            case 1:
                pref = InputInjectorFactory.Preference.SHIZUKU;
                break;
            case 3:
                pref = InputInjectorFactory.Preference.ACCESSIBILITY;
                break;
            case 2: // legacy root value → Shizuku/AUTO (root removed from the runtime path)
            default:
                pref = InputInjectorFactory.Preference.AUTO;
        }
        InputInjector old = this.injector;
        InputInjector created;
        try {
            created = InputInjectorFactory.create(this, pref);
        } catch (Throwable t) {
            created = null;
        }
        this.injector = created;
        if (old != null && old != created) {
            try {
                old.close();
            } catch (Throwable ignored) {
            }
        }
    }

    /** Human-readable label of the active injection backend (for toasts / the mode control). */
    public String injectModeLabel() {
        InputInjector inj = this.injector;
        if (inj == null) {
            return "Injection mode: initialising…";
        }
        String b;
        switch (inj.backend()) {
            case SHIZUKU:
                b = "Shizuku";
                break;
            case ACCESSIBILITY:
                b = "Accessibility";
                break;
            default:
                b = "No";
        }
        String ready = inj.isReady() ? "Ready" : "Not ready";
        return "Injection mode:" + b + "(" + ready + ")";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void chooseType(int i) {
        boolean z2 = true;
        if (i != 0 && i != 1 && i != 2 && i != 3 && i != 4) {
            z2 = false;
        }
        if (z2) {
            this.pendingType = i;
            this.pending.clear();
            enterPicker(i);
        } else {
            addAct(i, 0, 0, 0, 0);
            toast("Added: " + NAMES[i]);
            refreshInfo();
        }
    }

    /* [WAVE5] cached avatar bitmap: keeps the per-toast/tip bitmap decode+scale+alloc down. */
    private Bitmap avatarCache;
    private int avatarCacheSize = -1;

    public Bitmap circleAvatar(int i) {
        if (this.avatarCache != null && this.avatarCacheSize == i) {
            return this.avatarCache;
        }
        try {
            Bitmap bitmapDecodeResource = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_ball);
            if (bitmapDecodeResource == null) {
                return null;
            }
            Bitmap bitmapCreateScaledBitmap = Bitmap.createScaledBitmap(bitmapDecodeResource, i, i, true);
            Bitmap bitmapCreateBitmap = Bitmap.createBitmap(i, i, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmapCreateBitmap);
            Paint paint = new Paint(1);
            Shader.TileMode tileMode = Shader.TileMode.CLAMP;
            paint.setShader(new BitmapShader(bitmapCreateScaledBitmap, tileMode, tileMode));
            float f = i / 2.0f;
            canvas.drawCircle(f, f, f, paint);
            Paint paint2 = new Paint(1);
            paint2.setStyle(Paint.Style.STROKE);
            paint2.setStrokeWidth(dp(2.5f));
            paint2.setColor(-855638017);
            canvas.drawCircle(f, f, f - dp(1.5f), paint2);
            // [WAVE5] cache the built avatar (safe: bitmaps are never recycled here).
            this.avatarCache = bitmapCreateBitmap;
            this.avatarCacheSize = i;
            return bitmapCreateBitmap;
        } catch (Throwable unused) {
            return null;
        }
    }

    public void clearMarkViews() {
        RunnableC0016q runnableC0016q = new RunnableC0016q(this, 0);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnableC0016q.run();
        } else {
            this.ui.post(runnableC0016q);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeMenu() {
        FrameLayout frameLayout = this.menu;
        this.menu = null;
        this.ui.post(new r(this, frameLayout, 6));
    }

    /* JADX INFO: Access modifiers changed from: private */
    private Runnable pendingShowBall;

    public void closePanel() {
        LinearLayout linearLayout = this.panel;
        this.panel = null;
        // [WAVE7] the strip owns only these refs; the sheet owns panelScroll/panelBody/listBox/info.
        this.panelStartBtn = null;
        this.stripCounterTv = null;
        this.stripIntervalTv = null;
        this.panelLp = null;
        if (linearLayout != null) {
            popOut(linearLayout);
        }
        if (this.pendingShowBall != null) {
            this.ui.removeCallbacks(this.pendingShowBall);
        }
        this.pendingShowBall = new RunnableC0016q(this, 5);
        this.ui.postDelayed(this.pendingShowBall, 170L);
    }

    /* [WAVE7] close the ⚙ settings sheet (and, when asked, bring the strip back). */
    private void closeSheet() {
        FrameLayout frameLayout = this.sheet;
        this.sheet = null;
        this.sheetCard = null;
        this.info = null;
        this.listBox = null;
        this.panelScroll = null;
        this.panelBody = null;
        this.panelColA = null;
        this.panelColB = null;
        this.ui.post(new r(this, frameLayout, 1));
    }

    /* [WAVE7] sheet's ✕ / backdrop: close it and restore the compact strip. */
    private void closeSheetToStrip() {
        boolean wasOpen = this.sheet != null;
        closeSheet();
        if (wasOpen && this.panel == null) {
            openPanel();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closePicker() {
        this.picking = false;
        this.pickTip = null;
        FrameLayout frameLayout = this.picker;
        this.picker = null;
        this.ui.post(new r(this, frameLayout, 7));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closePointPanel() {
        FrameLayout frameLayout = this.pointPanel;
        this.pointPanel = null;
        this.ui.post(new r(this, frameLayout, 0));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeProfiles() {
        FrameLayout frameLayout = this.profLayer;
        this.profLayer = null;
        this.ui.post(new r(this, frameLayout, 1));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeRecDetail() {
        FrameLayout frameLayout = this.recDetailLayer;
        this.recDetailLayer = null;
        this.ui.post(new r(this, frameLayout, 4));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeRecParams() {
        FrameLayout frameLayout = this.recParamLayer;
        this.recParamLayer = null;
        this.ui.post(new r(this, frameLayout, 3));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeRename() {
        FrameLayout frameLayout = this.renameLayer;
        this.renameLayer = null;
        this.ui.post(new r(this, frameLayout, 2));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:17:0x002a  */
    public void commitField(int i, H h) {
        int i2 = 0;
        H h2;
        String strValueOf;
        try {
            i2 = this.editBuf.length() == 0 ? 0 : Integer.parseInt(this.editBuf);
        } catch (Throwable unused) {
        }
        synchronized (this.acts) {
            if (i >= 0) {
                try {
                    if (i < this.acts.size()) {
                        h2 = this.acts.get(i);
                    } else {
                        h2 = null;
                    }
                } catch (Throwable th) {
                    throw th;
                }
            } else {
                h2 = null;
            }
            if (h2 == null) {
                return;
            }
            int i3 = this.editField;
            if (i3 == 0) {
                int iMax = Math.max(50, Math.min(20000, i2));
                h2.f = iMax;
                strValueOf = String.valueOf(iMax);
            } else if (i3 == 1) {
                int iMax2 = Math.max(0, Math.min(999, i2));
                h2.g = iMax2;
                strValueOf = String.valueOf(iMax2);
            } else if (i3 == 2) {
                int iMax3 = Math.max(1, Math.min(5000, i2));
                h2.h = iMax3;
                strValueOf = String.valueOf(iMax3);
            } else {
                int iMax4 = Math.max(0, Math.min(200, i2));
                h2.i = iMax4;
                strValueOf = String.valueOf(iMax4);
            }
            this.editBuf = strValueOf;
            save();
            refreshMarks();
            refreshInfo();
            refreshField();
            toast("Saved");
        }
    }

    public int countOf(String str) {
        // [WAVE5] B5/B12: one tolerant counter shared with the loader (version tag + 10/9/7/5 fields).
        return ProfileCodec.count(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int curLoopOf(String str) {
        try {
            return Integer.parseInt(this.sp.getString("rec_" + str, "1#0#").split("#", 3)[1]);
        } catch (Throwable unused) {
            return 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public float curScaleOf(String str) {
        try {
            return Float.parseFloat(this.sp.getString("rec_" + str, "1#0#").split("#", 3)[0]);
        } catch (Throwable unused) {
            return 1.0f;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void deleteProfile(String str) {
        List<String> listProfileNames = profileNames();
        listProfileNames.remove(str);
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = listProfileNames.iterator();
        while (it.hasNext()) {
            sb.append(it.next());
            sb.append('|');
        }
        this.sp.edit().remove("prof_" + str).putString("prof_names", sb.toString()).apply();
        toast("Deleted " + str);
        closeProfiles();
        openProfiles();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void deleteRecordProfile(String str) {
        List<String> listRecNames = recNames();
        listRecNames.remove(str);
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = listRecNames.iterator();
        while (it.hasNext()) {
            sb.append(it.next());
            sb.append('|');
        }
        this.sp.edit().remove("rec_" + str).putString("rec_names", sb.toString()).apply();
        toast("Deleted " + str);
        closeRecParams();
        openRecParams();
    }

    public boolean doubleTap(int i, int i2, long j) {
        tap(i, i2, j);
        sleepQuiet(90L);
        tap(i, i2, j);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int dp(float f) {
        return (int) ((f * getResources().getDisplayMetrics().density) + 0.5f);
    }

    /* [WAVE4] drain() removed: it only fed the (now-deleted) persistent `su` shell's streams. */

    public String dumpActs() {
        StringBuilder sb = new StringBuilder();
        synchronized (this.acts) {
            for (H h : this.acts) {
                // [WAVE5] B5: same canonical 10-field format as TapService (root has no keyword → "").
                sb.append(ProfileCodec.encodeEntry(h.a, h.b, h.c, h.d, h.e, h.f, h.g, h.h, h.i, ""));
                sb.append(';');
            }
        }
        return ProfileCodec.versioned(sb.toString());
    }

    public void editAt(int i, int i2, int i3) {
        synchronized (this.acts) {
            if (i >= 0) {
                if (i < this.acts.size()) {
                    H h = this.acts.get(i);
                    if (i2 != 0) {
                        int i4 = this.interval;
                        int i5 = h.f;
                        if (i5 > 0) {
                            i4 = i5;
                        }
                        h.f = Math.max(50, Math.min(20000, i4 + i2));
                    }
                    if (i3 != 0) {
                        int i6 = h.g;
                        if (i6 <= 0) {
                            i6 = 1;
                        }
                        h.g = Math.max(1, Math.min(999, i6 + i3));
                    }
                    closePointPanel();
                    save();
                    refreshMarks();
                    refreshInfo();
                    openPointPanel(i);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void editSelected(int i, int i2) {
        synchronized (this.acts) {
            if (this.acts.isEmpty()) {
                return;
            }
            int i3 = this.selected;
            if (i3 < 0 || i3 >= this.acts.size()) {
                this.selected = this.acts.size() - 1;
            }
            H h = this.acts.get(this.selected);
            if (i != 0) {
                int i4 = this.interval;
                int i5 = h.f;
                if (i5 > 0) {
                    i4 = i5;
                }
                h.f = Math.max(50, Math.min(20000, i4 + i));
            }
            if (i2 != 0) {
                int i6 = h.g;
                if (i6 <= 0) {
                    i6 = 1;
                }
                h.g = Math.max(1, Math.min(999, i6 + i2));
            }
            save();
            refreshMarks();
            refreshInfo();
        }
    }

    /* [WAVE4] ensureSu() removed: no persistent `su` shell is spawned any more (Shizuku-only). */

    public void enterPicker(int i) {
        if (this.picking) {
            return;
        }
        this.picking = true;
        // [WAVE7] get the screen out of the way: hide the strip, the bubble and the markers so the
        // user can actually see (and tap) the app underneath.
        this.pickerHadPanel = (this.panel != null);
        if (this.panel != null) {
            closePanel();
        }
        hideBallIcon();
        setMarksHidden(true);

        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(0); // fully transparent — the app underneath stays visible
        TextView tip = tv("", 13.0f, P_TXT, true);
        this.pickTip = tip;
        tip.setGravity(17);
        tip.setPadding(dp(14.0f), dp(10.0f), dp(14.0f), dp(10.0f));
        tip.setBackground(roundStroke(0xF2FFFFFF, 16.0f, P_BORDER));
        tip.setContentDescription("Cancel picking");
        tip.setClickable(true);
        tip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelPick();
            }
        });
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 49);
        layoutParams.topMargin = dp(14.0f);
        frameLayout.addView(tip, layoutParams);
        frameLayout.setOnTouchListener(new T(this, i, 2));
        updatePickTip(i);
        WindowManager.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
        this.picker = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParamsOverlayParams);
            popIn(tip);
        } catch (Throwable th) {
            this.picker = null;
            this.picking = false;
            setMarksHidden(false);
            showBallIcon();
            toast("Can't pick a point: " + th.getMessage());
        }
    }

    /** [WAVE7] Cancel pick mode and restore the strip / bubble / markers exactly as they were. */
    private void cancelPick() {
        this.pending.clear();
        this.pendingType = -1;
        boolean had = this.pickerHadPanel;
        this.pickerHadPanel = false;
        closePicker();
        setMarksHidden(false);
        showBallIcon();
        if (had && this.panel == null) {
            openPanel();
        }
        toast("Cancelled");
    }

    /**
     * [WAVE7] Fade the marks and make their windows non-touchable (pick / record mode) so they can
     * never swallow the user's own tap; restore them afterwards ({@code hide == false}).
     */
    private void setMarksHidden(boolean hide) {
        this.marksHidden = hide;
        View mv = this.marksView;
        if (mv != null) {
            mv.setAlpha(hide ? 0.0f : (this.showMarks ? 1.0f : 0.0f));
        }
        for (View d : this.markDots) {
            d.setAlpha(hide ? 0.0f : 1.0f);
        }
        for (View l : this.lineViews) {
            l.setAlpha(hide ? 0.0f : 1.0f);
        }
        int n = Math.min(this.markDots.size(), this.dotLps.size());
        for (int k = 0; k < n; k++) {
            WindowManager.LayoutParams dlp = this.dotLps.get(k);
            if (hide) {
                dlp.flags |= 16;
            } else if (!this.running) {
                dlp.flags &= -17;
            }
            try {
                this.wm.updateViewLayout(this.markDots.get(k), dlp);
            } catch (Throwable ignored) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exec(H h) {
        // [WAVE9] S4: a stopped run must not inject even one more tap. The worker re-checks this
        // before every call; this guard makes the guarantee local to exec() as well.
        if (!this.running) {
            return;
        }
        int[] p;
        int[] q;
        try {
            this.tapCount++; // [WAVE7] live counter
            switch (h.a) {
                case 0:
                    p = jitterPoint(ox(h.b), oy(h.c), h.i);
                    tap(p[0], p[1], h.a());
                    break;
                case 1:
                    p = jitterPoint(ox(h.b), oy(h.c), h.i);
                    q = jitterPoint(ox(h.d), oy(h.e), h.i);
                    swipe(p[0], p[1], q[0], q[1], h.a());
                    break;
                case 2:
                    p = jitterPoint(ox(h.b), oy(h.c), h.i);
                    doubleTap(p[0], p[1], h.a());
                    break;
                case 3:
                    tap(ox(h.b), oy(h.c), 800L);
                    break;
                case 4:
                    tap(ox(h.b), oy(h.c), 10000L);
                    break;
                case 5:
                    // [WAVE4] global actions now go through the injector (was `su -c input keyevent 3`).
                    key(3); // KEYCODE_HOME
                    break;
                case 6:
                    key(4); // KEYCODE_BACK
                    break;
                case 7:
                    expandNotifications();
                    break;
                default:
                    break;
            }
        } catch (Throwable unused) {
        }
    }

    public void fadeIn(View view) {
        if (view == null) {
            return;
        }
        view.setAlpha(0.0f);
        view.animate().alpha(1.0f).setDuration(180L).start();
    }

    public LinearLayout fieldRow(String str) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(10.0f);
        linearLayout.setLayoutParams(layoutParams);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(13.0f);
        textView.setTextColor(-9538432);
        textView.setWidth(dp(72.0f));
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setTextSize(20.0f);
        textView2.setTextColor(-15000546);
        textView2.setTypeface(Typeface.DEFAULT_BOLD);
        textView2.setGravity(17);
        textView2.setPadding(dp(8.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        textView2.setBackground(round(-854793, 14.0f));
        linearLayout.addView(textView2, new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f));
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void finishPick(int i) {
        int i2 = 2;
        if (i != 1) {
            i2 = i == 0 || i == 1 || i == 2 || i == 3 || i == 4 ? 1 : 0;
        }
        if (this.pending.size() >= i2 && i2 > 0) {
            int[] iArr = this.pending.get(0);
            if (i == 1) {
                int[] iArr2 = this.pending.get(1);
                addAct(i, iArr[0], iArr[1], iArr2[0], iArr2[1], 0, 0, 3);
            } else {
                addAct(i, iArr[0], iArr[1], 0, 0, 0, 0, 3);
            }
            toast("Added: " + NAMES[i]);
        }
        this.pending.clear();
        this.pendingType = -1;
        boolean had = this.pickerHadPanel;
        this.pickerHadPanel = false;
        closePicker();
        setMarksHidden(false);
        showBallIcon();
        if (had && this.panel == null) {
            openPanel();
        }
        refreshInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void finishRecording(boolean z2) {
        String str;
        this.recording = false;
        FrameLayout frameLayout = this.recLayer;
        this.recLayer = null;
        this.recTip = null;
        this.ui.post(new r(this, frameLayout, 5));
        setMarksHidden(false);
        showBallIcon();
        if (this.panel == null && this.sheet == null) {
            openPanel();
        }
        int size = this.recBuf.size();
        if (!z2 || size <= 0) {
            this.recBuf.clear();
            str = z2 ? "No actions captured" : "Recording cancelled";
        } else {
            String strSaveRecordProfile = saveRecordProfile(this.recBuf);
            synchronized (this.acts) {
                this.acts.addAll(this.recBuf);
                this.selected = this.acts.size() - 1;
            }
            this.recBuf.clear();
            save();
            refreshMarks();
            refreshInfo();
            str = "Recording complete — saved as " + strSaveRecordProfile + "(" + size + "  actions)";
        }
        toast(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void flashPoint(FrameLayout frameLayout, int i, int i2) {
        View view = new View(this);
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(-50384);
        view.setBackground(gradientDrawable);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(dp(18.0f), dp(18.0f));
        layoutParams.leftMargin = i - dp(9.0f);
        layoutParams.topMargin = i2 - dp(9.0f);
        frameLayout.addView(view, layoutParams);
        this.ui.postDelayed(new RunnableC0014o(this, frameLayout, view, 2), 500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String fmtLoop(int i) {
        return i <= 0 ? "∞" : String.valueOf(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String fmtScale(float f) {
        StringBuilder sb = new StringBuilder();
        int i = (int) f;
        sb.append(f == ((float) i) ? String.valueOf(i) : String.valueOf(f));
        sb.append("x");
        return sb.toString();
    }

    public static H getAct(int i) {
        RootFloatService rootFloatService = INSTANCE;
        if (rootFloatService == null) {
            return null;
        }
        synchronized (rootFloatService.acts) {
            if (i >= 0) {
                if (i < rootFloatService.acts.size()) {
                    return rootFloatService.acts.get(i);
                }
            }
            return null;
        }
    }

    public static int globalInterval() {
        RootFloatService rootFloatService = INSTANCE;
        if (rootFloatService == null) {
            return 500;
        }
        return rootFloatService.interval;
    }

    public void hideBallIcon() {
        RunnableC0016q runnableC0016q = new RunnableC0016q(this, 2);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnableC0016q.run();
        } else {
            this.ui.post(runnableC0016q);
        }
    }

    public void initMarks() {
        if (this.marksView != null) {
            return;
        }
        J j = new J(this, this);
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-1, -1, 2038, 280, -3);
        layoutParams.gravity = 8388659;
        try {
            this.wm.addView(j, layoutParams);
            this.marksView = j;
            j.setAlpha(this.showMarks ? 1.0f : 0.0f);
        } catch (Throwable unused) {
        }
    }

    public static boolean isConnected() {
        return INSTANCE != null;
    }

    public static boolean isRunning() {
        return INSTANCE != null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void liveLine(int i, int i2, int i3, int i4, int i5) {
        I i6 = this.lineMap.get(Integer.valueOf(i));
        WindowManager.LayoutParams layoutParams = this.lineLpMap.get(Integer.valueOf(i));
        if (i6 == null || layoutParams == null) {
            return;
        }
        int iDp = dp(3.0f);
        int iMin = Math.min(i2, i4);
        int iMin2 = Math.min(i3, i5);
        int i7 = iDp * 2;
        int iMax = Math.max(dp(12.0f), Math.abs(i4 - i2) + i7);
        int iMax2 = Math.max(dp(12.0f), Math.abs(i5 - i3) + i7);
        int i8 = iMin - iDp;
        layoutParams.x = i8;
        int i9 = iMin2 - iDp;
        layoutParams.y = i9;
        layoutParams.width = iMax;
        layoutParams.height = iMax2;
        i6.b = i2 - i8;
        i6.c = i3 - i9;
        i6.d = i4 - i8;
        i6.e = i5 - i9;
        i6.invalidate();
        try {
            this.wm.updateViewLayout(i6, layoutParams);
        } catch (Throwable unused) {
        }
    }

    public void load() {
        List<H> list = this.acts;
        H h = null;
        this.interval = this.sp.getInt("interval", 500);
        this.showMarks = this.sp.getBoolean("showMarks", true);
        this.execMode = this.sp.getInt("execMode", 0);
        this.injectMode = this.sp.getInt("injectMode", 0); // [WAVE4] injection mode (0 AUTO / 1 Shizuku / 3 a11y)
        this.speedScale = this.sp.getFloat("speedScale", 1.0f);
        this.loopTotal = this.sp.getInt("loopTotal", 0);
        this.correctOffset = this.sp.getBoolean("correctOffset", false);
        this.offsetX = this.sp.getInt("offsetX", 0);
        this.offsetY = this.sp.getInt("offsetY", 0);
        String string = this.sp.getString("acts", "");
        this.ui.post(new RunnableC0016q(this, 11));
        // [WAVE5] B5/B12: one tolerant parser (version tag + 10/9/7/5 fields; malformed entries skipped).
        List<ProfileCodec.Action> parsed = ProfileCodec.decode(string);
        synchronized (this.acts) {
            this.acts.clear();
            for (ProfileCodec.Action act : parsed) {
                this.acts.add(new H(act.v[0], act.v[1], act.v[2], act.v[3], act.v[4], act.v[5], act.v[6], act.v[7], act.v[8]));
            }
        }
        migrateRecordingsOnce(); // [WAVE7] make the user's legacy combos loop
    }

    /** [WAVE7] one-shot migration flag (stored in the "tap" prefs). */
    private static final String REC_LOOP_MIGRATED = "recLoopMigrated_v1";

    /**
     * [WAVE7] Migrate legacy recorded combos ONCE so they loop instead of playing a single cycle.
     * Legacy recordings were written as {@code scale#1#acts} (1 = the implicit "play once" default);
     * new recordings use {@code scale#0#acts} (0 = run forever, matching the app's count convention).
     * The action body is never touched (only the loop field), so no saved data is lost or corrupted.
     * Runs once, guarded by {@link #REC_LOOP_MIGRATED}.
     */
    private void migrateRecordingsOnce() {
        try {
            if (this.sp.getBoolean(REC_LOOP_MIGRATED, false)) {
                return;
            }
            android.content.SharedPreferences.Editor ed = this.sp.edit();
            boolean changed = false;
            for (String name : recNames()) {
                String cur = this.sp.getString("rec_" + name, "");
                if (cur == null || cur.length() == 0) {
                    continue;
                }
                String[] parts = cur.split("#", 3);
                if (parts.length < 3) {
                    continue; // legacy 2-part form → leave untouched rather than risk corruption
                }
                try {
                    if (Integer.parseInt(parts[1].trim()) == 1) {
                        ed.putString("rec_" + name, parts[0] + "#0#" + parts[2]);
                        changed = true;
                    }
                } catch (Throwable ignored) {
                    // unparsable loop field → leave the recording exactly as-is
                }
            }
            ed.putBoolean(REC_LOOP_MIGRATED, true).apply();
            if (changed) {
                Log.i("WhaleGuard", "RootFloatService: migrated legacy rec_* combos to loop=∞");
            }
        } catch (Throwable ignored) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadProfile(String str) {
        String string = this.sp.getString("prof_" + str, "");
        ArrayList arrayList = new ArrayList();
        // [WAVE5] B5/B12: tolerant shared parser — loads profiles saved by either host (10-field
        // tagged) or the old 9/7/5-field form, without dropping entries or crashing.
        for (ProfileCodec.Action act : ProfileCodec.decode(string)) {
            arrayList.add(new H(act.v[0], act.v[1], act.v[2], act.v[3], act.v[4], act.v[5], act.v[6], act.v[7], act.v[8]));
        }
        synchronized (this.acts) {
            this.acts.clear();
            this.acts.addAll(arrayList);
        }
        save();
        refreshMarks();
        refreshInfo();
        closeProfiles();
        toast("Loaded " + str + "(" + arrayList.size() + "  actions)");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadRecordProfile(String str) {
        String string = this.sp.getString("rec_" + str, "");
        if (string == null || string.length() == 0) {
            return;
        }
        String[] strArrSplit = string.split("#", 3);
        if (strArrSplit.length < 3) {
            return;
        }
        try {
            this.speedScale = Float.parseFloat(strArrSplit[0]);
            this.loopTotal = Integer.parseInt(strArrSplit[1]);
        } catch (Throwable unused) {
        }
        ArrayList arrayList = new ArrayList();
        // [WAVE5] B5/B12: tolerant shared parser for the recorded body (tagged 10-field or legacy).
        for (ProfileCodec.Action act : ProfileCodec.decode(strArrSplit[2])) {
            arrayList.add(new H(act.v[0], act.v[1], act.v[2], act.v[3], act.v[4], act.v[5], act.v[6], act.v[7], act.v[8]));
        }
        synchronized (this.acts) {
            this.acts.clear();
            this.acts.addAll(arrayList);
            this.selected = this.acts.size() - 1;
        }
        save();
        refreshMarks();
        refreshInfo();
        closeRecParams();
        toast("Loaded " + str + "(" + arrayList.size() + "  actions)");
    }

    public String loopText() {
        int i = this.loopTotal;
        return i <= 0 ? "∞" : String.valueOf(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long minGap(int i) {
        if (i == 0) {
            return 90L;
        }
        if (i == 1) {
            return 340L;
        }
        if (i == 2) {
            return 260L;
        }
        if (i != 3) {
            return i != 4 ? 60L : 10150L;
        }
        return 820L;
    }

    public String modeText() {
        // [WAVE4] Root removed: report the live injection backend instead of the old Root/Accessibility flag.
        return injectModeLabel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveAct(int i, int i2, int i3, int i4) {
        synchronized (this.acts) {
            if (i >= 0) {
                if (i < this.acts.size()) {
                    H h = this.acts.get(i);
                    if (h.a == 1 && i2 == 1) {
                        h.d = i3;
                        h.e = i4;
                    } else {
                        h.b = i3;
                        h.c = i4;
                    }
                    save();
                    refreshMarks();
                    refreshInfo();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int nextLoop(int i) {
        int[] iArr;
        int i2;
        int i3 = 0;
        do {
            iArr = this.LOOPS;
            if (i3 >= iArr.length) {
                return 0;
            }
            i2 = iArr[i3];
            i3++;
        } while (i2 != i);
        return iArr[i3 % iArr.length];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public float nextScale(float f) {
        int i = 0;
        while (true) {
            float[] fArr = this.SCALES;
            if (i >= fArr.length) {
                return fArr[fArr.length - 1];
            }
            if (Math.abs(fArr[i] - f) < 0.01f) {
                float[] fArr2 = this.SCALES;
                return fArr2[(i + 1) % fArr2.length];
            }
            i++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openEdit(int i) {
        openPointPanel(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openMenu() {
        if (this.menu != null) {
            return;
        }
        syncTheme();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(855638016);
        int i = 4;
        frameLayout.setOnClickListener(new C(this, i));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(P_CARD, 22.0f, P_BORDER));
        linearLayout.setPadding(dp(6.0f), dp(10.0f), dp(6.0f), dp(10.0f));
        frameLayout.addView(cardScroll(linearLayout, 300.0f));
        TextView textView = new TextView(this);
        textView.setText("Choose a feature to add");
        textView.setTextSize(16.0f);
        textView.setTextColor(P_TXT);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setPadding(dp(16.0f), dp(6.0f), dp(16.0f), dp(10.0f));
        linearLayout.addView(textView);
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        scrollView.addView(linearLayout2);
        int i2 = 0;
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, -2));
        int i3 = 2;
        int[] iArr = {0, 1, 2, 3};
        while (i2 < i) {
            int i4 = iArr[i2];
            TextView textView2 = new TextView(this);
            textView2.setText(NAMES[iArr[i2]]);
            textView2.setTextSize(15.0f);
            textView2.setTextColor(P_TXT);
            textView2.setPadding(dp(18.0f), dp(14.0f), dp(18.0f), dp(14.0f));
            textView2.setOnClickListener(new ViewOnClickListenerC0021w(this, i4, i3));
            linearLayout2.addView(textView2, new LinearLayout.LayoutParams(-1, -2));
            i2++;
            i = 4;
        }
        TextView textView3 = new TextView(this);
        textView3.setText("Cancel");
        textView3.setTextSize(15.0f);
        textView3.setTextColor(P_ACCENT);
        textView3.setTypeface(Typeface.DEFAULT_BOLD);
        textView3.setGravity(17);
        textView3.setPadding(dp(18.0f), dp(12.0f), dp(18.0f), dp(16.0f));
        textView3.setOnClickListener(new C(this, 5));
        linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
        WindowManager.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
        layoutParamsOverlayParams.flags &= -9;
        this.menu = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParamsOverlayParams);
            popIn(linearLayout);
            fadeIn(frameLayout);
        } catch (Throwable unused) {
            this.menu = null;
            toast("Can't open the menu — add a tap instead");
            addAct(0, 0, 0, 0, 0);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* ===================== [WAVE6] redesigned floating panel (responsive) ===================== */
    // [V5] Dynamic palette synced with ThemePalette (supports Auto / Light / Dark across ALL sections).
    private int P_CARD = -1;            // #FFFFFF
    private int P_BORDER = -1512206;    // #E8ECF2
    private int P_TXT = -15658216;      // #111318
    private int P_SUB = 0xFF5F6672;     // #5F6672
    private int P_HINT = 0xFF5F6672;    // #5F6672
    private int P_ACCENT = -15047937;   // #1A62FF
    private int P_GREEN = 0xFF0A7D4A;   // #0A7D4A
    private int P_RED = 0xFFD92D20;     // #D92D20
    private int P_CHIP = -854793;       // #F2F4F7
    private int P_ROW = -526086;        // #F7F8FA
    private int P_ROWSEL = -1774081;    // #E4EDFF
    private int P_DANGER_BG = -136984;  // #FDE8E8
    private int P_PURPLE = -8630785;    // #7C4DFF

    private void syncTheme() {
        ThemePalette tp = ThemePalette.of(this);
        this.P_CARD = tp.surface;
        this.P_BORDER = tp.border;
        this.P_TXT = tp.txt;
        this.P_SUB = tp.sub;
        this.P_HINT = tp.sub;
        this.P_ACCENT = tp.accent;
        this.P_GREEN = tp.green;
        this.P_RED = tp.red;
        this.P_CHIP = tp.chip;
        this.P_ROW = tp.surface2;
        this.P_ROWSEL = tp.accentSoft;
        this.P_DANGER_BG = tp.redSoft;
    }
    private static final float PANEL_MAX_W_DP = 280f;      // [WAVE8] portrait strip outer width (TWO slim rows)
    private static final float PANEL_LAND_MAX_W_DP = 500f; // [WAVE8] landscape single-row strip width cap
    private static final float PANEL_MARGIN_DP = 12f;
    private static final float TOUCH_DP = 48f;

    /** Small text factory (same shape as MainActivity.tv). */
    public TextView tv(String str, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(str);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    /** Rounded, single-line status pill (the mode chip). */
    private TextView pillChip(String str, int bg, int fg) {
        TextView t = tv(str, 10.5f, fg, true);
        t.setGravity(17);
        t.setSingleLine(true);
        t.setPadding(dp(9.0f), 0, dp(9.0f), 0);
        t.setBackground(round(bg, 15.0f));
        return t;
    }

    private TextView sectionTitle(String str) {
        TextView t = tv(str, 13.0f, P_SUB, true);
        t.setLetterSpacing(0.05f);
        return t;
    }

    private View hairline() {
        View v = new View(this);
        v.setBackgroundColor(P_BORDER);
        return v;
    }

    private LinearLayout buttonRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        return row;
    }

    private LinearLayout.LayoutParams pad8() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8.0f);
        return p;
    }

    private LinearLayout.LayoutParams sized8() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(48.0f));
        p.topMargin = dp(8.0f);
        return p;
    }

    /**
     * [WAVE7] Build + show the COMPACT floating strip (the centrepiece of this wave). Portrait is a
     * slim ~248dp-wide 3-row card; landscape is the SAME strip as one horizontal ~60dp toolbar row.
     * It carries only the run-critical controls (play/stop, live counter, interval −/+, add-target,
     * record, marks, delete-last, settings, more, collapse). Everything "heavy" lives in the ⚙ sheet
     * ({@link #openSheet}). Its window size/position is measured and clamped from the real display
     * metrics (see {@link #layoutPanel}); it never grows tall and never scrolls.
     */
    public void openPanel() {
        if (this.panel != null) {
            return;
        }
        // [WAVE9] S1: remove any leftover full-screen pick/record layer before the strip opens, so it
        // can never sit above the strip and swallow the Stop press.
        dropCaptureLayers();
        if (this.sheet != null) {
            closeSheet();
        }
        closeMenu();
        OverlayBounds b = refreshBounds();
        this.stripLandscape = b.landscape();
        this.panel = buildStrip(this.stripLandscape, b);
        this.panelLp = null;
        layoutPanel(true);
        if (this.panel != null) {
            popIn(this.panel);
            hideBallIcon();
            refreshInfo();
        }
    }

    /* ---------- [WAVE7] strip construction ---------- */

    private LinearLayout buildStrip(boolean land, OverlayBounds b) {
        ThemePalette tp = ThemePalette.of(this);
        int bgColor = ThemePalette.withOverlayAlpha(this, tp.surface);
        LinearLayout strip = new LinearLayout(this);
        strip.setBackground(roundStroke(bgColor, 18.0f, tp.border));
        strip.setGravity(16);
        if (land) {
            // [V4] landscape: compact single-row toolbar with ThemePalette + VectorDrawables.
            strip.setOrientation(0);
            strip.setPadding(dp(8.0f), dp(8.0f), dp(8.0f), dp(8.0f));
            addStripLandscape(strip, b);
        } else {
            // [V4] portrait: vertical edge-docked sidebar rail matching the approved mockup.
            strip.setOrientation(1);
            strip.setPadding(dp(6.0f), dp(8.0f), dp(6.0f), dp(8.0f));
            boolean dockRight = this.sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true);
            float r = dp(18.0f);
            float[] radii = dockRight
                    ? new float[]{r, r, 0f, 0f, 0f, 0f, r, r}
                    : new float[]{0f, 0f, r, r, r, r, 0f, 0f};
            android.graphics.drawable.GradientDrawable railBg = new android.graphics.drawable.GradientDrawable();
            railBg.setColor(bgColor);
            railBg.setCornerRadii(radii);
            railBg.setStroke(dp(1.0f), tp.border);
            strip.setBackground(railBg);
            addSidebarRail(strip, tp, dockRight);
        }
        return strip;
    }

    /** [V4] Vertical edge-docked sidebar rail matching panel-mock-v2.html. */
    /** [V4] Live reference to the vertical sidebar rail's Play/Pause icon button. */
    private android.widget.ImageButton railPlayBtn;

    private void addSidebarRail(LinearLayout rail, ThemePalette tp, boolean dockRight) {
        rail.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        boolean anyRunning = RunState.isAnyRunning();
        boolean paused = PauseController.isPaused();
        int playIcon = (anyRunning && !paused) ? R.drawable.ic_pause : R.drawable.ic_play;
        int playBg = paused ? tp.amber : tp.green;
        android.widget.ImageButton playPause = vectorBtn(playIcon, paused ? "Resume" : (anyRunning ? "Pause" : "Start"), playBg, 0xFFFFFFFF, v -> {
            HapticHelper.tick(v);
            if (!RunState.isAnyRunning()) {
                startTap();
            } else {
                PauseController.toggle();
                toast(PauseController.isPaused() ? "Paused" : "Resumed");
                startForegroundSafe();
            }
            refreshPlayButton();
            refreshInfo();
        });
        this.railPlayBtn = playPause;
        rail.addView(playPause, railBtnLp(0));

        View stopBtn = vectorBtn(R.drawable.ic_stop, "Stop", tp.red, 0xFFFFFFFF, v -> {
            HapticHelper.confirm(v);
            stopTap(true);
            refreshInfo();
        });
        rail.addView(stopBtn, railBtnLp(6));

        TextView countTv = tv(this.tapCount + "×", 11.0f, tp.sub, true);
        countTv.setGravity(17);
        countTv.setSingleLine(true);
        this.stripCounterTv = countTv;
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(44.0f), dp(22.0f));
        clp.topMargin = dp(4.0f);
        rail.addView(countTv, clp);

        View sep = new View(this);
        sep.setBackgroundColor(tp.border);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(24.0f), dp(1.0f));
        slp.topMargin = dp(4.0f);
        slp.bottomMargin = dp(2.0f);
        rail.addView(sep, slp);

        View addBtn = vectorBtn(R.drawable.ic_add_target, "Add target", tp.chip, tp.txt, v -> {
            HapticHelper.tick(v);
            openMenu();
        });
        rail.addView(addBtn, railBtnLp(4));

        View tuneBtn = vectorBtn(R.drawable.ic_sliders, "Settings", tp.chip, tp.txt, v -> {
            HapticHelper.tick(v);
            openSheet();
        });
        rail.addView(tuneBtn, railBtnLp(6));

        View moreBtn = vectorBtn(R.drawable.ic_more_horiz, "More", tp.chip, tp.txt, v -> {
            HapticHelper.tick(v);
            openMore();
        });
        rail.addView(moreBtn, railBtnLp(6));

        View collapseBtn = vectorBtn(
                dockRight ? R.drawable.ic_chevron_right : R.drawable.ic_chevron_left,
                "Collapse sidebar", 0x00000000, tp.sub, v -> {
                    HapticHelper.tick(v);
                    closePanel();
                });
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(dp(40.0f), dp(30.0f));
        xlp.topMargin = dp(4.0f);
        rail.addView(collapseBtn, xlp);
    }

    private LinearLayout.LayoutParams railBtnLp(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f));
        if (topDp > 0) {
            lp.topMargin = dp((float) topDp);
        }
        return lp;
    }

    /** Row 1 (portrait) / leading group (landscape): vector play/stop · live counter · vector close. */
    private void addPlayRow(LinearLayout row, boolean compact) {
        boolean any = RunState.isAnyRunning();
        boolean paused = PauseController.isPaused();
        int playIcon = (any && !paused) ? R.drawable.ic_pause : R.drawable.ic_play;
        int playBg = paused ? ThemePalette.of(this).amber : P_GREEN;
        android.widget.ImageButton play = vectorBtn(playIcon, paused ? "Resume" : (any ? "Pause" : "Start"), playBg, 0xFFFFFFFF, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                HapticHelper.tick(v);
                Log.i("WhaleStop", "root strip press: own=" + running
                        + " any=" + RunState.isAnyRunning()
                        + " running=" + RunState.runningHosts()
                        + " worker=" + RunState.workerState(worker));
                if (RunState.isAnyRunning()) {
                    stopTap(true);
                } else {
                    startTap();
                }
                refreshInfo();
            }
        });
        row.addView(play, new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f)));
        this.railPlayBtn = play;

        TextView counter = tv(counterText(), 12.0f, P_TXT, true);
        counter.setGravity(17);
        counter.setSingleLine(true);
        counter.setEllipsize(android.text.TextUtils.TruncateAt.END);
        counter.setContentDescription("Taps and elapsed time");
        this.stripCounterTv = counter;
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(compact ? dp(112.0f) : 0, dp(48.0f), compact ? 0.0f : 1.0f);
        clp.leftMargin = dp(4.0f);
        row.addView(counter, clp);

        View close = vectorBtn(R.drawable.ic_close, "Collapse sidebar", P_CHIP, P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closePanel();
            }
        });
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f));
        xlp.leftMargin = dp(4.0f);
        row.addView(close, xlp);
    }

    /** Row 2 (portrait) / trailing group (landscape): − [interval] + then the shared icon tail. */
    private void addIntervalRow(LinearLayout row, boolean compact, OverlayBounds b) {
        View minus = vectorBtn(R.drawable.ic_minus, "Decrease interval by 100 ms", P_CHIP, P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nudgeInterval(-100);
            }
        });
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f));
        if (compact) {
            mlp.leftMargin = dp(4.0f);
        }
        row.addView(minus, mlp);

        TextView val = tv(this.interval + " ms", 13.0f, P_TXT, true);
        val.setGravity(17);
        val.setSingleLine(true);
        val.setBackground(round(P_CHIP, 12.0f));
        val.setContentDescription("Interval between actions");
        this.stripIntervalTv = val;
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(compact ? dp(56.0f) : 0, dp(48.0f), compact ? 0.0f : 1.0f);
        vlp.leftMargin = dp(4.0f);
        vlp.rightMargin = dp(4.0f);
        row.addView(val, vlp);

        View plus = vectorBtn(R.drawable.ic_plus, "Increase interval by 100 ms", P_CHIP, P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nudgeInterval(100);
            }
        });
        row.addView(plus, new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f)));

        addTrailingIcons(row, compact, b);
    }

    /**
     * [WAVE8] The trailing icon group, shared by BOTH orientations so the exposed control SET and
     * ORDER are identical: with room it is [＋ Add target][⚙ Settings]; when the usable width is too
     * small those two collapse into a single ⋯ More (which re-exposes Add target / Settings… /
     * Record a combo / markers / Close) so nothing becomes unreachable in either orientation. The
     * primary controls — ▶/■ · counter · ✕ · − [ms] + — are never overflowed, so the strip stays slim.
     */
    private void addTrailingIcons(LinearLayout row, boolean land, OverlayBounds b) {
        // content width (px) required to keep ＋ and ⚙ inline:
        //   portrait row 2: 48 +4+ 56 +4+ 48 +4+ 48 +4+ 48 = 264
        //   landscape row : 48 +4+ 112 +4+ 48 +4+ 48 +4+ 56 +4+ 48 +4+ 48 +4+ 48 = 484
        int need = land ? 484 : 264;
        if (stripContentFits(land, b, need)) {
            View add = vectorBtn(R.drawable.ic_add_target, "Add a target", P_ACCENT, P_CARD, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMenu();
                }
            });
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f));
            alp.leftMargin = dp(4.0f);
            row.addView(add, alp);

            View gear = vectorBtn(R.drawable.ic_sliders, "Settings", P_CHIP, P_TXT, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSheet();
                }
            });
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f));
            glp.leftMargin = dp(4.0f);
            row.addView(gear, glp);
        } else {
            View more = vectorBtn(R.drawable.ic_more_horiz, "More", P_CHIP, P_TXT, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openMore();
                }
            });
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(48.0f), dp(48.0f));
            mlp.leftMargin = dp(4.0f);
            row.addView(more, mlp);
        }
    }

    /** True when the strip's usable content width can hold {@code needDp} of controls (see layout). */
    private boolean stripContentFits(boolean land, OverlayBounds b, int needDp) {
        int margin = dp(PANEL_MARGIN_DP);
        int avail = (b == null) ? Integer.MAX_VALUE : Math.max(dp(160.0f), b.width - 2 * margin);
        int design = dp(land ? PANEL_LAND_MAX_W_DP : PANEL_MAX_W_DP);
        int maxW = Math.min(design, avail);
        return (maxW - dp(16.0f)) >= dp(needDp);
    }

    /** Landscape: the SAME control sequence as portrait, flattened onto ONE thin toolbar row. */
    private void addStripLandscape(LinearLayout strip, OverlayBounds b) {
        addPlayRow(strip, true);          // ▶/■ · counter · ✕ collapse
        addIntervalRow(strip, true, b);   // − [ms] + and the trailing ＋ ⚙ (or ⋯ overflow)
    }

    /** A square, ≥48dp icon button built from a Unicode glyph (no XML, no new deps). */
    private TextView iconBtn(String glyph, String desc, int fg, View.OnClickListener l) {
        TextView t = tv(glyph, 17.0f, fg, true);
        t.setGravity(17);
        t.setContentDescription(desc);
        t.setSingleLine(true);
        t.setBackground(round(P_CHIP, 12.0f));
        t.setOnClickListener(l);
        return t;
    }

    /** [V2] Crisp VectorDrawable ImageButton (replaces emoji/Unicode glyphs in the strip). */
    private android.widget.ImageButton vectorBtn(int resId, String desc, int bg, int fg, View.OnClickListener l) {
        android.widget.ImageButton b = new android.widget.ImageButton(this);
        b.setImageDrawable(ThemePalette.tintedIcon(this, resId, fg));
        b.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        b.setPadding(dp(13.0f), dp(13.0f), dp(13.0f), dp(13.0f));
        b.setBackground(round(bg, 12.0f));
        b.setContentDescription(desc);
        b.setOnClickListener(l);
        return b;
    }

    /* ---------- [WAVE7] the ⚙ settings sheet (all heavy controls) ---------- */

    /**
     * Open the on-demand settings sheet. It is a centred, clamped card (with ONE outer ScrollView so
     * it can never exceed the screen) that holds the full action list (edit + delete), the Speed &amp;
     * timing steppers (plus the new Loop control), Profiles and Options — i.e. everything that used to
     * live in the always-on panel. Opened only from the strip's ⚙ .
     */
    private void closeSheetNow() {
        FrameLayout frameLayout = this.sheet;
        this.sheet = null;
        this.sheetCard = null;
        this.info = null;
        this.listBox = null;
        this.panelScroll = null;
        this.panelBody = null;
        this.panelColA = null;
        this.panelColB = null;
        if (frameLayout != null) {
            try {
                this.wm.removeViewImmediate(frameLayout);
            } catch (Throwable ignored) {
                try { this.wm.removeView(frameLayout); } catch (Throwable ignored2) {}
            }
        }
    }

    public void openSheet() {
        if (this.sheet != null) {
            return;
        }
        openSheetInternal(true);
    }

    private void openSheetInternal(boolean animate) {
        syncTheme();
        if (this.panel != null) {
            closePanel();
        }
        closeMenu();
        refreshBounds();

        ThemePalette tp = ThemePalette.of(this);
        int sheetBg = ThemePalette.withOverlayAlpha(this, tp.surface);
        FrameLayout layer = new FrameLayout(this);
        layer.setBackgroundColor(tp.dark ? 0x99000000 : 0x66111318);
        layer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheetToStrip();
            }
        });
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setBackground(roundStroke(sheetBg, 20.0f, tp.border));
        card.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(16.0f));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // swallow taps so they don't fall through to the dim backdrop
            }
        });

        // ---- header: title + subtitle + mode chip + vector close ----
        LinearLayout header = buttonRow();
        header.setGravity(16);
        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(1);
        titleWrap.addView(tv("Whale Settings", 16.0f, tp.txt, true));
        TextView subTitle = tv("Humanizer · Profiles · Overlay", 11.5f, tp.sub, false);
        titleWrap.addView(subTitle);
        header.addView(titleWrap, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView chip = pillChip(modeChipText(), tp.accentSoft, tp.accent);
        chip.setTag("modeChip");
        LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(-2, dp(28.0f));
        chipLp.rightMargin = dp(6.0f);
        header.addView(chip, chipLp);
        View close = vectorBtn(R.drawable.ic_close, "Close settings", tp.chip, tp.txt, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeSheetToStrip();
            }
        });
        header.addView(close, new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f)));
        card.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // ---- [V4] 2x2 Quick-Tune Grid (matching panel-mock-v2.html) ----
        LinearLayout qtRow1 = buttonRow();
        LinearLayout.LayoutParams qt1Lp = new LinearLayout.LayoutParams(-1, -2);
        qt1Lp.topMargin = dp(12.0f);
        LinearLayout boxTheme = sheetStatBox(tp, "Theme", themeLabel(), v -> {
            int next = (this.sp.getInt(ThemePalette.PREF_THEME, 0) + 1) % 3;
            this.sp.edit().putInt(ThemePalette.PREF_THEME, next).apply();
            SidebarUi.updateSide(this, this.ball, this.sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true));
            closeSheetNow();
            openSheetInternal(false);
        });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        b1Lp.rightMargin = dp(8.0f);
        qtRow1.addView(boxTheme, b1Lp);

        com.lcs.tapper.human.HumanizerPreset curPreset = com.lcs.tapper.human.HumanizerPreset.fromId(
                this.sp.getInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, 2));
        LinearLayout boxHuman = sheetStatBox(tp, "Humanizer", curPreset.label, v -> {
            com.lcs.tapper.human.HumanizerPreset next = curPreset.next();
            this.sp.edit().putInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, next.id).apply();
            closeSheetNow();
            openSheetInternal(false);
        });
        qtRow1.addView(boxHuman, new LinearLayout.LayoutParams(0, -2, 1.0f));
        card.addView(qtRow1, qt1Lp);

        // Live opacity slider inside the Settings sheet
        int curAlpha = Math.max(40, Math.min(100, this.sp.getInt(ThemePalette.PREF_OPACITY, 96)));
        LinearLayout opBox = new LinearLayout(this);
        opBox.setOrientation(1);
        opBox.setBackground(roundStroke(tp.surface2, 14.0f, tp.border));
        opBox.setPadding(dp(12.0f), dp(9.0f), dp(12.0f), dp(8.0f));
        LinearLayout.LayoutParams opLp = new LinearLayout.LayoutParams(-1, -2);
        opLp.topMargin = dp(8.0f);
        final TextView opLabel = tv("Overlay opacity · " + curAlpha + "%", 11.5f, tp.sub, true);
        opBox.addView(opLabel);
        android.widget.SeekBar opSeek = new android.widget.SeekBar(this);
        opSeek.setMax(60);
        opSeek.setProgress(curAlpha - 40);
        opSeek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                int pct = 40 + progress;
                opLabel.setText("Overlay opacity · " + pct + "%");
                if (fromUser) {
                    sp.edit().putInt(ThemePalette.PREF_OPACITY, pct).apply();
                    card.setBackground(roundStroke(ThemePalette.withOverlayAlpha(RootFloatService.this, tp.surface), 20.0f, tp.border));
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                SidebarUi.updateSide(RootFloatService.this, RootFloatService.this.ball, sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true));
            }
        });
        opBox.addView(opSeek, new LinearLayout.LayoutParams(-1, -2));
        card.addView(opBox, opLp);

        // ---- status line ----
        TextView status = tv("", 12.0f, tp.sub, false);
        status.setTag("status");
        this.info = status;
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = dp(8.0f);
        card.addView(status, statusLp);

        // ---- body (single column; the outer cardScroll does the scrolling) ----
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(1);
        this.panelBody = body;
        this.panelColA = null;
        this.panelColB = null;
        this.panelScroll = null;
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(-1, -2);
        bodyLp.topMargin = dp(8.0f);
        card.addView(body, bodyLp);

        buildActionsSection(body);
        buildSpeedSection(body);
        buildProfilesSection(body);
        buildOptionsSection(body);

        layer.addView(cardScroll(card, 360.0f));
        this.sheet = layer;
        this.sheetCard = card;
        try {
            this.wm.addView(layer, overlayParams(-1, -1, 8388659, 0, 0));
            if (animate) {
                popIn(card);
                fadeIn(layer);
            }
        } catch (Throwable th) {
            this.sheet = null;
            this.sheetCard = null;
            toast("Can't open the settings sheet");
        }
        refreshInfo();
    }

    private String themeLabel() {
        int t = this.sp.getInt(ThemePalette.PREF_THEME, 0);
        return t == 2 ? "Dark" : t == 1 ? "Light" : "Auto";
    }

    private LinearLayout sheetStatBox(ThemePalette tp, String k, String v, View.OnClickListener l) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        box.setBackground(roundStroke(tp.surface2, 14.0f, tp.border));
        box.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        box.addView(tv(k, 11.0f, tp.sub, true));
        TextView val = tv(v, 14.5f, tp.txt, true);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-2, -2);
        vlp.topMargin = dp(2.0f);
        box.addView(val, vlp);
        box.setOnClickListener(l);
        return box;
    }

    /* ---------- [WAVE7] tiny "more" overflow menu (destructive / excess actions) ---------- */

    private void openMore() {
        if (this.menu != null) {
            return;
        }
        syncTheme();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(855638016);
        frameLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
            }
        });
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setBackground(round(P_CARD, 16.0f));
        card.setPadding(dp(4.0f), dp(8.0f), dp(4.0f), dp(8.0f));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
            }
        });
        TextView head = tv("More", 12.0f, P_SUB, true);
        head.setPadding(dp(14.0f), dp(4.0f), dp(14.0f), dp(6.0f));
        card.addView(head);
        // [WAVE8] ⋯ More is the OVERFLOW surface: it appears only when the strip row is too narrow to
        // keep ＋ and ⚙ inline, and it re-exposes exactly those two plus the secondary actions, so
        // nothing is ever unreachable. Deletion lives only in the ⚙ sheet, so it is not listed here.
        card.addView(moreRow("＋   Add a target", P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                openMenu();
            }
        }));
        card.addView(moreRow("⚙   Settings…", P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                openSheet();
            }
        }));
        card.addView(moreRow("●   Record a combo", P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                closePanel();
                startRecording();
            }
        }));
        card.addView(moreRow(this.showMarks ? "◉   Hide markers" : "◌   Show markers", P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                toggleMarks();
            }
        }));
        // [WAVE10] the ⋯ More "Close the clicker" is a duplicate of the ⚙ sheet's Options row; both
        // now route through the single closeAppNow() teardown (this used to only stopSelf()).
        card.addView(moreRow("Close the clicker", P_TXT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
                closeAppNow();
            }
        }));
        frameLayout.addView(cardScroll(card, 260.0f));
        WindowManager.LayoutParams lp = overlayParams(-1, -1, 8388659, 0, 0);
        lp.flags &= -9;
        this.menu = frameLayout;
        try {
            this.wm.addView(frameLayout, lp);
            popIn(card);
            fadeIn(frameLayout);
        } catch (Throwable th) {
            this.menu = null;
        }
    }

    private Button moreRow(String text, int color, View.OnClickListener l) {
        Button b = btn(text, P_CARD, color);
        b.setGravity(19);
        b.setPadding(dp(14.0f), 0, dp(14.0f), 0);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(48.0f));
        b.setLayoutParams(p);
        return b;
    }

    /* ---------- [WAVE7] small strip actions ---------- */

    private void nudgeInterval(int delta) {
        int v = Math.max(50, Math.min(20000, this.interval + delta));
        if (v == this.interval) {
            return;
        }
        this.interval = v;
        save();
        refreshMarks();
        refreshInfo();
    }

    private void deleteLast() {
        synchronized (this.acts) {
            if (!this.acts.isEmpty()) {
                this.acts.remove(this.acts.size() - 1);
            }
        }
        save();
        refreshMarks();
        refreshInfo();
    }

    private void toggleMarks() {
        this.showMarks = !this.showMarks;
        save();
        if (this.marksView != null) {
            this.marksView.setAlpha(this.showMarks && !this.marksHidden ? 1.0f : 0.0f);
        }
        refreshMarks();
        refreshInfo();
    }

    /** Step the run-loop count through {@link #LOOPS} (0 = ∞). */
    private void nudgeLoop(int dir) {
        int[] arr = this.LOOPS;
        int idx = 0;
        for (int i = 0; i < arr.length; i++) {
            if (arr[i] == this.loopTotal) {
                idx = i;
                break;
            }
        }
        idx = Math.max(0, Math.min(arr.length - 1, idx + dir));
        this.loopTotal = arr[idx];
        save();
        refreshInfo();
    }

    /** "128× · 02:14 · ∞" (or · 2/5 while a finite loop runs). */
    private String counterText() {
        long elapsed = this.running ? (System.currentTimeMillis() - this.runStartMs) : this.lastElapsedMs;
        long totalSec = Math.max(0L, elapsed) / 1000L;
        long mm = totalSec / 60L;
        long ss = totalSec % 60L;
        String t = (mm < 10 ? "0" : "") + mm + ":" + (ss < 10 ? "0" : "") + ss;
        String lp = this.loopTotal <= 0 ? "∞" : (Math.min(this.loopTotal, this.loopPass) + "/" + this.loopTotal);
        return this.tapCount + "× · " + t + " · " + lp;
    }

    private void updateCounter() {
        refreshPlayButton(); // [WAVE9] keep the strip button live with the global run state
        TextView c = this.stripCounterTv;
        if (c != null) {
            c.setText(this.stripLandscape ? counterText() : (this.tapCount + "×"));
        }
        // [WAVE8] keep the collapsed bubble's glyph/count live too
        View ballView = this.ball;
        if (ballView instanceof ViewGroup) {
            View label = ballView.findViewWithTag("ballLabel");
            if (label instanceof TextView) {
                ((TextView) label).setText(ballLabelText());
            }
        }
    }

    /** Reflect the run state on the collapsed bubble: green ring/badge running, grey idle. */
    /** Reflect the run state on the collapsed bubble: the 3dp ring + the glyph/count (no glow). */
    public void updateBallState() {
        SidebarUi.updateState(this, this.ball, RunState.isAnyRunning(), PauseController.isPaused());
    }

    /** Bubble centre: the run glyph + live tap count, e.g. "▶ 128" idle / "■ 128" running. */
    private String ballLabelText() {
        return (this.running ? "■ " : "▶ ") + this.tapCount;
    }

    /** 3dp state ring drawn on the bubble edge: green while running, neutral grey when idle. */
    private GradientDrawable ballRing() {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(0);
        d.setStroke(dp(3.0f), this.running ? P_GREEN : P_HINT);
        return d;
    }

    /** Rebuild the strip in place after an orientation change (portrait ↔ landscape layouts differ). */
    private void rebuildPanel() {
        LinearLayout old = this.panel;
        this.panel = null;
        this.panelLp = null;
        this.panelStartBtn = null;
        this.stripCounterTv = null;
        this.stripIntervalTv = null;
        if (old != null) {
            safeRemove(old);
        }
        openPanel();
    }

    /* ---------- sections ---------- */

    private void buildActionsSection(LinearLayout col) {
        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(1);
        sec.addView(sectionTitle("Actions"), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
        hintLp.topMargin = dp(2.0f);
        sec.addView(tv("Tap a row to edit · ✕ removes it", 11.0f, P_HINT, false), hintLp);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(1);
        this.listBox = box;
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(-1, -2);
        boxLp.topMargin = dp(8.0f);
        sec.addView(box, boxLp);
        LinearLayout row = buttonRow();
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = dp(8.0f);
        Button add = btn("+ Add action", P_ACCENT, P_CARD);
        add.setOnClickListener(new ViewOnClickListenerC0017s(this, 5));
        Button delLast = btn("Delete last", P_CHIP, P_TXT);
        delLast.setOnClickListener(new ViewOnClickListenerC0017s(this, 7));
        Button clear = btn("Clear", P_CHIP, P_RED);
        clear.setOnClickListener(new ViewOnClickListenerC0017s(this, 8));
        addCell(row, add);
        addCell(row, delLast);
        addCell(row, clear);
        sec.addView(row, rowLp);
        LinearLayout histRow = buttonRow();
        LinearLayout.LayoutParams histLp = new LinearLayout.LayoutParams(-1, -2);
        histLp.topMargin = dp(6.0f);
        Button undoBtn = btn("Undo", P_CHIP, P_TXT);
        undoBtn.setOnClickListener(v -> { HapticHelper.tick(v); undoLast(); });
        Button redoBtn = btn("Redo", P_CHIP, P_TXT);
        redoBtn.setOnClickListener(v -> { HapticHelper.tick(v); redoLast(); });
        addCell(histRow, undoBtn);
        addCell(histRow, redoBtn);
        sec.addView(histRow, histLp);
        col.addView(sec, new LinearLayout.LayoutParams(-1, -2));
    }

    private LinearLayout stepper(String label, String valueTag, String minusText, String plusText,
                                 int minusCase, int plusCase) {
        LinearLayout row = buttonRow();
        row.setGravity(16);
        row.addView(tv(label, 12.0f, P_SUB, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button minus = btn(minusText, P_CHIP, P_TXT);
        minus.setOnClickListener(new ViewOnClickListenerC0017s(this, minusCase));
        row.addView(minus, new LinearLayout.LayoutParams(dp(58.0f), dp(48.0f)));
        TextView val = tv("", 13.0f, P_TXT, true);
        val.setTag(valueTag);
        val.setGravity(17);
        val.setSingleLine(true);
        val.setBackground(round(P_CHIP, 12.0f));
        LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(dp(66.0f), dp(48.0f));
        valLp.leftMargin = dp(6.0f);
        valLp.rightMargin = dp(6.0f);
        row.addView(val, valLp);
        Button plus = btn(plusText, P_CHIP, P_TXT);
        plus.setOnClickListener(new ViewOnClickListenerC0017s(this, plusCase));
        row.addView(plus, new LinearLayout.LayoutParams(dp(58.0f), dp(48.0f)));
        return row;
    }

    private void buildSpeedSection(LinearLayout col) {
        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(1);
        sec.addView(sectionTitle("Speed & timing"), new LinearLayout.LayoutParams(-1, -2));
        TextView sum = tv("No action selected", 14.0f, P_TXT, true);
        sum.setTag("selSummary");
        LinearLayout.LayoutParams sumLp = new LinearLayout.LayoutParams(-1, -2);
        sumLp.topMargin = dp(6.0f);
        sec.addView(sum, sumLp);
        LinearLayout s1 = stepper("Speed", "scale", "-100", "+100", 15, 16);
        LinearLayout.LayoutParams s1Lp = new LinearLayout.LayoutParams(-1, -2);
        s1Lp.topMargin = dp(8.0f);
        sec.addView(s1, s1Lp);
        LinearLayout s2 = stepper("Count", "loop", "-1", "+1", 17, 18);
        LinearLayout.LayoutParams s2Lp = new LinearLayout.LayoutParams(-1, -2);
        s2Lp.topMargin = dp(8.0f);
        sec.addView(s2, s2Lp);
        // [WAVE7] Loop (run cycles): 0 = ∞. Bound to loopTotal (the value a recorded combo sets).
        LinearLayout s3 = buttonRow();
        s3.setGravity(16);
        s3.addView(tv("Loop (run cycles)", 12.0f, P_SUB, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button lminus = btn("−", P_CHIP, P_TXT);
        lminus.setContentDescription("Fewer cycles");
        lminus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nudgeLoop(-1);
            }
        });
        s3.addView(lminus, new LinearLayout.LayoutParams(dp(58.0f), dp(48.0f)));
        TextView lval = tv("∞", 13.0f, P_TXT, true);
        lval.setTag("loopGlobal");
        lval.setGravity(17);
        lval.setSingleLine(true);
        lval.setBackground(round(P_CHIP, 12.0f));
        LinearLayout.LayoutParams lvLp = new LinearLayout.LayoutParams(dp(66.0f), dp(48.0f));
        lvLp.leftMargin = dp(6.0f);
        lvLp.rightMargin = dp(6.0f);
        s3.addView(lval, lvLp);
        Button lplus = btn("+", P_CHIP, P_TXT);
        lplus.setContentDescription("More cycles");
        lplus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nudgeLoop(1);
            }
        });
        s3.addView(lplus, new LinearLayout.LayoutParams(dp(58.0f), dp(48.0f)));
        LinearLayout.LayoutParams s3Lp = new LinearLayout.LayoutParams(-1, -2);
        s3Lp.topMargin = dp(8.0f);
        sec.addView(s3, s3Lp);
        Button edit = btn("Edit action…", P_CHIP, P_TXT);
        edit.setTag("editAction");
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (selected >= 0) {
                    openPointPanel(selected);
                } else {
                    toast("Select an action first");
                }
            }
        });
        sec.addView(edit, sized8());
        col.addView(sec, new LinearLayout.LayoutParams(-1, -2));
    }

    private void buildProfilesSection(LinearLayout col) {
        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(1);
        sec.addView(sectionTitle("Profiles"), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout r1 = buttonRow();
        LinearLayout.LayoutParams r1Lp = new LinearLayout.LayoutParams(-1, -2);
        r1Lp.topMargin = dp(8.0f);
        Button save = btn("Save", P_CHIP, P_TXT);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveProfile();
            }
        });
        Button profs = btn("Profiles…", P_ACCENT, P_CARD);
        profs.setOnClickListener(new ViewOnClickListenerC0017s(this, 11));
        addCell(r1, save);
        addCell(r1, profs);
        sec.addView(r1, r1Lp);
        LinearLayout r2 = buttonRow();
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(-1, -2);
        r2Lp.topMargin = dp(8.0f);
        Button rec = btn("● Record combo", P_PURPLE, P_CARD);
        rec.setOnClickListener(new ViewOnClickListenerC0017s(this, 12));
        Button recP = btn("Record profile…", P_CHIP, P_TXT);
        recP.setOnClickListener(new ViewOnClickListenerC0017s(this, 13));
        addCell(r2, rec);
        addCell(r2, recP);
        sec.addView(r2, r2Lp);
        col.addView(sec, new LinearLayout.LayoutParams(-1, -2));
    }

    private void buildOptionsSection(LinearLayout col) {
        LinearLayout sec = new LinearLayout(this);
        sec.setOrientation(1);
        final LinearLayout head = buttonRow();
        head.setGravity(16);
        head.setMinimumHeight(dp(TOUCH_DP));
        head.addView(sectionTitle("Options"), new LinearLayout.LayoutParams(0, -2, 1.0f));
        final TextView arrow = tv("▸", 13.0f, P_SUB, true);
        head.addView(arrow);
        sec.addView(head, new LinearLayout.LayoutParams(-1, -2));
        final LinearLayout content = new LinearLayout(this);
        content.setOrientation(1);
        content.setVisibility(View.GONE); // collapsed by default (advanced options)
        content.addView(optionRow("marks", this.showMarks ? "Show marks ON" : "Show marks OFF", new ViewOnClickListenerC0017s(this, 10)), pad8());
        content.addView(optionRow("offset", this.correctOffset ? "Offset fix ON" : "Offset fix OFF", new ViewOnClickListenerC0017s(this, 9)), pad8());
        content.addView(optionRow("watchdog", "Watchdog: " + (com.lcs.tapper.inject.ShellGuard.isEnabled(this) ? "ON" : "OFF"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleWatchdogFromPanel();
            }
        }), pad8());
        Button settings = btn("Injection: " + modeChipText() + " · open settings", P_CHIP, P_TXT);
        settings.setTag("injectRow");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAppSettings();
            }
        });
        content.addView(settings, sized8());
        Button quit = btn("Close the clicker", P_RED, P_CARD);
        quit.setOnClickListener(new ViewOnClickListenerC0017s(this, 14));
        content.addView(quit, sized8());
        sec.addView(content, pad8());
        head.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean open = content.getVisibility() == View.VISIBLE;
                content.setVisibility(open ? View.GONE : View.VISIBLE);
                arrow.setText(open ? "▸" : "▾");
            }
        });
        col.addView(sec, new LinearLayout.LayoutParams(-1, -2));
    }

    private Button optionRow(String tag, String text, View.OnClickListener l) {
        Button b = btn(text, P_CHIP, P_TXT);
        b.setTag(tag);
        b.setOnClickListener(l);
        return b;
    }

    /* ---------- action rows (edit + delete affordances) ---------- */

    private String actionRowText(int index, H h) {
        int eff = h.f > 0 ? h.f : this.interval;
        StringBuilder sb = new StringBuilder();
        sb.append(index + 1).append(".  ").append(NAMES[h.a]);
        sb.append("   ").append(eff).append(" ms");
        sb.append("   ").append(h.g <= 0 ? "∞" : ("×" + h.g));
        if (h.a != 5 && h.a != 6 && h.a != 7) {
            sb.append('\n').append(h.b).append(',').append(h.c);
            if (h.a == 1) {
                sb.append("  →  ").append(h.d).append(',').append(h.e);
            }
        }
        return sb.toString();
    }

    private View buildActionRow(final int index, H h) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.setGravity(16);
        row.setBackground(round(index == this.selected ? P_ROWSEL : P_ROW, 12.0f));
        row.setPadding(dp(10.0f), dp(2.0f), dp(4.0f), dp(2.0f));
        row.setMinimumHeight(dp(TOUCH_DP));
        TextView body = tv(actionRowText(index, h), 12.0f, index == this.selected ? P_ACCENT : P_TXT, index == this.selected);
        body.setPadding(dp(2.0f), dp(10.0f), dp(6.0f), dp(10.0f));
        body.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectRow(index);
            }
        });
        row.addView(body, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView del = tv("✕", 15.0f, P_RED, true);
        del.setGravity(17);
        del.setBackground(round(P_DANGER_BG, 12.0f));
        del.setContentDescription("Remove action");
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                removeRow(index);
            }
        });
        row.addView(del, new LinearLayout.LayoutParams(dp(TOUCH_DP), dp(TOUCH_DP)));
        return row;
    }

    public void selectRow(int index) {
        this.selected = index;
        refreshList();
        openPointPanel(index);
    }

    public void removeRow(int index) {
        synchronized (this.acts) {
            if (index >= 0 && index < this.acts.size()) {
                this.acts.remove(index);
            }
        }
        save();
        refreshMarks();
        refreshInfo();
    }

    /* ---------- responsive geometry ---------- */

    public OverlayBounds refreshBounds() {
        this.bounds = OverlayBounds.current(this);
        return this.bounds;
    }

    public OverlayBounds boundsOrDefault() {
        if (this.bounds == null) {
            refreshBounds();
        }
        return this.bounds;
    }

    private int measureHeight(View v, int widthPx) {
        try {
            v.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            return v.getMeasuredHeight();
        } catch (Throwable t) {
            return 0;
        }
    }

    public String modeChipText() {
        InputInjector inj = this.injector;
        if (inj == null) {
            return "Initialising…";
        }
        String b;
        switch (inj.backend()) {
            case SHIZUKU:
                b = "Shizuku";
                break;
            case ACCESSIBILITY:
                b = "Accessibility";
                break;
            default:
                b = "Auto";
                break;
        }
        return b;
    }

    /** Reflow the two-column scroll body for the current orientation. */
    private void reflowPanelBody(boolean landscape) {
        if (this.panelBody == null || this.panelColA == null || this.panelColB == null) {
            return;
        }
        this.panelBody.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        LinearLayout.LayoutParams la = (LinearLayout.LayoutParams) this.panelColA.getLayoutParams();
        LinearLayout.LayoutParams lb = (LinearLayout.LayoutParams) this.panelColB.getLayoutParams();
        if (la == null) {
            la = new LinearLayout.LayoutParams(-1, -2);
            this.panelColA.setLayoutParams(la);
        }
        if (lb == null) {
            lb = new LinearLayout.LayoutParams(-1, -2);
            this.panelColB.setLayoutParams(lb);
        }
        la.topMargin = 0;
        if (landscape) {
            // use the extra WIDTH: Actions | (Speed + Profiles + Options) side by side
            la.width = 0;
            la.weight = 1.0f;
            la.rightMargin = dp(12.0f);
            lb.width = 0;
            lb.weight = 1.0f;
            lb.rightMargin = 0;
            lb.topMargin = 0;
        } else {
            la.width = -1;
            la.weight = 0.0f;
            la.rightMargin = 0;
            lb.width = -1;
            lb.weight = 0.0f;
            lb.rightMargin = 0;
            lb.topMargin = dp(10.0f);
        }
        if (this.panel != null) {
            // reduced vertical padding in the short (landscape) dimension
            this.panel.setPadding(dp(16.0f), landscape ? dp(12.0f) : dp(14.0f), dp(16.0f), landscape ? dp(12.0f) : dp(16.0f));
        }
    }

    /**
     * Measure + clamp the open panel to the CURRENT usable display and (re)apply its window params.
     * On open ({@code add == true}) it adds the window; on every configuration/display change
     * ({@code add == false}) it re-measures and calls {@code updateViewLayout}, so a rotation can
     * never leave stale off-screen geometry. Guarantees:
     * <ul>
     *   <li>width = min(design width, usableW - 2·margin) — never wider than the screen;</li>
     *   <li>height = min(measured content height, usableH - 2·margin) — never taller than the screen;</li>
     *   <li>the section ScrollView is sized to the remaining height, so the content always scrolls
     *       instead of being clipped when the screen is short (landscape) or small.</li>
     * </ul>
     */
    /**
     * [WAVE7] Measure + clamp + place the compact STRIP. Portrait = up to 248dp wide, auto height
     * (~160dp, three tight rows), docked to the bubble's side. Landscape = up to 560dp wide, ONE
     * horizontal toolbar row of ~64dp total height, centred under the status bar. Never taller than
     * the usable screen and never wider than it; on open it adds the window, on a display change it
     * re-measures via {@code updateViewLayout}.
     */
    private void layoutPanel(boolean add) {
        if (this.panel == null) {
            return;
        }
        OverlayBounds b = refreshBounds();
        boolean land = this.stripLandscape;
        int margin = dp(PANEL_MARGIN_DP);

        int availW = Math.max(dp(56.0f), b.width - 2 * margin);
        int designW = land ? dp(PANEL_LAND_MAX_W_DP) : dp(56.0f);
        int maxW = Math.min(designW, availW);
        int maxH = Math.max(dp(120.0f), b.height - 2 * margin);

        int natH = measureHeight(this.panel, maxW);
        int winH = Math.min(Math.max(natH, dp(48.0f)), maxH);

        WindowManager.LayoutParams lp = this.panelLp;
        if (lp == null) {
            lp = overlayParams(maxW, winH, 8388659, 0, 0);
            this.panelLp = lp;
        }
        lp.width = maxW;
        lp.height = winH;
        lp.gravity = 8388659; // TOP | START
        if (land) {
            // thin toolbar: centred horizontally, pinned just under the status bar
            lp.x = b.left + Math.max(margin, (b.width - maxW) / 2);
            lp.y = b.top + margin;
            lp.x = OverlayBounds.clamp(lp.x, b.left + margin, Math.max(b.left + margin, b.right - maxW - margin));
            lp.y = OverlayBounds.clamp(lp.y, b.top + margin, Math.max(b.top + margin, b.bottom - winH - margin));
        } else {
            // [V4] flush vertical edge-docked sidebar rail aligned to the handle's saved Y ratio.
            boolean dockRight = this.sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true);
            lp.x = dockRight ? Math.max(b.left, b.right - maxW) : b.left;
            lp.y = SidebarUi.resolveY(this, this.sp, b, winH);
        }

        try {
            if (add) {
                this.wm.addView(this.panel, lp);
            } else {
                this.wm.updateViewLayout(this.panel, lp);
            }
        } catch (Throwable th) {
            if (add) {
                this.panel = null;
                toast("Can't open the panel: " + th.getMessage());
            }
        }
    }

    /** Wrap a centred card in a bounded ScrollView so it can never grow past the screen. */
    public View cardScroll(View card, float designWidthDp) {
        OverlayBounds b = boundsOrDefault();
        int w = Math.min(dp(designWidthDp), Math.max(dp(180.0f), b.width - 2 * dp(PANEL_MARGIN_DP)));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        sv.setTag(Float.valueOf(designWidthDp));
        sv.addView(card, new FrameLayout.LayoutParams(-1, -2));
        sv.setLayoutParams(new FrameLayout.LayoutParams(w, -2, 17));
        return sv;
    }

    /** Re-clamp the width of every centred popup card (point/profiles/rename layers). */
    public void reclampCards() {
        View[] layers = {this.pointPanel, this.profLayer, this.recLayer, this.recParamLayer,
                this.recDetailLayer, this.renameLayer, this.picker, this.sheet};
        int maxW = Math.max(dp(180.0f), boundsOrDefault().width - 2 * dp(PANEL_MARGIN_DP));
        for (View v : layers) {
            if (!(v instanceof ViewGroup)) {
                continue;
            }
            ViewGroup g = (ViewGroup) v;
            if (g.getChildCount() == 0) {
                continue;
            }
            View child = g.getChildAt(0);
            Object tag = child.getTag();
            if (tag instanceof Float) {
                ViewGroup.LayoutParams lp = child.getLayoutParams();
                if (lp != null) {
                    lp.width = Math.min(dp(((Float) tag).floatValue()), maxW);
                    try {
                        child.setLayoutParams(lp);
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
    }

    private void toggleWatchdogFromPanel() {
        try {
            boolean on = !com.lcs.tapper.inject.ShellGuard.isEnabled(this);
            if (on && !com.lcs.tapper.inject.ShellGuard.ready(this)) {
                toast("The watchdog needs Shizuku running");
            }
            com.lcs.tapper.inject.ShellGuard.setEnabled(this, on);
            com.lcs.tapper.inject.ShellGuard.rearmIfEnabled(this);
            refreshInfo();
            toast(on ? "Watchdog ON" : "Watchdog OFF");
        } catch (Throwable t) {
            toast("Watchdog unavailable");
        }
    }

    private void openAppSettings() {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("Open the Whale Clicker app to change settings");
        }
    }

    /* ---------- live re-layout on configuration / display change ---------- */

    /** Register the orientation/size listeners that keep the overlays inside the new bounds. */
    public void registerOverlayConfig() {
        if (this.configCb == null) {
            this.configCb = new ComponentCallbacks() {
                @Override
                public void onConfigurationChanged(android.content.res.Configuration newConfig) {
                    relayoutOverlays();
                }

                @Override
                public void onLowMemory() {
                }
            };
            try {
                registerComponentCallbacks(this.configCb);
            } catch (Throwable ignored) {
            }
        }
        if (this.displayListener == null) {
            try {
                this.displayManager = (android.hardware.display.DisplayManager) getSystemService(DISPLAY_SERVICE);
                if (this.displayManager != null) {
                    this.displayListener = new android.hardware.display.DisplayManager.DisplayListener() {
                        @Override
                        public void onDisplayAdded(int displayId) {
                        }

                        @Override
                        public void onDisplayRemoved(int displayId) {
                        }

                        @Override
                        public void onDisplayChanged(int displayId) {
                            relayoutOverlays();
                        }
                    };
                    this.displayManager.registerDisplayListener(this.displayListener, this.ui);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public void unregisterOverlayConfig() {
        try {
            if (this.configCb != null) {
                unregisterComponentCallbacks(this.configCb);
            }
        } catch (Throwable ignored) {
        }
        this.configCb = null;
        try {
            if (this.displayManager != null && this.displayListener != null) {
                this.displayManager.unregisterDisplayListener(this.displayListener);
            }
        } catch (Throwable ignored) {
        }
        this.displayListener = null;
    }

    /**
     * Re-clamp / re-layout every overlay we own after an orientation or display-size change. Runs on
     * the main looper (the callbacks may arrive off it). The ball is clamped back inside the new
     * bounds, and the open panel is re-measured + re-centred.
     */
    public void relayoutOverlays() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            this.ui.post(new Runnable() {
                @Override
                public void run() {
                    relayoutOverlays();
                }
            });
            return;
        }
        if (this.wm == null) {
            return;
        }
        OverlayBounds b = refreshBounds();
        if (this.ball != null && this.ballLp != null) {
            int bs = dp(60.0f);
            this.ballLp.x = OverlayBounds.clamp(this.ballLp.x, b.left, Math.max(b.left, b.right - bs));
            this.ballLp.y = OverlayBounds.clamp(this.ballLp.y, b.top, Math.max(b.top, b.bottom - bs));
            try {
                this.wm.updateViewLayout(this.ball, this.ballLp);
            } catch (Throwable ignored) {
            }
        }
        if (this.panel != null) {
            // [WAVE7] portrait ↔ landscape use different strip layouts → rebuild on orientation change.
            OverlayBounds nb = refreshBounds();
            if (this.stripLandscape != nb.landscape()) {
                rebuildPanel();
            } else {
                layoutPanel(false);
            }
        }
        reclampCards();
    }


    public void openPointPanel(int i) {
        Button buttonBtn;
        View.OnClickListener viewOnClickListenerC0017s = null;
        closePointPanel();
        synchronized (this.acts) {
            if (i >= 0) {
                if (i < this.acts.size()) {
                    H h = this.acts.get(i);
                    this.currentPanelIndex = i;
                    int i2 = 0;
                    this.editField = 0;
                    int i3 = this.interval;
                    int i4 = h.f;
                    if (i4 > 0) {
                        i3 = i4;
                    }
                    this.editBuf = String.valueOf(i3);
                    FrameLayout frameLayout = new FrameLayout(this);
                    frameLayout.setBackgroundColor(1426063360);
                    frameLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, i2));
                    LinearLayout linearLayout = new LinearLayout(this);
                    int i5 = 1;
                    linearLayout.setOrientation(1);
                    syncTheme();
                    linearLayout.setBackground(roundStroke(P_CARD, 26.0f, P_BORDER));
                    linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
                    linearLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, i5));
                    TextView textView = new TextView(this);
                    textView.setText("Point " + (i + 1) + " · " + NAMES[h.a]);
                    textView.setTextSize(16.0f);
                    textView.setTextColor(-15658216);
                    textView.setTypeface(Typeface.DEFAULT_BOLD);
                    linearLayout.addView(textView);
                    LinearLayout linearLayoutFieldRow = fieldRow("Speed ms");
                    TextView textView2 = (TextView) linearLayoutFieldRow.getChildAt(1);
                    this.fSpeedTv = textView2;
                    textView2.setOnClickListener(new ViewOnClickListenerC0018t(this, i2, h));
                    linearLayout.addView(linearLayoutFieldRow);
                    LinearLayout linearLayoutFieldRow2 = fieldRow("Count");
                    TextView textView3 = (TextView) linearLayoutFieldRow2.getChildAt(1);
                    this.fTimesTv = textView3;
                    textView3.setOnClickListener(new ViewOnClickListenerC0018t(this, i5, h));
                    linearLayout.addView(linearLayoutFieldRow2);
                    LinearLayout linearLayoutFieldRow3 = fieldRow("Touch ms");
                    TextView textView4 = (TextView) linearLayoutFieldRow3.getChildAt(1);
                    this.fTouchTv = textView4;
                    textView4.setOnClickListener(new ViewOnClickListenerC0018t(this, 2, h));
                    linearLayout.addView(linearLayoutFieldRow3);
                    LinearLayout linearLayoutFieldRow4 = fieldRow("Deviation px");
                    TextView textView5 = (TextView) linearLayoutFieldRow4.getChildAt(1);
                    this.fJitterTv = textView5;
                    textView5.setOnClickListener(new ViewOnClickListenerC0018t(this, 3, h));
                    linearLayout.addView(linearLayoutFieldRow4);
                    TextView textView6 = new TextView(this);
                    textView6.setText("Tap a row to edit it: count 0 = run forever, deviation = random pixels per tap");
                    textView6.setTextSize(11.0f);
                    textView6.setTextColor(-6643544);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams.topMargin = dp(8.0f);
                    linearLayout.addView(textView6, layoutParams);
                    String[][] strArr = {new String[]{"1", "2", "3"}, new String[]{"4", "5", "6"}, new String[]{"7", "8", "9"}, new String[]{"Clear", "0", "OK"}};
                    int i6 = 0;
                    while (true) {
                        int i7 = -136984;
                        int i8 = -2543579;
                        if (i6 >= 4) {
                            break;
                        }
                        String[] strArr2 = strArr[i6];
                        LinearLayout linearLayout2 = new LinearLayout(this);
                        linearLayout2.setOrientation(i2);
                        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(44.0f));
                        layoutParams2.topMargin = dp(6.0f);
                        linearLayout2.setLayoutParams(layoutParams2);
                        int length = strArr2.length;
                        int i9 = 0;
                        while (i9 < length) {
                            String str = strArr2[i9];
                            if ("OK".equals(str)) {
                                buttonBtn = btn(str, -15047937, -1);
                            } else {
                                buttonBtn = "Clear".equals(str) ? btn(str, i7, i8) : btn(str, -854793, -15000546);
                            }
                            if ("OK".equals(str)) {
                                buttonBtn.setOnClickListener(new ViewOnClickListenerC0019u(this, i, h, 0));
                            } else if ("Clear".equals(str)) {
                                buttonBtn.setOnClickListener(new ViewOnClickListenerC0017s(this, 2));
                            } else {
                                buttonBtn.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 0));
                            }
                            addCell(linearLayout2, buttonBtn);
                            i9++;
                            i8 = -2543579;
                            i7 = -136984;
                        }
                        linearLayout.addView(linearLayout2);
                        i6++;
                        i2 = 0;
                    }
                    LinearLayout linearLayout3 = new LinearLayout(this);
                    linearLayout3.setOrientation(0);
                    LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(44.0f));
                    layoutParams3.topMargin = dp(8.0f);
                    linearLayout3.setLayoutParams(layoutParams3);
                    Button buttonBtn2 = btn("Delete this point", -136984, -2543579);
                    buttonBtn2.setOnClickListener(new ViewOnClickListenerC0021w(this, i, 0));
                    Button buttonBtn3 = btn("Close", -854793, -15000546);
                    buttonBtn3.setOnClickListener(new ViewOnClickListenerC0017s(this, 3));
                    addCell(linearLayout3, buttonBtn2);
                    addCell(linearLayout3, buttonBtn3);
                    linearLayout.addView(linearLayout3);
                    frameLayout.addView(cardScroll(linearLayout, 310.0f));
                    ViewGroup.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
                    this.pointPanel = frameLayout;
                    try {
                        this.wm.addView(frameLayout, layoutParamsOverlayParams);
                        popIn(linearLayout);
                        fadeIn(frameLayout);
                        Iterator<View> it = this.markDots.iterator();
                        while (it.hasNext()) {
                            it.next().setAlpha(0.12f);
                        }
                        refreshField();
                    } catch (Throwable unused) {
                        this.pointPanel = null;
                        toast("Can't open the panel");
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openProfiles() {
        closeProfiles();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(1426063360);
        frameLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 19));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int i = -1;
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        float f = 14.0f;
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 20));
        TextView textView = new TextView(this);
        textView.setText("Configure profiles");
        textView.setTextSize(16.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Save the current points and settings to load next time");
        textView2.setTextSize(11.0f);
        textView2.setTextColor(-6643544);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout.addView(textView2, layoutParams);
        View viewBtn = btn("+ Save current as profile", -15047937, -1);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(viewBtn, layoutParams2);
        viewBtn.setOnClickListener(new ViewOnClickListenerC0017s(this, 21));
        List<String> listProfileNames = profileNames();
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        scrollView.addView(linearLayout2);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(190.0f));
        layoutParams3.topMargin = dp(10.0f);
        linearLayout.addView(scrollView, layoutParams3);
        if (listProfileNames.isEmpty()) {
            TextView textView3 = new TextView(this);
            textView3.setText("No saved profiles yet");
            textView3.setTextSize(12.0f);
            textView3.setTextColor(-6643544);
            textView3.setPadding(dp(10.0f), dp(10.0f), dp(10.0f), dp(10.0f));
            linearLayout2.addView(textView3);
        }
        for (String str : listProfileNames) {
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(0);
            linearLayout3.setGravity(16);
            linearLayout3.setBackground(round(-526086, f));
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(i, -2);
            layoutParams4.bottomMargin = dp(6.0f);
            linearLayout3.setLayoutParams(layoutParams4);
            TextView textView4 = new TextView(this);
            StringBuilder sb = new StringBuilder();
            sb.append(str);
            sb.append("   ");
            sb.append(countOf(this.sp.getString("prof_" + str, "")));
            sb.append("  actions");
            textView4.setText(sb.toString());
            textView4.setTextSize(13.0f);
            textView4.setTextColor(-15000546);
            textView4.setPadding(dp(12.0f), dp(12.0f), dp(6.0f), dp(12.0f));
            linearLayout3.addView(textView4, new LinearLayout.LayoutParams(0, -2, 1.0f));
            textView4.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 1));
            Button buttonBtn = btn("Load", -1577217, -15047937);
            LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(dp(58.0f), dp(36.0f));
            layoutParams5.rightMargin = dp(6.0f);
            linearLayout3.addView(buttonBtn, layoutParams5);
            buttonBtn.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 2));
            Button buttonBtn2 = btn("Del", -136984, -2543579);
            LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(dp(44.0f), dp(36.0f));
            layoutParams6.rightMargin = dp(8.0f);
            linearLayout3.addView(buttonBtn2, layoutParams6);
            buttonBtn2.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 3));
            linearLayout2.addView(linearLayout3);
            i = -1;
            f = 14.0f;
        }
        View viewBtn2 = btn("Back to panel", -15047937, -1);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, dp(44.0f));
        layoutParams7.topMargin = dp(8.0f);
        linearLayout.addView(viewBtn2, layoutParams7);
        viewBtn2.setOnClickListener(new ViewOnClickListenerC0017s(this, 22));
        frameLayout.addView(cardScroll(linearLayout, 310.0f));
        ViewGroup.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
        this.profLayer = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParamsOverlayParams);
            popIn(linearLayout);
            fadeIn(frameLayout);
        } catch (Throwable unused) {
            this.profLayer = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRecDetail(String str) {
        float f;
        closeRecDetail();
        String string = this.sp.getString("rec_" + str, "");
        int i = 1;
        int i2 = 0;
        if (string != null) {
            try {
                String[] strArrSplit = string.split("#", 3);
                f = Float.parseFloat(strArrSplit[0]);
                try {
                    Integer.parseInt(strArrSplit[1]);
                } catch (Throwable unused) {
                }
            } catch (Throwable unused2) {
                f = 1.0f;
            }
        } else {
            f = 1.0f;
        }
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(1426063360);
        frameLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 29));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new C(this, i2));
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(16.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Tap to toggle — saves to this combo immediately");
        textView2.setTextSize(11.0f);
        textView2.setTextColor(-6643544);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout.addView(textView2, layoutParams);
        Button buttonBtn = btn("Combo speed  " + fmtScale(f), -854793, -15000546);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(buttonBtn, layoutParams2);
        buttonBtn.setOnClickListener(new D(this, str, buttonBtn, i2));
        Button buttonBtn2 = btn("Combo count  " + fmtLoop(curLoopOf(str)), -854793, -15000546);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams3.topMargin = dp(8.0f);
        linearLayout.addView(buttonBtn2, layoutParams3);
        buttonBtn2.setOnClickListener(new D(this, str, buttonBtn2, i));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams4.topMargin = dp(12.0f);
        linearLayout2.setLayoutParams(layoutParams4);
        Button buttonBtn3 = btn("Load", -15047937, -1);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams5.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout2.addView(buttonBtn3, layoutParams5);
        buttonBtn3.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 7));
        Button buttonBtn4 = btn("Rename", -854793, -15000546);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams6.setMargins(dp(3.0f), 0, dp(3.0f), 0);
        linearLayout2.addView(buttonBtn4, layoutParams6);
        buttonBtn4.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 8));
        Button buttonBtn5 = btn("Delete", -136984, -2543579);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams7.setMargins(dp(3.0f), 0, dp(3.0f), 0);
        linearLayout2.addView(buttonBtn5, layoutParams7);
        buttonBtn5.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 9));
        Button buttonBtn6 = btn("Close", -854793, -15000546);
        LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams8.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout2.addView(buttonBtn6, layoutParams8);
        buttonBtn6.setOnClickListener(new C(this, 1));
        linearLayout.addView(linearLayout2);
        frameLayout.addView(cardScroll(linearLayout, 300.0f));
        ViewGroup.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
        this.recDetailLayer = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParamsOverlayParams);
            popIn(linearLayout);
            fadeIn(frameLayout);
        } catch (Throwable unused3) {
            this.recDetailLayer = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRecParams() {
        int i;
        int iIndexOf;
        closeRecParams();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(1426063360);
        frameLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 26));
        LinearLayout linearLayout = new LinearLayout(this);
        int i2 = 1;
        linearLayout.setOrientation(1);
        int i3 = -1;
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        float f = 14.0f;
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 27));
        TextView textView = new TextView(this);
        textView.setText("Record profile");
        textView.setTextSize(16.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Saves one entry automatically when done. Tap a row to change its speed and count, or load it to use.");
        textView2.setTextSize(11.0f);
        textView2.setTextColor(-6643544);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout.addView(textView2, layoutParams);
        TextView textView3 = new TextView(this);
        textView3.setText("Recorded combos · tap Load to use one");
        textView3.setTextSize(11.0f);
        textView3.setTextColor(-6643544);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(14.0f);
        linearLayout.addView(textView3, layoutParams2);
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        scrollView.addView(linearLayout2);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(150.0f));
        layoutParams3.topMargin = dp(6.0f);
        linearLayout.addView(scrollView, layoutParams3);
        List<String> listRecNames = recNames();
        if (listRecNames.isEmpty()) {
            TextView textView4 = new TextView(this);
            textView4.setText("Nothing recorded yet — tap Record combo");
            textView4.setTextSize(12.0f);
            textView4.setTextColor(-6643544);
            textView4.setPadding(dp(8.0f), dp(8.0f), dp(8.0f), dp(8.0f));
            linearLayout2.addView(textView4);
        }
        for (String str : listRecNames) {
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(0);
            linearLayout3.setGravity(16);
            linearLayout3.setBackground(round(-526086, f));
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(i3, -2);
            layoutParams4.bottomMargin = dp(6.0f);
            linearLayout3.setLayoutParams(layoutParams4);
            String string = this.sp.getString("rec_" + str, "");
            if (string == null || (iIndexOf = string.indexOf(35, string.indexOf(35) + i2)) <= 0) {
                i = 0;
            } else {
                // [WAVE5] B5: tolerant count of the recorded body (tagged 10-field or legacy 9/7/5).
                i = ProfileCodec.count(string.substring(iIndexOf + 1));
            }
            TextView textView5 = new TextView(this);
            textView5.setText(str + "   " + i + "  actions");
            textView5.setTextSize(13.0f);
            textView5.setTextColor(-15000546);
            textView5.setPadding(dp(12.0f), dp(10.0f), dp(6.0f), dp(10.0f));
            linearLayout3.addView(textView5, new LinearLayout.LayoutParams(0, -2, 1.0f));
            textView5.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 4));
            Button buttonBtn = btn("Load", -1577217, -15047937);
            LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(dp(56.0f), dp(34.0f));
            layoutParams5.rightMargin = dp(6.0f);
            linearLayout3.addView(buttonBtn, layoutParams5);
            buttonBtn.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 5));
            Button buttonBtn2 = btn("Del", -136984, -2543579);
            LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(dp(42.0f), dp(34.0f));
            layoutParams6.rightMargin = dp(8.0f);
            linearLayout3.addView(buttonBtn2, layoutParams6);
            buttonBtn2.setOnClickListener(new ViewOnClickListenerC0020v(this, str, 6));
            linearLayout2.addView(linearLayout3);
            i2 = 1;
            i3 = -1;
            f = 14.0f;
        }
        View viewBtn = btn("Done", -15047937, -1);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, dp(44.0f));
        layoutParams7.topMargin = dp(12.0f);
        linearLayout.addView(viewBtn, layoutParams7);
        viewBtn.setOnClickListener(new ViewOnClickListenerC0017s(this, 28));
        frameLayout.addView(cardScroll(linearLayout, 300.0f));
        ViewGroup.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
        this.recParamLayer = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParamsOverlayParams);
            popIn(linearLayout);
            fadeIn(frameLayout);
        } catch (Throwable unused) {
            this.recParamLayer = null;
            toast("Can't open the settings panel");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRename(String str) {
        int i = 0;
        if (!this.renamingRec) {
            this.renamingRec = false;
        }
        closeRename();
        closeProfiles();
        closePanel();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(1426063360);
        frameLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 23));
        LinearLayout linearLayout = new LinearLayout(this);
        int i2 = 1;
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new ViewOnClickListenerC0017s(this, 24));
        TextView textView = new TextView(this);
        textView.setText(this.renamingRec ? "Rename combo" : "Rename profile");
        textView.setTextSize(16.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Enter a new name — you return to the profile list after saving");
        textView2.setTextSize(11.0f);
        textView2.setTextColor(-6643544);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout.addView(textView2, layoutParams);
        EditText editText = new EditText(this);
        editText.setText(str);
        editText.setSelection(editText.getText().length());
        editText.setTextSize(16.0f);
        editText.setTextColor(-15000546);
        editText.setSingleLine(true);
        editText.setPadding(dp(14.0f), 0, dp(14.0f), 0);
        editText.setBackground(round(-854793, 14.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(48.0f));
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(editText, layoutParams2);
        Button buttonBtn = btn("Save name", -15047937, -1);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams3.topMargin = dp(12.0f);
        linearLayout.addView(buttonBtn, layoutParams3);
        buttonBtn.setOnClickListener(new ViewOnClickListenerC0008i(this, editText, str, 2));
        Button buttonBtn2 = btn("Cancel", -854793, -15000546);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(44.0f));
        layoutParams4.topMargin = dp(8.0f);
        linearLayout.addView(buttonBtn2, layoutParams4);
        buttonBtn2.setOnClickListener(new ViewOnClickListenerC0017s(this, 25));
        frameLayout.addView(cardScroll(linearLayout, 300.0f));
        WindowManager.LayoutParams layoutParams5 = new WindowManager.LayoutParams(-1, -1, 2038, 288, -3);
        layoutParams5.gravity = 8388659;
        layoutParams5.softInputMode = 20;
        applyRate(layoutParams5);
        this.renameLayer = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParams5);
            popIn(linearLayout);
            fadeIn(frameLayout);
            frameLayout.getViewTreeObserver().addOnGlobalLayoutListener(new B(this, frameLayout, linearLayout, i));
            editText.requestFocus();
            InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
            editText.postDelayed(new RunnableC0014o(this, inputMethodManager, editText, i2), 350L);
            editText.setOnClickListener(new ViewOnClickListenerC0008i(this, inputMethodManager, editText, 3));
        } catch (Throwable unused) {
            this.renameLayer = null;
            openProfiles();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRenameRec(String str) {
        this.renamingRec = true;
        openRename(str);
    }

    public WindowManager.LayoutParams overlayParams(int i, int i2, int i3, int i4, int i5) {
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(i, i2, 2038, 264, -3);
        layoutParams.gravity = i3;
        layoutParams.x = i4;
        layoutParams.y = i5;
        applyRate(layoutParams);
        return layoutParams;
    }

    public int ox(int i) {
        return this.correctOffset ? i + this.offsetX : i;
    }

    public int oy(int i) {
        return this.correctOffset ? i + this.offsetY : i;
    }

    public void popIn(View view) {
        popIn(view, -1.0f, -1.0f);
    }

    public void popIn(View view, float f, float f2) {
        if (view == null) {
            return;
        }
        this.ui.post(new RunnableC0023y(this, f, f2, view, 0));
    }

    public void popOut(View view) {
        if (view == null) {
            return;
        }
        this.ui.post(new RunnableC0012m(this, view, 1));
    }

    public List<String> profileNames() {
        ArrayList arrayList = new ArrayList();
        String string = this.sp.getString("prof_names", "");
        if (string != null && string.length() > 0) {
            for (String str : string.split("\\|")) {
                if (str.length() > 0) {
                    arrayList.add(str);
                }
            }
        }
        return arrayList;
    }

    public static void putAt(int i, int i2, int i3) {
        RootFloatService rootFloatService = INSTANCE;
        if (rootFloatService == null) {
            return;
        }
        synchronized (rootFloatService.acts) {
            if (i >= 0) {
                if (i < rootFloatService.acts.size()) {
                    H h = rootFloatService.acts.get(i);
                    h.f = Math.max(50, Math.min(20000, i2));
                    h.g = Math.max(1, Math.min(999, i3));
                    rootFloatService.save();
                    rootFloatService.refreshMarks();
                    rootFloatService.refreshInfo();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildMarks(List<H> list) {
        RootFloatService rootFloatService;
        int i;
        int i2 = 0;
        int i3 = 0;
        int i4 = 0;
        String strValueOf;
        int i5;
        Iterator<View> it = this.markDots.iterator();
        while (it.hasNext()) {
            safeRemove(it.next());
        }
        this.markDots.clear();
        this.dotLps.clear();
        Iterator<View> it2 = this.lineViews.iterator();
        while (it2.hasNext()) {
            safeRemove(it2.next());
        }
        this.lineViews.clear();
        this.lineMap.clear();
        this.lineLpMap.clear();
        if (!this.showMarks) {
            closePointPanel();
            return;
        }
        // [V8] PathPreviewView: draw dashed directional arrows connecting consecutive tap targets.
        if (list != null && list.size() >= 2) {
            try {
                java.util.List<int[]> pathPts = new java.util.ArrayList<>(list.size());
                for (H ph : list) {
                    pathPts.add(new int[]{ph.b, ph.c});
                }
                PathPreviewView ppv = new PathPreviewView(this);
                ppv.setPoints(pathPts);
                WindowManager.LayoutParams pplp = overlayParams(-1, -1, 8388659, 0, 0);
                pplp.flags |= 16 | 8; // FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE
                this.wm.addView(ppv, pplp);
                this.lineViews.add(ppv);
            } catch (Throwable ignored) {
            }
        }
        int i6 = 0;
        for (H h : list) {
            i6++;
            int i7 = i6 - 1;
            int i8 = h.a;
            if (i8 == 1) {
                addLine(h, i7);
                rootFloatService = this;
                i = i7;
                rootFloatService.addDot(h.b, h.c, -1474665729, "Start", i, 0);
                i2 = h.d;
                i3 = h.e;
                i4 = -1206230273;
                strValueOf = String.valueOf(i6);
                i5 = 1;
            } else if (i8 == 3 || i8 == 4) {
                i2 = h.b;
                i3 = h.c;
                i4 = -1191735287;
                strValueOf = String.valueOf(i6);
                i5 = 0;
                rootFloatService = this;
                i = i7;
            } else {
                if (i8 == 2) {
                    i2 = h.b;
                    i3 = h.c;
                    i4 = -1198826250;
                } else if (i8 == 0) {
                    i2 = h.b;
                    i3 = h.c;
                    i4 = -1192213448;
                }
                strValueOf = String.valueOf(i6);
                i5 = 0;
                rootFloatService = this;
                i = i7;
            }
            rootFloatService.addDot(i2, i3, i4, strValueOf, i, i5);
        }
    }

    public List<String> recNames() {
        ArrayList arrayList = new ArrayList();
        String string = this.sp.getString("rec_names", "");
        if (string != null && string.length() > 0) {
            for (String str : string.split("\\|")) {
                if (str.length() > 0) {
                    arrayList.add(str);
                }
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshField() {
        TextView textView;
        GradientDrawable gradientDrawableRound;
        if (this.fSpeedTv == null || this.fTimesTv == null || this.fTouchTv == null || this.fJitterTv == null) {
            return;
        }
        try {
            H act = getAct(this.currentPanelIndex);
            if (act == null) {
                return;
            }
            TextView textView2 = this.fSpeedTv;
            int i = this.interval;
            int i2 = act.f;
            if (i2 > 0) {
                i = i2;
            }
            textView2.setText(String.valueOf(i));
            this.fTimesTv.setText(String.valueOf(act.g));
            this.fTouchTv.setText(String.valueOf(act.a()));
            this.fJitterTv.setText(String.valueOf(act.i));
            TextView[] textViewArr = {this.fSpeedTv, this.fTimesTv, this.fTouchTv, this.fJitterTv};
            String str = this.editBuf.length() == 0 ? "0" : this.editBuf;
            for (int i3 = 0; i3 < 4; i3++) {
                if (i3 == this.editField) {
                    textViewArr[i3].setText(str + "  |");
                    textViewArr[i3].setTextColor(-15047937);
                    textView = textViewArr[i3];
                    gradientDrawableRound = round(-1577217, 14.0f);
                } else {
                    textViewArr[i3].setTextColor(-15000546);
                    textView = textViewArr[i3];
                    gradientDrawableRound = round(-854793, 14.0f);
                }
                textView.setBackground(gradientDrawableRound);
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshInfo() {
        // [WAVE9] S1 guard: never refresh the strip while a full-screen capture layer is up - drop any
        // leftover pick/record layer first (idempotent; two null checks when none exists).
        dropCaptureLayers();
        int size;
        synchronized (this.acts) {
            size = this.acts.size();
        }
        // ---- strip ----
        refreshPlayButton();
        if (this.stripIntervalTv != null) {
            this.stripIntervalTv.setText(this.interval + " ms");
        }
        updateCounter();
        updateBallState();
        // ---- sheet ----
        if (this.info != null) {
            this.info.setText((RunState.isAnyRunning() ? "● Running" : "○ Stopped") + " · " + size + " actions · " + this.interval + " ms");
        }
        if (this.sheetCard == null) {
            refreshList();
            return;
        }
        updateToggleTag("offset", this.correctOffset ? "Offset fix ON" : "Offset fix OFF");
        updateToggleTag("marks", this.showMarks ? "Show marks ON" : "Show marks OFF");
        try {
            updateToggleTag("watchdog", "Watchdog: " + (com.lcs.tapper.inject.ShellGuard.isEnabled(this) ? "ON" : "OFF"));
        } catch (Throwable ignored) {
        }
        TextView chip = (TextView) this.sheetCard.findViewWithTag("modeChip");
        if (chip != null) {
            chip.setText(modeChipText());
        }
        View injectRow = this.sheetCard.findViewWithTag("injectRow");
        if (injectRow instanceof TextView) {
            ((TextView) injectRow).setText("Injection: " + modeChipText() + " · open settings");
        }
        updateSelectedSummary();
        refreshList();
    }

    private void updateToggleTag(String tag, String text) {
        View v = this.sheetCard != null ? this.sheetCard.findViewWithTag(tag) : null;
        if (v instanceof TextView) {
            ((TextView) v).setText(text);
        }
    }

    private void updateSelectedSummary() {
        if (this.sheetCard == null) {
            return;
        }
        int n = -1;
        int spd = this.interval;
        int cnt = 0;
        String type = "";
        synchronized (this.acts) {
            if (this.selected >= 0 && this.selected < this.acts.size()) {
                H h = this.acts.get(this.selected);
                n = this.selected;
                if (h.f > 0) {
                    spd = h.f;
                }
                cnt = h.g;
                try {
                    type = NAMES[h.a];
                } catch (Throwable ignored) {
                }
            }
        }
        View sum = this.sheetCard.findViewWithTag("selSummary");
        if (sum instanceof TextView) {
            ((TextView) sum).setText(n < 0 ? "No action selected — tap a row below" : ("#" + (n + 1) + "   " + type));
        }
        View sc = this.sheetCard.findViewWithTag("scale");
        if (sc instanceof TextView) {
            ((TextView) sc).setText(spd + " ms");
        }
        View lp = this.sheetCard.findViewWithTag("loop");
        if (lp instanceof TextView) {
            ((TextView) lp).setText(cnt <= 0 ? "∞" : ("×" + cnt));
        }
        View lg = this.sheetCard.findViewWithTag("loopGlobal");
        if (lg instanceof TextView) {
            ((TextView) lg).setText(this.loopTotal <= 0 ? "∞" : ("×" + this.loopTotal));
        }
    }


    /* JADX INFO: Access modifiers changed from: private */
    public void refreshList() {
        LinearLayout box = this.listBox;
        if (box == null) {
            return;
        }
        box.removeAllViews();
        ArrayList<H> list = new ArrayList<H>();
        synchronized (this.acts) {
            list.addAll(this.acts);
        }
        if (this.selected < 0 || this.selected >= list.size()) {
            this.selected = list.size() - 1;
        }
        if (list.isEmpty()) {
            TextView empty = tv("No actions yet — tap “+ Add action”.", 12.0f, P_HINT, false);
            empty.setPadding(dp(10.0f), dp(12.0f), dp(10.0f), dp(12.0f));
            box.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.bottomMargin = dp(6.0f);
            box.addView(buildActionRow(i, list.get(i)), p);
        }
    }


    /* JADX INFO: Access modifiers changed from: private */
    public void refreshMarks() {
        ArrayList arrayList = new ArrayList();
        synchronized (this.acts) {
            arrayList.addAll(this.acts);
        }
        this.ui.post(new RunnableC0012m(this, arrayList, 4));
    }

    public static void removeAt(int i) {
        RootFloatService rootFloatService = INSTANCE;
        if (rootFloatService == null) {
            return;
        }
        synchronized (rootFloatService.acts) {
            if (i >= 0) {
                if (i < rootFloatService.acts.size()) {
                    rootFloatService.acts.remove(i);
                }
            }
        }
        rootFloatService.save();
        rootFloatService.refreshMarks();
        rootFloatService.refreshInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean renameInternal(String str, String str2) {
        String strTrim = str2 == null ? "" : str2.trim();
        if (strTrim.length() != 0 && !strTrim.equals(str)) {
            List<String> listProfileNames = profileNames();
            if (!listProfileNames.contains(str)) {
                return false;
            }
            if (listProfileNames.contains(strTrim)) {
                toast("A profile with that name already exists");
                return false;
            }
            String string = this.sp.getString("prof_" + str, "");
            listProfileNames.remove(str);
            listProfileNames.add(strTrim);
            StringBuilder sb = new StringBuilder();
            Iterator<String> it = listProfileNames.iterator();
            while (it.hasNext()) {
                sb.append(it.next());
                sb.append('|');
            }
            this.sp.edit().remove("prof_" + str).putString("prof_".concat(strTrim), string).putString("prof_names", sb.toString()).apply();
            toast("Renamed to ".concat(strTrim));
        }
        return true;
    }

    public static void renameProfile(String str, String str2) {
        RootFloatService rootFloatService = INSTANCE;
        if (rootFloatService == null) {
            return;
        }
        rootFloatService.renameInternal(str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean renameRecInternal(String str, String str2) {
        String strTrim = str2 == null ? "" : str2.trim();
        if (strTrim.length() != 0 && !strTrim.equals(str)) {
            List<String> listRecNames = recNames();
            if (!listRecNames.contains(str)) {
                return false;
            }
            if (listRecNames.contains(strTrim)) {
                toast("A combo with that name already exists");
                return false;
            }
            String string = this.sp.getString("rec_" + str, "");
            listRecNames.remove(str);
            listRecNames.add(strTrim);
            StringBuilder sb = new StringBuilder();
            Iterator<String> it = listRecNames.iterator();
            while (it.hasNext()) {
                sb.append(it.next());
                sb.append('|');
            }
            this.sp.edit().remove("rec_" + str).putString("rec_".concat(strTrim), string).putString("rec_names", sb.toString()).apply();
            toast("Renamed to ".concat(strTrim));
        }
        return true;
    }

    public int rnd(int i) {
        if (i <= 0) {
            return 0;
        }
        return this.rng.nextInt((i * 2) + 1) - i;
    }

    /** [INTEGRATION] Positional jitter: humaniser when a session is live, else legacy uniform. */
    public int[] jitterPoint(int cx, int cy, int radius) {
        Humanizer h = this.humanizer;
        if (h != null && radius > 0) {
            try {
                h.params().driftBoundPx = Math.max(1.0, radius / 2.0);
                return h.jitter(cx, cy, radius);
            } catch (Throwable ignored) {
            }
        }
        return new int[]{cx + rnd(radius), cy + rnd(radius)};
    }

    /* [WAVE4] Global key action via the active injector (home/back). No `su`. */
    public boolean key(int code) {
        InputInjector inj = this.injector;
        if (inj != null && inj.isReady()) {
            return inj.key(code);
        }
        return false;
    }

    /* [WAVE4] Expand the notification shade. There is no keyevent for this, so it is only possible
       through the Shizuku shell backend (was `su -c cmd statusbar expand-notifications`). */
    public void expandNotifications() {
        InputInjector inj = this.injector;
        if (inj != null && inj.backend() == InputInjector.Backend.SHIZUKU && inj.isReady()) {
            try {
                ShizukuShell.run("cmd statusbar expand-notifications", ShizukuShell.DEFAULT_TIMEOUT_MS);
            } catch (Throwable ignored) {
            }
        }
    }

    public GradientDrawable round(int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(f));
        return gradientDrawable;
    }

    public GradientDrawable roundStroke(int i, float f, int i2) {
        GradientDrawable gradientDrawableRound = round(i, f);
        gradientDrawableRound.setStroke(dp(1.0f), i2);
        return gradientDrawableRound;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void safeRemove(View view) {
        if (view == null) {
            return;
        }
        try {
            this.wm.removeViewImmediate(view);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    private String serializeActsBlob() {
        StringBuilder sb = new StringBuilder();
        synchronized (this.acts) {
            for (H h : this.acts) {
                sb.append(ProfileCodec.encodeEntry(h.a, h.b, h.c, h.d, h.e, h.f, h.g, h.h, h.i, ""));
                sb.append(';');
            }
        }
        return ProfileCodec.versioned(sb.toString());
    }

    private void applyActsBlob(String blob) {
        List<ProfileCodec.Action> decoded = ProfileCodec.decode(blob);
        synchronized (this.acts) {
            this.acts.clear();
            for (ProfileCodec.Action a : decoded) {
                this.acts.add(new H(a.type(), a.x(), a.y(), a.x2(), a.y2(), a.interval(), a.count(), a.touch(), a.jitter()));
            }
        }
        this.restoringHistory = true;
        try {
            save();
        } finally {
            this.restoringHistory = false;
        }
        refreshMarks();
        refreshInfo();
    }

    public void undoLast() {
        String cur = serializeActsBlob();
        String prev = this.actionHistory.undo(cur);
        if (prev == null) {
            toast("Nothing to undo");
            return;
        }
        applyActsBlob(prev);
        toast("Undone");
    }

    public void redoLast() {
        String cur = serializeActsBlob();
        String next = this.actionHistory.redo(cur);
        if (next == null) {
            toast("Nothing to redo");
            return;
        }
        applyActsBlob(next);
        toast("Redone");
    }

    public void save() {
        if (!this.restoringHistory && this.sp != null) {
            this.actionHistory.record(this.sp.getString("acts", ""));
        }
        String acts = serializeActsBlob();
        this.sp.edit().putInt("interval", this.interval).putBoolean("correctOffset", this.correctOffset).putInt("offsetX", this.offsetX).putInt("offsetY", this.offsetY).putBoolean("showMarks", this.showMarks).putInt("execMode", this.execMode).putFloat("speedScale", this.speedScale).putInt("loopTotal", this.loopTotal).putString("acts", acts).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveProfile() {
        String strDumpActs = dumpActs();
        synchronized (this.acts) {
            if (this.acts.isEmpty()) {
                toast("No actions yet, add some points first");
                return;
            }
            List<String> listProfileNames = profileNames();
            int i = 1;
            while (true) {
                if (!listProfileNames.contains("Profile " + i)) {
                    break;
                } else {
                    i++;
                }
            }
            String str = "Profile " + i;
            listProfileNames.add(str);
            StringBuilder sb = new StringBuilder();
            Iterator<String> it = listProfileNames.iterator();
            while (it.hasNext()) {
                sb.append(it.next());
                sb.append('|');
            }
            this.sp.edit().putString("prof_" + str, strDumpActs).putString("prof_names", sb.toString()).apply();
            toast("Saved " + str);
            closeProfiles();
            openProfiles();
        }
    }

    public String saveRecordProfile(List<H> list) {
        List<String> listRecNames = recNames();
        int i = 1;
        while (true) {
            if (!listRecNames.contains("Combo" + i)) {
                break;
            }
            i++;
        }
        String str = "Combo" + i;
        StringBuilder sb = new StringBuilder();
        for (H h : list) {
            // [WAVE5] B5: canonical 10-field entry (root has no keyword → "").
            sb.append(ProfileCodec.encodeEntry(h.a, h.b, h.c, h.d, h.e, h.f, h.g, h.h, h.i, ""));
            sb.append(';');
        }
        listRecNames.add(str);
        StringBuilder sb2 = new StringBuilder();
        Iterator<String> it = listRecNames.iterator();
        while (it.hasNext()) {
            sb2.append(it.next());
            sb2.append('|');
        }
        this.sp.edit().putString("rec_" + str, "1.0#0#" + ProfileCodec.versioned(sb.toString())).putString("rec_names", sb2.toString()).apply();
        return str;
    }

    public String scaleText() {
        StringBuilder sb = new StringBuilder();
        float f = this.speedScale;
        sb.append(f == ((float) ((int) f)) ? String.valueOf((int) f) : String.valueOf(f));
        sb.append("x");
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDotsTouchable(boolean z2) {
        RunnableC0004e runnableC0004e = new RunnableC0004e(this, z2, 1);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnableC0004e.run();
        } else {
            this.ui.post(runnableC0004e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setRecParam(String str, float f, int i) {
        String string = this.sp.getString("rec_" + str, "");
        if (string == null) {
            return;
        }
        String[] strArrSplit = string.split("#", 3);
        if (strArrSplit.length < 3) {
            return;
        }
        this.sp.edit().putString("rec_" + str, f + "#" + i + "#" + strArrSplit[2]).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showBall() {
        if (this.ball != null) {
            return;
        }
        // [V2] Edge-docked sidebar handle (replaces the legacy 60dp circular bubble).
        OverlayBounds ob = refreshBounds();
        boolean dockRight = this.sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true);
        int hitW = SidebarUi.dp(this, SidebarUi.HIT_W_DP);
        int hitH = SidebarUi.dp(this, SidebarUi.HIT_H_DP);
        this.ball = SidebarUi.buildHandle(this, dockRight, this.running);

        int bx = dockRight ? Math.max(ob.left, ob.right - hitW) : ob.left;
        int by = SidebarUi.resolveY(this, this.sp, ob, hitH);
        this.ballLp = overlayParams(hitW, hitH, 8388659, bx, by);
        this.ball.setOnTouchListener(new A(this, ViewConfiguration.get(this).getScaledTouchSlop(), 0));
        try {
            this.wm.addView(this.ball, this.ballLp);
            this.ballRetries = 0;
            SidebarUi.scheduleAutoDim(this.ui, this.ball, 4000L);
        } catch (Throwable th) {
            this.ball = null;
            throw new RuntimeException(th);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showBallIcon() {
        RunnableC0016q runnableC0016q = new RunnableC0016q(this, 4);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnableC0016q.run();
        } else {
            this.ui.post(runnableC0016q);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showTip(String str) {
        try {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            linearLayout.setPadding(dp(12.0f), dp(10.0f), dp(20.0f), dp(10.0f));
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setColor(-134217729);
            gradientDrawable.setCornerRadius(dp(26.0f));
            gradientDrawable.setStroke(dp(1.0f), 335544320);
            linearLayout.setBackground(gradientDrawable);
            ImageView imageView = new ImageView(this);
            Bitmap bitmapCircleAvatar = circleAvatar(dp(30.0f));
            if (bitmapCircleAvatar != null) {
                imageView.setImageBitmap(bitmapCircleAvatar);
            }
            linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(30.0f), dp(30.0f)));
            TextView textView = new TextView(this);
            textView.setText(str);
            textView.setTextColor(-15000546);
            textView.setTextSize(15.0f);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
            textView.setPadding(dp(12.0f), 0, 0, 0);
            linearLayout.addView(textView);
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-2, -2, 2038, 280, -3);
            layoutParams.gravity = 81;
            layoutParams.y = dp(170.0f);
            View view = this.tipView;
            if (view != null) {
                safeRemove(view);
            }
            this.wm.addView(linearLayout, layoutParams);
            this.tipView = linearLayout;
            this.ui.postDelayed(new RunnableC0012m(this, linearLayout, 3), 1800L);
        } catch (Throwable unused) {
        }
    }

    public static boolean simpleTap(int i, int i2, long j) {
        RootFloatService rootFloatService = INSTANCE;
        if (rootFloatService == null) {
            return false;
        }
        return rootFloatService.tap(i, i2, j);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sleepQuiet(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException unused) {
        }
    }

    public void startForegroundSafe() {
        Notification.Builder builder;
        NotificationManager notificationManager;
        try {
            int i = Build.VERSION.SDK_INT;
            if (i >= 26 && (notificationManager = (NotificationManager) getSystemService("notification")) != null && notificationManager.getNotificationChannel("float_svc") == null) {
                AbstractC0001b.d();
                notificationManager.createNotificationChannel(AbstractC0001b.b());
            }
            if (i >= 26) {
                AbstractC0015p.a();
                builder = AbstractC0001b.a(this);
            } else {
                builder = new Notification.Builder(this);
            }
            builder.setContentTitle("Whale Clicker").setContentText("Shizuku mode running").setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true);
            NotificationControls.attachActions(this, builder, PauseController.isPaused());
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(1001, builder.build(), android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(1001, builder.build());
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startRecording() {
        String str;
        if (this.recording) {
            return;
        }
        this.recording = true;
        this.recBuf.clear();
        this.recLast = System.currentTimeMillis();
        // [WAVE7] clear the screen while recording: hide strip/sheet/bubble/markers; the transparent
        // capture layer below plus the slim status chip are all that remain.
        if (this.panel != null) {
            closePanel();
        }
        if (this.sheet != null) {
            closeSheet();
        }
        hideBallIcon();
        setMarksHidden(true);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(0);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(round(-218103809, 20.0f));
        linearLayout.setPadding(dp(14.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        TextView textView = new TextView(this);
        this.recTip = textView;
        textView.setText("Recording · 0 actions captured");
        this.recTip.setTextSize(13.0f);
        this.recTip.setTextColor(-15000546);
        this.recTip.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(this.recTip, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button buttonBtn = btn("Done", -15550614, -1);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(64.0f), dp(36.0f));
        layoutParams.rightMargin = dp(6.0f);
        linearLayout.addView(buttonBtn, layoutParams);
        buttonBtn.setOnClickListener(new C(this, 2));
        Button buttonBtn2 = btn("Cancel", -854793, -15000546);
        linearLayout.addView(buttonBtn2, new LinearLayout.LayoutParams(dp(60.0f), dp(36.0f)));
        buttonBtn2.setOnClickListener(new C(this, 3));
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2, 49);
        layoutParams2.topMargin = dp(40.0f);
        layoutParams2.leftMargin = dp(16.0f);
        layoutParams2.rightMargin = dp(16.0f);
        frameLayout.addView(linearLayout, layoutParams2);
        frameLayout.setOnTouchListener(new E(this, 0));
        WindowManager.LayoutParams layoutParams3 = new WindowManager.LayoutParams(-1, -1, 2038, 264, -3);
        layoutParams3.gravity = 8388659;
        applyRate(layoutParams3);
        this.recLayer = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParams3);
            fadeIn(frameLayout);
            str = "Recording: taps and swipes on screen are captured";
        } catch (Throwable unused) {
            this.recLayer = null;
            this.recording = false;
            str = "Can't open the recording layer";
        }
        toast(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startTap() {
        if (this.running) {
            return;
        }
        // [WAVE9] S1: a run must never start underneath a full-screen capture layer.
        dropCaptureLayers();
        Log.i("WhaleStop", "root start: anyBefore=" + RunState.isAnyRunning()
                + " running=" + RunState.runningHosts()
                + " gen=" + RunState.stopGeneration());
        synchronized (this.acts) {
            if (this.acts.isEmpty()) {
                toast("Add an action first");
                return;
            }
            this.running = true;
            this.tapCount = 0;
            this.loopPass = 0;
            this.runStartMs = System.currentTimeMillis();
            this.lastElapsedMs = 0;
            this.ui.removeCallbacks(this.counterTick);
            this.ui.postDelayed(this.counterTick, 500L);
            setDotsTouchable(false);
            clearMarkViews();
            ArrayList arrayList = new ArrayList();
            synchronized (this.acts) {
                arrayList.addAll(this.acts);
            }
            int[] iArr = new int[arrayList.size()];
            for (int i = 0; i < arrayList.size(); i++) {
                int i2 = ((H) arrayList.get(i)).g;
                if (i2 <= 0) {
                    i2 = -1;
                }
                iArr[i] = i2;
            }
            PauseController.resume();
            AutoStopController.arm(this);
            com.lcs.tapper.human.HumanizerPreset hp = com.lcs.tapper.human.HumanizerPreset.fromId(
                    this.sp.getInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, 2));
            this.humanizer = Humanizer.newSession(System.nanoTime(), Math.max(40, this.interval), hp);
            Thread thread = new Thread(new RunnableC0014o(this, arrayList, iArr, 3), "tap-worker");
            this.worker = thread;
            thread.start();
            Log.i("WhaleStop", "root started: gen=" + RunState.stopGeneration()
                    + " worker=" + RunState.workerState(thread)
                    + " running=" + RunState.runningHosts());
            closePanel();
            closeMenu();
            refreshInfo();
            toast("Start");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopTap() {
        stopTap(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopTap(boolean z2) {
        // [WAVE9] S2: the strip's Stop must stop WHICHEVER host is running. Capture the pre-press
        // global state for the log/feedback, then mark ONE global stop and ask every live host to
        // clear its run. doLocalStop() below is the idempotent local safety net.
        boolean wasAny = RunState.isAnyRunning();
        Log.i("WhaleStop", "root stopTap: own=" + this.running
                + " any=" + wasAny
                + " running=" + RunState.runningHosts()
                + " worker=" + RunState.workerState(this.worker));
        String stopped = RunState.requestStopAll();
        doLocalStop();
        Log.i("WhaleStop", "root stopped: told=" + stopped
                + " own=" + this.running
                + " any=" + RunState.isAnyRunning()
                + " worker=" + RunState.workerState(this.worker));
        if (z2) {
            // [WAVE9] S3: ALWAYS give feedback on a press - never a silent no-op.
            toast(wasAny ? "Stopped" : "Nothing is running");
        }
    }

    /**
     * [WAVE9] Clear THIS host's run immediately. Idempotent, never calls back into RunState (so the
     * registry's hostStop() can invoke it without recursion) and gives no toast. Safe to call twice.
     */
    private void doLocalStop() {
        PauseController.resume();
        AutoStopController.clear();
        this.running = false;
        Thread thread = this.worker;
        this.worker = null;
        if (thread != null) {
            try {
                thread.interrupt();
            } catch (Throwable ignored) {
            }
        }
        this.lastElapsedMs = this.runStartMs > 0 ? (System.currentTimeMillis() - this.runStartMs) : this.lastElapsedMs;
        this.ui.removeCallbacks(this.counterTick);
        setDotsTouchable(true);
        refreshMarks();
        updateBallState();
        updateCounter();
    }

    /* ===================== [WAVE9] RunState.Host ===================== */

    @Override
    public boolean hostIsRunning() {
        return this.running;
    }

    @Override
    public void hostStop() {
        doLocalStop();
    }

    @Override
    public String hostName() {
        return "RootFloatService";
    }

    /**
     * [WAVE9] S1: unconditionally + idempotently remove the two transient full-screen capture layers
     * (pick mode {@link #picker} and recording {@link #recLayer}) if either is still up. Called before
     * the strip opens/refreshes and before a run starts, so a leaked touchable full-screen window can
     * never sit above the strip and swallow its Stop press.
     */
    private void dropCaptureLayers() {
        FrameLayout p = this.picker;
        if (p != null) {
            this.picker = null;
            this.picking = false;
            this.pickTip = null;
            this.pending.clear();
            this.pendingType = -1;
            Log.i("WhaleStop", "dropCaptureLayers(root): removed picker layer");
            this.ui.post(new r(this, p, 7));
        }
        FrameLayout rl = this.recLayer;
        if (rl != null) {
            this.recLayer = null;
            this.recTip = null;
            this.recording = false;
            this.recBuf.clear();
            Log.i("WhaleStop", "dropCaptureLayers(root): removed recording layer");
            this.ui.post(new r(this, rl, 5));
        }
    }

    /* ===================== [WAVE10] the REAL "Close the clicker" ===================== */

    /**
     * [WAVE10] The REAL "Close the clicker" — both Close entry points (the ⋯ More row and the ⚙
     * sheet's Options row) route here. (The ⋯ More row and the Options row are duplicates of the same
     * action; both are wired to this single method.) Each step is in its own try/catch so one failure
     * can never abort the rest, in this order:
     *   1. stop any run in EITHER host              ({@link RunState#requestStopAll()});
     *   2. DISARM the Shizuku watchdog FIRST        (the detached shell loop otherwise revives us ~5 s);
     *   3. persist {@code userClosed=true}          (sticky restart / onTaskRemoved alarm / shell relaunch);
     *   4. remove EVERY overlay window in the process (this host + the a11y host when it is alive);
     *   5. clear the ongoing foreground notification;
     *   6. disable the accessibility service if enabled (else Android restarts it forever) and say so;
     *   7. {@code stopSelf()} now and {@code android.os.Process.killProcess()} shortly after.
     */
    public void closeAppNow() {
        Log.i("WhaleGuard", "RootFloatService.closeAppNow: begin");
        // 1. stop any run in either host.
        try {
            RunState.requestStopAll();
        } catch (Throwable ignored) {
        }
        // 2. persist userClosed synchronously BEFORE disarming so no concurrent re-arm can race.
        try {
            com.lcs.tapper.inject.ShellGuard.setUserClosed(this, true);
        } catch (Throwable ignored) {
        }
        // 3. disarm the watchdog (else the shell loop resurrects us within ~5 s).
        try {
            com.lcs.tapper.inject.ShellGuard.disarm(this);
        } catch (Throwable ignored) {
        }
        // 4. tear down EVERY overlay window in the process.
        try {
            hardTearDownOverlays();
        } catch (Throwable ignored) {
        }
        try {
            if (TapService.INSTANCE != null) {
                TapService.INSTANCE.hardTearDownOverlays();
            }
        } catch (Throwable ignored) {
        }
        // 5. clear the ongoing foreground notification.
        try {
            stopForeground(true);
        } catch (Throwable ignored) {
        }
        try {
            NotificationManager nm = (NotificationManager) getSystemService("notification");
            if (nm != null) {
                nm.cancel(1001);
            }
        } catch (Throwable ignored) {
        }
        // 6. disable the accessibility service if the a11y host is enabled (same process).
        boolean a11yDisabled = false;
        try {
            a11yDisabled = TapService.disableSelfIfConnected();
        } catch (Throwable ignored) {
        }
        // 7. stopSelf() now, then kill the process after a short delay so nothing lingers.
        toast(a11yDisabled ? "Closed · accessibility service disabled" : "Closed");
        try {
            stopSelf();
        } catch (Throwable ignored) {
        }
        try {
            this.ui.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        android.os.Process.killProcess(android.os.Process.myPid());
                    } catch (Throwable ignored) {
                    }
                }
            }, 350L);
        } catch (Throwable t) {
            try {
                android.os.Process.killProcess(android.os.Process.myPid());
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * [WAVE10] Synchronously remove EVERY overlay window this host owns — the ball, the strip, the ⚙
     * sheet, the ⋯ More menu, pick mode, recording and ticket capture layers, the marks canvas,
     * markers/swipe lines and every dialog layer. Idempotent and safe to call at any time. Reuses the
     * WAVE9 {@link #dropCaptureLayers()} plus every standard close path.
     */
    // [V8] Floating XY crosshair readout badge shown above marker dots while dragging.
    private TextView crosshairHudView;
    private WindowManager.LayoutParams crosshairHudLp;

    public void showCrosshairHud(int x, int y) {
        try {
            if (this.crosshairHudView == null) {
                this.crosshairHudView = CrosshairHud.createBadge(this);
                this.crosshairHudLp = overlayParams(-2, -2, 8388659, 0, 0);
                this.crosshairHudLp.flags |= 16 | 8; // FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE
                this.wm.addView(this.crosshairHudView, this.crosshairHudLp);
            }
            CrosshairHud.update(this.crosshairHudView, x, y);
            OverlayBounds ob = boundsOrDefault();
            int bw = dp(120.0f);
            int bh = dp(32.0f);
            this.crosshairHudLp.x = OverlayBounds.clamp(x - (bw / 2), ob.left, Math.max(ob.left, ob.right - bw));
            this.crosshairHudLp.y = OverlayBounds.clamp(y - dp(68.0f), ob.top, Math.max(ob.top, ob.bottom - bh));
            this.wm.updateViewLayout(this.crosshairHudView, this.crosshairHudLp);
        } catch (Throwable ignored) {
        }
    }

    public void hideCrosshairHud() {
        TextView v = this.crosshairHudView;
        this.crosshairHudView = null;
        this.crosshairHudLp = null;
        if (v != null) {
            safeRemove(v);
        }
    }

    public void hardTearDownOverlays() {
        hideCrosshairHud();
        // Capture every top-level reference first (the close paths below null their fields).
        View[] layers = {this.ball, this.tipView, this.marksView, this.menu, this.panel, this.sheet,
                this.picker, this.recLayer, this.pointPanel, this.profLayer,
                this.recDetailLayer, this.recParamLayer, this.renameLayer};
        try { dropCaptureLayers(); } catch (Throwable ignored) {}
        try { closePicker(); } catch (Throwable ignored) {}
        try { closeMenu(); } catch (Throwable ignored) {}
        try { closeSheet(); } catch (Throwable ignored) {}
        try { closePanel(); } catch (Throwable ignored) {}
        try { closePointPanel(); } catch (Throwable ignored) {}
        try { closeProfiles(); } catch (Throwable ignored) {}
        try { closeRecDetail(); } catch (Throwable ignored) {}
        try { closeRecParams(); } catch (Throwable ignored) {}
        try { closeRename(); } catch (Throwable ignored) {}
        // Markers / swipe lines are separate windows held in lists - remove them synchronously too.
        for (View v : this.markDots) { safeRemove(v); }
        this.markDots.clear();
        this.dotLps.clear();
        for (View v : this.lineViews) { safeRemove(v); }
        this.lineViews.clear();
        this.lineMap.clear();
        this.lineLpMap.clear();
        // Synchronous safety net over the captured top-level layers, then null every field.
        for (View v : layers) { safeRemove(v); }
        this.ball = null;
        this.tipView = null;
        this.marksView = null;
        this.menu = null;
        this.panel = null;
        this.sheet = null;
        this.picker = null;
        this.recLayer = null;
        this.pointPanel = null;
        this.profLayer = null;
        this.recDetailLayer = null;
        this.recParamLayer = null;
        this.renameLayer = null;
        Log.i("WhaleGuard", "RootFloatService.hardTearDownOverlays: all overlay windows removed");
    }

    /** [WAVE9] Keep the strip's play/stop button in sync with the GLOBAL run state. */
    private void refreshPlayButton() {
        boolean any = RunState.isAnyRunning();
        boolean paused = PauseController.isPaused();
        if (this.railPlayBtn != null) {
            ThemePalette tp = ThemePalette.of(this);
            int icon = (any && !paused) ? R.drawable.ic_pause : R.drawable.ic_play;
            int bg = paused ? tp.amber : tp.green;
            this.railPlayBtn.setImageDrawable(ThemePalette.tintedIcon(this, icon, 0xFFFFFFFF));
            this.railPlayBtn.setBackground(round(bg, 12.0f));
            this.railPlayBtn.setContentDescription(paused ? "Resume" : (any ? "Pause" : "Start"));
        }
        if (this.panelStartBtn == null) {
            return;
        }
        this.panelStartBtn.setText(any ? "■" : "▶");
        this.panelStartBtn.setBackground(round(any ? P_RED : P_GREEN, 12.0f));
        this.panelStartBtn.setContentDescription(any ? "Stop" : "Start");
    }

    /* [WAVE4] suExec()/suExecFast()/ensureSu() removed — the persistent `su` shell and the blocking
       `su -c` path are gone. All injection goes through the InputInjector (Shizuku). */

    /* [WAVE4] Swipe via the active injector. No `su`: this host only ever injects through
       Shizuku (the accessibility backend needs a dispatcher this TYPE_APPLICATION_OVERLAY service
       does not have). */
    public boolean swipe(int i, int i2, int i3, int i4, long j) {
        InputInjector inj = this.injector;
        if (inj != null && inj.isReady() && inj.backend() != InputInjector.Backend.NONE
                && inj.backend() != InputInjector.Backend.ACCESSIBILITY) {
            return inj.swipe(i, i2, i3, i4, Math.max(60L, j));
        }
        return false;
    }

    /* [WAVE4] Tap via the active injector. No `su`. */
    public boolean tap(int i, int i2, long j) {
        InputInjector inj = this.injector;
        if (inj != null && inj.isReady() && inj.backend() != InputInjector.Backend.NONE
                && inj.backend() != InputInjector.Backend.ACCESSIBILITY) {
            return inj.tap(i, i2, j);
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toast(String str) {
        this.ui.post(new RunnableC0012m(this, str, 2));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void togglePanel() {
        if (this.panel != null) {
            closePanel();
        } else {
            openPanel();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePickTip(int i) {
        String str;
        TextView textView = this.pickTip;
        if (textView == null) {
            return;
        }
        if (i == 1) {
            str = (this.pending.size() == 0 ? "Swipe: tap the start point" : "Swipe: tap the end point") + " · tap here to cancel";
        } else {
            str = NAMES[i] + ": Tap the target position · tap here to cancel";
        }
        textView.setText(str);
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        if (!AbstractC0000a.a(this)) {
            stopSelf();
            return;
        }
        // [WAVE10] If the user explicitly closed the app, do not resurrect the overlay/notification
        // (a sticky restart or the shell relaunch re-creates the service, which would re-add the ball).
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "RootFloatService.onCreate: userClosed -> stopSelf");
            stopSelf();
            return;
        }
        INSTANCE = this;
        RunState.register(this); // [WAVE9] join the global run-state registry
        startForegroundSafe();
        this.wm = (WindowManager) getSystemService("window");
        this.sp = getSharedPreferences("tap", 0);
        load();
        try {
            IntentFilter intentFilter = new IntentFilter("com.lcs.tapper.CMD");
            // B2 fix: signature-level permission at every API level + RECEIVER_NOT_EXPORTED on 33+.
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(this.cmdReceiver, intentFilter, CMD_PERMISSION, null, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(this.cmdReceiver, intentFilter, CMD_PERMISSION, null);
            }
        } catch (Throwable unused) {
        }
        // [WAVE4] Root probe removed (was two "root-check" threads calling rootUsable()/checkRoot(),
        // which ran `su -c id` on every start). Build the Shizuku-first injection backend instead.
        startInjectorSetup();
        registerOverlayConfig(); // [WAVE6] re-layout the overlay on orientation/display changes
        this.ui.post(new RunnableC0016q(this, 6));
    }

    @Override // android.app.Service
    public void onDestroy() {
        // [WAVE9] leave the registry first so requestStopAll() cannot re-enter a host that is dying;
        // tearing down THIS host stops only this host (it must not reach out and stop the other).
        RunState.unregister(this);
        doLocalStop();
        dropCaptureLayers();
        closePicker();
        closeMenu();
        closePanel();
        unregisterOverlayConfig(); // [WAVE6]
        this.ui.removeCallbacksAndMessages(null);
        this.ui.post(new RunnableC0016q(this, 7));
        try {
            unregisterReceiver(this.cmdReceiver);
        } catch (Throwable unused) {
        }
        // [WAVE4] Close the injection backend (no `su` shell to tear down any more).
        try {
            InputInjector inj = this.injector;
            if (inj != null) {
                inj.close();
            }
        } catch (Throwable unused2) {
        }
        this.injector = null;
        this.humanizer = null;
        INSTANCE = null;
        super.onDestroy();
    }

    /* ===================== [WAVE5] restart-safe lifecycle ===================== */

    /**
     * START_STICKY: after a low-memory/ROM kill the system restarts us and re-delivers a {@code null}
     * Intent. We immediately re-apply the foreground notification (required within 5 s of a
     * startForegroundService, and again after a sticky restart) and bring the overlay ball back.
     * Nothing blocks the main thread here.
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // [WAVE5] restart-safe: START_STICKY + re-apply FGS/overlay (log for on-device verification).
        Log.i("WhaleGuard", "RootFloatService.onStartCommand sticky=" + (intent == null ? "null-intent" : "intent")
                + " flags=" + flags + " startId=" + startId);
        // [WAVE10] the user explicitly closed the app: never restart the FGS / overlay ball.
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "RootFloatService.onStartCommand: userClosed -> not restarting");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (INSTANCE == null) {
            INSTANCE = this;
        }
        startForegroundSafe();
        if (this.ball == null) {
            this.ui.post(new RunnableC0016q(this, 6));
        }
        return START_STICKY;
    }

    /**
     * [WAVE5] Swiping the task from recents must not kill the clicker: re-ensure the overlay,
     * directly (re)start ourselves as a foreground service, and schedule a ~1 s one-shot alarm as a
     * belt-and-braces revival (setExactAndAllowWhileIdle when permitted, else {@code set}).
     */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        // [WAVE10] the user explicitly closed the app: no direct restart, no revival alarm.
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "RootFloatService.onTaskRemoved: userClosed -> no restart/alarm");
            return;
        }
        Log.i("WhaleGuard", "RootFloatService.onTaskRemoved -> direct restart + alarm");
        if (this.ball == null) {
            this.ui.post(new RunnableC0016q(this, 6));
        }
        try {
            Intent self = new Intent(getApplicationContext(), RootFloatService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(self);
            } else {
                startService(self);
            }
        } catch (Throwable ignored) {
        }
        try {
            Intent restart = new Intent(getApplicationContext(), RootFloatService.class);
            int pFlags = PendingIntent.FLAG_CANCEL_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                pFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = Build.VERSION.SDK_INT >= 26
                    ? PendingIntent.getForegroundService(this, 7403, restart, pFlags)
                    : PendingIntent.getService(this, 7403, restart, pFlags);
            AlarmManager am = (AlarmManager) getSystemService("alarm");
            if (am != null) {
                long when = System.currentTimeMillis() + 1000L;
                boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
                try {
                    if (exact) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
                    } else {
                        am.set(AlarmManager.RTC_WAKEUP, when, pi);
                    }
                } catch (Throwable t) {
                    am.set(AlarmManager.RTC_WAKEUP, when, pi);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
