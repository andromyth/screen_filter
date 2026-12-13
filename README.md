# Screen Filter

An Android screen-tint overlay with Day and Night profiles.

## Features

- System-wide warm tint and dimming overlay.
- Adjustable tint and dim levels.
- Settings persist across app restarts; the filter can restore after reboot.
- Optional per-app suspension using Android Accessibility settings.
- No screen-content reading or app interaction by the optional app monitor.

## Compatibility

Requires Android's **Display over other apps** permission.

Some apps, especially banking, payment, authentication and system screens, block third-party overlays. Selecting an app for filter suspension can help when it rejects an active overlay, but cannot bypass apps that reject the overlay permission itself.

Android 12+ limits overlay opacity for touch pass-through. This can reduce the maximum effective filter strength.

## Build

Requirements: JDK 17 and Android SDK.

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

Install with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## First use

1. Grant **Display over other apps** permission.
2. Enable the filter and choose Day or Night.
3. Adjust tint and dim levels as needed.
4. To pause the filter in selected apps, enable **Screen Filter App Monitor** in Android Accessibility settings, then select the apps in Screen Filter.

## Limitations

The overlay changes displayed colour and luminance; it does not measure spectral output, melanopic EDI, panel PWM or retinal exposure. It cannot guarantee eye protection or prevent digital eye strain. It also cannot change the display hardware's emission characteristics.

