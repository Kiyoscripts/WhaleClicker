package z;

import android.view.View;
import android.widget.Button;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: renamed from: z.s, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0017s implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ RootFloatService b;

    public /* synthetic */ ViewOnClickListenerC0017s(RootFloatService rootFloatService, int i) {
        this.a = i;
        this.b = rootFloatService;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        switch (this.a) {
            case 0:
                this.b.closePointPanel();
                return;
            case 1:
                return;
            case 2:
                RootFloatService rootFloatService = this.b;
                rootFloatService.editBuf = "";
                rootFloatService.refreshField();
                return;
            case 3:
                this.b.closePointPanel();
                return;
            case 4:
                this.b.closePanel();
                return;
            case 5:
                this.b.openMenu();
                return;
            case 6:
                RootFloatService rootFloatService2 = this.b;
                if (rootFloatService2.running) {
                    rootFloatService2.stopTap(true);
                } else {
                    rootFloatService2.startTap();
                }
                rootFloatService2.refreshInfo();
                return;
            case 7:
                synchronized (this.b.acts) {
                    if (!this.b.acts.isEmpty()) {
                        this.b.acts.remove(this.b.acts.size() - 1);
                    }
                }
                this.b.save();
                this.b.refreshMarks();
                this.b.refreshInfo();
                return;
            case 8:
                synchronized (this.b.acts) {
                    this.b.acts.clear();
                }
                this.b.save();
                this.b.refreshMarks();
                this.b.refreshInfo();
                return;
            case 9:
                RootFloatService rootFloatService3 = this.b;
                rootFloatService3.correctOffset = !rootFloatService3.correctOffset;
                ((Button) view).setText(rootFloatService3.correctOffset ? "Offset fix ON" : "Offset fix OFF");
                rootFloatService3.save();
                return;
            case 10:
                RootFloatService rootFloatService4 = this.b;
                rootFloatService4.showMarks = !rootFloatService4.showMarks;
                ((Button) view).setText(rootFloatService4.showMarks ? "Show marks ON" : "Show marks OFF");
                rootFloatService4.save();
                rootFloatService4.refreshMarks();
                return;
            case 11:
                this.b.openProfiles();
                return;
            case 12:
                RootFloatService rootFloatService5 = this.b;
                rootFloatService5.closePanel();
                rootFloatService5.startRecording();
                return;
            case 13:
                this.b.openRecParams();
                return;
            case 14:
                // [WAVE10] the ⚙ sheet's Options "Close the clicker" now really closes the app.
                this.b.closeAppNow();
                return;
            case 15:
                this.b.editSelected(-100, 0);
                return;
            case 16:
                this.b.editSelected(100, 0);
                return;
            case 17:
                this.b.editSelected(0, -1);
                return;
            case 18:
                this.b.editSelected(0, 1);
                return;
            case 19:
                RootFloatService rootFloatService7 = this.b;
                rootFloatService7.closeProfiles();
                rootFloatService7.openPanel();
                return;
            case 20:
                return;
            case 21:
                this.b.saveProfile();
                return;
            case 22:
                RootFloatService rootFloatService8 = this.b;
                rootFloatService8.closeProfiles();
                rootFloatService8.openPanel();
                return;
            case 23:
                RootFloatService rootFloatService9 = this.b;
                rootFloatService9.closeRename();
                rootFloatService9.afterRename();
                return;
            case 24:
                return;
            case 25:
                RootFloatService rootFloatService10 = this.b;
                rootFloatService10.closeRename();
                rootFloatService10.afterRename();
                return;
            case 26:
                this.b.closeRecParams();
                return;
            case 27:
                return;
            case 28:
                RootFloatService rootFloatService11 = this.b;
                rootFloatService11.closeRecParams();
                rootFloatService11.openPanel();
                return;
            default:
                this.b.closeRecDetail();
                return;
        }
    }
}
