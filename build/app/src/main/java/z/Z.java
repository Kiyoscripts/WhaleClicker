package z;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import java.util.concurrent.CountDownLatch;

/* JADX INFO: loaded from: classes.dex */
public final class Z extends AccessibilityService.GestureResultCallback {
    public final /* synthetic */ CountDownLatch a;

    public Z(CountDownLatch countDownLatch) {
        this.a = countDownLatch;
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public final void onCancelled(GestureDescription gestureDescription) {
        this.a.countDown();
    }

    @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
    public final void onCompleted(GestureDescription gestureDescription) {
        this.a.countDown();
    }
}
