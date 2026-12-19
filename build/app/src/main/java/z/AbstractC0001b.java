package z;

import android.app.Notification;
import android.app.NotificationChannel;
import android.content.Context;

/* JADX INFO: renamed from: z.b, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public abstract /* synthetic */ class AbstractC0001b {
    public static /* synthetic */ Notification.Builder a(Context context) {
        return new Notification.Builder(context, "float_svc");
    }

    public static /* synthetic */ NotificationChannel b() {
        return new NotificationChannel("float_svc", "Clicker", 2);
    }

    public static /* synthetic */ void d() {
    }
}
