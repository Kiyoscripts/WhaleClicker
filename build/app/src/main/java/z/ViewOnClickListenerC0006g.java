package z;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;
import com.lcs.tapper.MainActivity;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.g, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0006g implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ MainActivity b;

    public /* synthetic */ ViewOnClickListenerC0006g(MainActivity mainActivity, int i) {
        this.a = i;
        this.b = mainActivity;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        MainActivity mainActivity = this.b;
        switch (i) {
            case 0:
                // [WAVE4] Shizuku-aware main button: start the no-accessibility overlay when Shizuku
                // is ready, otherwise guide to the Shizuku permission request / accessibility settings.
                mainActivity.onMainAction();
                break;
            case 1:
                mainActivity.openBatterySettings();
                break;
            case 2:
                if (!TapService.isConnected()) {
                    // [WAVE4] ticket mode reads on-screen text → needs the accessibility service.
                    Toast.makeText(mainActivity, RootFloatService.isRunning()
                            ? "Ticket mode needs the accessibility service — enable it for Whale Clicker first"
                            : "The service isn't up yet — wait for accessibility", 0).show();
                } else {
                    mainActivity.getSharedPreferences("tap", 0).edit().putInt("panelMode", 1).apply();
                    Intent intent = new Intent("com.lcs.tapper.CMD");
                    intent.setPackage(mainActivity.getPackageName());
                    intent.putExtra("cmd", "ticket");
                    mainActivity.sendBroadcast(intent);
                    mainActivity.moveTaskToBack(true);
                }
                break;
            case 3:
                mainActivity.openParamDialog();
                break;
            default:
                try {
                    mainActivity.startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://qm.qq.com/q/O0ksRWRRAs")));
                } catch (Throwable unused2) {
                    Toast.makeText(mainActivity, "Can't open the link", 0).show();
                    return;
                }
                break;
        }
    }
}
