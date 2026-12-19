package com.example.flymestatusbarsizer.feature.battery;

import android.graphics.RectF;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.IconPackJsonFormat;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class BatteryIconPack {
    public enum Direction { LEFT_TO_RIGHT, RIGHT_TO_LEFT, BOTTOM_TO_TOP, TOP_TO_BOTTOM, CLOCKWISE, COUNTERCLOCKWISE }
    public enum TextColorMode { CONTRAST, TINT }
    public enum BoltColorMode {
        AUTO("auto"),
        ORIGINAL("original"),
        TINT("tint");

        public final String wire;

        BoltColorMode(String wire) {
            this.wire = wire;
        }
    }

    public final String name, json;
    public final float width, height, textSize, textOutline, textAlpha, textOffsetX, textOffsetY, boltCutout;
    public final boolean hideTextWhenCharging;
    public final RectF visualBounds, bodyBounds, fillBounds;
    public final Direction direction;
    public final TextColorMode textColorMode;
    public final BoltColorMode chargingColorMode, quickChargingColorMode;
    public final RingerVectorXml shell, fill, background, charging, quickCharging;

    private BatteryIconPack(JSONObject object) throws JSONException {
        int version = object.getInt("version");
        if (version != 1 && version != 2) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_bat_pack_err_version) + " (version=" + version + ", expected: 2 or 1)");
        }
        name = object.getString("name").trim();
        if (name.isEmpty()) throw new IllegalArgumentException(I18n.get(R.string.ed_enter_pack_name) + " (name)");
        try {
            shell = RingerVectorXml.parse(object.getString("shellXml"));
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_json_err_field_detail, "shellXml", invalid.getMessage()), invalid);
        }
        width = shell.getViewportWidth();
        height = shell.getViewportHeight();
        fill = vector(object, "fillXml", true);
        background = vector(object, "backgroundXml", false);
        charging = vector(object, "chargingXml", false);
        RingerVectorXml quick = vector(object, "quickChargingXml", false);
        quickCharging = quick == null ? charging : quick;
        fillBounds = new RectF();
        fill.unionDrawingBounds(fillBounds);
        if (fillBounds.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_fill_empty));
        }
        RectF content = new RectF(fillBounds);
        if (background != null) background.unionDrawingBounds(content);
        shell.unionDrawingBounds(content);
        visualBounds = new RectF(content);
        if (charging != null) charging.unionDrawingBounds(visualBounds);
        if (quick != null) quick.unionDrawingBounds(visualBounds);
        bodyBounds = new RectF(content.left, visualBounds.top, content.right, visualBounds.bottom);
        if (version == 1) {
            JSONArray values = object.getJSONArray("textBounds");
            if (values.length() != 4) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_v1_bounds_incomplete));
            }
            float[] bounds = new float[4];
            for (int i = 0; i < 4; i++) {
                bounds[i] = (float) values.getDouble(i);
                if (!Float.isFinite(bounds[i])) {
                    throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_v1_bounds_invalid));
                }
            }
            RectF textBounds = new RectF(bounds[0], bounds[1], bounds[2], bounds[3]);
            if (textBounds.isEmpty() || textBounds.left < 0 || textBounds.top < 0
                    || textBounds.right > width || textBounds.bottom > height) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_v1_bounds_range));
            }
            textOffsetX = textBounds.centerX() - fillBounds.centerX();
            textOffsetY = textBounds.centerY() - fillBounds.centerY();
        } else {
            textOffsetX = object.has("textOffsetX") ? (float) object.getDouble("textOffsetX") : 0;
            textOffsetY = object.has("textOffsetY") ? (float) object.getDouble("textOffsetY") : 0;
            if (!Float.isFinite(textOffsetX) || !Float.isFinite(textOffsetY)) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_text_offset));
            }
        }
        String fillDirRaw = object.getString("fillDirection");
        direction = switch (fillDirRaw) {
            case "left_to_right" -> Direction.LEFT_TO_RIGHT;
            case "right_to_left" -> Direction.RIGHT_TO_LEFT;
            case "bottom_to_top" -> Direction.BOTTOM_TO_TOP;
            case "top_to_bottom" -> Direction.TOP_TO_BOTTOM;
            case "clockwise" -> Direction.CLOCKWISE;
            case "counterclockwise" -> Direction.COUNTERCLOCKWISE;
            default -> throw new IllegalArgumentException(
                    I18n.get(R.string.ed_bat_pack_err_fill_direction)
                            + " (fillDirection=\"" + fillDirRaw
                            + "\", allowed: left_to_right | right_to_left | bottom_to_top | top_to_bottom | clockwise | counterclockwise)");
        };
        String textColorModeRaw = object.optString("textColorMode", "contrast").trim();
        if (textColorModeRaw.isEmpty()) textColorModeRaw = "contrast";
        textColorMode = switch (textColorModeRaw) {
            case "contrast" -> TextColorMode.CONTRAST;
            case "tint" -> TextColorMode.TINT;
            default -> throw new IllegalArgumentException(
                    I18n.get(R.string.ed_bat_pack_err_text_color_mode)
                            + " (textColorMode=\"" + textColorModeRaw
                            + "\", allowed: contrast | tint)");
        };
        chargingColorMode = parseBoltColorMode(object, "chargingColorMode", BoltColorMode.AUTO);
        quickChargingColorMode = parseBoltColorMode(object, "quickChargingColorMode",
                quick == null ? chargingColorMode : BoltColorMode.AUTO);
        textSize = positive(object, "textSize");
        textOutline = (float) object.optDouble("textOutline", 0);
        textAlpha = (float) object.optDouble("textAlpha", 1);
        boltCutout = (float) object.optDouble("boltCutout", 0);
        hideTextWhenCharging = object.optBoolean("hideTextWhenCharging", false);
        if (!Float.isFinite(textOutline) || textOutline < 0
                || !Float.isFinite(textAlpha) || textAlpha < 0 || textAlpha > 1
                || !Float.isFinite(boltCutout) || boltCutout < 0) {
            if (!Float.isFinite(textOutline) || textOutline < 0) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_text_outline));
            }
            if (!Float.isFinite(boltCutout) || boltCutout < 0) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_bolt_cutout));
            }
            throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_text_alpha));
        }
        object.remove("width");
        object.remove("height");
        object.remove("visualBounds");
        object.remove("fillBounds");
        object.remove("textBounds");
        json = object.put("version", 2)
                .put("textColorMode", textColorMode == TextColorMode.TINT ? "tint" : "contrast")
                .put("chargingColorMode", chargingColorMode.wire)
                .put("quickChargingColorMode", quickChargingColorMode.wire)
                .put("boltCutout", boltCutout)
                .put("hideTextWhenCharging", hideTextWhenCharging)
                .put("textOffsetX", textOffsetX)
                .put("textOffsetY", textOffsetY)
                .toString();
    }

    private static BoltColorMode parseBoltColorMode(JSONObject object, String key, BoltColorMode fallback) {
        if (!object.has(key)) return fallback;
        String raw = object.optString(key, "").trim();
        if (raw.isEmpty()) return fallback;
        return switch (raw) {
            case "auto" -> BoltColorMode.AUTO;
            case "original" -> BoltColorMode.ORIGINAL;
            case "tint" -> BoltColorMode.TINT;
            default -> throw new IllegalArgumentException(
                    I18n.get(R.string.ed_bat_pack_err_bolt_color_mode)
                            + " (" + key + "=\"" + raw + "\", allowed: auto | original | tint)");
        };
    }

    public RectF layoutBounds(boolean showBolt) {
        return showBolt && (charging != null || quickCharging != null) ? visualBounds : bodyBounds;
    }

    public static BatteryIconPack parse(String raw) {
        String stripped = IconPackJsonFormat.stripComments(raw);
        try {
            return new BatteryIconPack(new JSONObject(stripped));
        } catch (JSONException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_bat_pack_err_json,
                            IconPackJsonFormat.describeJsonException(stripped, invalid)),
                    invalid);
        }
    }

    private static float positive(JSONObject object, String key) throws JSONException {
        float value = (float) object.getDouble(key);
        if (!Float.isFinite(value) || value <= 0) {
            String label = key.equals("textSize") ? I18n.get(R.string.ed_bat_pack_label_text_size) : key;
            throw new IllegalArgumentException(I18n.get(R.string.ed_bat_pack_err_positive, label));
        }
        return value;
    }

    private RingerVectorXml vector(JSONObject object, String key, boolean required) throws JSONException {
        String xml = required ? object.getString(key) : object.optString(key, "");
        if (!required && xml.isBlank()) return null;
        String layerName = switch (key) {
            case "fillXml" -> I18n.get(R.string.ed_bat_layer_fill);
            case "backgroundXml" -> I18n.get(R.string.ed_bat_layer_background);
            case "chargingXml" -> I18n.get(R.string.ed_bat_layer_charging);
            case "quickChargingXml" -> I18n.get(R.string.ed_bat_layer_quick_charging);
            default -> key;
        };
        RingerVectorXml vector;
        try {
            vector = RingerVectorXml.parse(xml);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_json_err_field_detail, layerName + " (" + key + ")", invalid.getMessage()),
                    invalid);
        }
        if (vector.getViewportWidth() != width || vector.getViewportHeight() != height) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_bat_pack_err_viewport_mismatch, layerName + " (" + key + ")")
                            + " (" + IconPackJsonFormat.formatViewport(vector.getViewportWidth(), vector.getViewportHeight())
                            + " != " + IconPackJsonFormat.formatViewport(width, height) + ")");
        }
        return vector;
    }
}
