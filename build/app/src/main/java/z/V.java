package z;

import android.view.View;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class V implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ int b;
    public final /* synthetic */ TapService c;

    public /* synthetic */ V(TapService tapService, int i, int i2) {
        this.a = i2;
        this.c = tapService;
        this.b = i;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        switch (this.a) {
            case 0:
                synchronized (this.c.acts) {
                    int i = this.b;
                    if (i >= 0 && i < this.c.acts.size()) {
                        this.c.acts.remove(this.b);
                    }
                }
                this.c.closePointPanel();
                this.c.save();
                this.c.refreshMarks();
                this.c.refreshInfo();
                return;
            case 1:
                TapService tapService = this.c;
                int i2 = this.b;
                tapService.selected = i2;
                tapService.refreshList();
                tapService.openPointPanel(i2);
                return;
            case 2:
                TapService tapService2 = this.c;
                tapService2.closeMenu();
                tapService2.chooseType(this.b);
                return;
            case 3:
                this.c.finishPick(this.b);
                return;
            default:
                this.c.removeZone(this.b);
                return;
        }
    }
}
