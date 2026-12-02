package com.andromyth.screenfilter;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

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

        btnPermission.setOnClickListener(v -> requestOverlayPermission());
        switchEnable.setOnCheckedChangeListener((buttonView, isChecked) -> onToggle(isChecked));
        radioMode.setOnCheckedChangeListener((group, checkedId) -> onModeChanged(checkedId));

        seekTint.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (binding) {
                    return;
                }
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
                if (binding) {
                    return;
                }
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
    }

    private void onToggle(boolean checked) {
        if (binding) {
            return;
        }
        if (checked && !Settings.canDrawOverlays(this)) {
            binding = true;
            switchEnable.setChecked(false);
            binding = false;
            Toast.makeText(this, "Grant overlay permission first", Toast.LENGTH_LONG).show();
            requestOverlayPermission();
            return;
        }

        FilterSettings.setEnabled(this, checked);
        if (checked) {
            FilterService.start(this);
        } else {
            FilterService.stop(this);
        }
        textStatus.setText(checked ? "Filter active" : "Filter off");
    }

    private void onModeChanged(int checkedId) {
        if (binding) {
            return;
        }
        FilterSettings.Mode mode = checkedId == R.id.radio_night
                ? FilterSettings.Mode.NIGHT
                : FilterSettings.Mode.DAY;
        FilterSettings.resetToModeDefaults(this, mode);
        loadUi();
        if (FilterSettings.isEnabled(this)) {
            FilterService.update(this);
        }
    }

    private void requestOverlayPermission() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void updatePermissionUi() {
        boolean granted = Settings.canDrawOverlays(this);
        textPermissionStatus.setText(granted ? "Permission: granted" : "Permission: not granted");
        btnPermission.setVisibility(granted ? View.GONE : View.VISIBLE);
    }

    private void maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            }
        }
    }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }
}
