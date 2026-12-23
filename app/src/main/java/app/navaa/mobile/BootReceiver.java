package app.navaa.mobile;

import android.content.*;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
            && new Store(context).prefs.getBoolean("boot", false)) {
            MonitorService.start(context);
        }
    }
}
