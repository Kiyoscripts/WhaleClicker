package z;

import android.content.SharedPreferences;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import com.lcs.tapper.TicketWordActivity;

/* JADX INFO: loaded from: classes.dex */
public final class e0 implements View.OnClickListener {
    public final /* synthetic */ EditText a;
    public final /* synthetic */ SharedPreferences b;
    public final /* synthetic */ int c;
    public final /* synthetic */ TicketWordActivity d;

    public e0(TicketWordActivity ticketWordActivity, EditText editText, SharedPreferences sharedPreferences, int i) {
        this.d = ticketWordActivity;
        this.a = editText;
        this.b = sharedPreferences;
        this.c = i;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        String strTrim = this.a.getText().toString().trim();
        SharedPreferences sharedPreferences = this.b;
        int i = this.c;
        TicketWordActivity ticketWordActivity = this.d;
        ticketWordActivity.save(sharedPreferences, i, strTrim);
        Toast.makeText(ticketWordActivity, "Saved: " + strTrim, 0).show();
        ticketWordActivity.finish();
    }
}
