package z;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.lcs.tapper.RenameProfileActivity;
import com.lcs.tapper.RootFloatService;
import com.lcs.tapper.TapService;

/* JADX INFO: loaded from: classes.dex */
public final class F extends BroadcastReceiver {
    public final /* synthetic */ int a;
    public final /* synthetic */ Service b;

    public /* synthetic */ F(Service service, int i) {
        this.a = i;
        this.b = service;
    }

    @Override // android.content.BroadcastReceiver
    public final void onReceive(Context context, Intent intent) {
        switch (this.a) {
            case 0:
                String stringExtra = intent.getStringExtra("cmd");
                if (stringExtra == null) {
                    return;
                }
                if ("start".equals(stringExtra)) {
                    ((RootFloatService) this.b).startTap();
                    return;
                }
                if ("pause".equals(stringExtra)) {
                    com.lcs.tapper.PauseController.pause();
                    ((RootFloatService) this.b).startForegroundSafe();
                    return;
                }
                if ("resume".equals(stringExtra)) {
                    com.lcs.tapper.PauseController.resume();
                    ((RootFloatService) this.b).startForegroundSafe();
                    return;
                }
                if ("stop".equals(stringExtra)) {
                    ((RootFloatService) this.b).stopTap(true);
                    return;
                }
                if ("clear".equals(stringExtra)) {
                    synchronized (((RootFloatService) this.b).acts) {
                        ((RootFloatService) this.b).acts.clear();
                    }
                    ((RootFloatService) this.b).save();
                    ((RootFloatService) this.b).refreshMarks();
                } else if ("add".equals(stringExtra)) {
                    ((RootFloatService) this.b).addAct(intent.getIntExtra("type", 0), intent.getIntExtra("x", 0), intent.getIntExtra("y", 0), intent.getIntExtra("x2", 0), intent.getIntExtra("y2", 0), intent.getIntExtra("iv", 0), intent.getIntExtra("times", 0));
                } else {
                    if ("panel".equals(stringExtra)) {
                        ((RootFloatService) this.b).openPanel();
                        return;
                    }
                    if ("close".equals(stringExtra)) {
                        ((RootFloatService) this.b).closePanel();
                        ((RootFloatService) this.b).closeMenu();
                        ((RootFloatService) this.b).closePicker();
                        ((RootFloatService) this.b).closeProfiles();
                        ((RootFloatService) this.b).closePointPanel();
                        return;
                    }
                    if ("rename".equals(stringExtra)) {
                        ((RootFloatService) this.b).renameInternal(intent.getStringExtra(RenameProfileActivity.EXTRA_OLD), intent.getStringExtra("new"));
                        return;
                    }
                    if (!"offset".equals(stringExtra)) {
                        return;
                    }
                    ((RootFloatService) this.b).correctOffset = intent.getBooleanExtra("on", false);
                    ((RootFloatService) this.b).offsetX = intent.getIntExtra("dx", 0);
                    ((RootFloatService) this.b).offsetY = intent.getIntExtra("dy", 0);
                    ((RootFloatService) this.b).save();
                }
                ((RootFloatService) this.b).refreshInfo();
                return;
            default:
                String stringExtra2 = intent.getStringExtra("cmd");
                if (stringExtra2 == null) {
                    return;
                }
                if ("start".equals(stringExtra2)) {
                    ((TapService) this.b).startTap();
                    return;
                }
                if ("pause".equals(stringExtra2)) {
                    com.lcs.tapper.PauseController.pause();
                    return;
                }
                if ("resume".equals(stringExtra2)) {
                    com.lcs.tapper.PauseController.resume();
                    return;
                }
                if ("stop".equals(stringExtra2)) {
                    ((TapService) this.b).stopTap(true);
                    return;
                }
                if ("clear".equals(stringExtra2)) {
                    synchronized (((TapService) this.b).acts) {
                        ((TapService) this.b).acts.clear();
                    }
                    ((TapService) this.b).save();
                    ((TapService) this.b).refreshMarks();
                } else if ("add".equals(stringExtra2)) {
                    ((TapService) this.b).addAct(intent.getIntExtra("type", 0), intent.getIntExtra("x", 0), intent.getIntExtra("y", 0), intent.getIntExtra("x2", 0), intent.getIntExtra("y2", 0), intent.getIntExtra("iv", 0), intent.getIntExtra("times", 0));
                } else {
                    if ("ticket".equals(stringExtra2)) {
                        ((TapService) this.b).openTicketPanel();
                        return;
                    }
                    if ("panel".equals(stringExtra2)) {
                        ((TapService) this.b).openPanel();
                        return;
                    }
                    if ("close".equals(stringExtra2)) {
                        ((TapService) this.b).closePanel();
                        ((TapService) this.b).closeMenu();
                        ((TapService) this.b).closePicker();
                        ((TapService) this.b).closeProfiles();
                        ((TapService) this.b).closePointPanel();
                        return;
                    }
                    if ("rename".equals(stringExtra2)) {
                        ((TapService) this.b).renameInternal(intent.getStringExtra(RenameProfileActivity.EXTRA_OLD), intent.getStringExtra("new"));
                        return;
                    }
                    if (!"offset".equals(stringExtra2)) {
                        return;
                    }
                    ((TapService) this.b).correctOffset = intent.getBooleanExtra("on", false);
                    ((TapService) this.b).offsetX = intent.getIntExtra("dx", 0);
                    ((TapService) this.b).offsetY = intent.getIntExtra("dy", 0);
                    ((TapService) this.b).save();
                }
                ((TapService) this.b).refreshInfo();
                return;
        }
    }
}
