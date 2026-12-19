package z;

import android.view.View;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class X implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ TapService b;

    public /* synthetic */ X(TapService tapService, int i) {
        this.a = i;
        this.b = tapService;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        TapService tapService = this.b;
        switch (i) {
            case 0:
                break;
            case 1:
                tapService.closeRecParams();
                tapService.openPanel();
                break;
            case 2:
                tapService.closeRecDetail();
                break;
            case 3:
                break;
            case 4:
                tapService.closeRecDetail();
                tapService.openRecParams();
                break;
            case 5:
                tapService.finishRecording(true);
                break;
            case 6:
                tapService.finishRecording(false);
                break;
            case 7:
                tapService.closeMenu();
                break;
            case 8:
                tapService.closeMenu();
                break;
            case 9:
                tapService.closeTicketPanel();
                break;
            case 10:
                tapService.closeTicketPanel();
                tapService.enterTicketDraw();
                break;
            case 11:
                tapService.closeTicketPanel();
                tapService.enterTicketPickPoint();
                break;
            case 12:
                tapService.openTicketProfiles();
                break;
            case 13:
                tapService.askTicketProfileName();
                break;
            case 14:
                if (!tapService.ticketRunning) {
                    tapService.startTicket();
                } else {
                    tapService.stopTicket();
                    tapService.openTicketPanel();
                }
                break;
            default:
                tapService.sp.edit().putInt("panelMode", 0).apply();
                tapService.closeTicketPanel();
                tapService.ui.postDelayed(new RunnableC0005f(this, 9), 200L);
                break;
        }
    }
}
