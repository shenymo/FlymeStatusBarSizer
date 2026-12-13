package com.example.flymestatusbarsizer.feature.signal;

import android.graphics.RectF;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.IconPackJsonFormat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SignalIconPack {
    public static final int VERSION = 1;
    public static final float DEFAULT_INACTIVE_ALPHA = 0.3f;
    private static final float CLASSIC_VIEWPORT_W = 36f;
    private static final float CLASSIC_VIEWPORT_H = 24f;

    public enum Mode {
        BARS("bars"),
        LEVELS("levels");

        public final String id;

        Mode(String id) {
            this.id = id;
        }

        public static Mode fromId(String id) {
            if ("bars".equals(id)) return BARS;
            if ("levels".equals(id)) return LEVELS;
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_sig_pack_err_mode) + " (mode=\"" + id + "\", allowed: bars | levels)");
        }

        public String title() {
            return this == BARS
                    ? I18n.get(R.string.ed_sig_mode_bars)
                    : I18n.get(R.string.ed_sig_mode_levels);
        }
    }

    public enum Slot {
        SINGLE_BAR_1(Mode.BARS, false, false, 0),
        SINGLE_BAR_2(Mode.BARS, false, false, 1),
        SINGLE_BAR_3(Mode.BARS, false, false, 2),
        SINGLE_BAR_4(Mode.BARS, false, false, 3),
        SINGLE_BG(Mode.BARS, false, true, -1),
        SINGLE_EMPTY(Mode.BARS, false, true, -1),
        DUAL_PRIMARY_BAR_1(Mode.BARS, true, false, 0),
        DUAL_PRIMARY_BAR_2(Mode.BARS, true, false, 1),
        DUAL_PRIMARY_BAR_3(Mode.BARS, true, false, 2),
        DUAL_PRIMARY_BAR_4(Mode.BARS, true, false, 3),
        DUAL_SECONDARY_BAR_1(Mode.BARS, true, false, 0),
        DUAL_SECONDARY_BAR_2(Mode.BARS, true, false, 1),
        DUAL_SECONDARY_BAR_3(Mode.BARS, true, false, 2),
        DUAL_SECONDARY_BAR_4(Mode.BARS, true, false, 3),
        DUAL_BG(Mode.BARS, true, true, -1),
        DUAL_EMPTY(Mode.BARS, true, true, -1),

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
                case SINGLE_BAR_1, SINGLE_BAR_2, SINGLE_BAR_3, SINGLE_BAR_4 ->
                        I18n.get(R.string.ed_sig_slot_single_bar, index + 1);
                case SINGLE_BG -> I18n.get(R.string.ed_sig_slot_single_bg);
                case SINGLE_EMPTY -> I18n.get(R.string.ed_sig_slot_single_empty);
                case DUAL_PRIMARY_BAR_1, DUAL_PRIMARY_BAR_2, DUAL_PRIMARY_BAR_3, DUAL_PRIMARY_BAR_4 ->
                        I18n.get(R.string.ed_sig_slot_dual_primary_bar, index + 1);
                case DUAL_SECONDARY_BAR_1, DUAL_SECONDARY_BAR_2, DUAL_SECONDARY_BAR_3, DUAL_SECONDARY_BAR_4 ->
                        I18n.get(R.string.ed_sig_slot_dual_secondary_bar, index + 1);
                case DUAL_BG -> I18n.get(R.string.ed_sig_slot_dual_bg);
                case DUAL_EMPTY -> I18n.get(R.string.ed_sig_slot_dual_empty);
                case SINGLE_LEVEL_0, SINGLE_LEVEL_1, SINGLE_LEVEL_2, SINGLE_LEVEL_3, SINGLE_LEVEL_4 ->
                        I18n.get(R.string.ed_sig_slot_single_level, index);
                case DUAL_PRIMARY_LEVEL_0, DUAL_PRIMARY_LEVEL_1, DUAL_PRIMARY_LEVEL_2,
                     DUAL_PRIMARY_LEVEL_3, DUAL_PRIMARY_LEVEL_4 ->
                        I18n.get(R.string.ed_sig_slot_dual_primary_level, index);
                case DUAL_SECONDARY_LEVEL_0, DUAL_SECONDARY_LEVEL_1, DUAL_SECONDARY_LEVEL_2,
                     DUAL_SECONDARY_LEVEL_3, DUAL_SECONDARY_LEVEL_4 ->
                        I18n.get(R.string.ed_sig_slot_dual_secondary_level, index);
            };
        }
    }

    public final String name;
    public final String json;
    public final Mode mode;
    public final float inactiveAlpha;

    public final float singleWidth;
    public final float singleHeight;
    public final RectF singleVisualBounds;
    public final RingerVectorXml[] singleBars;
    public final String[] singleBarsXml;
    public final RingerVectorXml singleBackground;
    public final String singleBackgroundXml;
    public final RingerVectorXml singleEmpty;
    public final String singleEmptyXml;
    public final RingerVectorXml[] singleLevels;
    public final String[] singleLevelsXml;

    public final float dualWidth;
    public final float dualHeight;
    public final RectF dualVisualBounds;
    public final RingerVectorXml[] dualPrimaryBars;
    public final String[] dualPrimaryBarsXml;
    public final RingerVectorXml[] dualSecondaryBars;
    public final String[] dualSecondaryBarsXml;
    public final RingerVectorXml dualBackground;
    public final String dualBackgroundXml;
    public final RingerVectorXml dualEmpty;
    public final String dualEmptyXml;
    public final RingerVectorXml[] dualPrimaryLevels;
    public final String[] dualPrimaryLevelsXml;
    public final RingerVectorXml[] dualSecondaryLevels;
    public final String[] dualSecondaryLevelsXml;

    private SignalIconPack(JSONObject object) throws JSONException {
        int version = object.getInt("version");
        if (version != VERSION) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_sig_pack_err_version) + " (version=" + version + ", expected: " + VERSION + ")");
        }
        name = object.getString("name").trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_enter_pack_name) + " (name)");
        }
        mode = Mode.fromId(object.optString("mode", Mode.BARS.id));
        inactiveAlpha = (float) object.optDouble("inactiveAlpha", DEFAULT_INACTIVE_ALPHA);
        if (!Float.isFinite(inactiveAlpha) || inactiveAlpha < 0f || inactiveAlpha > 1f) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_sig_pack_err_alpha) + " (inactiveAlpha=" + inactiveAlpha + ")");
        }

        JSONObject singleObj = object.getJSONObject("single");
        JSONObject dualObj = object.getJSONObject("dual");

        RectF sBounds = new RectF();
        RectF dBounds = new RectF();

        if (mode == Mode.BARS) {
            singleBarsXml = readXmlArray(singleObj, "bars", 4, I18n.get(R.string.ed_sig_section_single));
            singleBars = parseGroupVectors(singleBarsXml, null, null,
                    I18n.get(R.string.ed_sig_section_single), "single.bars", sBounds);
            singleWidth = singleBars[0].getViewportWidth();
            singleHeight = singleBars[0].getViewportHeight();
            singleBackgroundXml = singleObj.optString("backgroundXml", "");
            singleBackground = parseOptionalVector(singleBackgroundXml, singleWidth, singleHeight,
                    Slot.SINGLE_BG.title() + " (single.backgroundXml)", sBounds);
            singleEmptyXml = singleObj.optString("emptyXml", "");
            singleEmpty = parseOptionalVector(singleEmptyXml, singleWidth, singleHeight,
                    Slot.SINGLE_EMPTY.title() + " (single.emptyXml)", sBounds);
            singleLevels = null;
            singleLevelsXml = null;

            dualPrimaryBarsXml = readXmlArray(dualObj, "primaryBars", 4, I18n.get(R.string.ed_sig_section_dual));
            dualPrimaryBars = parseGroupVectors(dualPrimaryBarsXml, null, null,
                    I18n.get(R.string.ed_sig_section_dual), "dual.primaryBars", dBounds);
            dualWidth = dualPrimaryBars[0].getViewportWidth();
            dualHeight = dualPrimaryBars[0].getViewportHeight();
            dualSecondaryBarsXml = readXmlArray(dualObj, "secondaryBars", 4, I18n.get(R.string.ed_sig_section_dual));
            dualSecondaryBars = parseGroupVectors(dualSecondaryBarsXml, dualWidth, dualHeight,
                    I18n.get(R.string.ed_sig_section_dual), "dual.secondaryBars", dBounds);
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
            singleLevelsXml = readXmlArray(singleObj, "levels", 5, I18n.get(R.string.ed_sig_section_single));
            singleLevels = parseGroupVectors(singleLevelsXml, null, null,
                    I18n.get(R.string.ed_sig_section_single), "single.levels", sBounds);
            singleWidth = singleLevels[0].getViewportWidth();
            singleHeight = singleLevels[0].getViewportHeight();
            singleBars = null;
            singleBarsXml = null;
            singleBackground = null;
            singleBackgroundXml = "";
            singleEmpty = null;
            singleEmptyXml = "";

            dualPrimaryLevelsXml = readXmlArray(dualObj, "primaryLevels", 5, I18n.get(R.string.ed_sig_section_dual));
            dualPrimaryLevels = parseGroupVectors(dualPrimaryLevelsXml, null, null,
                    I18n.get(R.string.ed_sig_section_dual), "dual.primaryLevels", dBounds);
            dualWidth = dualPrimaryLevels[0].getViewportWidth();
            dualHeight = dualPrimaryLevels[0].getViewportHeight();
            dualSecondaryLevelsXml = readXmlArray(dualObj, "secondaryLevels", 5, I18n.get(R.string.ed_sig_section_dual));
            dualSecondaryLevels = parseGroupVectors(dualSecondaryLevelsXml, dualWidth, dualHeight,
                    I18n.get(R.string.ed_sig_section_dual), "dual.secondaryLevels", dBounds);
            dualPrimaryBars = null;
            dualPrimaryBarsXml = null;
            dualSecondaryBars = null;
            dualSecondaryBarsXml = null;
            dualBackground = null;
            dualBackgroundXml = "";
            dualEmpty = null;
            dualEmptyXml = "";
        }

        if (sBounds.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_sig_pack_err_bounds_empty,
                    I18n.get(R.string.ed_sig_section_single)));
        }
        if (dBounds.isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_sig_pack_err_bounds_empty,
                    I18n.get(R.string.ed_sig_section_dual)));
        }
        singleVisualBounds = sBounds;
        dualVisualBounds = dBounds;
        json = encodeNormalized().toString();
    }

    public static SignalIconPack parse(String raw) {
        String stripped = IconPackJsonFormat.stripComments(raw);
        try {
            return new SignalIconPack(new JSONObject(stripped));
        } catch (JSONException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_sig_pack_err_json,
                            IconPackJsonFormat.describeJsonException(stripped, invalid)),
                    invalid);
        }
    }

    public RectF visualBounds(boolean mergedDual) {
        return mergedDual ? dualVisualBounds : singleVisualBounds;
    }

    public float aspectRatio(boolean mergedDual) {
        RectF bounds = visualBounds(mergedDual);
        if (bounds.height() <= 0f) {
            return 1.5f;
        }
        return Math.max(0.2f, bounds.width() / bounds.height());
    }

    public String getSlotXml(Slot slot) {
        return switch (slot) {
            case SINGLE_BAR_1, SINGLE_BAR_2, SINGLE_BAR_3, SINGLE_BAR_4 ->
                    singleBarsXml == null ? "" : singleBarsXml[slot.index];
            case SINGLE_BG -> singleBackgroundXml;
            case SINGLE_EMPTY -> singleEmptyXml;
            case DUAL_PRIMARY_BAR_1, DUAL_PRIMARY_BAR_2, DUAL_PRIMARY_BAR_3, DUAL_PRIMARY_BAR_4 ->
                    dualPrimaryBarsXml == null ? "" : dualPrimaryBarsXml[slot.index];
            case DUAL_SECONDARY_BAR_1, DUAL_SECONDARY_BAR_2, DUAL_SECONDARY_BAR_3, DUAL_SECONDARY_BAR_4 ->
                    dualSecondaryBarsXml == null ? "" : dualSecondaryBarsXml[slot.index];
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
            case SINGLE_BAR_1, SINGLE_BAR_2, SINGLE_BAR_3, SINGLE_BAR_4 ->
                    singleBars == null ? null : singleBars[slot.index];
            case SINGLE_BG -> singleBackground;
            case SINGLE_EMPTY -> singleEmpty;
            case DUAL_PRIMARY_BAR_1, DUAL_PRIMARY_BAR_2, DUAL_PRIMARY_BAR_3, DUAL_PRIMARY_BAR_4 ->
                    dualPrimaryBars == null ? null : dualPrimaryBars[slot.index];
            case DUAL_SECONDARY_BAR_1, DUAL_SECONDARY_BAR_2, DUAL_SECONDARY_BAR_3, DUAL_SECONDARY_BAR_4 ->
                    dualSecondaryBars == null ? null : dualSecondaryBars[slot.index];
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

    public SignalIconPack withName(String newName) {
        try {
            JSONObject obj = new JSONObject(json);
            obj.put("name", newName);
            return new SignalIconPack(obj);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    public SignalIconPack withInactiveAlpha(float newAlpha) {
        try {
            JSONObject obj = new JSONObject(json);
            obj.put("inactiveAlpha", newAlpha);
            return new SignalIconPack(obj);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    public SignalIconPack withUpdatedSlot(Slot slot, String xml) {
        if (slot.mode != mode) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_sig_pack_err_mode));
        }
        try {
            JSONObject obj = new JSONObject(json);
            JSONObject group = obj.getJSONObject(slot.dual ? "dual" : "single");
            switch (slot) {
                case SINGLE_BAR_1, SINGLE_BAR_2, SINGLE_BAR_3, SINGLE_BAR_4 ->
                        group.getJSONArray("bars").put(slot.index, xml);
                case SINGLE_BG, DUAL_BG -> group.put("backgroundXml", xml == null ? "" : xml);
                case SINGLE_EMPTY, DUAL_EMPTY -> group.put("emptyXml", xml == null ? "" : xml);
                case DUAL_PRIMARY_BAR_1, DUAL_PRIMARY_BAR_2, DUAL_PRIMARY_BAR_3, DUAL_PRIMARY_BAR_4 ->
                        group.getJSONArray("primaryBars").put(slot.index, xml);
                case DUAL_SECONDARY_BAR_1, DUAL_SECONDARY_BAR_2, DUAL_SECONDARY_BAR_3, DUAL_SECONDARY_BAR_4 ->
                        group.getJSONArray("secondaryBars").put(slot.index, xml);
                case SINGLE_LEVEL_0, SINGLE_LEVEL_1, SINGLE_LEVEL_2, SINGLE_LEVEL_3, SINGLE_LEVEL_4 ->
                        group.getJSONArray("levels").put(slot.index, xml);
                case DUAL_PRIMARY_LEVEL_0, DUAL_PRIMARY_LEVEL_1, DUAL_PRIMARY_LEVEL_2,
                     DUAL_PRIMARY_LEVEL_3, DUAL_PRIMARY_LEVEL_4 ->
                        group.getJSONArray("primaryLevels").put(slot.index, xml);
                case DUAL_SECONDARY_LEVEL_0, DUAL_SECONDARY_LEVEL_1, DUAL_SECONDARY_LEVEL_2,
                     DUAL_SECONDARY_LEVEL_3, DUAL_SECONDARY_LEVEL_4 ->
                        group.getJSONArray("secondaryLevels").put(slot.index, xml);
            }
            return new SignalIconPack(obj);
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
        if (mode == Mode.BARS) {
            singleObj.put("bars", toJsonArray(singleBarsXml));
            if (!singleBackgroundXml.isBlank()) singleObj.put("backgroundXml", singleBackgroundXml);
            if (!singleEmptyXml.isBlank()) singleObj.put("emptyXml", singleEmptyXml);
            dualObj.put("primaryBars", toJsonArray(dualPrimaryBarsXml));
            dualObj.put("secondaryBars", toJsonArray(dualSecondaryBarsXml));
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
                    I18n.get(R.string.ed_sig_pack_err_slot_missing, groupLabel + " · " + key));
        }
        String[] result = new String[expectedLength];
        for (int i = 0; i < expectedLength; i++) {
            String xml = array.optString(i, "");
            if (xml.isBlank()) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_sig_pack_err_slot_missing,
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
                        I18n.get(R.string.ed_sig_pack_err_unsupported_vector, itemLabel));
            }
            if (width < 0f) {
                width = vector.getViewportWidth();
                height = vector.getViewportHeight();
            } else if (vector.getViewportWidth() != width || vector.getViewportHeight() != height) {
                throw new IllegalArgumentException(
                        I18n.get(R.string.ed_sig_pack_err_viewport_mismatch, itemLabel)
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
                    I18n.get(R.string.ed_sig_pack_err_unsupported_vector, label));
        }
        if (vector.getViewportWidth() != expectedW || vector.getViewportHeight() != expectedH) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_sig_pack_err_viewport_mismatch, label)
                            + " (" + IconPackJsonFormat.formatViewport(vector.getViewportWidth(), vector.getViewportHeight())
                            + " != " + IconPackJsonFormat.formatViewport(expectedW, expectedH) + ")");
        }
        vector.unionDrawingBounds(outBounds);
        return vector;
    }

    /**
     * Converts classic slider parameters into an equivalent editable BARS-mode vector pack.
     */
    public static SignalIconPack createClassicVectorTemplate(String name,
                                                             int bar1Pct, int bar2Pct, int bar3Pct,
                                                             int barCornerPct, int dotCornerPct) {
        float[] ratios = new float[]{
                clampPercent(bar1Pct), clampPercent(bar2Pct), clampPercent(bar3Pct), 1f
        };
        float barCorner = clampPercent(barCornerPct);
        float dotCorner = clampPercent(dotCornerPct);
        float gap = CLASSIC_VIEWPORT_W * 0.08f;
        float barW = (CLASSIC_VIEWPORT_W - gap * 3f) / 4f;

        String[] singleBars = new String[4];
        for (int i = 0; i < 4; i++) {
            float h = Math.max(0.5f, CLASSIC_VIEWPORT_H * ratios[i]);
            float x = i * (barW + gap);
            float y = CLASSIC_VIEWPORT_H - h;
            float r = Math.min(barW, h) * 0.5f * barCorner;
            singleBars[i] = wrapVector(CLASSIC_VIEWPORT_W, CLASSIC_VIEWPORT_H,
                    roundRectPath(x, y, barW, h, r), "#FFFFFFFF");
        }

        float dotRadius = barW / 2f;
        float dotCenterY = CLASSIC_VIEWPORT_H - dotRadius;
        float baseBottom = CLASSIC_VIEWPORT_H - dotRadius * 2f - CLASSIC_VIEWPORT_H * 0.08f;
        float barAreaH = Math.max(1f, baseBottom);

        String[] dualPrimary = new String[4];
        String[] dualSecondary = new String[4];
        for (int i = 0; i < 4; i++) {
            float x = i * (barW + gap);
            float h = Math.max(0.5f, barAreaH * ratios[i]);
            float y = baseBottom - h;
            float r = Math.min(barW, h) * 0.5f * barCorner;
            dualPrimary[i] = wrapVector(CLASSIC_VIEWPORT_W, CLASSIC_VIEWPORT_H,
                    roundRectPath(x, y, barW, h, r), "#FFFFFFFF");

            float dr = dotRadius * dotCorner;
            dualSecondary[i] = wrapVector(CLASSIC_VIEWPORT_W, CLASSIC_VIEWPORT_H,
                    roundRectPath(x, dotCenterY - dotRadius, barW, barW, dr), "#FFFFFFFF");
        }

        try {
            JSONObject singleObj = new JSONObject().put("bars", toJsonArray(singleBars));
            JSONObject dualObj = new JSONObject()
                    .put("primaryBars", toJsonArray(dualPrimary))
                    .put("secondaryBars", toJsonArray(dualSecondary));
            JSONObject root = new JSONObject()
                    .put("version", VERSION)
                    .put("name", name)
                    .put("mode", Mode.BARS.id)
                    .put("inactiveAlpha", DEFAULT_INACTIVE_ALPHA)
                    .put("single", singleObj)
                    .put("dual", dualObj);
            return new SignalIconPack(root);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    /**
     * Creates a ready-to-edit LEVELS-mode vector pack based on classic geometry.
     */
    public static SignalIconPack createDefaultLevelsTemplate(String name,
                                                             int bar1Pct, int bar2Pct, int bar3Pct,
                                                             int barCornerPct, int dotCornerPct) {
        float[] ratios = new float[]{
                clampPercent(bar1Pct), clampPercent(bar2Pct), clampPercent(bar3Pct), 1f
        };
        float barCorner = clampPercent(barCornerPct);
        float dotCorner = clampPercent(dotCornerPct);
        float gap = CLASSIC_VIEWPORT_W * 0.08f;
        float barW = (CLASSIC_VIEWPORT_W - gap * 3f) / 4f;
        float dotRadius = barW / 2f;
        float dotCenterY = CLASSIC_VIEWPORT_H - dotRadius;
        float baseBottom = CLASSIC_VIEWPORT_H - dotRadius * 2f - CLASSIC_VIEWPORT_H * 0.08f;
        float barAreaH = Math.max(1f, baseBottom);

        String[] singleLevels = new String[5];
        String[] dualPrimaryLevels = new String[5];
        String[] dualSecondaryLevels = new String[5];

        for (int level = 0; level <= 4; level++) {
            StringBuilder sPaths = new StringBuilder();
            StringBuilder dpPaths = new StringBuilder();
            StringBuilder dsPaths = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                String fill = i < level ? "#FFFFFFFF" : "#4DFFFFFF";
                float x = i * (barW + gap);

                float sh = Math.max(0.5f, CLASSIC_VIEWPORT_H * ratios[i]);
                float sy = CLASSIC_VIEWPORT_H - sh;
                float sr = Math.min(barW, sh) * 0.5f * barCorner;
                sPaths.append("<path android:fillColor='").append(fill)
                        .append("' android:pathData='").append(roundRectPath(x, sy, barW, sh, sr)).append("'/>");

                float ph = Math.max(0.5f, barAreaH * ratios[i]);
                float py = baseBottom - ph;
                float pr = Math.min(barW, ph) * 0.5f * barCorner;
                dpPaths.append("<path android:fillColor='").append(fill)
                        .append("' android:pathData='").append(roundRectPath(x, py, barW, ph, pr)).append("'/>");

                float dr = dotRadius * dotCorner;
                dsPaths.append("<path android:fillColor='").append(fill)
                        .append("' android:pathData='")
                        .append(roundRectPath(x, dotCenterY - dotRadius, barW, barW, dr)).append("'/>");
            }
            singleLevels[level] = wrapVectorRaw(CLASSIC_VIEWPORT_W, CLASSIC_VIEWPORT_H, sPaths.toString());
            dualPrimaryLevels[level] = wrapVectorRaw(CLASSIC_VIEWPORT_W, CLASSIC_VIEWPORT_H, dpPaths.toString());
            dualSecondaryLevels[level] = wrapVectorRaw(CLASSIC_VIEWPORT_W, CLASSIC_VIEWPORT_H, dsPaths.toString());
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
            return new SignalIconPack(root);
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    private static float clampPercent(int percent) {
        return Math.max(0, Math.min(100, percent)) / 100f;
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
