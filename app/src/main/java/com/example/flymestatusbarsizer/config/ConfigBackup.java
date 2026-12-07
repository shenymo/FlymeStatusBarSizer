package com.example.flymestatusbarsizer.config;

import android.content.SharedPreferences;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;
import com.example.flymestatusbarsizer.feature.notification.NotificationRules;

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
        ICON_APPEARANCE("图标外观", ICONS_BATTERY,
                SettingsStore.KEY_STATUS_BAR_ICON_SCALE_PERCENT,
                SettingsStore.KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT),
        HIDDEN_ICONS("隐藏状态图标", ICONS_BATTERY, "status_bar_hide_"),
        RINGER_ICONS("静音、震动与闹钟", ICONS_BATTERY,
                "status_bar_silent_", "status_bar_vibrate_", "status_bar_alarm_"),
        BLUETOOTH_ICON("蓝牙图标", ICONS_BATTERY, "status_bar_bluetooth_"),
        BATTERY_POWER("电池功率", ICONS_BATTERY, "battery_charging_power_",
                SettingsStore.KEY_BATTERY_POWER_ALWAYS_ENABLED),
        BATTERY_ICON("电池图标与图标库", ICONS_BATTERY, "battery_"),
        CIRCLE_BATTERY("环形电池", ICONS_BATTERY, "camera_circle_"),
        NOTIFICATION_ICON("应用通知图标与 ANIP", ICONS_BATTERY, "notification_app_icon_", "anip_"),
        NOTIFICATION_RULES("通知规则", ICONS_BATTERY,
                SettingsStore.KEY_NOTIFICATION_RULES_ENABLED, NotificationRules.KEY),
        NETWORK_ICON_ORDER("移动网络与 Wi-Fi 图标顺序", ICONS_BATTERY, SettingsStore.KEY_SIGNAL_WIFI_SWAP_ENABLED),
        MOBILE_SIGNAL("移动网络图标", ICONS_BATTERY, "signal_"),
        WIFI_PASSWORD("显示 Wi-Fi 密码", ICONS_BATTERY, SettingsStore.KEY_WIFI_SHARE_PASSWORD_ENABLED),
        WIFI_LOGGING("Wi-Fi 性能日志", TOOLS_DEBUG, SettingsStore.KEY_WIFI_PERF_LOGGING_ENABLED),
        WIFI_ICON("Wi-Fi 图标", ICONS_BATTERY, "wifi_"),

        CLOCK_FORMAT("时间显示格式", TIME_NETWORK, SettingsStore.KEY_CLOCK_CUSTOM_FORMAT,
                SettingsStore.KEY_CLOCK_EXPRESSION_TOKEN_ORDER, SettingsStore.KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED),
        CLOCK_INTERACTION("时钟点击交互", TIME_NETWORK, "clock_detail_"),
        STATUS_BAR_TEXT("状态栏文字", TIME_NETWORK, SettingsStore.KEY_CLOCK_BOLD_ENABLED,
                SettingsStore.KEY_CLOCK_FONT_WEIGHT, SettingsStore.KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT,
                SettingsStore.KEY_CLOCK_LOCKSCREEN_CARRIER_TEXT, SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP),
        LOCKSCREEN_CLOCK("锁屏大时钟", TIME_NETWORK, SettingsStore.KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED),
        NETWORK_SPEED("实时网速显示", TIME_NETWORK, "connection_rate_"),

        CAMERA_CUTOUT("摄像头挖孔显示", SYSTEM_APPEARANCE, SettingsStore.KEY_HIDE_IDLE_CAMERA_CUTOUT),
        STATUS_BAR_COLOR("状态栏图标颜色", ICONS_BATTERY, "status_bar_tint_"),
        NOTIFICATION_CORNERS("通知卡片圆角", SYSTEM_APPEARANCE, "notification_card_"),
        NOTIFICATION_BLUR("通知栏模糊与文字", SYSTEM_APPEARANCE, "notification_system_blur_", "notification_text_"),
        ASSISTANT_BACKGROUND("全局负一屏背景效果", SYSTEM_APPEARANCE, "assistant_background_"),
        LAUNCHER_AICY("桌面 Aicy 入口", SYSTEM_APPEARANCE, "launcher_aicy_"),
        LAUNCHER_FOLDER("桌面文件夹外观", SYSTEM_APPEARANCE, "launcher_folder_"),
        LAUNCHER_PAGE_INDICATOR("桌面页码指示条滑动", SYSTEM_APPEARANCE, "launcher_page_indicator_"),

        GESTURE_ZONE("触发区域外观", SYSTEM_INTERACTION, "assistant_gesture_zone_"),
        SIDE_GESTURE("侧边手势", SYSTEM_INTERACTION, "assistant_gesture_",
                "side_gesture_", "launcher_side_gesture_"),
        CORNER_GESTURE("底角手势", SYSTEM_INTERACTION, "corner_gesture_"),
        BACK_ARROW("返回动画与悬浮箭头", SYSTEM_INTERACTION, "side_back_"),
        DOUBLE_TAP_LOCK("双击状态栏锁屏", ICONS_BATTERY, SettingsStore.KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED),
        ONE_HANDED("单手模式", SYSTEM_INTERACTION, "one_handed_"),
        WORKSPACE_LOGGING("多应用工作台日志", TOOLS_DEBUG, SettingsStore.KEY_WORKSPACE_FLOW_LOGGING_ENABLED),
        WORKSPACE("多应用工作台", SYSTEM_INTERACTION, "workspace_"),
        MBACK_ACTION("MBack 长按动作", SYSTEM_INTERACTION, "mback_long_touch_"),
        MBACK_NAVIGATION("MBack 导航", SYSTEM_INTERACTION, "mback_"),
        SMALL_WINDOW("小窗选择面板", SYSTEM_INTERACTION, "windowmode_"),
        IME_VERIFICATION_CODE("验证码自动复制", SYSTEM_INTERACTION, "ime_verification_code_"),
        IME_TOOLBAR("输入法工具栏", SYSTEM_INTERACTION, "ime_"),
        CARLINK("CarLink 增强", SYSTEM_INTERACTION, "carlink_"),
        SHARING("分享面板", SYSTEM_INTERACTION, "share_"),
        OPEN_WITH("打开方式面板", SYSTEM_INTERACTION, "open_with_"),

        STACKED_RECENTS("堆叠式最近任务", SYSTEM_INTERACTION, "launcher_ios_stack_recents_"),
        RECENTS_ANIMATION("最近任务进出与回弹动画", RECENT_TASKS,
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT,
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT,
                SettingsStore.KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT,
                "launcher_stack_desktop_entry_", "launcher_stack_blank_exit_", "launcher_stack_task_launch_",
                SettingsStore.KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED,
                SettingsStore.KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS),
        RECENTS_GESTURES("最近任务滑动与删除手势", RECENT_TASKS, "launcher_stack_horizontal_", "launcher_stack_dismiss_",
                "launcher_stack_menu_pull_"),
        RECENTS_VISUALS("最近任务模糊、阴影与淡出", RECENT_TASKS, "launcher_stack_content_", "launcher_stack_shadow_",
                "launcher_stack_left_fade_", "launcher_stack_title_fade_", "launcher_stack_left_release_alpha_"),
        RECENTS_LAYOUT("最近任务卡片布局", RECENT_TASKS, "launcher_stack_"),
        RECENTS_CORNERS("最近任务卡片圆角", SYSTEM_APPEARANCE, "launcher_recents_card_corner_radius_"),

        MODULE_SWITCH("模块总开关", TOOLS_DEBUG, SettingsStore.KEY_ENABLED),
        TELEPHONY_DEBUG("移动网络状态模拟", TOOLS_DEBUG, "telephony_debug_"),
        ONEMIND("OneMind 性能设置", TOOLS_DEBUG, "onemind_"),
        MZ_SAFE("手机管家后台优化", TOOLS_DEBUG, "mz_safe_");

        private final String label;
        private final String backupGroup;
        private final String[] keys;

        Feature(String label, String backupGroup, String... keys) {
            this.label = label;
            this.backupGroup = backupGroup;
            this.keys = keys;
        }

        public String label() {
            return label;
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

    public record Category(String label, List<Feature> features) { }

    public static final List<Category> CATEGORIES = Collections.unmodifiableList(Arrays.asList(
            category("状态栏图标与电池", Feature.ICON_APPEARANCE, Feature.HIDDEN_ICONS, Feature.RINGER_ICONS,
                    Feature.BLUETOOTH_ICON, Feature.BATTERY_ICON, Feature.CIRCLE_BATTERY, Feature.BATTERY_POWER,
                    Feature.NOTIFICATION_ICON, Feature.NOTIFICATION_RULES, Feature.MOBILE_SIGNAL, Feature.WIFI_ICON,
                    Feature.NETWORK_ICON_ORDER),
            category("时间与网速", Feature.CLOCK_FORMAT, Feature.CLOCK_INTERACTION, Feature.STATUS_BAR_TEXT,
                    Feature.LOCKSCREEN_CLOCK, Feature.NETWORK_SPEED, Feature.WIFI_PASSWORD),
            category("系统外观", Feature.CAMERA_CUTOUT, Feature.STATUS_BAR_COLOR, Feature.NOTIFICATION_CORNERS,
                    Feature.NOTIFICATION_BLUR, Feature.ASSISTANT_BACKGROUND, Feature.LAUNCHER_AICY,
                    Feature.LAUNCHER_FOLDER, Feature.LAUNCHER_PAGE_INDICATOR),
            category("手势与系统交互", Feature.SIDE_GESTURE, Feature.CORNER_GESTURE, Feature.GESTURE_ZONE,
                    Feature.BACK_ARROW, Feature.DOUBLE_TAP_LOCK, Feature.ONE_HANDED, Feature.WORKSPACE,
                    Feature.MBACK_ACTION, Feature.MBACK_NAVIGATION, Feature.SMALL_WINDOW, Feature.IME_TOOLBAR,
                    Feature.IME_VERIFICATION_CODE, Feature.CARLINK, Feature.SHARING, Feature.OPEN_WITH),
            category("最近任务", Feature.STACKED_RECENTS, Feature.RECENTS_CORNERS, Feature.RECENTS_LAYOUT,
                    Feature.RECENTS_ANIMATION, Feature.RECENTS_GESTURES, Feature.RECENTS_VISUALS),
            category("工具与调试", Feature.MODULE_SWITCH, Feature.TELEPHONY_DEBUG, Feature.WIFI_LOGGING,
                    Feature.WORKSPACE_LOGGING, Feature.ONEMIND, Feature.MZ_SAFE)));

    private enum ValueType { BOOLEAN, INTEGER, STRING }

    private record Preference(Feature feature, ValueType type) { }

    private static final Map<String, Preference> PREFERENCES = indexPreferences();

    private ConfigBackup() { }

    private static Category category(String label, Feature... features) {
        return new Category(label, Collections.unmodifiableList(Arrays.asList(features)));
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
            throw new JSONException("不支持的配置文件格式");
        }
        JSONObject groups = root.optJSONObject("groups");
        if (groups == null) throw new JSONException("配置文件缺少分组数据");
        for (String group : BACKUP_GROUPS) {
            if (groups.has(group) && groups.optJSONObject(group) == null) {
                throw new JSONException("配置分组格式错误");
            }
        }
        if (includedFeatures(root).isEmpty()) throw new JSONException("配置文件没有可恢复的功能");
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
