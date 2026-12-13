package com.example.flymestatusbarsizer.feature.wifi;

import android.graphics.RectF;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.IconPackJsonFormat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WifiIconPack {
    public static final int VERSION = 1;
    public static final int BAND_COUNT = 3;
    public static final int LEVEL_COUNT = 5;
    public static final float DEFAULT_INACTIVE_ALPHA = 0.3f;
    private static final float CLASSIC_SINGLE_VIEWPORT_W = 36f;
    private static final float CLASSIC_DUAL_VIEWPORT_W = 50f;
    private static final float CLASSIC_VIEWPORT_H = 24f;
    private static final float DIAGONAL = (float) (Math.sqrt(2d) / 2d);

    public enum Mode {
        BANDS("bands"),
        LEVELS("levels");

        public final String id;

        Mode(String id) {
            this.id = id;
        }

        public static Mode fromId(String id) {
            if ("bands".equals(id)) return BANDS;
            if ("levels".equals(id)) return LEVELS;
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_mode) + " (mode=\"" + id + "\", allowed: bands | levels)");
        }

        public String title() {
            return this == BANDS
                    ? I18n.get(R.string.ed_wifi_mode_bands)
                    : I18n.get(R.string.ed_wifi_mode_levels);
        }
    }

    public enum Slot {
        SINGLE_BAND_1(Mode.BANDS, false, false, 0),
        SINGLE_BAND_2(Mode.BANDS, false, false, 1),
        SINGLE_BAND_3(Mode.BANDS, false, false, 2),
        SINGLE_BG(Mode.BANDS, false, true, -1),
        SINGLE_EMPTY(Mode.BANDS, false, true, -1),
        DUAL_PRIMARY_BAND_1(Mode.BANDS, true, false, 0),
        DUAL_PRIMARY_BAND_2(Mode.BANDS, true, false, 1),
        DUAL_PRIMARY_BAND_3(Mode.BANDS, true, false, 2),
        DUAL_SECONDARY_BAND_1(Mode.BANDS, true, false, 0),
        DUAL_SECONDARY_BAND_2(Mode.BANDS, true, false, 1),
        DUAL_SECONDARY_BAND_3(Mode.BANDS, true, false, 2),
        DUAL_BG(Mode.BANDS, true, true, -1),
        DUAL_EMPTY(Mode.BANDS, true, true, -1),

        SINGLE_LEVEL_0(Mode.LEVELS, false, false, 0),
        SINGLE_LEVEL_1(Mode.LEVELS, false, false, 1),
        SINGLE_LEVEL_2(Mode.LEVELS, false, false, 2),
        SINGLE_LEVEL_3(Mode.LEVELS, false, false, 3),
        SINGLE_LEVEL_4(Mode.LEVELS, false, false, 4),
        DUAL_PRIMARY_LEVEL_0(Mode.LEVELS, true, false, 0),
        DUAL_PRIMARY_LEVEL_1(Mode.LEVELS, true, false, 1),
        DUAL_PRIMARY_LEVEL_2(Mode.LEVELS, true, false, 2),
        DUAL_PRIMARY_LEVEL_3(Mode.LEVELS, true, false, 3),
        DUAL_PRIMARY_LEVEL_4(Mode.LEVELS, true, false, 4),
        DUAL_SECONDARY_LEVEL_0(Mode.LEVELS, true, false, 0),
        DUAL_SECONDARY_LEVEL_1(Mode.LEVELS, true, false, 1),
        DUAL_SECONDARY_LEVEL_2(Mode.LEVELS, true, false, 2),
        DUAL_SECONDARY_LEVEL_3(Mode.LEVELS, true, false, 3),
        DUAL_SECONDARY_LEVEL_4(Mode.LEVELS, true, false, 4);

        public final Mode mode;
        public final boolean dual;
        public final boolean optional;
        public final int index;

        Slot(Mode mode, boolean dual, boolean optional, int index) {
            this.mode = mode;
            this.dual = dual;
            this.optional = optional;
            this.index = index;
        }

        public static List<Slot> forMode(Mode mode) {
            ArrayList<Slot> result = new ArrayList<>();
            for (Slot slot : values()) {
                if (slot.mode == mode) {
                    result.add(slot);
                }
            }
            return result;
        }

        public String title() {
            return switch (this) {
                case SINGLE_BAND_1, SINGLE_BAND_2, SINGLE_BAND_3 ->
                        I18n.get(R.string.ed_wifi_slot_single_band, index + 1);
                case SINGLE_BG -> I18n.get(R.string.ed_wifi_slot_single_bg);
                case SINGLE_EMPTY -> I18n.get(R.string.ed_wifi_slot_single_empty);
                case DUAL_PRIMARY_BAND_1, DUAL_PRIMARY_BAND_2, DUAL_PRIMARY_BAND_3 ->
                        I18n.get(R.string.ed_wifi_slot_dual_primary_band, index + 1);
                case DUAL_SECONDARY_BAND_1, DUAL_SECONDARY_BAND_2, DUAL_SECONDARY_BAND_3 ->
                        I18n.get(R.string.ed_wifi_slot_dual_secondary_band, index + 1);
                case DUAL_BG -> I18n.get(R.string.ed_wifi_slot_dual_bg);
                case DUAL_EMPTY -> I18n.get(R.string.ed_wifi_slot_dual_empty);
                case SINGLE_LEVEL_0, SINGLE_LEVEL_1, SINGLE_LEVEL_2, SINGLE_LEVEL_3, SINGLE_LEVEL_4 ->
                        I18n.get(R.string.ed_wifi_slot_single_level, index);
                case DUAL_PRIMARY_LEVEL_0, DUAL_PRIMARY_LEVEL_1, DUAL_PRIMARY_LEVEL_2,
                     DUAL_PRIMARY_LEVEL_3, DUAL_PRIMARY_LEVEL_4 ->
                        I18n.get(R.string.ed_wifi_slot_dual_primary_level, index);
                case DUAL_SECONDARY_LEVEL_0, DUAL_SECONDARY_LEVEL_1, DUAL_SECONDARY_LEVEL_2,
                     DUAL_SECONDARY_LEVEL_3, DUAL_SECONDARY_LEVEL_4 ->
                        I18n.get(R.string.ed_wifi_slot_dual_secondary_level, index);
            };
        }
    }

    public final String name;
    public final String json;
    public final String contentSignature;
    public final Mode mode;
    public final float inactiveAlpha;

    public final float singleWidth;
    public final float singleHeight;
    public final RectF singleVisualBounds;
    public final RingerVectorXml[] singleBands;
    public final String[] singleBandsXml;
    public final RingerVectorXml singleBackground;
    public final String singleBackgroundXml;
    public final RingerVectorXml singleEmpty;
    public final String singleEmptyXml;
    public final RingerVectorXml[] singleLevels;
    public final String[] singleLevelsXml;

    public final float dualWidth;
    public final float dualHeight;
    public final RectF dualVisualBounds;
    public final RingerVectorXml[] dualPrimaryBands;
    public final String[] dualPrimaryBandsXml;
    public final RingerVectorXml[] dualSecondaryBands;
    public final String[] dualSecondaryBandsXml;
    public final RingerVectorXml dualBackground;
    public final String dualBackgroundXml;
    public final RingerVectorXml dualEmpty;
    public final String dualEmptyXml;
    public final RingerVectorXml[] dualPrimaryLevels;
    public final String[] dualPrimaryLevelsXml;
    public final RingerVectorXml[] dualSecondaryLevels;
    public final String[] dualSecondaryLevelsXml;

    private WifiIconPack(JSONObject object) throws JSONException {
        int version = object.getInt("version");
        if (version != VERSION) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_version) + " (version=" + version + ", expected: " + VERSION + ")");
        }
        name = object.getString("name").trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_enter_pack_name) + " (name)");
        }
        mode = Mode.fromId(object.optString("mode", Mode.BANDS.id));
        inactiveAlpha = (float) object.optDouble("inactiveAlpha", DEFAULT_INACTIVE_ALPHA);
        if (!Float.isFinite(inactiveAlpha) || inactiveAlpha < 0f || inactiveAlpha > 1f) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_alpha) + " (inactiveAlpha=" + inactiveAlpha + ")");
        }

        JSONObject singleObj = object.getJSONObject("single");
        JSONObject dualObj = object.getJSONObject("dual");

        RectF sBounds = new RectF();
        RectF dBounds = new RectF();

        if (mode == Mode.BANDS) {
            singleBandsXml = readXmlArray(singleObj, "bands", BAND_COUNT, I18n.get(R.string.ed_wifi_section_single));
            singleBands = parseGroupVectors(singleBandsXml, null, null,
                    I18n.get(R.string.ed_wifi_section_single), "single.bands", sBounds);
            singleWidth = singleBands[0].getViewportWidth();
            singleHeight = singleBands[0].getViewportHeight();
            singleBackgroundXml = singleObj.optString("backgroundXml", "");
            singleBackground = parseOptionalVector(singleBackgroundXml, singleWidth, singleHeight,
                    Slot.SINGLE_BG.title() + " (single.backgroundXml)", sBounds);
            singleEmptyXml = singleObj.optString("emptyXml", "");
            singleEmpty = parseOptionalVector(singleEmptyXml, singleWidth, singleHeight,
                    Slot.SINGLE_EMPTY.title() + " (single.emptyXml)", sBounds);
            singleLevels = null;
            singleLevelsXml = null;

            dualPrimaryBandsXml = readXmlArray(dualObj, "primaryBands", BAND_COUNT, I18n.get(R.string.ed_wifi_section_dual));
            dualPrimaryBands = parseGroupVectors(dualPrimaryBandsXml, null, null,
                    I18n.get(R.string.ed_wifi_section_dual), "dual.primaryBands", dBounds);
            dualWidth = dualPrimaryBands[0].getViewportWidth();
            dualHeight = dualPrimaryBands[0].getViewportHeight();
            dualSecondaryBandsXml = readXmlArray(dualObj, "secondaryBands", BAND_COUNT, I18n.get(R.string.ed_wifi_section_dual));
            dualSecondaryBands = parseGroupVectors(dualSecondaryBandsXml, dualWidth, dualHeight,
                    I18n.get(R.string.ed_wifi_section_dual), "dual.secondaryBands", dBounds);
            dualBackgroundXml = dualObj.optString("backgroundXml", "");
            dualBackground = parseOptionalVector(dualBackgroundXml, dualWidth, dualHeight,
                    Slot.DUAL_BG.title() + " (dual.backgroundXml)", dBounds);
            dualEmptyXml = dualObj.optString("emptyXml", "");
            dualEmpty = parseOptionalVector(dualEmptyXml, dualWidth, dualHeight,
                    Slot.DUAL_EMPTY.title() + " (dual.emptyXml)", dBounds);
            dualPrimaryLevels = null;
            dualPrimaryLevelsXml = null;
            dualSecondaryLevels = null;
            dualSecondaryLevelsXml = null;
        } else {
            singleLevelsXml = readXmlArray(singleObj, "levels", LEVEL_COUNT, I18n.get(R.string.ed_wifi_section_single));
            singleLevels = parseGroupVectors(singleLevelsXml, null, null,
                    I18n.get(R.string.ed_wifi_section_single), "single.levels", sBounds);
            singleWidth = singleLevels[0].getViewportWidth();
            singleHeight = singleLevels[0].getViewportHeight();
            singleBands = null;
            singleBandsXml = null;
            singleBackground = null;
            singleBackgroundXml = "";
            singleEmpty = null;
            singleEmptyXml = "";

            dualPrimaryLevelsXml = readXmlArray(dualObj, "primaryLevels", LEVEL_COUNT, I18n.get(R.string.ed_wifi_section_dual));
            dualPrimaryLevels = parseGroupVectors(dualPrimaryLevelsXml, null, null,
                    I18n.get(R.string.ed_wifi_section_dual), "dual.primaryLevels", dBounds);
            dualWidth = dualPrimaryLevels[0].getViewportWidth();
            dualHeight = dualPrimaryLevels[0].getViewportHeight();
            dualSecondaryLevelsXml = readXmlArray(dualObj, "secondaryLevels", LEVEL_COUNT, I18n.get(R.string.ed_wifi_section_dual));
            dualSecondaryLevels = parseGroupVectors(dualSecondaryLevelsXml, dualWidth, dualHeight,
                    I18n.get(R.string.ed_wifi_section_dual), "dual.secondaryLevels", dBounds);
            dualPrimaryBands = null;
            dualPrimaryBandsXml = null;
            dualSecondaryBands = null;
            dualSecondaryBandsXml = null;
            dualBackground = null;
            dualBackgroundXml = "";
            dualEmpty = null;
            dualEmptyXml = "";
        }

        if (sBounds.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_wifi_pack_err_bounds_empty,
                    I18n.get(R.string.ed_wifi_section_single)));
        }
        if (dBounds.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_wifi_pack_err_bounds_empty,
                    I18n.get(R.string.ed_wifi_section_dual)));
        }
        singleVisualBounds = sBounds;
        dualVisualBounds = dBounds;
        json = encodeNormalized().toString();
        contentSignature = sha256(json);
    }

    public static WifiIconPack parse(String raw) {
        String stripped = IconPackJsonFormat.stripComments(raw);
        try {
            return new WifiIconPack(new JSONObject(stripped));
        } catch (JSONException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_json,
                            IconPackJsonFormat.describeJsonException(stripped, invalid)),
                    invalid);
        }
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte item : digest) {
                result.append(Character.forDigit((item >>> 4) & 0x0f, 16));
                result.append(Character.forDigit(item & 0x0f, 16));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("SHA-256 is unavailable", error);
        }
    }

    public RectF visualBounds(boolean mergedDual) {
        return mergedDual ? dualVisualBounds : singleVisualBounds;
    }

    public float aspectRatio(boolean mergedDual) {
        RectF bounds = visualBounds(mergedDual);
        if (bounds.height() <= 0f) {
            return mergedDual ? 2.0f : 1.4f;
        }
        return Math.max(0.2f, bounds.width() / bounds.height());
    }

    public String getSlotXml(Slot slot) {
        return switch (slot) {
            case SINGLE_BAND_1, SINGLE_BAND_2, SINGLE_BAND_3 ->
                    singleBandsXml == null ? "" : singleBandsXml[slot.index];
            case SINGLE_BG -> singleBackgroundXml;
            case SINGLE_EMPTY -> singleEmptyXml;
            case DUAL_PRIMARY_BAND_1, DUAL_PRIMARY_BAND_2, DUAL_PRIMARY_BAND_3 ->
                    dualPrimaryBandsXml == null ? "" : dualPrimaryBandsXml[slot.index];
            case DUAL_SECONDARY_BAND_1, DUAL_SECONDARY_BAND_2, DUAL_SECONDARY_BAND_3 ->
                    dualSecondaryBandsXml == null ? "" : dualSecondaryBandsXml[slot.index];
            case DUAL_BG -> dualBackgroundXml;
            case DUAL_EMPTY -> dualEmptyXml;
            case SINGLE_LEVEL_0, SINGLE_LEVEL_1, SINGLE_LEVEL_2, SINGLE_LEVEL_3, SINGLE_LEVEL_4 ->
                    singleLevelsXml == null ? "" : singleLevelsXml[slot.index];
            case DUAL_PRIMARY_LEVEL_0, DUAL_PRIMARY_LEVEL_1, DUAL_PRIMARY_LEVEL_2,
                 DUAL_PRIMARY_LEVEL_3, DUAL_PRIMARY_LEVEL_4 ->
                    dualPrimaryLevelsXml == null ? "" : dualPrimaryLevelsXml[slot.index];
            case DUAL_SECONDARY_LEVEL_0, DUAL_SECONDARY_LEVEL_1, DUAL_SECONDARY_LEVEL_2,
                 DUAL_SECONDARY_LEVEL_3, DUAL_SECONDARY_LEVEL_4 ->
                    dualSecondaryLevelsXml == null ? "" : dualSecondaryLevelsXml[slot.index];
        };
    }

    public RingerVectorXml getSlotVector(Slot slot) {
        return switch (slot) {
            case SINGLE_BAND_1, SINGLE_BAND_2, SINGLE_BAND_3 ->
                    singleBands == null ? null : singleBands[slot.index];
            case SINGLE_BG -> singleBackground;
            case SINGLE_EMPTY -> singleEmpty;
            case DUAL_PRIMARY_BAND_1, DUAL_PRIMARY_BAND_2, DUAL_PRIMARY_BAND_3 ->
                    dualPrimaryBands == null ? null : dualPrimaryBands[slot.index];
            case DUAL_SECONDARY_BAND_1, DUAL_SECONDARY_BAND_2, DUAL_SECONDARY_BAND_3 ->
                    dualSecondaryBands == null ? null : dualSecondaryBands[slot.index];
            case DUAL_BG -> dualBackground;
            case DUAL_EMPTY -> dualEmpty;
            case SINGLE_LEVEL_0, SINGLE_LEVEL_1, SINGLE_LEVEL_2, SINGLE_LEVEL_3, SINGLE_LEVEL_4 ->
                    singleLevels == null ? null : singleLevels[slot.index];
            case DUAL_PRIMARY_LEVEL_0, DUAL_PRIMARY_LEVEL_1, DUAL_PRIMARY_LEVEL_2,
                 DUAL_PRIMARY_LEVEL_3, DUAL_PRIMARY_LEVEL_4 ->
                    dualPrimaryLevels == null ? null : dualPrimaryLevels[slot.index];
            case DUAL_SECONDARY_LEVEL_0, DUAL_SECONDARY_LEVEL_1, DUAL_SECONDARY_LEVEL_2,
                 DUAL_SECONDARY_LEVEL_3, DUAL_SECONDARY_LEVEL_4 ->
                    dualSecondaryLevels == null ? null : dualSecondaryLevels[slot.index];
        };
    }

    public WifiIconPack withName(String newName) {
        try {
            JSONObject obj = new JSONObject(json);
            obj.put("name", newName);
            return new WifiIconPack(obj);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    public WifiIconPack withInactiveAlpha(float newAlpha) {
        try {
            JSONObject obj = new JSONObject(json);
            obj.put("inactiveAlpha", newAlpha);
            return new WifiIconPack(obj);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    public WifiIconPack withUpdatedSlot(Slot slot, String xml) {
        if (slot.mode != mode) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_wifi_pack_err_mode));
        }
        try {
            JSONObject obj = new JSONObject(json);
            JSONObject group = obj.getJSONObject(slot.dual ? "dual" : "single");
            switch (slot) {
                case SINGLE_BAND_1, SINGLE_BAND_2, SINGLE_BAND_3 ->
                        group.getJSONArray("bands").put(slot.index, xml);
                case SINGLE_BG, DUAL_BG -> group.put("backgroundXml", xml == null ? "" : xml);
                case SINGLE_EMPTY, DUAL_EMPTY -> group.put("emptyXml", xml == null ? "" : xml);
                case DUAL_PRIMARY_BAND_1, DUAL_PRIMARY_BAND_2, DUAL_PRIMARY_BAND_3 ->
                        group.getJSONArray("primaryBands").put(slot.index, xml);
                case DUAL_SECONDARY_BAND_1, DUAL_SECONDARY_BAND_2, DUAL_SECONDARY_BAND_3 ->
                        group.getJSONArray("secondaryBands").put(slot.index, xml);
                case SINGLE_LEVEL_0, SINGLE_LEVEL_1, SINGLE_LEVEL_2, SINGLE_LEVEL_3, SINGLE_LEVEL_4 ->
                        group.getJSONArray("levels").put(slot.index, xml);
                case DUAL_PRIMARY_LEVEL_0, DUAL_PRIMARY_LEVEL_1, DUAL_PRIMARY_LEVEL_2,
                     DUAL_PRIMARY_LEVEL_3, DUAL_PRIMARY_LEVEL_4 ->
                        group.getJSONArray("primaryLevels").put(slot.index, xml);
                case DUAL_SECONDARY_LEVEL_0, DUAL_SECONDARY_LEVEL_1, DUAL_SECONDARY_LEVEL_2,
                     DUAL_SECONDARY_LEVEL_3, DUAL_SECONDARY_LEVEL_4 ->
                        group.getJSONArray("secondaryLevels").put(slot.index, xml);
            }
            return new WifiIconPack(obj);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    private JSONObject encodeNormalized() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("version", VERSION);
        root.put("name", name);
        root.put("mode", mode.id);
        root.put("inactiveAlpha", inactiveAlpha);
        JSONObject singleObj = new JSONObject();
        JSONObject dualObj = new JSONObject();
        if (mode == Mode.BANDS) {
            singleObj.put("bands", toJsonArray(singleBandsXml));
            if (!singleBackgroundXml.isBlank()) singleObj.put("backgroundXml", singleBackgroundXml);
            if (!singleEmptyXml.isBlank()) singleObj.put("emptyXml", singleEmptyXml);
            dualObj.put("primaryBands", toJsonArray(dualPrimaryBandsXml));
            dualObj.put("secondaryBands", toJsonArray(dualSecondaryBandsXml));
            if (!dualBackgroundXml.isBlank()) dualObj.put("backgroundXml", dualBackgroundXml);
            if (!dualEmptyXml.isBlank()) dualObj.put("emptyXml", dualEmptyXml);
        } else {
            singleObj.put("levels", toJsonArray(singleLevelsXml));
            dualObj.put("primaryLevels", toJsonArray(dualPrimaryLevelsXml));
            dualObj.put("secondaryLevels", toJsonArray(dualSecondaryLevelsXml));
        }
        root.put("single", singleObj);
        root.put("dual", dualObj);
        return root;
    }

    private static JSONArray toJsonArray(String[] values) {
        JSONArray array = new JSONArray();
        for (String value : values) {
            array.put(value);
        }
        return array;
    }

    private static String[] readXmlArray(JSONObject object, String key, int expectedLength,
                                         String groupLabel) throws JSONException {
        JSONArray array = object.optJSONArray(key);
        if (array == null || array.length() != expectedLength) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_slot_missing, groupLabel + " · " + key));
        }
        String[] result = new String[expectedLength];
        for (int i = 0; i < expectedLength; i++) {
            String xml = array.optString(i, "");
            if (xml.isBlank()) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_wifi_pack_err_slot_missing,
                        groupLabel + " · " + key + "[" + i + "]"));
            }
            result[i] = xml;
        }
        return result;
    }

    private static RingerVectorXml[] parseGroupVectors(String[] xmls, Float expectedW, Float expectedH,
                                                       String groupLabel, String fieldPath, RectF outBounds) {
        RingerVectorXml[] vectors = new RingerVectorXml[xmls.length];
        float width = expectedW == null ? -1f : expectedW;
        float height = expectedH == null ? -1f : expectedH;
        for (int i = 0; i < xmls.length; i++) {
            String itemLabel = groupLabel + " (" + fieldPath + "[" + i + "])";
            RingerVectorXml vector;
            try {
                vector = RingerVectorXml.parse(xmls[i]);
            } catch (IllegalArgumentException invalid) {
                throw new IllegalArgumentException(
                        I18n.get(R.string.ed_json_err_field_detail, itemLabel, invalid.getMessage()), invalid);
            }
            if (!vector.supportsRawDrawing()) {
                throw new IllegalArgumentException(
                        I18n.get(R.string.ed_wifi_pack_err_unsupported_vector, itemLabel));
            }
            if (width < 0f) {
                width = vector.getViewportWidth();
                height = vector.getViewportHeight();
            } else if (vector.getViewportWidth() != width || vector.getViewportHeight() != height) {
                throw new IllegalArgumentException(
                        I18n.get(R.string.ed_wifi_pack_err_viewport_mismatch, itemLabel)
                                + " (" + IconPackJsonFormat.formatViewport(vector.getViewportWidth(), vector.getViewportHeight())
                                + " != " + IconPackJsonFormat.formatViewport(width, height) + ")");
            }
            vector.unionDrawingBounds(outBounds);
            vectors[i] = vector;
        }
        return vectors;
    }

    private static RingerVectorXml parseOptionalVector(String xml, float expectedW, float expectedH,
                                                       String label, RectF outBounds) {
        if (xml == null || xml.isBlank()) {
            return null;
        }
        RingerVectorXml vector;
        try {
            vector = RingerVectorXml.parse(xml);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_json_err_field_detail, label, invalid.getMessage()), invalid);
        }
        if (!vector.supportsRawDrawing()) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_unsupported_vector, label));
        }
        if (vector.getViewportWidth() != expectedW || vector.getViewportHeight() != expectedH) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_pack_err_viewport_mismatch, label)
                            + " (" + IconPackJsonFormat.formatViewport(vector.getViewportWidth(), vector.getViewportHeight())
                            + " != " + IconPackJsonFormat.formatViewport(expectedW, expectedH) + ")");
        }
        vector.unionDrawingBounds(outBounds);
        return vector;
    }

    /**
     * Converts classic Wi-Fi geometry parameters into an editable BANDS-mode vector pack.
     */
    public static WifiIconPack createClassicVectorTemplate(String name, int bandGapPct) {
        float gapRatio = clampGapRatio(bandGapPct);
        String[] singlePaths = buildClassicBandPaths(18f, 23f, 22f, gapRatio);
        String[] dualPrimaryPaths = buildClassicBandPaths(17f, 23f, 22f, gapRatio);
        String[] dualSecondaryPaths = buildClassicBandPaths(39f, 23f, 12.2f, gapRatio);

        String[] singleBands = new String[BAND_COUNT];
        String[] dualPrimary = new String[BAND_COUNT];
        String[] dualSecondary = new String[BAND_COUNT];
        for (int i = 0; i < BAND_COUNT; i++) {
            singleBands[i] = wrapVector(CLASSIC_SINGLE_VIEWPORT_W, CLASSIC_VIEWPORT_H,
                    singlePaths[i], "#FFFFFFFF");
            dualPrimary[i] = wrapVector(CLASSIC_DUAL_VIEWPORT_W, CLASSIC_VIEWPORT_H,
                    dualPrimaryPaths[i], "#FFFFFFFF");
            dualSecondary[i] = wrapVector(CLASSIC_DUAL_VIEWPORT_W, CLASSIC_VIEWPORT_H,
                    dualSecondaryPaths[i], "#FFFFFFFF");
        }

        try {
            JSONObject singleObj = new JSONObject().put("bands", toJsonArray(singleBands));
            JSONObject dualObj = new JSONObject()
                    .put("primaryBands", toJsonArray(dualPrimary))
                    .put("secondaryBands", toJsonArray(dualSecondary));
            JSONObject root = new JSONObject()
                    .put("version", VERSION)
                    .put("name", name)
                    .put("mode", Mode.BANDS.id)
                    .put("inactiveAlpha", DEFAULT_INACTIVE_ALPHA)
                    .put("single", singleObj)
                    .put("dual", dualObj);
            return new WifiIconPack(root);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    /**
     * Creates a ready-to-edit LEVELS-mode vector pack based on classic Wi-Fi geometry.
     */
    public static WifiIconPack createDefaultLevelsTemplate(String name, int bandGapPct) {
        float gapRatio = clampGapRatio(bandGapPct);
        String[] singlePaths = buildClassicBandPaths(18f, 23f, 22f, gapRatio);
        String[] dualPrimaryPaths = buildClassicBandPaths(17f, 23f, 22f, gapRatio);
        String[] dualSecondaryPaths = buildClassicBandPaths(39f, 23f, 12.2f, gapRatio);

        String[] singleLevels = new String[LEVEL_COUNT];
        String[] dualPrimaryLevels = new String[LEVEL_COUNT];
        String[] dualSecondaryLevels = new String[LEVEL_COUNT];

        for (int level = 0; level < LEVEL_COUNT; level++) {
            int activeBands = resolveActiveBandsForLevel(level);
            StringBuilder sBody = new StringBuilder();
            StringBuilder dpBody = new StringBuilder();
            StringBuilder dsBody = new StringBuilder();
            for (int i = 0; i < BAND_COUNT; i++) {
                String fill = i < activeBands ? "#FFFFFFFF" : "#4DFFFFFF";
                sBody.append("<path android:fillColor='").append(fill)
                        .append("' android:pathData='").append(singlePaths[i]).append("'/>");
                dpBody.append("<path android:fillColor='").append(fill)
                        .append("' android:pathData='").append(dualPrimaryPaths[i]).append("'/>");
                dsBody.append("<path android:fillColor='").append(fill)
                        .append("' android:pathData='").append(dualSecondaryPaths[i]).append("'/>");
            }
            singleLevels[level] = wrapVectorRaw(CLASSIC_SINGLE_VIEWPORT_W, CLASSIC_VIEWPORT_H, sBody.toString());
            dualPrimaryLevels[level] = wrapVectorRaw(CLASSIC_DUAL_VIEWPORT_W, CLASSIC_VIEWPORT_H, dpBody.toString());
            dualSecondaryLevels[level] = wrapVectorRaw(CLASSIC_DUAL_VIEWPORT_W, CLASSIC_VIEWPORT_H, dsBody.toString());
        }

        try {
            JSONObject singleObj = new JSONObject().put("levels", toJsonArray(singleLevels));
            JSONObject dualObj = new JSONObject()
                    .put("primaryLevels", toJsonArray(dualPrimaryLevels))
                    .put("secondaryLevels", toJsonArray(dualSecondaryLevels));
            JSONObject root = new JSONObject()
                    .put("version", VERSION)
                    .put("name", name)
                    .put("mode", Mode.LEVELS.id)
                    .put("inactiveAlpha", DEFAULT_INACTIVE_ALPHA)
                    .put("single", singleObj)
                    .put("dual", dualObj);
            return new WifiIconPack(root);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    public static int resolveActiveBandsForLevel(int level) {
        if (level <= 0) {
            return 1;
        }
        if (level == 1) {
            return 2;
        }
        return 3;
    }

    private static float clampGapRatio(int bandGapPct) {
        return Math.max(40, Math.min(120, bandGapPct)) / 100f;
    }

    static String[] buildClassicBandPaths(float cx, float cy, float maxOuterRadius, float gapRatio) {
        float thickness = maxOuterRadius / (2f + 1.5f + 2f * gapRatio);
        float gap = thickness * gapRatio;
        float sectorOuter = thickness * 1.5f;
        float innerIn = sectorOuter + gap;
        float innerOut = innerIn + thickness;
        float outerIn = innerOut + gap;
        float outerOut = outerIn + thickness;
        return new String[]{
                wifiSectorPath(cx, cy, sectorOuter),
                wifiArcBandPath(cx, cy, innerIn, innerOut),
                wifiArcBandPath(cx, cy, outerIn, outerOut)
        };
    }

    static String wifiSectorPath(float cx, float cy, float r) {
        float x1 = cx - r * DIAGONAL;
        float y1 = cy - r * DIAGONAL;
        float x2 = cx + r * DIAGONAL;
        float y2 = cy - r * DIAGONAL;
        return String.format(Locale.US, "M%s,%sL%s,%sA%s,%s 0 0,1 %s,%sZ",
                fmt(cx), fmt(cy),
                fmt(x1), fmt(y1),
                fmt(r), fmt(r),
                fmt(x2), fmt(y2));
    }

    static String wifiArcBandPath(float cx, float cy, float rIn, float rOut) {
        float ox1 = cx - rOut * DIAGONAL;
        float oy1 = cy - rOut * DIAGONAL;
        float ox2 = cx + rOut * DIAGONAL;
        float oy2 = cy - rOut * DIAGONAL;
        float ix2 = cx + rIn * DIAGONAL;
        float iy2 = cy - rIn * DIAGONAL;
        float ix1 = cx - rIn * DIAGONAL;
        float iy1 = cy - rIn * DIAGONAL;
        return String.format(Locale.US, "M%s,%sA%s,%s 0 0,1 %s,%sL%s,%sA%s,%s 0 0,0 %s,%sZ",
                fmt(ox1), fmt(oy1),
                fmt(rOut), fmt(rOut),
                fmt(ox2), fmt(oy2),
                fmt(ix2), fmt(iy2),
                fmt(rIn), fmt(rIn),
                fmt(ix1), fmt(iy1));
    }

    static String circlePath(float cx, float cy, float r) {
        return String.format(Locale.US, "M%s,%sA%s,%s 0 1,0 %s,%sA%s,%s 0 1,0 %s,%sZ",
                fmt(cx - r), fmt(cy),
                fmt(r), fmt(r),
                fmt(cx + r), fmt(cy),
                fmt(r), fmt(r),
                fmt(cx - r), fmt(cy));
    }

    static String roundRectPath(float x, float y, float w, float h, float r) {
        float cr = Math.max(0f, Math.min(r, Math.min(w, h) * 0.5f));
        if (cr <= 0.01f) {
            return String.format(Locale.US, "M%s,%sH%sV%sH%sZ",
                    fmt(x), fmt(y), fmt(x + w), fmt(y + h), fmt(x));
        }
        float right = x + w;
        float bottom = y + h;
        return String.format(Locale.US,
                "M%s,%sH%sQ%s,%s %s,%sV%sQ%s,%s %s,%sH%sQ%s,%s %s,%sV%sQ%s,%s %s,%sZ",
                fmt(x + cr), fmt(y),
                fmt(right - cr), fmt(right), fmt(y), fmt(right), fmt(y + cr),
                fmt(bottom - cr), fmt(right), fmt(bottom), fmt(right - cr), fmt(bottom),
                fmt(x + cr), fmt(x), fmt(bottom), fmt(x), fmt(bottom - cr),
                fmt(y + cr), fmt(x), fmt(y), fmt(x + cr), fmt(y));
    }

    static String wrapVector(float w, float h, String pathData, String fillColor) {
        return wrapVectorRaw(w, h, "<path android:fillColor='" + fillColor + "' android:pathData='" + pathData + "'/>");
    }

    static String wrapVectorRaw(float w, float h, String body) {
        return String.format(Locale.US,
                "<vector xmlns:android='http://schemas.android.com/apk/res/android' "
                        + "android:width='%sdp' android:height='%sdp' "
                        + "android:viewportWidth='%s' android:viewportHeight='%s'>%s</vector>",
                fmt(w), fmt(h), fmt(w), fmt(h), body);
    }

    private static String fmt(float value) {
        float rounded = Math.round(value * 100f) / 100f;
        if (rounded == (int) rounded) {
            return Integer.toString((int) rounded);
        }
        return String.format(Locale.US, "%.2f", rounded)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }
}
