package z;

import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import com.lcs.tapper.TapService;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class M implements Runnable {
    public final /* synthetic */ int a;
    public final /* synthetic */ EditText b;
    public final /* synthetic */ TapService c;

    public /* synthetic */ M(TapService tapService, EditText editText, int i) {
        this.a = i;
        this.c = tapService;
        this.b = editText;
    }

    @Override // java.lang.Runnable
    public final void run() {
        int i = this.a;
        EditText editText = this.b;
        TapService tapService = this.c;
        switch (i) {
            case 0:
                try {
                    InputMethodManager inputMethodManager = (InputMethodManager) tapService.getSystemService("input_method");
                    if (inputMethodManager != null) {
                        inputMethodManager.showSoftInput(editText, 0);
                    }
                } catch (Throwable unused) {
                    return;
                }
                break;
            case 1:
                String strTrim = editText.getText().toString().trim();
                if (strTrim.length() != 0) {
                    String str = tapService.sp.getInt("ticketSpeed", 18) + "#" + tapService.sp.getInt("ticketTouch", 10) + "#" + tapService.sp.getString("ticket_zones", "");
                    List listTicketProfileNames = tapService.ticketProfileNames();
                    if (!listTicketProfileNames.contains(strTrim)) {
                        listTicketProfileNames.add(strTrim);
                    }
                    StringBuilder sb = new StringBuilder();
                    Iterator it = listTicketProfileNames.iterator();
                    while (it.hasNext()) {
                        sb.append((String) it.next());
                        sb.append('|');
                    }
                    tapService.sp.edit().putString("ticket_prof_".concat(strTrim), str).putString("ticket_prof_names", sb.toString()).apply();
                    tapService.toast("Saved: ".concat(strTrim));
                    tapService.openTicketProfiles();
                } else {
                    tapService.toast("Name can't be empty");
                    tapService.openTicketPanel();
                }
                break;
            default:
                try {
                    InputMethodManager inputMethodManager2 = (InputMethodManager) tapService.getSystemService("input_method");
                    if (inputMethodManager2 != null) {
                        inputMethodManager2.showSoftInput(editText, 0);
                    }
                } catch (Throwable unused2) {
                    return;
                }
                break;
        }
    }
}
