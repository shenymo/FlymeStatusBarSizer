package com.example.flymestatusbarsizer.feature.battery;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import com.example.flymestatusbarsizer.feature.statusbar.IconMetrics;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;

public final class BatteryIconPainter {
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint TEXT = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final PorterDuffXfermode CLEAR = new PorterDuffXfermode(PorterDuff.Mode.CLEAR);
    private static final RectF CLIP = new RectF();
    private static final Path CLIP_PATH = new Path();

    private BatteryIconPainter() { }

    public static int measureWidth(BatteryIconPack pack, int boxHeight, boolean showBolt) {
        return Math.max(1, (int) Math.ceil(IconMetrics.resolveVisualBandHeight(boxHeight)
                * pack.layoutBounds(showBolt).width() / pack.visualBounds.height()));
    }

    public static void draw(BatteryIconPack pack, Canvas canvas, Rect bounds, int level,
            boolean pluggedIn, boolean charging, boolean quickCharging, int tint, int textColor,
            boolean showText, float textScale, float bodyOffset,
            float boltOffset, boolean hollow, boolean fillFollowsLevel) {
        if (bounds.isEmpty()) return;
        RectF layout = pack.layoutBounds(charging || pluggedIn);
        float visualHeight = IconMetrics.resolveVisualBandHeight(bounds.height());
        float scale = Math.min(visualHeight / pack.visualBounds.height(),
                bounds.width() / layout.width());
        float progress = Math.max(0, Math.min(100, level)) / 100f;
        if (hollow && !fillFollowsLevel) progress = 1;
        int fillColor = charging ? Color.rgb(0, 205, 85)
                : level <= 10 ? Color.rgb(255, 59, 48)
                : level <= 20 ? Color.rgb(255, 149, 0) : tint;
        int saved = canvas.save();
        canvas.translate(bounds.left, bounds.top + (bounds.height() - pack.visualBounds.height() * scale) / 2f - bodyOffset);
        canvas.scale(scale, scale);
        canvas.translate(-layout.left, -pack.visualBounds.top);
        boolean isQuick = quickCharging && charging;
        RingerVectorXml bolt = isQuick ? pack.quickCharging : pack.charging;
        boolean showBolt = (charging || pluggedIn) && bolt != null;
        boolean useBoltCutout = showBolt && pack.boltCutout > 0f;
        boolean effectiveShowText = showText && !(pack.hideTextWhenCharging && (charging || pluggedIn));
        boolean useTintText = pack.textColorMode == BatteryIconPack.TextColorMode.TINT;
        boolean useHollowText = hollow && !useTintText;
        int layer = ((useHollowText && effectiveShowText) || useBoltCutout) ? canvas.saveLayer(null, null) : -1;
        drawRange(pack, pack.background, canvas, tint, progress, 1);
        drawRange(pack, pack.fill, canvas, fillColor, 0, progress);
        pack.shell.drawRaw(canvas, PAINT, tint);
        if (effectiveShowText) {
            String label = Integer.toString(Math.max(0, Math.min(100, level)));
            TEXT.setFakeBoldText(true);
            TEXT.setTextAlign(Paint.Align.CENTER);
            TEXT.setTextSize(pack.textSize * textScale);
            float x = pack.fillBounds.centerX() + pack.textOffsetX;
            float y = pack.fillBounds.centerY() + pack.textOffsetY - (TEXT.ascent() + TEXT.descent()) / 2f;
            TEXT.setXfermode(null);
            if (pack.textOutline > 0) {
                TEXT.setStyle(Paint.Style.STROKE);
                TEXT.setStrokeWidth(pack.textOutline * textScale);
                TEXT.setColor(useTintText ? textColor : tint);
                TEXT.setAlpha(160);
                canvas.drawText(label, x, y, TEXT);
            }
            TEXT.setStyle(Paint.Style.FILL);
            TEXT.setColor(useTintText ? tint : textColor);
            TEXT.setAlpha(useHollowText ? 255 : Math.round(255 * pack.textAlpha));
            TEXT.setXfermode(useHollowText ? CLEAR : null);
            canvas.drawText(label, x, y, TEXT);
            TEXT.setXfermode(null);
        }
        if (showBolt) {
            BatteryIconPack.BoltColorMode boltColorMode = isQuick
                    ? pack.quickChargingColorMode : pack.chargingColorMode;
            int boltSave = canvas.save();
            canvas.translate(0, -boltOffset / scale);
            if (useBoltCutout) {
                bolt.drawCutout(canvas, PAINT, pack.boltCutout);
            }
            if (boltColorMode == BatteryIconPack.BoltColorMode.ORIGINAL
                    || (boltColorMode == BatteryIconPack.BoltColorMode.AUTO && bolt.hasOriginalColors())) {
                bolt.drawOriginalColors(canvas, PAINT, Color.alpha(tint) / 255f);
            } else if (boltColorMode == BatteryIconPack.BoltColorMode.TINT) {
                bolt.drawRaw(canvas, PAINT, tint);
            } else {
                bolt.drawRaw(canvas, PAINT, charging ? Color.rgb(0, 205, 85) : tint);
            }
            canvas.restoreToCount(boltSave);
        }
        if (layer != -1) canvas.restoreToCount(layer);
        canvas.restoreToCount(saved);
    }

    private static void drawRange(BatteryIconPack pack, RingerVectorXml vector, Canvas canvas,
            int color, float start, float end) {
        if (vector == null || end <= start) return;
        int saved = canvas.save();
        if (pack.direction == BatteryIconPack.Direction.CLOCKWISE
                || pack.direction == BatteryIconPack.Direction.COUNTERCLOCKWISE) {
            canvas.clipRect(pack.fillBounds);
            float span = end - start;
            if (span < 1f) {
                float cx = pack.fillBounds.centerX();
                float cy = pack.fillBounds.centerY();
                float radius = (float) Math.hypot(pack.fillBounds.width() / 2f, pack.fillBounds.height() / 2f) + 1f;
                CLIP.set(cx - radius, cy - radius, cx + radius, cy + radius);
                float sign = pack.direction == BatteryIconPack.Direction.CLOCKWISE ? 1f : -1f;
                float startAngle = -90f + sign * 360f * start;
                float sweepAngle = sign * 360f * span;
                CLIP_PATH.reset();
                CLIP_PATH.moveTo(cx, cy);
                CLIP_PATH.arcTo(CLIP, startAngle, sweepAngle, false);
                CLIP_PATH.close();
                canvas.clipPath(CLIP_PATH);
            }
        } else {
            CLIP.set(pack.fillBounds);
            switch (pack.direction) {
                case LEFT_TO_RIGHT -> {
                    CLIP.left += pack.fillBounds.width() * start;
                    CLIP.right = pack.fillBounds.left + pack.fillBounds.width() * end;
                }
                case RIGHT_TO_LEFT -> {
                    CLIP.left = pack.fillBounds.right - pack.fillBounds.width() * end;
                    CLIP.right -= pack.fillBounds.width() * start;
                }
                case BOTTOM_TO_TOP -> {
                    CLIP.top = pack.fillBounds.bottom - pack.fillBounds.height() * end;
                    CLIP.bottom -= pack.fillBounds.height() * start;
                }
                case TOP_TO_BOTTOM -> {
                    CLIP.top += pack.fillBounds.height() * start;
                    CLIP.bottom = pack.fillBounds.top + pack.fillBounds.height() * end;
                }
            }
            canvas.clipRect(CLIP);
        }
        vector.drawRaw(canvas, PAINT, color);
        canvas.restoreToCount(saved);
    }
}
