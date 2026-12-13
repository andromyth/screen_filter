# Screen Filter

An evidence-informed, full-screen **eye-protection filter for Android**.

Activate it once and it stays active until you change it — the same mental model as
Xiaomi's *Read Mode*. When active it tints the **entire UI** (app content, status bar and
navigation bar) to reduce short-wavelength output, add a warm tone, and reduce apparent luminance with an overlay scrim. It has
separate **Day** and **Night** profiles so it is useful both during the day and at night.

> Status: planning + implementation in progress.

---

## Table of contents

1. [What it does](#1-what-it-does)
2. [Design decisions](#2-design-decisions)
3. [Evidence base](#3-evidence-base)
4. [Eye-protection calculations](#4-eye-protection-calculations)
5. [How the filter is implemented](#5-how-the-filter-is-implemented)
6. [Architecture](#6-architecture)
7. [Build and run](#7-build-and-run)
8. [Roadmap](#8-roadmap)

---

## 1. What it does

| | |
|---|---|
| **Platform** | Android (v1) |
| **Activation** | Manual toggle. Once enabled it stays on until the user changes/disables it (Read-Mode-like). |
| **Coverage** | Full UI — app content plus status bar and navigation bar. |
| **Profiles** | `Day` and `Night` eye-protection profiles. |
| **Purpose** | Reduce digital eye strain and limit evening short-wavelength (circadian) light. |
| **Long sessions** | Designed for 15–20 h/day use: sustained, non-flickering tint with a brightness cap. |
| **Close range** | Tuned for phones held at 20–30 cm (often closer). Night mode dims aggressively because illuminance rises with `1/d²`. |

The filter is **not** marketed as retinal protection. The evidence does not support a
retinal-damage claim for normal screen use. It targets the two things the evidence *does*
support: visual comfort (digital eye strain) and evening circadian light exposure.

---

## 2. Design decisions

1. **Android only (v1).** iOS does not allow third-party system-wide overlays; Android can
   draw an overlay over all apps, so it is the only platform where a true system-wide filter
   is possible without root.
2. **Manual, persistent activation.** The user flips a switch. The enabled state is stored
   and (optionally) restored after reboot. It never auto-turns-off on its own.
3. **Full-UI overlay.** A `TYPE_APPLICATION_OVERLAY` window is laid out to extend into the
   system-bar insets so the tint covers the status and navigation bars too.
4. **Day + Night profiles.** Day = mild warm tint and near-full brightness; Night = stronger
   blue reduction, warmer tone and a brightness cap.
5. **Brightness is the primary lever.** The literature shows dimming reduces light reaching
   the eye far more effectively than tinting, so the filter combines both.
6. **Overlay dimming, not system-brightness dimming.** On PWM OLEDs (especially Samsung at
   low brightness) lowering the panel brightness deepens flicker; the app dims with an
   overlay scrim so the panel keeps a higher duty cycle. See §3.1.

---

## 3. Evidence base

Short, honest summary of what the research says (this drives the design):

**Retinal safety**
- American Academy of Ophthalmology (AAO): there is **no scientific evidence** that blue
  light from digital devices causes retinal damage. Digital eye strain is mostly caused by
  reduced blinking, dry eyes and accommodative effort, not blue light itself. AAO does *not*
  recommend blue-light-blocking eyewear for screen use.
- Cochrane review (2023, 17 RCTs, 619 people): blue-light-filtering spectacle lenses probably
  make **no difference** to eye strain, eye health or sleep quality in the short term.
- Narrative reviews (Ophthalmology & Therapy 2023; PMC 2023): no evidence that screen use and
  LEDs in normal use are deleterious to the human retina; no evidence blue-blocking lenses
  prevent AMD.

**Circadian / evening light (the strongest real effect)**
- Short-wavelength light reaching intrinsically photosensitive retinal ganglion cells
  (ipRGCs, melanopsin, peak ≈ 460–490 nm) suppresses melatonin and shifts circadian timing.
- Expert consensus targets (melanopic EDI at the eye):
  - Daytime indoor: **≥ 250 lux**
  - Evening (≥ 3 h before bed): **≤ 10 lux**
  - Sleep environment: **≤ 1 lux** (≤ 10 lux if activity is needed)
- Evening phone use is therefore the case where a warm, dimmed screen matters most.

**Visual comfort / digital eye strain**
- A scoping review found blocking short-wavelength blue light reduced perceived digital eye
  strain / discomfort in several studies.
- An integrative review found display luminance **matched to ambient illuminance** minimizes
  visual fatigue; flicker and excessive luminance are major drivers of strain.
- Screen-protector + Night-Shift measurements: brightness reduction from 100 % → 0 % cut
  blue intensity at 450 nm by ≈ 98 %; Night Shift 0 → 100 % cut it by ≈ 81–86 %. Brightness
  and warm tone are both effective, brightness more so.

**Flicker (PWM)**
- IEEE Std 1789-2015 recommends PWM dimming at 100 % modulation use **f > 1.25 kHz** (low
  risk) and **f ≥ 3 kHz** (no observable effect). Typical OLED phones dim by PWM around
  240–500 Hz, which can be perceived at close range / low luminance by sensitive users.
- A software overlay cannot change the panel's PWM frequency, but reducing overall light and
  avoiding very low brightness helps. The app therefore prefers a brightness cap over
  extreme dimming.

### 3.1 How phones actually emit light (Samsung, Xiaomi, OLED/LCD)

**OLED / AMOLED (most modern Samsung, Xiaomi and flagships)**
- Each pixel emits its own light — there is no backlight. The blue subpixel is the least
  efficient, so panels often boost blue or enlarge the blue subpixel; the emitted spectrum
  has narrow peaks with the blue peak around **~450–460 nm**.
- Brightness is controlled two ways:
  - **PWM (pulse-width modulation):** pixels switch fully on/off rapidly; brightness is the
    duty cycle. For pure PWM the percent flicker is effectively 100 %, and at low brightness
    the off-time is longer, so flicker is most noticeable in dim rooms.
  - **DC dimming:** lowers the current/voltage to each pixel; no flicker, but can shift
    colour/contrast at low levels. Often used only at high brightness.
- Vendors:
  - **Samsung:** AMOLED PWM was ~240 Hz for years and ~492 Hz on the Galaxy S24; the
    Galaxy S26 is reported at ~240–480 Hz with **no DC-like/flicker-reduction option**.
    Built-in tools: **Eye Comfort Shield** (adjustable blue-light filter), **Extra dim**,
    and **Dark mode**.
  - **Xiaomi / Redmi:** dual dimming — **DC dimming at high brightness + high-frequency PWM
    at low brightness** (1920 Hz on Xiaomi 14/15 and Redmi Note 14 Pro, 2160 Hz on MIX Flip,
    up to 3840 Hz on Xiaomi 17T). Built-in **Reading mode** (Classic/Paper/Cycle) plus
    TÜV Rheinland Low Blue Light / Flicker Free / Circadian Friendly certifications.
- **LCD (budget phones):** LED backlight + colour filters; blue peak ≈ 450 nm from the
  backlight; usually PWM only at low brightness and DC-like at higher brightness.

**Why this matters for a software filter**
- A third-party overlay **cannot change the panel's PWM frequency or DC mode**. It can only
  change the light that reaches the eye.
- **Prefer overlay dimming over lowering system brightness** on PWM OLEDs (especially
  Samsung at low brightness). Lowering system brightness increases PWM off-time (deeper,
  more visible flicker); a black overlay scrim dims the light while keeping the panel's duty
  cycle high, so the panel itself flickers less. This is a core reason the app dims with an
  overlay rather than forcing system brightness down.
- Warm tint cuts the blue peak (~450–460 nm) reaching the eye. Because the OLED blue peak is
  narrow, a modest warm tint is effective there while largely preserving red/green.
- On OLED, black pixels are off, so **dark mode + the filter** is the most light-efficient
  combination for evening use.
- The app cannot measure a panel's PWM or spectrum, so it gives guidance (keep brightness in
  the DC/high region, avoid very low brightness at night) rather than claiming hardware
  control.

**References**
- AAO, *Should You Be Worried About Blue Light?* (2021)
- Singh et al., *Blue-light filtering spectacle lenses…*, Cochrane Database Syst Rev (2023)
- *Blue Light Exposure: Ocular Hazards and Prevention — A Narrative Review*, Ophthalmol Ther (2023)
- *Recommendations for daytime, evening, and nighttime indoor light exposure…*, PMC (2017)
- *Interventions to reduce short-wavelength ("blue") light exposure at night…*, SLEEP Advances (2020)
- IEEE Std 1789-2015, *Recommended Practices for Modulating Current in High-Brightness LEDs…*
- *The Effect of a Screen Protector on Blue Light Intensity…*, Middle East Afr J Ophthalmol (2020)

---

## 4. Eye-protection calculations

The app converts a target color temperature into an overlay color, then blends it over the
screen with an alpha value. The math below is what the code uses.

### 4.1 Color temperature → RGB (Tanner Helland approximation)

For a target CCT `T` in kelvin, let `t = T / 100`:

```
R = 255                                        if t <= 66
    329.698727446 * (t - 60)^-0.1332047592     if t >  66

G = 99.4708025861 * ln(t) - 161.1195681661     if t <= 66
    288.1221695283 * (t - 60)^-0.0755148492    if t >  66

B = 255                                        if t >= 66
    0                                          if t <= 19
    138.5177312231 * ln(t - 10) - 305.0447927307  otherwise
```

Clamp each channel to `[0, 255]`.

Worked examples:

| CCT | RGB | Blue channel `C_B` |
|----:|-----|-------------------:|
| 6500 K | (255, 249, 253) | 253 |
| 4500 K | (255, 218, 187) | 187 |
| 3400 K | (255, 190, 135) | 135 |
| 2700 K | (255, 167, 87)  | 87  |

### 4.2 Blue reduction from alpha compositing

A translucent overlay is alpha-blended over the content:

```
out = (1 - a) * src + a * C
```

For a white pixel (`src = 255`), the fraction of blue removed is:

```
blueReduction = 1 - out_B / 255 = a * (1 - C_B / 255)
```

Solving for the alpha needed to reach a target reduction `r`:

```
a = r / (1 - C_B / 255)
```

Example — Night profile at 2700 K (`C_B = 87`):

```
a = 0.40 / (1 - 87/255) = 0.40 / 0.6588 ≈ 0.607   → ~40 % blue reduction
a = 0.30 / 0.6588                               ≈ 0.455   → ~30 % blue reduction
```

### 4.3 Brightness / dimming

A black scrim with alpha `d` multiplies luminance by `(1 - d)`:

```
out = (1 - d) * src
```

So `d = 0.20` means the screen is shown at ~80 % of its normal brightness. Combined with the
warm tint the total light reaching the eye is:

```
out = (1 - d) * [ (1 - a) * src + a * C ]
```

### 4.4 Melanopic EDI (research estimate, not an app measurement)

For an ideal small, uniformly bright screen facing the eye, a first-order geometric estimate
of vertical illuminance is:

```
E_eye ≈ L * A / d²
```

where `L` is measured screen luminance (cd/m²), `A` is emitting area (m²), and `d` is
viewing distance (m). This ignores viewing angle, reflections, room light and non-uniform
screen content. For example, `L = 200 cd/m²`, `A = 0.012 m²`, and `d = 0.30 m`
give approximately **26.7 lux** at the eye under those idealized assumptions.

Converting that value to melanopic EDI requires the display's spectral power distribution
and the melanopic daylight efficacy ratio. A colour-temperature-to-RGB approximation is not
a measurement of that spectrum, and the app does not measure screen luminance or spectral
output. Therefore this repository does **not** calculate or measure mEDI; any mEDI value
would be illustrative only and must not be presented as a measured exposure or a guaranteed
evening-light target.

Illuminance from a small source falls approximately with `1/d²`, so holding the phone farther
away generally reduces eye illuminance. Actual exposure depends on panel output, content,
viewing geometry, ambient light and the device's display characteristics.

### 4.5 Flicker thresholds (IEEE Std 1789-2015)

```
percentFlicker = (Max - Min) / (Max + Min) * 100 %
low-risk      : percentFlicker <= 0.08   * f
no-effect     : percentFlicker <= 0.0333 * f
```

For 100 % modulation (typical PWM), this gives `f > 1.25 kHz` (low risk) and `f ≥ 3 kHz`
(no observable effect). A software overlay cannot change the panel's PWM; the app keeps
brightness above extreme dimming to avoid making flicker more noticeable. On PWM panels
(Samsung ~240–480 Hz) the app dims via the overlay scrim, which keeps the panel's duty cycle
high; on Xiaomi panels (DC at high brightness, 1920–3840 Hz PWM at low) the user should keep
system brightness in the DC region and let the overlay handle dimming. See §3.1.

### 4.6 Default profile parameters

| Profile | CCT | Tint alpha `a` | Dim alpha `d` | Blue reduction* |
|---|---:|---:|---:|---:|
| **Day** | 4500 K | 0.20 | 0.05 | ≈ 5 % |
| **Night** | 2700 K | 0.55 | 0.40 | ≈ 36 % |

\* For white content, before accounting for the Android 12+ window-level opacity cap,
computed with §4.2. These are compositing estimates, not measured spectral reductions.
The app does not measure panel luminance, spectral output, PWM frequency or mEDI.

---

## 5. How the filter is implemented

### 5.1 Permission

System-wide overlays need the "Display over other apps" permission:

```xml
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
```

Runtime check: `Settings.canDrawOverlays(context)`; request via
`Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)`.

### 5.2 The overlay window

A foreground service adds a full-screen view through `WindowManager`:

```kotlin
val params = WindowManager.LayoutParams(
    WindowManager.LayoutParams.MATCH_PARENT,
    WindowManager.LayoutParams.MATCH_PARENT,
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
    PixelFormat.TRANSLUCENT
).apply {
    gravity = Gravity.TOP or Gravity.START
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        // draw into the status/nav bar insets → true full-UI coverage
        fitInsetsTypes = 0
    }
}
windowManager.addView(overlayView, params)
```

`FLAG_NOT_TOUCHABLE` requests touch pass-through, but Android 12+ also checks the overlay window's opacity. The service explicitly sets `LayoutParams.alpha = 0.8`, the documented default maximum obscuring opacity for a single overlay, to reduce rejected pass-through touches. This slightly limits the maximum effective filter strength.

This does **not** override apps that deliberately block the overlay permission itself (common in some banking, payment, authentication and system permission screens). For apps that object to an active overlay, the optional AccessibilityService can pause the filter in user-selected apps. Enable **Screen Filter App Monitor** in Android Accessibility settings, then select apps under **Choose apps to pause filter in**. The service listens only for window/app-change events (`canRetrieveWindowContent=false`); it does not read screen text or interact with apps. Accessibility access is optional and must be enabled by the user.

`FLAG_LAYOUT_IN_SCREEN` + `fitInsetsTypes = 0` extend the tint under the system bars.

### 5.3 Drawing the tint

`OverlayView.onDraw` applies the warm tint first, then the dim scrim, so the result is
`(1 - d) * [(1 - a) * src + a * C]`:

```java
@Override
protected void onDraw(Canvas canvas) {
    if (tintAlpha > 0f) {
        paint.setColor(Color.argb((int) (tintAlpha * 255f), r, g, b));
        canvas.drawPaint(paint);
    }
    if (dimAlpha > 0f) {
        paint.setColor(Color.argb((int) (dimAlpha * 255f), 0, 0, 0));
        canvas.drawPaint(paint);
    }
}
```

`r, g, b` come from the CCT → RGB conversion (§4.1). This single view is cheap to draw and
does not allocate per frame.

### 5.4 Keeping the service alive

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<service
    android:name=".FilterService"
    android:exported="false"
    android:foregroundServiceType="specialUse">
    <property
        android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
        android:value="screen tint overlay" />
</service>
```

The service calls `startForeground()` with a low-priority notification. On Android 14+ the
`specialUse` type and property are required.

### 5.5 Persistence ("stays until changed")

`FilterSettings` stores `enabled`, `mode` (`DAY`/`NIGHT`), `tintAlpha` and `dimAlpha` in
`SharedPreferences`. A `BootReceiver` re-starts the service after reboot **only if** the user
left it enabled. The toggle in the UI writes the state and starts/stops the service.

### 5.6 Day / Night profiles

`FilterSettings.mode` selects the parameter set from §4.6. The user can still fine-tune the
tint and dim sliders; switching profile resets them to that profile's defaults.

---

## 6. Architecture

```
app/src/main/
├── AndroidManifest.xml
├── java/com/andromyth/screenfilter/
│   ├── MainActivity.java     # toggle, profile selector, sliders, permission flow
│   ├── FilterService.java    # foreground service + overlay window lifecycle
│   ├── OverlayView.java      # custom View that draws warm tint + dim scrim
│   ├── FilterSettings.java   # persisted settings + CCT→RGB math + profile defaults
│   └── BootReceiver.java     # restore filter after reboot when enabled
└── res/
    ├── layout/activity_main.xml
    ├── values/strings.xml
    ├── values/themes.xml
    └── drawable/…
```

Data flow:

```
MainActivity ──writes──▶ FilterSettings (SharedPreferences)
     │                         │
     │ start/stop              │ read
     ▼                         ▼
AppMonitorService ──foreground package──▶ FilterSettings exclusions
     │                                      │
     └── triggers update ───────────────────┘
FilterService ───────────▶ OverlayView (CCT→RGB, alpha)
     │
     └── WindowManager.addView(TYPE_APPLICATION_OVERLAY)
```

---

## 7. Build and run

Built and verified with:

- JDK 17
- Android SDK platform `android-36` (build-tools 36)
- Gradle 9.6.0, Android Gradle Plugin 9.5.3
- Java (no AndroidX / no Kotlin dependencies)

Build:

```bash
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Install:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

First run:

1. Tap **Grant overlay permission** and allow "Display over other apps".
2. Turn the filter **on**.
3. Pick **Day** or **Night** and adjust the tint / brightness sliders.
4. The filter stays on until you turn it off.
5. Optional: enable **Screen Filter App Monitor** in Android Accessibility settings, then choose apps where the filter should pause. Disable the accessibility service at any time to stop app monitoring.

---

## 8. Roadmap

- [x] Research + design + calculations
- [x] Mobile display-emission research (Samsung/Xiaomi OLED, PWM/DC)
- [x] Overlay service + full-UI tint
- [x] Manual persistent toggle + boot restore
- [x] Day / Night profiles + sliders
- [x] Optional per-app filter suspension via AccessibilityService
- [ ] Ambient-light auto tuning (optional, off by default — activation stays manual)
- [ ] Close-range distance reminder / guidance
- [ ] Flicker-safe minimum brightness
- [ ] On-device validation (subjective comfort + lux / mEDI / CCT measurements)
- [x] Release build + signed APK (permanent keystore)

---

## 9. Signing (permanent key)

Every build is signed with a committed, long-lived keystore so future rebuilds keep the same
signature and can update an installed copy in place.

| | |
|---|---|
| Keystore | `keystore/screen-filter-release.jks` |
| Alias | `screenfilter` |
| Store / key password | `ScreenFilterKey2026` |
| Validity | 100 years (until 2126) |
| Certificate SHA-256 | `92:34:4c:40:3f:32:de:0f:b3:c9:e0:22:32:0c:68:c6:aa:f0:fe:60:0a:d0:31:eb:6d:db:b2:e1:d7:ae:fa:94` |

`keystore.properties` holds the credentials and is read by `app/build.gradle.kts`, which signs
**both** `debug` and `release` builds with this key.

> **Security note:** the keystore and password are committed to this repository, so they are
> public. That is acceptable for a personal/sideloaded app, but do **not** use this key for a
> Play Store release you care about — anyone with repo access could sign an update.

If the key is ever changed, the new APK will not install over the old one until the old app
is uninstalled (signature mismatch).
