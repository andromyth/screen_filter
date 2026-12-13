package com.andromyth.screenfilter;

import android.content.Context;
import android.content.SharedPreferences;

public final class FilterSettings {
    public enum Mode { DAY, NIGHT }

    private static final String PREFS = "screen_filter_prefs";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_MODE = "mode";
    private static final String KEY_TINT = "tint_alpha";
    private static final String KEY_DIM = "dim_alpha";
    private static final String KEY_EXCLUDED_PACKAGES = "excluded_packages";
    private static final String KEY_FOREGROUND_PACKAGE = "foreground_package";

    public static final int DAY_CCT = 4500;
    public static final int NIGHT_CCT = 2700;
    public static final float DAY_TINT = 0.20f;
    public static final float DAY_DIM = 0.05f;
    public static final float NIGHT_TINT = 0.55f;
    public static final float NIGHT_DIM = 0.40f;

    private FilterSettings() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context c) {
        return prefs(c).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context c, boolean v) {
        prefs(c).edit().putBoolean(KEY_ENABLED, v).apply();
    }

    public static java.util.Set<String> getExcludedPackages(Context c) {
        java.util.Set<String> stored = prefs(c).getStringSet(KEY_EXCLUDED_PACKAGES,
                java.util.Collections.emptySet());
        return new java.util.HashSet<>(stored);
    }

    public static void setExcludedPackages(Context c, java.util.Set<String> packages) {
        prefs(c).edit().putStringSet(KEY_EXCLUDED_PACKAGES,
                new java.util.HashSet<>(packages)).apply();
    }

    public static boolean isPackageExcluded(Context c, String packageName) {
        return packageName != null && getExcludedPackages(c).contains(packageName);
    }

    public static void setForegroundPackage(Context c, String packageName) {
        prefs(c).edit().putString(KEY_FOREGROUND_PACKAGE, packageName).apply();
    }

    public static String getForegroundPackage(Context c) {
        return prefs(c).getString(KEY_FOREGROUND_PACKAGE, null);
    }

    public static Mode getMode(Context c) {
        String s = prefs(c).getString(KEY_MODE, Mode.DAY.name());
        try {
            return Mode.valueOf(s);
        } catch (Exception e) {
            return Mode.DAY;
        }
    }

    public static void setMode(Context c, Mode m) {
        prefs(c).edit().putString(KEY_MODE, m.name()).apply();
    }

    public static float getTintAlpha(Context c) {
        return prefs(c).getFloat(KEY_TINT, defaultTint(getMode(c)));
    }

    public static float getDimAlpha(Context c) {
        return prefs(c).getFloat(KEY_DIM, defaultDim(getMode(c)));
    }

    public static void setTintAlpha(Context c, float v) {
        prefs(c).edit().putFloat(KEY_TINT, clamp(v)).apply();
    }

    public static void setDimAlpha(Context c, float v) {
        prefs(c).edit().putFloat(KEY_DIM, clamp(v)).apply();
    }

    public static void resetToModeDefaults(Context c, Mode m) {
        prefs(c).edit()
                .putString(KEY_MODE, m.name())
                .putFloat(KEY_TINT, defaultTint(m))
                .putFloat(KEY_DIM, defaultDim(m))
                .apply();
    }

    public static int cct(Context c) {
        return getMode(c) == Mode.NIGHT ? NIGHT_CCT : DAY_CCT;
    }

    public static float defaultTint(Mode m) {
        return m == Mode.NIGHT ? NIGHT_TINT : DAY_TINT;
    }

    public static float defaultDim(Mode m) {
        return m == Mode.NIGHT ? NIGHT_DIM : DAY_DIM;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** Tanner Helland approximation. Returns r,g,b each in 0..255. */
    public static int[] cctToRgb(int kelvin) {
        double t = kelvin / 100.0;
        double r;
        double g;
        double b;

        if (t <= 66) {
            r = 255;
        } else {
            r = 329.698727446 * Math.pow(t - 60, -0.1332047592);
        }

        if (t <= 66) {
            g = 99.4708025861 * Math.log(t) - 161.1195681661;
        } else {
            g = 288.1221695283 * Math.pow(t - 60, -0.0755148492);
        }

        if (t >= 66) {
            b = 255;
        } else if (t <= 19) {
            b = 0;
        } else {
            b = 138.5177312231 * Math.log(t - 10) - 305.0447927307;
        }

        return new int[]{clamp255(r), clamp255(g), clamp255(b)};
    }

    private static int clamp255(double v) {
        return (int) Math.round(Math.max(0.0, Math.min(255.0, v)));
    }
}
