package z;

import android.content.ContextWrapper;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.lcs.tapper.RenameProfileActivity;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: renamed from: z.i, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0008i implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ Object b;
    public final /* synthetic */ Object c;
    public final /* synthetic */ ContextWrapper d;

    public /* synthetic */ ViewOnClickListenerC0008i(ContextWrapper contextWrapper, Object obj, Object obj2, int i) {
        this.a = i;
        this.d = contextWrapper;
        this.b = obj;
        this.c = obj2;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        ContextWrapper contextWrapper = this.d;
        Object obj = this.c;
        Object obj2 = this.b;
        switch (i) {
            case 0:
                LinearLayout linearLayout = (LinearLayout) obj2;
                boolean z2 = linearLayout.getVisibility() != 0;
                linearLayout.setVisibility(z2 ? 0 : 8);
                ((TextView) obj).setText(z2 ? "▴" : "▾");
                break;
            case 1:
                String strTrim = ((EditText) obj2).getText().toString().trim();
                if (strTrim.length() != 0) {
                    TapService.renameProfile((String) obj, strTrim);
                    ((RenameProfileActivity) contextWrapper).finish();
                } else {
                    Toast.makeText((RenameProfileActivity) contextWrapper, "Name can't be empty", 0).show();
                }
                break;
            case 2:
                String strTrim2 = ((EditText) obj2).getText().toString().trim();
                RootFloatService rootFloatService = (RootFloatService) contextWrapper;
                if (strTrim2.length() == 0) {
                    rootFloatService.toast("Name can't be empty");
                    break;
                } else {
                    String str = (String) obj;
                    if (rootFloatService.renamingRec ? rootFloatService.renameRecInternal(str, strTrim2) : rootFloatService.renameInternal(str, strTrim2)) {
                        rootFloatService.closeRename();
                        rootFloatService.afterRename();
                        break;
                    }
                }
                break;
            case 3:
                try {
                    ((InputMethodManager) obj2).showSoftInput((EditText) obj, 1);
                } catch (Throwable unused) {
                    return;
                }
                break;
            case 4:
                String strTrim3 = ((EditText) obj2).getText().toString().trim();
                TapService tapService = (TapService) contextWrapper;
                if (strTrim3.length() == 0) {
                    tapService.toast("Name can't be empty");
                    break;
                } else {
                    String str2 = (String) obj;
                    if (tapService.renamingRec ? tapService.renameRecInternal(str2, strTrim3) : tapService.renameInternal(str2, strTrim3)) {
                        tapService.closeRename();
                        tapService.afterRename();
                        break;
                    }
                }
                break;
            default:
                try {
                    ((InputMethodManager) obj2).showSoftInput((EditText) obj, 1);
                } catch (Throwable unused2) {
                    return;
                }
                break;
        }
    }
}
