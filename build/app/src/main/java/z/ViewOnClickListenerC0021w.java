package z;

import android.view.View;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: renamed from: z.w, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0021w implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ int b;
    public final /* synthetic */ RootFloatService c;

    public /* synthetic */ ViewOnClickListenerC0021w(RootFloatService rootFloatService, int i, int i2) {
        this.a = i2;
        this.c = rootFloatService;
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
                int i2 = this.b;
                RootFloatService rootFloatService = this.c;
                rootFloatService.selected = i2;
                rootFloatService.refreshList();
                return;
            case 2:
                RootFloatService rootFloatService2 = this.c;
                rootFloatService2.closeMenu();
                rootFloatService2.chooseType(this.b);
                return;
            default:
                this.c.finishPick(this.b);
                return;
        }
    }
}
