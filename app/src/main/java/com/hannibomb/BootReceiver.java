package com.hannibomb;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Restarts the low-priority status notification after boot when notifications are allowed. */
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        Intent status = new Intent(context, StatusService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(status);
            else context.startService(status);
        } catch (RuntimeException ignored) {
            // The user or ROM can disable notifications or background service launches.
        }
    }
}
