package com.example.flymestatusbarsizer.feature.wifi;

import android.content.SharedPreferences;
import android.util.LruCache;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class WifiIconLibrary {
    public static final String CLASSIC = "builtin:classic";
    public static final String DOT_WAVE = "builtin:dot_wave";
    public static final String FLAT_BARS = "builtin:flat_bars";
    private static final LruCache<String, WifiIconLibrary> CACHE = new LruCache<>(4);

    public record Entry(String id, WifiIconPack pack) {
        public boolean builtIn() {
            return id.startsWith("builtin:");
        }

        public boolean isClassic() {
            return CLASSIC.equals(id);
        }

        public String displayName() {
            if (CLASSIC.equals(id)) return I18n.get(R.string.ed_wifi_builtin_classic);
            if (DOT_WAVE.equals(id)) return I18n.get(R.string.ed_wifi_builtin_dot_wave);
            if (FLAT_BARS.equals(id)) return I18n.get(R.string.ed_wifi_builtin_flat_bars);
            return pack == null ? id : pack.name;
        }

        public String signature() {
            if (isClassic()) return CLASSIC;
            return id + ":" + (pack == null ? "empty" : pack.contentSignature);
        }
    }

    private static final List<Entry> BUILT_INS = createBuiltIns();
    public final List<Entry> entries;
    public final String selected;
    public final String error;

    public WifiIconLibrary(List<Entry> entries, String selected) {
        this(entries, selected, null);
    }

    private WifiIconLibrary(List<Entry> entries, String selected, String error) {
        this.entries = List.copyOf(entries);
        this.selected = entries.stream().anyMatch(entry -> entry.id().equals(selected))
                ? selected : CLASSIC;
        this.error = error;
    }

    public static WifiIconLibrary load(SharedPreferences prefs) {
        return load(SettingsStore.readString(prefs, SettingsStore.KEY_WIFI_ICON_LIBRARY, ""));
    }

    public static WifiIconLibrary load(String raw) {
        String key = raw == null ? "" : raw;
        WifiIconLibrary cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        WifiIconLibrary library;
        try {
            library = key.isEmpty() ? new WifiIconLibrary(BUILT_INS, CLASSIC) : parse(key);
        } catch (IllegalArgumentException invalid) {
            library = new WifiIconLibrary(BUILT_INS, CLASSIC, invalid.getMessage());
        }
        CACHE.put(key, library);
        return library;
    }

    public static WifiIconLibrary parse(String raw) {
        try {
            JSONObject root = new JSONObject(raw);
            if (root.getInt("version") != 1) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_wifi_lib_err_version));
            }
            ArrayList<Entry> entries = new ArrayList<>(BUILT_INS);
            Set<String> customNames = new HashSet<>();
            JSONArray items = root.getJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                String id = item.getString("id");
                if (id.isBlank() || id.startsWith("builtin:")
                        || entries.stream().anyMatch(entry -> entry.id().equals(id))) {
                    throw new IllegalArgumentException(I18n.get(R.string.ed_wifi_lib_err_dup_id));
                }
                WifiIconPack pack = WifiIconPack.parse(item.getJSONObject("pack").toString());
                if (!customNames.add(pack.name)) {
                    throw new IllegalArgumentException(
                            I18n.get(R.string.ed_wifi_lib_err_dup_name, pack.name));
                }
                entries.add(new Entry(id, pack));
            }
            return new WifiIconLibrary(entries, root.optString("selected", CLASSIC));
        } catch (JSONException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_wifi_lib_err_format, invalid.getMessage()), invalid);
        }
    }

    public boolean hasCustomName(String name, String ownId) {
        return entries.stream().anyMatch(entry -> !entry.builtIn()
                && !entry.id().equals(ownId)
                && entry.pack() != null
                && entry.pack().name.equals(name));
    }

    public Entry selectedEntry() {
        for (Entry entry : entries) {
            if (entry.id().equals(selected)) {
                return entry;
            }
        }
        return BUILT_INS.get(0);
    }

    public Entry entry(String id) {
        for (Entry entry : entries) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }
        return BUILT_INS.get(0);
    }

    public WifiIconLibrary withSelection(String id) {
        return new WifiIconLibrary(entries, id);
    }

    public WifiIconLibrary withPack(String id, WifiIconPack pack) {
        ArrayList<Entry> updated = new ArrayList<>(entries);
        int idx = -1;
        for (int i = 0; i < updated.size(); i++) {
            if (updated.get(i).id().equals(id)) {
                idx = i;
                break;
            }
        }
        Entry entry = new Entry(id, pack);
        if (idx < 0) {
            updated.add(entry);
        } else {
            updated.set(idx, entry);
        }
        return new WifiIconLibrary(updated, selected);
    }

    public WifiIconLibrary withUpdatedSlot(String id, WifiIconPack.Slot slot, String xml) {
        Entry target = entry(id);
        if (target.builtIn() || target.pack() == null) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_add_pack_first));
        }
        return withPack(id, target.pack().withUpdatedSlot(slot, xml));
    }

    public WifiIconLibrary withoutPack(String id) {
        ArrayList<Entry> updated = new ArrayList<>(entries);
        updated.removeIf(entry -> entry.id().equals(id));
        String nextSelected = selected.equals(id) ? CLASSIC : selected;
        return new WifiIconLibrary(updated, nextSelected);
    }

    public String encode() {
        try {
            JSONArray items = new JSONArray();
            for (Entry entry : entries) {
                if (!entry.builtIn() && entry.pack() != null) {
                    items.put(new JSONObject()
                            .put("id", entry.id())
                            .put("pack", new JSONObject(entry.pack().json)));
                }
            }
            return new JSONObject()
                    .put("version", 1)
                    .put("selected", selected)
                    .put("items", items)
                    .toString();
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static List<Entry> createBuiltIns() {
        ArrayList<Entry> list = new ArrayList<>();
        list.add(new Entry(CLASSIC, null));
        list.add(new Entry(DOT_WAVE, createDotWavePack()));
        list.add(new Entry(FLAT_BARS, createFlatBarsPack()));
        return List.copyOf(list);
    }

    private static WifiIconPack createDotWavePack() {
        float sw = 36f;
        float dw = 50f;
        float h = 24f;

        JSONArray singleBands = new JSONArray();
        singleBands.put(WifiIconPack.wrapVector(sw, h, WifiIconPack.circlePath(18f, 19.6f, 2.7f), "#FFFFFFFF"));
        singleBands.put(WifiIconPack.wrapVector(sw, h, WifiIconPack.wifiArcBandPath(18f, 21.5f, 8.2f, 11.4f), "#FFFFFFFF"));
        singleBands.put(WifiIconPack.wrapVector(sw, h, WifiIconPack.wifiArcBandPath(18f, 21.5f, 14.8f, 18.0f), "#FFFFFFFF"));

        JSONArray dualPrimary = new JSONArray();
        dualPrimary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.circlePath(16.5f, 19.6f, 2.7f), "#FFFFFFFF"));
        dualPrimary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.wifiArcBandPath(16.5f, 21.5f, 8.2f, 11.4f), "#FFFFFFFF"));
        dualPrimary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.wifiArcBandPath(16.5f, 21.5f, 14.8f, 18.0f), "#FFFFFFFF"));

        JSONArray dualSecondary = new JSONArray();
        dualSecondary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.circlePath(38.5f, 20.4f, 1.7f), "#FFFFFFFF"));
        dualSecondary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.wifiArcBandPath(38.5f, 21.5f, 4.9f, 6.9f), "#FFFFFFFF"));
        dualSecondary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.wifiArcBandPath(38.5f, 21.5f, 9.0f, 11.0f), "#FFFFFFFF"));

        try {
            JSONObject root = new JSONObject()
                    .put("version", WifiIconPack.VERSION)
                    .put("name", "Dot Wave")
                    .put("mode", WifiIconPack.Mode.BANDS.id)
                    .put("inactiveAlpha", WifiIconPack.DEFAULT_INACTIVE_ALPHA)
                    .put("single", new JSONObject().put("bands", singleBands))
                    .put("dual", new JSONObject()
                            .put("primaryBands", dualPrimary)
                            .put("secondaryBands", dualSecondary));
            return WifiIconPack.parse(root.toString());
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    private static WifiIconPack createFlatBarsPack() {
        float sw = 36f;
        float dw = 50f;
        float h = 24f;

        JSONArray singleBands = new JSONArray();
        singleBands.put(WifiIconPack.wrapVector(sw, h, WifiIconPack.roundRectPath(13f, 17.5f, 10f, 4.5f, 2.25f), "#FFFFFFFF"));
        singleBands.put(WifiIconPack.wrapVector(sw, h, WifiIconPack.roundRectPath(8f, 10.2f, 20f, 4.5f, 2.25f), "#FFFFFFFF"));
        singleBands.put(WifiIconPack.wrapVector(sw, h, WifiIconPack.roundRectPath(3f, 2.9f, 30f, 4.5f, 2.25f), "#FFFFFFFF"));

        JSONArray dualPrimary = new JSONArray();
        dualPrimary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.roundRectPath(11f, 17.5f, 10f, 4.5f, 2.25f), "#FFFFFFFF"));
        dualPrimary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.roundRectPath(6f, 10.2f, 20f, 4.5f, 2.25f), "#FFFFFFFF"));
        dualPrimary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.roundRectPath(2f, 2.9f, 28f, 4.5f, 2.25f), "#FFFFFFFF"));

        JSONArray dualSecondary = new JSONArray();
        dualSecondary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.roundRectPath(37f, 19.2f, 6f, 2.8f, 1.4f), "#FFFFFFFF"));
        dualSecondary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.roundRectPath(34.5f, 14.4f, 11f, 2.8f, 1.4f), "#FFFFFFFF"));
        dualSecondary.put(WifiIconPack.wrapVector(dw, h, WifiIconPack.roundRectPath(32f, 9.6f, 16f, 2.8f, 1.4f), "#FFFFFFFF"));

        try {
            JSONObject root = new JSONObject()
                    .put("version", WifiIconPack.VERSION)
                    .put("name", "Flat Bars")
                    .put("mode", WifiIconPack.Mode.BANDS.id)
                    .put("inactiveAlpha", WifiIconPack.DEFAULT_INACTIVE_ALPHA)
                    .put("single", new JSONObject().put("bands", singleBands))
                    .put("dual", new JSONObject()
                            .put("primaryBands", dualPrimary)
                            .put("secondaryBands", dualSecondary));
            return WifiIconPack.parse(root.toString());
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }
}
