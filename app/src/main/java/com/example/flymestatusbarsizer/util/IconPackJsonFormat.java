package com.example.flymestatusbarsizer.util;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.statusbar.BluetoothIconState;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formats exported status-bar icon pack JSON with inline JSONC comments and strips JSONC comments
 * safely before parsing imported payloads.
 */
public final class IconPackJsonFormat {
    public static final String TYPE_BATTERY = "battery_icon_pack";
    public static final String TYPE_SIGNAL = "signal_icon_pack";
    public static final String TYPE_WIFI = "wifi_icon_pack";
    public static final String TYPE_RINGER = "ringer_icon_pack";
    public static final String TYPE_BLUETOOTH = "bluetooth_icon_pack";

    private static final String INDENT = "  ";
    private static final Pattern AT_CHAR_PATTERN = Pattern.compile("^(.*?)\\s+at character (\\d+) of .*$", Pattern.DOTALL);
    private static final Pattern NO_VALUE_PATTERN = Pattern.compile("^No value for (.+)$");

    private IconPackJsonFormat() {}

    /**
     * Strips // line comments and /* ... *&#47; block comments outside JSON string literals.
     */
    public static String stripComments(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        int length = raw.length();
        StringBuilder out = new StringBuilder(length);
        boolean inString = false;
        int i = 0;
        while (i < length) {
            char ch = raw.charAt(i);
            if (inString) {
                out.append(ch);
                if (ch == '\\' && i + 1 < length) {
                    out.append(raw.charAt(i + 1));
                    i += 2;
                    continue;
                }
                if (ch == '"') {
                    inString = false;
                }
                i++;
                continue;
            }
            if (ch == '"') {
                inString = true;
                out.append(ch);
                i++;
                continue;
            }
            if (ch == '/' && i + 1 < length) {
                char next = raw.charAt(i + 1);
                if (next == '/') {
                    i += 2;
                    while (i < length) {
                        char c = raw.charAt(i);
                        if (c == '\n' || c == '\r') {
                            break;
                        }
                        i++;
                    }
                    continue;
                }
                if (next == '*') {
                    i += 2;
                    while (i < length) {
                        char c = raw.charAt(i);
                        if (c == '*' && i + 1 < length && raw.charAt(i + 1) == '/') {
                            i += 2;
                            break;
                        }
                        if (c == '\n') {
                            out.append('\n');
                        }
                        i++;
                    }
                    continue;
                }
            }
            out.append(ch);
            i++;
        }
        return out.toString();
    }

    /**
     * Produces a concise, actionable error message from a JSONException, converting "at character N of <huge json>"
     * into line/column coordinates and a short context snippet.
     */
    public static String describeJsonException(String strippedJson, JSONException error) {
        String message = error == null ? null : error.getMessage();
        if (message == null || message.isBlank()) {
            return I18n.get(R.string.ed_json_err_unknown);
        }
        Matcher missing = NO_VALUE_PATTERN.matcher(message.trim());
        if (missing.matches()) {
            return I18n.get(R.string.ed_json_err_missing_field, missing.group(1));
        }
        Matcher atChar = AT_CHAR_PATTERN.matcher(message);
        if (atChar.matches()) {
            String reason = atChar.group(1).trim();
            int pos = -1;
            try {
                pos = Integer.parseInt(atChar.group(2));
            } catch (NumberFormatException ignored) {
                pos = -1;
            }
            if (strippedJson != null && pos >= 0) {
                int clamped = Math.min(pos, strippedJson.length());
                int line = 1;
                int col = 1;
                for (int i = 0; i < clamped; i++) {
                    if (strippedJson.charAt(i) == '\n') {
                        line++;
                        col = 1;
                    } else {
                        col++;
                    }
                }
                int start = Math.max(0, clamped - 24);
                int end = Math.min(strippedJson.length(), clamped + 24);
                String before = strippedJson.substring(start, clamped).replace('\n', ' ').replace('\r', ' ');
                String after = strippedJson.substring(clamped, end).replace('\n', ' ').replace('\r', ' ');
                String snippet = (start > 0 ? "..." : "") + before + "<<<" + after + (end < strippedJson.length() ? "..." : "");
                return I18n.get(R.string.ed_json_err_syntax_loc, reason, line, col, snippet);
            }
            return reason;
        }
        if (message.length() > 240) {
            return message.substring(0, 240) + "...";
        }
        return message;
    }

    public static String formatViewport(float width, float height) {
        return trimFloat(width) + "x" + trimFloat(height);
    }

    private static String trimFloat(float value) {
        if (value == (long) value) {
            return Long.toString((long) value);
        }
        return String.format(Locale.US, "%.2f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    /**
     * Formats an icon pack JSON string into pretty-printed JSONC with field comments.
     * Falls back to the original string if parsing fails or type is unknown.
     */
    public static String formatForExport(String packType, String rawJson) {
        if (rawJson == null || rawJson.isBlank() || packType == null) {
            return rawJson == null ? "" : rawJson;
        }
        try {
            JSONObject root = new JSONObject(stripComments(rawJson));
            return switch (packType) {
                case TYPE_BATTERY -> formatBattery(root);
                case TYPE_SIGNAL -> formatSignal(root);
                case TYPE_WIFI -> formatWifi(root);
                case TYPE_RINGER -> formatRinger(root);
                case TYPE_BLUETOOTH -> formatBluetooth(root);
                default -> rawJson;
            };
        } catch (JSONException ignored) {
            return rawJson;
        }
    }

    private static String formatBattery(JSONObject src) throws JSONException {
        JSONObject ordered = new JSONObject();
        putWithDefault(ordered, src, "version", 2);
        putWithDefault(ordered, src, "name", "");
        putWithDefault(ordered, src, "fillDirection", "left_to_right");
        putWithDefault(ordered, src, "textColorMode", "contrast");
        putWithDefault(ordered, src, "textSize", 10);
        putWithDefault(ordered, src, "textOutline", 0);
        putWithDefault(ordered, src, "textAlpha", 1);
        putWithDefault(ordered, src, "textOffsetX", 0);
        putWithDefault(ordered, src, "textOffsetY", 0);
        putWithDefault(ordered, src, "hideTextWhenCharging", false);
        putWithDefault(ordered, src, "shellXml", "");
        putWithDefault(ordered, src, "fillXml", "");
        putWithDefault(ordered, src, "backgroundXml", "");
        putWithDefault(ordered, src, "chargingXml", "");
        putWithDefault(ordered, src, "quickChargingXml", "");
        putWithDefault(ordered, src, "chargingColorMode", "auto");
        putWithDefault(ordered, src, "quickChargingColorMode", "auto");
        putWithDefault(ordered, src, "boltCutout", 0);
        copyRemainingKeys(ordered, src);

        Map<String, String> comments = new LinkedHashMap<>();
        comments.put("version", cmt(R.string.ed_json_cmt_bat_version));
        comments.put("name", cmt(R.string.ed_json_cmt_common_name));
        comments.put("fillDirection", cmt(R.string.ed_json_cmt_bat_fill_direction));
        comments.put("textColorMode", cmt(R.string.ed_json_cmt_bat_text_color_mode));
        comments.put("textSize", cmt(R.string.ed_json_cmt_bat_text_size));
        comments.put("textOutline", cmt(R.string.ed_json_cmt_bat_text_outline));
        comments.put("textAlpha", cmt(R.string.ed_json_cmt_bat_text_alpha));
        comments.put("textOffsetX", cmt(R.string.ed_json_cmt_bat_text_offset_x));
        comments.put("textOffsetY", cmt(R.string.ed_json_cmt_bat_text_offset_y));
        comments.put("hideTextWhenCharging", cmt(R.string.ed_json_cmt_bat_hide_text_charging));
        comments.put("shellXml", cmt(R.string.ed_json_cmt_bat_shell_xml));
        comments.put("fillXml", cmt(R.string.ed_json_cmt_bat_fill_xml));
        comments.put("backgroundXml", cmt(R.string.ed_json_cmt_bat_bg_xml));
        comments.put("chargingXml", cmt(R.string.ed_json_cmt_bat_charging_xml));
        comments.put("quickChargingXml", cmt(R.string.ed_json_cmt_bat_quick_charging_xml));
        comments.put("chargingColorMode", cmt(R.string.ed_json_cmt_bat_charging_color_mode));
        comments.put("quickChargingColorMode", cmt(R.string.ed_json_cmt_bat_quick_charging_color_mode));
        comments.put("boltCutout", cmt(R.string.ed_json_cmt_bat_bolt_cutout));
        return renderObject(ordered, "", comments, Map.of(), 0);
    }

    private static String formatSignal(JSONObject src) throws JSONException {
        String mode = src.optString("mode", "bars");
        boolean barsMode = !"levels".equals(mode);

        JSONObject ordered = new JSONObject();
        putWithDefault(ordered, src, "version", 1);
        putWithDefault(ordered, src, "name", "");
        putWithDefault(ordered, src, "mode", mode);
        putWithDefault(ordered, src, "inactiveAlpha", 0.3);

        JSONObject singleSrc = src.optJSONObject("single");
        JSONObject singleOrdered = new JSONObject();
        if (singleSrc != null) {
            if (barsMode) {
                putWithDefault(singleOrdered, singleSrc, "bars", new JSONArray());
                putWithDefault(singleOrdered, singleSrc, "backgroundXml", "");
                putWithDefault(singleOrdered, singleSrc, "emptyXml", "");
            } else {
                putWithDefault(singleOrdered, singleSrc, "levels", new JSONArray());
            }
            copyRemainingKeys(singleOrdered, singleSrc);
        }
        ordered.put("single", singleOrdered);

        JSONObject dualSrc = src.optJSONObject("dual");
        JSONObject dualOrdered = new JSONObject();
        if (dualSrc != null) {
            if (barsMode) {
                putWithDefault(dualOrdered, dualSrc, "primaryBars", new JSONArray());
                putWithDefault(dualOrdered, dualSrc, "secondaryBars", new JSONArray());
                putWithDefault(dualOrdered, dualSrc, "backgroundXml", "");
                putWithDefault(dualOrdered, dualSrc, "emptyXml", "");
            } else {
                putWithDefault(dualOrdered, dualSrc, "primaryLevels", new JSONArray());
                putWithDefault(dualOrdered, dualSrc, "secondaryLevels", new JSONArray());
            }
            copyRemainingKeys(dualOrdered, dualSrc);
        }
        ordered.put("dual", dualOrdered);
        copyRemainingKeys(ordered, src);

        Map<String, String> comments = new LinkedHashMap<>();
        comments.put("version", cmt(R.string.ed_json_cmt_sig_version));
        comments.put("name", cmt(R.string.ed_json_cmt_common_name));
        comments.put("mode", cmt(R.string.ed_json_cmt_sig_mode));
        comments.put("inactiveAlpha", cmt(R.string.ed_json_cmt_sig_inactive_alpha));
        comments.put("single", cmt(R.string.ed_json_cmt_sig_single));
        comments.put("single.bars", cmt(R.string.ed_json_cmt_sig_single_bars));
        comments.put("single.backgroundXml", cmt(R.string.ed_json_cmt_sig_single_bg));
        comments.put("single.emptyXml", cmt(R.string.ed_json_cmt_sig_single_empty));
        comments.put("single.levels", cmt(R.string.ed_json_cmt_sig_single_levels));
        comments.put("dual", cmt(R.string.ed_json_cmt_sig_dual));
        comments.put("dual.primaryBars", cmt(R.string.ed_json_cmt_sig_dual_primary_bars));
        comments.put("dual.secondaryBars", cmt(R.string.ed_json_cmt_sig_dual_secondary_bars));
        comments.put("dual.backgroundXml", cmt(R.string.ed_json_cmt_sig_dual_bg));
        comments.put("dual.emptyXml", cmt(R.string.ed_json_cmt_sig_dual_empty));
        comments.put("dual.primaryLevels", cmt(R.string.ed_json_cmt_sig_dual_primary_levels));
        comments.put("dual.secondaryLevels", cmt(R.string.ed_json_cmt_sig_dual_secondary_levels));

        Map<String, ItemCommenter> arrayItemCommenters = new LinkedHashMap<>();
        arrayItemCommenters.put("single.bars",
                idx -> I18n.get(R.string.ed_json_cmt_sig_item_bar, idx + 1));
        arrayItemCommenters.put("dual.primaryBars",
                idx -> I18n.get(R.string.ed_json_cmt_sig_item_primary_bar, idx + 1));
        arrayItemCommenters.put("dual.secondaryBars",
                idx -> I18n.get(R.string.ed_json_cmt_sig_item_secondary_bar, idx + 1));
        arrayItemCommenters.put("single.levels",
                idx -> I18n.get(R.string.ed_json_cmt_sig_item_level, idx));
        arrayItemCommenters.put("dual.primaryLevels",
                idx -> I18n.get(R.string.ed_json_cmt_sig_item_primary_level, idx));
        arrayItemCommenters.put("dual.secondaryLevels",
                idx -> I18n.get(R.string.ed_json_cmt_sig_item_secondary_level, idx));

        return renderObject(ordered, "", comments, arrayItemCommenters, 0);
    }

    private static String formatWifi(JSONObject src) throws JSONException {
        String mode = src.optString("mode", "bands");
        boolean bandsMode = !"levels".equals(mode);

        JSONObject ordered = new JSONObject();
        putWithDefault(ordered, src, "version", 1);
        putWithDefault(ordered, src, "name", "");
        putWithDefault(ordered, src, "mode", mode);
        putWithDefault(ordered, src, "inactiveAlpha", 0.3);

        JSONObject singleSrc = src.optJSONObject("single");
        JSONObject singleOrdered = new JSONObject();
        if (singleSrc != null) {
            if (bandsMode) {
                putWithDefault(singleOrdered, singleSrc, "bands", new JSONArray());
                putWithDefault(singleOrdered, singleSrc, "backgroundXml", "");
                putWithDefault(singleOrdered, singleSrc, "emptyXml", "");
            } else {
                putWithDefault(singleOrdered, singleSrc, "levels", new JSONArray());
            }
            copyRemainingKeys(singleOrdered, singleSrc);
        }
        ordered.put("single", singleOrdered);

        JSONObject dualSrc = src.optJSONObject("dual");
        JSONObject dualOrdered = new JSONObject();
        if (dualSrc != null) {
            if (bandsMode) {
                putWithDefault(dualOrdered, dualSrc, "primaryBands", new JSONArray());
                putWithDefault(dualOrdered, dualSrc, "secondaryBands", new JSONArray());
                putWithDefault(dualOrdered, dualSrc, "backgroundXml", "");
                putWithDefault(dualOrdered, dualSrc, "emptyXml", "");
            } else {
                putWithDefault(dualOrdered, dualSrc, "primaryLevels", new JSONArray());
                putWithDefault(dualOrdered, dualSrc, "secondaryLevels", new JSONArray());
            }
            copyRemainingKeys(dualOrdered, dualSrc);
        }
        ordered.put("dual", dualOrdered);
        copyRemainingKeys(ordered, src);

        Map<String, String> comments = new LinkedHashMap<>();
        comments.put("version", cmt(R.string.ed_json_cmt_wifi_version));
        comments.put("name", cmt(R.string.ed_json_cmt_common_name));
        comments.put("mode", cmt(R.string.ed_json_cmt_wifi_mode));
        comments.put("inactiveAlpha", cmt(R.string.ed_json_cmt_wifi_inactive_alpha));
        comments.put("single", cmt(R.string.ed_json_cmt_wifi_single));
        comments.put("single.bands", cmt(R.string.ed_json_cmt_wifi_single_bands));
        comments.put("single.backgroundXml", cmt(R.string.ed_json_cmt_wifi_single_bg));
        comments.put("single.emptyXml", cmt(R.string.ed_json_cmt_wifi_single_empty));
        comments.put("single.levels", cmt(R.string.ed_json_cmt_wifi_single_levels));
        comments.put("dual", cmt(R.string.ed_json_cmt_wifi_dual));
        comments.put("dual.primaryBands", cmt(R.string.ed_json_cmt_wifi_dual_primary_bands));
        comments.put("dual.secondaryBands", cmt(R.string.ed_json_cmt_wifi_dual_secondary_bands));
        comments.put("dual.backgroundXml", cmt(R.string.ed_json_cmt_wifi_dual_bg));
        comments.put("dual.emptyXml", cmt(R.string.ed_json_cmt_wifi_dual_empty));
        comments.put("dual.primaryLevels", cmt(R.string.ed_json_cmt_wifi_dual_primary_levels));
        comments.put("dual.secondaryLevels", cmt(R.string.ed_json_cmt_wifi_dual_secondary_levels));

        Map<String, ItemCommenter> arrayItemCommenters = new LinkedHashMap<>();
        arrayItemCommenters.put("single.bands",
                idx -> I18n.get(R.string.ed_json_cmt_wifi_item_band, idx + 1));
        arrayItemCommenters.put("dual.primaryBands",
                idx -> I18n.get(R.string.ed_json_cmt_wifi_item_primary_band, idx + 1));
        arrayItemCommenters.put("dual.secondaryBands",
                idx -> I18n.get(R.string.ed_json_cmt_wifi_item_secondary_band, idx + 1));
        arrayItemCommenters.put("single.levels",
                idx -> I18n.get(R.string.ed_json_cmt_wifi_item_level, idx));
        arrayItemCommenters.put("dual.primaryLevels",
                idx -> I18n.get(R.string.ed_json_cmt_wifi_item_primary_level, idx));
        arrayItemCommenters.put("dual.secondaryLevels",
                idx -> I18n.get(R.string.ed_json_cmt_wifi_item_secondary_level, idx));

        return renderObject(ordered, "", comments, arrayItemCommenters, 0);
    }

    private static String formatRinger(JSONObject src) throws JSONException {
        JSONObject ordered = new JSONObject();
        putWithDefault(ordered, src, "version", 1);
        putWithDefault(ordered, src, "name", "");
        putWithDefault(ordered, src, "xml", "");
        copyRemainingKeys(ordered, src);

        Map<String, String> comments = new LinkedHashMap<>();
        comments.put("version", cmt(R.string.ed_json_cmt_ringer_version));
        comments.put("name", cmt(R.string.ed_json_cmt_common_name));
        comments.put("xml", cmt(R.string.ed_json_cmt_ringer_xml));
        return renderObject(ordered, "", comments, Map.of(), 0);
    }

    private static String formatBluetooth(JSONObject src) throws JSONException {
        JSONObject ordered = new JSONObject();
        putWithDefault(ordered, src, "version", 1);
        putWithDefault(ordered, src, "name", "");

        JSONObject iconsSrc = src.optJSONObject("icons");
        JSONObject iconsOrdered = new JSONObject();
        if (iconsSrc != null) {
            for (BluetoothIconState state : BluetoothIconState.values()) {
                putWithDefault(iconsOrdered, iconsSrc, state.id, "");
            }
            copyRemainingKeys(iconsOrdered, iconsSrc);
        }
        ordered.put("icons", iconsOrdered);
        copyRemainingKeys(ordered, src);

        Map<String, String> comments = new LinkedHashMap<>();
        comments.put("version", cmt(R.string.ed_json_cmt_bt_version));
        comments.put("name", cmt(R.string.ed_json_cmt_common_name));
        comments.put("icons", cmt(R.string.ed_json_cmt_bt_icons));
        for (BluetoothIconState state : BluetoothIconState.values()) {
            int resId = state.isTransfer()
                    ? R.string.ed_json_cmt_bt_transfer_fmt
                    : R.string.ed_json_cmt_bt_state_fmt;
            comments.put("icons." + state.id, I18n.get(resId, state.title()));
        }
        return renderObject(ordered, "", comments, Map.of(), 0);
    }

    private static void putWithDefault(JSONObject target, JSONObject src, String key, Object defaultValue)
            throws JSONException {
        if (src.has(key) && !src.isNull(key)) {
            target.put(key, src.get(key));
        } else {
            target.put(key, defaultValue);
        }
    }

    private static void copyRemainingKeys(JSONObject target, JSONObject src) throws JSONException {
        Iterator<String> keys = src.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            if (!target.has(key)) {
                target.put(key, src.get(key));
            }
        }
    }

    private static String cmt(int resId) {
        return I18n.get(resId);
    }

    private interface ItemCommenter {
        String commentFor(int index);
    }

    private static String renderObject(JSONObject obj, String pathPrefix,
                                       Map<String, String> comments,
                                       Map<String, ItemCommenter> arrayItemCommenters,
                                       int depth) throws JSONException {
        List<String> keys = new ArrayList<>();
        Iterator<String> iterator = obj.keys();
        while (iterator.hasNext()) {
            keys.add(iterator.next());
        }
        if (keys.isEmpty()) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        String childIndent = indent(depth + 1);
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            Object value = obj.get(key);
            boolean last = (i == keys.size() - 1);
            String fullPath = pathPrefix.isEmpty() ? key : pathPrefix + "." + key;
            String comment = comments.get(fullPath);

            sb.append(childIndent).append(JSONObject.quote(key)).append(": ");
            if (value instanceof JSONObject nested) {
                if (nested.length() == 0) {
                    sb.append("{}");
                    if (!last) sb.append(',');
                    appendComment(sb, comment);
                    sb.append('\n');
                } else {
                    sb.append('{');
                    appendComment(sb, comment);
                    sb.append('\n');
                    appendObjectEntries(sb, nested, fullPath, comments, arrayItemCommenters, depth + 2);
                    sb.append(childIndent).append('}');
                    if (!last) sb.append(',');
                    sb.append('\n');
                }
            } else if (value instanceof JSONArray array) {
                if (array.length() == 0) {
                    sb.append("[]");
                    if (!last) sb.append(',');
                    appendComment(sb, comment);
                    sb.append('\n');
                } else {
                    sb.append('[');
                    appendComment(sb, comment);
                    sb.append('\n');
                    appendArrayItems(sb, array, fullPath, comments, arrayItemCommenters, depth + 2);
                    sb.append(childIndent).append(']');
                    if (!last) sb.append(',');
                    sb.append('\n');
                }
            } else {
                sb.append(formatPrimitive(value));
                if (!last) sb.append(',');
                appendComment(sb, comment);
                sb.append('\n');
            }
        }
        sb.append(indent(depth)).append('}');
        return sb.toString();
    }

    private static void appendObjectEntries(StringBuilder sb, JSONObject obj, String pathPrefix,
                                            Map<String, String> comments,
                                            Map<String, ItemCommenter> arrayItemCommenters,
                                            int depth) throws JSONException {
        List<String> keys = new ArrayList<>();
        Iterator<String> iterator = obj.keys();
        while (iterator.hasNext()) {
            keys.add(iterator.next());
        }
        String childIndent = indent(depth);
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            Object value = obj.get(key);
            boolean last = (i == keys.size() - 1);
            String fullPath = pathPrefix.isEmpty() ? key : pathPrefix + "." + key;
            String comment = comments.get(fullPath);

            sb.append(childIndent).append(JSONObject.quote(key)).append(": ");
            if (value instanceof JSONObject nested) {
                if (nested.length() == 0) {
                    sb.append("{}");
                    if (!last) sb.append(',');
                    appendComment(sb, comment);
                    sb.append('\n');
                } else {
                    sb.append('{');
                    appendComment(sb, comment);
                    sb.append('\n');
                    appendObjectEntries(sb, nested, fullPath, comments, arrayItemCommenters, depth + 1);
                    sb.append(childIndent).append('}');
                    if (!last) sb.append(',');
                    sb.append('\n');
                }
            } else if (value instanceof JSONArray array) {
                if (array.length() == 0) {
                    sb.append("[]");
                    if (!last) sb.append(',');
                    appendComment(sb, comment);
                    sb.append('\n');
                } else {
                    sb.append('[');
                    appendComment(sb, comment);
                    sb.append('\n');
                    appendArrayItems(sb, array, fullPath, comments, arrayItemCommenters, depth + 1);
                    sb.append(childIndent).append(']');
                    if (!last) sb.append(',');
                    sb.append('\n');
                }
            } else {
                sb.append(formatPrimitive(value));
                if (!last) sb.append(',');
                appendComment(sb, comment);
                sb.append('\n');
            }
        }
    }

    private static void appendArrayItems(StringBuilder sb, JSONArray array, String arrayPath,
                                         Map<String, String> comments,
                                         Map<String, ItemCommenter> arrayItemCommenters,
                                         int depth) throws JSONException {
        String itemIndent = indent(depth);
        ItemCommenter commenter = arrayItemCommenters.get(arrayPath);
        for (int i = 0; i < array.length(); i++) {
            Object item = array.get(i);
            boolean last = (i == array.length() - 1);
            String itemComment = commenter != null ? commenter.commentFor(i) : null;

            sb.append(itemIndent);
            if (item instanceof JSONObject nested) {
                if (nested.length() == 0) {
                    sb.append("{}");
                    if (!last) sb.append(',');
                    appendComment(sb, itemComment);
                    sb.append('\n');
                } else {
                    sb.append('{');
                    appendComment(sb, itemComment);
                    sb.append('\n');
                    appendObjectEntries(sb, nested, arrayPath + "[]", comments, arrayItemCommenters, depth + 1);
                    sb.append(itemIndent).append('}');
                    if (!last) sb.append(',');
                    sb.append('\n');
                }
            } else if (item instanceof JSONArray nestedArray) {
                if (nestedArray.length() == 0) {
                    sb.append("[]");
                    if (!last) sb.append(',');
                    appendComment(sb, itemComment);
                    sb.append('\n');
                } else {
                    sb.append('[');
                    appendComment(sb, itemComment);
                    sb.append('\n');
                    appendArrayItems(sb, nestedArray, arrayPath + "[]", comments, arrayItemCommenters, depth + 1);
                    sb.append(itemIndent).append(']');
                    if (!last) sb.append(',');
                    sb.append('\n');
                }
            } else {
                sb.append(formatPrimitive(item));
                if (!last) sb.append(',');
                appendComment(sb, itemComment);
                sb.append('\n');
            }
        }
    }

    private static String formatPrimitive(Object value) throws JSONException {
        if (value == null || value == JSONObject.NULL) {
            return "null";
        }
        if (value instanceof String str) {
            return JSONObject.quote(str);
        }
        if (value instanceof Number num) {
            return JSONObject.numberToString(num);
        }
        if (value instanceof Boolean bool) {
            return bool.toString();
        }
        return JSONObject.quote(String.valueOf(value));
    }

    private static void appendComment(StringBuilder sb, String comment) {
        if (comment == null || comment.isBlank()) {
            return;
        }
        sb.append(" // ").append(comment.replace('\n', ' ').replace('\r', ' ').trim());
    }

    private static String indent(int depth) {
        return INDENT.repeat(Math.max(0, depth));
    }
}
