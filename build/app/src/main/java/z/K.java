package z;

import android.view.View;
import android.widget.Button;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class K implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ TapService b;

    public /* synthetic */ K(TapService tapService, int i) {
        this.a = i;
        this.b = tapService;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        switch (this.a) {
            case 0:
                this.b.closeTicketPanel();
                return;
            case 1:
                this.b.closeKwDialog();
                return;
            case 2:
                this.b.closeKwDialog();
                return;
            case 3:
                this.b.closePointPanel();
                return;
            case 4:
                TapService tapService = this.b;
                tapService.closeKwDialog();
                tapService.askTicketProfileName();
                return;
            case 5:
                TapService tapService2 = this.b;
                tapService2.closeKwDialog();
                tapService2.openTicketPanel();
                return;
            case 6:
                TapService tapService3 = this.b;
                tapService3.closeKwDialog();
                tapService3.openTicketPanel();
                return;
            case 7:
                return;
            case 8:
                TapService tapService4 = this.b;
                tapService4.editBuf = "";
                tapService4.refreshField();
                return;
            case 9:
                this.b.closePointPanel();
                return;
            case 10:
                TapService tapService5 = this.b;
                tapService5.closePanel();
                tapService5.sp.edit().putInt("panelMode", 1).apply();
                tapService5.ui.postDelayed(new RunnableC0005f(this, 7), 200L);
                return;
            case 11:
                this.b.closePanel();
                return;
            case 12:
                this.b.openMenu();
                return;
            case 13:
                TapService tapService6 = this.b;
                if (tapService6.running) {
                    tapService6.stopTap(true);
                } else {
                    tapService6.startTap();
                }
                tapService6.refreshInfo();
                return;
            case 14:
                synchronized (this.b.acts) {
                    if (!this.b.acts.isEmpty()) {
                        this.b.acts.remove(this.b.acts.size() - 1);
                    }
                }
                this.b.save();
                this.b.refreshMarks();
                this.b.refreshInfo();
                return;
            case 15:
                synchronized (this.b.acts) {
                    this.b.acts.clear();
                }
                this.b.save();
                this.b.refreshMarks();
                this.b.refreshInfo();
                return;
            case 16:
                TapService tapService7 = this.b;
                tapService7.correctOffset = true ^ tapService7.correctOffset;
                ((Button) view).setText(tapService7.correctOffset ? "Offset fix ON" : "Offset fix OFF");
                tapService7.save();
                return;
            case 17:
                TapService tapService8 = this.b;
                tapService8.showMarks = true ^ tapService8.showMarks;
                ((Button) view).setText(tapService8.showMarks ? "Show marks ON" : "Show marks OFF");
                tapService8.save();
                tapService8.refreshMarks();
                return;
            case 18:
                this.b.openProfiles();
                return;
            case 19:
                TapService tapService9 = this.b;
                tapService9.closePanel();
                tapService9.startRecording();
                return;
            case 20:
                this.b.openRecParams();
                return;
            case 21:
                // [WAVE10] the a11y sheet's Options "Close the clicker" now really closes the app.
                this.b.closeAppNow();
                return;
            case 22:
                TapService tapService11 = this.b;
                tapService11.closeProfiles();
                tapService11.openPanel();
                return;
            case 23:
                return;
            case 24:
                this.b.saveProfile();
                return;
            case 25:
                TapService tapService12 = this.b;
                tapService12.closeProfiles();
                tapService12.openPanel();
                return;
            case 26:
                TapService tapService13 = this.b;
                tapService13.closeRename();
                tapService13.afterRename();
                return;
            case 27:
                return;
            case 28:
                TapService tapService14 = this.b;
                tapService14.closeRename();
                tapService14.afterRename();
                return;
            default:
                this.b.closeRecParams();
                return;
        }
    }
}
