package com.example.flymestatusbarsizer.feature.signal;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.statusbar.IconMetrics;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.HashMap;

public final class SignalPreviewPainter {
    public static final int MOBILE_TYPE_BADGE_NONE = 0;
    public static final int MOBILE_TYPE_BADGE_5G = 1;
    public static final int MOBILE_TYPE_BADGE_5GA = 2;
    public static final int MOBILE_TYPE_BADGE_CUSTOM = 3;
    private static final int DEFAULT_SIGNAL_LEVEL = 4;
    private static final int SIGNAL_DRAW_ALPHA = 224;
    private static final float INACTIVE_SIGNAL_ALPHA_RATIO = 0.3f;
    private static final float SIGNAL_ASPECT_RATIO = 1.5f;
    private static final float SIGNAL_BAR_GAP_RATIO = 0.08f;
    private static volatile float[] barHeightRatios = new float[]{
            SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT / 100f,
            SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT / 100f,
            SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT / 100f, 1f};
    private static volatile float barCornerRatio =
            SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT / 100f;
    private static volatile float dotCornerRatio =
            SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT / 100f;
    private static final float MOBILE_TYPE_GAP_RATIO = 0.07f;
    private static final float MOBILE_TYPE_5GA_TRAILING_PADDING_RATIO = 0.08f;
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint BADGE_TEXT_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint BADGE_SUBSCRIPT_TEXT_PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF BAR = new RectF();
    private static final RectF DOT = new RectF();
    private static final IconMetrics.VisualCanvas VISUAL_CANVAS = new IconMetrics.VisualCanvas();
    private static final RectF SHIFTED_SIGNAL_BOUNDS = new RectF();
    private static final RectF SIGNAL_BOX = new RectF();
    private static final Rect BADGE_MAIN_TEXT_BOUNDS = new Rect();
    private static final Rect BADGE_SUB_TEXT_BOUNDS = new Rect();
    private static final RectF MOBILE_TYPE_BOX = new RectF();
    private static final HashMap<Long, MobileTypeTextLayoutMetrics> MOBILE_TYPE_LAYOUT_CACHE =
            new HashMap<>();
    private static final HashMap<Integer, Typeface> MOBILE_TYPE_TYPEFACE_CACHE = new HashMap<>();

    static {
        BADGE_TEXT_PAINT.setStyle(Paint.Style.FILL);
        BADGE_TEXT_PAINT.setTextAlign(Paint.Align.LEFT);
        BADGE_SUBSCRIPT_TEXT_PAINT.setStyle(Paint.Style.FILL);
        BADGE_SUBSCRIPT_TEXT_PAINT.setTextAlign(Paint.Align.LEFT);
    }

    private SignalPreviewPainter() {
    }

    public static void configureStyle(ModuleConfig config) {
        if (config == null) return;
        barHeightRatios = new float[]{percentToRatio(config.signalBar1HeightPercent),
                percentToRatio(config.signalBar2HeightPercent),
                percentToRatio(config.signalBar3HeightPercent), 1f};
        barCornerRatio = percentToRatio(config.signalBarCornerRadiusPercent);
        dotCornerRatio = percentToRatio(config.signalDotCornerRadiusPercent);
    }

    public static boolean isClassicStylePreferenceKey(String key) {
        return SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT.equals(key)
                || SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT.equals(key)
                || SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT.equals(key)
                || SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT.equals(key)
                || SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT.equals(key);
    }

    public static void applyClassicStylePreferences(ModuleConfig config,
                                                     SharedPreferences prefs) {
        if (config == null || prefs == null) return;
        config.signalBar1HeightPercent = SettingsStore.readInt(prefs,
                SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT);
        config.signalBar2HeightPercent = SettingsStore.readInt(prefs,
                SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT);
        config.signalBar3HeightPercent = SettingsStore.readInt(prefs,
                SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT);
        config.signalBarCornerRadiusPercent = SettingsStore.readInt(prefs,
                SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT);
        config.signalDotCornerRadiusPercent = SettingsStore.readInt(prefs,
                SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT);
    }

    private static float percentToRatio(int percent) {
        return Math.max(0, Math.min(100, percent)) / 100f;
    }

    static void drawSingleSim(Canvas canvas, Rect bounds, int color) {
        drawSingleSim(canvas, bounds, color, null, MOBILE_TYPE_BADGE_NONE, DEFAULT_SIGNAL_LEVEL);
    }

    static void drawSingleSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter) {
        drawSingleSim(canvas, bounds, color, colorFilter, MOBILE_TYPE_BADGE_NONE, DEFAULT_SIGNAL_LEVEL);
    }

    static void drawSingleSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                              int mobileTypeBadge) {
        drawSingleSim(canvas, bounds, color, colorFilter, mobileTypeBadge, DEFAULT_SIGNAL_LEVEL);
    }

    static void drawSingleSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                              int mobileTypeBadge, int signalLevel) {
        drawSingleSim(canvas, bounds, color, colorFilter, mobileTypeBadge, signalLevel, 0, 0);
    }

    public static void drawSingleSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                              int mobileTypeBadge, int signalLevel, float signalYOffsetPx,
                              float badgeYOffsetPx) {
        drawSingleSim(canvas, bounds, color, colorFilter, mobileTypeBadge, signalLevel,
                signalYOffsetPx, badgeYOffsetPx, null);
    }

    static void drawSingleSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                              int mobileTypeBadge, int signalLevel, float signalYOffsetPx,
                              float badgeYOffsetPx, String mobileTypeBadgeText) {
        drawSingleSim(canvas, bounds, color, colorFilter, mobileTypeBadge, signalLevel,
                signalYOffsetPx, badgeYOffsetPx, mobileTypeBadgeText, null);
    }

    public static void drawSingleSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                              int mobileTypeBadge, int signalLevel, float signalYOffsetPx,
                              float badgeYOffsetPx, String mobileTypeBadgeText, SignalIconPack pack) {
        drawSignal(canvas, bounds, false, color, colorFilter, mobileTypeBadge,
                signalLevel, signalLevel, signalYOffsetPx, badgeYOffsetPx,
                mobileTypeBadgeText, pack);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color) {
        drawMergedDualSim(canvas, bounds, color, null, MOBILE_TYPE_BADGE_NONE, DEFAULT_SIGNAL_LEVEL);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color,
                                  int primarySignalLevel, int secondarySignalLevel) {
        drawMergedDualSim(canvas, bounds, color, null, MOBILE_TYPE_BADGE_NONE,
                primarySignalLevel, secondarySignalLevel);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter) {
        drawMergedDualSim(canvas, bounds, color, colorFilter, MOBILE_TYPE_BADGE_NONE, DEFAULT_SIGNAL_LEVEL);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                                  int mobileTypeBadge) {
        drawMergedDualSim(canvas, bounds, color, colorFilter, mobileTypeBadge, DEFAULT_SIGNAL_LEVEL);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                                  int mobileTypeBadge, int signalLevel) {
        drawMergedDualSim(canvas, bounds, color, colorFilter, mobileTypeBadge,
                signalLevel, signalLevel);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                                  int mobileTypeBadge, int primarySignalLevel,
                                  int secondarySignalLevel) {
        drawMergedDualSim(canvas, bounds, color, colorFilter, mobileTypeBadge,
                primarySignalLevel, secondarySignalLevel, 0, 0);
    }

    public static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                                  int mobileTypeBadge, int primarySignalLevel,
                                  int secondarySignalLevel, float signalYOffsetPx,
                                  float badgeYOffsetPx) {
        drawMergedDualSim(canvas, bounds, color, colorFilter, mobileTypeBadge,
                primarySignalLevel, secondarySignalLevel, signalYOffsetPx, badgeYOffsetPx, null);
    }

    static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                                  int mobileTypeBadge, int primarySignalLevel,
                                  int secondarySignalLevel, float signalYOffsetPx,
                                  float badgeYOffsetPx, String mobileTypeBadgeText) {
        drawMergedDualSim(canvas, bounds, color, colorFilter, mobileTypeBadge,
                primarySignalLevel, secondarySignalLevel, signalYOffsetPx, badgeYOffsetPx,
                mobileTypeBadgeText, null);
    }

    public static void drawMergedDualSim(Canvas canvas, Rect bounds, int color, ColorFilter colorFilter,
                                  int mobileTypeBadge, int primarySignalLevel,
                                  int secondarySignalLevel, float signalYOffsetPx,
                                  float badgeYOffsetPx, String mobileTypeBadgeText,
                                  SignalIconPack pack) {
        drawSignal(canvas, bounds, true, color, colorFilter, mobileTypeBadge,
                primarySignalLevel, secondarySignalLevel, signalYOffsetPx, badgeYOffsetPx,
                mobileTypeBadgeText, pack);
    }

    public static int resolveSignalGraphicWidth(int heightPx, boolean mergedDual, SignalIconPack pack) {
        int boxSize = Math.max(1, heightPx);
        if (pack == null) {
            return boxSize;
        }
        float visualHeight = IconMetrics.resolveVisualBandHeight(boxSize);
        float visualWidth = visualHeight * pack.aspectRatio(mergedDual);
        return Math.max(boxSize, (int) Math.ceil(visualWidth));
    }

    static int resolveIntrinsicWidth(int heightPx) {
        return resolveIntrinsicWidth(heightPx, MOBILE_TYPE_BADGE_NONE);
    }

    public static int resolveIntrinsicWidth(int heightPx, int mobileTypeBadge) {
        return resolveIntrinsicWidth(heightPx, mobileTypeBadge, null);
    }

    public static int resolveIntrinsicWidth(int heightPx, int mobileTypeBadge,
                                     String mobileTypeBadgeText) {
        return resolveIntrinsicWidth(heightPx, false, null, mobileTypeBadge, mobileTypeBadgeText);
    }

    public static int resolveIntrinsicWidth(int heightPx, boolean mergedDual, SignalIconPack pack,
                                     int mobileTypeBadge, String mobileTypeBadgeText) {
        int boxSize = Math.max(1, heightPx);
        int graphicWidth = resolveSignalGraphicWidth(boxSize, mergedDual, pack);
        if (mobileTypeBadge == MOBILE_TYPE_BADGE_NONE) {
            return graphicWidth;
        }
        MobileTypeTextLayout layout = createMobileTypeTextLayout(
                boxSize,
                mobileTypeBadge,
                0,
                null,
                mobileTypeBadgeText);
        float totalWidth = graphicWidth + boxSize * MOBILE_TYPE_GAP_RATIO + layout.badgeWidth;
        return Math.max(1, Math.round(totalWidth));
    }

    public static int resolveIntrinsicHeight(int heightPx) {
        return Math.max(1, heightPx);
    }

    public static int withFixedAlpha(int color, int alpha) {
        return (color & 0x00ffffff) | (alpha << 24);
    }

    static int modulateAlpha(int baseAlpha, int appliedAlpha) {
        int clampedBase = Math.max(0, Math.min(baseAlpha, 255));
        int clampedApplied = Math.max(0, Math.min(appliedAlpha, 255));
        if (clampedBase == 0 || clampedApplied == 0) {
            return 0;
        }
        if (clampedBase == 255) {
            return clampedApplied;
        }
        if (clampedApplied == 255) {
            return clampedBase;
        }
        return (clampedBase * clampedApplied + 127) / 255;
    }

    public static int modulateColorAlpha(int color, int appliedAlpha) {
        return withFixedAlpha(color, modulateAlpha((color >>> 24) & 0xff, appliedAlpha));
    }

    private static void drawSignal(Canvas canvas, Rect bounds, boolean mergedDual, int color,
                                   ColorFilter colorFilter, int mobileTypeBadge,
                                   int primarySignalLevel, int secondarySignalLevel,
                                   float signalYOffsetPx, float badgeYOffsetPx,
                                   String mobileTypeBadgeText, SignalIconPack pack) {
        int drawColor = modulateColorAlpha(color, SIGNAL_DRAW_ALPHA);
        int inactiveColor = scaleAlpha(drawColor,
                pack == null ? INACTIVE_SIGNAL_ALPHA_RATIO : pack.inactiveAlpha);
        if (mobileTypeBadge == MOBILE_TYPE_BADGE_NONE) {
            RectF targetBounds = resolveShiftedSignalBounds(bounds, signalYOffsetPx);
            drawSignalGraphic(canvas, targetBounds, mergedDual, drawColor, inactiveColor,
                    colorFilter, primarySignalLevel, secondarySignalLevel, pack);
            return;
        }
        float boxSize = Math.min(bounds.height(), bounds.width());
        if (boxSize <= 0f) {
            return;
        }
        float graphicWidth = resolveSignalGraphicWidth(Math.round(boxSize), mergedDual, pack);
        MobileTypeTextLayout layout = createMobileTypeTextLayout(
                boxSize,
                mobileTypeBadge,
                drawColor,
                colorFilter,
                mobileTypeBadgeText);
        float contentWidth = graphicWidth + boxSize * MOBILE_TYPE_GAP_RATIO + layout.badgeWidth;
        float left = bounds.left + (bounds.width() - contentWidth) / 2f;
        float signalTop = applyVerticalOffset(bounds.top + (bounds.height() - boxSize) / 2f,
                signalYOffsetPx);
        SIGNAL_BOX.set(left, signalTop, left + graphicWidth, signalTop + boxSize);
        drawSignalGraphic(canvas, SIGNAL_BOX, mergedDual, drawColor, inactiveColor,
                colorFilter, primarySignalLevel, secondarySignalLevel, pack);
        float badgeLeft = left + graphicWidth + boxSize * MOBILE_TYPE_GAP_RATIO;
        float badgeTop = applyVerticalOffset(bounds.top + (bounds.height() - boxSize) / 2f,
                badgeYOffsetPx);
        MOBILE_TYPE_BOX.set(badgeLeft, badgeTop, badgeLeft + layout.badgeWidth, badgeTop + boxSize);
        drawMobileTypeBadge(canvas, MOBILE_TYPE_BOX, layout);
    }

    private static void drawSignalGraphic(Canvas canvas, RectF bounds, boolean mergedDual,
                                          int drawColor, int inactiveColor,
                                          ColorFilter colorFilter, int primarySignalLevel,
                                          int secondarySignalLevel, SignalIconPack pack) {
        if (bounds == null || bounds.isEmpty()) {
            return;
        }
        if (pack != null) {
            drawVectorSignal(canvas, bounds, mergedDual, drawColor, inactiveColor,
                    colorFilter, primarySignalLevel, secondarySignalLevel, pack);
            return;
        }
        SignalGeometry geometry = buildGeometry(bounds, mergedDual);
        drawBars(canvas, geometry, drawColor, inactiveColor, colorFilter, primarySignalLevel);
        if (mergedDual) {
            drawDots(canvas, geometry, drawColor, inactiveColor, colorFilter, secondarySignalLevel);
        }
    }

    private static void drawVectorSignal(Canvas canvas, RectF bounds, boolean mergedDual,
                                         int activeColor, int inactiveColor,
                                         ColorFilter colorFilter,
                                         int primarySignalLevel, int secondarySignalLevel,
                                         SignalIconPack pack) {
        RectF vb = pack.visualBounds(mergedDual);
        if (vb == null || vb.isEmpty()) {
            return;
        }
        float visualHeight = IconMetrics.resolveVisualBandHeight(Math.max(1, Math.round(bounds.height())));
        float scale = Math.min(visualHeight / vb.height(), bounds.width() / vb.width());
        if (scale <= 0f || !Float.isFinite(scale)) {
            return;
        }
        float drawnW = vb.width() * scale;
        float drawnH = vb.height() * scale;
        int primary = clampSignalLevel(primarySignalLevel);
        int secondary = clampSignalLevel(secondarySignalLevel);

        int saved = canvas.save();
        canvas.translate(
                bounds.left + (bounds.width() - drawnW) / 2f,
                bounds.top + (bounds.height() - drawnH) / 2f);
        canvas.scale(scale, scale);
        canvas.translate(-vb.left, -vb.top);

        if (pack.mode == SignalIconPack.Mode.BARS) {
            if (!mergedDual) {
                if (pack.singleBackground != null) {
                    pack.singleBackground.drawRaw(canvas, PAINT, activeColor, colorFilter);
                }
                if (primary == 0 && pack.singleEmpty != null) {
                    pack.singleEmpty.drawRaw(canvas, PAINT, activeColor, colorFilter);
                } else if (pack.singleBars != null) {
                    for (int i = 0; i < pack.singleBars.length; i++) {
                        pack.singleBars[i].drawRaw(canvas, PAINT,
                                i < primary ? activeColor : inactiveColor, colorFilter);
                    }
                }
            } else {
                if (pack.dualBackground != null) {
                    pack.dualBackground.drawRaw(canvas, PAINT, activeColor, colorFilter);
                }
                if (primary == 0 && secondary == 0 && pack.dualEmpty != null) {
                    pack.dualEmpty.drawRaw(canvas, PAINT, activeColor, colorFilter);
                } else {
                    if (pack.dualPrimaryBars != null) {
                        for (int i = 0; i < pack.dualPrimaryBars.length; i++) {
                            pack.dualPrimaryBars[i].drawRaw(canvas, PAINT,
                                    i < primary ? activeColor : inactiveColor, colorFilter);
                        }
                    }
                    if (pack.dualSecondaryBars != null) {
                        for (int i = 0; i < pack.dualSecondaryBars.length; i++) {
                            pack.dualSecondaryBars[i].drawRaw(canvas, PAINT,
                                    i < secondary ? activeColor : inactiveColor, colorFilter);
                        }
                    }
                }
            }
        } else {
            if (!mergedDual) {
                if (pack.singleLevels != null) {
                    RingerVectorXml vector = pack.singleLevels[primary];
                    if (vector != null) {
                        vector.drawRaw(canvas, PAINT, activeColor, colorFilter);
                    }
                }
            } else {
                if (pack.dualPrimaryLevels != null) {
                    RingerVectorXml primaryVec = pack.dualPrimaryLevels[primary];
                    if (primaryVec != null) {
                        primaryVec.drawRaw(canvas, PAINT, activeColor, colorFilter);
                    }
                }
                if (pack.dualSecondaryLevels != null) {
                    RingerVectorXml secondaryVec = pack.dualSecondaryLevels[secondary];
                    if (secondaryVec != null) {
                        secondaryVec.drawRaw(canvas, PAINT, activeColor, colorFilter);
                    }
                }
            }
        }

        canvas.restoreToCount(saved);
    }

    private static RectF resolveShiftedSignalBounds(Rect bounds, float signalYOffsetPx) {
        if (bounds == null) {
            SHIFTED_SIGNAL_BOUNDS.setEmpty();
            return SHIFTED_SIGNAL_BOUNDS;
        }
        SHIFTED_SIGNAL_BOUNDS.set(bounds);
        if (signalYOffsetPx != 0f) {
            SHIFTED_SIGNAL_BOUNDS.offset(0, -signalYOffsetPx);
        }
        return SHIFTED_SIGNAL_BOUNDS;
    }

    private static float applyVerticalOffset(float value, float offsetPx) {
        return value - offsetPx;
    }

    private static void drawBars(Canvas canvas, SignalGeometry geometry, int activeColor,
                                 int inactiveColor, ColorFilter colorFilter, int signalLevel) {
        if (geometry == null) {
            return;
        }
        int activeCount = clampSignalLevel(signalLevel);

        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setColorFilter(colorFilter);
        for (int i = 0; i < geometry.heights.length; i++) {
            float height = geometry.heights[i];
            if (height <= 0f) {
                continue;
            }
            // Keep circular corners even on very short bars instead of relying on
            // Canvas to clamp an oversized radius differently on each axis.
            float radius = Math.min(geometry.barWidth, height) * 0.5f * barCornerRatio;
            PAINT.setColor(i < activeCount ? activeColor : inactiveColor);
            float barLeft = geometry.startLeft + i * (geometry.barWidth + geometry.gap);
            float barTop = geometry.baseBottom - height;
            BAR.set(barLeft, barTop, barLeft + geometry.barWidth, geometry.baseBottom);
            canvas.drawRoundRect(BAR, radius, radius, PAINT);
        }
        PAINT.setColorFilter(null);
    }

    private static void drawDots(Canvas canvas, SignalGeometry geometry, int activeColor,
                                 int inactiveColor, ColorFilter colorFilter, int signalLevel) {
        if (geometry == null) {
            return;
        }
        float radius = geometry.barWidth / 2f;
        float centerY = geometry.dotCenterY;
        int activeCount = clampSignalLevel(signalLevel);

        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setColorFilter(colorFilter);
        for (int i = 0; i < 4; i++) {
            PAINT.setColor(i < activeCount ? activeColor : inactiveColor);
            float centerX = geometry.startLeft + i * (geometry.barWidth + geometry.gap)
                    + geometry.barWidth / 2f;
            float dotRadius = radius * dotCornerRatio;
            DOT.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
            canvas.drawRoundRect(DOT, dotRadius, dotRadius, PAINT);
        }
        PAINT.setColorFilter(null);
    }

    private static void drawMobileTypeBadge(Canvas canvas, RectF badgeBounds,
                                            MobileTypeTextLayout layout) {
        if (badgeBounds.isEmpty() || layout == null || layout.badgeType == MOBILE_TYPE_BADGE_NONE) {
            return;
        }
        if (layout.customText != null) {
            float baseline = resolveMobileTypeMainBaseline(badgeBounds);
            canvas.drawText(layout.customText, badgeBounds.left + layout.sidePadding,
                    baseline, BADGE_TEXT_PAINT);
            BADGE_TEXT_PAINT.setColorFilter(null);
        } else if (layout.badgeType == MOBILE_TYPE_BADGE_5GA) {
            drawMobileType5gaText(canvas, badgeBounds, layout);
        } else {
            drawMobileType5gText(canvas, badgeBounds, layout);
        }
    }

    private static void drawMobileType5gText(Canvas canvas, RectF badgeBounds,
                                             MobileTypeTextLayout layout) {
        float mainBaseline = resolveMobileTypeMainBaseline(badgeBounds);
        float startX = badgeBounds.left + layout.sidePadding;
        canvas.drawText("5G", startX, mainBaseline, BADGE_TEXT_PAINT);
        BADGE_TEXT_PAINT.setColorFilter(null);
    }

    private static void drawMobileType5gaText(Canvas canvas, RectF badgeBounds,
                                              MobileTypeTextLayout layout) {
        float startX = badgeBounds.left + layout.sidePadding;
        float mainBaseline = resolveMobileTypeMainBaseline(badgeBounds);
        float commonBottom = mainBaseline + layout.mainBoundsBottom;
        float subBaseline = commonBottom - layout.subBoundsBottom;

        canvas.drawText("5G", startX, mainBaseline, BADGE_TEXT_PAINT);
        canvas.drawText("A", startX + layout.mainWidth + layout.textGap,
                subBaseline, BADGE_SUBSCRIPT_TEXT_PAINT);
        BADGE_TEXT_PAINT.setColorFilter(null);
        BADGE_SUBSCRIPT_TEXT_PAINT.setColorFilter(null);
    }

    private static float resolveMobileTypeTextGap(float signalBoxSize) {
        return signalBoxSize * 0.04f;
    }

    private static float configureMobileTypeMainPaint(MobileTypeTextLayoutMetrics metrics,
                                                      int color, ColorFilter colorFilter) {
        BADGE_TEXT_PAINT.setColor(color);
        BADGE_TEXT_PAINT.setColorFilter(colorFilter);
        BADGE_TEXT_PAINT.setTextSize(metrics.mainTextSize);
        applyMobileTypeTextPaintWeight(BADGE_TEXT_PAINT, metrics.fontWeight);
        BADGE_MAIN_TEXT_BOUNDS.set(
                metrics.mainBoundsLeft,
                metrics.mainBoundsTop,
                metrics.mainBoundsRight,
                metrics.mainBoundsBottom);
        return metrics.mainWidth;
    }

    private static float configureMobileTypeSubPaint(MobileTypeTextLayoutMetrics metrics,
                                                     int color, ColorFilter colorFilter) {
        BADGE_SUBSCRIPT_TEXT_PAINT.setColor(color);
        BADGE_SUBSCRIPT_TEXT_PAINT.setColorFilter(colorFilter);
        BADGE_SUBSCRIPT_TEXT_PAINT.setTextSize(metrics.subTextSize);
        applyMobileTypeTextPaintWeight(BADGE_SUBSCRIPT_TEXT_PAINT, metrics.fontWeight);
        BADGE_SUB_TEXT_BOUNDS.set(
                metrics.subBoundsLeft,
                metrics.subBoundsTop,
                metrics.subBoundsRight,
                metrics.subBoundsBottom);
        return metrics.subWidth;
    }

    private static float resolveMobileTypeMainBaseline(RectF badgeBounds) {
        return badgeBounds.centerY()
                - (BADGE_MAIN_TEXT_BOUNDS.top + BADGE_MAIN_TEXT_BOUNDS.bottom) / 2f;
    }

    private static MobileTypeTextLayout createMobileTypeTextLayout(float signalBoxSize,
                                                                   int badgeType,
                                                                   int color,
                                                                   ColorFilter colorFilter,
                                                                   String badgeText) {
        MobileTypeTextLayout layout = new MobileTypeTextLayout();
        MobileTypeTextLayoutMetrics metrics = resolveMobileTypeTextLayoutMetrics(
                signalBoxSize,
                badgeType,
                badgeText);
        layout.badgeType = badgeType;
        layout.customText = metrics.customText;
        layout.textGap = metrics.textGap;
        layout.mainWidth = configureMobileTypeMainPaint(metrics, color, colorFilter);
        layout.mainHeight = metrics.mainHeight;
        layout.subWidth = badgeType == MOBILE_TYPE_BADGE_5GA && layout.customText == null
                ? configureMobileTypeSubPaint(metrics, color, colorFilter)
                : metrics.subWidth;
        layout.mainBoundsBottom = metrics.mainBoundsBottom;
        layout.subBoundsBottom = metrics.subBoundsBottom;
        layout.sidePadding = metrics.sidePadding;
        layout.badgeWidth = metrics.badgeWidth;
        return layout;
    }

    private static int clampSignalLevel(int signalLevel) {
        if (signalLevel <= 0) {
            return 0;
        }
        return Math.min(signalLevel, 4);
    }

    private static int scaleAlpha(int color, float ratio) {
        int alpha = (color >>> 24) & 0xff;
        int scaledAlpha = Math.max(0, Math.min(255, Math.round(alpha * ratio)));
        return (color & 0x00ffffff) | (scaledAlpha << 24);
    }

    private static void applyMobileTypeTextPaintWeight(Paint paint, int fontWeight) {
        if (paint == null) {
            return;
        }
        Typeface typeface = MOBILE_TYPE_TYPEFACE_CACHE.get(fontWeight);
        if (typeface == null) {
            try {
                typeface = Typeface.create(Typeface.SANS_SERIF, fontWeight, false);
            } catch (Throwable ignored) {
                typeface = Typeface.defaultFromStyle(
                        fontWeight >= 600 ? Typeface.BOLD : Typeface.NORMAL);
            }
            if (typeface != null) {
                MOBILE_TYPE_TYPEFACE_CACHE.put(fontWeight, typeface);
            }
        }
        if (typeface != null) {
            paint.setTypeface(typeface);
        }
        paint.setFakeBoldText(fontWeight >= 600);
    }

    private static MobileTypeTextLayoutMetrics resolveMobileTypeTextLayoutMetrics(
            float signalBoxSize, int badgeType, String badgeText) {
        int boxSize = Math.max(1, Math.round(signalBoxSize));
        int fontWeight = FlymeStatusBarSizer.resolveSignalMobileTypeBadgeFontWeight();
        String defaultText = badgeType == MOBILE_TYPE_BADGE_5GA ? "5GA" : "5G";
        String displayText = badgeText == null || badgeText.length() == 0
                ? defaultText
                : badgeText;
        long key = (((long) boxSize) << 32)
                | (((long) badgeType & 0xffffL) << 16)
                | (fontWeight & 0xffffL);
        key = key * 31L + displayText.hashCode();
        MobileTypeTextLayoutMetrics cached = MOBILE_TYPE_LAYOUT_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        MobileTypeTextLayoutMetrics metrics = buildMobileTypeTextLayoutMetrics(
                boxSize,
                badgeType,
                fontWeight,
                displayText.equals(defaultText) ? null : displayText);
        MOBILE_TYPE_LAYOUT_CACHE.put(key, metrics);
        return metrics;
    }

    private static MobileTypeTextLayoutMetrics buildMobileTypeTextLayoutMetrics(
            int boxSize, int badgeType, int fontWeight, String customText) {
        MobileTypeTextLayoutMetrics metrics = new MobileTypeTextLayoutMetrics();
        metrics.fontWeight = fontWeight;
        metrics.customText = customText;
        metrics.textGap = resolveMobileTypeTextGap(boxSize);

        Rect mainBounds = new Rect();
        Rect subBounds = new Rect();

        float mainTextSize = boxSize * 0.60f;
        BADGE_TEXT_PAINT.setTextSize(mainTextSize);
        applyMobileTypeTextPaintWeight(BADGE_TEXT_PAINT, fontWeight);
        String mainText = customText == null ? "5G" : customText;
        BADGE_TEXT_PAINT.getTextBounds(mainText, 0, mainText.length(), mainBounds);
        metrics.mainTextSize = mainTextSize;
        metrics.mainWidth = BADGE_TEXT_PAINT.measureText(mainText);
        metrics.mainHeight = Math.max(1, mainBounds.height());
        metrics.mainBoundsLeft = mainBounds.left;
        metrics.mainBoundsTop = mainBounds.top;
        metrics.mainBoundsRight = mainBounds.right;
        metrics.mainBoundsBottom = mainBounds.bottom;

        if (customText != null) {
            metrics.sidePadding = Math.max(0f, (boxSize - metrics.mainWidth) / 2f);
            metrics.badgeWidth = metrics.mainWidth + metrics.sidePadding * 2f;
            return metrics;
        }

        float subTextSize = mainTextSize * 0.5f;
        BADGE_SUBSCRIPT_TEXT_PAINT.setTextSize(subTextSize);
        applyMobileTypeTextPaintWeight(BADGE_SUBSCRIPT_TEXT_PAINT, fontWeight);
        BADGE_SUBSCRIPT_TEXT_PAINT.getTextBounds("A", 0, 1, subBounds);
        int subHeight = Math.max(1, subBounds.height());
        float targetSubHeight = metrics.mainHeight * 0.618f;
        subTextSize *= targetSubHeight / subHeight;
        BADGE_SUBSCRIPT_TEXT_PAINT.setTextSize(subTextSize);
        BADGE_SUBSCRIPT_TEXT_PAINT.getTextBounds("A", 0, 1, subBounds);
        metrics.subTextSize = subTextSize;
        metrics.subWidth = BADGE_SUBSCRIPT_TEXT_PAINT.measureText("A");
        metrics.subBoundsLeft = subBounds.left;
        metrics.subBoundsTop = subBounds.top;
        metrics.subBoundsRight = subBounds.right;
        metrics.subBoundsBottom = subBounds.bottom;

        float contentWidthFor5ga = metrics.mainWidth + metrics.textGap + metrics.subWidth;
        metrics.sidePadding = Math.max(0f, (boxSize - contentWidthFor5ga) / 2f);
        if (badgeType == MOBILE_TYPE_BADGE_5GA) {
            float textRight = metrics.sidePadding + metrics.mainWidth + metrics.textGap
                    + metrics.subBoundsRight;
            float minimumWidth = boxSize + boxSize * MOBILE_TYPE_5GA_TRAILING_PADDING_RATIO;
            metrics.badgeWidth = Math.max(minimumWidth, textRight + boxSize * 0.04f);
        } else {
            metrics.badgeWidth = metrics.mainWidth + metrics.sidePadding * 2f;
        }
        return metrics;
    }

    private static SignalGeometry buildGeometry(RectF bounds, boolean mergedDual) {
        IconMetrics.resolveCenteredVisualCanvas(bounds, SIGNAL_ASPECT_RATIO, VISUAL_CANVAS);
        if (VISUAL_CANVAS.isEmpty()) {
            return null;
        }
        RectF visualBounds = VISUAL_CANVAS.rect;
        float visualWidth = visualBounds.width();
        float visualHeight = visualBounds.height();
        float visualLeft = visualBounds.left;
        float visualTop = visualBounds.top;
        float baselineY = VISUAL_CANVAS.baselineY;

        SignalGeometry geometry = new SignalGeometry();
        geometry.gap = visualWidth * SIGNAL_BAR_GAP_RATIO;
        geometry.barWidth = (visualWidth - geometry.gap * 3f) / 4f;
        geometry.startLeft = visualLeft;
        if (mergedDual) {
            float dotRadius = geometry.barWidth / 2f;
            geometry.dotCenterY = baselineY - dotRadius;
            geometry.baseBottom = baselineY - dotRadius * 2f - visualHeight * 0.08f;
            float barAreaHeight = Math.max(0f, geometry.baseBottom - visualTop);
            geometry.heights = buildBarHeights(barAreaHeight);
        } else {
            geometry.baseBottom = baselineY;
            geometry.dotCenterY = baselineY;
            geometry.heights = buildBarHeights(visualHeight);
        }
        return geometry;
    }

    private static float[] buildBarHeights(float maxHeight) {
        float safeMaxHeight = Math.max(0f, maxHeight);
        return new float[]{
                safeMaxHeight * barHeightRatios[0], safeMaxHeight * barHeightRatios[1],
                safeMaxHeight * barHeightRatios[2], safeMaxHeight
        };
    }

    private static final class SignalGeometry {
        float baseBottom;
        float dotCenterY;
        float barWidth;
        float gap;
        float startLeft;
        float[] heights;
    }

    private static final class MobileTypeTextLayout {
        int badgeType;
        String customText;
        int mainHeight;
        float mainWidth;
        float subWidth;
        float textGap;
        float sidePadding;
        float badgeWidth;
        int mainBoundsBottom;
        int subBoundsBottom;
    }

    private static final class MobileTypeTextLayoutMetrics {
        int fontWeight;
        String customText;
        int mainHeight;
        int mainBoundsLeft;
        int mainBoundsTop;
        int mainBoundsRight;
        int mainBoundsBottom;
        int subBoundsLeft;
        int subBoundsTop;
        int subBoundsRight;
        int subBoundsBottom;
        float mainTextSize;
        float subTextSize;
        float mainWidth;
        float subWidth;
        float textGap;
        float sidePadding;
        float badgeWidth;
    }
}
