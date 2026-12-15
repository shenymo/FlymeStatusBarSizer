package com.example.flymestatusbarsizer.config;

import android.content.SharedPreferences;
import androidx.annotation.StringRes;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;
import com.example.flymestatusbarsizer.feature.notification.NotificationRules;
import com.example.flymestatusbarsizer.util.I18n;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConfigBackup {
    public static final String SCHEMA = "flyme_status_bar_sizer_config";
    public static final int VERSION = 1;

    private static final String ICONS_BATTERY = "icons_battery";
    private static final String TIME_NETWORK = "time_network";
    private static final String SYSTEM_APPEARANCE = "system_appearance";
    private static final String SYSTEM_INTERACTION = "system_interaction";
    private static final String RECENT_TASKS = "recent_tasks";
    private static final String TOOLS_DEBUG = "tools_debug";
    private static final String[] BACKUP_GROUPS = {
            ICONS_BATTERY, TIME_NETWORK, SYSTEM_APPEARANCE, SYSTEM_INTERACTION, RECENT_TASKS, TOOLS_DEBUG
    };
    private static final String[] RINGER_TOGGLES = {
            SettingsStore.KEY_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED,
            SettingsStore.KEY_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED,
            SettingsStore.KEY_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED
    };

    public enum Feature {
        ICON_APPEARANCE(R.string.core_hook_cat_icon_appearance, ICONS_BATTERY,
                SettingsStore.KEY_STATUS_BAR_ICON_SCALE_PERCENT,
                SettingsStore.KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT),
        HIDDEN_ICONS(R.string.core_icons_hide_section_title, ICONS_BATTERY, "status_bar_hide_"),
        RINGER_ICONS(R.string.core_icons_ringer_section, ICONS_BATTERY,
                "status_bar_silent_", "status_bar_vibrate_", "status_bar_alarm_"),
        BLUETOOTH_ICON(R.string.core_icons_bluetooth_section, ICONS_BATTERY, "status_bar_bluetooth_"),
        BATTERY_POWER(R.string.core_backup_feature_battery_power, ICONS_BATTERY, "battery_charging_power_",
                SettingsStore.KEY_BATTERY_POWER_ALWAYS_ENABLED),
        BATTERY_ICON(R.string.core_backup_feature_battery_icon, ICONS_BATTERY, "battery_"),
        CIRCLE_BATTERY(R.string.core_hook_cat_circle_battery, ICONS_BATTERY, "camera_circle_"),
        NOTIFICATION_ICON(R.string.core_backup_feature_notification_icon, ICONS_BATTERY,
                "notification_app_icon_", "anip_"),
        NOTIFICATION_RULES(R.string.core_hook_cat_notification_rules, ICONS_BATTERY,
                SettingsStore.KEY_NOTIFICATION_RULES_ENABLED, NotificationRules.KEY),
        NETWORK_ICON_ORDER(R.string.core_backup_feature_network_icon_order, ICONS_BATTERY,
                SettingsStore.KEY_SIGNAL_WIFI_SWAP_ENABLED),
        MOBILE_SIGNAL(R.string.core_backup_feature_mobile_signal, ICONS_BATTERY, "signal_"),
        WIFI_PASSWORD(R.string.core_backup_feature_wifi_password, ICONS_BATTERY,
                SettingsStore.KEY_WIFI_SHARE_PASSWORD_ENABLED),
        WIFI_LOGGING(R.string.core_hook_cat_wifi_logs, TOOLS_DEBUG, SettingsStore.KEY_WIFI_PERF_LOGGING_ENABLED),
        WIFI_ICON(R.string.core_backup_feature_wifi_icon, ICONS_BATTERY, "wifi_"),

        CLOCK_FORMAT(R.string.core_hook_cat_time_format, TIME_NETWORK, SettingsStore.KEY_CLOCK_CUSTOM_FORMAT,
                SettingsStore.KEY_CLOCK_EXPRESSION_TOKEN_ORDER, SettingsStore.KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED),
        CLOCK_INTERACTION(R.string.core_hook_cat_clock_interaction, TIME_NETWORK, "clock_detail_"),
        STATUS_BAR_TEXT(R.string.core_hook_cat_typography, TIME_NETWORK, SettingsStore.KEY_CLOCK_BOLD_ENABLED,
                SettingsStore.KEY_CLOCK_FONT_WEIGHT, SettingsStore.KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT,
                SettingsStore.KEY_CLOCK_LOCKSCREEN_CARRIER_TEXT, SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP),
        LOCKSCREEN_CLOCK(R.string.core_hook_cat_lockscreen_clock, TIME_NETWORK,
                SettingsStore.KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED),
        NETWORK_SPEED(R.string.core_hook_cat_connection_rate, TIME_NETWORK, "connection_rate_"),

        CAMERA_CUTOUT(R.string.core_appearance_camera_cutout_section, SYSTEM_APPEARANCE,
                SettingsStore.KEY_HIDE_IDLE_CAMERA_CUTOUT),
        CONTROL_CENTER_MASK(R.string.core_appearance_cc_mask_section_title, SYSTEM_APPEARANCE,
                "control_center_mask_"),
        CONTROL_CENTER_TILE_BG(R.string.core_appearance_cc_tile_bg_section_title, SYSTEM_APPEARANCE,
                "control_center_tile_", "control_center_slider_"),
        STATUS_BAR_COLOR(R.string.core_appearance_tint_section_title, ICONS_BATTERY, "status_bar_tint_"),
        NOTIFICATION_CORNERS(R.string.core_backup_feature_notification_corners, SYSTEM_APPEARANCE,
                "notification_card_"),
        NOTIFICATION_BLUR(R.string.core_backup_feature_notification_blur, SYSTEM_APPEARANCE,
                "notification_system_blur_", "notification_text_"),
        ASSISTANT_BACKGROUND(R.string.core_backup_feature_assistant_background, SYSTEM_APPEARANCE,
                "assistant_background_"),
        LAUNCHER_AICY(R.string.core_hook_cat_launcher_aicy, SYSTEM_APPEARANCE, "launcher_aicy_"),
        LAUNCHER_FOLDER(R.string.core_backup_feature_launcher_folder, SYSTEM_APPEARANCE, "launcher_folder_"),
        LAUNCHER_PAGE_INDICATOR(R.string.core_backup_feature_launcher_page_indicator, SYSTEM_APPEARANCE,
                "launcher_page_indicator_"),

        GESTURE_ZONE(R.string.core_page_side_gesture_zone_appearance_title, SYSTEM_INTERACTION,
                "assistant_gesture_zone_"),
        SIDE_GESTURE(R.string.core_hook_cat_gestures, SYSTEM_INTERACTION, "assistant_gesture_",
                "side_gesture_", "launcher_side_gesture_"),
        CORNER_GESTURE(R.string.core_corner_gesture_section, SYSTEM_INTERACTION, "corner_gesture_"),
        BACK_ARROW(R.string.core_backup_feature_back_arrow, SYSTEM_INTERACTION, "side_back_"),
        DOUBLE_TAP_LOCK(R.string.core_interaction_double_tap_lock_title, ICONS_BATTERY,
                SettingsStore.KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED),
        ONE_HANDED(R.string.core_backup_feature_one_handed, SYSTEM_INTERACTION, "one_handed_"),
        WORKSPACE_LOGGING(R.string.core_hook_cat_workbench_logs, TOOLS_DEBUG,
                SettingsStore.KEY_WORKSPACE_FLOW_LOGGING_ENABLED),
        WORKSPACE(R.string.core_hook_cat_workbench, SYSTEM_INTERACTION, "workspace_"),
        MBACK_ACTION(R.string.core_hook_cat_mback_action, SYSTEM_INTERACTION, "mback_long_touch_"),
        MBACK_NAVIGATION(R.string.core_backup_feature_mback_navigation, SYSTEM_INTERACTION, "mback_"),
        SMALL_WINDOW(R.string.core_hook_cat_window_panel, SYSTEM_INTERACTION, "windowmode_"),
        IME_VERIFICATION_CODE(R.string.core_backup_feature_ime_verification_code, SYSTEM_INTERACTION,
                "ime_verification_code_"),
        IME_TOOLBAR(R.string.core_hook_cat_ime_toolbar, SYSTEM_INTERACTION, "ime_"),
        CARLINK(R.string.core_backup_feature_carlink, SYSTEM_INTERACTION, "carlink_"),
        SHARING(R.string.core_hook_cat_share_panel, SYSTEM_INTERACTION, "share_"),
        OPEN_WITH(R.string.core_backup_feature_open_with, SYSTEM_INTERACTION, "open_with_"),

        STACKED_RECENTS(R.string.core_backup_feature_stacked_recents, SYSTEM_INTERACTION,
                "launcher_ios_stack_recents_"),
        RECENTS_ANIMATION(R.string.core_backup_feature_recents_animation, RECENT_TASKS,
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT,
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT,
                SettingsStore.KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT,
                "launcher_stack_desktop_entry_", "launcher_stack_blank_exit_", "launcher_stack_task_launch_",
                SettingsStore.KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED,
                SettingsStore.KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS),
        RECENTS_GESTURES(R.string.core_backup_feature_recents_gestures, RECENT_TASKS,
                "launcher_stack_horizontal_", "launcher_stack_dismiss_", "launcher_stack_menu_pull_"),
        RECENTS_VISUALS(R.string.core_backup_feature_recents_visuals, RECENT_TASKS,
                "launcher_stack_content_", "launcher_stack_shadow_",
                "launcher_stack_left_fade_", "launcher_stack_title_fade_", "launcher_stack_left_release_alpha_"),
        RECENTS_LAYOUT(R.string.core_backup_feature_recents_layout, RECENT_TASKS, "launcher_stack_"),
        RECENTS_CORNERS(R.string.core_backup_feature_recents_corners, SYSTEM_APPEARANCE,
                "launcher_recents_card_corner_radius_"),

        MODULE_SWITCH(R.string.core_home_module_switch_title, TOOLS_DEBUG, SettingsStore.KEY_ENABLED),
        TELEPHONY_DEBUG(R.string.core_page_telephony_debug_title, TOOLS_DEBUG, "telephony_debug_"),
        ONEMIND(R.string.core_hook_cat_onemind, TOOLS_DEBUG, "onemind_"),
        MZ_SAFE(R.string.core_hook_cat_background_optimization, TOOLS_DEBUG, "mz_safe_");

        @StringRes
        private final int labelRes;
        private final String backupGroup;
        private final String[] keys;

        Feature(@StringRes int labelRes, String backupGroup, String... keys) {
            this.labelRes = labelRes;
            this.backupGroup = backupGroup;
            this.keys = keys;
        }

        public String label() {
            return I18n.get(labelRes);
        }

        private boolean matches(String key) {
            for (String pattern : keys) {
                if (pattern.endsWith("_") ? key.startsWith(pattern) : key.equals(pattern)) {
                    return true;
                }
            }
            return false;
        }
    }

    public record Category(@StringRes int labelRes, List<Feature> features) {
        public String label() {
            return I18n.get(labelRes);
        }
    }

    public static final List<Category> CATEGORIES = Collections.unmodifiableList(Arrays.asList(
            category(R.string.core_page_icons_battery_title, Feature.ICON_APPEARANCE, Feature.HIDDEN_ICONS,
                    Feature.RINGER_ICONS, Feature.BLUETOOTH_ICON, Feature.BATTERY_ICON, Feature.CIRCLE_BATTERY,
                    Feature.BATTERY_POWER, Feature.NOTIFICATION_ICON, Feature.NOTIFICATION_RULES,
                    Feature.MOBILE_SIGNAL, Feature.WIFI_ICON, Feature.NETWORK_ICON_ORDER),
            category(R.string.core_page_time_network_title, Feature.CLOCK_FORMAT, Feature.CLOCK_INTERACTION,
                    Feature.STATUS_BAR_TEXT, Feature.LOCKSCREEN_CLOCK, Feature.NETWORK_SPEED, Feature.WIFI_PASSWORD),
            category(R.string.core_page_system_appearance_title, Feature.CAMERA_CUTOUT, Feature.STATUS_BAR_COLOR,
                    Feature.NOTIFICATION_CORNERS, Feature.NOTIFICATION_BLUR, Feature.ASSISTANT_BACKGROUND,
                    Feature.LAUNCHER_AICY, Feature.LAUNCHER_FOLDER, Feature.LAUNCHER_PAGE_INDICATOR),
            category(R.string.core_page_system_interaction_title, Feature.SIDE_GESTURE, Feature.CORNER_GESTURE,
                    Feature.GESTURE_ZONE, Feature.BACK_ARROW, Feature.DOUBLE_TAP_LOCK, Feature.ONE_HANDED,
                    Feature.WORKSPACE, Feature.MBACK_ACTION, Feature.MBACK_NAVIGATION, Feature.SMALL_WINDOW,
                    Feature.IME_TOOLBAR, Feature.IME_VERIFICATION_CODE, Feature.CARLINK, Feature.SHARING,
                    Feature.OPEN_WITH),
            category(R.string.core_appearance_tint_scene_recents, Feature.STACKED_RECENTS, Feature.RECENTS_CORNERS,
                    Feature.RECENTS_LAYOUT, Feature.RECENTS_ANIMATION, Feature.RECENTS_GESTURES,
                    Feature.RECENTS_VISUALS),
            category(R.string.core_page_advanced_debug_title, Feature.MODULE_SWITCH, Feature.TELEPHONY_DEBUG,
                    Feature.WIFI_LOGGING, Feature.WORKSPACE_LOGGING, Feature.ONEMIND, Feature.MZ_SAFE)));

    private enum ValueType { BOOLEAN, INTEGER, STRING }

    private record Preference(Feature feature, ValueType type) { }

    private static final Map<String, Preference> PREFERENCES = indexPreferences();

    private ConfigBackup() { }

    private static Category category(@StringRes int labelRes, Feature... features) {
        return new Category(labelRes, Collections.unmodifiableList(Arrays.asList(features)));
    }

    private static Map<String, Preference> indexPreferences() {
        Map<String, Preference> preferences = new LinkedHashMap<>();
        indexPreferences(preferences, SettingsStore.BOOLEAN_KEYS, ValueType.BOOLEAN);
        indexPreferences(preferences, SettingsStore.INT_KEYS, ValueType.INTEGER);
        indexPreferences(preferences, SettingsStore.STRING_KEYS, ValueType.STRING);
        return preferences;
    }

    private static void indexPreferences(Map<String, Preference> preferences, String[] keys, ValueType type) {
        Feature[] features = Feature.values();
        for (String key : keys) {
            if (SettingsStore.KEY_ASSISTANT_BACKGROUND_IMAGE.equals(key)
                    || SettingsStore.KEY_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON.equals(key)) continue;
            // Specific matches are listed before broader prefixes in Feature.
            for (Feature feature : features) {
                if (feature.matches(key)) {
                    preferences.put(key, new Preference(feature, type));
                    break;
                }
            }
        }
    }

    public static JSONObject exportSettings(SharedPreferences prefs, Set<Feature> selected) throws JSONException {
        JSONObject root = new JSONObject();
        JSONObject groups = new JSONObject();
        root.put("schema", SCHEMA);
        root.put("version", VERSION);
        root.put("groups", groups);
        for (Map.Entry<String, Preference> entry : PREFERENCES.entrySet()) {
            String key = entry.getKey();
            Preference preference = entry.getValue();
            if (!selected.contains(preference.feature())) continue;
            String group = preference.feature().backupGroup;
            JSONObject values = groups.optJSONObject(group);
            if (values == null) {
                values = new JSONObject();
                groups.put(group, values);
            }
            Object value = switch (preference.type()) {
                case BOOLEAN -> SettingsStore.readBoolean(prefs, key, SettingsStore.defaultBoolean(key));
                case INTEGER -> SettingsStore.readInt(prefs, key, SettingsStore.defaultInt(key));
                case STRING -> SettingsStore.KEY_BATTERY_ICON_LIBRARY.equals(key)
                        ? BatteryIconLibrary.load(prefs).encode()
                        : SettingsStore.readString(prefs, key, SettingsStore.defaultString(key));
            };
            values.put(key, value);
        }
        return root;
    }

    public static JSONObject readBackup(String raw) throws JSONException {
        JSONObject root = new JSONObject(raw);
        if (!SCHEMA.equals(root.optString("schema")) || root.optInt("version", 0) != VERSION) {
            throw new JSONException(I18n.get(R.string.core_backup_err_unsupported_format));
        }
        JSONObject groups = root.optJSONObject("groups");
        if (groups == null) throw new JSONException(I18n.get(R.string.core_backup_err_missing_groups));
        for (String group : BACKUP_GROUPS) {
            if (groups.has(group) && groups.optJSONObject(group) == null) {
                throw new JSONException(I18n.get(R.string.core_backup_err_invalid_group));
            }
        }
        if (includedFeatures(root).isEmpty()) {
            throw new JSONException(I18n.get(R.string.core_backup_err_no_restorable_features));
        }
        JSONObject icons = groups.optJSONObject(ICONS_BATTERY);
        if (icons != null && icons.has(SettingsStore.KEY_BATTERY_ICON_LIBRARY)) {
            String rawLibrary = icons.getString(SettingsStore.KEY_BATTERY_ICON_LIBRARY);
            if (!rawLibrary.isEmpty()) {
                try {
                    BatteryIconLibrary.parse(rawLibrary);
                } catch (IllegalArgumentException invalid) {
                    throw new JSONException(invalid.getMessage());
                }
            }
        }
        return root;
    }

    public static Set<Feature> includedFeatures(JSONObject root) {
        JSONObject groups = root.optJSONObject("groups");
        Set<Feature> included = EnumSet.noneOf(Feature.class);
        for (Map.Entry<String, Preference> entry : PREFERENCES.entrySet()) {
            Feature feature = entry.getValue().feature();
            JSONObject values = groups.optJSONObject(feature.backupGroup);
            if (values != null && values.has(entry.getKey())) included.add(feature);
        }
        JSONObject icons = groups.optJSONObject(ICONS_BATTERY);
        if (icons != null) {
            if (icons.has(SettingsStore.KEY_BATTERY_ICON_STYLE)) included.add(Feature.BATTERY_ICON);
            if (icons.has(SettingsStore.KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED)) included.add(Feature.RINGER_ICONS);
        }
        return included;
    }

    public static void importSettings(SharedPreferences prefs, JSONObject root, Set<Feature> selected) {
        JSONObject groups = root.optJSONObject("groups");
        SharedPreferences.Editor editor = prefs.edit();
        for (Map.Entry<String, Preference> entry : PREFERENCES.entrySet()) {
            String key = entry.getKey();
            Preference preference = entry.getValue();
            if (!selected.contains(preference.feature())) continue;
            JSONObject values = groups.optJSONObject(preference.feature().backupGroup);
            if (values == null || !values.has(key)) continue;
            switch (preference.type()) {
                case BOOLEAN -> editor.putBoolean(key, values.optBoolean(key));
                case INTEGER -> editor.putInt(key, values.optInt(key));
                case STRING -> editor.putString(key, values.optString(key));
            }
        }
        JSONObject icons = groups.optJSONObject(ICONS_BATTERY);
        if (icons != null) {
            restoreLegacyIcons(prefs, editor, icons, selected);
        }
        SettingsStore.markPositionOffsetStorageVersion(editor);
        editor.apply();
    }

    private static void restoreLegacyIcons(SharedPreferences prefs, SharedPreferences.Editor editor,
            JSONObject icons, Set<Feature> selected) {
        if (selected.contains(Feature.BATTERY_ICON) && !icons.has(SettingsStore.KEY_BATTERY_ICON_LIBRARY)
                && icons.has(SettingsStore.KEY_BATTERY_ICON_STYLE)) {
            BatteryIconLibrary current = BatteryIconLibrary.load(prefs);
            String legacy = BatteryIconLibrary.legacyId(icons.optInt(SettingsStore.KEY_BATTERY_ICON_STYLE));
            editor.putString(SettingsStore.KEY_BATTERY_ICON_LIBRARY,
                    new BatteryIconLibrary(current.entries, legacy).encode());
        }
        if (selected.contains(Feature.RINGER_ICONS)
                && icons.has(SettingsStore.KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED)) {
            boolean enabled = icons.optBoolean(SettingsStore.KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED,
                    SettingsStore.DEFAULT_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED);
            for (String key : RINGER_TOGGLES) {
                if (!icons.has(key)) editor.putBoolean(key, enabled);
            }
        }
    }
}
