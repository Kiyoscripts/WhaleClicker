package z;

import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.widget.EditText;
import android.widget.Toast;
import com.lcs.tapper.MainActivity;

/* JADX INFO: renamed from: z.j, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class DialogInterfaceOnClickListenerC0009j implements DialogInterface.OnClickListener {
    public final /* synthetic */ EditText a;
    public final /* synthetic */ EditText b;
    public final /* synthetic */ EditText c;
    public final /* synthetic */ EditText d;
    public final /* synthetic */ SharedPreferences e;
    public final /* synthetic */ MainActivity f;

    public DialogInterfaceOnClickListenerC0009j(MainActivity mainActivity, EditText editText, EditText editText2, EditText editText3, EditText editText4, SharedPreferences sharedPreferences) {
        this.f = mainActivity;
        this.a = editText;
        this.b = editText2;
        this.c = editText3;
        this.d = editText4;
        this.e = sharedPreferences;
    }

    @Override // android.content.DialogInterface.OnClickListener
    public final void onClick(DialogInterface dialogInterface, int i) {
        MainActivity mainActivity = this.f;
        int i2 = mainActivity.parseInt(this.a, 50, 15, 20000);
        int i3 = mainActivity.parseInt(this.b, 0, 0, 999);
        int i4 = mainActivity.parseInt(this.c, 10, 1, 2000);
        int i5 = mainActivity.parseInt(this.d, 3, 0, 200);
        this.e.edit().putInt("defSpeed", i2).putInt("defTimes", i3).putInt("defTouch", i4).putInt("defJitter", i5).apply();
        StringBuilder sb = new StringBuilder("Saved: Speed ");
        sb.append(i2);
        sb.append("ms, Count ");
        sb.append(i3 <= 0 ? "∞" : Integer.valueOf(i3));
        sb.append(", Touch ");
        sb.append(i4);
        sb.append("ms, Deviation ");
        sb.append(i5);
        sb.append("px");
        Toast.makeText(mainActivity, sb.toString(), 0).show();
    }
}
