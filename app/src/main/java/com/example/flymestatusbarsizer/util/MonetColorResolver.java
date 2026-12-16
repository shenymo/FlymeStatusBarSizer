package com.example.flymestatusbarsizer.util;

import android.content.Context;
import android.os.Build;

import androidx.annotation.RequiresApi;

/**
 * Encodes and resolves Android 12+ (API 31+) Material You / Monet dynamic color tokens
 * inside the same 32-bit int color preference slots used by fixed RGB colors.
 *
 * Fixed RGB colors use alpha 0xFF (or 0x00 for legacy values).
 * Monet dynamic tokens use high word 0xFE00: 0xFE00_GG_TT, where GG is palette group (0..4)
 * and TT is tone index (0..9 -> 50..900).
 */
public final class MonetColorResolver {
    private static final int MONET_PREFIX = 0xFE000000;
    private static final int MONET_PREFIX_MASK = 0xFFFF0000;

    public static final int GROUP_ACCENT1 = 0;
    public static final int GROUP_ACCENT2 = 1;
    public static final int GROUP_ACCENT3 = 2;
    public static final int GROUP_NEUTRAL1 = 3;
    public static final int GROUP_NEUTRAL2 = 4;

    public static final int GROUP_COUNT = 5;
    public static final int[] TONES = {50, 100, 200, 300, 400, 500, 600, 700, 800, 900};
    public static final String[] GROUP_CODES = {"A1", "A2", "A3", "N1", "N2"};

    private static final int[][] SYSTEM_RES_IDS = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ? buildSystemResIds() : null;

    private MonetColorResolver() {
    }

    public static boolean isSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SYSTEM_RES_IDS != null;
    }

    public static boolean isMonetColor(int storedValue) {
        if ((storedValue & MONET_PREFIX_MASK) != MONET_PREFIX) {
            return false;
        }
        int group = getGroupIndex(storedValue);
        int tone = getToneIndex(storedValue);
        return group >= 0 && group < GROUP_COUNT && tone >= 0 && tone < TONES.length;
    }

    public static int encode(int groupIndex, int toneIndex) {
        int g = Math.max(0, Math.min(GROUP_COUNT - 1, groupIndex));
        int t = Math.max(0, Math.min(TONES.length - 1, toneIndex));
        return MONET_PREFIX | (g << 8) | t;
    }

    public static int getGroupIndex(int storedValue) {
        return (storedValue >>> 8) & 0xFF;
    }

    public static int getToneIndex(int storedValue) {
        return storedValue & 0xFF;
    }

    public static int resolveRgb(Context context, int storedValue, int fallbackRgb) {
        if (!isMonetColor(storedValue)) {
            return storedValue & 0x00FFFFFF;
        }
        if (context == null || !isSupported()) {
            return fallbackRgb & 0x00FFFFFF;
        }
        int group = getGroupIndex(storedValue);
        int tone = getToneIndex(storedValue);
        try {
            return context.getColor(SYSTEM_RES_IDS[group][tone]) & 0x00FFFFFF;
        } catch (Throwable ignored) {
            return fallbackRgb & 0x00FFFFFF;
        }
    }

    public static int resolveOpaqueColor(Context context, int storedValue, int fallbackRgb) {
        return 0xFF000000 | resolveRgb(context, storedValue, fallbackRgb);
    }

    public static String formatBadge(int storedValue) {
        if (!isMonetColor(storedValue)) {
            return "";
        }
        int group = getGroupIndex(storedValue);
        int tone = getToneIndex(storedValue);
        return "Monet " + GROUP_CODES[group] + "-" + TONES[tone];
    }

    /**
     * Returns a lightweight fingerprint of the current system Monet palette so callers can
     * detect wallpaper-driven dynamic color updates on configuration changes.
     */
    public static int readSignature(Context context) {
        if (context == null || !isSupported()) {
            return 0;
        }
        try {
            int a1 = context.getColor(SYSTEM_RES_IDS[GROUP_ACCENT1][5]);
            int a2 = context.getColor(SYSTEM_RES_IDS[GROUP_ACCENT2][5]);
            int a3 = context.getColor(SYSTEM_RES_IDS[GROUP_ACCENT3][5]);
            int n1 = context.getColor(SYSTEM_RES_IDS[GROUP_NEUTRAL1][5]);
            return (a1 * 31) ^ (a2 * 17) ^ (a3 * 13) ^ n1;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private static int[][] buildSystemResIds() {
        return new int[][]{
                {
                        android.R.color.system_accent1_50,
                        android.R.color.system_accent1_100,
                        android.R.color.system_accent1_200,
                        android.R.color.system_accent1_300,
                        android.R.color.system_accent1_400,
                        android.R.color.system_accent1_500,
                        android.R.color.system_accent1_600,
                        android.R.color.system_accent1_700,
                        android.R.color.system_accent1_800,
                        android.R.color.system_accent1_900
                },
                {
                        android.R.color.system_accent2_50,
                        android.R.color.system_accent2_100,
                        android.R.color.system_accent2_200,
                        android.R.color.system_accent2_300,
                        android.R.color.system_accent2_400,
                        android.R.color.system_accent2_500,
                        android.R.color.system_accent2_600,
                        android.R.color.system_accent2_700,
                        android.R.color.system_accent2_800,
                        android.R.color.system_accent2_900
                },
                {
                        android.R.color.system_accent3_50,
                        android.R.color.system_accent3_100,
                        android.R.color.system_accent3_200,
                        android.R.color.system_accent3_300,
                        android.R.color.system_accent3_400,
                        android.R.color.system_accent3_500,
                        android.R.color.system_accent3_600,
                        android.R.color.system_accent3_700,
                        android.R.color.system_accent3_800,
                        android.R.color.system_accent3_900
                },
                {
                        android.R.color.system_neutral1_50,
                        android.R.color.system_neutral1_100,
                        android.R.color.system_neutral1_200,
                        android.R.color.system_neutral1_300,
                        android.R.color.system_neutral1_400,
                        android.R.color.system_neutral1_500,
                        android.R.color.system_neutral1_600,
                        android.R.color.system_neutral1_700,
                        android.R.color.system_neutral1_800,
                        android.R.color.system_neutral1_900
                },
                {
                        android.R.color.system_neutral2_50,
                        android.R.color.system_neutral2_100,
                        android.R.color.system_neutral2_200,
                        android.R.color.system_neutral2_300,
                        android.R.color.system_neutral2_400,
                        android.R.color.system_neutral2_500,
                        android.R.color.system_neutral2_600,
                        android.R.color.system_neutral2_700,
                        android.R.color.system_neutral2_800,
                        android.R.color.system_neutral2_900
                }
        };
    }
}
