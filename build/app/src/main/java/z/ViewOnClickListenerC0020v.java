package z;

import android.view.View;
import com.lcs.tapper.RootFloatService;

/* JADX INFO: renamed from: z.v, reason: case insensitive filesystem */
/* JADX INFO: loaded from: classes.dex */
public final class ViewOnClickListenerC0020v implements View.OnClickListener {
    public final /* synthetic */ int a;
    public final /* synthetic */ String b;
    public final /* synthetic */ RootFloatService c;

    public /* synthetic */ ViewOnClickListenerC0020v(RootFloatService rootFloatService, String str, int i) {
        this.a = i;
        this.c = rootFloatService;
        this.b = str;
    }

    @Override // android.view.View.OnClickListener
    public final void onClick(View view) {
        int i = this.a;
        String str = this.b;
        RootFloatService rootFloatService = this.c;
        switch (i) {
            case 0:
                if (rootFloatService.editBuf.length() < 5) {
                    if (rootFloatService.editBuf.equals("0")) {
                        rootFloatService.editBuf = "";
                    }
                    rootFloatService.editBuf += str;
                    rootFloatService.refreshField();
                    break;
                }
                break;
            case 1:
                rootFloatService.openRename(str);
                break;
            case 2:
                rootFloatService.loadProfile(str);
                break;
            case 3:
                rootFloatService.deleteProfile(str);
                break;
            case 4:
                rootFloatService.openRecDetail(str);
                break;
            case 5:
                rootFloatService.loadRecordProfile(str);
                break;
            case 6:
                rootFloatService.deleteRecordProfile(str);
                break;
            case 7:
                rootFloatService.closeRecDetail();
                rootFloatService.closeRecParams();
                rootFloatService.loadRecordProfile(str);
                break;
            case 8:
                rootFloatService.closeRecDetail();
                rootFloatService.openRenameRec(str);
                break;
            default:
                rootFloatService.closeRecDetail();
                rootFloatService.deleteRecordProfile(str);
                break;
        }
    }
}
