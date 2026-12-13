package com.example.flymestatusbarsizer.feature.wifi;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

import com.example.flymestatusbarsizer.feature.statusbar.IconMetrics;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;

import java.util.Objects;

/** Draws a user-defined or built-in vector WifiIconPack inside the status bar Wi-Fi slot. */
public final class VectorWifiRenderer implements WifiIconRenderer {
    private static final int DRAW_ALPHA = 224;

    private final WifiIconPack pack;
    private final String signature;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public VectorWifiRenderer(WifiIconPack pack, String signature) {
        this.pack = Objects.requireNonNull(pack);
        this.signature = signature == null ? WifiIconLibrary.CLASSIC : signature;
    }

    public WifiIconPack getPack() {
        return pack;
    }

    @Override
    public int getStyleId() {
        return WifiIconStyles.VECTOR;
    }

    @Override
    public String getSignature() {
        return signature;
    }

    @Override
    public boolean setAppearance(int bandCornerPercent, int tipCornerPercent, int bandGapPercent) {
        return false;
    }

    @Override
    public int measureWidth(int boxHeight, boolean showSecondaryBadge) {
        int height = Math.max(1, boxHeight);
        float visualHeight = IconMetrics.resolveVisualBandHeight(height);
        float visualWidth = visualHeight * pack.aspectRatio(showSecondaryBadge);
        return Math.max(height, (int) Math.ceil(visualWidth));
    }

    @Override
    public void draw(Canvas canvas, Rect bounds, int color, int alpha, ColorFilter colorFilter,
                     int level, boolean showSecondaryBadge, int secondaryLevel, float verticalOffsetPx) {
        if (canvas == null || bounds == null || bounds.isEmpty()) {
            return;
        }
        RectF vb = pack.visualBounds(showSecondaryBadge);
        if (vb == null || vb.isEmpty()) {
            return;
        }
        int baseColor = modulateColorAlpha(color, alpha);
        int activeColor = modulateColorAlpha(baseColor, DRAW_ALPHA);
        int inactiveColor = scaleAlpha(activeColor, pack.inactiveAlpha);

        float visualHeight = IconMetrics.resolveVisualBandHeight(Math.max(1, bounds.height()));
        float scale = Math.min(visualHeight / vb.height(), bounds.width() / vb.width());
        if (scale <= 0f || !Float.isFinite(scale)) {
            return;
        }
        float drawnW = vb.width() * scale;
        float drawnH = vb.height() * scale;
        int primary = clampLevel(level);
        int secondary = clampLevel(secondaryLevel);

        int saved = canvas.save();
        canvas.translate(
                bounds.left + (bounds.width() - drawnW) / 2f,
                bounds.top + (bounds.height() - drawnH) / 2f - verticalOffsetPx);
        canvas.scale(scale, scale);
        canvas.translate(-vb.left, -vb.top);

        if (pack.mode == WifiIconPack.Mode.BANDS) {
            int primaryActive = WifiIconPack.resolveActiveBandsForLevel(primary);
            int secondaryActive = WifiIconPack.resolveActiveBandsForLevel(secondary);
            if (!showSecondaryBadge) {
                if (pack.singleBackground != null) {
                    pack.singleBackground.drawRaw(canvas, paint, activeColor, colorFilter);
                }
                if (primary == 0 && pack.singleEmpty != null) {
                    pack.singleEmpty.drawRaw(canvas, paint, activeColor, colorFilter);
                } else if (pack.singleBands != null) {
                    for (int i = 0; i < pack.singleBands.length; i++) {
                        pack.singleBands[i].drawRaw(canvas, paint,
                                i < primaryActive ? activeColor : inactiveColor, colorFilter);
                    }
                }
            } else {
                if (pack.dualBackground != null) {
                    pack.dualBackground.drawRaw(canvas, paint, activeColor, colorFilter);
                }
                if (primary == 0 && secondary == 0 && pack.dualEmpty != null) {
                    pack.dualEmpty.drawRaw(canvas, paint, activeColor, colorFilter);
                } else {
                    if (pack.dualPrimaryBands != null) {
                        for (int i = 0; i < pack.dualPrimaryBands.length; i++) {
                            pack.dualPrimaryBands[i].drawRaw(canvas, paint,
                                    i < primaryActive ? activeColor : inactiveColor, colorFilter);
                        }
                    }
                    if (pack.dualSecondaryBands != null) {
                        for (int i = 0; i < pack.dualSecondaryBands.length; i++) {
                            pack.dualSecondaryBands[i].drawRaw(canvas, paint,
                                    i < secondaryActive ? activeColor : inactiveColor, colorFilter);
                        }
                    }
                }
            }
        } else {
            if (!showSecondaryBadge) {
                if (pack.singleLevels != null) {
                    RingerVectorXml vector = pack.singleLevels[primary];
                    if (vector != null) {
                        vector.drawRaw(canvas, paint, activeColor, colorFilter);
                    }
                }
            } else {
                if (pack.dualPrimaryLevels != null) {
                    RingerVectorXml primaryVec = pack.dualPrimaryLevels[primary];
                    if (primaryVec != null) {
                        primaryVec.drawRaw(canvas, paint, activeColor, colorFilter);
                    }
                }
                if (pack.dualSecondaryLevels != null) {
                    RingerVectorXml secondaryVec = pack.dualSecondaryLevels[secondary];
                    if (secondaryVec != null) {
                        secondaryVec.drawRaw(canvas, paint, activeColor, colorFilter);
                    }
                }
            }
        }

        canvas.restoreToCount(saved);
    }

    private static int clampLevel(int level) {
        if (level <= 0) {
            return 0;
        }
        return Math.min(level, WifiIconPack.LEVEL_COUNT - 1);
    }

    private static int scaleAlpha(int color, float ratio) {
        int alpha = (color >>> 24) & 0xff;
        int scaledAlpha = Math.max(0, Math.min(255, Math.round(alpha * ratio)));
        return (color & 0x00ffffff) | (scaledAlpha << 24);
    }

    private static int modulateColorAlpha(int color, int alpha) {
        int baseAlpha = (color >>> 24) & 0xff;
        int appliedAlpha = Math.max(0, Math.min(255, alpha));
        return (color & 0x00ffffff) | (((baseAlpha * appliedAlpha + 127) / 255) << 24);
    }
}
