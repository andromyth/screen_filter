package com.andromyth.screenfilter;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        if (FilterSettings.isEnabled(context) && Settings.canDrawOverlays(context)) {
            FilterService.start(context);
        }
    }
}
