package com.example.flymestatusbarsizer.feature.signal;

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
import java.util.Locale;
import java.util.Set;

public final class SignalIconLibrary {
    public static final String CLASSIC = "builtin:classic";
    public static final String DOTS = "builtin:dots";
    public static final String SLANT = "builtin:slant";
    private static final LruCache<String, SignalIconLibrary> CACHE = new LruCache<>(4);

    public record Entry(String id, SignalIconPack pack) {
        public boolean builtIn() {
            return id.startsWith("builtin:");
        }

        public boolean isClassic() {
            return CLASSIC.equals(id);
        }

        public String displayName() {
            if (CLASSIC.equals(id)) return I18n.get(R.string.ed_sig_builtin_classic);
            if (DOTS.equals(id)) return I18n.get(R.string.ed_sig_builtin_dots);
            if (SLANT.equals(id)) return I18n.get(R.string.ed_sig_builtin_slant);
            return pack == null ? id : pack.name;
        }

        public String signature() {
            if (isClassic()) return CLASSIC;
            return id + ":" + (pack == null ? 0 : pack.json.hashCode());
        }
    }

    private static final List<Entry> BUILT_INS = createBuiltIns();
    public final List<Entry> entries;
    public final String selected;
    public final String error;

    public SignalIconLibrary(List<Entry> entries, String selected) {
        this(entries, selected, null);
    }

    private SignalIconLibrary(List<Entry> entries, String selected, String error) {
        this.entries = List.copyOf(entries);
        this.selected = entries.stream().anyMatch(entry -> entry.id().equals(selected))
                ? selected : CLASSIC;
        this.error = error;
    }

    public static SignalIconLibrary load(SharedPreferences prefs) {
        return load(SettingsStore.readString(prefs, SettingsStore.KEY_SIGNAL_ICON_LIBRARY, ""));
    }

    public static SignalIconLibrary load(String raw) {
        String key = raw == null ? "" : raw;
        SignalIconLibrary cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        SignalIconLibrary library;
        try {
            library = key.isEmpty() ? new SignalIconLibrary(BUILT_INS, CLASSIC) : parse(key);
        } catch (IllegalArgumentException invalid) {
            library = new SignalIconLibrary(BUILT_INS, CLASSIC, invalid.getMessage());
        }
        CACHE.put(key, library);
        return library;
    }

    public static SignalIconLibrary parse(String raw) {
        try {
            JSONObject root = new JSONObject(raw);
            if (root.getInt("version") != 1) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_sig_lib_err_version));
            }
            ArrayList<Entry> entries = new ArrayList<>(BUILT_INS);
            Set<String> customNames = new HashSet<>();
            JSONArray items = root.getJSONArray("items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                String id = item.getString("id");
                if (id.isBlank() || id.startsWith("builtin:")
                        || entries.stream().anyMatch(entry -> entry.id().equals(id))) {
                    throw new IllegalArgumentException(I18n.get(R.string.ed_sig_lib_err_dup_id));
                }
                SignalIconPack pack = SignalIconPack.parse(item.getJSONObject("pack").toString());
                if (!customNames.add(pack.name)) {
                    throw new IllegalArgumentException(
                            I18n.get(R.string.ed_sig_lib_err_dup_name, pack.name));
                }
                entries.add(new Entry(id, pack));
            }
            return new SignalIconLibrary(entries, root.optString("selected", CLASSIC));
        } catch (JSONException invalid) {
            throw new IllegalArgumentException(
                    I18n.get(R.string.ed_sig_lib_err_format, invalid.getMessage()), invalid);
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

    public SignalIconLibrary withSelection(String id) {
        return new SignalIconLibrary(entries, id);
    }

    public SignalIconLibrary withPack(String id, SignalIconPack pack) {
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
        return new SignalIconLibrary(updated, selected);
    }

    public SignalIconLibrary withUpdatedSlot(String id, SignalIconPack.Slot slot, String xml) {
        Entry target = entry(id);
        if (target.builtIn() || target.pack() == null) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_add_pack_first));
        }
        return withPack(id, target.pack().withUpdatedSlot(slot, xml));
    }

    public SignalIconLibrary withoutPack(String id) {
        ArrayList<Entry> updated = new ArrayList<>(entries);
        updated.removeIf(entry -> entry.id().equals(id));
        String nextSelected = selected.equals(id) ? CLASSIC : selected;
        return new SignalIconLibrary(updated, nextSelected);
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
        list.add(new Entry(DOTS, createDotsPack()));
        list.add(new Entry(SLANT, createSlantPack()));
        return List.copyOf(list);
    }

    private static SignalIconPack createDotsPack() {
        float w = 36f;
        float h = 24f;
        float[] singleRadii = {3.2f, 3.6f, 4.0f, 4.4f};
        float[] centersX = {4.5f, 13.5f, 22.5f, 31.5f};
        JSONArray singleBars = new JSONArray();
        JSONArray dualPrimary = new JSONArray();
        JSONArray dualSecondary = new JSONArray();
        for (int i = 0; i < 4; i++) {
            float r = singleRadii[i];
            singleBars.put(SignalIconPack.wrapVector(w, h,
                    SignalIconPack.roundRectPath(centersX[i] - r, 12f - r, r * 2f, r * 2f, r),
                    "#FFFFFFFF"));
            float pr = 3.2f + i * 0.25f;
            dualPrimary.put(SignalIconPack.wrapVector(w, h,
                    SignalIconPack.roundRectPath(centersX[i] - pr, 6.2f - pr, pr * 2f, pr * 2f, pr),
                    "#FFFFFFFF"));
            float sr = 2.6f;
            dualSecondary.put(SignalIconPack.wrapVector(w, h,
                    SignalIconPack.roundRectPath(centersX[i] - sr, 18.2f - sr, sr * 2f, sr * 2f, sr),
                    "#FFFFFFFF"));
        }
        try {
            JSONObject root = new JSONObject()
                    .put("version", SignalIconPack.VERSION)
                    .put("name", "Dots")
                    .put("mode", SignalIconPack.Mode.BARS.id)
                    .put("inactiveAlpha", 0.3f)
                    .put("single", new JSONObject().put("bars", singleBars))
                    .put("dual", new JSONObject()
                            .put("primaryBars", dualPrimary)
                            .put("secondaryBars", dualSecondary));
            return SignalIconPack.parse(root.toString());
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    private static SignalIconPack createSlantPack() {
        float w = 36f;
        float h = 24f;
        float[] heights = {7.5f, 12.5f, 18f, 24f};
        float[] dualHeights = {5.5f, 8.5f, 11.8f, 15f};
        float barW = 5.4f;
        float gap = 3.0f;
        float skew = 3.2f;
        JSONArray singleBars = new JSONArray();
        JSONArray dualPrimary = new JSONArray();
        JSONArray dualSecondary = new JSONArray();
        for (int i = 0; i < 4; i++) {
            float x = 1.2f + i * (barW + gap);
            float sh = heights[i];
            float sy = h - sh;
            float topShift = skew * (sh / h);
            singleBars.put(SignalIconPack.wrapVector(w, h,
                    slantBarPath(x, sy, barW, sh, topShift), "#FFFFFFFF"));

            float ph = dualHeights[i];
            float py = 15.5f - ph;
            float pShift = skew * (ph / h);
            dualPrimary.put(SignalIconPack.wrapVector(w, h,
                    slantBarPath(x, py, barW, ph, pShift), "#FFFFFFFF"));

            dualSecondary.put(SignalIconPack.wrapVector(w, h,
                    SignalIconPack.roundRectPath(x, 19.2f, barW, 4.2f, 2.1f), "#FFFFFFFF"));
        }
        try {
            JSONObject root = new JSONObject()
                    .put("version", SignalIconPack.VERSION)
                    .put("name", "Slant Bars")
                    .put("mode", SignalIconPack.Mode.BARS.id)
                    .put("inactiveAlpha", 0.3f)
                    .put("single", new JSONObject().put("bars", singleBars))
                    .put("dual", new JSONObject()
                            .put("primaryBars", dualPrimary)
                            .put("secondaryBars", dualSecondary));
            return SignalIconPack.parse(root.toString());
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    private static String slantBarPath(float x, float y, float w, float h, float topShift) {
        return String.format(Locale.US, "M%.2f,%.2fL%.2f,%.2fL%.2f,%.2fL%.2f,%.2fZ",
                x + topShift, y,
                x + topShift + w, y,
                x + w, y + h,
                x, y + h);
    }
}
