package z;

import android.os.Handler;
import android.widget.Toast;

/* JADX INFO: renamed from: z.f, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0005f implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ Object b;

    public /* synthetic */ RunnableC0005f(Object obj, int i) {
        this.a = i;
        this.b = obj;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        Object obj = this.b;
        switch (i) {
            case 0:
                ((RunnableC0002c) obj).b.pollServiceAlive(18);
                break;
            case 1:
                ((RunnableC0002c) ((RunnableC0005f) obj).b).b.refresh();
                break;
            case 2:
                RunnableC0002c runnableC0002c = (RunnableC0002c) obj;
                Toast.makeText(runnableC0002c.b, "Using Root, auto-enabled accessibility", 0).show();
                new Handler(runnableC0002c.b.getMainLooper()).postDelayed(new RunnableC0005f(this, 1), 1200L);
                break;
            case 3:
                RunnableC0016q runnableC0016q = (RunnableC0016q) obj;
                runnableC0016q.b.toast("Root unavailable — exited Root mode");
                runnableC0016q.b.stopSelf();
                break;
            case 4:
                try {
                    // [WAVE10] route through the single close path (was only stopSelf()).
                    ((ViewOnClickListenerC0017s) obj).b.closeAppNow();
                } catch (Throwable unused) {
                    return;
                }
                break;
            case 5:
                ((N) obj).b.openTicketPanel();
                break;
            case 6:
                ((P) obj).f.openTicketPanel();
                break;
            case 7:
                ((K) obj).b.openTicketPanel();
                break;
            case 8:
                try {
                    ((K) obj).b.disableSelf();
                } catch (Throwable unused2) {
                    return;
                }
                break;
            default:
                ((X) obj).b.openPanel();
                break;
        }
    }
}
