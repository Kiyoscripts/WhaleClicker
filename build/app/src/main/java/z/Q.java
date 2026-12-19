package z;

import android.view.View;
import com.lcs.tapper.TapService;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public final class Q implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ String b;
    public final /* synthetic */ TapService c;

    public /* synthetic */ Q(TapService tapService, int i, String str) {
        this.a = i;
        this.c = tapService;
        this.b = str;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        String str = this.b;
        TapService tapService = this.c;
        switch (i) {
            case 0:
                tapService.applyTicketProfile(str);
                break;
            case 1:
                List listTicketProfileNames = tapService.ticketProfileNames();
                listTicketProfileNames.remove(str);
                StringBuilder sb = new StringBuilder();
                Iterator it = listTicketProfileNames.iterator();
                while (it.hasNext()) {
                    sb.append((String) it.next());
                    sb.append('|');
                }
                tapService.sp.edit().remove("ticket_prof_" + str).putString("ticket_prof_names", sb.toString()).apply();
                tapService.closeKwDialog();
                tapService.openTicketProfiles();
                break;
            case 2:
                if (tapService.editBuf.length() < 5) {
                    if (tapService.editBuf.equals("0")) {
                        tapService.editBuf = "";
                    }
                    tapService.editBuf += str;
                    tapService.refreshField();
                    break;
                }
                break;
            case 3:
                tapService.openRename(str);
                break;
            case 4:
                tapService.loadProfile(str);
                break;
            case 5:
                tapService.deleteProfile(str);
                break;
            case 6:
                tapService.openRecDetail(str);
                break;
            case 7:
                tapService.loadRecordProfile(str);
                break;
            case 8:
                tapService.deleteRecordProfile(str);
                break;
            case 9:
                tapService.closeRecDetail();
                tapService.closeRecParams();
                tapService.loadRecordProfile(str);
                break;
            case 10:
                tapService.closeRecDetail();
                tapService.openRenameRec(str);
                break;
            default:
                tapService.closeRecDetail();
                tapService.deleteRecordProfile(str);
                break;
        }
    }
}
