package com.example.flymestatusbarsizer.config;

import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;

import com.example.flymestatusbarsizer.feature.battery.CircleBatteryAnimationConfig;
import com.example.flymestatusbarsizer.feature.clock.ClockDetailActionCodec;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarIconVisibility;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconStyles;
import com.example.flymestatusbarsizer.feature.ime.ImeToolbarSpec;
import com.example.flymestatusbarsizer.feature.notification.archive.NotificationArchive;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;
import java.util.Map;

public final class SettingsStore {
    // 0 = system, 1 = black, 2 = white. Order matches the scene settings card.
    public static final String[] STATUS_BAR_TINT_KEYS = {
            "status_bar_tint_home", "status_bar_tint_recents", "status_bar_tint_shade",
            "status_bar_tint_control_center", "status_bar_tint_lockscreen"
    };
    public static final String PREFS = "status_bar_sizer";
    public static final String KEY_UPDATE_LAST_PROMPTED_VERSION = "update_last_prompted_version";
    static final String KEY_POSITION_OFFSET_STORAGE_VERSION = "__position_offset_storage_version";
    static final int POSITION_OFFSET_STORAGE_VERSION_LEGACY_DP = 0;
    static final int POSITION_OFFSET_STORAGE_VERSION_TENTH_DP = 1;
    static final int POSITION_OFFSET_STORAGE_VERSION_CAMERA_TENTH_DP = 2;
    static final int POSITION_OFFSET_STORAGE_VERSION_CAMERA_HUNDREDTH_DP = 3;
    static final int POSITION_OFFSET_MIN_TENTH_DP = -240;
    static final int POSITION_OFFSET_MAX_TENTH_DP = 240;
    public static final int CAMERA_CIRCLE_BATTERY_OFFSET_MIN_TENTH_DP = -3000;
    public static final int CAMERA_CIRCLE_BATTERY_OFFSET_MAX_TENTH_DP = 3000;

    public static final String KEY_COLOR_PICKER_PALETTE = "color_picker_palette";
    public static final String KEY_APP_LANGUAGE = "app_language";
    public static final String APP_LANGUAGE_SYSTEM = "system";
    public static final String APP_LANGUAGE_ZH_CN = "zh-CN";
    public static final String APP_LANGUAGE_EN = "en";
    public static final String DEFAULT_APP_LANGUAGE = APP_LANGUAGE_SYSTEM;
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED = "status_bar_double_tap_lock_enabled";
    public static final String KEY_STATUS_BAR_TINT_ENABLED = "status_bar_tint_enabled";
    public static final String KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT =
            "status_bar_system_color_opacity_tenth_percent";
    public static final String KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED =
            "status_bar_ringer_vector_icons_enabled";
    public static final boolean DEFAULT_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED = false;
    public static final String KEY_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED =
            "status_bar_silent_vector_icon_enabled";
    public static final boolean DEFAULT_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED = false;
    public static final String KEY_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED =
            "status_bar_vibrate_vector_icon_enabled";
    public static final boolean DEFAULT_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED = false;
    public static final String KEY_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED =
            "status_bar_alarm_vector_icon_enabled";
    public static final boolean DEFAULT_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED = false;
    public static final String KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED =
            "status_bar_bluetooth_vector_icons_enabled";
    public static final boolean DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED = true;
    public static final String KEY_STATUS_BAR_SILENT_ICON_LIBRARY = "status_bar_silent_icon_library";
    public static final String KEY_STATUS_BAR_VIBRATE_ICON_LIBRARY = "status_bar_vibrate_icon_library";
    public static final String KEY_STATUS_BAR_ALARM_ICON_LIBRARY = "status_bar_alarm_icon_library";
    public static final String KEY_STATUS_BAR_BLUETOOTH_ICON_LIBRARY = "status_bar_bluetooth_icon_library";
    public static final String KEY_STATUS_BAR_BLUETOOTH_ICON_PACKS = "status_bar_bluetooth_icon_packs";
    public static final String KEY_ICON_LIBRARY_DEVICE_ID = "icon_library_device_id";
    public static final String KEY_HIDE_IDLE_CAMERA_CUTOUT = "hide_idle_camera_cutout";
    public static final String KEY_CONTROL_CENTER_MASK_ENABLED = "control_center_mask_enabled";
    public static final String KEY_CONTROL_CENTER_MASK_LIGHT_COLOR = "control_center_mask_light_color";
    public static final String KEY_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT =
            "control_center_mask_light_opacity_percent";
    public static final String KEY_CONTROL_CENTER_MASK_DARK_COLOR = "control_center_mask_dark_color";
    public static final String KEY_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT =
            "control_center_mask_dark_opacity_percent";
    public static final String KEY_CONTROL_CENTER_TILE_BG_ENABLED = "control_center_tile_bg_enabled";
    public static final String KEY_CONTROL_CENTER_TILE_BG_LIGHT_COLOR = "control_center_tile_bg_light_color";
    public static final String KEY_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT =
            "control_center_tile_bg_light_opacity_percent";
    public static final String KEY_CONTROL_CENTER_TILE_BG_DARK_COLOR = "control_center_tile_bg_dark_color";
    public static final String KEY_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT =
            "control_center_tile_bg_dark_opacity_percent";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_ENABLED =
            "control_center_tile_active_enabled";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR =
            "control_center_tile_active_keep_system_color";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR =
            "control_center_tile_active_light_color";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT =
            "control_center_tile_active_light_opacity_percent";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR =
            "control_center_tile_active_dark_color";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT =
            "control_center_tile_active_dark_opacity_percent";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR =
            "control_center_tile_active_bright_light_color";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR =
            "control_center_tile_active_bright_dark_color";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR =
            "control_center_tile_active_mobile_light_color";
    public static final String KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR =
            "control_center_tile_active_mobile_dark_color";
    public static final String KEY_CONTROL_CENTER_SLIDER_BG_ENABLED =
            "control_center_slider_bg_enabled";
    public static final String KEY_BATTERY_CODE_DRAW_ENABLED = "battery_code_draw_enabled";
    public static final String KEY_BATTERY_CHARGING_POWER_ENABLED = "battery_charging_power_enabled";
    public static final String KEY_BATTERY_POWER_ALWAYS_ENABLED = "battery_power_always_enabled";
    public static final String KEY_BATTERY_CHARGING_POWER_FONT_WEIGHT = "battery_charging_power_font_weight";
    public static final String KEY_BATTERY_CHARGING_POWER_TEXT_SIZE_SP =
            "battery_charging_power_text_size_sp";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_ENABLED = "camera_circle_battery_enabled";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED =
            "camera_circle_battery_hide_icon_enabled";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_TINT_ENABLED =
            "camera_circle_battery_tint_enabled";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT =
            "camera_circle_battery_transparency_tenth_percent";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR =
            "camera_circle_battery_normal_light_color";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR =
            "camera_circle_battery_normal_dark_color";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR =
            "camera_circle_battery_charging_color";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR =
            "camera_circle_battery_power_save_color";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_LOW_COLOR =
            "camera_circle_battery_low_color";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT =
            "camera_circle_battery_radius_percent";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT =
            "camera_circle_battery_stroke_percent";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP =
            "camera_circle_battery_x_offset_dp";
    public static final String KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP =
            "camera_circle_battery_y_offset_dp";
    public static final String KEY_SIGNAL_CODE_DRAW_ENABLED = "signal_code_draw_enabled";
    public static final String KEY_SIGNAL_MOBILE_TYPE_BADGE_ENABLED = "signal_mobile_type_badge_enabled";
    public static final String KEY_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT = "signal_mobile_type_badge_5g_text";
    public static final String KEY_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT = "signal_mobile_type_badge_5ga_text";
    public static final String KEY_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT =
            "signal_mobile_type_badge_non_5g_text";
    public static final String KEY_WIFI_CODE_DRAW_ENABLED = "wifi_code_draw_enabled";
    public static final String KEY_WIFI_BAND_CORNER_PERCENT = "wifi_band_corner_percent";
    public static final String KEY_WIFI_TIP_CORNER_PERCENT = "wifi_tip_corner_percent";
    public static final String KEY_WIFI_BAND_GAP_PERCENT = "wifi_band_gap_percent";
    public static final String KEY_WIFI_ICON_LIBRARY = "wifi_icon_library";
    static final String KEY_WIFI_ICON_STYLE = "wifi_icon_style";
    public static final String KEY_SIGNAL_WIFI_SWAP_ENABLED = "signal_wifi_swap_enabled";
    public static final String KEY_SIGNAL_BAR1_HEIGHT_PERCENT = "signal_bar1_height_percent";
    public static final String KEY_SIGNAL_BAR2_HEIGHT_PERCENT = "signal_bar2_height_percent";
    public static final String KEY_SIGNAL_BAR3_HEIGHT_PERCENT = "signal_bar3_height_percent";
    public static final String KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT = "signal_bar_corner_radius_percent";
    public static final String KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT = "signal_dot_corner_radius_percent";
    public static final String KEY_SIGNAL_ICON_LIBRARY = "signal_icon_library";
    public static final String KEY_BATTERY_ICON_STYLE = "battery_icon_style";
    public static final String KEY_BATTERY_ICON_LIBRARY = "battery_icon_library";
    public static final String KEY_BATTERY_LEVEL_TEXT_ENABLED = "battery_level_text_enabled";
    public static final String KEY_BATTERY_HOLLOW_ENABLED = "battery_hollow_enabled";
    public static final String KEY_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL = "battery_hollow_fill_follows_level";
    public static final String KEY_STATUS_BAR_ICON_SCALE_PERCENT = "status_bar_icon_scale_percent";
    public static final String KEY_BATTERY_INNER_TEXT_SCALE_PERCENT = "battery_inner_text_scale_percent";
    public static final String KEY_BATTERY_ICON_Y_OFFSET_DP = "battery_icon_y_offset_dp";
    public static final String KEY_BATTERY_BOLT_Y_OFFSET_DP = "battery_bolt_y_offset_dp";
    public static final String KEY_SIGNAL_SINGLE_Y_OFFSET_DP = "signal_single_y_offset_dp";
    public static final String KEY_SIGNAL_BADGE_Y_OFFSET_DP = "signal_badge_y_offset_dp";
    public static final String KEY_SIGNAL_DUAL_Y_OFFSET_DP = "signal_dual_y_offset_dp";
    public static final String KEY_WIFI_Y_OFFSET_DP = "wifi_y_offset_dp";
    public static final String KEY_CLOCK_RIGHT_PADDING_OFFSET_DP = "clock_right_padding_offset_dp";
    public static final String KEY_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED = "connection_rate_auto_visibility_enabled";
    public static final String KEY_CONNECTION_RATE_SHOW_THRESHOLD_KB = "connection_rate_show_threshold_kb";
    public static final String KEY_CONNECTION_RATE_HIDE_THRESHOLD_KB = "connection_rate_hide_threshold_kb";
    public static final String KEY_CONNECTION_RATE_SHOW_SAMPLE_COUNT = "connection_rate_show_sample_count";
    public static final String KEY_CONNECTION_RATE_HIDE_SAMPLE_COUNT = "connection_rate_hide_sample_count";
    public static final String KEY_CLOCK_CUSTOM_FORMAT = "clock_custom_format";
    public static final String KEY_CLOCK_EXPRESSION_TOKEN_ORDER = "clock_expression_token_order";
    public static final String KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED =
            "control_center_clock_seconds_enabled";
    public static final String KEY_CLOCK_BOLD_ENABLED = "clock_bold_enabled";
    public static final String KEY_CLOCK_FONT_WEIGHT = "clock_font_weight";
    public static final String KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT = "clock_and_carrier_text_size_percent";
    public static final String KEY_CLOCK_LOCKSCREEN_CARRIER_TEXT = "clock_lockscreen_carrier_text";
    public static final String KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED = "lockscreen_canvas_clock_enabled";
    public static final String KEY_CLOCK_DETAIL_POPUP_ENABLED = "clock_detail_popup_enabled";
    public static final String KEY_CLOCK_DETAIL_LUNAR_DATE_ENABLED = "clock_detail_lunar_date_enabled";
    public static final String KEY_CLOCK_DETAIL_ACTION_GRID_ENABLED = "clock_detail_action_grid_enabled";
    public static final String KEY_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON = "clock_detail_action_grid_items_json";
    public static final String KEY_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON =
            "clock_detail_assistant_action_cache_json";
    public static final String KEY_MBACK_LONG_TOUCH_URL_ENABLED = "mback_long_touch_url_enabled";
    public static final String KEY_ASSISTANT_BACKGROUND_IMAGE = "assistant_background_image";
    public static final String KEY_ASSISTANT_BACKGROUND_CUSTOM = "assistant_background_custom";
    public static final String KEY_ASSISTANT_BACKGROUND_BLUR = "assistant_background_blur";
    public static final boolean DEFAULT_ASSISTANT_BACKGROUND_BLUR = true;
    public static final String KEY_ASSISTANT_BACKGROUND_FOREGROUND_MODE = "assistant_background_foreground_mode";
    public static final int ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR = 0;
    public static final int ASSISTANT_FOREGROUND_BLACK = 1;
    public static final int ASSISTANT_FOREGROUND_WHITE = 2;
    public static final String KEY_SIDE_GESTURE_ACTION = "side_gesture_action";
    public static final String KEY_TASK_SWITCHER_LOCKED_APPS = "task_switcher_locked_apps";
    public static final int SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT = 0;
    public static final int SIDE_GESTURE_ACTION_TASK_SCALE = 1;
    public static final int SIDE_GESTURE_ACTION_NONE = 2;
    public static final int SIDE_GESTURE_ACTION_BACK = 3;
    public static final int SIDE_GESTURE_ACTION_HOME = 4;
    public static final int SIDE_GESTURE_ACTION_RECENTS = 5;
    public static final int SIDE_GESTURE_ACTION_TASK_SWITCHER = 6;
    public static final int SIDE_GESTURE_ACTION_QUICK_TOOLS = 7;
    public static final int SIDE_GESTURE_ACTION_APP_LAUNCHER = 8;
    public static final int SIDE_GESTURE_ACTION_OPEN_APP = 9;
    public static final int SIDE_GESTURE_ACTION_OPEN_ACTIVITY = 10;
    public static final int SIDE_GESTURE_ACTION_OPEN_INTENT_URI = 11;
    public static final int SIDE_GESTURE_ACTION_OPEN_SCHEME_URL = 12;
    public static final int SIDE_GESTURE_ACTION_WINDOWMODE_PANEL = 13;
    public static final int SIDE_GESTURE_ACTION_WELT_WINDOW = 14;
    public static final int SIDE_GESTURE_ACTION_LOCK_SCREEN = 15;
    public static final int SIDE_GESTURE_ACTION_END_CURRENT_TASK = 16;
    public static final int DEFAULT_SIDE_GESTURE_ACTION = SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT;
    public static final String KEY_SIDE_GESTURE_TARGET_APP = "side_gesture_target_app";
    public static final String KEY_SIDE_GESTURE_TARGET_ACTIVITY = "side_gesture_target_activity";
    public static final String KEY_SIDE_GESTURE_TARGET_INTENT_URI = "side_gesture_target_intent_uri";
    public static final String KEY_SIDE_GESTURE_TARGET_SCHEME_URL = "side_gesture_target_scheme_url";
    public static final String KEY_SIDE_GESTURE_TARGETS_JSON = "side_gesture_targets_json";
    public static final String KEY_SIDE_GESTURE_UP_ACTION = "side_gesture_up_action";
    public static final String KEY_SIDE_GESTURE_DOWN_ACTION = "side_gesture_down_action";
    public static final String KEY_SIDE_GESTURE_LEFT_ACTION = "side_gesture_left_action";
    public static final String KEY_SIDE_GESTURE_LEFT_UP_ACTION = "side_gesture_left_up_action";
    public static final String KEY_SIDE_GESTURE_LEFT_DOWN_ACTION = "side_gesture_left_down_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_ACTION = "side_gesture_right_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_UP_ACTION = "side_gesture_right_up_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_DOWN_ACTION = "side_gesture_right_down_action";
    public static final String KEY_SIDE_GESTURE_LEFT_LONG_ACTION = "side_gesture_left_long_action";
    public static final String KEY_SIDE_GESTURE_LEFT_UP_LONG_ACTION = "side_gesture_left_up_long_action";
    public static final String KEY_SIDE_GESTURE_LEFT_DOWN_LONG_ACTION = "side_gesture_left_down_long_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_LONG_ACTION = "side_gesture_right_long_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_UP_LONG_ACTION = "side_gesture_right_up_long_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_DOWN_LONG_ACTION = "side_gesture_right_down_long_action";
    public static final String KEY_SIDE_GESTURE_LEFT_FAR_ACTION = "side_gesture_left_far_action";
    public static final String KEY_SIDE_GESTURE_LEFT_UP_FAR_ACTION = "side_gesture_left_up_far_action";
    public static final String KEY_SIDE_GESTURE_LEFT_DOWN_FAR_ACTION = "side_gesture_left_down_far_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_FAR_ACTION = "side_gesture_right_far_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_UP_FAR_ACTION = "side_gesture_right_up_far_action";
    public static final String KEY_SIDE_GESTURE_RIGHT_DOWN_FAR_ACTION = "side_gesture_right_down_far_action";
    public static final String KEY_SIDE_GESTURE_MODE = "side_gesture_mode";
    public static final int SIDE_GESTURE_MODE_DIRECTION = 0;
    public static final int SIDE_GESTURE_MODE_FAN = 1;
    public static final String[][] SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS = {
            {"side_gesture_fan_left_short_boundary_1", "side_gesture_fan_left_short_boundary_2"},
            {"side_gesture_fan_right_short_boundary_1", "side_gesture_fan_right_short_boundary_2"}
    };
    public static final String[][] SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS = {
            {"side_gesture_fan_left_long_boundary_1", "side_gesture_fan_left_long_boundary_2",
                    "side_gesture_fan_left_long_boundary_3", "side_gesture_fan_left_long_boundary_4"},
            {"side_gesture_fan_right_long_boundary_1", "side_gesture_fan_right_long_boundary_2",
                    "side_gesture_fan_right_long_boundary_3", "side_gesture_fan_right_long_boundary_4"}
    };
    public static final String KEY_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP = "side_gesture_fan_corner_distance_dp";
    public static final int DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_1 = -250;
    public static final int DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_2 = 250;
    public static final int DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_1 = -600;
    public static final int DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_2 = -300;
    public static final int DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_3 = 0;
    public static final int DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_4 = 300;
    public static final int DEFAULT_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP = 80;
    public static final String[][] SIDE_GESTURE_FAN_ACTION_KEYS = {
            {"side_gesture_fan_left_short_0", "side_gesture_fan_left_short_1", "side_gesture_fan_left_short_2",
                    "side_gesture_fan_right_short_0", "side_gesture_fan_right_short_1", "side_gesture_fan_right_short_2"},
            {"side_gesture_fan_left_long_0", "side_gesture_fan_left_long_1", "side_gesture_fan_left_long_2",
                    "side_gesture_fan_left_long_3", "side_gesture_fan_left_long_4", "side_gesture_fan_right_long_0",
                    "side_gesture_fan_right_long_1", "side_gesture_fan_right_long_2", "side_gesture_fan_right_long_3",
                    "side_gesture_fan_right_long_4"},
            {"side_gesture_fan_left_corner_top", "side_gesture_fan_left_corner_bottom",
                    "side_gesture_fan_right_corner_top", "side_gesture_fan_right_corner_bottom"}
    };
    private static final String[] SIDE_GESTURE_LEGACY_KEYS = {
            KEY_SIDE_GESTURE_ACTION, KEY_SIDE_GESTURE_UP_ACTION, KEY_SIDE_GESTURE_DOWN_ACTION,
            KEY_SIDE_GESTURE_ACTION, KEY_SIDE_GESTURE_UP_ACTION, KEY_SIDE_GESTURE_DOWN_ACTION
    };
    public static final String[][] SIDE_GESTURE_ACTION_KEYS = {
        {
            KEY_SIDE_GESTURE_LEFT_ACTION, KEY_SIDE_GESTURE_LEFT_UP_ACTION, KEY_SIDE_GESTURE_LEFT_DOWN_ACTION,
            KEY_SIDE_GESTURE_RIGHT_ACTION, KEY_SIDE_GESTURE_RIGHT_UP_ACTION, KEY_SIDE_GESTURE_RIGHT_DOWN_ACTION
        },
        {
            KEY_SIDE_GESTURE_LEFT_LONG_ACTION, KEY_SIDE_GESTURE_LEFT_UP_LONG_ACTION, KEY_SIDE_GESTURE_LEFT_DOWN_LONG_ACTION,
            KEY_SIDE_GESTURE_RIGHT_LONG_ACTION, KEY_SIDE_GESTURE_RIGHT_UP_LONG_ACTION, KEY_SIDE_GESTURE_RIGHT_DOWN_LONG_ACTION
        },
        {
            KEY_SIDE_GESTURE_LEFT_FAR_ACTION, KEY_SIDE_GESTURE_LEFT_UP_FAR_ACTION, KEY_SIDE_GESTURE_LEFT_DOWN_FAR_ACTION,
            KEY_SIDE_GESTURE_RIGHT_FAR_ACTION, KEY_SIDE_GESTURE_RIGHT_UP_FAR_ACTION, KEY_SIDE_GESTURE_RIGHT_DOWN_FAR_ACTION
        }
    };
    public static final int SIDE_GESTURE_SHORT = 0;
    public static final int SIDE_GESTURE_LONG = 1;
    public static final int SIDE_GESTURE_FAR = 2;
    public static final int SIDE_GESTURE_INHERIT_LONG = -1;
    public static final String KEY_ONE_HANDED_MODE_ENABLED = "one_handed_mode_enabled";
    public static final boolean DEFAULT_ONE_HANDED_MODE_ENABLED = false;
    public static final String KEY_ONE_HANDED_MODE_ACTION = "one_handed_mode_action";
    public static final int ONE_HANDED_MODE_ACTION_SYSTEM = 0;
    public static final int ONE_HANDED_MODE_ACTION_TASK_SCALE = 1;
    public static final int DEFAULT_ONE_HANDED_MODE_ACTION = ONE_HANDED_MODE_ACTION_SYSTEM;
    // Keep persisted gesture keys stable across app upgrades.
    public static final String KEY_ASSISTANT_GESTURE_ENABLED = "assistant_gesture_enabled";
    public static final String KEY_LAUNCHER_SIDE_GESTURE_ENABLED = "launcher_side_gesture_enabled";
    public static final boolean DEFAULT_LAUNCHER_SIDE_GESTURE_ENABLED = false;
    public static final String KEY_SIDE_BACK_ANIMATION_STYLE = "side_back_animation_style";
    public static final String KEY_SIDE_BACK_ARROW_LENGTH_DP = "side_back_arrow_length_dp";
    public static final String KEY_SIDE_BACK_ARROW_STROKE_DP = "side_back_arrow_stroke_dp";
    public static final String KEY_SIDE_BACK_ARROW_OPENING_ANGLE = "side_back_arrow_opening_angle";
    public static final String KEY_SIDE_BACK_ARROW_EDGE_OFFSET_DP = "side_back_arrow_edge_offset_dp";
    public static final String KEY_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP =
            "side_back_arrow_long_extra_distance_dp";
    public static final String KEY_SIDE_BACK_ARROW_ANIMATION_DURATION_MS =
            "side_back_arrow_animation_duration_ms";
    public static final String KEY_SIDE_BACK_ARROW_SHORT_COLOR = "side_back_arrow_short_color";
    public static final String KEY_SIDE_BACK_ARROW_LONG_COLOR = "side_back_arrow_long_color";
    public static final String KEY_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR =
            "side_back_arrow_short_outline_color";
    public static final String KEY_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR =
            "side_back_arrow_long_outline_color";
    public static final int DEFAULT_SIDE_BACK_ARROW_LENGTH_DP = 7;
    public static final int DEFAULT_SIDE_BACK_ARROW_STROKE_DP = 3;
    public static final int DEFAULT_SIDE_BACK_ARROW_OPENING_ANGLE = 80;
    public static final int DEFAULT_SIDE_BACK_ARROW_EDGE_OFFSET_DP = 16;
    public static final int DEFAULT_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP = 20;
    public static final int DEFAULT_SIDE_BACK_ARROW_ANIMATION_DURATION_MS = 180;
    public static final int DEFAULT_SIDE_BACK_ARROW_SHORT_COLOR = 0xFFFFFFFF;
    public static final int DEFAULT_SIDE_BACK_ARROW_LONG_COLOR = 0xFFFFFFFF;
    public static final int DEFAULT_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR = 0xFF000000;
    public static final int DEFAULT_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR = 0xFF000000;
    public static final int SIDE_BACK_ANIMATION_RIBBON = 0;
    public static final int SIDE_BACK_ANIMATION_FLOATING_ARROW = 1;
    // Keep the previous name for configuration compatibility.
    public static final int SIDE_BACK_ANIMATION_DIRECTIONAL_RIBBON =
            SIDE_BACK_ANIMATION_FLOATING_ARROW;
    public static final int DEFAULT_SIDE_BACK_ANIMATION_STYLE = SIDE_BACK_ANIMATION_RIBBON;
    public static final String KEY_ASSISTANT_GESTURE_PREVIEW_ENABLED =
            "assistant_gesture_preview_enabled";
    public static final String KEY_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED =
            "assistant_gesture_icon_preview_enabled";
    public static final String KEY_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED =
            "assistant_gesture_zone_overlay_enabled";
    public static final String KEY_ASSISTANT_GESTURE_ZONE_RADIUS_DP =
            "assistant_gesture_zone_radius_dp";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_RADIUS_DP = 100;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_CORE_PERCENT =
            "assistant_gesture_zone_core_percent";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_CORE_PERCENT = 45;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT =
            "assistant_gesture_zone_fill_opacity_percent";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT = 30;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT =
            "assistant_gesture_zone_stroke_opacity_percent";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT = 65;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP =
            "assistant_gesture_zone_stroke_width_tenth_dp";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP = 15;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_FADE_IN_MS =
            "assistant_gesture_zone_fade_in_ms";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_IN_MS = 120;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS =
            "assistant_gesture_zone_fade_out_ms";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS = 120;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_SHORT_COLOR =
            "assistant_gesture_zone_short_color";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_COLOR = 0xff3f8cff;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_LONG_COLOR =
            "assistant_gesture_zone_long_color";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_COLOR = 0xffffaa55;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_FAR_COLOR =
            "assistant_gesture_zone_far_color";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_COLOR = 0xff61c69b;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR =
            "assistant_gesture_zone_short_stroke_color";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR = 0xff69a9ff;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR =
            "assistant_gesture_zone_long_stroke_color";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR = 0xffffb45f;
    public static final String KEY_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR =
            "assistant_gesture_zone_far_stroke_color";
    public static final int DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR = 0xff6de1ad;
    public static final String KEY_ASSISTANT_GESTURE_SCENES = "assistant_gesture_scenes";
    public static final int ASSISTANT_GESTURE_SCENE_NORMAL = 1;
    public static final int ASSISTANT_GESTURE_SCENE_NOTIFICATION = 1 << 1;
    public static final int ASSISTANT_GESTURE_SCENE_CONTROL_CENTER = 1 << 2;
    public static final int DEFAULT_ASSISTANT_GESTURE_SCENES = ASSISTANT_GESTURE_SCENE_NORMAL
            | ASSISTANT_GESTURE_SCENE_NOTIFICATION | ASSISTANT_GESTURE_SCENE_CONTROL_CENTER;
    public static final String KEY_ASSISTANT_GESTURE_SIDE = "assistant_gesture_side";
    public static final int ASSISTANT_GESTURE_SIDE_LEFT = 0;
    public static final int ASSISTANT_GESTURE_SIDE_RIGHT = 1;
    public static final int ASSISTANT_GESTURE_SIDE_BOTH = 2;
    public static final int DEFAULT_ASSISTANT_GESTURE_SIDE = ASSISTANT_GESTURE_SIDE_LEFT;
    public static final String KEY_ASSISTANT_GESTURE_DISTANCE_DP = "assistant_gesture_distance_dp";
    public static final String KEY_ASSISTANT_GESTURE_UP_ANGLE = "assistant_gesture_up_angle";
    public static final String KEY_ASSISTANT_GESTURE_DOWN_ANGLE = "assistant_gesture_down_angle";
    public static final String KEY_ASSISTANT_GESTURE_MIN_VERTICAL_DP =
            "assistant_gesture_min_vertical_dp";
    public static final String KEY_WORKSPACE_LINK_ENABLED = "workspace_link_enabled";
    public static final String KEY_WORKSPACE_TILE_ENABLED = "workspace_tile_enabled";
    public static final String KEY_WELT_WINDOW_LINK_ENABLED = "welt_window_link_enabled";
    public static final String KEY_WORKSPACE_TOOLBAR_HEIGHT_DP = "workspace_toolbar_height_dp";
    public static final String KEY_WORKSPACE_TOOLBAR_POSITION_DP = "workspace_toolbar_position_dp";
    public static final String KEY_WORKSPACE_DEFAULT_SIDEBAR_ENABLED =
            "workspace_default_sidebar_enabled";
    public static final String KEY_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP =
            "one_handed_workspace_toolbar_height_dp";
    public static final String KEY_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP =
            "one_handed_workspace_toolbar_position_dp";
    public static final String KEY_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED =
            "one_handed_workspace_default_sidebar_enabled";
    public static final String KEY_WORKSPACE_SIDEBAR_WIDTH_PERCENT =
            "workspace_sidebar_width_percent";
    public static final String KEY_WORKSPACE_FLOW_LOGGING_ENABLED =
            "workspace_flow_logging_enabled";
    public static final boolean DEFAULT_ASSISTANT_GESTURE_ENABLED = false;
    public static final boolean DEFAULT_ASSISTANT_GESTURE_PREVIEW_ENABLED = false;
    public static final boolean DEFAULT_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED = false;
    public static final boolean DEFAULT_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED = false;
    public static final int DEFAULT_ASSISTANT_GESTURE_DISTANCE_DP = 140;
    public static final int MIN_ASSISTANT_GESTURE_DISTANCE_DP = 0;
    public static final int MAX_ASSISTANT_GESTURE_DISTANCE_DP = 240;
    public static final int DEFAULT_ASSISTANT_GESTURE_UP_ANGLE = 242;
    public static final int DEFAULT_ASSISTANT_GESTURE_DOWN_ANGLE = 242;
    public static final int MIN_ASSISTANT_GESTURE_ANGLE = 50;
    public static final int MAX_ASSISTANT_GESTURE_ANGLE = 600;
    public static final int DEFAULT_ASSISTANT_GESTURE_MIN_VERTICAL_DP = 24;
    public static final int MIN_ASSISTANT_GESTURE_MIN_VERTICAL_DP = 0;
    public static final int MAX_ASSISTANT_GESTURE_MIN_VERTICAL_DP = 120;
    public static final String KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED =
            "assistant_gesture_distance_split_enabled";
    public static final boolean DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED = false;
    public static final String KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP =
            "assistant_gesture_long_distance_dp";
    public static final int DEFAULT_ASSISTANT_GESTURE_LONG_DISTANCE_DP = 280;
    public static final int MIN_ASSISTANT_GESTURE_LONG_DISTANCE_DP = 0;
    public static final int MAX_ASSISTANT_GESTURE_LONG_DISTANCE_DP = 480;
    public static final String KEY_ASSISTANT_GESTURE_FAR_ENABLED = "assistant_gesture_far_enabled";
    public static final String KEY_ASSISTANT_GESTURE_FAR_DISTANCE_DP = "assistant_gesture_far_distance_dp";
    public static final int DEFAULT_ASSISTANT_GESTURE_FAR_DISTANCE_DP = 360;
    public static final int MAX_ASSISTANT_GESTURE_FAR_DISTANCE_DP = 720;
    public static final String KEY_ASSISTANT_GESTURE_TRIGGER_MODE = "assistant_gesture_trigger_mode";
    public static final int ASSISTANT_GESTURE_TRIGGER_AT_DISTANCE = 0;
    public static final int ASSISTANT_GESTURE_TRIGGER_ON_RELEASE = 1;
    public static final int DEFAULT_ASSISTANT_GESTURE_TRIGGER_MODE = ASSISTANT_GESTURE_TRIGGER_AT_DISTANCE;
    public static final boolean DEFAULT_WORKSPACE_LINK_ENABLED = false;
    public static final boolean DEFAULT_WORKSPACE_TILE_ENABLED = false;
    public static final boolean DEFAULT_WELT_WINDOW_LINK_ENABLED = false;
    public static final int DEFAULT_WORKSPACE_TOOLBAR_HEIGHT_DP = 40;
    public static final int MIN_WORKSPACE_TOOLBAR_HEIGHT_DP = 32;
    public static final int MAX_WORKSPACE_TOOLBAR_HEIGHT_DP = 80;
    public static final int DEFAULT_WORKSPACE_TOOLBAR_POSITION_DP = 0;
    public static final int MIN_WORKSPACE_TOOLBAR_POSITION_DP = 0;
    public static final int MAX_WORKSPACE_TOOLBAR_POSITION_DP = 240;
    public static final boolean DEFAULT_WORKSPACE_DEFAULT_SIDEBAR_ENABLED = false;
    public static final int DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP = DEFAULT_WORKSPACE_TOOLBAR_HEIGHT_DP;
    public static final int DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP = DEFAULT_WORKSPACE_TOOLBAR_POSITION_DP;
    public static final boolean DEFAULT_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED = false;
    public static final int DEFAULT_WORKSPACE_SIDEBAR_WIDTH_PERCENT = 22;
    public static final int MIN_WORKSPACE_SIDEBAR_WIDTH_PERCENT = 18;
    public static final int MAX_WORKSPACE_SIDEBAR_WIDTH_PERCENT = 32;
    public static final boolean DEFAULT_WORKSPACE_FLOW_LOGGING_ENABLED = false;
    public static final String KEY_MBACK_LONG_TOUCH_ACTION = "mback_long_touch_action";
    public static final String KEY_MBACK_LONG_TOUCH_INTENT_URI = "mback_long_touch_intent_uri";
    public static final String KEY_WINDOWMODE_SIDE_GESTURE_ENABLED = "windowmode_side_gesture_enabled";
    public static final String KEY_WINDOWMODE_CUSTOMIZATION_ENABLED =
            "windowmode_customization_enabled";
    public static final String KEY_WINDOWMODE_SIDE_GESTURE_ACTION = "windowmode_side_gesture_action";
    public static final String KEY_WINDOWMODE_SIDE_GESTURE_INTENT_URI = "windowmode_side_gesture_intent_uri";
    public static final String KEY_CORNER_GESTURE_LEFT_ACTION = "corner_gesture_left_action";
    public static final String KEY_CORNER_GESTURE_RIGHT_ACTION = "corner_gesture_right_action";
    public static final String KEY_CORNER_GESTURE_LEFT_LONG_ACTION = "corner_gesture_left_long_action";
    public static final String KEY_CORNER_GESTURE_RIGHT_LONG_ACTION = "corner_gesture_right_long_action";
    public static final String KEY_CORNER_GESTURE_LEFT_FAR_ACTION = "corner_gesture_left_far_action";
    public static final String KEY_CORNER_GESTURE_RIGHT_FAR_ACTION = "corner_gesture_right_far_action";
    public static final String KEY_CORNER_GESTURE_SPLIT_ENABLED = "corner_gesture_split_enabled";
    public static final String KEY_CORNER_GESTURE_FAR_ENABLED = "corner_gesture_far_enabled";
    public static final String KEY_CORNER_GESTURE_DISTANCE_DP = "corner_gesture_distance_dp";
    public static final String KEY_CORNER_GESTURE_LONG_DISTANCE_DP = "corner_gesture_long_distance_dp";
    public static final String KEY_CORNER_GESTURE_FAR_DISTANCE_DP = "corner_gesture_far_distance_dp";
    public static final int DEFAULT_CORNER_GESTURE_DISTANCE_DP = 80;
    public static final int DEFAULT_CORNER_GESTURE_LONG_DISTANCE_DP = 180;
    public static final int DEFAULT_CORNER_GESTURE_FAR_DISTANCE_DP = 280;
    public static final String[][] CORNER_GESTURE_ACTION_KEYS = {
            {KEY_CORNER_GESTURE_LEFT_ACTION, KEY_CORNER_GESTURE_RIGHT_ACTION},
            {KEY_CORNER_GESTURE_LEFT_LONG_ACTION, KEY_CORNER_GESTURE_RIGHT_LONG_ACTION},
            {KEY_CORNER_GESTURE_LEFT_FAR_ACTION, KEY_CORNER_GESTURE_RIGHT_FAR_ACTION}
    };
    public static final String KEY_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED =
            "windowmode_side_gesture_prewarm_enabled";
    public static final String KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED =
            "windowmode_hover_fullscreen_enabled";
    public static final String KEY_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS =
            "windowmode_hover_fullscreen_timeout_ms";
    public static final String KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED =
            "windowmode_two_ring_launcher_enabled";
    public static final String KEY_WINDOWMODE_TWO_RING_OUTER_APP_COUNT =
            "windowmode_two_ring_outer_app_count";
    public static final String KEY_WINDOWMODE_TWO_RING_INNER_APP_COUNT =
            "windowmode_two_ring_inner_app_count";
    public static final String KEY_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT =
            "windowmode_two_ring_inner_icon_scale_percent";
    public static final String KEY_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT =
            "windowmode_two_ring_inner_radius_percent";
    public static final String KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED =
            "windowmode_recent_inner_ring_enabled";
    public static final String KEY_WINDOWMODE_RECENT_INNER_RING_APP_COUNT =
            "windowmode_recent_inner_ring_app_count";
    public static final String KEY_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT =
            "windowmode_recent_inner_ring_icon_scale_percent";
    public static final String KEY_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT =
            "windowmode_recent_inner_ring_radius_percent";
    public static final String KEY_CARLINK_EXPAND_APPS_ENABLED = "carlink_expand_apps_enabled";
    public static final String KEY_SHARE_TARGETS_ENABLED = "share_targets_enabled";
    public static final String KEY_SHARE_READ_MANIFEST_ENTRIES = "share_read_manifest_entries";
    public static final String KEY_SHARE_TARGET_PROFILES = "share_target_profiles";
    public static final String KEY_SHARE_TARGET_ORDER = "share_target_order";
    public static final String KEY_SHARE_HIDDEN_TARGETS = "share_hidden_targets";
    public static final String KEY_OPEN_WITH_TARGETS_ENABLED = "open_with_targets_enabled";
    public static final String KEY_OPEN_WITH_READ_MANIFEST_ENTRIES = "open_with_read_manifest_entries";
    public static final String KEY_OPEN_WITH_TARGET_PROFILES = "open_with_target_profiles";
    public static final String KEY_OPEN_WITH_TARGET_ORDER = "open_with_target_order";
    public static final String KEY_OPEN_WITH_HIDDEN_TARGETS = "open_with_hidden_targets";
    public static final String KEY_CARLINK_NETEASE_COLD_START_FIX_ENABLED =
            "carlink_netease_cold_start_fix_enabled";
    public static final String KEY_CARLINK_DAY_NIGHT_ISOLATION_ENABLED =
            "carlink_day_night_isolation_enabled";
    public static final String KEY_CARLINK_PERIODIC_REDRAW_DISABLED =
            "carlink_periodic_redraw_disabled";
    public static final String KEY_CARLINK_TOUCH_LOG_FILTER_ENABLED =
            "carlink_touch_log_filter_enabled";
    public static final String KEY_CARLINK_TASK_LISTENER_CLEANUP_ENABLED =
            "carlink_task_listener_cleanup_enabled";
    public static final String KEY_MBACK_NAV_BAR_TRANSPARENT = "mback_nav_bar_transparent";
    public static final String KEY_MBACK_NAVIGATION_ENABLED = "mback_navigation_enabled";
    public static final String KEY_NOTIFICATION_APP_ICON_ENABLED = "notification_app_icon_enabled";
    public static final String KEY_ANIP_ICON_ENABLED = "anip_icon_enabled";
    public static final String KEY_ANIP_ICON_MODE = "anip_icon_mode";
    public static final String KEY_ANIP_SOURCE_TYPE = "anip_source_type";
    public static final String KEY_ANIP_REPOSITORY = "anip_repository";
    public static final String KEY_ANIP_BASE_URL = "anip_base_url";
    /**
     * Colour used to paint the monochrome ANIP artwork.
     *
     * <p>Automatic detection depends on status bar callbacks that are not reliable across vendor
     * builds, so the colour can be pinned instead.
     */
    public static final String KEY_ANIP_ICON_COLOR_MODE = "anip_icon_color_mode";
    /** Tag of the bundle downloaded at runtime; absent means the APK assets are used. */
    public static final String KEY_ANIP_INSTALLED_TAG = "anip_installed_tag";
    /** Publish timestamp of the downloaded bundle, used to detect a newer release. */
    public static final String KEY_ANIP_INSTALLED_TIMESTAMP = "anip_installed_timestamp";
    /** Desired bundle shared with SystemUI: a release manifest, "removed", or empty for first use. */
    public static final String KEY_ANIP_BUNDLE_TARGET = "anip_bundle_target";
    /** Last target actually installed in this process; never synchronized to another process. */
    public static final String KEY_ANIP_LOCAL_BUNDLE_TARGET = "anip_local_bundle_target";
    public static final String KEY_NOTIFICATION_APP_ICON_SIZE_DP = "notification_app_icon_size_dp";
    public static final String KEY_NOTIFICATION_APP_ICON_PADDING_DP = "notification_app_icon_padding_dp";
    public static final String KEY_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED =
            "notification_card_corner_radius_enabled";
    public static final String KEY_NOTIFICATION_CARD_CORNER_RADIUS_DP =
            "notification_card_corner_radius_dp";
    public static final String KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED =
            "launcher_recents_card_corner_radius_enabled";
    public static final String KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP =
            "launcher_recents_card_corner_radius_dp";
    public static final String KEY_LAUNCHER_IOS_STACK_RECENTS_ENABLED =
            "launcher_ios_stack_recents_enabled";
    public static final String KEY_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED =
            "launcher_ios_stack_recents_blur_enabled";
    public static final String KEY_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED =
            "launcher_ios_stack_recents_shadow_enabled";
    public static final String KEY_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED =
            "launcher_ios_stack_recents_clear_all_button_enabled";
    public static final String KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED =
            "launcher_stack_current_app_centered";
    public static final String KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT =
            "launcher_stack_right_visible_percent";
    public static final String KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT =
            "launcher_stack_left_move_percent";
    public static final String KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT =
            "launcher_stack_left_rest_inset_percent";
    public static final String KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT =
            "launcher_stack_min_scale_percent";
    public static final String KEY_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT =
            "launcher_stack_scale_curve_x1_percent";
    public static final String KEY_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT =
            "launcher_stack_scale_curve_y1_percent";
    public static final String KEY_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT =
            "launcher_stack_scale_curve_x2_percent";
    public static final String KEY_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT =
            "launcher_stack_scale_curve_y2_percent";
    public static final String KEY_LAUNCHER_STACK_MAX_LAYERS =
            "launcher_stack_max_layers";
    public static final String KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT =
            "launcher_stack_entry_lift_percent";
    public static final String KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT =
            "launcher_stack_entry_initial_spread_percent";
    public static final String KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT =
            "launcher_stack_release_initial_spread_percent";
    public static final String KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT =
            "launcher_stack_desktop_entry_visible_count";
    public static final String KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX =
            "launcher_stack_desktop_entry_anchor_index";
    public static final String KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS =
            "launcher_stack_gesture_release_duration_ms";
    public static final String KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS =
            "launcher_stack_stable_visible_radius";
    public static final String KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS =
            "launcher_stack_entry_light_radius";
    public static final String KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS =
            "launcher_stack_gesture_release_core_radius";
    public static final String KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS =
            "launcher_stack_app_flow_light_radius";
    public static final String KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT =
            "launcher_stack_right_base_speedup_percent";
    public static final String KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT =
            "launcher_stack_right_speedup_percent";
    public static final String KEY_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT =
            "launcher_stack_horizontal_drag_resistance_percent";
    public static final String KEY_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT =
            "launcher_stack_horizontal_page_threshold_percent";
    public static final String KEY_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP =
            "launcher_stack_horizontal_fling_velocity_dp";
    public static final String KEY_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS =
            "launcher_stack_horizontal_snap_duration_ms";
    public static final String KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT =
            "launcher_stack_blank_exit_scale_delta_percent";
    public static final String KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT =
            "launcher_stack_blank_exit_extra_travel_percent";
    public static final String KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT =
            "launcher_stack_task_launch_extra_width_percent";
    public static final String KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS =
            "launcher_stack_dismiss_success_anim_ms";
    public static final String KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS =
            "launcher_stack_dismiss_cancel_anim_ms";
    public static final String KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS =
            "launcher_stack_dismiss_relayout_anim_ms";
    public static final String KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT =
            "launcher_stack_dismiss_drag_relayout_max_percent";
    public static final String KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT =
            "launcher_stack_dismiss_secondary_dominance_percent";
    public static final String KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY =
            "launcher_stack_dismiss_min_fling_velocity";
    public static final String KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP =
            "launcher_stack_menu_pull_threshold_dp";
    public static final String KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP =
            "launcher_stack_content_max_blur_dp";
    public static final String KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP =
            "launcher_stack_shadow_elevation_dp";
    public static final String KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT =
            "launcher_stack_content_blur_start_alpha_percent";
    public static final String KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT =
            "launcher_stack_left_fade_distance_percent";
    public static final String KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT =
            "launcher_stack_title_fade_distance_percent";
    public static final String KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT =
            "launcher_stack_left_release_alpha_threshold_percent";
    public static final String KEY_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED =
            "launcher_page_indicator_swipe_enabled";
    public static final String KEY_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED =
            "launcher_app_close_any_icon_enabled";
    public static final String KEY_LAUNCHER_AICY_ENTRY_ENABLED = "launcher_aicy_entry_enabled";
    public static final String KEY_LAUNCHER_AICY_ENTRY_TEXT = "launcher_aicy_entry_text";
    public static final String KEY_LAUNCHER_AICY_ENTRY_TARGET = "launcher_aicy_entry_target";
    public static final String KEY_LAUNCHER_FOLDER_BG_COLOR = "launcher_folder_bg_color";
    public static final String KEY_NOTIFICATION_RULES_ENABLED = "notification_rules_enabled";
    public static final boolean DEFAULT_NOTIFICATION_RULES_ENABLED = false;
    public static final String KEY_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED =
            "notification_system_blur_only_enabled";
    public static final String KEY_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE =
            "notification_system_blur_carrier_color_mode";
    public static final String KEY_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR =
            "notification_system_blur_light_color";
    public static final String KEY_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR =
            "notification_system_blur_dark_color";
    public static final String KEY_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED =
            "notification_text_follow_status_bar_enabled";
    public static final String KEY_MBACK_INSET_SIZE = "mback_inset_size";
    public static final String KEY_MBACK_NAV_BAR_HEIGHT = "mback_nav_bar_height";
    public static final String KEY_MBACK_HIDE_PILL = "mback_hide_pill";
    public static final String KEY_MBACK_PILL_LENGTH = "mback_pill_length";
    public static final String KEY_MBACK_PILL_THICKNESS = "mback_pill_thickness";
    public static final String KEY_MBACK_PILL_INTERACTION_SYNC_ENABLED =
            "mback_pill_interaction_sync_enabled";
    public static final String KEY_IME_TOOLBAR_ENABLED = "ime_toolbar_enabled";
    public static final String KEY_IME_REPLACE_ORIGINAL_CONTROL_BAR = "ime_force_stock_control_bar";
    public static final String KEY_IME_CONTROL_BAR_EXPANSION_ENABLED = "ime_control_bar_expansion_enabled";
    public static final String KEY_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED =
            "ime_verification_code_auto_copy_enabled";
    private static final String KEY_IME_VERIFICATION_CODE_SLOT_MIGRATED =
            "ime_verification_code_slot_migrated";
    public static final String KEY_IME_CONTROL_BAR_BUTTON_SLOTS = "ime_control_bar_button_slots";
    public static final String KEY_IME_CONTROL_BAR_TEXT_SLOTS = "ime_control_bar_text_slots";
    public static final String KEY_IME_CONTROL_BAR_ICON_SCALE_PERCENT = "ime_control_bar_icon_scale_percent";
    public static final String KEY_IME_CONTROL_BAR_ICON_ALPHA_PERCENT = "ime_control_bar_icon_alpha_percent";
    public static final String KEY_IME_CONTROL_BAR_Y_OFFSET_DP = "ime_control_bar_y_offset_dp";
    public static final String KEY_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE =
            "ime_control_bar_landscape_floating_mode";
    public static final int IME_CONTROL_BAR_LANDSCAPE_FLOATING_FOLLOW = 0;
    public static final int IME_CONTROL_BAR_LANDSCAPE_FLOATING_COMPACT = 1;
    public static final int IME_CONTROL_BAR_LANDSCAPE_FLOATING_HIDE = 2;
    public static final int IME_CONTROL_BAR_LANDSCAPE_FLOATING_DEFAULT = 3;
    public static final String KEY_IME_CONTROL_BAR_BUTTON_ORDER = "ime_toolbar_order";
    public static final String KEY_IME_CONTROL_BAR_HIDDEN_BUTTONS = "ime_control_bar_hidden_buttons";
    public static final String KEY_IME_CONTROL_BAR_ALIGNMENT = "ime_control_bar_alignment";
    public static final String KEY_TELEPHONY_DEBUG_ENABLED = "telephony_debug_enabled";
    public static final String KEY_WIFI_PERF_LOGGING_ENABLED = "wifi_perf_logging_enabled";
    public static final String KEY_WIFI_SHARE_PASSWORD_ENABLED = "wifi_share_password_enabled";
    public static final String KEY_ONEMIND_PERF_DISABLE_ENABLED =
            "onemind_perf_disable_enabled";
    public static final String KEY_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED =
            "mz_safe_background_optimization_enabled";
    public static final String KEY_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED =
            "package_installer_safety_bypass_enabled";
    public static final String KEY_PACKAGE_INSTALLER_DETAILS_ENABLED =
            "package_installer_details_enabled";
    public static final String KEY_ONEMIND_LOGCAT_ENABLED =
            "onemind_logcat_enabled";
    static final String KEY_ONEMIND_HOOK_INSTALLED_UPTIME_MS =
            "__onemind_hook_installed_uptime_ms";
    static final String KEY_ONEMIND_HOOK_INTERCEPT_COUNT =
            "__onemind_hook_intercept_count";
    static final String KEY_ONEMIND_HOOK_LAST_INTERCEPT_UPTIME_MS =
            "__onemind_hook_last_intercept_uptime_ms";
    static final String KEY_ONEMIND_HOOK_LAST_INTERCEPT_POINT =
            "__onemind_hook_last_intercept_point";
    public static final String KEY_TELEPHONY_DEBUG_SIM_COUNT = "telephony_debug_sim_count";
    public static final String KEY_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT = "telephony_debug_default_data_slot";
    public static final String KEY_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE = "telephony_debug_slot1_network_profile";
    public static final String KEY_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL = "telephony_debug_slot1_signal_level";
    public static final String KEY_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE = "telephony_debug_slot2_network_profile";
    public static final String KEY_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL = "telephony_debug_slot2_signal_level";
    public static final boolean DEFAULT_ENABLED = false;
    public static final boolean DEFAULT_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED = false;
    public static final boolean DEFAULT_STATUS_BAR_TINT_ENABLED = false;
    public static final int DEFAULT_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT = 902;
    public static final boolean DEFAULT_HIDE_IDLE_CAMERA_CUTOUT = false;
    public static final boolean DEFAULT_CONTROL_CENTER_MASK_ENABLED = false;
    public static final int DEFAULT_CONTROL_CENTER_MASK_LIGHT_COLOR = 0xFFCCCCCC;
    public static final int DEFAULT_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT = 45;
    public static final int DEFAULT_CONTROL_CENTER_MASK_DARK_COLOR = 0xFF333333;
    public static final int DEFAULT_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT = 45;
    public static final boolean DEFAULT_CONTROL_CENTER_TILE_BG_ENABLED = false;
    public static final int DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_COLOR = 0xFFFFFFFF;
    public static final int DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT = 50;
    public static final int DEFAULT_CONTROL_CENTER_TILE_BG_DARK_COLOR = 0xFF000000;
    public static final int DEFAULT_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT = 30;
    public static final boolean DEFAULT_CONTROL_CENTER_TILE_ACTIVE_ENABLED = false;
    public static final boolean DEFAULT_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR = true;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR = 0xFF007AFF;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT = 100;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR = 0xFF007AFF;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT = 100;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR = 0xFFFFBE0A;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR = 0xFFFFBE0A;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR = 0xFF2EB860;
    public static final int DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR = 0xFF2CC155;
    public static final boolean DEFAULT_CONTROL_CENTER_SLIDER_BG_ENABLED = true;
    public static final boolean DEFAULT_BATTERY_CODE_DRAW_ENABLED = false;
    public static final boolean DEFAULT_BATTERY_CHARGING_POWER_ENABLED = false;
    public static final boolean DEFAULT_BATTERY_POWER_ALWAYS_ENABLED = false;
    public static final int DEFAULT_BATTERY_CHARGING_POWER_FONT_WEIGHT = 500;
    public static final int DEFAULT_BATTERY_CHARGING_POWER_TEXT_SIZE_SP = 10;
    public static final boolean DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED = false;
    public static final boolean DEFAULT_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED = false;
    static final boolean DEFAULT_CAMERA_CIRCLE_BATTERY_TINT_ENABLED = false;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT = 118;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR = 0xFF088BFF;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR = 0xFFFFFFFF;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR = 0xFF20D013;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR = 0xFFFFAC26;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_LOW_COLOR = 0xFFF6400F;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT = 100;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT = 100;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP = 0;
    public static final int DEFAULT_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP = 0;
    public static final boolean DEFAULT_SIGNAL_CODE_DRAW_ENABLED = false;
    public static final boolean DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_ENABLED = false;
    public static final String DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT = "5G";
    public static final String DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT = "5GA";
    public static final String DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT = "";
    public static final boolean DEFAULT_WIFI_CODE_DRAW_ENABLED = false;
    public static final int DEFAULT_WIFI_BAND_CORNER_PERCENT = 25;
    public static final int DEFAULT_WIFI_TIP_CORNER_PERCENT = 18;
    public static final int DEFAULT_WIFI_BAND_GAP_PERCENT = 80;
    static final int DEFAULT_WIFI_ICON_STYLE = WifiIconStyles.DEFAULT;
    public static final boolean DEFAULT_SIGNAL_WIFI_SWAP_ENABLED = false;
    public static final boolean DEFAULT_BATTERY_LEVEL_TEXT_ENABLED = false;
    public static final boolean DEFAULT_BATTERY_HOLLOW_ENABLED = false;
    public static final boolean DEFAULT_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL = false;
    public static final int DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT = 100;
    public static final int DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT = 100;
    public static final int DEFAULT_BATTERY_ICON_Y_OFFSET_DP = 0;
    public static final int DEFAULT_BATTERY_BOLT_Y_OFFSET_DP = 0;
    public static final int DEFAULT_SIGNAL_SINGLE_Y_OFFSET_DP = 0;
    public static final int DEFAULT_SIGNAL_BADGE_Y_OFFSET_DP = 0;
    public static final int DEFAULT_SIGNAL_DUAL_Y_OFFSET_DP = 0;
    public static final int DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT = 38;
    public static final int DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT = 58;
    public static final int DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT = 79;
    public static final int DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT = 100;
    public static final int DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT = 100;
    public static final int DEFAULT_WIFI_Y_OFFSET_DP = 0;
    public static final int DEFAULT_CLOCK_RIGHT_PADDING_OFFSET_DP = 0;
    public static final boolean DEFAULT_LOCKSCREEN_CANVAS_CLOCK_ENABLED = false;
    public static final int CLOCK_RIGHT_PADDING_OFFSET_MIN_TENTH_DP = -30;
    public static final int CLOCK_RIGHT_PADDING_OFFSET_MAX_TENTH_DP = 240;
    public static final boolean DEFAULT_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED = false;
    public static final int DEFAULT_CONNECTION_RATE_SHOW_THRESHOLD_KB = 100;
    public static final int DEFAULT_CONNECTION_RATE_HIDE_THRESHOLD_KB = 32;
    public static final int DEFAULT_CONNECTION_RATE_SHOW_SAMPLE_COUNT = 2;
    public static final int DEFAULT_CONNECTION_RATE_HIDE_SAMPLE_COUNT = 3;
    public static final String DEFAULT_CLOCK_CUSTOM_FORMAT = "";
    public static final String DEFAULT_CLOCK_EXPRESSION_TOKEN_ORDER = "";
    public static final boolean DEFAULT_CONTROL_CENTER_CLOCK_SECONDS_ENABLED = false;
    public static final boolean DEFAULT_CLOCK_BOLD_ENABLED = false;
    public static final int DEFAULT_CLOCK_FONT_WEIGHT = 900;
    public static final int DEFAULT_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT = 100;
    public static final boolean DEFAULT_CLOCK_DETAIL_POPUP_ENABLED = false;
    public static final boolean DEFAULT_CLOCK_DETAIL_LUNAR_DATE_ENABLED = false;
    public static final boolean DEFAULT_CLOCK_DETAIL_ACTION_GRID_ENABLED = false;
    public static final String DEFAULT_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON =
            ClockDetailActionCodec.DEFAULT_PRESET_JSON;
    public static final String DEFAULT_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON = "";
    public static final boolean DEFAULT_MBACK_LONG_TOUCH_URL_ENABLED = false;
    public static final int MBACK_LONG_TOUCH_ACTION_INTENT_URI = 0;
    public static final int MBACK_LONG_TOUCH_ACTION_CLOCK_POPUP = 1;
    public static final int MBACK_LONG_TOUCH_ACTION_STAR_APPS = 2;
    public static final int DEFAULT_MBACK_LONG_TOUCH_ACTION = MBACK_LONG_TOUCH_ACTION_STAR_APPS;
    public static final String DEFAULT_MBACK_LONG_TOUCH_INTENT_URI = "";
    public static final boolean DEFAULT_WINDOWMODE_SIDE_GESTURE_ENABLED = false;
    public static final boolean DEFAULT_WINDOWMODE_CUSTOMIZATION_ENABLED = false;
    public static final boolean DEFAULT_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED = false;
    public static final boolean DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED = false;
    public static final int DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS = 1000;
    public static final boolean DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED = false;
    public static final int DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT = 7;
    public static final int DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT = 4;
    public static final int DEFAULT_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT = 100;
    public static final int DEFAULT_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT = 62;
    public static final boolean DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED = false;
    public static final int DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT = 4;
    public static final int DEFAULT_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT = 100;
    public static final int DEFAULT_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT = 38;
    public static final boolean DEFAULT_CARLINK_EXPAND_APPS_ENABLED = false;
    public static final boolean DEFAULT_SHARE_TARGETS_ENABLED = false;
    public static final boolean DEFAULT_SHARE_READ_MANIFEST_ENTRIES = false;
    public static final boolean DEFAULT_OPEN_WITH_TARGETS_ENABLED = false;
    public static final boolean DEFAULT_OPEN_WITH_READ_MANIFEST_ENTRIES = false;
    public static final boolean DEFAULT_CARLINK_NETEASE_COLD_START_FIX_ENABLED = false;
    public static final boolean DEFAULT_CARLINK_DAY_NIGHT_ISOLATION_ENABLED = false;
    public static final boolean DEFAULT_CARLINK_PERIODIC_REDRAW_DISABLED = false;
    public static final boolean DEFAULT_CARLINK_TOUCH_LOG_FILTER_ENABLED = false;
    public static final boolean DEFAULT_CARLINK_TASK_LISTENER_CLEANUP_ENABLED = false;
    public static final boolean DEFAULT_MBACK_NAV_BAR_TRANSPARENT = false;
    public static final boolean DEFAULT_MBACK_NAVIGATION_ENABLED = false;
    public static final boolean DEFAULT_NOTIFICATION_APP_ICON_ENABLED = false;
    /**
     * Off by default: enabling it replaces the desktop-icon fallback with ANIP artwork for covered
     * applications, which changes what existing users already see.
     */
    public static final boolean DEFAULT_ANIP_ICON_ENABLED = false;
    public static final String DEFAULT_ANIP_ICON_MODE = "{}";
    /** Public mirror by default: the canonical GitHub Releases host is often unreachable in China. */
    public static final int DEFAULT_ANIP_SOURCE_TYPE = 1;
    public static final String DEFAULT_ANIP_REPOSITORY = "BetterAndroid/android-notification-icon-project";
    public static final String DEFAULT_ANIP_BASE_URL = "";
    /** 0 = follow the status bar, 1 = always white, 2 = always black. */
    public static final int DEFAULT_ANIP_ICON_COLOR_MODE = 0;
    public static final int DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP = 20;
    public static final int DEFAULT_NOTIFICATION_APP_ICON_PADDING_DP = 0;
    public static final boolean DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED = false;
    public static final int DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_DP = 14;
    public static final boolean DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED = false;
    public static final int DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP = 24;
    public static final boolean DEFAULT_LAUNCHER_IOS_STACK_RECENTS_ENABLED = false;
    public static final boolean DEFAULT_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED = false;
    public static final boolean DEFAULT_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED = false;
    public static final boolean DEFAULT_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED = false;
    public static final boolean DEFAULT_LAUNCHER_STACK_CURRENT_APP_CENTERED = false;
    public static final int DEFAULT_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT = 80;
    public static final int DEFAULT_LAUNCHER_STACK_LEFT_MOVE_PERCENT = 45;
    public static final int DEFAULT_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT = -15;
    public static final int DEFAULT_LAUNCHER_STACK_MIN_SCALE_PERCENT = 92;
    public static final int DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT = 33;
    public static final int DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT = 0;
    public static final int DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT = 67;
    public static final int DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT = 100;
    public static final int DEFAULT_LAUNCHER_STACK_MAX_LAYERS = 3;
    public static final int DEFAULT_LAUNCHER_STACK_ENTRY_LIFT_PERCENT = 5;
    public static final int DEFAULT_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT = 80;
    public static final int DEFAULT_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT = 35;
    public static final int DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT = 3;
    public static final int DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX = 0;
    public static final int DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS = 320;
    public static final int DEFAULT_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS = 2;
    public static final int DEFAULT_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS = 2;
    public static final int DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS = 2;
    public static final int DEFAULT_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS = 3;
    public static final int DEFAULT_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT = 16;
    public static final int DEFAULT_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT = 40;
    public static final int DEFAULT_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT = 0;
    public static final int DEFAULT_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT = 14;
    public static final int DEFAULT_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP = 500;
    public static final int DEFAULT_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS = 750;
    public static final int DEFAULT_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT = 4;
    public static final int DEFAULT_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT = 18;
    public static final int DEFAULT_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT = 25;
    public static final int DEFAULT_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS = 180;
    public static final int DEFAULT_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS = 320;
    public static final int DEFAULT_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS = 320;
    public static final int DEFAULT_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT = 50;
    public static final int DEFAULT_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT = 120;
    public static final int DEFAULT_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY = 1200;
    public static final int DEFAULT_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP = 100;
    public static final int DEFAULT_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP = 18;
    public static final int DEFAULT_LAUNCHER_STACK_SHADOW_ELEVATION_DP = 4;
    public static final int DEFAULT_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT = 85;
    public static final int DEFAULT_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT = 24;
    public static final int DEFAULT_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT = 160;
    public static final int DEFAULT_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT = 5;
    public static final boolean DEFAULT_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED = false;
    public static final boolean DEFAULT_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED = false;
    public static final boolean DEFAULT_LAUNCHER_AICY_ENTRY_ENABLED = false;
    public static final String DEFAULT_LAUNCHER_AICY_ENTRY_TEXT = "Aicy";
    public static final String DEFAULT_LAUNCHER_AICY_ENTRY_TARGET = "";
    public static final String DEFAULT_LAUNCHER_FOLDER_BG_COLOR = "";
    public static final boolean DEFAULT_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED = false;
    public static final int NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_FOLLOW_SYSTEM = 0;
    public static final int NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_LIGHT = 1;
    public static final int NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_DARK = 2;
    public static final int DEFAULT_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE =
            NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_FOLLOW_SYSTEM;
    public static final String DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR = "#26FFFFFF";
    public static final String DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR = "#331A1A1A";
    public static final boolean DEFAULT_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED = false;
    public static final int DEFAULT_MBACK_INSET_SIZE = -1;
    public static final int DEFAULT_MBACK_NAV_BAR_HEIGHT = -1;
    public static final boolean DEFAULT_MBACK_HIDE_PILL = false;
    public static final int DEFAULT_MBACK_PILL_LENGTH = -1;
    public static final int DEFAULT_MBACK_PILL_THICKNESS = -1;
    public static final boolean DEFAULT_MBACK_PILL_INTERACTION_SYNC_ENABLED = false;
    public static final boolean DEFAULT_IME_TOOLBAR_ENABLED = false;
    public static final boolean DEFAULT_IME_REPLACE_ORIGINAL_CONTROL_BAR = false;
    public static final boolean DEFAULT_IME_CONTROL_BAR_EXPANSION_ENABLED = false;
    public static final boolean DEFAULT_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED = false;
    public static final String DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS =
            "paste,undo,delete,select_all,copy,switch_ime,stock_back";
    public static final String DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS = "";
    public static final int DEFAULT_IME_CONTROL_BAR_ICON_SCALE_PERCENT = 100;
    public static final int DEFAULT_IME_CONTROL_BAR_ICON_ALPHA_PERCENT = 100;
    public static final int DEFAULT_IME_CONTROL_BAR_Y_OFFSET_DP = 0;
    public static final int DEFAULT_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE =
            IME_CONTROL_BAR_LANDSCAPE_FLOATING_FOLLOW;
    public static final boolean DEFAULT_TELEPHONY_DEBUG_ENABLED = false;
    public static final boolean DEFAULT_WIFI_PERF_LOGGING_ENABLED = false;
    public static final boolean DEFAULT_WIFI_SHARE_PASSWORD_ENABLED = false;
    public static final boolean DEFAULT_ONEMIND_PERF_DISABLE_ENABLED = false;
    public static final boolean DEFAULT_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED = false;
    public static final boolean DEFAULT_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED = false;
    public static final boolean DEFAULT_PACKAGE_INSTALLER_DETAILS_ENABLED = false;
    public static final boolean DEFAULT_ONEMIND_LOGCAT_ENABLED = false;
    public static final int DEFAULT_TELEPHONY_DEBUG_SIM_COUNT = 2;
    public static final int TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_NONE = -1;
    public static final int TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD1 = 0;
    public static final int TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD2 = 1;
    public static final int DEFAULT_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT = TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD1;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE = 0;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_2G = 1;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_3G = 2;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_4G = 3;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_5G = 4;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA = 5;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_5GA = 6;
    public static final int TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS = 7;
    public static final int DEFAULT_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE = TELEPHONY_DEBUG_NETWORK_PROFILE_5G;
    public static final int DEFAULT_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL = 4;
    public static final int DEFAULT_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE = TELEPHONY_DEBUG_NETWORK_PROFILE_4G;
    public static final int DEFAULT_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL = 2;
    public static final String[] INT_KEYS = {
            KEY_CORNER_GESTURE_LEFT_ACTION,
            KEY_CORNER_GESTURE_RIGHT_ACTION,
            KEY_CORNER_GESTURE_LEFT_LONG_ACTION,
            KEY_CORNER_GESTURE_RIGHT_LONG_ACTION,
            KEY_CORNER_GESTURE_LEFT_FAR_ACTION,
            KEY_CORNER_GESTURE_RIGHT_FAR_ACTION,
            KEY_CORNER_GESTURE_DISTANCE_DP,
            KEY_CORNER_GESTURE_LONG_DISTANCE_DP,
            KEY_CORNER_GESTURE_FAR_DISTANCE_DP,
            KEY_SIDE_GESTURE_ACTION,
            KEY_SIDE_GESTURE_UP_ACTION,
            KEY_SIDE_GESTURE_DOWN_ACTION,
            KEY_SIDE_GESTURE_LEFT_ACTION,
            KEY_SIDE_GESTURE_LEFT_UP_ACTION,
            KEY_SIDE_GESTURE_LEFT_DOWN_ACTION,
            KEY_SIDE_GESTURE_RIGHT_ACTION,
            KEY_SIDE_GESTURE_RIGHT_UP_ACTION,
            KEY_SIDE_GESTURE_RIGHT_DOWN_ACTION,
            KEY_SIDE_GESTURE_LEFT_LONG_ACTION,
            KEY_SIDE_GESTURE_LEFT_UP_LONG_ACTION,
            KEY_SIDE_GESTURE_LEFT_DOWN_LONG_ACTION,
            KEY_SIDE_GESTURE_RIGHT_LONG_ACTION,
            KEY_SIDE_GESTURE_RIGHT_UP_LONG_ACTION,
            KEY_SIDE_GESTURE_RIGHT_DOWN_LONG_ACTION,
            KEY_SIDE_GESTURE_LEFT_FAR_ACTION,
            KEY_SIDE_GESTURE_LEFT_UP_FAR_ACTION,
            KEY_SIDE_GESTURE_LEFT_DOWN_FAR_ACTION,
            KEY_SIDE_GESTURE_RIGHT_FAR_ACTION,
            KEY_SIDE_GESTURE_RIGHT_UP_FAR_ACTION,
            KEY_SIDE_GESTURE_RIGHT_DOWN_FAR_ACTION,
            KEY_ONE_HANDED_MODE_ACTION,
            KEY_ASSISTANT_BACKGROUND_FOREGROUND_MODE,
            KEY_ASSISTANT_GESTURE_SCENES,
            KEY_ASSISTANT_GESTURE_SIDE,
            KEY_SIDE_BACK_ANIMATION_STYLE,
            KEY_SIDE_BACK_ARROW_LENGTH_DP,
            KEY_SIDE_BACK_ARROW_STROKE_DP,
            KEY_SIDE_BACK_ARROW_OPENING_ANGLE,
            KEY_SIDE_BACK_ARROW_EDGE_OFFSET_DP,
            KEY_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP,
            KEY_SIDE_BACK_ARROW_ANIMATION_DURATION_MS,
            KEY_SIDE_BACK_ARROW_SHORT_COLOR,
            KEY_SIDE_BACK_ARROW_LONG_COLOR,
            KEY_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR,
            KEY_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR,
            KEY_CONTROL_CENTER_MASK_LIGHT_COLOR,
            KEY_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT,
            KEY_CONTROL_CENTER_MASK_DARK_COLOR,
            KEY_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT,
            KEY_CONTROL_CENTER_TILE_BG_LIGHT_COLOR,
            KEY_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT,
            KEY_CONTROL_CENTER_TILE_BG_DARK_COLOR,
            KEY_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT,
            KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR,
            KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT,
            KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR,
            KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT,
            KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR,
            KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR,
            KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR,
            KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR,
            KEY_ASSISTANT_GESTURE_ZONE_RADIUS_DP,
            KEY_ASSISTANT_GESTURE_ZONE_CORE_PERCENT,
            KEY_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT,
            KEY_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT,
            KEY_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP,
            KEY_ASSISTANT_GESTURE_ZONE_FADE_IN_MS,
            KEY_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS,
            KEY_ASSISTANT_GESTURE_ZONE_SHORT_COLOR,
            KEY_ASSISTANT_GESTURE_ZONE_LONG_COLOR,
            KEY_ASSISTANT_GESTURE_ZONE_FAR_COLOR,
            KEY_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR,
            KEY_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR,
            KEY_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR,
            KEY_ASSISTANT_GESTURE_DISTANCE_DP,
            KEY_ASSISTANT_GESTURE_UP_ANGLE,
            KEY_ASSISTANT_GESTURE_DOWN_ANGLE,
            KEY_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
            KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
            KEY_ASSISTANT_GESTURE_FAR_DISTANCE_DP,
            KEY_ASSISTANT_GESTURE_TRIGGER_MODE,
            KEY_WORKSPACE_TOOLBAR_HEIGHT_DP,
            KEY_WORKSPACE_TOOLBAR_POSITION_DP,
            KEY_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP,
            KEY_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP,
            KEY_WORKSPACE_SIDEBAR_WIDTH_PERCENT,
            CircleBatteryAnimationConfig.NORMAL,
            CircleBatteryAnimationConfig.CHARGING,
            CircleBatteryAnimationConfig.PALETTE,
            CircleBatteryAnimationConfig.COLOR_START,
            CircleBatteryAnimationConfig.COLOR_END,
            CircleBatteryAnimationConfig.SPEED,
            CircleBatteryAnimationConfig.STRENGTH,
            CircleBatteryAnimationConfig.VERSION,

            STATUS_BAR_TINT_KEYS[0], STATUS_BAR_TINT_KEYS[1], STATUS_BAR_TINT_KEYS[2],
            STATUS_BAR_TINT_KEYS[3], STATUS_BAR_TINT_KEYS[4],
            KEY_POSITION_OFFSET_STORAGE_VERSION,
            KEY_WIFI_ICON_STYLE,
            KEY_WIFI_BAND_CORNER_PERCENT,
            KEY_WIFI_TIP_CORNER_PERCENT,
            KEY_WIFI_BAND_GAP_PERCENT,
            KEY_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT,
            KEY_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR,
            KEY_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR,
            KEY_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR,
            KEY_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR,
            KEY_CAMERA_CIRCLE_BATTERY_LOW_COLOR,
            KEY_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT,
            KEY_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT,
            KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP,
            KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP,
            KEY_STATUS_BAR_ICON_SCALE_PERCENT,
            KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT,
            KEY_BATTERY_INNER_TEXT_SCALE_PERCENT,
            KEY_BATTERY_CHARGING_POWER_FONT_WEIGHT,
            KEY_BATTERY_CHARGING_POWER_TEXT_SIZE_SP,
            KEY_BATTERY_ICON_Y_OFFSET_DP,
            KEY_BATTERY_BOLT_Y_OFFSET_DP,
            KEY_SIGNAL_SINGLE_Y_OFFSET_DP,
            KEY_SIGNAL_BADGE_Y_OFFSET_DP,
            KEY_SIGNAL_DUAL_Y_OFFSET_DP,
            KEY_SIGNAL_BAR1_HEIGHT_PERCENT,
            KEY_SIGNAL_BAR2_HEIGHT_PERCENT,
            KEY_SIGNAL_BAR3_HEIGHT_PERCENT,
            KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT,
            KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT,
            KEY_WIFI_Y_OFFSET_DP,
            KEY_CLOCK_RIGHT_PADDING_OFFSET_DP,
            KEY_CONNECTION_RATE_SHOW_THRESHOLD_KB,
            KEY_CONNECTION_RATE_HIDE_THRESHOLD_KB,
            KEY_CONNECTION_RATE_SHOW_SAMPLE_COUNT,
            KEY_CONNECTION_RATE_HIDE_SAMPLE_COUNT,
            KEY_CLOCK_FONT_WEIGHT,
            KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT,
            KEY_MBACK_LONG_TOUCH_ACTION,
            KEY_WINDOWMODE_SIDE_GESTURE_ACTION,
            KEY_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS,
            KEY_WINDOWMODE_TWO_RING_OUTER_APP_COUNT,
            KEY_WINDOWMODE_TWO_RING_INNER_APP_COUNT,
            KEY_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT,
            KEY_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT,
            KEY_WINDOWMODE_RECENT_INNER_RING_APP_COUNT,
            KEY_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT,
            KEY_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT,
            KEY_NOTIFICATION_APP_ICON_SIZE_DP,
            KEY_NOTIFICATION_APP_ICON_PADDING_DP,
            KEY_ANIP_SOURCE_TYPE,
            KEY_ANIP_ICON_COLOR_MODE,
            KEY_NOTIFICATION_CARD_CORNER_RADIUS_DP,
            KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP,
            KEY_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE,
            KEY_MBACK_INSET_SIZE,
            KEY_MBACK_NAV_BAR_HEIGHT,
            KEY_MBACK_PILL_LENGTH,
            KEY_MBACK_PILL_THICKNESS,
            KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT,
            KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT,
            KEY_LAUNCHER_STACK_MAX_LAYERS,
            KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT,
            KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT,
            KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT,
            KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT,
            KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX,
            KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS,
            KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS,
            KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS,
            KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS,
            KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS,
            KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT,
            KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT,
            KEY_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT,
            KEY_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT,
            KEY_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP,
            KEY_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS,
            KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT,
            KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT,
            KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT,
            KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS,
            KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS,
            KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS,
            KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT,
            KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT,
            KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY,
            KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP,
            KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP,
            KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP,
            KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT,
            KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT,
            KEY_IME_CONTROL_BAR_ICON_SCALE_PERCENT,
            KEY_IME_CONTROL_BAR_ICON_ALPHA_PERCENT,
            KEY_IME_CONTROL_BAR_Y_OFFSET_DP,
            KEY_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE,
            KEY_TELEPHONY_DEBUG_SIM_COUNT,
            KEY_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT,
            KEY_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE,
            KEY_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL,
            KEY_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE,
            KEY_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL,
            KEY_SIDE_GESTURE_MODE,
            KEY_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP,
            SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[0][0],
            SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[0][1],
            SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[1][0],
            SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[1][1],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[0][0],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[0][1],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[0][2],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[0][3],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[1][0],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[1][1],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[1][2],
            SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[1][3],
            SIDE_GESTURE_FAN_ACTION_KEYS[0][0], SIDE_GESTURE_FAN_ACTION_KEYS[0][1],
            SIDE_GESTURE_FAN_ACTION_KEYS[0][2], SIDE_GESTURE_FAN_ACTION_KEYS[0][3],
            SIDE_GESTURE_FAN_ACTION_KEYS[0][4], SIDE_GESTURE_FAN_ACTION_KEYS[0][5],
            SIDE_GESTURE_FAN_ACTION_KEYS[1][0], SIDE_GESTURE_FAN_ACTION_KEYS[1][1],
            SIDE_GESTURE_FAN_ACTION_KEYS[1][2], SIDE_GESTURE_FAN_ACTION_KEYS[1][3],
            SIDE_GESTURE_FAN_ACTION_KEYS[1][4], SIDE_GESTURE_FAN_ACTION_KEYS[1][5],
            SIDE_GESTURE_FAN_ACTION_KEYS[1][6], SIDE_GESTURE_FAN_ACTION_KEYS[1][7],
            SIDE_GESTURE_FAN_ACTION_KEYS[1][8], SIDE_GESTURE_FAN_ACTION_KEYS[1][9],
            SIDE_GESTURE_FAN_ACTION_KEYS[2][0], SIDE_GESTURE_FAN_ACTION_KEYS[2][1],
            SIDE_GESTURE_FAN_ACTION_KEYS[2][2], SIDE_GESTURE_FAN_ACTION_KEYS[2][3],
            NotificationArchive.PREF_APP_FILTER_MODE,
            NotificationArchive.PREF_KEYWORD_MODE,
            NotificationArchive.PREF_KEYWORD_FILTER_MODE,
            NotificationArchive.PREF_CHANNEL_FILTER_MODE,
            NotificationArchive.PREF_RETENTION_DAYS
    };

    public static final String[] BOOLEAN_KEYS = StatusBarIconVisibility.appendPreferenceKeys(new String[]{
            KEY_SHARE_TARGETS_ENABLED,
            KEY_SHARE_READ_MANIFEST_ENTRIES,
            KEY_OPEN_WITH_TARGETS_ENABLED,
            KEY_OPEN_WITH_READ_MANIFEST_ENTRIES,
            KEY_ASSISTANT_BACKGROUND_CUSTOM,
            KEY_ASSISTANT_BACKGROUND_BLUR,
            KEY_ASSISTANT_GESTURE_ENABLED,
            KEY_LAUNCHER_SIDE_GESTURE_ENABLED,
            KEY_ASSISTANT_GESTURE_PREVIEW_ENABLED,
            KEY_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED,
            KEY_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED,
            KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
            KEY_ASSISTANT_GESTURE_FAR_ENABLED,
            KEY_ONE_HANDED_MODE_ENABLED,
            KEY_WORKSPACE_LINK_ENABLED,
            KEY_WORKSPACE_TILE_ENABLED,
            KEY_WELT_WINDOW_LINK_ENABLED,
            KEY_WORKSPACE_DEFAULT_SIDEBAR_ENABLED,
            KEY_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED,
            KEY_WORKSPACE_FLOW_LOGGING_ENABLED,
            CircleBatteryAnimationConfig.ENABLED,
            CircleBatteryAnimationConfig.CHARGING_ONLY,
            CircleBatteryAnimationConfig.EVENTS,
            CircleBatteryAnimationConfig.SMOOTH,
            CircleBatteryAnimationConfig.LEGACY_RAINBOW,

            KEY_ENABLED,
            KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED,
            KEY_STATUS_BAR_TINT_ENABLED,
            KEY_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED,
            KEY_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED,
            KEY_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED,
            KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
            KEY_HIDE_IDLE_CAMERA_CUTOUT,
            KEY_CONTROL_CENTER_MASK_ENABLED,
            KEY_CONTROL_CENTER_TILE_BG_ENABLED,
            KEY_CONTROL_CENTER_TILE_ACTIVE_ENABLED,
            KEY_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR,
            KEY_CONTROL_CENTER_SLIDER_BG_ENABLED,
            KEY_BATTERY_CODE_DRAW_ENABLED,
            KEY_BATTERY_CHARGING_POWER_ENABLED,
            KEY_BATTERY_POWER_ALWAYS_ENABLED,
            KEY_CAMERA_CIRCLE_BATTERY_ENABLED,
            KEY_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED,
            KEY_CAMERA_CIRCLE_BATTERY_TINT_ENABLED,
            KEY_SIGNAL_CODE_DRAW_ENABLED,
            KEY_SIGNAL_MOBILE_TYPE_BADGE_ENABLED,
            KEY_WIFI_CODE_DRAW_ENABLED,
            KEY_SIGNAL_WIFI_SWAP_ENABLED,
            KEY_BATTERY_LEVEL_TEXT_ENABLED,
            KEY_BATTERY_HOLLOW_ENABLED,
            KEY_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL,
            KEY_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED,
            KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED,
            KEY_CLOCK_BOLD_ENABLED,
            KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED,
            KEY_CLOCK_DETAIL_POPUP_ENABLED,
            KEY_CLOCK_DETAIL_LUNAR_DATE_ENABLED,
            KEY_CLOCK_DETAIL_ACTION_GRID_ENABLED,
            KEY_MBACK_LONG_TOUCH_URL_ENABLED,
            KEY_WINDOWMODE_SIDE_GESTURE_ENABLED,
            KEY_WINDOWMODE_CUSTOMIZATION_ENABLED,
            KEY_CORNER_GESTURE_SPLIT_ENABLED,
            KEY_CORNER_GESTURE_FAR_ENABLED,
            KEY_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED,
            KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED,
            KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED,
            KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED,
            KEY_CARLINK_EXPAND_APPS_ENABLED,
            KEY_CARLINK_NETEASE_COLD_START_FIX_ENABLED,
            KEY_CARLINK_DAY_NIGHT_ISOLATION_ENABLED,
            KEY_CARLINK_PERIODIC_REDRAW_DISABLED,
            KEY_CARLINK_TOUCH_LOG_FILTER_ENABLED,
            KEY_CARLINK_TASK_LISTENER_CLEANUP_ENABLED,
            KEY_MBACK_NAV_BAR_TRANSPARENT,
            KEY_MBACK_NAVIGATION_ENABLED,
            KEY_NOTIFICATION_APP_ICON_ENABLED,
            KEY_NOTIFICATION_RULES_ENABLED,
            KEY_ANIP_ICON_ENABLED,
            KEY_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED,
            KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED,
            KEY_LAUNCHER_IOS_STACK_RECENTS_ENABLED,
            KEY_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED,
            KEY_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED,
            KEY_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED,
            KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED,
            KEY_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED,
            KEY_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED,
            KEY_LAUNCHER_AICY_ENTRY_ENABLED,
            KEY_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED,
            KEY_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED,
            KEY_MBACK_HIDE_PILL,
            KEY_MBACK_PILL_INTERACTION_SYNC_ENABLED,
            KEY_IME_TOOLBAR_ENABLED,
            KEY_IME_REPLACE_ORIGINAL_CONTROL_BAR,
            KEY_IME_CONTROL_BAR_EXPANSION_ENABLED,
            KEY_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED,
            KEY_TELEPHONY_DEBUG_ENABLED,
            KEY_WIFI_PERF_LOGGING_ENABLED,
            KEY_WIFI_SHARE_PASSWORD_ENABLED,
            KEY_ONEMIND_PERF_DISABLE_ENABLED,
            KEY_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED,
            KEY_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED,
            KEY_PACKAGE_INSTALLER_DETAILS_ENABLED,
            KEY_ONEMIND_LOGCAT_ENABLED,
            NotificationArchive.PREF_ENABLED,
            NotificationArchive.PREF_APP_FILTER_ENABLED,
            NotificationArchive.PREF_KEYWORD_FILTER_ENABLED,
            NotificationArchive.PREF_CHANNEL_FILTER_ENABLED
    });

    public static final String[] STRING_KEYS = {
            KEY_APP_LANGUAGE,
            com.example.flymestatusbarsizer.feature.notification.NotificationRules.KEY,
            KEY_BATTERY_ICON_LIBRARY,
            KEY_SIGNAL_ICON_LIBRARY,
            KEY_WIFI_ICON_LIBRARY,
            KEY_STATUS_BAR_SILENT_ICON_LIBRARY,
            KEY_STATUS_BAR_VIBRATE_ICON_LIBRARY,
            KEY_STATUS_BAR_ALARM_ICON_LIBRARY,
            KEY_STATUS_BAR_BLUETOOTH_ICON_LIBRARY,
            KEY_STATUS_BAR_BLUETOOTH_ICON_PACKS,
            KEY_ASSISTANT_BACKGROUND_IMAGE,
            KEY_ANIP_BUNDLE_TARGET,
            KEY_SHARE_TARGET_PROFILES,
            KEY_SHARE_TARGET_ORDER,
            KEY_SHARE_HIDDEN_TARGETS,
            KEY_OPEN_WITH_TARGET_PROFILES,
            KEY_OPEN_WITH_TARGET_ORDER,
            KEY_OPEN_WITH_HIDDEN_TARGETS,
            KEY_COLOR_PICKER_PALETTE,
            KEY_ANIP_ICON_MODE,
            KEY_ANIP_REPOSITORY,
            KEY_ANIP_BASE_URL,
            KEY_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT,
            KEY_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT,
            KEY_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT,
            KEY_CLOCK_CUSTOM_FORMAT,
            KEY_CLOCK_EXPRESSION_TOKEN_ORDER,
            KEY_CLOCK_LOCKSCREEN_CARRIER_TEXT,
            KEY_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON,
            KEY_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON,
            KEY_MBACK_LONG_TOUCH_INTENT_URI,
            KEY_WINDOWMODE_SIDE_GESTURE_INTENT_URI,
            KEY_SIDE_GESTURE_TARGET_APP,
            KEY_SIDE_GESTURE_TARGET_ACTIVITY,
            KEY_SIDE_GESTURE_TARGET_INTENT_URI,
            KEY_SIDE_GESTURE_TARGET_SCHEME_URL,
            KEY_SIDE_GESTURE_TARGETS_JSON,
            KEY_TASK_SWITCHER_LOCKED_APPS,
            KEY_LAUNCHER_AICY_ENTRY_TEXT,
            KEY_LAUNCHER_AICY_ENTRY_TARGET,
            KEY_LAUNCHER_FOLDER_BG_COLOR,
            KEY_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR,
            KEY_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR,
            KEY_IME_CONTROL_BAR_BUTTON_SLOTS,
            KEY_IME_CONTROL_BAR_TEXT_SLOTS,
            NotificationArchive.PREF_WHITELIST,
            NotificationArchive.PREF_BLACKLIST,
            NotificationArchive.PREF_KEYWORDS,
            NotificationArchive.PREF_CHANNEL_FILTER_CHANNELS
    };

    public static final String[] SET_KEYS = {
            NotificationArchive.PREF_APP_FILTER_PACKAGES,
            NotificationArchive.PREF_EVENT_TYPES
    };

    public static final String[] LAUNCHER_STACK_PARAMETER_KEYS = {
            KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT,
            KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT,
            KEY_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT,
            KEY_LAUNCHER_STACK_MAX_LAYERS,
            KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT,
            KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT,
            KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT,
            KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT,
            KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX,
            KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS,
            KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS,
            KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS,
            KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS,
            KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS,
            KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT,
            KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT,
            KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT,
            KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT,
            KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT,
            KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS,
            KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS,
            KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS,
            KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT,
            KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT,
            KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY,
            KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP,
            KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP,
            KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP,
            KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT,
            KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT,
            KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT,
    };

    static boolean isLauncherStackParameterKey(String key) {
        if (key == null) {
            return false;
        }
        for (String candidate : LAUNCHER_STACK_PARAMETER_KEYS) {
            if (key.equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    static final String[] POSITION_OFFSET_KEYS = {
            KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP,
            KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP,
            KEY_BATTERY_ICON_Y_OFFSET_DP,
            KEY_BATTERY_BOLT_Y_OFFSET_DP,
            KEY_SIGNAL_SINGLE_Y_OFFSET_DP,
            KEY_SIGNAL_BADGE_Y_OFFSET_DP,
            KEY_SIGNAL_DUAL_Y_OFFSET_DP,
            KEY_WIFI_Y_OFFSET_DP,
            KEY_CLOCK_RIGHT_PADDING_OFFSET_DP,
            KEY_IME_CONTROL_BAR_Y_OFFSET_DP
    };

    private SettingsStore() {
    }

    public static SharedPreferences prefs(Context context) {
        Context appContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        Context deviceContext = appContext.isDeviceProtectedStorage()
                ? appContext
                : appContext.createDeviceProtectedStorageContext();
        if (deviceContext != null) {
            if (appContext != deviceContext) {
                try {
                    deviceContext.moveSharedPreferencesFrom(appContext, PREFS);
                } catch (Throwable ignored) {
                }
            }
            return deviceContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        }
        return appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean readWindowModeCustomizationEnabled(SharedPreferences prefs) {
        if (prefs != null && prefs.contains(KEY_WINDOWMODE_CUSTOMIZATION_ENABLED)) {
            return readBoolean(prefs, KEY_WINDOWMODE_CUSTOMIZATION_ENABLED,
                    DEFAULT_WINDOWMODE_CUSTOMIZATION_ENABLED);
        }
        return readBoolean(prefs, KEY_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED,
                DEFAULT_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED)
                || readBoolean(prefs, KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED,
                DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED)
                || readBoolean(prefs, KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED,
                DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED)
                || readBoolean(prefs, KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED,
                DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED);
    }

    public static boolean readMBackNavigationEnabled(SharedPreferences prefs) {
        if (prefs != null && prefs.contains(KEY_MBACK_NAVIGATION_ENABLED)) {
            return readBoolean(prefs, KEY_MBACK_NAVIGATION_ENABLED,
                    DEFAULT_MBACK_NAVIGATION_ENABLED);
        }
        return readBoolean(prefs, KEY_MBACK_NAV_BAR_TRANSPARENT,
                DEFAULT_MBACK_NAV_BAR_TRANSPARENT)
                || readBoolean(prefs, KEY_MBACK_HIDE_PILL, DEFAULT_MBACK_HIDE_PILL)
                || readInt(prefs, KEY_MBACK_INSET_SIZE, DEFAULT_MBACK_INSET_SIZE)
                != DEFAULT_MBACK_INSET_SIZE
                || readInt(prefs, KEY_MBACK_NAV_BAR_HEIGHT, DEFAULT_MBACK_NAV_BAR_HEIGHT)
                != DEFAULT_MBACK_NAV_BAR_HEIGHT
                || readInt(prefs, KEY_MBACK_PILL_LENGTH, DEFAULT_MBACK_PILL_LENGTH)
                != DEFAULT_MBACK_PILL_LENGTH
                || readInt(prefs, KEY_MBACK_PILL_THICKNESS, DEFAULT_MBACK_PILL_THICKNESS)
                != DEFAULT_MBACK_PILL_THICKNESS
                || readBoolean(prefs, KEY_MBACK_PILL_INTERACTION_SYNC_ENABLED,
                DEFAULT_MBACK_PILL_INTERACTION_SYNC_ENABLED);
    }

    public static void prepareRemoteSync(Context context) {
        SharedPreferences prefs = prefs(context);
        if (readString(prefs, KEY_BATTERY_ICON_LIBRARY, "").isEmpty()) {
            prefs.edit().putString(KEY_BATTERY_ICON_LIBRARY,
                    BatteryIconLibrary.load(prefs).encode()).apply();
        }
        if (!prefs.getBoolean(KEY_IME_VERIFICATION_CODE_SLOT_MIGRATED, false)) {
            String buttonSlots = readString(prefs, KEY_IME_CONTROL_BAR_BUTTON_SLOTS,
                    DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS);
            String textSlots = readString(prefs, KEY_IME_CONTROL_BAR_TEXT_SLOTS,
                    DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS);
            prefs.edit()
                    .putString(KEY_IME_CONTROL_BAR_BUTTON_SLOTS,
                            ImeToolbarSpec.removeLegacyVerificationCodeSlots(buttonSlots))
                    .putString(KEY_IME_CONTROL_BAR_TEXT_SLOTS,
                            ImeToolbarSpec.removeLegacyVerificationCodeSlots(textSlots))
                    .putBoolean(KEY_IME_VERIFICATION_CODE_SLOT_MIGRATED, true)
                    .apply();
        }
        if (prefs.contains(KEY_WINDOWMODE_SIDE_GESTURE_ACTION)
                || prefs.contains(KEY_WINDOWMODE_SIDE_GESTURE_INTENT_URI)) {
            prefs.edit().remove(KEY_WINDOWMODE_SIDE_GESTURE_ACTION)
                    .remove(KEY_WINDOWMODE_SIDE_GESTURE_INTENT_URI).apply();
        }
        SharedPreferences.Editor featureEditor = prefs.edit();
        boolean featureChanged = false;
        if (!prefs.contains(KEY_WINDOWMODE_CUSTOMIZATION_ENABLED)) {
            featureEditor.putBoolean(KEY_WINDOWMODE_CUSTOMIZATION_ENABLED,
                    readWindowModeCustomizationEnabled(prefs));
            featureChanged = true;
        }
        if (!prefs.contains(KEY_MBACK_NAVIGATION_ENABLED)) {
            featureEditor.putBoolean(KEY_MBACK_NAVIGATION_ENABLED,
                    readMBackNavigationEnabled(prefs));
            featureChanged = true;
        }
        if (prefs.contains(KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED)) {
            for (String key : new String[]{
                    KEY_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED,
                    KEY_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED,
                    KEY_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED
            }) {
                if (!prefs.contains(key)) {
                    featureEditor.putBoolean(key, readRingerVectorIconEnabled(prefs, key));
                    featureChanged = true;
                }
            }
        }
        if (featureChanged) {
            featureEditor.apply();
        }
        CircleBatteryAnimationConfig.migrate(prefs);
        migratePositionOffsetStorageIfNeeded(context);
        RemoteSettingsSync.prepare(context);
    }

    public static void notifyChanged(Context context) {
        RemoteSettingsSync.syncFromLocal(context);
    }

    public static boolean readRingerVectorIconEnabled(SharedPreferences prefs, String key) {
        if (prefs != null && prefs.contains(key)) {
            return readBoolean(prefs, key, defaultBoolean(key));
        }
        return readBoolean(prefs, KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED,
                DEFAULT_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED);
    }

    public static boolean readBoolean(SharedPreferences prefs, String key, boolean defaultValue) {
        Object raw = getRawValue(prefs, key);
        if (raw == null) {
            return defaultValue;
        }
        if (raw instanceof Boolean) {
            return (Boolean) raw;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue() != 0;
        }
        if (raw instanceof String) {
            String text = ((String) raw).trim();
            if ("1".equals(text) || "true".equalsIgnoreCase(text)) {
                return true;
            }
            if ("0".equals(text) || "false".equalsIgnoreCase(text)) {
                return false;
            }
        }
        return defaultValue;
    }

    public static int readInt(SharedPreferences prefs, String key, int defaultValue) {
        return readIntValue(getRawValue(prefs, key), defaultValue);
    }

    private static int readIntValue(Object raw, int defaultValue) {
        if (raw == null) {
            return defaultValue;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        if (raw instanceof String) {
            try {
                return Integer.parseInt(((String) raw).trim());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    public static String readString(SharedPreferences prefs, String key, String defaultValue) {
        Object raw = getRawValue(prefs, key);
        if (raw == null) {
            return defaultValue;
        }
        return String.valueOf(raw);
    }

    public static String readAppLanguage(SharedPreferences prefs) {
        String value = readString(prefs, KEY_APP_LANGUAGE, DEFAULT_APP_LANGUAGE);
        if (APP_LANGUAGE_ZH_CN.equals(value) || "zh".equalsIgnoreCase(value)) {
            return APP_LANGUAGE_ZH_CN;
        }
        if (APP_LANGUAGE_EN.equals(value) || "en-US".equalsIgnoreCase(value)) {
            return APP_LANGUAGE_EN;
        }
        return APP_LANGUAGE_SYSTEM;
    }

    static boolean hasExplicitBooleanTrue(SharedPreferences prefs, String key) {
        Object raw = getRawValue(prefs, key);
        if (raw == null) {
            return false;
        }
        if (raw instanceof Boolean) {
            return (Boolean) raw;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue() != 0;
        }
        if (raw instanceof String) {
            String text = ((String) raw).trim();
            return "1".equals(text) || "true".equalsIgnoreCase(text);
        }
        return false;
    }

    private static Object getRawValue(SharedPreferences prefs, String key) {
        if (prefs == null || key == null) {
            return null;
        }
        Map<String, ?> all = prefs.getAll();
        return all != null ? all.get(key) : null;
    }

    public static int defaultInt(String key) {
        if (CircleBatteryAnimationConfig.isKey(key)) return CircleBatteryAnimationConfig.defaultInt(key);
        if (KEY_SIDE_GESTURE_MODE.equals(key)) return SIDE_GESTURE_MODE_DIRECTION;
        if (KEY_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP.equals(key))
            return DEFAULT_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP;
        for (String[] band : SIDE_GESTURE_FAN_ACTION_KEYS) {
            for (String actionKey : band) if (actionKey.equals(key)) return SIDE_GESTURE_ACTION_NONE;
        }
        for (int side = 0; side < 2; side++) {
            String[] shortKeys = SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[side];
            if (shortKeys[0].equals(key)) return DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_1;
            if (shortKeys[1].equals(key)) return DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_2;
            String[] longKeys = SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[side];
            if (longKeys[0].equals(key)) return DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_1;
            if (longKeys[1].equals(key)) return DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_2;
            if (longKeys[2].equals(key)) return DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_3;
            if (longKeys[3].equals(key)) return DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_4;
        }
        switch (key) {
            case KEY_CORNER_GESTURE_LEFT_ACTION:
            case KEY_CORNER_GESTURE_RIGHT_ACTION: return SIDE_GESTURE_ACTION_NONE;
            case KEY_CORNER_GESTURE_LEFT_LONG_ACTION:
            case KEY_CORNER_GESTURE_RIGHT_LONG_ACTION:
            case KEY_CORNER_GESTURE_LEFT_FAR_ACTION:
            case KEY_CORNER_GESTURE_RIGHT_FAR_ACTION: return SIDE_GESTURE_INHERIT_LONG;
            case KEY_CORNER_GESTURE_DISTANCE_DP: return DEFAULT_CORNER_GESTURE_DISTANCE_DP;
            case KEY_CORNER_GESTURE_LONG_DISTANCE_DP: return DEFAULT_CORNER_GESTURE_LONG_DISTANCE_DP;
            case KEY_CORNER_GESTURE_FAR_DISTANCE_DP: return DEFAULT_CORNER_GESTURE_FAR_DISTANCE_DP;
            case KEY_ANIP_SOURCE_TYPE: return DEFAULT_ANIP_SOURCE_TYPE;
            case KEY_ANIP_ICON_COLOR_MODE: return DEFAULT_ANIP_ICON_COLOR_MODE;
            case KEY_ASSISTANT_BACKGROUND_FOREGROUND_MODE: return ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR;
            case KEY_SIDE_GESTURE_ACTION: return DEFAULT_SIDE_GESTURE_ACTION;
            case KEY_SIDE_GESTURE_UP_ACTION:
            case KEY_SIDE_GESTURE_DOWN_ACTION: return DEFAULT_SIDE_GESTURE_ACTION;
            case KEY_SIDE_GESTURE_LEFT_ACTION:
            case KEY_SIDE_GESTURE_LEFT_UP_ACTION:
            case KEY_SIDE_GESTURE_LEFT_DOWN_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_UP_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_DOWN_ACTION:
                return DEFAULT_SIDE_GESTURE_ACTION;
            case KEY_SIDE_GESTURE_LEFT_LONG_ACTION:
            case KEY_SIDE_GESTURE_LEFT_UP_LONG_ACTION:
            case KEY_SIDE_GESTURE_LEFT_DOWN_LONG_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_LONG_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_UP_LONG_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_DOWN_LONG_ACTION:
                return DEFAULT_SIDE_GESTURE_ACTION;
            case KEY_ONE_HANDED_MODE_ACTION: return DEFAULT_ONE_HANDED_MODE_ACTION;
            case KEY_ASSISTANT_GESTURE_SCENES: return DEFAULT_ASSISTANT_GESTURE_SCENES;
            case KEY_ASSISTANT_GESTURE_SIDE: return DEFAULT_ASSISTANT_GESTURE_SIDE;
            case KEY_SIDE_BACK_ANIMATION_STYLE: return DEFAULT_SIDE_BACK_ANIMATION_STYLE;
            case KEY_SIDE_BACK_ARROW_LENGTH_DP: return DEFAULT_SIDE_BACK_ARROW_LENGTH_DP;
            case KEY_SIDE_BACK_ARROW_STROKE_DP: return DEFAULT_SIDE_BACK_ARROW_STROKE_DP;
            case KEY_SIDE_BACK_ARROW_OPENING_ANGLE: return DEFAULT_SIDE_BACK_ARROW_OPENING_ANGLE;
            case KEY_SIDE_BACK_ARROW_EDGE_OFFSET_DP: return DEFAULT_SIDE_BACK_ARROW_EDGE_OFFSET_DP;
            case KEY_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP:
                return DEFAULT_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP;
            case KEY_SIDE_BACK_ARROW_ANIMATION_DURATION_MS:
                return DEFAULT_SIDE_BACK_ARROW_ANIMATION_DURATION_MS;
            case KEY_SIDE_BACK_ARROW_SHORT_COLOR: return DEFAULT_SIDE_BACK_ARROW_SHORT_COLOR;
            case KEY_SIDE_BACK_ARROW_LONG_COLOR: return DEFAULT_SIDE_BACK_ARROW_LONG_COLOR;
            case KEY_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR:
                return DEFAULT_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR;
            case KEY_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR:
                return DEFAULT_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR;
            case KEY_CONTROL_CENTER_MASK_LIGHT_COLOR:
                return DEFAULT_CONTROL_CENTER_MASK_LIGHT_COLOR;
            case KEY_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT:
                return DEFAULT_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT;
            case KEY_CONTROL_CENTER_MASK_DARK_COLOR:
                return DEFAULT_CONTROL_CENTER_MASK_DARK_COLOR;
            case KEY_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT:
                return DEFAULT_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT;
            case KEY_CONTROL_CENTER_TILE_BG_LIGHT_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_COLOR;
            case KEY_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT:
                return DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT;
            case KEY_CONTROL_CENTER_TILE_BG_DARK_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_BG_DARK_COLOR;
            case KEY_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT:
                return DEFAULT_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR;
            case KEY_ASSISTANT_GESTURE_DISTANCE_DP: return DEFAULT_ASSISTANT_GESTURE_DISTANCE_DP;
            case KEY_ASSISTANT_GESTURE_ZONE_RADIUS_DP:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_RADIUS_DP;
            case KEY_ASSISTANT_GESTURE_ZONE_CORE_PERCENT:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_CORE_PERCENT;
            case KEY_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT;
            case KEY_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT;
            case KEY_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP;
            case KEY_ASSISTANT_GESTURE_ZONE_FADE_IN_MS:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_IN_MS;
            case KEY_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS;
            case KEY_ASSISTANT_GESTURE_ZONE_SHORT_COLOR:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_COLOR;
            case KEY_ASSISTANT_GESTURE_ZONE_LONG_COLOR:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_COLOR;
            case KEY_ASSISTANT_GESTURE_ZONE_FAR_COLOR:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_COLOR;
            case KEY_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR;
            case KEY_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR;
            case KEY_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR;
            case KEY_ASSISTANT_GESTURE_UP_ANGLE: return DEFAULT_ASSISTANT_GESTURE_UP_ANGLE;
            case KEY_ASSISTANT_GESTURE_DOWN_ANGLE: return DEFAULT_ASSISTANT_GESTURE_DOWN_ANGLE;
            case KEY_ASSISTANT_GESTURE_MIN_VERTICAL_DP:
                return DEFAULT_ASSISTANT_GESTURE_MIN_VERTICAL_DP;
            case KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP: return DEFAULT_ASSISTANT_GESTURE_LONG_DISTANCE_DP;
            case KEY_ASSISTANT_GESTURE_FAR_DISTANCE_DP: return DEFAULT_ASSISTANT_GESTURE_FAR_DISTANCE_DP;
            case KEY_SIDE_GESTURE_LEFT_FAR_ACTION:
            case KEY_SIDE_GESTURE_LEFT_UP_FAR_ACTION:
            case KEY_SIDE_GESTURE_LEFT_DOWN_FAR_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_FAR_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_UP_FAR_ACTION:
            case KEY_SIDE_GESTURE_RIGHT_DOWN_FAR_ACTION:
                return SIDE_GESTURE_INHERIT_LONG;
            case KEY_ASSISTANT_GESTURE_TRIGGER_MODE: return DEFAULT_ASSISTANT_GESTURE_TRIGGER_MODE;
            case KEY_WORKSPACE_TOOLBAR_HEIGHT_DP: return DEFAULT_WORKSPACE_TOOLBAR_HEIGHT_DP;
            case KEY_WORKSPACE_TOOLBAR_POSITION_DP: return DEFAULT_WORKSPACE_TOOLBAR_POSITION_DP;
            case KEY_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP:
                return DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP;
            case KEY_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP:
                return DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP;
            case KEY_WORKSPACE_SIDEBAR_WIDTH_PERCENT:
                return DEFAULT_WORKSPACE_SIDEBAR_WIDTH_PERCENT;
            case KEY_POSITION_OFFSET_STORAGE_VERSION:
                return POSITION_OFFSET_STORAGE_VERSION_CAMERA_HUNDREDTH_DP;
            case KEY_WIFI_BAND_CORNER_PERCENT: return DEFAULT_WIFI_BAND_CORNER_PERCENT;
            case KEY_WIFI_TIP_CORNER_PERCENT: return DEFAULT_WIFI_TIP_CORNER_PERCENT;
            case KEY_WIFI_BAND_GAP_PERCENT: return DEFAULT_WIFI_BAND_GAP_PERCENT;
            case KEY_WIFI_ICON_STYLE:
                return DEFAULT_WIFI_ICON_STYLE;
            case KEY_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT;
            case KEY_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR;
            case KEY_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR;
            case KEY_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR;
            case KEY_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR;
            case KEY_CAMERA_CIRCLE_BATTERY_LOW_COLOR:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_LOW_COLOR;
            case KEY_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT;
            case KEY_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT;
            case KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP;
            case KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP;
            case KEY_STATUS_BAR_ICON_SCALE_PERCENT:
                return DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT;
            case KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT:
                return DEFAULT_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT;
            case KEY_BATTERY_CHARGING_POWER_FONT_WEIGHT:
                return DEFAULT_BATTERY_CHARGING_POWER_FONT_WEIGHT;
            case KEY_BATTERY_CHARGING_POWER_TEXT_SIZE_SP:
                return DEFAULT_BATTERY_CHARGING_POWER_TEXT_SIZE_SP;
            case KEY_BATTERY_INNER_TEXT_SCALE_PERCENT:
                return DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT;
            case KEY_BATTERY_ICON_Y_OFFSET_DP:
                return DEFAULT_BATTERY_ICON_Y_OFFSET_DP;
            case KEY_BATTERY_BOLT_Y_OFFSET_DP:
                return DEFAULT_BATTERY_BOLT_Y_OFFSET_DP;
            case KEY_SIGNAL_SINGLE_Y_OFFSET_DP:
                return DEFAULT_SIGNAL_SINGLE_Y_OFFSET_DP;
            case KEY_SIGNAL_BADGE_Y_OFFSET_DP:
                return DEFAULT_SIGNAL_BADGE_Y_OFFSET_DP;
            case KEY_SIGNAL_DUAL_Y_OFFSET_DP:
                return DEFAULT_SIGNAL_DUAL_Y_OFFSET_DP;
            case KEY_SIGNAL_BAR1_HEIGHT_PERCENT: return DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT;
            case KEY_SIGNAL_BAR2_HEIGHT_PERCENT: return DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT;
            case KEY_SIGNAL_BAR3_HEIGHT_PERCENT: return DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT;
            case KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT: return DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT;
            case KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT: return DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT;
            case KEY_WIFI_Y_OFFSET_DP:
                return DEFAULT_WIFI_Y_OFFSET_DP;
            case KEY_CLOCK_RIGHT_PADDING_OFFSET_DP:
                return DEFAULT_CLOCK_RIGHT_PADDING_OFFSET_DP;
            case KEY_CONNECTION_RATE_SHOW_THRESHOLD_KB:
                return DEFAULT_CONNECTION_RATE_SHOW_THRESHOLD_KB;
            case KEY_CONNECTION_RATE_HIDE_THRESHOLD_KB:
                return DEFAULT_CONNECTION_RATE_HIDE_THRESHOLD_KB;
            case KEY_CONNECTION_RATE_SHOW_SAMPLE_COUNT:
                return DEFAULT_CONNECTION_RATE_SHOW_SAMPLE_COUNT;
            case KEY_CONNECTION_RATE_HIDE_SAMPLE_COUNT:
                return DEFAULT_CONNECTION_RATE_HIDE_SAMPLE_COUNT;
            case KEY_CLOCK_FONT_WEIGHT:
                return DEFAULT_CLOCK_FONT_WEIGHT;
            case KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT:
                return DEFAULT_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT;
            case KEY_MBACK_LONG_TOUCH_ACTION:
                return DEFAULT_MBACK_LONG_TOUCH_ACTION;
            case KEY_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS:
                return DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS;
            case KEY_WINDOWMODE_TWO_RING_OUTER_APP_COUNT:
                return DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT;
            case KEY_WINDOWMODE_TWO_RING_INNER_APP_COUNT:
                return DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT;
            case KEY_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT:
                return DEFAULT_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT;
            case KEY_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT:
                return DEFAULT_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT;
            case KEY_WINDOWMODE_RECENT_INNER_RING_APP_COUNT:
                return DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT;
            case KEY_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT:
                return DEFAULT_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT;
            case KEY_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT:
                return DEFAULT_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT;
            case KEY_NOTIFICATION_APP_ICON_SIZE_DP:
                return DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP;
            case KEY_NOTIFICATION_APP_ICON_PADDING_DP:
                return DEFAULT_NOTIFICATION_APP_ICON_PADDING_DP;
            case KEY_NOTIFICATION_CARD_CORNER_RADIUS_DP:
                return DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_DP;
            case KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP:
                return DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP;
            case KEY_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE:
                return DEFAULT_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE;
            case KEY_MBACK_INSET_SIZE:
                return DEFAULT_MBACK_INSET_SIZE;
            case KEY_MBACK_NAV_BAR_HEIGHT:
                return DEFAULT_MBACK_NAV_BAR_HEIGHT;
            case KEY_MBACK_PILL_LENGTH:
                return DEFAULT_MBACK_PILL_LENGTH;
            case KEY_MBACK_PILL_THICKNESS:
                return DEFAULT_MBACK_PILL_THICKNESS;
            case KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT;
            case KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_LEFT_MOVE_PERCENT;
            case KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT:
                return DEFAULT_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT;
            case KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_MIN_SCALE_PERCENT;
            case KEY_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT:
                return DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT;
            case KEY_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT:
                return DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT;
            case KEY_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT:
                return DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT;
            case KEY_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT:
                return DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT;
            case KEY_LAUNCHER_STACK_MAX_LAYERS:
                return DEFAULT_LAUNCHER_STACK_MAX_LAYERS;
            case KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT:
                return DEFAULT_LAUNCHER_STACK_ENTRY_LIFT_PERCENT;
            case KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT:
                return DEFAULT_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT;
            case KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT:
                return DEFAULT_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT;
            case KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT:
                return DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT;
            case KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX:
                return DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX;
            case KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS:
                return DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS;
            case KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS:
                return DEFAULT_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS;
            case KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS:
                return DEFAULT_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS;
            case KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS:
                return DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS;
            case KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS:
                return DEFAULT_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS;
            case KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT:
                return DEFAULT_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT;
            case KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT:
                return DEFAULT_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT;
            case KEY_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT;
            case KEY_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT:
                return DEFAULT_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT;
            case KEY_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP:
                return DEFAULT_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP;
            case KEY_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS:
                return DEFAULT_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS;
            case KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT:
                return DEFAULT_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT;
            case KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT:
                return DEFAULT_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT;
            case KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT:
                return DEFAULT_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT;
            case KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS:
                return DEFAULT_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS;
            case KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS:
                return DEFAULT_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS;
            case KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS:
                return DEFAULT_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS;
            case KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT:
                return DEFAULT_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT;
            case KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT;
            case KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY:
                return DEFAULT_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY;
            case KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP:
                return DEFAULT_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP;
            case KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP:
                return DEFAULT_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP;
            case KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP:
                return DEFAULT_LAUNCHER_STACK_SHADOW_ELEVATION_DP;
            case KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT:
                return DEFAULT_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT;
            case KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT;
            case KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT:
                return DEFAULT_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT;
            case KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT:
                return DEFAULT_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT;
            case KEY_IME_CONTROL_BAR_ICON_SCALE_PERCENT:
                return DEFAULT_IME_CONTROL_BAR_ICON_SCALE_PERCENT;
            case KEY_IME_CONTROL_BAR_ICON_ALPHA_PERCENT:
                return DEFAULT_IME_CONTROL_BAR_ICON_ALPHA_PERCENT;
            case KEY_IME_CONTROL_BAR_Y_OFFSET_DP:
                return DEFAULT_IME_CONTROL_BAR_Y_OFFSET_DP;
            case KEY_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE:
                return DEFAULT_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE;
            case KEY_TELEPHONY_DEBUG_SIM_COUNT:
                return DEFAULT_TELEPHONY_DEBUG_SIM_COUNT;
            case KEY_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT:
                return DEFAULT_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT;
            case KEY_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE:
                return DEFAULT_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE;
            case KEY_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL:
                return DEFAULT_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL;
            case KEY_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE:
                return DEFAULT_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE;
            case KEY_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL:
                return DEFAULT_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL;
            default:
                return 0;
        }
    }

    public static boolean defaultBoolean(String key) {
        if (CircleBatteryAnimationConfig.isKey(key)) return CircleBatteryAnimationConfig.defaultBoolean(key);
        switch (key) {
            case KEY_ASSISTANT_BACKGROUND_BLUR: return DEFAULT_ASSISTANT_BACKGROUND_BLUR;
            case KEY_ASSISTANT_GESTURE_ENABLED: return DEFAULT_ASSISTANT_GESTURE_ENABLED;
            case KEY_LAUNCHER_SIDE_GESTURE_ENABLED:
                return DEFAULT_LAUNCHER_SIDE_GESTURE_ENABLED;
            case KEY_ASSISTANT_GESTURE_PREVIEW_ENABLED:
                return DEFAULT_ASSISTANT_GESTURE_PREVIEW_ENABLED;
            case KEY_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED:
                return DEFAULT_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED;
            case KEY_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED:
                return DEFAULT_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED;
            case KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED:
                return DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED;
            case KEY_ONE_HANDED_MODE_ENABLED: return DEFAULT_ONE_HANDED_MODE_ENABLED;
            case KEY_WORKSPACE_LINK_ENABLED: return DEFAULT_WORKSPACE_LINK_ENABLED;
            case KEY_WELT_WINDOW_LINK_ENABLED: return DEFAULT_WELT_WINDOW_LINK_ENABLED;
            case KEY_WORKSPACE_DEFAULT_SIDEBAR_ENABLED:
                return DEFAULT_WORKSPACE_DEFAULT_SIDEBAR_ENABLED;
            case KEY_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED:
                return DEFAULT_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED;
            case KEY_ENABLED:
                return DEFAULT_ENABLED;
            case KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED:
                return DEFAULT_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED;
            case KEY_STATUS_BAR_TINT_ENABLED:
                return DEFAULT_STATUS_BAR_TINT_ENABLED;
            case KEY_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED:
                return DEFAULT_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED;
            case KEY_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED:
                return DEFAULT_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED;
            case KEY_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED:
                return DEFAULT_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED;
            case KEY_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED:
                return DEFAULT_STATUS_BAR_RINGER_VECTOR_ICONS_ENABLED;
            case KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED:
                return DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED;
            case KEY_HIDE_IDLE_CAMERA_CUTOUT:
                return DEFAULT_HIDE_IDLE_CAMERA_CUTOUT;
            case KEY_CONTROL_CENTER_MASK_ENABLED:
                return DEFAULT_CONTROL_CENTER_MASK_ENABLED;
            case KEY_CONTROL_CENTER_TILE_BG_ENABLED:
                return DEFAULT_CONTROL_CENTER_TILE_BG_ENABLED;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_ENABLED:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_ENABLED;
            case KEY_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR:
                return DEFAULT_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR;
            case KEY_CONTROL_CENTER_SLIDER_BG_ENABLED:
                return DEFAULT_CONTROL_CENTER_SLIDER_BG_ENABLED;
            case KEY_BATTERY_CODE_DRAW_ENABLED:
                return DEFAULT_BATTERY_CODE_DRAW_ENABLED;
            case KEY_BATTERY_CHARGING_POWER_ENABLED:
                return DEFAULT_BATTERY_CHARGING_POWER_ENABLED;
            case KEY_BATTERY_POWER_ALWAYS_ENABLED:
                return DEFAULT_BATTERY_POWER_ALWAYS_ENABLED;
            case KEY_CAMERA_CIRCLE_BATTERY_ENABLED:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED;
            case KEY_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED;
            case KEY_CAMERA_CIRCLE_BATTERY_TINT_ENABLED:
                return DEFAULT_CAMERA_CIRCLE_BATTERY_TINT_ENABLED;
            case KEY_SIGNAL_CODE_DRAW_ENABLED:
                return DEFAULT_SIGNAL_CODE_DRAW_ENABLED;
            case KEY_SIGNAL_MOBILE_TYPE_BADGE_ENABLED:
                return DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_ENABLED;
            case KEY_WIFI_CODE_DRAW_ENABLED:
                return DEFAULT_WIFI_CODE_DRAW_ENABLED;
            case KEY_SIGNAL_WIFI_SWAP_ENABLED:
                return DEFAULT_SIGNAL_WIFI_SWAP_ENABLED;
            case KEY_BATTERY_LEVEL_TEXT_ENABLED:
                return DEFAULT_BATTERY_LEVEL_TEXT_ENABLED;
            case KEY_BATTERY_HOLLOW_ENABLED:
                return DEFAULT_BATTERY_HOLLOW_ENABLED;
            case KEY_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL:
                return DEFAULT_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL;
            case KEY_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED:
                return DEFAULT_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED;
            case KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED:
                return DEFAULT_CONTROL_CENTER_CLOCK_SECONDS_ENABLED;
            case KEY_CLOCK_BOLD_ENABLED:
                return DEFAULT_CLOCK_BOLD_ENABLED;
            case KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED:
                return DEFAULT_LOCKSCREEN_CANVAS_CLOCK_ENABLED;
            case KEY_CLOCK_DETAIL_POPUP_ENABLED:
                return DEFAULT_CLOCK_DETAIL_POPUP_ENABLED;
            case KEY_CLOCK_DETAIL_LUNAR_DATE_ENABLED:
                return DEFAULT_CLOCK_DETAIL_LUNAR_DATE_ENABLED;
            case KEY_CLOCK_DETAIL_ACTION_GRID_ENABLED:
                return DEFAULT_CLOCK_DETAIL_ACTION_GRID_ENABLED;
            case KEY_MBACK_LONG_TOUCH_URL_ENABLED:
                return DEFAULT_MBACK_LONG_TOUCH_URL_ENABLED;
            case KEY_WINDOWMODE_SIDE_GESTURE_ENABLED:
                return DEFAULT_WINDOWMODE_SIDE_GESTURE_ENABLED;
            case KEY_WINDOWMODE_CUSTOMIZATION_ENABLED:
                return DEFAULT_WINDOWMODE_CUSTOMIZATION_ENABLED;
            case KEY_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED:
                return DEFAULT_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED;
            case KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED:
                return DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED;
            case KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED:
                return DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED;
            case KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED:
                return DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED;
            case KEY_CARLINK_EXPAND_APPS_ENABLED:
                return DEFAULT_CARLINK_EXPAND_APPS_ENABLED;
            case KEY_SHARE_TARGETS_ENABLED:
                return DEFAULT_SHARE_TARGETS_ENABLED;
            case KEY_SHARE_READ_MANIFEST_ENTRIES:
                return DEFAULT_SHARE_READ_MANIFEST_ENTRIES;
            case KEY_OPEN_WITH_TARGETS_ENABLED:
                return DEFAULT_OPEN_WITH_TARGETS_ENABLED;
            case KEY_OPEN_WITH_READ_MANIFEST_ENTRIES:
                return DEFAULT_OPEN_WITH_READ_MANIFEST_ENTRIES;
            case KEY_CARLINK_NETEASE_COLD_START_FIX_ENABLED:
                return DEFAULT_CARLINK_NETEASE_COLD_START_FIX_ENABLED;
            case KEY_CARLINK_DAY_NIGHT_ISOLATION_ENABLED:
                return DEFAULT_CARLINK_DAY_NIGHT_ISOLATION_ENABLED;
            case KEY_CARLINK_PERIODIC_REDRAW_DISABLED:
                return DEFAULT_CARLINK_PERIODIC_REDRAW_DISABLED;
            case KEY_CARLINK_TOUCH_LOG_FILTER_ENABLED:
                return DEFAULT_CARLINK_TOUCH_LOG_FILTER_ENABLED;
            case KEY_CARLINK_TASK_LISTENER_CLEANUP_ENABLED:
                return DEFAULT_CARLINK_TASK_LISTENER_CLEANUP_ENABLED;
            case KEY_MBACK_NAV_BAR_TRANSPARENT:
                return DEFAULT_MBACK_NAV_BAR_TRANSPARENT;
            case KEY_MBACK_NAVIGATION_ENABLED:
                return DEFAULT_MBACK_NAVIGATION_ENABLED;
            case KEY_NOTIFICATION_APP_ICON_ENABLED:
                return DEFAULT_NOTIFICATION_APP_ICON_ENABLED;
            case KEY_NOTIFICATION_RULES_ENABLED:
                return DEFAULT_NOTIFICATION_RULES_ENABLED;
            case KEY_ANIP_ICON_ENABLED:
                return DEFAULT_ANIP_ICON_ENABLED;
            case KEY_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED:
                return DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED;
            case KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED:
                return DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED;
            case KEY_LAUNCHER_IOS_STACK_RECENTS_ENABLED:
                return DEFAULT_LAUNCHER_IOS_STACK_RECENTS_ENABLED;
            case KEY_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED:
                return DEFAULT_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED;
            case KEY_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED:
                return DEFAULT_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED;
            case KEY_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED:
                return DEFAULT_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED;
            case KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED:
                return DEFAULT_LAUNCHER_STACK_CURRENT_APP_CENTERED;
            case KEY_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED:
                return DEFAULT_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED;
            case KEY_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED:
                return DEFAULT_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED;
            case KEY_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED:
                return DEFAULT_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED;
            case KEY_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED:
                return DEFAULT_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED;
            case KEY_MBACK_HIDE_PILL:
                return DEFAULT_MBACK_HIDE_PILL;
            case KEY_MBACK_PILL_INTERACTION_SYNC_ENABLED:
                return DEFAULT_MBACK_PILL_INTERACTION_SYNC_ENABLED;
            case KEY_IME_TOOLBAR_ENABLED:
                return DEFAULT_IME_TOOLBAR_ENABLED;
            case KEY_IME_REPLACE_ORIGINAL_CONTROL_BAR:
                return DEFAULT_IME_REPLACE_ORIGINAL_CONTROL_BAR;
            case KEY_IME_CONTROL_BAR_EXPANSION_ENABLED:
                return DEFAULT_IME_CONTROL_BAR_EXPANSION_ENABLED;
            case KEY_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED:
                return DEFAULT_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED;
            case KEY_TELEPHONY_DEBUG_ENABLED:
                return DEFAULT_TELEPHONY_DEBUG_ENABLED;
            case KEY_WORKSPACE_FLOW_LOGGING_ENABLED:
                return DEFAULT_WORKSPACE_FLOW_LOGGING_ENABLED;
            case KEY_WIFI_PERF_LOGGING_ENABLED:
                return DEFAULT_WIFI_PERF_LOGGING_ENABLED;
            case KEY_WIFI_SHARE_PASSWORD_ENABLED:
                return DEFAULT_WIFI_SHARE_PASSWORD_ENABLED;
            case KEY_ONEMIND_PERF_DISABLE_ENABLED:
                return DEFAULT_ONEMIND_PERF_DISABLE_ENABLED;
            case KEY_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED:
                return DEFAULT_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED;
            case KEY_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED:
                return DEFAULT_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED;
            case KEY_PACKAGE_INSTALLER_DETAILS_ENABLED:
                return DEFAULT_PACKAGE_INSTALLER_DETAILS_ENABLED;
            default:
                return false;
        }
    }

    public static String defaultString(String key) {
        if (KEY_APP_LANGUAGE.equals(key)) {
            return DEFAULT_APP_LANGUAGE;
        }
        if (KEY_COLOR_PICKER_PALETTE.equals(key)) {
            return "{}";
        }
        if (KEY_ANIP_ICON_MODE.equals(key)) {
            return DEFAULT_ANIP_ICON_MODE;
        }
        if (KEY_ANIP_REPOSITORY.equals(key)) {
            return DEFAULT_ANIP_REPOSITORY;
        }
        if (KEY_ANIP_BASE_URL.equals(key)) {
            return DEFAULT_ANIP_BASE_URL;
        }
        if (KEY_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT.equals(key)) {
            return DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT;
        }
        if (KEY_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT.equals(key)) {
            return DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT;
        }
        if (KEY_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT.equals(key)) {
            return DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT;
        }
        if (KEY_CLOCK_CUSTOM_FORMAT.equals(key)) {
            return DEFAULT_CLOCK_CUSTOM_FORMAT;
        }
        if (KEY_CLOCK_EXPRESSION_TOKEN_ORDER.equals(key)) {
            return DEFAULT_CLOCK_EXPRESSION_TOKEN_ORDER;
        }
        if (KEY_MBACK_LONG_TOUCH_INTENT_URI.equals(key)) {
            return DEFAULT_MBACK_LONG_TOUCH_INTENT_URI;
        }
        if (KEY_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON.equals(key)) {
            return DEFAULT_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON;
        }
        if (KEY_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON.equals(key)) {
            return DEFAULT_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON;
        }
        if (KEY_LAUNCHER_FOLDER_BG_COLOR.equals(key)) {
            return DEFAULT_LAUNCHER_FOLDER_BG_COLOR;
        }
        if (KEY_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR.equals(key)) {
            return DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR;
        }
        if (KEY_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR.equals(key)) {
            return DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR;
        }
        if (KEY_IME_CONTROL_BAR_BUTTON_SLOTS.equals(key)) {
            return DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS;
        }
        if (KEY_IME_CONTROL_BAR_TEXT_SLOTS.equals(key)) {
            return DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS;
        }
        return "";
    }

    public static int normalizeAssistantForegroundMode(int mode) {
        return mode == ASSISTANT_FOREGROUND_BLACK || mode == ASSISTANT_FOREGROUND_WHITE
                ? mode : ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR;
    }

    public static int normalizeSideGestureAction(int value) {
        if (SideGestureTargetStore.isDynamicAction(value)) return value;
        switch (value) {
            case SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT:
            case SIDE_GESTURE_ACTION_TASK_SCALE:
            case SIDE_GESTURE_ACTION_NONE:
            case SIDE_GESTURE_ACTION_BACK:
            case SIDE_GESTURE_ACTION_HOME:
            case SIDE_GESTURE_ACTION_RECENTS:
            case SIDE_GESTURE_ACTION_LOCK_SCREEN:
            case SIDE_GESTURE_ACTION_END_CURRENT_TASK:
            case SIDE_GESTURE_ACTION_TASK_SWITCHER:
            case SIDE_GESTURE_ACTION_QUICK_TOOLS:
            case SIDE_GESTURE_ACTION_APP_LAUNCHER:
            case SIDE_GESTURE_ACTION_WINDOWMODE_PANEL:
            case SIDE_GESTURE_ACTION_WELT_WINDOW:
            case SIDE_GESTURE_ACTION_OPEN_APP:
            case SIDE_GESTURE_ACTION_OPEN_ACTIVITY:
            case SIDE_GESTURE_ACTION_OPEN_INTENT_URI:
            case SIDE_GESTURE_ACTION_OPEN_SCHEME_URL:
                return value;
            default:
                return DEFAULT_SIDE_GESTURE_ACTION;
        }
    }

    public static String sideGestureActionKey(int tier, int slot) {
        return SIDE_GESTURE_ACTION_KEYS[tier][slot];
    }

    public static int[][] readSideGestureActions(SharedPreferences prefs, boolean resolveFar) {
        Map<String, ?> values = prefs == null ? java.util.Collections.emptyMap() : prefs.getAll();
        int[][] actions = new int[3][6];
        for (int slot = 0; slot < actions[0].length; slot++) {
            int legacy = readIntValue(values.get(SIDE_GESTURE_LEGACY_KEYS[slot]),
                    DEFAULT_SIDE_GESTURE_ACTION);
            actions[SIDE_GESTURE_SHORT][slot] = normalizeSideGestureAction(
                    readIntValue(values.get(sideGestureActionKey(SIDE_GESTURE_SHORT, slot)), legacy));
            actions[SIDE_GESTURE_LONG][slot] = normalizeSideGestureAction(
                    readIntValue(values.get(sideGestureActionKey(SIDE_GESTURE_LONG, slot)),
                            actions[SIDE_GESTURE_SHORT][slot]));
            int far = readIntValue(values.get(sideGestureActionKey(SIDE_GESTURE_FAR, slot)),
                    SIDE_GESTURE_INHERIT_LONG);
            actions[SIDE_GESTURE_FAR][slot] = far != SIDE_GESTURE_INHERIT_LONG
                    ? normalizeSideGestureAction(far)
                    : resolveFar ? actions[SIDE_GESTURE_LONG][slot] : SIDE_GESTURE_INHERIT_LONG;
        }
        return actions;
    }

    public static String cornerGestureActionKey(int tier, int side) {
        return CORNER_GESTURE_ACTION_KEYS[tier][side];
    }

    public static int[][] readCornerGestureActions(SharedPreferences prefs, boolean resolveInherited) {
        Map<String, ?> values = prefs == null ? java.util.Collections.emptyMap() : prefs.getAll();
        int[][] actions = new int[3][2];
        for (int side = 0; side < 2; side++) {
            int previous = SIDE_GESTURE_ACTION_NONE;
            for (int tier = 0; tier < 3; tier++) {
                int action = readIntValue(values.get(cornerGestureActionKey(tier, side)),
                        tier == 0 ? SIDE_GESTURE_ACTION_NONE : SIDE_GESTURE_INHERIT_LONG);
                if (tier > 0 && action == SIDE_GESTURE_INHERIT_LONG) {
                    actions[tier][side] = resolveInherited ? previous : SIDE_GESTURE_INHERIT_LONG;
                } else {
                    previous = normalizeSideGestureAction(action);
                    actions[tier][side] = previous;
                }
            }
        }
        return actions;
    }

    public static int readSideGestureFarDistance(SharedPreferences prefs, int longDistance) {
        int defaultDistance = longDistance >= DEFAULT_ASSISTANT_GESTURE_FAR_DISTANCE_DP
                ? longDistance + 80 : DEFAULT_ASSISTANT_GESTURE_FAR_DISTANCE_DP;
        return Math.max(longDistance + 1, Math.min(MAX_ASSISTANT_GESTURE_FAR_DISTANCE_DP,
                readInt(prefs, KEY_ASSISTANT_GESTURE_FAR_DISTANCE_DP, defaultDistance)));
    }

    public static int sideGestureTier(float distance, float longDistance, float farDistance) {
        if (distance >= farDistance) return SIDE_GESTURE_FAR;
        return distance >= longDistance ? SIDE_GESTURE_LONG : SIDE_GESTURE_SHORT;
    }

    public static int[][] readSideGestureFanActions(SharedPreferences prefs) {
        Map<String, ?> values = prefs == null ? java.util.Collections.emptyMap() : prefs.getAll();
        int[][] actions = new int[3][];
        for (int band = 0; band < actions.length; band++) {
            actions[band] = new int[SIDE_GESTURE_FAN_ACTION_KEYS[band].length];
            for (int slot = 0; slot < actions[band].length; slot++) {
                actions[band][slot] = normalizeSideGestureAction(readIntValue(
                        values.get(SIDE_GESTURE_FAN_ACTION_KEYS[band][slot]), SIDE_GESTURE_ACTION_NONE));
            }
        }
        return actions;
    }

    public static int sideGestureFanZone(float angleDegrees, int[] boundaries) {
        int angleTenths = Math.round(angleDegrees * 10f);
        int zone = 0;
        while (zone < boundaries.length && angleTenths >= boundaries[zone]) zone++;
        return zone;
    }

    public static int[] readSideGestureFanBoundaries(SharedPreferences prefs, String[] keys,
            int[] defaults) {
        int[] boundaries = new int[defaults.length];
        for (int i = 0; i < boundaries.length; i++) {
            boundaries[i] = Math.max(-850, Math.min(850, readInt(prefs, keys[i], defaults[i])));
            if (i > 0) boundaries[i] = Math.max(boundaries[i], boundaries[i - 1] + 10);
        }
        return boundaries;
    }

    public static int normalizeOneHandedModeAction(int value) {
        return value == ONE_HANDED_MODE_ACTION_TASK_SCALE
                ? value : DEFAULT_ONE_HANDED_MODE_ACTION;
    }

    public static int normalizeAssistantGestureScenes(int value) {
        return value < 0 ? DEFAULT_ASSISTANT_GESTURE_SCENES : value & DEFAULT_ASSISTANT_GESTURE_SCENES;
    }

    public static int normalizeAssistantGestureSide(int value) {
        return value == ASSISTANT_GESTURE_SIDE_RIGHT || value == ASSISTANT_GESTURE_SIDE_BOTH
                ? value : DEFAULT_ASSISTANT_GESTURE_SIDE;
    }

    public static int normalizeSideBackAnimationStyle(int value) {
        return value == SIDE_BACK_ANIMATION_FLOATING_ARROW
                ? value : DEFAULT_SIDE_BACK_ANIMATION_STYLE;
    }

    public static int normalizeAssistantGestureTriggerMode(int value) {
        return value == ASSISTANT_GESTURE_TRIGGER_ON_RELEASE
                ? value : DEFAULT_ASSISTANT_GESTURE_TRIGGER_MODE;
    }

    public static boolean assistantGestureAllowsSide(int side, boolean leftEdge) {
        side = normalizeAssistantGestureSide(side);
        return side == ASSISTANT_GESTURE_SIDE_BOTH
                || side == (leftEdge ? ASSISTANT_GESTURE_SIDE_LEFT : ASSISTANT_GESTURE_SIDE_RIGHT);
    }

    static int normalizeMBackLongTouchAction(int value) {
        switch (value) {
            case MBACK_LONG_TOUCH_ACTION_CLOCK_POPUP:
            case MBACK_LONG_TOUCH_ACTION_STAR_APPS:
                return value;
            default:
                return MBACK_LONG_TOUCH_ACTION_INTENT_URI;
        }
    }

    static int normalizeWindowModeHoverFullscreenTimeoutMs(int value) {
        return Math.max(300, Math.min(2000, value));
    }

    static int normalizeWindowModeTwoRingOuterAppCount(int value) {
        return Math.max(0, Math.min(DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT, value));
    }

    static int normalizeWindowModeTwoRingInnerAppCount(int value) {
        return Math.max(0, Math.min(DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT, value));
    }

    static int normalizeWindowModeTwoRingInnerIconScalePercent(int value) {
        return Math.max(10, Math.min(100, value));
    }

    static int normalizeWindowModeTwoRingInnerRadiusPercent(int value) {
        return Math.max(10, Math.min(100, value));
    }

    static int normalizeWindowModeRecentInnerRingIconScalePercent(int value) {
        return Math.max(10, Math.min(100, value));
    }

    static int normalizeWindowModeRecentInnerRingAppCount(int value) {
        return Math.max(0, Math.min(DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT, value));
    }

    static int normalizeWindowModeRecentInnerRingRadiusPercent(int value) {
        return Math.max(10, Math.min(100, value));
    }

    public static int normalizeScalePercent(int value) {
        return Math.max(50, Math.min(200, value));
    }

    static int normalizeIconYOffsetDp(int value) {
        return Math.max(-24, Math.min(24, value));
    }

    public static int normalizeIconYOffsetTenthDp(int value) {
        return Math.max(POSITION_OFFSET_MIN_TENTH_DP, Math.min(POSITION_OFFSET_MAX_TENTH_DP, value));
    }

    static int normalizeClockRightPaddingOffsetTenthDp(int value) {
        return Math.max(
                CLOCK_RIGHT_PADDING_OFFSET_MIN_TENTH_DP,
                Math.min(CLOCK_RIGHT_PADDING_OFFSET_MAX_TENTH_DP, value));
    }

    public static float positionOffsetTenthDpToDp(int value) {
        return value / 10f;
    }

    public static float positionOffsetTenthDpToPx(Context context, int value) {
        float offsetDp = positionOffsetTenthDpToDp(value);
        if (context == null) {
            return offsetDp;
        }
        return offsetDp * context.getResources().getDisplayMetrics().density;
    }

    public static boolean isPositionOffsetKey(String key) {
        if (key == null) {
            return false;
        }
        for (String candidate : POSITION_OFFSET_KEYS) {
            if (key.equals(candidate)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isCameraCircleBatteryOffsetKey(String key) {
        return KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP.equals(key)
                || KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP.equals(key);
    }

    public static int normalizePositionOffsetTenthDp(String key, int value) {
        if (isCameraCircleBatteryOffsetKey(key)) {
            return Math.max(CAMERA_CIRCLE_BATTERY_OFFSET_MIN_TENTH_DP,
                    Math.min(CAMERA_CIRCLE_BATTERY_OFFSET_MAX_TENTH_DP, value));
        }
        return normalizeIconYOffsetTenthDp(value);
    }

    static int readPositionOffsetStorageVersion(SharedPreferences prefs) {
        return readInt(prefs, KEY_POSITION_OFFSET_STORAGE_VERSION, POSITION_OFFSET_STORAGE_VERSION_LEGACY_DP);
    }

    public static int readPositionOffsetTenthDp(SharedPreferences prefs, String key, int defaultValue) {
        int normalizedDefault = normalizePositionOffsetTenthDp(key, defaultValue);
        if (prefs == null || key == null) {
            return normalizedDefault;
        }
        Object raw = getRawValue(prefs, key);
        if (raw == null) {
            return normalizedDefault;
        }
        int rawValue;
        if (raw instanceof Number) {
            rawValue = ((Number) raw).intValue();
        } else if (raw instanceof String) {
            try {
                rawValue = Integer.parseInt(((String) raw).trim());
            } catch (NumberFormatException ignored) {
                return normalizedDefault;
            }
        } else {
            return normalizedDefault;
        }
        int storageVersion = readPositionOffsetStorageVersion(prefs);
        if (isCameraCircleBatteryOffsetKey(key)) {
            if (storageVersion >= POSITION_OFFSET_STORAGE_VERSION_CAMERA_HUNDREDTH_DP) {
                return normalizePositionOffsetTenthDp(key, rawValue);
            }
            if (storageVersion >= POSITION_OFFSET_STORAGE_VERSION_CAMERA_TENTH_DP) {
                return normalizePositionOffsetTenthDp(key, rawValue * 10);
            }
        } else if (storageVersion >= POSITION_OFFSET_STORAGE_VERSION_TENTH_DP) {
            return normalizePositionOffsetTenthDp(key, rawValue);
        }
        return normalizePositionOffsetTenthDp(key, rawValue * 10);
    }

    public static void markPositionOffsetStorageVersion(SharedPreferences.Editor editor) {
        if (editor == null) {
            return;
        }
        editor.putInt(KEY_POSITION_OFFSET_STORAGE_VERSION,
                POSITION_OFFSET_STORAGE_VERSION_CAMERA_HUNDREDTH_DP);
    }

    static void migratePositionOffsetStorageIfNeeded(Context context) {
        SharedPreferences prefs = prefs(context);
        if (prefs == null) {
            return;
        }
        int storageVersion = readPositionOffsetStorageVersion(prefs);
        if (storageVersion >= POSITION_OFFSET_STORAGE_VERSION_CAMERA_HUNDREDTH_DP) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        Map<String, ?> all = prefs.getAll();
        for (String key : POSITION_OFFSET_KEYS) {
            if (all == null || !all.containsKey(key)) {
                continue;
            }
            boolean cameraOffset = isCameraCircleBatteryOffsetKey(key);
            boolean needsMigration = storageVersion < POSITION_OFFSET_STORAGE_VERSION_TENTH_DP
                    || (cameraOffset
                    && storageVersion < POSITION_OFFSET_STORAGE_VERSION_CAMERA_HUNDREDTH_DP);
            if (needsMigration) {
                int legacyValueDp = readInt(prefs, key, defaultInt(key));
                int multiplier = cameraOffset
                        ? (storageVersion >= POSITION_OFFSET_STORAGE_VERSION_CAMERA_TENTH_DP ? 10 : 100)
                        : 10;
                editor.putInt(key, normalizePositionOffsetTenthDp(key, legacyValueDp * multiplier));
            }
        }
        markPositionOffsetStorageVersion(editor);
        editor.apply();
    }

    static int normalizeNotificationAppIconSizeDp(int value) {
        return Math.max(12, Math.min(28, value));
    }

    static int normalizeNotificationAppIconPaddingDp(int value) {
        return Math.max(0, Math.min(8, value));
    }

    static int normalizeCardCornerRadiusDp(int value) {
        return Math.max(0, Math.min(40, value));
    }

    static String normalizeColorString(String value) {
        if (value == null) {
            return "";
        }
        String text = value.trim();
        if (text.isEmpty()) {
            return "";
        }
        if (text.startsWith("#")) {
            text = text.substring(1);
        } else if (text.startsWith("0x") || text.startsWith("0X")) {
            text = text.substring(2);
        }
        if (text.length() == 6) {
            text = "ff" + text;
        }
        if (text.length() != 8) {
            return "";
        }
        try {
            long color = Long.parseLong(text, 16);
            return String.format(Locale.US, "#%08X", color & 0xffffffffL);
        } catch (NumberFormatException ignored) {
            return "";
        }
    }

    public static Integer parseColorString(String value) {
        String normalized = normalizeColorString(value);
        if (normalized.isEmpty()) {
            return null;
        }
        try {
            long color = Long.parseLong(normalized.substring(1), 16);
            return (int) (color & 0xffffffffL);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    static int normalizeImeControlBarIconScalePercent(int value) {
        return Math.max(60, Math.min(180, value));
    }

    static int normalizeImeControlBarIconAlphaPercent(int value) {
        return Math.max(10, Math.min(100, value));
    }

    public static int normalizeImeControlBarLandscapeFloatingMode(int value) {
        if (value < IME_CONTROL_BAR_LANDSCAPE_FLOATING_FOLLOW
                || value > IME_CONTROL_BAR_LANDSCAPE_FLOATING_DEFAULT) {
            return DEFAULT_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE;
        }
        return value;
    }

    public static int normalizeLauncherStackParameter(String key, int value) {
        if (KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT.equals(key)) {
            return Math.max(20, Math.min(120, value));
        }
        if (KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT.equals(key)) {
            return Math.max(0, Math.min(200, value));
        }
        if (KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT.equals(key)) {
            return Math.max(-100, Math.min(60, value));
        }
        if (KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT.equals(key)) {
            return Math.max(60, Math.min(110, value));
        }
        if (KEY_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT.equals(key)
                || KEY_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT.equals(key)
                || KEY_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT.equals(key)
                || KEY_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT.equals(key)) {
            return Math.max(0, Math.min(100, value));
        }
        if (KEY_LAUNCHER_STACK_MAX_LAYERS.equals(key)) {
            return Math.max(1, Math.min(10, value));
        }
        if (KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT.equals(key)) {
            return Math.max(0, Math.min(50, value));
        }
        if (KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT.equals(key)) {
            return Math.max(0, Math.min(250, value));
        }
        if (KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT.equals(key)) {
            return Math.max(0, Math.min(200, value));
        }
        if (KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT.equals(key)) {
            return Math.max(1, Math.min(10, value));
        }
        if (KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX.equals(key)) {
            return Math.max(0, Math.min(9, value));
        }
        if (KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS.equals(key)) {
            return Math.max(60, Math.min(1500, value));
        }
        if (KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS.equals(key)
                || KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS.equals(key)
                || KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS.equals(key)) {
            return Math.max(1, Math.min(8, value));
        }
        if (KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS.equals(key)) {
            return Math.max(1, Math.min(6, value));
        }
        if (KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT.equals(key)) {
            return Math.max(0, Math.min(120, value));
        }
        if (KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT.equals(key)) {
            return Math.max(0, Math.min(200, value));
        }
        if (KEY_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT.equals(key)) {
            return Math.max(-100, Math.min(95, value));
        }
        if (KEY_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT.equals(key)) {
            return Math.max(1, Math.min(80, value));
        }
        if (KEY_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP.equals(key)) {
            return Math.max(50, Math.min(3000, value));
        }
        if (KEY_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS.equals(key)) {
            return Math.max(50, Math.min(2500, value));
        }
        if (KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT.equals(key)) {
            return Math.max(0, Math.min(50, value));
        }
        if (KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT.equals(key)) {
            return Math.max(0, Math.min(150, value));
        }
        if (KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT.equals(key)) {
            return Math.max(0, Math.min(200, value));
        }
        if (KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS.equals(key)) {
            return Math.max(30, Math.min(1000, value));
        }
        if (KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS.equals(key)
                || KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS.equals(key)) {
            return Math.max(50, Math.min(1500, value));
        }
        if (KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT.equals(key)) {
            return Math.max(0, Math.min(100, value));
        }
        if (KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT.equals(key)) {
            return Math.max(20, Math.min(400, value));
        }
        if (KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY.equals(key)) {
            return Math.max(100, Math.min(6000, value));
        }
        if (KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP.equals(key)) {
            return Math.max(10, Math.min(400, value));
        }
        if (KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP.equals(key)) {
            return Math.max(0, Math.min(80, value));
        }
        if (KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP.equals(key)) {
            return Math.max(0, Math.min(16, value));
        }
        if (KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT.equals(key)) {
            return Math.max(0, Math.min(100, value));
        }
        if (KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT.equals(key)) {
            return Math.max(1, Math.min(150, value));
        }
        if (KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT.equals(key)) {
            return Math.max(100, Math.min(300, value));
        }
        if (KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT.equals(key)) {
            return Math.max(0, Math.min(100, value));
        }
        return value;
    }

    public static int normalizeTelephonyDebugSimCount(int value) {
        return Math.max(0, Math.min(2, value));
    }

    public static int normalizeTelephonyDebugDefaultDataSlot(int value) {
        return Math.max(TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_NONE,
                Math.min(TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD2, value));
    }

    public static int normalizeTelephonyDebugSignalLevel(int value) {
        return Math.max(0, Math.min(4, value));
    }

    static int normalizeTelephonyDebugNetworkProfile(int value) {
        switch (value) {
            case TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_2G:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_3G:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_4G:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
            case TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return value;
            default:
                return TELEPHONY_DEBUG_NETWORK_PROFILE_4G;
        }
    }

}
