package com.example.flymestatusbarsizer.feature.battery;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;

import com.example.flymestatusbarsizer.config.SettingsStore;

public final class ChargingPowerIconPainter {
    private static final float STROKE_HEIGHT_RATIO = 0.13f;
    private static final float MAX_STROKE_RATIO = 0.35f;
    private static final float CORNER_RADIUS_RATIO = 0.34f;
    private static final float TRACK_ALPHA_RATIO = 0.28f;
    private static final float FALLBACK_GLYPH_HEIGHT_RATIO = 0.74f;
    private static final float VERTICAL_PADDING_TEXT_SIZE_RATIO = 0.16f;
    private static final float HORIZONTAL_PADDING_INNER_HEIGHT_RATIO = 0.24f;
    private static final float HORIZONTAL_PADDING_STROKE_MULTIPLIER = 1.6f;
    private static final float TEXT_REVEAL_START_FRACTION = 0.35f;
    private static final String REFERENCE_HEIGHT_SAMPLE = "0123456789.W";
    private static final int MIN_FONT_WEIGHT = 100;
    private static final int MAX_FONT_WEIGHT = 900;
    private static final int DEFAULT_FONT_WEIGHT = 500;
    private static final int CHARGING_COLOR = SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RectF ringRect = new RectF();
    private final RectF arcRect = new RectF();
    private final Path ringPath = new Path();
    private final Path progressPath = new Path();
    private final PathMeasure pathMeasure = new PathMeasure();
    private final Rect refTextBounds = new Rect();

    private float cachedLeft = Float.NaN;
    private float cachedTop;
    private float cachedRight;
    private float cachedBottom;
    private float cachedRadius;
    private float cachedPathLength;
    private int cachedLevel = -1;
    private int cachedFontWeight = -1;
    private int cachedRingColor;
    private float layoutWidth;
    private float layoutHeight;
    private float layoutStrokeWidth;
    private float layoutTextWidth;
    private String cachedLayoutLabel;
    private float cachedLayoutPillFraction;
    private float cachedLayoutTextSizePx;
    private int cachedLayoutFontWeight;

    public ChargingPowerIconPainter() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeJoin(Paint.Join.ROUND);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setStrokeJoin(Paint.Join.ROUND);
        applyRingColor(CHARGING_COLOR);

        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFontFeatureSettings("tnum");
        applyFontWeight(DEFAULT_FONT_WEIGHT);
    }

    public void measure(String label, float pillFraction, float textSizePx, int fontWeight, Rect outSize) {
        if (outSize == null) {
            return;
        }
        if (!computeLayout(label, pillFraction, textSizePx, fontWeight)) {
            outSize.setEmpty();
            return;
        }
        outSize.set(0, 0, Math.max(1, (int) Math.ceil(layoutWidth)),
                Math.max(1, (int) Math.ceil(layoutHeight)));
    }

    public void draw(Canvas canvas, Rect bounds, String label, float pillFraction, int level,
            float textSizePx, int fontWeight, int tint, int drawableAlpha, boolean charging) {
        if (canvas == null || bounds == null || bounds.isEmpty()) {
            return;
        }
        float combinedAlpha = Color.alpha(tint) * drawableAlpha / 255f;
        int borderAlpha = Math.round(combinedAlpha);
        if (Color.alpha(tint) == 0 || drawableAlpha == 0
                || !computeLayout(label, pillFraction, textSizePx, fontWeight)) {
            return;
        }
        int boundsWidth = bounds.width();
        int boundsHeight = bounds.height();
        if (boundsWidth <= 0 || boundsHeight <= 0 || layoutWidth <= 0f || layoutHeight <= 0f) {
            return;
        }

        float scale = Math.min(1f, Math.min(boundsWidth / layoutWidth, boundsHeight / layoutHeight));
        float strokeWidth = layoutStrokeWidth;
        float halfStroke = strokeWidth * 0.5f;
        ringRect.set(halfStroke, halfStroke, layoutWidth - halfStroke, layoutHeight - halfStroke);
        if (ringRect.width() <= 0f || ringRect.height() <= 0f) {
            return;
        }

        float ringMinDim = Math.min(ringRect.width(), ringRect.height());
        float circleRadius = ringMinDim * 0.5f;
        float pillRadius = ringMinDim * CORNER_RADIUS_RATIO;
        float cornerRadius = circleRadius + (pillRadius - circleRadius) * pillFraction;
        ensureRingPath(ringRect, cornerRadius);
        applyRingColor(charging ? CHARGING_COLOR : (tint | 0xFF000000));

        int transformSave = canvas.save();
        canvas.translate(bounds.exactCenterX(), bounds.exactCenterY());
        if (scale < 1f) {
            canvas.scale(scale, scale);
        }
        canvas.translate(-layoutWidth * 0.5f, -layoutHeight * 0.5f);

        int layerSave = borderAlpha < 255
                ? canvas.saveLayerAlpha(-1f, -1f, layoutWidth + 1f, layoutHeight + 1f, borderAlpha)
                : -1;
        int clampedLevel = Math.max(0, Math.min(100, level));
        if (clampedLevel >= 100) {
            progressPaint.setStrokeWidth(strokeWidth);
            canvas.drawPath(ringPath, progressPaint);
        } else {
            trackPaint.setStrokeWidth(strokeWidth);
            canvas.drawPath(ringPath, trackPaint);
            if (clampedLevel > 0 && cachedPathLength > 0f) {
                if (cachedLevel != clampedLevel) {
                    progressPath.reset();
                    pathMeasure.getSegment(0f, cachedPathLength * (clampedLevel / 100f), progressPath, true);
                    cachedLevel = clampedLevel;
                }
                progressPaint.setStrokeWidth(strokeWidth);
                canvas.drawPath(progressPath, progressPaint);
            }
        }
        if (layerSave >= 0) {
            canvas.restoreToCount(layerSave);
        }

        if (pillFraction > TEXT_REVEAL_START_FRACTION && layoutTextWidth > 0f) {
            float textProgress = (pillFraction - TEXT_REVEAL_START_FRACTION)
                    / (1f - TEXT_REVEAL_START_FRACTION);
            float maxTextWidth = ringRect.width() - strokeWidth
                    - layoutHeight * HORIZONTAL_PADDING_INNER_HEIGHT_RATIO;
            float textScale = Math.min(1f, maxTextWidth / layoutTextWidth);
            float textX = ringRect.centerX();
            float textCenterY = ringRect.centerY();
            float textY = refTextBounds.isEmpty()
                    ? textCenterY - (textPaint.ascent() + textPaint.descent()) * 0.5f
                    : textCenterY - refTextBounds.exactCenterY();
            textPaint.setColor(tint);
            textPaint.setAlpha(Math.round(
                    combinedAlpha * BatteryIconLibrary.BUILT_IN_TEXT_ALPHA / 255f * textProgress));
            if (textScale < 1f) {
                canvas.scale(textScale, textScale, textX, textCenterY);
            }
            canvas.drawText(label, textX, textY, textPaint);
        }

        canvas.restoreToCount(transformSave);
    }

    private boolean computeLayout(String label, float pillFraction, float textSizePx, int fontWeight) {
        if (label == null || !Float.isFinite(textSizePx) || textSizePx <= 0f) {
            return false;
        }
        if (label.equals(cachedLayoutLabel)
                && pillFraction == cachedLayoutPillFraction
                && textSizePx == cachedLayoutTextSizePx
                && fontWeight == cachedLayoutFontWeight) {
            return true;
        }
        applyFontWeight(fontWeight);
        textPaint.setTextSize(textSizePx);

        textPaint.getTextBounds(REFERENCE_HEIGHT_SAMPLE, 0, REFERENCE_HEIGHT_SAMPLE.length(), refTextBounds);
        float glyphHeight = refTextBounds.isEmpty()
                ? textSizePx * FALLBACK_GLYPH_HEIGHT_RATIO
                : refTextBounds.height();
        float verticalPadding = textSizePx * VERTICAL_PADDING_TEXT_SIZE_RATIO;
        float innerHeight = glyphHeight + verticalPadding * 2f;

        float rawDesiredHeight = innerHeight / (1f - 2f * STROKE_HEIGHT_RATIO);
        float strokeWidth = Math.max(1f, rawDesiredHeight * STROKE_HEIGHT_RATIO);
        float desiredHeight = innerHeight + strokeWidth * 2f;
        strokeWidth = Math.min(strokeWidth, desiredHeight * MAX_STROKE_RATIO);

        float desiredWidth = desiredHeight;
        float textWidth = 0f;
        if (!label.isEmpty() && pillFraction > 0f) {
            textWidth = textPaint.measureText(label);
            float horizontalPadding = Math.max(
                    strokeWidth * HORIZONTAL_PADDING_STROKE_MULTIPLIER,
                    innerHeight * HORIZONTAL_PADDING_INNER_HEIGHT_RATIO);
            float pillWidth = Math.max(desiredHeight, textWidth + horizontalPadding * 2f + strokeWidth * 2f);
            desiredWidth = desiredHeight + (pillWidth - desiredHeight) * pillFraction;
        }

        cachedLayoutLabel = label;
        cachedLayoutPillFraction = pillFraction;
        cachedLayoutTextSizePx = textSizePx;
        cachedLayoutFontWeight = fontWeight;
        layoutWidth = desiredWidth;
        layoutHeight = desiredHeight;
        layoutStrokeWidth = strokeWidth;
        layoutTextWidth = textWidth;
        return true;
    }

    private void applyRingColor(int color) {
        if (color == cachedRingColor) {
            return;
        }
        cachedRingColor = color;
        progressPaint.setColor(color);
        trackPaint.setColor(Color.argb(
                Math.round(Color.alpha(color) * TRACK_ALPHA_RATIO),
                Color.red(color),
                Color.green(color),
                Color.blue(color)));
    }

    private void ensureRingPath(RectF rect, float radius) {
        float clampedRadius = Math.max(0f, Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f));
        if (rect.left == cachedLeft && rect.top == cachedTop
                && rect.right == cachedRight && rect.bottom == cachedBottom
                && clampedRadius == cachedRadius) {
            return;
        }

        // Build a single continuous clockwise contour starting at the top-edge midpoint so
        // partial progress segments never split across corner boundaries or seam at 100%.
        float left = rect.left;
        float top = rect.top;
        float right = rect.right;
        float bottom = rect.bottom;
        float centerX = rect.centerX();
        float diameter = clampedRadius * 2f;

        ringPath.reset();
        ringPath.moveTo(centerX, top);
        if (right - clampedRadius > centerX) {
            ringPath.lineTo(right - clampedRadius, top);
        }
        if (clampedRadius > 0f) {
            arcRect.set(right - diameter, top, right, top + diameter);
            ringPath.arcTo(arcRect, -90f, 90f, false);
        }
        if (bottom - clampedRadius > top + clampedRadius) {
            ringPath.lineTo(right, bottom - clampedRadius);
        }
        if (clampedRadius > 0f) {
            arcRect.set(right - diameter, bottom - diameter, right, bottom);
            ringPath.arcTo(arcRect, 0f, 90f, false);
        }
        if (right - clampedRadius > left + clampedRadius) {
            ringPath.lineTo(left + clampedRadius, bottom);
        }
        if (clampedRadius > 0f) {
            arcRect.set(left, bottom - diameter, left + diameter, bottom);
            ringPath.arcTo(arcRect, 90f, 90f, false);
        }
        if (bottom - clampedRadius > top + clampedRadius) {
            ringPath.lineTo(left, top + clampedRadius);
        }
        if (clampedRadius > 0f) {
            arcRect.set(left, top, left + diameter, top + diameter);
            ringPath.arcTo(arcRect, 180f, 90f, false);
        }
        ringPath.close();

        pathMeasure.setPath(ringPath, false);
        cachedPathLength = pathMeasure.getLength();
        cachedLeft = left;
        cachedTop = top;
        cachedRight = right;
        cachedBottom = bottom;
        cachedRadius = clampedRadius;
        cachedLevel = -1;
    }

    private void applyFontWeight(int fontWeight) {
        int clampedWeight = Math.max(MIN_FONT_WEIGHT, Math.min(MAX_FONT_WEIGHT, fontWeight));
        if (clampedWeight == cachedFontWeight) {
            return;
        }
        cachedFontWeight = clampedWeight;
        textPaint.setTypeface(createSansSerifTypeface(clampedWeight));
    }

    private static Typeface createSansSerifTypeface(int weight) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Typeface.create(Typeface.SANS_SERIF, weight, false);
        }
        if (weight == DEFAULT_FONT_WEIGHT) {
            return Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        return Typeface.create(Typeface.SANS_SERIF, weight >= 600 ? Typeface.BOLD : Typeface.NORMAL);
    }
}
