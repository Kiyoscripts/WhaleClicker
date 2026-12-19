package z;

import com.lcs.tapper.MainActivity;

/* JADX INFO: renamed from: z.d, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class RunnableC0003d implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ MainActivity b;

    public RunnableC0003d(MainActivity mainActivity, int i) {
        this.b = mainActivity;
        this.a = i;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.b.pollServiceAlive(this.a - 1);
    }
}
