package z;

import android.content.DialogInterface;
import android.widget.EditText;

/* JADX INFO: renamed from: z.h, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class DialogInterfaceOnClickListenerC0007h implements DialogInterface.OnClickListener {
    public final /* synthetic */ EditText a;
    public final /* synthetic */ int b;
    public final /* synthetic */ int c;

    public DialogInterfaceOnClickListenerC0007h(EditText editText, int i, int i2) {
        this.a = editText;
        this.b = i;
        this.c = i2;
    }

    @Override // android.content.DialogInterface.OnClickListener
    public final void onClick(DialogInterface dialogInterface, int i) {
        try {
            int val = Integer.parseInt(this.a.getText().toString().trim());
            int clamped = Math.max(this.b, Math.min(this.c, val));
            if (dialogInterface != null) {
                dialogInterface.dismiss();
            }
            if (clamped < 0) {
                return;
            }
        } catch (Throwable unused) {
        }
    }
}
