package com.andromyth.screenfilter;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

public class AppMonitorService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) {
            return;
        }
        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            return;
        }

        CharSequence packageName = event.getPackageName();
        if (packageName == null || packageName.length() == 0) {
            return;
        }

        String nextPackage = packageName.toString();
        String currentPackage = FilterSettings.getForegroundPackage(this);
        if (!nextPackage.equals(currentPackage)) {
            FilterSettings.setForegroundPackage(this, nextPackage);
            if (FilterSettings.isEnabled(this)) {
                FilterService.update(this);
            }
        }
    }

    @Override
    public void onInterrupt() {
        // No ongoing interaction is performed by this service.
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
    }

    @Override
    public void onDestroy() {
        FilterSettings.setForegroundPackage(this, null);
        if (FilterSettings.isEnabled(this)) {
            FilterService.update(this);
        }
        super.onDestroy();
    }
}