package com.andromyth.screenfilter;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int REQ_NOTIF = 42;

    private Button btnPermission;
    private TextView textPermissionStatus;
    private Switch switchEnable;
    private RadioGroup radioMode;
    private RadioButton radioDay;
    private RadioButton radioNight;
    private SeekBar seekTint;
    private SeekBar seekDim;
    private TextView textTint;
    private TextView textDim;
    private TextView textStatus;
    private Button btnAccessibility;
    private TextView textAccessibilityStatus;
    private Button btnExcludedApps;
    private TextView textExcludedApps;

    private boolean binding = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnPermission = findViewById(R.id.btn_permission);
        textPermissionStatus = findViewById(R.id.text_permission_status);
        switchEnable = findViewById(R.id.switch_enable);
        radioMode = findViewById(R.id.radio_mode);
        radioDay = findViewById(R.id.radio_day);
        radioNight = findViewById(R.id.radio_night);
        seekTint = findViewById(R.id.seek_tint);
        seekDim = findViewById(R.id.seek_dim);
        textTint = findViewById(R.id.text_tint);
        textDim = findViewById(R.id.text_dim);
        textStatus = findViewById(R.id.text_status);
        btnAccessibility = findViewById(R.id.btn_accessibility);
        textAccessibilityStatus = findViewById(R.id.text_accessibility_status);
        btnExcludedApps = findViewById(R.id.btn_excluded_apps);
        textExcludedApps = findViewById(R.id.text_excluded_apps);

        btnPermission.setOnClickListener(v -> requestOverlayPermission());
        btnAccessibility.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        btnExcludedApps.setOnClickListener(v -> showExcludedAppsPicker());
        switchEnable.setOnCheckedChangeListener((buttonView, isChecked) -> onToggle(isChecked));
        radioMode.setOnCheckedChangeListener((group, checkedId) -> onModeChanged(checkedId));

        seekTint.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (binding) return;
                FilterSettings.setTintAlpha(MainActivity.this, progress / 100f);
                textTint.setText("Warmth / blue reduction: " + progress + "%");
                if (fromUser && FilterSettings.isEnabled(MainActivity.this)) {
                    FilterService.update(MainActivity.this);
                }
            }
        });

        seekDim.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (binding) return;
                FilterSettings.setDimAlpha(MainActivity.this, progress / 100f);
                textDim.setText("Dimming: " + progress + "%");
                if (fromUser && FilterSettings.isEnabled(MainActivity.this)) {
                    FilterService.update(MainActivity.this);
                }
            }
        });

        loadUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionUi();
        updateAppMonitorUi();
        updateExcludedAppsUi();
        maybeRequestNotificationPermission();
    }

    private void loadUi() {
        binding = true;
        switchEnable.setChecked(FilterSettings.isEnabled(this));
        boolean night = FilterSettings.getMode(this) == FilterSettings.Mode.NIGHT;
        radioNight.setChecked(night);
        radioDay.setChecked(!night);
        int tint = Math.round(FilterSettings.getTintAlpha(this) * 100f);
        int dim = Math.round(FilterSettings.getDimAlpha(this) * 100f);
        seekTint.setProgress(tint);
        seekDim.setProgress(dim);
        textTint.setText("Warmth / blue reduction: " + tint + "%");
        textDim.setText("Dimming: " + dim + "%");
        binding = false;
        updatePermissionUi();
        updateAppMonitorUi();
        updateExcludedAppsUi();
    }

    private void onToggle(boolean checked) {
        if (binding) return;
        if (checked && !Settings.canDrawOverlays(this)) {
            binding = true;
            switchEnable.setChecked(false);
            binding = false;
            Toast.makeText(this, "Grant overlay permission first", Toast.LENGTH_LONG).show();
            requestOverlayPermission();
            return;
        }
        FilterSettings.setEnabled(this, checked);
        if (checked) FilterService.start(this);
        else FilterService.stop(this);
        textStatus.setText(checked ? "Filter active" : "Filter off");
    }

    private void onModeChanged(int checkedId) {
        if (binding) return;
        FilterSettings.Mode mode = checkedId == R.id.radio_night
                ? FilterSettings.Mode.NIGHT : FilterSettings.Mode.DAY;
        FilterSettings.resetToModeDefaults(this, mode);
        loadUi();
        if (FilterSettings.isEnabled(this)) FilterService.update(this);
    }

    private void showExcludedAppsPicker() {
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN, null);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(launcherIntent, 0);
        Collections.sort(apps, new Comparator<ResolveInfo>() {
            @Override
            public int compare(ResolveInfo a, ResolveInfo b) {
                return String.valueOf(a.loadLabel(getPackageManager()))
                        .compareToIgnoreCase(String.valueOf(b.loadLabel(getPackageManager())));
            }
        });

        List<ResolveInfo> selectable = new ArrayList<>();
        Set<String> seenPackages = new HashSet<>();
        for (ResolveInfo app : apps) {
            if (app.activityInfo != null
                    && !getPackageName().equals(app.activityInfo.packageName)
                    && seenPackages.add(app.activityInfo.packageName)) {
                selectable.add(app);
            }
        }
        if (selectable.isEmpty()) {
            Toast.makeText(this, "No launchable apps found", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] labels = new String[selectable.size()];
        boolean[] checked = new boolean[selectable.size()];
        Set<String> selected = FilterSettings.getExcludedPackages(this);
        for (int i = 0; i < selectable.size(); i++) {
            ResolveInfo app = selectable.get(i);
            labels[i] = String.valueOf(app.loadLabel(getPackageManager()));
            checked[i] = selected.contains(app.activityInfo.packageName);
        }

        new AlertDialog.Builder(this)
                .setTitle("Pause filter in these apps")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    String packageName = selectable.get(which).activityInfo.packageName;
                    if (isChecked) selected.add(packageName);
                    else selected.remove(packageName);
                })
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    FilterSettings.setExcludedPackages(this, selected);
                    updateExcludedAppsUi();
                    if (FilterSettings.isEnabled(this)) FilterService.update(this);
                })
                .show();
    }

    private void updateExcludedAppsUi() {
        Set<String> packages = FilterSettings.getExcludedPackages(this);
        textExcludedApps.setText(packages.isEmpty()
                ? "No excluded apps"
                : packages.size() + " app(s) selected; filter pauses in these apps.");
    }

    private void updateAppMonitorUi() {
        boolean enabled = isAppMonitorEnabled();
        textAccessibilityStatus.setText(enabled
                ? "App detection: enabled"
                : "App detection: off — automatic pausing is inactive");
        btnAccessibility.setText(enabled
                ? "Manage accessibility settings"
                : "Enable app detection");
        btnExcludedApps.setEnabled(enabled);
    }

    private boolean isAppMonitorEnabled() {
        AccessibilityManager manager =
                (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        if (manager == null) return false;
        ComponentName expected = new ComponentName(this, AppMonitorService.class);
        for (AccessibilityServiceInfo info :
                manager.getEnabledAccessibilityServiceList(
                        AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getResolveInfo() != null && info.getResolveInfo().serviceInfo != null) {
                ComponentName actual = new ComponentName(
                        info.getResolveInfo().serviceInfo.packageName,
                        info.getResolveInfo().serviceInfo.name);
                if (expected.equals(actual)) return true;
            }
        }
        return false;
    }

    private void requestOverlayPermission() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void updatePermissionUi() {
        boolean granted = Settings.canDrawOverlays(this);
        textPermissionStatus.setText(granted
                ? "Permission: granted" : "Permission: not granted");
        btnPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
    }

    private void maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
    }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
