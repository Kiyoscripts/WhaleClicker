package com.lcs.tapper;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.app.AlarmManager;
import android.app.PendingIntent;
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
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.Display;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import com.lcs.tapper.human.Humanizer;
import com.lcs.tapper.inject.AccessibilityInputInjector;
import com.lcs.tapper.inject.InputInjector;
import com.lcs.tapper.inject.InputInjectorFactory;
import z.A;
import z.AbstractC0000a;
import z.B;
import z.E;
import z.F;
import z.G;
import z.J;
import z.K;
import z.L;
import z.M;
import z.N;
import z.O;
import z.P;
import z.Q;
import z.RunnableC0004e;
import z.RunnableC0012m;
import z.RunnableC0014o;
import z.RunnableC0023y;
import z.S;
import z.T;
import z.U;
import z.V;
import z.ViewOnClickListenerC0008i;
import z.ViewOnClickListenerC0019u;
import z.W;
import z.X;
import z.Y;
import z.Z;
import z.a0;
import z.b0;
import z.c0;
import z.d0;

/* JADX INFO: loaded from: classes.dex */
public class TapService extends AccessibilityService implements RunState.Host, OverlayHostController {
    private final ActionHistory actionHistory = new ActionHistory(32);
    private boolean restoringHistory = false;

    @Override public int windowType() { return 2032; }
    @Override public String hostName() { return "a11y"; }
    @Override public InputInjectorFactory.Preference mapLegacyInjectMode(int mode) {
        if (mode == 1 || mode == 2) return InputInjectorFactory.Preference.SHIZUKU;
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
    public static volatile TapService INSTANCE;
    public static final String[] NAMES = {"Tap", "Swipe", "Double tap", "long-press", "Long press 10s", "Home key", "Back key", "Open notification shade"};
    public View ball;
    public WindowManager.LayoutParams ballLp;
    public TextView fJitterTv;
    public TextView fSpeedTv;
    public TextView fTimesTv;
    public TextView fTouchTv;
    public TextView info;
    public FrameLayout kwDialog;
    public FrameLayout kwLayer;
    public LinearLayout listBox;
    public View marksView;
    public FrameLayout menu;
    public LinearLayout panel;
    public WindowManager.LayoutParams panelLp;
    public TextView pickTip;
    public FrameLayout picker;
    /** [WAVE9] the transient full-screen ticket draw/pick capture layer (was never tracked before, so
     *  it could be leaked in the WindowManager and swallow every touch, including the strip's Stop). */
    public FrameLayout ticketPickLayer;
    public FrameLayout pointPanel;
    public FrameLayout profLayer;
    public FrameLayout recDetailLayer;
    public FrameLayout recLayer;
    public FrameLayout recParamLayer;
    public TextView recTip;
    public FrameLayout renameLayer;
    public SharedPreferences sp;
    public FrameLayout ticketPanel;
    public Thread ticketThread;
    public View tipView;
    public WindowManager wm;
    public Thread worker;
    public final Handler ui = new Handler(Looper.getMainLooper());
    public final List<View> markDots = new ArrayList();
    public final List<WindowManager.LayoutParams> dotLps = new ArrayList();
    public final List<View> lineViews = new ArrayList();
    public final Map<Integer, c0> lineMap = new HashMap();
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
    public final List<a0> acts = new ArrayList();
    public final Runnable longPressRunnable = new S(this, 9);
    public int editField = 0;
    public String editBuf = "";
    public final float[] SCALES = {0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f, 10.0f};
    public final int[] LOOPS = {0, 1, 2, 3, 5, 10, 20, 50};
    public int currentPanelIndex = -1;
    public boolean renamingRec = false;
    public int execMode = 0;
    public Boolean rootOk = null;
    public float speedScale = 1.0f;
    public int loopTotal = 0;
    public boolean recording = false;
    public final List<a0> recBuf = new ArrayList();
    public long recLast = 0;

    /* [WAVE6] responsive-panel state (geometry recomputed on every config/display change). */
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
    private boolean stripLandscape = false;
    private boolean pickerHadPanel = false;
    private boolean marksHidden = false;
    public TextView stripCounterTv;
    public TextView stripIntervalTv;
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
    public FrameLayout sheet;
    private LinearLayout sheetCard;
    public volatile boolean ticketRunning = false;
    public String dbgArea = "";
    public long lastDbgAt = 0;
    public final Random rng = new Random();
    public final BroadcastReceiver cmdReceiver = new F(this, 1);
    /** B2: signature-level permission the cmdReceiver is registered under (see AndroidManifest). */
    public static final String CMD_PERMISSION = "com.lcs.tapper.permission.CMD";
    /* [INTEGRATION] Injection backend + per-run humanisation state (see INTEGRATION.md). */
    public volatile InputInjector injector;
    public volatile AccessibilityInputInjector a11yInjector;
    public volatile Humanizer humanizer;
    public volatile Humanizer ticketHumanizer;
    /** Injection preference: 0 = AUTO (Shizuku→root→a11y), 1 = SHIZUKU, 2 = ROOT, 3 = ACCESSIBILITY. */
    public int injectMode = 0;
    /** B4: capped floating-ball add retries (never retry forever every 800 ms). */
    public int ballRetries = 0;

    /* ===================== [INTEGRATION] injection-backend plumbing ===================== */

    /** Persist + apply a new injection mode (called from MainActivity). Safe if the service is down. */
    public static void setInjectMode(int mode) {
        TapService s = INSTANCE;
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

    /** (Re)build the InputInjector on a background thread (root probe / factory is not UI-safe). */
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

    /** Creates the injector for the current {@link #injectMode} and wires the a11y dispatcher. */
    public void rebuildInjector() {
        InputInjectorFactory.Preference pref;
        switch (this.injectMode) {
            case 1:
            case 2: // [WAVE4] legacy root value → Shizuku (root removed from the runtime path)
                pref = InputInjectorFactory.Preference.SHIZUKU;
                break;
            case 3:
                pref = InputInjectorFactory.Preference.ACCESSIBILITY;
                break;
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
        if (created instanceof AccessibilityInputInjector) {
            AccessibilityInputInjector a = (AccessibilityInputInjector) created;
            a.setDispatcher(new AccessibilityInputInjector.GestureDispatcher() {
                @Override
                public boolean tap(int x, int y, long ms) {
                    return dispatchTap(x, y, ms);
                }

                @Override
                public boolean swipe(int x1, int y1, int x2, int y2, long ms) {
                    return dispatchSwipe(x1, y1, x2, y2, ms);
                }
            });
            this.a11yInjector = a;
        } else {
            this.a11yInjector = null;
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
            case ROOT:
                b = "Root";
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

    /** Positional jitter for one target: humaniser when a session is live, else legacy uniform. */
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

    /** Drain a Process's stdout+stderr and wait with a hard timeout, then destroy (B6). */
    public static void drainAndWait(Process p, long timeoutMs) {
        if (p == null) {
            return;
        }
        startDrain(p.getInputStream());
        startDrain(p.getErrorStream());
        try {
            if (!p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                p.destroy();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void startDrain(final InputStream is) {
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] buf = new byte[512];
                    while (is.read(buf) > 0) {
                    }
                } catch (Throwable ignored) {
                }
            }
        }, "su-drain");
        t.setDaemon(true);
        t.start();
    }

    public void addAct(int i, int i2, int i3, int i4, int i5) {
        addAct(i, i2, i3, i4, i5, 0, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addAct(int i, int i2, int i3, int i4, int i5, int i6, int i7) {
        synchronized (this.acts) {
            this.acts.add(new a0(i, i2, i3, i4, i5, i6, i7));
            this.selected = this.acts.size() - 1;
        }
        save();
        refreshMarks();
    }

    public void addAct(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
        synchronized (this.acts) {
            this.acts.add(new a0(i, i2, i3, i4, i5, i6, i7, 0, i8));
            this.selected = this.acts.size() - 1;
        }
        save();
        refreshMarks();
    }

    public void addAct(int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8, int i9) {
        synchronized (this.acts) {
            this.acts.add(new a0(i, i2, i3, i4, i5, i6, i7, i8, i9));
            this.selected = this.acts.size() - 1;
        }
        save();
        refreshMarks();
    }

    public void addCell(LinearLayout linearLayout, View view) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, dp(48.0f), 1.0f);
        layoutParams.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout.addView(view, layoutParams);
    }

    public void addDot(int i, int i2, int i3, String str, int i4, int i5) {
        b0 b0Var = new b0(this, this);
        b0Var.a = str;
        int iDp = dp(32.0f);
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(iDp, iDp, 2032, 264, -3);
        layoutParams.gravity = 8388659;
        int i6 = iDp / 2;
        layoutParams.x = i - i6;
        layoutParams.y = i2 - i6;
        b0Var.setOnTouchListener(new G(this, layoutParams, ViewConfiguration.get(this).getScaledTouchSlop(), i4, iDp, i5, 1));
        if (this.running) {
            layoutParams.flags |= 16;
        }
        try {
            this.wm.addView(b0Var, layoutParams);
            this.markDots.add(b0Var);
            this.dotLps.add(layoutParams);
        } catch (Throwable unused) {
        }
    }

    public void addLine(a0 a0Var, int i) {
        int iDp = dp(3.0f);
        int iMin = Math.min(a0Var.b, a0Var.d);
        int iMin2 = Math.min(a0Var.c, a0Var.e);
        int i2 = iDp * 2;
        int iMax = Math.max(dp(12.0f), Math.abs(a0Var.d - a0Var.b) + i2);
        int iMax2 = Math.max(dp(12.0f), Math.abs(a0Var.e - a0Var.c) + i2);
        c0 c0Var = new c0(this, this);
        int i3 = iMin - iDp;
        float f = a0Var.b - i3;
        int i4 = iMin2 - iDp;
        float f2 = a0Var.c - i4;
        float f3 = a0Var.d - i3;
        float f4 = a0Var.e - i4;
        c0Var.b = f;
        c0Var.c = f2;
        c0Var.d = f3;
        c0Var.e = f4;
        c0Var.invalidate();
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(iMax, iMax2, 2032, 280, -3);
        layoutParams.gravity = 8388659;
        layoutParams.x = i3;
        layoutParams.y = i4;
        try {
            this.wm.addView(c0Var, layoutParams);
            this.lineViews.add(c0Var);
            this.lineMap.put(Integer.valueOf(i), c0Var);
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

    /* JADX INFO: Access modifiers changed from: private */
    public void applyTicketProfile(String str) {
        String string = this.sp.getString("ticket_prof_" + str, "");
        if (string.length() == 0) {
            toast("Save slot lost");
            return;
        }
        String[] strArrSplit = string.split("#", 3);
        if (strArrSplit.length < 3) {
            return;
        }
        int i = 0;
        try {
            this.sp.edit().putInt("ticketSpeed", Integer.parseInt(strArrSplit[0])).putInt("ticketTouch", Integer.parseInt(strArrSplit[1])).putString("ticket_zones", strArrSplit[2]).apply();
        } catch (Throwable unused) {
        }
        closeKwDialog();
        toast("Loaded: " + str);
        this.ui.postDelayed(new S(this, i), 240L);
    }

    public String areaText(int i, int i2, int i3, int i4) {
        AccessibilityNodeInfo root;
        StringBuilder sb = new StringBuilder();
        StringBuilder sb2 = new StringBuilder();
        try {
            List<AccessibilityWindowInfo> windows = getWindows();
            int size = windows == null ? 0 : windows.size();
            sb2.append("wins=");
            sb2.append(size);
            if (windows != null) {
                Iterator<AccessibilityWindowInfo> it = windows.iterator();
                while (it.hasNext()) {
                    try {
                        root = it.next().getRoot();
                    } catch (Throwable unused) {
                        root = null;
                    }
                    AccessibilityNodeInfo accessibilityNodeInfo = root;
                    if (accessibilityNodeInfo != null) {
                        CharSequence packageName = accessibilityNodeInfo.getPackageName();
                        sb2.append("|");
                        sb2.append(packageName);
                        if (packageName == null || !getPackageName().contentEquals(packageName)) {
                            collectArea(accessibilityNodeInfo, i, i2, i3, i4, sb, 0);
                        }
                    }
                }
            }
        } catch (Throwable th) {
            sb2.append(" ERR:");
            sb2.append(th);
        }
        if (sb.length() == 0) {
            try {
                AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
                sb2.append("|active=");
                sb2.append(rootInActiveWindow == null ? "null" : rootInActiveWindow.getPackageName());
                if (rootInActiveWindow != null) {
                    collectArea(rootInActiveWindow, i, i2, i3, i4, sb, 0);
                }
            } catch (Throwable unused2) {
            }
        }
        this.dbgArea = sb2.toString() + " text=[" + ((Object) sb) + "]";
        return sb.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void askTicketProfileName() {
        closeTicketPanel();
        EditText editText = new EditText(this);
        editText.setHint("Name this set of areas");
        editText.setTextSize(15.0f);
        editText.setSingleLine(true);
        editText.setBackground(null);
        editText.setPadding(0, dp(8.0f), 0, dp(8.0f));
        showSmallDialog("Save slot", "Save the current areas and settings", editText, "Save", new M(this, editText, 1));
    }

    public String boundsOf(String str) {
        try {
            AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
            if (rootInActiveWindow == null) {
                return "root=null";
            }
            List<AccessibilityNodeInfo> listFindAccessibilityNodeInfosByText = rootInActiveWindow.findAccessibilityNodeInfosByText(str);
            if (listFindAccessibilityNodeInfosByText != null && !listFindAccessibilityNodeInfosByText.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                int iMin = Math.min(3, listFindAccessibilityNodeInfosByText.size());
                for (int i = 0; i < iMin; i++) {
                    Rect rect = new Rect();
                    listFindAccessibilityNodeInfosByText.get(i).getBoundsInScreen(rect);
                    sb.append("[");
                    sb.append(rect.left);
                    sb.append(",");
                    sb.append(rect.top);
                    sb.append(",");
                    sb.append(rect.right);
                    sb.append(",");
                    sb.append(rect.bottom);
                    sb.append("]");
                }
                return sb.toString();
            }
            return "No";
        } catch (Throwable unused) {
            return "err";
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

    /* [WAVE4] Root probe HARD-DISABLED: Shizuku-only build, must never run `su`. */
    public boolean checkRoot() {
        this.rootOk = Boolean.FALSE;
        return false;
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
        S s = new S(this, 10);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            s.run();
        } else {
            this.ui.post(s);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeKeywordPick() {
        FrameLayout frameLayout = this.kwLayer;
        this.kwLayer = null;
        this.ui.post(new L(this, frameLayout, 8));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeKwDialog() {
        FrameLayout frameLayout = this.kwDialog;
        this.kwDialog = null;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            safeRemove(frameLayout);
        } else {
            this.ui.post(new L(this, frameLayout, 0));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeMenu() {
        FrameLayout frameLayout = this.menu;
        this.menu = null;
        this.ui.post(new L(this, frameLayout, 6));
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
        this.pendingShowBall = new S(this, 6);
        this.ui.postDelayed(this.pendingShowBall, 170L);
    }

    /* [WAVE7] close the ⚙ settings sheet. */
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
        this.ui.post(new L(this, frameLayout, 0));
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
        this.ui.post(new L(this, frameLayout, 7));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closePointPanel() {
        FrameLayout frameLayout = this.pointPanel;
        this.pointPanel = null;
        this.ui.post(new L(this, frameLayout, 10));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeProfiles() {
        FrameLayout frameLayout = this.profLayer;
        this.profLayer = null;
        this.ui.post(new L(this, frameLayout, 1));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeRecDetail() {
        FrameLayout frameLayout = this.recDetailLayer;
        this.recDetailLayer = null;
        this.ui.post(new L(this, frameLayout, 4));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeRecParams() {
        FrameLayout frameLayout = this.recParamLayer;
        this.recParamLayer = null;
        this.ui.post(new L(this, frameLayout, 3));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeRename() {
        FrameLayout frameLayout = this.renameLayer;
        this.renameLayer = null;
        this.ui.post(new L(this, frameLayout, 2));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeTicketPanel() {
        FrameLayout frameLayout = this.ticketPanel;
        boolean z2 = frameLayout != null;
        this.ticketPanel = null;
        this.ui.post(new L(this, frameLayout, 9));
        if (z2) {
            this.ui.postDelayed(new S(this, 11), 180L);
        }
    }

    public void collectArea(AccessibilityNodeInfo accessibilityNodeInfo, int i, int i2, int i3, int i4, StringBuilder sb, int i5) {
        if (accessibilityNodeInfo == null || i5 > 30) {
            return;
        }
        Rect rect = new Rect();
        accessibilityNodeInfo.getBoundsInScreen(rect);
        if (rect.right < i || rect.left > i3 || rect.bottom < i2 || rect.top > i4) {
            return;
        }
        CharSequence text = accessibilityNodeInfo.getText();
        if (text == null) {
            text = accessibilityNodeInfo.getContentDescription();
        }
        if (text != null) {
            sb.append(text.toString().trim());
        }
        int childCount = accessibilityNodeInfo.getChildCount();
        for (int i6 = 0; i6 < childCount; i6++) {
            collectArea(accessibilityNodeInfo.getChild(i6), i, i2, i3, i4, sb, i5 + 1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:17:0x002a  */
    public void commitField(int i, a0 a0Var) {
        int i2 = 0;
        a0 a0Var2;
        String strValueOf;
        try {
            i2 = this.editBuf.length() == 0 ? 0 : Integer.parseInt(this.editBuf);
        } catch (Throwable unused) {
        }
        synchronized (this.acts) {
            if (i >= 0) {
                try {
                    if (i < this.acts.size()) {
                        a0Var2 = this.acts.get(i);
                    } else {
                        a0Var2 = null;
                    }
                } catch (Throwable th) {
                    throw th;
                }
            } else {
                a0Var2 = null;
            }
            if (a0Var2 == null) {
                return;
            }
            int i3 = this.editField;
            if (i3 == 0) {
                int iMax = Math.max(15, Math.min(20000, i2));
                a0Var2.f = iMax;
                strValueOf = String.valueOf(iMax);
            } else {
                if (i3 != 1) {
                    if (i3 == 2) {
                        int iMax2 = Math.max(1, Math.min(5000, i2));
                        a0Var2.h = iMax2;
                        strValueOf = String.valueOf(iMax2);
                    }
                    save();
                    refreshMarks();
                    refreshInfo();
                    refreshField();
                    toast("Saved");
                }
                int iMax3 = Math.max(0, Math.min(999, i2));
                a0Var2.g = iMax3;
                strValueOf = String.valueOf(iMax3);
            }
            this.editBuf = strValueOf;
            save();
            refreshMarks();
            refreshInfo();
            refreshField();
            toast("Saved");
        }
    }

    public int countInRect(String str, int i, int i2, int i3, int i4, boolean z2) {
        List<AccessibilityNodeInfo> listFindAccessibilityNodeInfosByText;
        int i5 = 0;
        try {
            AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
            if (rootInActiveWindow == null || (listFindAccessibilityNodeInfosByText = rootInActiveWindow.findAccessibilityNodeInfosByText(str)) == null) {
                return 0;
            }
            for (AccessibilityNodeInfo accessibilityNodeInfo : listFindAccessibilityNodeInfosByText) {
                Rect rect = new Rect();
                accessibilityNodeInfo.getBoundsInScreen(rect);
                if (z2) {
                    if (rect.right >= i && rect.left <= i3 && rect.bottom >= i2 && rect.top <= i4) {
                        i5++;
                    }
                } else if (rect.centerX() >= i && rect.centerX() <= i3 && rect.centerY() >= i2 && rect.centerY() <= i4) {
                    i5++;
                }
            }
        } catch (Throwable unused) {
        }
        return i5;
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
    public void dbgTicket(int i, int[] iArr, String str, boolean z2) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - this.lastDbgAt < 1000) {
            return;
        }
        this.lastDbgAt = jCurrentTimeMillis;
        areaText(iArr[0], iArr[1], iArr[2], iArr[3]);
        logTicket("Area" + (i + 1) + " [" + iArr[0] + "," + iArr[1] + "," + iArr[2] + "," + iArr[3] + "] kw=[" + str + "] " + this.dbgArea + " hit=" + z2);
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

    /** [INTEGRATION] Double tap via the active injector, else the a11y dispatchGesture path. */
    public boolean doubleTap(int i, int i2, long j) {
        InputInjector inj = this.injector;
        if (inj != null && inj.backend() != InputInjector.Backend.ACCESSIBILITY
                && inj.backend() != InputInjector.Backend.NONE) {
            boolean a = inj.tap(i, i2, j);
            sleepQuiet(90L);
            boolean b = inj.tap(i, i2, j);
            return a || b;
        }
        return dispatchDoubleTap(i, i2, j);
    }

    /** Raw accessibility double-tap (single AccessibilityService gesture with two strokes). */
    public boolean dispatchDoubleTap(int i, int i2, long j) {
        Path path = new Path();
        float f = i;
        float f2 = i2;
        path.moveTo(f, f2);
        Path path2 = new Path();
        path2.moveTo(f, f2);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        long jMax = Math.max(20L, Math.min(j, 400L));
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0L, jMax));
        builder.addStroke(new GestureDescription.StrokeDescription(path2, jMax + 70, jMax));
        try {
            return dispatchGesture(builder.build(), null, null);
        } catch (Throwable unused) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int dp(float f) {
        return (int) ((f * getResources().getDisplayMetrics().density) + 0.5f);
    }

    public String dumpActs() {
        StringBuilder sb = new StringBuilder();
        synchronized (this.acts) {
            for (a0 a0Var : this.acts) {
                sb.append(ProfileCodec.encodeEntry(a0Var.a, a0Var.b, a0Var.c, a0Var.d, a0Var.e,
                        a0Var.f, a0Var.g, a0Var.h, a0Var.i, a0Var.j));
                sb.append(';');
            }
        }
        // [WAVE5] B5: always the canonical 10-field format, tagged with the version marker.
        return ProfileCodec.versioned(sb.toString());
    }

    public void editAt(int i, int i2, int i3) {
        synchronized (this.acts) {
            if (i >= 0) {
                if (i < this.acts.size()) {
                    a0 a0Var = this.acts.get(i);
                    if (i2 != 0) {
                        int i4 = this.interval;
                        int i5 = a0Var.f;
                        if (i5 > 0) {
                            i4 = i5;
                        }
                        a0Var.f = Math.max(15, Math.min(20000, i4 + i2));
                    }
                    if (i3 != 0) {
                        int i6 = a0Var.g;
                        if (i6 <= 0) {
                            i6 = 1;
                        }
                        a0Var.g = Math.max(1, Math.min(999, i6 + i3));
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

    public void editSelected(int i, int i2) {
        synchronized (this.acts) {
            if (this.acts.isEmpty()) {
                return;
            }
            int i3 = this.selected;
            if (i3 < 0 || i3 >= this.acts.size()) {
                this.selected = this.acts.size() - 1;
            }
            a0 a0Var = this.acts.get(this.selected);
            if (i != 0) {
                int i4 = this.interval;
                int i5 = a0Var.f;
                if (i5 > 0) {
                    i4 = i5;
                }
                a0Var.f = Math.max(15, Math.min(20000, i4 + i));
            }
            if (i2 != 0) {
                int i6 = a0Var.g;
                if (i6 <= 0) {
                    i6 = 1;
                }
                a0Var.g = Math.max(1, Math.min(999, i6 + i2));
            }
            save();
            refreshMarks();
            refreshInfo();
        }
    }

    public void enterKeywordPick(int i) {
        closePointPanel();
        closeKeywordPick();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(855638016);
        TextView textView = new TextView(this);
        textView.setText("Tap the text to recognise(e.g.'Buy now''Tickets available')");
        textView.setTextColor(-15658216);
        textView.setTextSize(14.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(12.0f));
        textView.setBackground(roundStroke(-134217729, 22.0f, -1840912));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 49);
        layoutParams.topMargin = dp(70.0f);
        frameLayout.addView(textView, layoutParams);
        frameLayout.setOnTouchListener(new T(this, i, 0));
        WindowManager.LayoutParams layoutParamsOverlayParams = overlayParams(-1, -1, 8388659, 0, 0);
        this.kwLayer = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParamsOverlayParams);
            popIn(textView);
            fadeIn(frameLayout);
        } catch (Throwable unused) {
            this.kwLayer = null;
        }
    }

    public void enterPicker(int i) {
        if (this.picking) {
            return;
        }
        this.picking = true;
        // [WAVE7] get the screen out of the way: hide the strip, the bubble and the markers.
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
        frameLayout.setOnTouchListener(new T(this, i, 1));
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
    public void enterTicketDraw() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(855638016);
        d0 d0Var = new d0(this, this);
        frameLayout.addView(d0Var, new FrameLayout.LayoutParams(-1, -1));
        TextView textView = new TextView(this);
        textView.setText("Drag to draw a recognition area, release to save");
        textView.setTextColor(-15658216);
        textView.setTextSize(14.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(12.0f));
        textView.setBackground(roundStroke(-134217729, 22.0f, -1840912));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 49);
        layoutParams.topMargin = dp(70.0f);
        frameLayout.addView(textView, layoutParams);
        frameLayout.setOnTouchListener(new P(this, d0Var, frameLayout));
        this.ticketPickLayer = frameLayout; // [WAVE9] track it so it can always be removed
        try {
            this.wm.addView(frameLayout, overlayParams(-1, -1, 8388659, 0, 0));
            popIn(textView);
            fadeIn(frameLayout);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enterTicketPickPoint() {
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(570425344);
        TextView textView = new TextView(this);
        textView.setText("Tap the position to click directly");
        textView.setTextColor(-15658216);
        textView.setTextSize(14.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setGravity(17);
        textView.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(12.0f));
        textView.setBackground(roundStroke(-134217729, 22.0f, -1840912));
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 49);
        layoutParams.topMargin = dp(70.0f);
        frameLayout.addView(textView, layoutParams);
        frameLayout.setOnTouchListener(new N(this, frameLayout));
        this.ticketPickLayer = frameLayout; // [WAVE9] track it so it can always be removed
        try {
            this.wm.addView(frameLayout, overlayParams(-1, -1, 8388659, 0, 0));
            popIn(textView);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* [INTEGRATION] Every touch now goes through the active InputInjector (Shizuku/root/a11y) and its
     * position is humanised via {@link #jitterPoint}. Global actions (home/back/notify) keep using
     * performGlobalAction, which works for the always-present accessibility service regardless of the
     * selected injection backend. */
    public void exec(a0 a0Var) {
        // [WAVE9] S4: no tap may fire after Stop - the worker re-checks this before every call and this
        // guard makes the guarantee local to exec() as well.
        if (!this.running) {
            return;
        }
        int[] p;
        int[] q;
        try {
            this.tapCount++; // [WAVE7] live counter
            int i2 = a0Var.a;
            int i3 = a0Var.i;
            switch (i2) {
                case 0:
                    if (keywordOk(a0Var)) {
                        p = jitterPoint(ox(a0Var.b), oy(a0Var.c), i3);
                        tap(p[0], p[1], a0Var.a());
                    }
                    break;
                case 1:
                    p = jitterPoint(ox(a0Var.b), oy(a0Var.c), i3);
                    q = jitterPoint(ox(a0Var.d), oy(a0Var.e), i3);
                    swipe(p[0], p[1], q[0], q[1], a0Var.a());
                    break;
                case 2:
                    p = jitterPoint(ox(a0Var.b), oy(a0Var.c), i3);
                    doubleTap(p[0], p[1], a0Var.a());
                    break;
                case 3:
                    p = jitterPoint(ox(a0Var.b), oy(a0Var.c), i3);
                    tap(p[0], p[1], 800L);
                    break;
                case 4:
                    p = jitterPoint(ox(a0Var.b), oy(a0Var.c), i3);
                    tap(p[0], p[1], 10000L);
                    break;
                case 5:
                    performGlobalAction(2);
                    break;
                case 6:
                    performGlobalAction(1);
                    break;
                case 7:
                    performGlobalAction(4);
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

    public String findTextIn(AccessibilityNodeInfo accessibilityNodeInfo, int i, int i2, int i3) {
        if (accessibilityNodeInfo == null || i3 > 40) {
            return null;
        }
        Rect rect = new Rect();
        accessibilityNodeInfo.getBoundsInScreen(rect);
        if (!rect.contains(i, i2)) {
            return null;
        }
        int childCount = accessibilityNodeInfo.getChildCount();
        for (int i4 = 0; i4 < childCount; i4++) {
            String strFindTextIn = findTextIn(accessibilityNodeInfo.getChild(i4), i, i2, i3 + 1);
            if (strFindTextIn != null && strFindTextIn.trim().length() > 0) {
                return strFindTextIn;
            }
        }
        CharSequence text = accessibilityNodeInfo.getText();
        if (text == null) {
            text = accessibilityNodeInfo.getContentDescription();
        }
        if (text == null) {
            return null;
        }
        return text.toString().trim();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void finishPick(int i) {
        int i2;
        int i3;
        int i4;
        int i5;
        int i6 = 2;
        if (i != 1) {
            i6 = i == 0 || i == 1 || i == 2 || i == 3 || i == 4 ? 1 : 0;
        }
        if (this.pending.size() >= i6 && i6 > 0) {
            int i7 = this.sp.getInt("defSpeed", 50);
            int i8 = this.sp.getInt("defTimes", 0);
            int i9 = this.sp.getInt("defTouch", 10);
            int i10 = this.sp.getInt("defJitter", 3);
            int[] iArr = this.pending.get(0);
            if (i == 1) {
                int[] iArr2 = this.pending.get(1);
                i2 = iArr[0];
                i3 = iArr[1];
                i4 = iArr2[0];
                i5 = iArr2[1];
            } else {
                i2 = iArr[0];
                i3 = iArr[1];
                i4 = 0;
                i5 = 0;
            }
            addAct(i, i2, i3, i4, i5, i7, i8, i9, i10);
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
        this.ui.post(new L(this, frameLayout, 5));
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
        this.ui.postDelayed(new RunnableC0014o(this, frameLayout, view, 5), 500L);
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

    public static a0 getAct(int i) {
        TapService tapService = INSTANCE;
        if (tapService == null) {
            return null;
        }
        synchronized (tapService.acts) {
            if (i >= 0) {
                if (i < tapService.acts.size()) {
                    return tapService.acts.get(i);
                }
            }
            return null;
        }
    }

    public static int globalInterval() {
        TapService tapService = INSTANCE;
        if (tapService == null) {
            return 500;
        }
        return tapService.interval;
    }

    public void hideBallIcon() {
        S s = new S(this, 4);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            s.run();
        } else {
            this.ui.post(s);
        }
    }

    public void initMarks() {
        if (this.marksView != null) {
            return;
        }
        J j = new J(this, this);
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-1, -1, 2032, 280, -3);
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

    public boolean keywordOk(a0 a0Var) {
        String str = a0Var.j;
        if (str == null) {
            return true;
        }
        String strTrim = str.trim();
        if (strTrim.length() == 0) {
            return true;
        }
        try {
            AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
            if (rootInActiveWindow == null) {
                return true;
            }
            List<AccessibilityNodeInfo> listFindAccessibilityNodeInfosByText = rootInActiveWindow.findAccessibilityNodeInfosByText(strTrim);
            if (listFindAccessibilityNodeInfosByText != null && !listFindAccessibilityNodeInfosByText.isEmpty()) {
                int iDp = dp(420.0f);
                for (AccessibilityNodeInfo accessibilityNodeInfo : listFindAccessibilityNodeInfosByText) {
                    Rect rect = new Rect();
                    accessibilityNodeInfo.getBoundsInScreen(rect);
                    if (Math.hypot(rect.centerX() - a0Var.b, rect.centerY() - a0Var.c) <= iDp) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Throwable unused) {
            return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void liveLine(int i, int i2, int i3, int i4, int i5) {
        c0 c0Var = this.lineMap.get(Integer.valueOf(i));
        WindowManager.LayoutParams layoutParams = this.lineLpMap.get(Integer.valueOf(i));
        if (c0Var == null || layoutParams == null) {
            return;
        }
        int iDp = dp(3.0f);
        int iMin = Math.min(i2, i4);
        int iMin2 = Math.min(i3, i5);
        int i6 = iDp * 2;
        int iMax = Math.max(dp(12.0f), Math.abs(i4 - i2) + i6);
        int iMax2 = Math.max(dp(12.0f), Math.abs(i5 - i3) + i6);
        int i7 = iMin - iDp;
        layoutParams.x = i7;
        int i8 = iMin2 - iDp;
        layoutParams.y = i8;
        layoutParams.width = iMax;
        layoutParams.height = iMax2;
        c0Var.b = i2 - i7;
        c0Var.c = i3 - i8;
        c0Var.d = i4 - i7;
        c0Var.e = i5 - i8;
        c0Var.invalidate();
        try {
            this.wm.updateViewLayout(c0Var, layoutParams);
        } catch (Throwable unused) {
        }
    }

    public void load() {
        List<a0> list = this.acts;
        a0 a0Var = null;
        this.interval = this.sp.getInt("interval", 500);
        this.showMarks = this.sp.getBoolean("showMarks", true);
        this.execMode = this.sp.getInt("execMode", 0);
        this.injectMode = this.sp.getInt("injectMode", 0);
        this.speedScale = this.sp.getFloat("speedScale", 1.0f);
        this.loopTotal = this.sp.getInt("loopTotal", 0);
        this.correctOffset = this.sp.getBoolean("correctOffset", false);
        this.offsetX = this.sp.getInt("offsetX", 0);
        this.offsetY = this.sp.getInt("offsetY", 0);
        String string = this.sp.getString("acts", "");
        this.ui.post(new S(this, 2));
        // [WAVE5] B5/B12: one tolerant parser (version tag + 10/9/7/5 fields; malformed entries are
        // skipped instead of reusing a stale object).
        List<ProfileCodec.Action> parsed = ProfileCodec.decode(string);
        synchronized (this.acts) {
            this.acts.clear();
            for (ProfileCodec.Action act : parsed) {
                a0 a0Var2 = new a0(act.v[0], act.v[1], act.v[2], act.v[3], act.v[4], act.v[5], act.v[6], act.v[7], act.v[8]);
                if (act.keyword != null) {
                    a0Var2.j = act.keyword;
                }
                this.acts.add(a0Var2);
            }
        }
        migrateRecordingsOnce(); // [WAVE7] make the user's legacy combos loop
    }

    /** [WAVE7] one-shot migration flag (stored in the "tap" prefs). */
    private static final String REC_LOOP_MIGRATED = "recLoopMigrated_v1";

    /**
     * [WAVE7] Migrate legacy recorded combos ONCE so they loop instead of playing a single cycle.
     * Legacy recordings were written as {@code scale#1#acts} (1 = the implicit "play once" default);
     * new recordings use {@code scale#0#acts} (0 = run forever). Only the loop field is rewritten; the
     * action body is never touched, so no saved data is lost or corrupted. Guarded by
     * {@link #REC_LOOP_MIGRATED}.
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
                    continue;
                }
                try {
                    if (Integer.parseInt(parts[1].trim()) == 1) {
                        ed.putString("rec_" + name, parts[0] + "#0#" + parts[2]);
                        changed = true;
                    }
                } catch (Throwable ignored) {
                }
            }
            ed.putBoolean(REC_LOOP_MIGRATED, true).apply();
            if (changed) {
                Log.i("WhaleGuard", "TapService: migrated legacy rec_* combos to loop=∞");
            }
        } catch (Throwable ignored) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadProfile(String str) {
        String string = this.sp.getString("prof_" + str, "");
        ArrayList arrayList = new ArrayList();
        // [WAVE5] B5/B12: tolerant shared parser — a profile saved by ANY host (10-field tagged) or
        // an old one (9/7/5-field, untagged) loads without silently dropping keyword actions.
        for (ProfileCodec.Action act : ProfileCodec.decode(string)) {
            a0 a0Var = new a0(act.v[0], act.v[1], act.v[2], act.v[3], act.v[4], act.v[5], act.v[6], act.v[7], act.v[8]);
            if (act.keyword != null) {
                a0Var.j = act.keyword;
            }
            arrayList.add(a0Var);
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
            a0 a0Var = new a0(act.v[0], act.v[1], act.v[2], act.v[3], act.v[4], act.v[5], act.v[6], act.v[7], act.v[8]);
            if (act.keyword != null) {
                a0Var.j = act.keyword;
            }
            arrayList.add(a0Var);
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

    /** B10: hard cap for the ticket log (bytes) — the file is truncated once it grows past this. */
    private static final long TICKET_LOG_CAP = 256L * 1024L;

    public void logTicket(String str) {
        try {
            File externalFilesDir = getExternalFilesDir(null);
            if (externalFilesDir == null) {
                return;
            }
            File logFile = new File(externalFilesDir, "ticket.log");
            // B10: rotate/truncate instead of appending forever (the file used to grow unbounded).
            if (logFile.length() > TICKET_LOG_CAP) {
                FileWriter truncate = new FileWriter(logFile, false);
                truncate.close();
            }
            FileWriter fileWriter = new FileWriter(logFile, true);
            fileWriter.write(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + str + "\n");
            fileWriter.close();
        } catch (Throwable unused) {
        }
    }

    public String loopText() {
        int i = this.loopTotal;
        return i <= 0 ? "∞" : String.valueOf(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long minGap(int i) {
        if (i == 0) {
            return 15L;
        }
        if (i == 1) {
            return 300L;
        }
        if (i == 2) {
            return 200L;
        }
        if (i != 3) {
            return i != 4 ? 35L : 10150L;
        }
        return 820L;
    }

    public String modeText() {
        // [WAVE5] B13: report the live injection backend (was the stale, dead execMode Root/a11y text).
        return injectModeLabel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveAct(int i, int i2, int i3, int i4) {
        synchronized (this.acts) {
            if (i >= 0) {
                if (i < this.acts.size()) {
                    a0 a0Var = this.acts.get(i);
                    if (a0Var.a == 1 && i2 == 1) {
                        a0Var.d = i3;
                        a0Var.e = i4;
                    } else {
                        a0Var.b = i3;
                        a0Var.c = i4;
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
        frameLayout.setOnClickListener(new X(this, 7));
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
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, -2));
        int i = 2;
        int[] iArr = {0, 1, 2, 3};
        for (int i2 = 0; i2 < 4; i2++) {
            int i3 = iArr[i2];
            TextView textView2 = new TextView(this);
            textView2.setText(NAMES[iArr[i2]]);
            textView2.setTextSize(15.0f);
            textView2.setTextColor(P_TXT);
            textView2.setPadding(dp(18.0f), dp(14.0f), dp(18.0f), dp(14.0f));
            textView2.setOnClickListener(new V(this, i3, i));
            linearLayout2.addView(textView2, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView textView3 = new TextView(this);
        textView3.setText("Cancel");
        textView3.setTextSize(15.0f);
        textView3.setTextColor(P_ACCENT);
        textView3.setTypeface(Typeface.DEFAULT_BOLD);
        textView3.setGravity(17);
        textView3.setPadding(dp(18.0f), dp(12.0f), dp(18.0f), dp(16.0f));
        textView3.setOnClickListener(new X(this, 8));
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
    private static final int P_TICKET_CHIP = -1574673; // #E7F8EF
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
     * [WAVE7] COMPACT floating strip (see RootFloatService for the full rationale). Portrait = a slim
     * ~248dp-wide 3-row card; landscape = the SAME strip as one horizontal ~60dp toolbar row. All the
     * heavy controls live in the ⚙ sheet ({@link #openSheet}).
     */
    public void openPanel() {
        if (this.panel != null) {
            return;
        }
        // [WAVE9] S1: remove any leftover full-screen pick/record/ticket layer before the strip opens.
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
                Log.i("WhaleStop", "a11y strip press: own=" + running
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

    /* ---------- [WAVE7] the ⚙ settings sheet ---------- */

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
            }
        });

        // ---- header: title + subtitle + mode chip + Ticket + vector close ----
        LinearLayout header = buttonRow();
        header.setGravity(16);
        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(1);
        titleWrap.addView(tv("Whale Settings", 16.0f, tp.txt, true));
        titleWrap.addView(tv("Humanizer · Profiles · Overlay", 11.5f, tp.sub, false));
        header.addView(titleWrap, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView chip = pillChip(modeChipText(), tp.accentSoft, tp.accent);
        chip.setTag("modeChip");
        LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(-2, dp(28.0f));
        chipLp.rightMargin = dp(6.0f);
        header.addView(chip, chipLp);
        TextView ticket = tv("Ticket", 11.0f, tp.green, true);
        ticket.setGravity(17);
        ticket.setSingleLine(true);
        ticket.setPadding(dp(10.0f), 0, dp(10.0f), 0);
        ticket.setBackground(round(tp.greenSoft, 14.0f));
        ticket.setContentDescription("Ticket mode");
        ticket.setOnClickListener(new K(this, 10));
        LinearLayout.LayoutParams ticketLp = new LinearLayout.LayoutParams(-2, dp(34.0f));
        ticketLp.rightMargin = dp(6.0f);
        header.addView(ticket, ticketLp);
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
                    card.setBackground(roundStroke(ThemePalette.withOverlayAlpha(TapService.this, tp.surface), 20.0f, tp.border));
                }
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                SidebarUi.updateSide(TapService.this, TapService.this.ball, sp.getBoolean(SidebarUi.PREF_DOCK_RIGHT, true));
            }
        });
        opBox.addView(opSeek, new LinearLayout.LayoutParams(-1, -2));
        card.addView(opBox, opLp);

        TextView status = tv("", 12.0f, tp.sub, false);
        status.setTag("status");
        this.info = status;
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = dp(8.0f);
        card.addView(status, statusLp);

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

    /* ---------- [WAVE7] tiny "more" overflow menu ---------- */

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
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48.0f)));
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
        add.setOnClickListener(new K(this, 12));
        Button delLast = btn("Delete last", P_CHIP, P_TXT);
        delLast.setOnClickListener(new K(this, 14));
        Button clear = btn("Clear", P_CHIP, P_RED);
        clear.setOnClickListener(new K(this, 15));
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

    private LinearLayout stepper(String label, String valueTag, String minusText, View.OnClickListener minusL,
                                 String plusText, View.OnClickListener plusL) {
        LinearLayout row = buttonRow();
        row.setGravity(16);
        row.addView(tv(label, 12.0f, P_SUB, false), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button minus = btn(minusText, P_CHIP, P_TXT);
        minus.setOnClickListener(minusL);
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
        plus.setOnClickListener(plusL);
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
        LinearLayout s1 = stepper("Speed", "scale", "-100", editListener(-100, 0), "+100", editListener(100, 0));
        LinearLayout.LayoutParams s1Lp = new LinearLayout.LayoutParams(-1, -2);
        s1Lp.topMargin = dp(8.0f);
        sec.addView(s1, s1Lp);
        LinearLayout s2 = stepper("Count", "loop", "-1", editListener(0, -1), "+1", editListener(0, 1));
        LinearLayout.LayoutParams s2Lp = new LinearLayout.LayoutParams(-1, -2);
        s2Lp.topMargin = dp(8.0f);
        sec.addView(s2, s2Lp);
        // [WAVE7] Loop (run cycles): 0 = ∞.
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

    private View.OnClickListener editListener(final int by, final int loop) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editSelected(by, loop);
            }
        };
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
        profs.setOnClickListener(new K(this, 18));
        addCell(r1, save);
        addCell(r1, profs);
        sec.addView(r1, r1Lp);
        LinearLayout r2 = buttonRow();
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(-1, -2);
        r2Lp.topMargin = dp(8.0f);
        Button rec = btn("● Record combo", P_PURPLE, P_CARD);
        rec.setOnClickListener(new K(this, 19));
        Button recP = btn("Record profile…", P_CHIP, P_TXT);
        recP.setOnClickListener(new K(this, 20));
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
        content.setVisibility(View.GONE);
        content.addView(optionRow("marks", this.showMarks ? "Show marks ON" : "Show marks OFF", new K(this, 17)), pad8());
        content.addView(optionRow("offset", this.correctOffset ? "Offset fix ON" : "Offset fix OFF", new K(this, 16)), pad8());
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
        quit.setOnClickListener(new K(this, 21));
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

    private String actionRowText(int index, a0 h) {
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

    private View buildActionRow(final int index, a0 h) {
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
            this.panel.setPadding(dp(16.0f), landscape ? dp(12.0f) : dp(14.0f), dp(16.0f), landscape ? dp(12.0f) : dp(16.0f));
        }
    }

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
        lp.gravity = 8388659;
        if (land) {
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

    /** Re-clamp the width of every centred popup card (ticket panel, keyword dialogs, …). */
    public void reclampCards() {
        View[] layers = {this.ticketPanel, this.kwDialog, this.kwLayer, this.pointPanel, this.profLayer,
                this.recLayer, this.recParamLayer, this.recDetailLayer, this.renameLayer, this.picker, this.sheet};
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


    /* JADX INFO: Access modifiers changed from: private */
    public void openPointPanel(int i) {
        Button buttonBtn;
        View.OnClickListener k = null;
        closePointPanel();
        synchronized (this.acts) {
            if (i >= 0) {
                if (i < this.acts.size()) {
                    a0 a0Var = this.acts.get(i);
                    this.currentPanelIndex = i;
                    int i2 = 0;
                    this.editField = 0;
                    int i3 = this.interval;
                    int i4 = a0Var.f;
                    if (i4 > 0) {
                        i3 = i4;
                    }
                    this.editBuf = String.valueOf(i3);
                    FrameLayout frameLayout = new FrameLayout(this);
                    frameLayout.setBackgroundColor(1426063360);
                    frameLayout.setOnClickListener(new K(this, 3));
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setOrientation(1);
                    syncTheme();
                    linearLayout.setBackground(roundStroke(P_CARD, 26.0f, P_BORDER));
                    linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
                    linearLayout.setOnClickListener(new K(this, 7));
                    TextView textView = new TextView(this);
                    textView.setText("Point " + (i + 1) + " · " + NAMES[a0Var.a]);
                    textView.setTextSize(16.0f);
                    textView.setTextColor(-15658216);
                    textView.setTypeface(Typeface.DEFAULT_BOLD);
                    linearLayout.addView(textView);
                    LinearLayout linearLayoutFieldRow = fieldRow("Speed ms");
                    TextView textView2 = (TextView) linearLayoutFieldRow.getChildAt(1);
                    this.fSpeedTv = textView2;
                    textView2.setOnClickListener(new U(this, a0Var, i2));
                    linearLayout.addView(linearLayoutFieldRow);
                    LinearLayout linearLayoutFieldRow2 = fieldRow("Count");
                    TextView textView3 = (TextView) linearLayoutFieldRow2.getChildAt(1);
                    this.fTimesTv = textView3;
                    textView3.setOnClickListener(new U(this, a0Var, 1));
                    linearLayout.addView(linearLayoutFieldRow2);
                    LinearLayout linearLayoutFieldRow3 = fieldRow("Touch ms");
                    TextView textView4 = (TextView) linearLayoutFieldRow3.getChildAt(1);
                    this.fTouchTv = textView4;
                    textView4.setOnClickListener(new U(this, a0Var, 2));
                    linearLayout.addView(linearLayoutFieldRow3);
                    TextView textView5 = new TextView(this);
                    textView5.setText("Tap a row to edit it: Count 0 = run forever");
                    textView5.setTextSize(11.0f);
                    textView5.setTextColor(-6643544);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams.topMargin = dp(8.0f);
                    linearLayout.addView(textView5, layoutParams);
                    String[][] strArr = {new String[]{"1", "2", "3"}, new String[]{"4", "5", "6"}, new String[]{"7", "8", "9"}, new String[]{"Clear", "0", "OK"}};
                    int i5 = 0;
                    while (true) {
                        int i6 = -136984;
                        int i7 = -2543579;
                        if (i5 >= 4) {
                            break;
                        }
                        String[] strArr2 = strArr[i5];
                        LinearLayout linearLayout2 = new LinearLayout(this);
                        linearLayout2.setOrientation(i2);
                        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(44.0f));
                        layoutParams2.topMargin = dp(6.0f);
                        linearLayout2.setLayoutParams(layoutParams2);
                        int length = strArr2.length;
                        int i8 = 0;
                        while (i8 < length) {
                            String str = strArr2[i8];
                            if ("OK".equals(str)) {
                                buttonBtn = btn(str, -15047937, -1);
                            } else {
                                buttonBtn = "Clear".equals(str) ? btn(str, i6, i7) : btn(str, -854793, -15000546);
                            }
                            if ("OK".equals(str)) {
                                buttonBtn.setOnClickListener(new ViewOnClickListenerC0019u(this, i, a0Var, 2));
                            } else if ("Clear".equals(str)) {
                                buttonBtn.setOnClickListener(new K(this, 8));
                            } else {
                                buttonBtn.setOnClickListener(new Q(this, 2, str));
                            }
                            addCell(linearLayout2, buttonBtn);
                            i8++;
                            i7 = -2543579;
                            i6 = -136984;
                        }
                        linearLayout.addView(linearLayout2);
                        i5++;
                        i2 = 0;
                    }
                    LinearLayout linearLayout3 = new LinearLayout(this);
                    linearLayout3.setOrientation(0);
                    LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(44.0f));
                    layoutParams3.topMargin = dp(8.0f);
                    linearLayout3.setLayoutParams(layoutParams3);
                    Button buttonBtn2 = btn("Delete this point", -136984, -2543579);
                    buttonBtn2.setOnClickListener(new V(this, i, 0));
                    Button buttonBtn3 = btn("Close", -854793, -15000546);
                    buttonBtn3.setOnClickListener(new K(this, 9));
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
        frameLayout.setOnClickListener(new K(this, 22));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int i = -1;
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        float f = 14.0f;
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new K(this, 23));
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
        viewBtn.setOnClickListener(new K(this, 24));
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
            textView4.setOnClickListener(new Q(this, 3, str));
            Button buttonBtn = btn("Load", -1577217, -15047937);
            LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(dp(58.0f), dp(36.0f));
            layoutParams5.rightMargin = dp(6.0f);
            linearLayout3.addView(buttonBtn, layoutParams5);
            buttonBtn.setOnClickListener(new Q(this, 4, str));
            Button buttonBtn2 = btn("Del", -136984, -2543579);
            LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(dp(44.0f), dp(36.0f));
            layoutParams6.rightMargin = dp(8.0f);
            linearLayout3.addView(buttonBtn2, layoutParams6);
            buttonBtn2.setOnClickListener(new Q(this, 5, str));
            linearLayout2.addView(linearLayout3);
            i = -1;
            f = 14.0f;
        }
        View viewBtn2 = btn("Back to panel", -15047937, -1);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, dp(44.0f));
        layoutParams7.topMargin = dp(8.0f);
        linearLayout.addView(viewBtn2, layoutParams7);
        viewBtn2.setOnClickListener(new K(this, 25));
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
        int i = 3;
        int i2 = 1;
        int i3 = 0;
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
        frameLayout.setOnClickListener(new X(this, 2));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new X(this, i));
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
        buttonBtn.setOnClickListener(new Y(this, str, buttonBtn, i3));
        Button buttonBtn2 = btn("Combo count  " + fmtLoop(curLoopOf(str)), -854793, -15000546);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams3.topMargin = dp(8.0f);
        linearLayout.addView(buttonBtn2, layoutParams3);
        buttonBtn2.setOnClickListener(new Y(this, str, buttonBtn2, i2));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(46.0f));
        layoutParams4.topMargin = dp(12.0f);
        linearLayout2.setLayoutParams(layoutParams4);
        Button buttonBtn3 = btn("Load", -15047937, -1);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams5.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout2.addView(buttonBtn3, layoutParams5);
        buttonBtn3.setOnClickListener(new Q(this, 9, str));
        Button buttonBtn4 = btn("Rename", -854793, -15000546);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams6.setMargins(dp(3.0f), 0, dp(3.0f), 0);
        linearLayout2.addView(buttonBtn4, layoutParams6);
        buttonBtn4.setOnClickListener(new Q(this, 10, str));
        Button buttonBtn5 = btn("Delete", -136984, -2543579);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams7.setMargins(dp(3.0f), 0, dp(3.0f), 0);
        linearLayout2.addView(buttonBtn5, layoutParams7);
        buttonBtn5.setOnClickListener(new Q(this, 11, str));
        Button buttonBtn6 = btn("Close", -854793, -15000546);
        LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(0, dp(46.0f), 1.0f);
        layoutParams8.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout2.addView(buttonBtn6, layoutParams8);
        buttonBtn6.setOnClickListener(new X(this, 4));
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
        frameLayout.setOnClickListener(new K(this, 29));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int i2 = -1;
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        float f = 14.0f;
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new X(this, 0));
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
            LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(i2, -2);
            layoutParams4.bottomMargin = dp(6.0f);
            linearLayout3.setLayoutParams(layoutParams4);
            String string = this.sp.getString("rec_" + str, "");
            if (string == null || (iIndexOf = string.indexOf(35, string.indexOf(35) + 1)) <= 0) {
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
            textView5.setOnClickListener(new Q(this, 6, str));
            Button buttonBtn = btn("Load", -1577217, -15047937);
            LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(dp(56.0f), dp(34.0f));
            layoutParams5.rightMargin = dp(6.0f);
            linearLayout3.addView(buttonBtn, layoutParams5);
            buttonBtn.setOnClickListener(new Q(this, 7, str));
            Button buttonBtn2 = btn("Del", -136984, -2543579);
            LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(dp(42.0f), dp(34.0f));
            layoutParams6.rightMargin = dp(8.0f);
            linearLayout3.addView(buttonBtn2, layoutParams6);
            buttonBtn2.setOnClickListener(new Q(this, 8, str));
            linearLayout2.addView(linearLayout3);
            i2 = -1;
            f = 14.0f;
        }
        View viewBtn = btn("Done", -15047937, -1);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, dp(44.0f));
        layoutParams7.topMargin = dp(12.0f);
        linearLayout.addView(viewBtn, layoutParams7);
        viewBtn.setOnClickListener(new X(this, 1));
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
        if (!this.renamingRec) {
            this.renamingRec = false;
        }
        closeRename();
        closeProfiles();
        closePanel();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(1426063360);
        frameLayout.setOnClickListener(new K(this, 26));
        LinearLayout linearLayout = new LinearLayout(this);
        int i = 1;
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1512206));
        linearLayout.setPadding(dp(16.0f), dp(14.0f), dp(16.0f), dp(14.0f));
        linearLayout.setOnClickListener(new K(this, 27));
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
        int i2 = 4;
        buttonBtn.setOnClickListener(new ViewOnClickListenerC0008i(this, editText, str, i2));
        Button buttonBtn2 = btn("Cancel", -854793, -15000546);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(44.0f));
        layoutParams4.topMargin = dp(8.0f);
        linearLayout.addView(buttonBtn2, layoutParams4);
        buttonBtn2.setOnClickListener(new K(this, 28));
        frameLayout.addView(cardScroll(linearLayout, 300.0f));
        WindowManager.LayoutParams layoutParams5 = new WindowManager.LayoutParams(-1, -1, 2032, 288, -3);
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
            editText.setOnClickListener(new ViewOnClickListenerC0008i(this, inputMethodManager, editText, 5));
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

    /* JADX INFO: Access modifiers changed from: private */
    public void openTicketPanel() {
        StringBuilder sb;
        String str;
        closeTicketPanel();
        FrameLayout frameLayout = new FrameLayout(this);
        int i = 0;
        frameLayout.setBackgroundColor(0);
        frameLayout.setOnClickListener(new X(this, 9));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        int i2 = -1643790;
        linearLayout.setBackground(roundStroke(-1, 26.0f, -1643790));
        float f = 16.0f;
        linearLayout.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(16.0f));
        linearLayout.setClickable(true);
        frameLayout.addView(cardScroll(linearLayout, 330.0f));
        TextView textView = new TextView(this);
        textView.setText("Ticket mode");
        textView.setTextSize(18.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("taps only when the keyword appears, taps the centre of the box");
        textView2.setTextSize(12.0f);
        textView2.setTextColor(-7696228);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(4.0f);
        linearLayout.addView(textView2, layoutParams);
        List<int[]> listZoneRects = zoneRects();
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        scrollView.addView(linearLayout2);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, listZoneRects.isEmpty() ? dp(1.0f) : dp(150.0f));
        layoutParams2.topMargin = dp(10.0f);
        linearLayout.addView(scrollView, layoutParams2);
        int i3 = 0;
        while (i3 < listZoneRects.size()) {
            int[] iArr = listZoneRects.get(i3);
            String strZoneKeyword = zoneKeyword(i3);
            int i4 = 3;
            if (iArr.length < 5 || iArr[4] != 1) {
                sb = new StringBuilder("Area");
                sb.append(i3 + 1);
                sb.append("  ");
                sb.append(iArr[2] - iArr[i]);
                sb.append("×");
                sb.append(iArr[3] - iArr[1]);
                sb.append("  ");
                if (strZoneKeyword.length() == 0) {
                    strZoneKeyword = "no keyword set";
                }
                str = strZoneKeyword;
            } else {
                sb = new StringBuilder("Tap  (");
                sb.append((iArr[i] + iArr[2]) / 2);
                sb.append(", ");
                sb.append((iArr[1] + iArr[3]) / 2);
                str = ")  taps directly";
            }
            sb.append(str);
            String string = sb.toString();
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(i);
            linearLayout3.setGravity(16);
            linearLayout3.setBackground(roundStroke(-525828, f, i2));
            linearLayout3.setPadding(dp(14.0f), dp(9.0f), dp(8.0f), dp(9.0f));
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams3.topMargin = dp(8.0f);
            linearLayout2.addView(linearLayout3, layoutParams3);
            TextView textView3 = new TextView(this);
            textView3.setText(string);
            textView3.setTextSize(13.0f);
            textView3.setTextColor(-13880512);
            textView3.setSingleLine(true);
            textView3.setOnClickListener(new ViewOnClickListenerC0019u(this, listZoneRects, i3, i4));
            linearLayout3.addView(textView3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            TextView textView4 = new TextView(this);
            textView4.setText("Del");
            textView4.setTextSize(13.0f);
            textView4.setTextColor(-1031112);
            textView4.setPadding(dp(10.0f), dp(4.0f), dp(6.0f), dp(4.0f));
            textView4.setOnClickListener(new V(this, i3, 4));
            linearLayout3.addView(textView4);
            i3++;
            i2 = -1643790;
            i = 0;
            f = 16.0f;
        }
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = dp(10.0f);
        linearLayout.addView(linearLayout4, layoutParams4);
        TextView textView5 = new TextView(this);
        textView5.setText("+ Recognition area");
        textView5.setTextSize(13.0f);
        textView5.setTextColor(-15047937);
        textView5.setTypeface(Typeface.DEFAULT_BOLD);
        textView5.setGravity(17);
        textView5.setBackground(round(-1380097, 18.0f));
        textView5.setPadding(0, dp(11.0f), 0, dp(11.0f));
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams5.setMargins(0, 0, dp(6.0f), 0);
        linearLayout4.addView(textView5, layoutParams5);
        textView5.setOnClickListener(new X(this, 10));
        TextView textView6 = new TextView(this);
        textView6.setText("+ Tap");
        textView6.setTextSize(13.0f);
        textView6.setTextColor(-15550614);
        textView6.setTypeface(Typeface.DEFAULT_BOLD);
        textView6.setGravity(17);
        textView6.setBackground(round(-1574673, 18.0f));
        textView6.setPadding(0, dp(11.0f), 0, dp(11.0f));
        linearLayout4.addView(textView6, new LinearLayout.LayoutParams(0, -2, 1.0f));
        textView6.setOnClickListener(new X(this, 11));
        View viewTicketNumRow = ticketNumRow("Speed", "ticketSpeed", 18, 15, 2000, 5);
        LinearLayout.LayoutParams layoutParams6 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams6.topMargin = dp(10.0f);
        linearLayout.addView(viewTicketNumRow, layoutParams6);
        View viewTicketNumRow2 = ticketNumRow("Touch", "ticketTouch", 10, 10, 2000, 5);
        LinearLayout.LayoutParams layoutParams7 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams7.topMargin = dp(8.0f);
        linearLayout.addView(viewTicketNumRow2, layoutParams7);
        LinearLayout linearLayout5 = new LinearLayout(this);
        linearLayout5.setOrientation(0);
        LinearLayout.LayoutParams layoutParams8 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams8.topMargin = dp(12.0f);
        linearLayout.addView(linearLayout5, layoutParams8);
        TextView textView7 = new TextView(this);
        textView7.setText("Save slot");
        textView7.setTextSize(13.0f);
        textView7.setTextColor(-15047937);
        textView7.setTypeface(Typeface.DEFAULT_BOLD);
        textView7.setGravity(17);
        textView7.setBackground(round(-1380097, 16.0f));
        textView7.setPadding(0, dp(10.0f), 0, dp(10.0f));
        LinearLayout.LayoutParams layoutParams9 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams9.setMargins(0, 0, dp(6.0f), 0);
        linearLayout5.addView(textView7, layoutParams9);
        textView7.setOnClickListener(new X(this, 12));
        TextView textView8 = new TextView(this);
        textView8.setText("+ New");
        textView8.setTextSize(13.0f);
        textView8.setTextColor(-9735552);
        textView8.setTypeface(Typeface.DEFAULT_BOLD);
        textView8.setGravity(17);
        textView8.setBackground(round(-854793, 16.0f));
        textView8.setPadding(0, dp(10.0f), 0, dp(10.0f));
        linearLayout5.addView(textView8, new LinearLayout.LayoutParams(0, -2, 1.0f));
        textView8.setOnClickListener(new X(this, 13));
        LinearLayout linearLayout6 = new LinearLayout(this);
        linearLayout6.setOrientation(0);
        LinearLayout.LayoutParams layoutParams10 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams10.topMargin = dp(14.0f);
        linearLayout.addView(linearLayout6, layoutParams10);
        TextView textView9 = new TextView(this);
        textView9.setText(this.ticketRunning ? "Stop" : "Start ticketing");
        textView9.setTextSize(15.0f);
        textView9.setTextColor(-1);
        textView9.setTypeface(Typeface.DEFAULT_BOLD);
        textView9.setGravity(17);
        textView9.setBackground(round(this.ticketRunning ? -1031112 : -15550614, 22.0f));
        textView9.setPadding(0, dp(13.0f), 0, dp(13.0f));
        LinearLayout.LayoutParams layoutParams11 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams11.setMargins(0, 0, dp(8.0f), 0);
        linearLayout6.addView(textView9, layoutParams11);
        textView9.setOnClickListener(new X(this, 14));
        TextView textView10 = new TextView(this);
        textView10.setText("back to clicker");
        textView10.setTextSize(13.0f);
        textView10.setTextColor(-9735552);
        textView10.setGravity(17);
        textView10.setPadding(dp(10.0f), dp(8.0f), dp(10.0f), dp(8.0f));
        linearLayout6.addView(textView10, new LinearLayout.LayoutParams(dp(78.0f), -2));
        textView10.setOnClickListener(new X(this, 15));
        TextView textView11 = new TextView(this);
        textView11.setText("Close");
        textView11.setTextSize(15.0f);
        textView11.setTextColor(-11906980);
        textView11.setTypeface(Typeface.DEFAULT_BOLD);
        textView11.setGravity(17);
        textView11.setBackground(round(-854793, 22.0f));
        textView11.setPadding(0, dp(13.0f), 0, dp(13.0f));
        linearLayout6.addView(textView11, new LinearLayout.LayoutParams(dp(92.0f), -2));
        textView11.setOnClickListener(new K(this, 0));
        WindowManager.LayoutParams layoutParams12 = new WindowManager.LayoutParams(dp(360.0f), -2, 2032, 256, -3);
        layoutParams12.gravity = 17;
        layoutParams12.softInputMode = 16;
        this.ticketPanel = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParams12);
            hideBallIcon();
            popIn(linearLayout);
            fadeIn(frameLayout);
        } catch (Throwable unused) {
            this.ticketPanel = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openTicketProfiles() {
        List<String> listTicketProfileNames = ticketProfileNames();
        closeTicketPanel();
        // B8 fix: don't orphan an existing kwDialog when this opener reuses the field.
        closeKwDialog();
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 22.0f, -1840912));
        linearLayout.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(14.0f));
        linearLayout.setClickable(true);
        TextView textView = new TextView(this);
        textView.setText("Load save");
        textView.setTextSize(16.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(-15658216);
        linearLayout.addView(textView);
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        scrollView.addView(linearLayout2);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(210.0f));
        layoutParams.topMargin = dp(10.0f);
        linearLayout.addView(scrollView, layoutParams);
        int i = 0;
        for (int i2 = 0; i2 < listTicketProfileNames.size(); i2++) {
            String str = listTicketProfileNames.get(i2);
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(0);
            linearLayout3.setGravity(16);
            linearLayout3.setBackground(roundStroke(-525828, 14.0f, -1643790));
            linearLayout3.setPadding(dp(12.0f), dp(9.0f), dp(8.0f), dp(9.0f));
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams2.topMargin = dp(7.0f);
            linearLayout2.addView(linearLayout3, layoutParams2);
            TextView textView2 = new TextView(this);
            textView2.setText(str);
            textView2.setTextSize(14.0f);
            textView2.setTextColor(-13880512);
            textView2.setOnClickListener(new Q(this, i, str));
            linearLayout3.addView(textView2, new LinearLayout.LayoutParams(0, -2, 1.0f));
            TextView textView3 = new TextView(this);
            textView3.setText("Del");
            textView3.setTextSize(13.0f);
            textView3.setTextColor(-1031112);
            textView3.setPadding(dp(10.0f), dp(4.0f), dp(6.0f), dp(4.0f));
            textView3.setOnClickListener(new Q(this, 1, str));
            linearLayout3.addView(textView3);
        }
        TextView textView4 = new TextView(this);
        textView4.setText("+ Save the current profile as a new slot");
        textView4.setTextSize(13.0f);
        textView4.setTextColor(-15047937);
        textView4.setTypeface(Typeface.DEFAULT_BOLD);
        textView4.setGravity(17);
        textView4.setBackground(round(-1380097, 16.0f));
        textView4.setPadding(0, dp(11.0f), 0, dp(11.0f));
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(10.0f);
        linearLayout.addView(textView4, layoutParams3);
        textView4.setOnClickListener(new K(this, 4));
        TextView textView5 = new TextView(this);
        textView5.setText("Back");
        textView5.setTextSize(13.0f);
        textView5.setTextColor(-9735552);
        textView5.setGravity(17);
        textView5.setPadding(0, dp(10.0f), 0, dp(10.0f));
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams4.topMargin = dp(6.0f);
        linearLayout.addView(textView5, layoutParams4);
        textView5.setOnClickListener(new K(this, 5));
        WindowManager.LayoutParams layoutParams5 = new WindowManager.LayoutParams(dp(320.0f), -2, 2032, 256, -3);
        layoutParams5.gravity = 17;
        FrameLayout frameLayout = new FrameLayout(this);
        this.kwDialog = frameLayout;
        frameLayout.setBackgroundColor(0);
        this.kwDialog.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        try {
            this.wm.addView(this.kwDialog, layoutParams5);
            popIn(linearLayout);
        } catch (Throwable unused) {
            this.kwDialog = null;
        }
    }

    public WindowManager.LayoutParams overlayParams(int i, int i2, int i3, int i4, int i5) {
        WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(i, i2, 2032, 264, -3);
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
        this.ui.post(new RunnableC0023y(this, f, f2, view, 1));
    }

    public void popOut(View view) {
        if (view == null) {
            return;
        }
        this.ui.post(new RunnableC0012m(this, view, 5));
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
        TapService tapService = INSTANCE;
        if (tapService == null) {
            return;
        }
        synchronized (tapService.acts) {
            if (i >= 0) {
                if (i < tapService.acts.size()) {
                    a0 a0Var = tapService.acts.get(i);
                    a0Var.f = Math.max(50, Math.min(20000, i2));
                    a0Var.g = Math.max(0, Math.min(999, i3));
                    tapService.save();
                    tapService.refreshMarks();
                    tapService.refreshInfo();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildMarks(List<a0> list) {
        TapService tapService;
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
                for (a0 pa : list) {
                    pathPts.add(new int[]{pa.b, pa.c});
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
        for (a0 a0Var : list) {
            i6++;
            int i7 = i6 - 1;
            int i8 = a0Var.a;
            if (i8 == 1) {
                addLine(a0Var, i7);
                tapService = this;
                i = i7;
                tapService.addDot(a0Var.b, a0Var.c, -1474665729, "Start", i, 0);
                i2 = a0Var.d;
                i3 = a0Var.e;
                i4 = -1206230273;
                strValueOf = String.valueOf(i6);
                i5 = 1;
            } else if (i8 == 3 || i8 == 4) {
                i2 = a0Var.b;
                i3 = a0Var.c;
                i4 = -1191735287;
                strValueOf = String.valueOf(i6);
                i5 = 0;
                tapService = this;
                i = i7;
            } else {
                if (i8 == 2) {
                    i2 = a0Var.b;
                    i3 = a0Var.c;
                    i4 = -1198826250;
                } else if (i8 == 0) {
                    i2 = a0Var.b;
                    i3 = a0Var.c;
                    i4 = -1192213448;
                }
                strValueOf = String.valueOf(i6);
                i5 = 0;
                tapService = this;
                i = i7;
            }
            tapService.addDot(i2, i3, i4, strValueOf, i, i5);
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
        if (this.fSpeedTv == null || this.fTimesTv == null || this.fTouchTv == null) {
            return;
        }
        try {
            a0 act = getAct(this.currentPanelIndex);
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
            TextView[] textViewArr = {this.fSpeedTv, this.fTimesTv, this.fTouchTv};
            String str = this.editBuf.length() == 0 ? "0" : this.editBuf;
            for (int i3 = 0; i3 < 3; i3++) {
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
        // leftover pick/record/ticket layer first (idempotent; cheap null checks when none exists).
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
                a0 h = this.acts.get(this.selected);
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
        ArrayList<a0> list = new ArrayList<a0>();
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
        this.ui.post(new RunnableC0012m(this, arrayList, 8));
    }

    public static void removeAt(int i) {
        TapService tapService = INSTANCE;
        if (tapService == null) {
            return;
        }
        synchronized (tapService.acts) {
            if (i >= 0) {
                if (i < tapService.acts.size()) {
                    tapService.acts.remove(i);
                }
            }
        }
        tapService.save();
        tapService.refreshMarks();
        tapService.refreshInfo();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeZone(int i) {
        String[] strArrSplit = this.sp.getString("ticket_zones", "").split(";");
        StringBuilder sb = new StringBuilder();
        int i2 = 0;
        for (String str : strArrSplit) {
            if (str.length() != 0) {
                int i3 = i2 + 1;
                if (i2 != i) {
                    sb.append(str);
                    sb.append(';');
                }
                i2 = i3;
            }
        }
        this.sp.edit().putString("ticket_zones", sb.toString()).apply();
        openTicketPanel();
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
        TapService tapService = INSTANCE;
        if (tapService == null) {
            return;
        }
        tapService.renameInternal(str, str2);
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

    public void rootSwipe(int i, int i2, int i3, int i4, long j) {
        suExec("input swipe " + i + " " + i2 + " " + i3 + " " + i4 + " " + Math.max(60L, j));
    }

    public void rootTap(int i, int i2, long j) {
        String str;
        if (j > 150) {
            str = "input swipe " + i + " " + i2 + " " + i + " " + i2 + " " + j;
        } else {
            str = "input tap " + i + " " + i2;
        }
        suExec(str);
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
            for (a0 a0Var : this.acts) {
                sb.append(ProfileCodec.encodeEntry(a0Var.a, a0Var.b, a0Var.c, a0Var.d, a0Var.e,
                        a0Var.f, a0Var.g, a0Var.h, a0Var.i, a0Var.j));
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
                a0 item = new a0(a.type(), a.x(), a.y(), a.x2(), a.y2(), a.interval(), a.count(), a.touch(), a.jitter());
                item.j = a.keyword == null ? "" : a.keyword;
                this.acts.add(item);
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

    public String saveRecordProfile(List<a0> list) {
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
        for (a0 a0Var : list) {
            sb.append(ProfileCodec.encodeEntry(a0Var.a, a0Var.b, a0Var.c, a0Var.d, a0Var.e,
                    a0Var.f, a0Var.g, a0Var.h, a0Var.i, a0Var.j));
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

    public boolean scanNode(AccessibilityNodeInfo accessibilityNodeInfo, int i, int i2, int i3, int i4, String str, int i5) {
        if (accessibilityNodeInfo != null && i5 <= 30) {
            Rect rect = new Rect();
            accessibilityNodeInfo.getBoundsInScreen(rect);
            if (rect.right >= i && rect.left <= i3 && rect.bottom >= i2 && rect.top <= i4) {
                CharSequence text = accessibilityNodeInfo.getText();
                if (text == null) {
                    text = accessibilityNodeInfo.getContentDescription();
                }
                if (text != null && text.toString().contains(str)) {
                    return true;
                }
                int childCount = accessibilityNodeInfo.getChildCount();
                int i6 = 0;
                while (i6 < childCount) {
                    int i7 = i6;
                    if (scanNode(accessibilityNodeInfo.getChild(i6), i, i2, i3, i4, str, i5 + 1)) {
                        return true;
                    }
                    i6 = i7 + 1;
                }
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDotsTouchable(boolean z2) {
        RunnableC0004e runnableC0004e = new RunnableC0004e(this, z2, 5);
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
    public void setZoneKeyword(int i, String str) {
        String[] strArrSplit = this.sp.getString("ticket_zones", "").split(";");
        StringBuilder sb = new StringBuilder();
        int i2 = 0;
        for (String str2 : strArrSplit) {
            if (str2.length() != 0) {
                int i3 = i2 + 1;
                if (i2 == i) {
                    String[] strArrSplit2 = str2.split(",");
                    sb.append(strArrSplit2[0]);
                    sb.append(',');
                    sb.append(strArrSplit2[1]);
                    sb.append(',');
                    sb.append(strArrSplit2[2]);
                    sb.append(',');
                    sb.append(strArrSplit2[3]);
                    sb.append(',');
                    sb.append(Base64.encodeToString(str.getBytes(), 2));
                } else {
                    sb.append(str2);
                }
                sb.append(';');
                i2 = i3;
            }
        }
        this.sp.edit().putString("ticket_zones", sb.toString()).apply();
        toast(str.length() == 0 ? "Keyword cleared" : "Keyword:".concat(str));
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
        this.ball.setOnTouchListener(new A(this, ViewConfiguration.get(this).getScaledTouchSlop(), 1));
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
        S s = new S(this, 5);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            s.run();
        } else {
            this.ui.post(s);
        }
    }

    public void showSmallDialog(String str, String str2, EditText editText, String str3, Runnable runnable) {
        // B8 fix: close any previous kwDialog before overwriting the field, else the old FrameLayout
        // is orphaned in the WindowManager and can never be removed by S(...,8) cleanup.
        closeKwDialog();
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 22.0f, -1840912));
        linearLayout.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(14.0f));
        linearLayout.setClickable(true);
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(16.0f);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setTextColor(-15658216);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText(str2);
        textView2.setTextSize(11.0f);
        textView2.setTextColor(-7696228);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(2.0f);
        linearLayout.addView(textView2, layoutParams);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(10.0f);
        linearLayout.addView(editText, layoutParams2);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(8388613);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(10.0f);
        linearLayout.addView(linearLayout2, layoutParams3);
        TextView textView3 = new TextView(this);
        textView3.setText("Cancel");
        textView3.setTextSize(13.0f);
        textView3.setTextColor(-9735552);
        textView3.setPadding(dp(12.0f), dp(8.0f), dp(12.0f), dp(8.0f));
        linearLayout2.addView(textView3);
        textView3.setOnClickListener(new K(this, 6));
        TextView textView4 = new TextView(this);
        textView4.setText(str3);
        textView4.setTextSize(13.0f);
        textView4.setTextColor(-1);
        textView4.setTypeface(Typeface.DEFAULT_BOLD);
        textView4.setBackground(round(-15047937, 14.0f));
        textView4.setPadding(dp(16.0f), dp(8.0f), dp(16.0f), dp(8.0f));
        linearLayout2.addView(textView4);
        textView4.setOnClickListener(new U(this, runnable, 3));
        WindowManager.LayoutParams layoutParams4 = new WindowManager.LayoutParams(dp(310.0f), -2, 2032, 256, -3);
        layoutParams4.gravity = 17;
        layoutParams4.softInputMode = 16;
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(0);
        frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        this.kwDialog = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParams4);
            popIn(linearLayout);
        } catch (Throwable unused) {
            this.kwDialog = null;
        }
        editText.requestFocus();
        editText.postDelayed(new M(this, editText, 2), 220L);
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
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-2, -2, 2032, 280, -3);
            layoutParams.gravity = 81;
            layoutParams.y = dp(170.0f);
            View view = this.tipView;
            if (view != null) {
                safeRemove(view);
            }
            this.wm.addView(linearLayout, layoutParams);
            this.tipView = linearLayout;
            this.ui.postDelayed(new RunnableC0012m(this, linearLayout, 7), 1800L);
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showZoneInput(int i) {
        closeKwDialog();
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(0);
        frameLayout.setClickable(true);
        frameLayout.setOnClickListener(new K(this, 1));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(roundStroke(-1, 22.0f, -1840912));
        linearLayout.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(14.0f));
        linearLayout.setClickable(true);
        frameLayout.addView(cardScroll(linearLayout, 300.0f));
        TextView textView = new TextView(this);
        textView.setText("Area" + (i + 1) + " Keyword");
        textView.setTextSize(16.0f);
        textView.setTextColor(-15658216);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayout.addView(textView);
        TextView textView2 = new TextView(this);
        textView2.setText("Taps when any two characters of the keyword appear in the area (not necessarily adjacent)");
        textView2.setTextSize(11.0f);
        textView2.setTextColor(-7696228);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(2.0f);
        linearLayout.addView(textView2, layoutParams);
        EditText editText = new EditText(this);
        editText.setText(zoneKeyword(i));
        editText.setHint("e.g. Buy now");
        editText.setTextSize(15.0f);
        editText.setSingleLine(true);
        editText.setBackground(round(-657413, 12.0f));
        editText.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(12.0f);
        linearLayout.addView(editText, layoutParams2);
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(8388613);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(10.0f);
        linearLayout.addView(linearLayout2, layoutParams3);
        TextView textView3 = new TextView(this);
        textView3.setText("Cancel");
        textView3.setTextSize(13.0f);
        textView3.setTextColor(-9735552);
        textView3.setPadding(dp(12.0f), dp(8.0f), dp(12.0f), dp(8.0f));
        linearLayout2.addView(textView3);
        textView3.setOnClickListener(new K(this, 2));
        TextView textView4 = new TextView(this);
        textView4.setText("Save");
        textView4.setTextSize(13.0f);
        textView4.setTextColor(-1);
        textView4.setTypeface(Typeface.DEFAULT_BOLD);
        textView4.setBackground(round(-15047937, 14.0f));
        textView4.setPadding(dp(16.0f), dp(8.0f), dp(16.0f), dp(8.0f));
        linearLayout2.addView(textView4);
        textView4.setOnClickListener(new ViewOnClickListenerC0019u(this, editText, i, 1));
        WindowManager.LayoutParams layoutParams4 = new WindowManager.LayoutParams(dp(330.0f), -2, 2032, 256, -3);
        layoutParams4.gravity = 17;
        layoutParams4.softInputMode = 16;
        this.kwDialog = frameLayout;
        try {
            this.wm.addView(frameLayout, layoutParams4);
            popIn(linearLayout);
        } catch (Throwable unused) {
            this.kwDialog = null;
        }
        editText.requestFocus();
        editText.postDelayed(new M(this, editText, 0), 220L);
    }

    public static boolean simpleTap(int i, int i2, long j) {
        TapService tapService = INSTANCE;
        if (tapService == null) {
            return false;
        }
        return tapService.tap(i, i2, j);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sleepQuiet(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException unused) {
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
        // [WAVE7] clear the screen while recording: hide strip/sheet/bubble/markers.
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
        buttonBtn.setOnClickListener(new X(this, 5));
        Button buttonBtn2 = btn("Cancel", -854793, -15000546);
        linearLayout.addView(buttonBtn2, new LinearLayout.LayoutParams(dp(60.0f), dp(36.0f)));
        buttonBtn2.setOnClickListener(new X(this, 6));
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2, 49);
        layoutParams2.topMargin = dp(40.0f);
        layoutParams2.leftMargin = dp(16.0f);
        layoutParams2.rightMargin = dp(16.0f);
        frameLayout.addView(linearLayout, layoutParams2);
        frameLayout.setOnTouchListener(new E(this, 1));
        WindowManager.LayoutParams layoutParams3 = new WindowManager.LayoutParams(-1, -1, 2032, 264, -3);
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
        Log.i("WhaleStop", "a11y start: anyBefore=" + RunState.isAnyRunning()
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
                int i2 = ((a0) arrayList.get(i)).g;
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
            Thread thread = new Thread(new RunnableC0014o(this, arrayList, iArr, 6), "tap-worker");
            this.worker = thread;
            thread.start();
            Log.i("WhaleStop", "a11y started: gen=" + RunState.stopGeneration()
                    + " worker=" + RunState.workerState(thread)
                    + " running=" + RunState.runningHosts());
            closePanel();
            closeMenu();
            refreshInfo();
            toast("Start · " + injectModeLabel());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startTicket() {
        String str;
        if (zoneRects().isEmpty()) {
            str = "add a recognition area first";
        } else {
            if (this.ticketRunning) {
                return;
            }
            this.ticketRunning = true;
            this.ticketHumanizer = Humanizer.newSession(
                    System.nanoTime(), Math.max(40, this.sp.getInt("ticketSpeed", 18)));
            Thread thread = new Thread(new S(this, 1), "ticket-run");
            this.ticketThread = thread;
            thread.start();
            closeTicketPanel();
            str = "Ticket mode running — long-press the ball to stop";
        }
        toast(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopTap() {
        stopTap(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopTap(boolean z2) {
        // [WAVE9] S2: the strip's Stop must stop WHICHEVER host is running. Capture the pre-press
        // global state, then mark ONE global stop and ask every live host to clear its run.
        boolean wasAny = RunState.isAnyRunning();
        Log.i("WhaleStop", "a11y stopTap: own=" + this.running
                + " any=" + wasAny
                + " running=" + RunState.runningHosts()
                + " worker=" + RunState.workerState(this.worker));
        String stopped = RunState.requestStopAll();
        doLocalStop();
        Log.i("WhaleStop", "a11y stopped: told=" + stopped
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
        return "TapService";
    }

    /**
     * [WAVE9] S1: unconditionally + idempotently remove every transient full-screen capture layer
     * (pick mode {@link #picker}, recording {@link #recLayer} and the ticket draw/pick layer) if any is
     * still up. Called before the strip opens/refreshes and before a run starts, so a leaked touchable
     * full-screen window can never sit above the strip and swallow its Stop press.
     */
    private void dropCaptureLayers() {
        FrameLayout p = this.picker;
        if (p != null) {
            this.picker = null;
            this.picking = false;
            this.pickTip = null;
            this.pending.clear();
            this.pendingType = -1;
            Log.i("WhaleStop", "dropCaptureLayers(a11y): removed picker layer");
            this.ui.post(new L(this, p, 7));
        }
        FrameLayout rl = this.recLayer;
        if (rl != null) {
            this.recLayer = null;
            this.recTip = null;
            this.recording = false;
            this.recBuf.clear();
            Log.i("WhaleStop", "dropCaptureLayers(a11y): removed recording layer");
            this.ui.post(new L(this, rl, 5));
        }
        FrameLayout tp = this.ticketPickLayer;
        if (tp != null) {
            this.ticketPickLayer = null;
            Log.i("WhaleStop", "dropCaptureLayers(a11y): removed ticket capture layer");
            this.ui.post(new L(this, tp, 3));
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
     *   4. remove EVERY overlay window in the process (this host + the Shizuku host when it is alive);
     *   5. clear the ongoing foreground notification;
     *   6. {@code disableSelf()} — Android restarts an enabled accessibility service forever;
     *   7. {@code stopSelf()} now and {@code android.os.Process.killProcess()} shortly after.
     */
    public void closeAppNow() {
        Log.i("WhaleGuard", "TapService.closeAppNow: begin");
        // 1. stop any run in either host.
        try {
            RunState.requestStopAll();
        } catch (Throwable ignored) {
        }
        try {
            stopTicket();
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
            if (RootFloatService.INSTANCE != null) {
                RootFloatService.INSTANCE.hardTearDownOverlays();
            }
        } catch (Throwable ignored) {
        }
        // 5. clear any lingering notification id (AccessibilityService does not use startForeground).
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService("notification");
            if (nm != null) {
                nm.cancel(1001);
            }
        } catch (Throwable ignored) {
        }
        // 6. disable the accessibility service (the framework would restart it forever otherwise).
        boolean a11yDisabled = false;
        try {
            disableSelf();
            a11yDisabled = true;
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
     * [WAVE10] Cross-host close hook: the OTHER host's close path calls this so the a11y service is
     * disabled too (same process). Returns true when an accessibility service was actually connected
     * and has now been disabled.
     */
    public static boolean disableSelfIfConnected() {
        TapService s = INSTANCE;
        if (s == null) {
            return false;
        }
        try {
            s.disableSelf();
            Log.i("WhaleGuard", "TapService.disableSelfIfConnected: disableSelf() called");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * [WAVE10] Synchronously remove EVERY overlay window this host owns — the ball, the strip, the ⚙
     * sheet, the ⋯ More menu, pick mode, recording, the ticket draw/pick capture layer, the ticket
     * panel, keyword dialogs, the marks canvas, markers/swipe lines and every dialog layer. Idempotent
     * and safe to call at any time. Reuses the WAVE9 {@link #dropCaptureLayers()} plus every close path.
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
        View[] layers = {this.ball, this.tipView, this.marksView, this.menu, this.panel, this.sheet,
                this.picker, this.recLayer, this.ticketPickLayer, this.pointPanel, this.profLayer,
                this.recDetailLayer, this.recParamLayer, this.renameLayer, this.kwLayer, this.kwDialog,
                this.ticketPanel};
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
        try { closeKeywordPick(); } catch (Throwable ignored) {}
        try { closeKwDialog(); } catch (Throwable ignored) {}
        try { closeTicketPanel(); } catch (Throwable ignored) {}
        for (View v : this.markDots) { safeRemove(v); }
        this.markDots.clear();
        this.dotLps.clear();
        for (View v : this.lineViews) { safeRemove(v); }
        this.lineViews.clear();
        this.lineMap.clear();
        this.lineLpMap.clear();
        for (View v : layers) { safeRemove(v); }
        this.ball = null;
        this.tipView = null;
        this.marksView = null;
        this.menu = null;
        this.panel = null;
        this.sheet = null;
        this.picker = null;
        this.recLayer = null;
        this.ticketPickLayer = null;
        this.pointPanel = null;
        this.profLayer = null;
        this.recDetailLayer = null;
        this.recParamLayer = null;
        this.renameLayer = null;
        this.kwLayer = null;
        this.kwDialog = null;
        this.ticketPanel = null;
        Log.i("WhaleGuard", "TapService.hardTearDownOverlays: all overlay windows removed");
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

    /* JADX INFO: Access modifiers changed from: private */
    public void stopTicket() {
        this.ticketRunning = false;
        Thread thread = this.ticketThread;
        if (thread != null) {
            thread.interrupt();
            this.ticketThread = null;
        }
        toast("Ticketing stopped");
    }

    /* [WAVE4] `su` execution removed (Shizuku-only build). No-op so the dead root wrappers can't run `su`. */
    public void suExec(String str) {
        // no-op
    }

    /** [INTEGRATION] Swipe via the active injector, else the a11y dispatchGesture path. */
    public boolean swipe(int i, int i2, int i3, int i4, long j) {
        InputInjector inj = this.injector;
        if (inj != null && inj.backend() != InputInjector.Backend.ACCESSIBILITY
                && inj.backend() != InputInjector.Backend.NONE && inj.isReady()) {
            return inj.swipe(i, i2, i3, i4, j);
        }
        return dispatchSwipe(i, i2, i3, i4, j);
    }

    /** Raw accessibility swipe (uses curved BezierPath when HumanizerPreset != OFF). */
    public boolean dispatchSwipe(int i, int i2, int i3, int i4, long j) {
        com.lcs.tapper.human.HumanizerPreset hp = com.lcs.tapper.human.HumanizerPreset.fromId(
                this.sp != null ? this.sp.getInt(com.lcs.tapper.human.HumanizerPreset.PREF_KEY, 2) : 2);
        for (int i5 = 0; i5 < 2; i5++) {
            try {
                Path path = new Path();
                if (hp != com.lcs.tapper.human.HumanizerPreset.OFF) {
                    com.lcs.tapper.human.BezierPath.Point[] pts = com.lcs.tapper.human.BezierPath.swipe(
                            i, i2, i3, i4, Math.max(50L, j), 12, new java.util.Random());
                    path.moveTo(pts[0].x, pts[0].y);
                    for (int k = 1; k < pts.length; k++) {
                        path.lineTo(pts[k].x, pts[k].y);
                    }
                } else {
                    path.moveTo(i, i2);
                    path.lineTo(i3, i4);
                }
                if (dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0L, Math.max(50L, j))).build(), null, null)) {
                    return true;
                }
                sleepQuiet(130L);
            } catch (Throwable unused) {
            }
        }
        return false;
    }

    /** [INTEGRATION] Tap via the active injector, else the a11y dispatchGesture path. */
    public boolean tap(int i, int i2, long j) {
        InputInjector inj = this.injector;
        if (inj != null && inj.backend() != InputInjector.Backend.ACCESSIBILITY
                && inj.backend() != InputInjector.Backend.NONE && inj.isReady()) {
            return inj.tap(i, i2, j);
        }
        return dispatchTap(i, i2, j);
    }

    /** Raw accessibility tap (single-finger dispatchGesture with a completion latch). */
    public boolean dispatchTap(int i, int i2, long j) {
        int i3 = 0;
        int i4 = 0;
        while (i4 < 2) {
            try {
                Path path = new Path();
                try {
                    path.moveTo(i, i2);
                    i3 = i4;
                    try {
                        GestureDescription.StrokeDescription strokeDescription = new GestureDescription.StrokeDescription(path, 0L, Math.max(1L, Math.min(j, 55000L)));
                        CountDownLatch countDownLatch = new CountDownLatch(1);
                        if (dispatchGesture(new GestureDescription.Builder().addStroke(strokeDescription).build(), new Z(countDownLatch), null)) {
                            countDownLatch.await(Math.max(40L, 50 + j), TimeUnit.MILLISECONDS);
                            return true;
                        }
                        sleepQuiet(10L);
                    } catch (Throwable unused) {
                        sleepQuiet(10L);
                    }
                } catch (Throwable unused2) {
                    i3 = i4;
                    sleepQuiet(10L);
                    i4 = i3 + 1;
                }
            } catch (Throwable unused3) {
            }
            i4 = i3 + 1;
        }
        return false;
    }

    public AccessibilityNodeInfo targetRoot() {
        CharSequence packageName;
        try {
            List<AccessibilityWindowInfo> windows = getWindows();
            if (windows != null) {
                Iterator<AccessibilityWindowInfo> it = windows.iterator();
                while (it.hasNext()) {
                    AccessibilityNodeInfo root = it.next().getRoot();
                    if (root != null && ((packageName = root.getPackageName()) == null || !getPackageName().contentEquals(packageName))) {
                        if (root.getChildCount() != 0 || root.getText() != null) {
                            return root;
                        }
                    }
                }
            }
        } catch (Throwable unused) {
        }
        return getRootInActiveWindow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String textAt(int i, int i2) {
        try {
            AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
            if (rootInActiveWindow == null) {
                return null;
            }
            return findTextIn(rootInActiveWindow, i, i2, 0);
        } catch (Throwable unused) {
            return null;
        }
    }

    public boolean textInRect(int i, int i2, int i3, int i4, String str) {
        try {
            AccessibilityNodeInfo accessibilityNodeInfoTargetRoot = targetRoot();
            if (accessibilityNodeInfoTargetRoot == null) {
                return true;
            }
            return scanNode(accessibilityNodeInfoTargetRoot, i, i2, i3, i4, str, 0);
        } catch (Throwable unused) {
            return true;
        }
    }

    public boolean textOnScreen(String str, int i, int i2) {
        if (str == null) {
            return true;
        }
        String strTrim = str.trim();
        if (strTrim.length() == 0) {
            return true;
        }
        try {
            AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
            if (rootInActiveWindow == null) {
                return true;
            }
            List<AccessibilityNodeInfo> listFindAccessibilityNodeInfosByText = rootInActiveWindow.findAccessibilityNodeInfosByText(strTrim);
            if (listFindAccessibilityNodeInfosByText != null && !listFindAccessibilityNodeInfosByText.isEmpty()) {
                int iDp = dp(420.0f);
                for (AccessibilityNodeInfo accessibilityNodeInfo : listFindAccessibilityNodeInfosByText) {
                    Rect rect = new Rect();
                    accessibilityNodeInfo.getBoundsInScreen(rect);
                    if (Math.hypot(rect.centerX() - i, rect.centerY() - i2) <= iDp) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Throwable unused) {
            return true;
        }
    }

    public LinearLayout ticketNumRow(String str, String str2, int i, int i2, int i3, int i4) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(roundStroke(-525828, 18.0f, -1643790));
        linearLayout.setPadding(dp(16.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        TextView textView = new TextView(this);
        textView.setText(str);
        textView.setTextSize(14.0f);
        textView.setTextColor(-11906980);
        linearLayout.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textView2 = new TextView(this);
        textView2.setText(this.sp.getInt(str2, i) + "ms");
        textView2.setTextSize(14.0f);
        textView2.setTypeface(Typeface.DEFAULT_BOLD);
        textView2.setTextColor(-15047937);
        textView2.setGravity(17);
        linearLayout.addView(textView2, new LinearLayout.LayoutParams(dp(72.0f), -2));
        TextView textView3 = new TextView(this);
        textView3.setText("−");
        textView3.setTextSize(18.0f);
        textView3.setTextColor(-11906980);
        textView3.setGravity(17);
        textView3.setBackground(round(-1446153, 16.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(36.0f), dp(36.0f));
        layoutParams.setMargins(dp(4.0f), 0, dp(4.0f), 0);
        linearLayout.addView(textView3, layoutParams);
        textView3.setOnClickListener(new O(this, i2, str2, i, i4, textView2, 0));
        TextView textView4 = new TextView(this);
        textView4.setText("+");
        textView4.setTextSize(18.0f);
        textView4.setTextColor(-1);
        textView4.setGravity(17);
        textView4.setBackground(round(-15047937, 16.0f));
        linearLayout.addView(textView4, new LinearLayout.LayoutParams(dp(36.0f), dp(36.0f)));
        textView4.setOnClickListener(new O(this, i3, str2, i, i4, textView2, 1));
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<String> ticketProfileNames() {
        ArrayList arrayList = new ArrayList();
        for (String str : this.sp.getString("ticket_prof_names", "").split("\\|")) {
            if (str.length() > 0) {
                arrayList.add(str);
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toast(String str) {
        this.ui.post(new RunnableC0012m(this, str, 6));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void togglePanel() {
        if (this.panel != null) {
            closePanel();
            return;
        }
        if (this.ticketPanel != null) {
            closeTicketPanel();
        } else if (this.sp.getInt("panelMode", 0) == 1) {
            openTicketPanel();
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

    /* JADX INFO: Access modifiers changed from: private */
    public boolean zoneHasKeyword(int i, int i2, int i3, int i4, String str) {
        if (str == null) {
            return false;
        }
        String strReplace = str.trim().replace(" ", "");
        if (strReplace.length() < 2) {
            return false;
        }
        this.dbgArea = "";
        int iCountInRect = countInRect(strReplace, i, i2, i3, i4, true);
        this.dbgArea = "Whole word[" + strReplace + "]nodes=" + iCountInRect + " coords" + boundsOf(strReplace);
        if (iCountInRect > 0) {
            return true;
        }
        StringBuilder sb = new StringBuilder();
        int i5 = 0;
        while (true) {
            int i6 = i5 + 2;
            if (i6 > strReplace.length()) {
                this.dbgArea += " 2-char[" + ((Object) sb) + "]";
                String strAreaText = areaText(i, i2, i3, i4);
                StringBuilder sb2 = new StringBuilder();
                int i7 = 0;
                for (int i8 = 0; i8 < strReplace.length(); i8++) {
                    char cCharAt = strReplace.charAt(i8);
                    if (strAreaText.indexOf(cCharAt) >= 0) {
                        i7++;
                        sb2.append(cCharAt);
                        if (i7 >= 2) {
                            break;
                        }
                    }
                }
                this.dbgArea += " fallback char=" + ((Object) sb2) + "(" + i7 + ")";
                return i7 >= 2;
            }
            String strSubstring = strReplace.substring(i5, i6);
            int iCountInRect2 = countInRect(strSubstring, i, i2, i3, i4, true);
            sb.append(strSubstring);
            sb.append("=");
            sb.append(iCountInRect2);
            sb.append(" ");
            if (iCountInRect2 > 0) {
                this.dbgArea += " 2-char[" + ((Object) sb) + "]";
                return true;
            }
            i5++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String zoneKeyword(int i) {
        int i2 = 0;
        for (String str : this.sp.getString("ticket_zones", "").split(";")) {
            if (str.length() != 0) {
                int i3 = i2 + 1;
                if (i2 == i) {
                    String[] strArrSplit = str.split(",");
                    if (strArrSplit.length >= 5) {
                        try {
                            return new String(Base64.decode(strArrSplit[4], 2));
                        } catch (Throwable unused) {
                        }
                    }
                    return "";
                }
                i2 = i3;
            }
        }
        return "";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<int[]> zoneRects() {
        int i;
        ArrayList arrayList = new ArrayList();
        for (String str : this.sp.getString("ticket_zones", "").split(";")) {
            if (str.length() != 0) {
                String[] strArrSplit = str.split(",");
                if (strArrSplit.length >= 4) {
                    try {
                        if (strArrSplit.length >= 6) {
                            try {
                                i = Integer.parseInt(strArrSplit[5]);
                            } catch (Throwable unused) {
                                i = 0;
                            }
                        } else {
                            i = 0;
                        }
                        arrayList.add(new int[]{Integer.parseInt(strArrSplit[0]), Integer.parseInt(strArrSplit[1]), Integer.parseInt(strArrSplit[2]), Integer.parseInt(strArrSplit[3]), i});
                    } catch (Throwable unused2) {
                    }
                }
            }
        }
        return arrayList;
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        if (!AbstractC0000a.a(this)) {
            stopSelf();
            return;
        }
        // [WAVE10] If the user explicitly closed the app, do not resurrect the overlay (a re-create
        // would re-add the ball).
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "TapService.onCreate: userClosed -> stopSelf");
            stopSelf();
            return;
        }
        INSTANCE = this;
        this.wm = (WindowManager) getSystemService("window");
        this.sp = getSharedPreferences("tap", 0);
        load();
        try {
            IntentFilter intentFilter = new IntentFilter("com.lcs.tapper.CMD");
            // B2 fix: require our signature-level permission on the broadcast at every API level, and
            // use RECEIVER_NOT_EXPORTED on API 33+ (the original code passed 2 == RECEIVER_EXPORTED).
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(this.cmdReceiver, intentFilter, CMD_PERMISSION, null, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(this.cmdReceiver, intentFilter, CMD_PERMISSION, null);
            }
        } catch (Throwable unused) {
        }
        registerOverlayConfig(); // [WAVE6] re-layout the overlay on orientation/display changes
        this.ui.post(new S(this, 3));
    }

    @Override // android.app.Service
    public void onDestroy() {
        // [WAVE9] leave the registry first so requestStopAll() cannot re-enter a host that is dying;
        // tearing down THIS host stops only this host (it must not reach out and stop the other).
        RunState.unregister(this);
        doLocalStop();
        stopTicket();
        dropCaptureLayers();
        closePicker();
        closeMenu();
        closePanel();
        unregisterOverlayConfig(); // [WAVE6]
        this.ui.removeCallbacksAndMessages(null);
        this.ui.post(new S(this, 8));
        try {
            unregisterReceiver(this.cmdReceiver);
        } catch (Throwable unused) {
        }
        // [INTEGRATION] release the injection backend (closes any persistent Shizuku shell).
        InputInjector inj = this.injector;
        this.injector = null;
        this.a11yInjector = null;
        this.humanizer = null;
        this.ticketHumanizer = null;
        if (inj != null) {
            try {
                inj.close();
            } catch (Throwable ignored) {
            }
        }
        INSTANCE = null;
        super.onDestroy();
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onInterrupt() {
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onServiceConnected() {
        super.onServiceConnected();
        // [WAVE10] the accessibility service is an automatic starter: if the user explicitly closed
        // the app, disable ourselves rather than bring the overlay back (the framework would
        // otherwise keep restarting an enabled accessibility service forever).
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "TapService.onServiceConnected: userClosed -> disableSelf");
            try {
                disableSelf();
            } catch (Throwable ignored) {
            }
            return;
        }
        INSTANCE = this;
        RunState.register(this); // [WAVE9] join the global run-state registry
        try {
            AccessibilityServiceInfo serviceInfo = getServiceInfo();
            if (serviceInfo != null) {
                serviceInfo.flags = serviceInfo.flags | 256 | 32;
                setServiceInfo(serviceInfo);
            }
        } catch (Throwable unused) {
        }
        // [WAVE4] Pick the injection backend (Shizuku-first). The legacy `su -c id` root probe that
        // used to run here (checkRoot on a "root-check" thread) has been removed — this build never
        // runs `su`.
        startInjectorSetup();
        this.ui.post(new S(this, 7));
    }

    /* ===================== [WAVE5] restart-safe lifecycle ===================== */

    /**
     * START_STICKY so the framework (re)delivers a null Intent after a low-memory kill; we quickly
     * re-ensure the overlay ball and never block on the main thread. (This is the accessibility
     * host; the framework also owns its enable/disable binding.)
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // [WAVE5] restart-safe: START_STICKY + re-ensure overlay (log for on-device verification).
        Log.i("WhaleGuard", "TapService.onStartCommand sticky=" + (intent == null ? "null-intent" : "intent")
                + " flags=" + flags + " startId=" + startId);
        // [WAVE10] the user explicitly closed the app: never re-add the overlay ball.
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "TapService.onStartCommand: userClosed -> not restarting");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (INSTANCE == null) {
            INSTANCE = this;
        }
        if (this.ball == null) {
            this.ui.post(new S(this, 3));
        }
        return START_STICKY;
    }

    /**
     * [WAVE5] Removing our task from recents must not kill the clicker: re-ensure the overlay and
     * schedule a ~1 s one-shot alarm back to ourselves (setExactAndAllowWhileIdle when exact alarms
     * are permitted, else {@code set}) so the host comes back even if the framework drops it.
     */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        // [WAVE10] the user explicitly closed the app: no self-revival alarm.
        if (com.lcs.tapper.inject.ShellGuard.isUserClosed(this)) {
            Log.i("WhaleGuard", "TapService.onTaskRemoved: userClosed -> no revival");
            return;
        }
        Log.i("WhaleGuard", "TapService.onTaskRemoved -> scheduling self revival");
        if (this.ball == null) {
            this.ui.post(new S(this, 3));
        }
        scheduleSelfRevival(7402);
    }

    /** Shared one-shot self-restart alarm (B: swiping the task away must not stop the clicker). */
    private void scheduleSelfRevival(int requestCode) {
        try {
            Intent restart = new Intent(getApplicationContext(), TapService.class);
            int pFlags = PendingIntent.FLAG_CANCEL_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                pFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getService(this, requestCode, restart, pFlags);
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
