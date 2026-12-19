package z;

import android.provider.Settings;
import com.lcs.tapper.MainActivity;
import com.lcs.tapper.TapService;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/* JADX INFO: renamed from: z.c, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0002c implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ MainActivity b;

    public /* synthetic */ RunnableC0002c(MainActivity mainActivity, int i) {
        this.a = i;
        this.b = mainActivity;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        MainActivity mainActivity = this.b;
        switch (i) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
                // [WAVE4] Root-driven accessibility toggling removed (Shizuku-only, no root). These
                // cases used to run `su -c settings put secure enabled_accessibility_services …`.
                // The preferred path is now Shizuku mode with the accessibility service OFF; users
                // enable the a11y service manually from system settings when they want the fallback.
                break;
            default:
                mainActivity.refresh();
                break;
        }
    }
}
