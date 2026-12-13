package com.andromyth.screenfilter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;

public class FilterService extends Service {
    public static final String ACTION_START = "com.andromyth.screenfilter.START";
    public static final String ACTION_STOP = "com.andromyth.screenfilter.STOP";
    public static final String ACTION_UPDATE = "com.andromyth.screenfilter.UPDATE";

    private static final String CHANNEL_ID = "screen_filter";
    private static final int NOTIFICATION_ID = 1001;
    // Android 12+ limits pass-through touches from a single obscuring overlay to 0.8.
    private static final float MAX_TOUCH_PASS_THROUGH_OPACITY = 0.8f;

    private WindowManager windowManager;
    private OverlayView overlayView;

    public static void start(Context c) {
        Intent i = new Intent(c, FilterService.class).setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            c.startForegroundService(i);
        } else {
            c.startService(i);
        }
    }

    public static void stop(Context c) {
        Intent i = new Intent(c, FilterService.class).setAction(ACTION_STOP);
        c.startService(i);
    }

    public static void update(Context c) {
        Intent i = new Intent(c, FilterService.class).setAction(ACTION_UPDATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            c.startForegroundService(i);
        } else {
            c.startService(i);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;

        if (ACTION_STOP.equals(action)) {
            removeOverlay();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID, buildNotification());

        String foregroundPackage = FilterSettings.getForegroundPackage(this);
        boolean excluded = FilterSettings.isPackageExcluded(this, foregroundPackage);
        if (FilterSettings.isEnabled(this) && Settings.canDrawOverlays(this) && !excluded) {
            showOverlay();
        } else {
            removeOverlay();
        }
        return START_STICKY;
    }

    private void showOverlay() {
        if (overlayView != null) {
            applyFilter();
            return;
        }

        overlayView = new OverlayView(this);

        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags,
                PixelFormat.TRANSLUCENT);

        // Pixel alpha alone is not sufficient for Android 12+'s obscured-touch check.
        // Keep older Android versions at full window opacity; apply the pass-through cap on S+.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.alpha = MAX_TOUCH_PASS_THROUGH_OPACITY;
        }
        params.gravity = Gravity.TOP | Gravity.START;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.setFitInsetsTypes(0);
        }

        windowManager.addView(overlayView, params);
        applyFilter();
    }

    private void applyFilter() {
        if (overlayView == null) {
            return;
        }
        int[] rgb = FilterSettings.cctToRgb(FilterSettings.cct(this));
        overlayView.setFilter(rgb[0], rgb[1], rgb[2],
                FilterSettings.getTintAlpha(this),
                FilterSettings.getDimAlpha(this));
    }

    private void removeOverlay() {
        if (overlayView != null && windowManager != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception ignored) {
                // View may already be detached.
            }
            overlayView = null;
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel),
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(getString(R.string.notification_text))
                .setOngoing(true);

        Intent open = new Intent(this, MainActivity.class);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        builder.setContentIntent(PendingIntent.getActivity(this, 0, open, piFlags));
        return builder.build();
    }

    @Override
    public void onDestroy() {
        removeOverlay();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}