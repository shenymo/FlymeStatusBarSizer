package com.example.flymestatusbarsizer.config;

import com.example.flymestatusbarsizer.feature.share.ShareTargetRules;
import com.example.flymestatusbarsizer.feature.share.ShareTargetProfiles;
import com.example.flymestatusbarsizer.feature.openwith.OpenWithTargetProfiles;

import com.example.flymestatusbarsizer.feature.battery.CircleBatteryAnimationConfig;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconPack;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;
import com.example.flymestatusbarsizer.feature.signal.SignalIconLibrary;
import com.example.flymestatusbarsizer.feature.signal.SignalIconPack;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarIconVisibility;
import com.example.flymestatusbarsizer.feature.notification.NotificationRules;
import com.example.flymestatusbarsizer.feature.statusbar.BluetoothIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconLibrary;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconPack;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconStyles;
import com.example.flymestatusbarsizer.util.I18n;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import io.github.libxposed.api.XposedModule;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public final class ModuleConfig {
    private static final String TAG = "FlymeStatusBarSizer";
    private static final Object CACHE_LOCK = new Object();

    private static volatile Context systemUiContext;
    private static volatile SharedPreferences remotePrefs;
    private static volatile ModuleConfig startupConfig;
    private static boolean readsNotificationRules;
    private static final SharedPreferences.OnSharedPreferenceChangeListener REMOTE_PREFS_LISTENER =
            (prefs, key) -> refreshFromPreferences(prefs);
    private static volatile Runnable configChangedCallback;
    private static volatile ModuleConfig activeConfig;
    private static final Object CALLBACK_DISPATCH_LOCK = new Object();
    private static final long CONFIG_CHANGE_DEBOUNCE_MS = 80L;
    private static volatile Handler callbackHandler;
    private static final Runnable CONFIG_CHANGE_DISPATCH_RUNNABLE = ModuleConfig::notifyConfigChanged;

    public boolean enabled = SettingsStore.DEFAULT_ENABLED;
    public boolean statusBarDoubleTapLockEnabled = SettingsStore.DEFAULT_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED;
    public Set<String> hiddenStatusBarSlots = Collections.emptySet();
    public boolean notificationRulesEnabled = SettingsStore.DEFAULT_NOTIFICATION_RULES_ENABLED;
    public List<NotificationRules.Rule> notificationRules = List.of();
    public boolean shareTargetsEnabled = SettingsStore.DEFAULT_SHARE_TARGETS_ENABLED;
    public ShareTargetProfiles shareTargetProfiles = new ShareTargetProfiles();
    public ShareTargetRules shareTargetRules = ShareTargetRules.EMPTY;
    public boolean openWithTargetsEnabled = SettingsStore.DEFAULT_OPEN_WITH_TARGETS_ENABLED;
    public OpenWithTargetProfiles openWithTargetProfiles = new OpenWithTargetProfiles();
    public ShareTargetRules openWithTargetRules = ShareTargetRules.EMPTY;
    public boolean statusBarTintEnabled = SettingsStore.DEFAULT_STATUS_BAR_TINT_ENABLED;
    public int statusBarSystemColorOpacityTenthPercent =
            SettingsStore.DEFAULT_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT;
    public boolean statusBarSilentVectorIconEnabled =
            SettingsStore.DEFAULT_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED;
    public boolean statusBarVibrateVectorIconEnabled =
            SettingsStore.DEFAULT_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED;
    public boolean statusBarAlarmVectorIconEnabled =
            SettingsStore.DEFAULT_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED;
    public RingerVectorXml silentIconVector;
    public RingerVectorXml vibrateIconVector;
    public RingerVectorXml alarmIconVector;
    public boolean statusBarBluetoothVectorIconsEnabled =
            SettingsStore.DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED;
    private String bluetoothIconLibrary = "";
    private boolean legacyBluetoothIconLibrary;
    private volatile BluetoothIconLibrary bluetoothIcons;
    public boolean hideIdleCameraCutout = SettingsStore.DEFAULT_HIDE_IDLE_CAMERA_CUTOUT;
    public boolean controlCenterMaskEnabled = SettingsStore.DEFAULT_CONTROL_CENTER_MASK_ENABLED;
    public int controlCenterMaskLightColor = SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_COLOR;
    public int controlCenterMaskLightOpacityPercent =
            SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT;
    public int controlCenterMaskDarkColor = SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_COLOR;
    public int controlCenterMaskDarkOpacityPercent =
            SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT;
    public boolean controlCenterTileBgEnabled = SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_ENABLED;
    public int controlCenterTileBgLightColor = SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_COLOR;
    public int controlCenterTileBgLightOpacityPercent =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT;
    public int controlCenterTileBgDarkColor = SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_COLOR;
    public int controlCenterTileBgDarkOpacityPercent =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT;
    public boolean controlCenterTileActiveEnabled =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_ENABLED;
    public boolean controlCenterTileActiveKeepSystemColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR;
    public int controlCenterTileActiveLightColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR;
    public int controlCenterTileActiveLightOpacityPercent =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT;
    public int controlCenterTileActiveDarkColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR;
    public int controlCenterTileActiveDarkOpacityPercent =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT;
    public int controlCenterTileActiveBrightLightColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR;
    public int controlCenterTileActiveBrightDarkColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR;
    public int controlCenterTileActiveMobileLightColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR;
    public int controlCenterTileActiveMobileDarkColor =
            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR;
    public boolean controlCenterSliderBgEnabled =
            SettingsStore.DEFAULT_CONTROL_CENTER_SLIDER_BG_ENABLED;
    public final int[] statusBarTintModes = new int[SettingsStore.STATUS_BAR_TINT_KEYS.length];
    public boolean batteryCodeDrawEnabled = SettingsStore.DEFAULT_BATTERY_CODE_DRAW_ENABLED;
    public boolean batteryChargingPowerEnabled = SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_ENABLED;
    public boolean batteryPowerAlwaysEnabled = SettingsStore.DEFAULT_BATTERY_POWER_ALWAYS_ENABLED;
    public int batteryChargingPowerFontWeight = SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_FONT_WEIGHT;
    public int batteryChargingPowerTextSizeSp = SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_TEXT_SIZE_SP;
    public CircleBatteryAnimationConfig circleAnimation = new CircleBatteryAnimationConfig();
    public boolean cameraCircleBatteryEnabled = SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED;
    public boolean cameraCircleBatteryHideIconEnabled =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED;
    public boolean cameraCircleBatteryTintEnabled =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_TINT_ENABLED;
    public int cameraCircleBatteryTransparencyTenthPercent =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT;
    public int cameraCircleBatteryNormalLightColor =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR;
    public int cameraCircleBatteryNormalDarkColor =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR;
    public int cameraCircleBatteryChargingColor =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR;
    public int cameraCircleBatteryPowerSaveColor =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR;
    public int cameraCircleBatteryLowColor =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_LOW_COLOR;
    public int cameraCircleBatteryRadiusPercent =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT;
    public int cameraCircleBatteryStrokePercent =
            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT;
    public int cameraCircleBatteryXOffsetTenthDp = SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP * 100;
    public int cameraCircleBatteryYOffsetTenthDp = SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP * 100;
    public boolean signalCodeDrawEnabled = SettingsStore.DEFAULT_SIGNAL_CODE_DRAW_ENABLED;
    public boolean signalMobileTypeBadgeEnabled = SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_ENABLED;
    public String signalMobileTypeBadge5gText = SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT;
    public String signalMobileTypeBadge5gaText = SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT;
    public String signalMobileTypeBadgeNon5gText =
            SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT;
    public boolean wifiCodeDrawEnabled = SettingsStore.DEFAULT_WIFI_CODE_DRAW_ENABLED;
    public int wifiBandCornerPercent = SettingsStore.DEFAULT_WIFI_BAND_CORNER_PERCENT;
    public int wifiTipCornerPercent = SettingsStore.DEFAULT_WIFI_TIP_CORNER_PERCENT;
    public int wifiBandGapPercent = SettingsStore.DEFAULT_WIFI_BAND_GAP_PERCENT;
    public int wifiIconStyle = SettingsStore.DEFAULT_WIFI_ICON_STYLE;
    private String wifiIconLibrary = "";
    private volatile WifiIconLibrary.Entry wifiIconEntry;
    public boolean signalWifiSwapEnabled = SettingsStore.DEFAULT_SIGNAL_WIFI_SWAP_ENABLED;
    public int signalBar1HeightPercent = SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT;
    public int signalBar2HeightPercent = SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT;
    public int signalBar3HeightPercent = SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT;
    public int signalBarCornerRadiusPercent = SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT;
    public int signalDotCornerRadiusPercent = SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT;
    private String signalIconLibrary = "";
    private volatile SignalIconLibrary.Entry signalIconEntry;
    private String batteryIconLibrary = "";
    private int legacyBatteryIconStyle;
    private volatile BatteryIconPack batteryIconPack;
    public boolean batteryLevelTextEnabled = SettingsStore.DEFAULT_BATTERY_LEVEL_TEXT_ENABLED;
    public boolean batteryHollowEnabled = SettingsStore.DEFAULT_BATTERY_HOLLOW_ENABLED;
    public boolean batteryHollowFillFollowsLevel = SettingsStore.DEFAULT_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL;
    public int statusBarIconScalePercent = SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT;
    public int batteryInnerTextScalePercent = SettingsStore.DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT;
    public int batteryIconYOffsetTenthDp = SettingsStore.DEFAULT_BATTERY_ICON_Y_OFFSET_DP * 10;
    public int batteryBoltYOffsetTenthDp = SettingsStore.DEFAULT_BATTERY_BOLT_Y_OFFSET_DP * 10;
    public int signalSingleYOffsetTenthDp = SettingsStore.DEFAULT_SIGNAL_SINGLE_Y_OFFSET_DP * 10;
    public int signalBadgeYOffsetTenthDp = SettingsStore.DEFAULT_SIGNAL_BADGE_Y_OFFSET_DP * 10;
    public int signalDualYOffsetTenthDp = SettingsStore.DEFAULT_SIGNAL_DUAL_Y_OFFSET_DP * 10;
    public int wifiYOffsetTenthDp = SettingsStore.DEFAULT_WIFI_Y_OFFSET_DP * 10;
    public int clockRightPaddingOffsetTenthDp = SettingsStore.DEFAULT_CLOCK_RIGHT_PADDING_OFFSET_DP * 10;
    public boolean connectionRateThresholdEnabled = SettingsStore.DEFAULT_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED;
    public int connectionRateShowThresholdKb = SettingsStore.DEFAULT_CONNECTION_RATE_SHOW_THRESHOLD_KB;
    public int connectionRateHideThresholdKb = SettingsStore.DEFAULT_CONNECTION_RATE_HIDE_THRESHOLD_KB;
    public int connectionRateShowSampleCount = SettingsStore.DEFAULT_CONNECTION_RATE_SHOW_SAMPLE_COUNT;
    public int connectionRateHideSampleCount = SettingsStore.DEFAULT_CONNECTION_RATE_HIDE_SAMPLE_COUNT;
    public String clockCustomFormat = SettingsStore.DEFAULT_CLOCK_CUSTOM_FORMAT;
    public String lockscreenCarrierText = "";
    public boolean controlCenterClockSecondsEnabled =
            SettingsStore.DEFAULT_CONTROL_CENTER_CLOCK_SECONDS_ENABLED;
    public boolean clockBoldEnabled = SettingsStore.DEFAULT_CLOCK_BOLD_ENABLED;
    public int clockFontWeight = SettingsStore.DEFAULT_CLOCK_FONT_WEIGHT;
    public int clockAndCarrierTextSizePercent = SettingsStore.DEFAULT_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT;
    public boolean lockscreenCanvasClockEnabled = SettingsStore.DEFAULT_LOCKSCREEN_CANVAS_CLOCK_ENABLED;
    public boolean clockDetailPopupEnabled = SettingsStore.DEFAULT_CLOCK_DETAIL_POPUP_ENABLED;
    public boolean clockDetailLunarDateEnabled = SettingsStore.DEFAULT_CLOCK_DETAIL_LUNAR_DATE_ENABLED;
    public boolean clockDetailActionGridEnabled = SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ENABLED;
    public String clockDetailActionGridItemsJson =
            SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON;
    public String clockDetailAssistantActionCacheJson =
            SettingsStore.DEFAULT_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON;
    public boolean mbackLongTouchIntentEnabled = SettingsStore.DEFAULT_MBACK_LONG_TOUCH_URL_ENABLED;
    public String assistantBackgroundImage = "";
    public boolean assistantBackgroundCustom;
    public int assistantBackgroundForegroundMode = SettingsStore.ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR;
    public boolean assistantBackgroundBlur = SettingsStore.DEFAULT_ASSISTANT_BACKGROUND_BLUR;
    public boolean assistantGestureEnabled = SettingsStore.DEFAULT_ASSISTANT_GESTURE_ENABLED;
    public boolean launcherSideGestureEnabled = SettingsStore.DEFAULT_LAUNCHER_SIDE_GESTURE_ENABLED;
    public int sideBackAnimationStyle = SettingsStore.DEFAULT_SIDE_BACK_ANIMATION_STYLE;
    public int sideBackArrowLengthDp = SettingsStore.DEFAULT_SIDE_BACK_ARROW_LENGTH_DP;
    public int sideBackArrowStrokeDp = SettingsStore.DEFAULT_SIDE_BACK_ARROW_STROKE_DP;
    public int sideBackArrowOpeningAngle = SettingsStore.DEFAULT_SIDE_BACK_ARROW_OPENING_ANGLE;
    public int sideBackArrowEdgeOffsetDp = SettingsStore.DEFAULT_SIDE_BACK_ARROW_EDGE_OFFSET_DP;
    public int sideBackArrowLongExtraDistanceDp =
            SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP;
    public int sideBackArrowAnimationDurationMs =
            SettingsStore.DEFAULT_SIDE_BACK_ARROW_ANIMATION_DURATION_MS;
    public int sideBackArrowShortColor = SettingsStore.DEFAULT_SIDE_BACK_ARROW_SHORT_COLOR;
    public int sideBackArrowLongColor = SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_COLOR;
    public int sideBackArrowShortOutlineColor =
            SettingsStore.DEFAULT_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR;
    public int sideBackArrowLongOutlineColor =
            SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR;
    public boolean assistantGesturePreviewEnabled =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_PREVIEW_ENABLED;
    public boolean assistantGestureIconPreviewEnabled =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED;
    public boolean assistantGestureZoneOverlayEnabled =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED;
    public int assistantGestureZoneRadiusDp =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_RADIUS_DP;
    public int assistantGestureZoneCorePercent =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_CORE_PERCENT;
    public int assistantGestureZoneFillOpacityPercent =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT;
    public int assistantGestureZoneStrokeOpacityPercent =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT;
    public int assistantGestureZoneStrokeWidthTenthDp =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP;
    public int assistantGestureZoneFadeInMs =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_IN_MS;
    public int assistantGestureZoneFadeOutMs =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS;
    public int assistantGestureZoneShortColor =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_COLOR;
    public int assistantGestureZoneLongColor =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_COLOR;
    public int assistantGestureZoneFarColor =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_COLOR;
    public int assistantGestureZoneShortStrokeColor =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR;
    public int assistantGestureZoneLongStrokeColor =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR;
    public int assistantGestureZoneFarStrokeColor =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR;
    public int[][] sideGestureActions = SettingsStore.readSideGestureActions(null, true);
    public int sideGestureMode = SettingsStore.SIDE_GESTURE_MODE_DIRECTION;
    public int[][] sideGestureFanActions = SettingsStore.readSideGestureFanActions(null);
    public int[][] sideGestureFanShortBoundaries = {
            {SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_1,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_2},
            {SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_1,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_2}
    };
    public int[][] sideGestureFanLongBoundaries = {
            {SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_1,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_2,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_3,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_4},
            {SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_1,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_2,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_3,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_4}
    };
    public int sideGestureFanCornerDistanceDp =
            SettingsStore.DEFAULT_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP;
    public String sideGestureTargetApp = "";
    public String sideGestureTargetActivity = "";
    public String sideGestureTargetIntentUri = "";
    public String sideGestureTargetSchemeUrl = "";
    public String sideGestureTargetsJson = "[]";
    public boolean oneHandedModeEnabled = SettingsStore.DEFAULT_ONE_HANDED_MODE_ENABLED;
    public int oneHandedModeAction = SettingsStore.DEFAULT_ONE_HANDED_MODE_ACTION;
    public int assistantGestureScenes = SettingsStore.DEFAULT_ASSISTANT_GESTURE_SCENES;
    public int assistantGestureDistanceDp = SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_DP;
    public int assistantGestureUpAngle = SettingsStore.DEFAULT_ASSISTANT_GESTURE_UP_ANGLE;
    public int assistantGestureDownAngle = SettingsStore.DEFAULT_ASSISTANT_GESTURE_DOWN_ANGLE;
    public int assistantGestureMinVerticalDp =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_MIN_VERTICAL_DP;
    public int assistantGestureTriggerMode = SettingsStore.DEFAULT_ASSISTANT_GESTURE_TRIGGER_MODE;
    public boolean assistantGestureDistanceSplitEnabled =
            SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED;
    public boolean assistantGestureFarEnabled;
    public int assistantGestureFarDistanceDp = SettingsStore.DEFAULT_ASSISTANT_GESTURE_FAR_DISTANCE_DP;
    public int assistantGestureLongDistanceDp = SettingsStore.DEFAULT_ASSISTANT_GESTURE_LONG_DISTANCE_DP;
    public boolean workspaceLinkEnabled = SettingsStore.DEFAULT_WORKSPACE_LINK_ENABLED;
    public boolean workspaceTileEnabled = SettingsStore.DEFAULT_WORKSPACE_TILE_ENABLED;
    public boolean weltWindowLinkEnabled = SettingsStore.DEFAULT_WELT_WINDOW_LINK_ENABLED;
    public int workspaceToolbarHeightDp = SettingsStore.DEFAULT_WORKSPACE_TOOLBAR_HEIGHT_DP;
    public int workspaceToolbarPositionDp = SettingsStore.DEFAULT_WORKSPACE_TOOLBAR_POSITION_DP;
    public boolean workspaceDefaultSidebarEnabled =
            SettingsStore.DEFAULT_WORKSPACE_DEFAULT_SIDEBAR_ENABLED;
    public int oneHandedWorkspaceToolbarHeightDp =
            SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP;
    public int oneHandedWorkspaceToolbarPositionDp =
            SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP;
    public boolean oneHandedWorkspaceDefaultSidebarEnabled =
            SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED;
    public int workspaceSidebarWidthPercent = SettingsStore.DEFAULT_WORKSPACE_SIDEBAR_WIDTH_PERCENT;
    public boolean workspaceFlowLoggingEnabled = SettingsStore.DEFAULT_WORKSPACE_FLOW_LOGGING_ENABLED;
    public int mbackLongTouchAction = SettingsStore.DEFAULT_MBACK_LONG_TOUCH_ACTION;
    public String mbackLongTouchIntentUri = SettingsStore.DEFAULT_MBACK_LONG_TOUCH_INTENT_URI;
    public int[][] cornerGestureActions = SettingsStore.readCornerGestureActions(null, true);
    public boolean cornerGestureSplitEnabled;
    public boolean cornerGestureFarEnabled;
    public int cornerGestureDistanceDp = SettingsStore.DEFAULT_CORNER_GESTURE_DISTANCE_DP;
    public int cornerGestureLongDistanceDp = SettingsStore.DEFAULT_CORNER_GESTURE_LONG_DISTANCE_DP;
    public int cornerGestureFarDistanceDp = SettingsStore.DEFAULT_CORNER_GESTURE_FAR_DISTANCE_DP;
    public boolean windowModeSideGestureEnabled = SettingsStore.DEFAULT_WINDOWMODE_SIDE_GESTURE_ENABLED;
    public boolean windowModeCustomizationEnabled =
            SettingsStore.DEFAULT_WINDOWMODE_CUSTOMIZATION_ENABLED;
    public boolean windowModeSideGesturePrewarmEnabled =
            SettingsStore.DEFAULT_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED;
    public boolean windowModeHoverFullscreenEnabled =
            SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED;
    public int windowModeHoverFullscreenTimeoutMs =
            SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS;
    public boolean windowModeTwoRingLauncherEnabled =
            SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED;
    public int windowModeTwoRingOuterAppCount =
            SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT;
    public int windowModeTwoRingInnerAppCount =
            SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT;
    public int windowModeTwoRingInnerIconScalePercent =
            SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT;
    public int windowModeTwoRingInnerRadiusPercent =
            SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT;
    public boolean windowModeRecentInnerRingEnabled =
            SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED;
    public int windowModeRecentInnerRingAppCount =
            SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT;
    public int windowModeRecentInnerRingIconScalePercent =
            SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT;
    public int windowModeRecentInnerRingRadiusPercent =
            SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT;
    public boolean carLinkExpandAppsEnabled = SettingsStore.DEFAULT_CARLINK_EXPAND_APPS_ENABLED;
    public boolean carLinkNeteaseColdStartFixEnabled =
            SettingsStore.DEFAULT_CARLINK_NETEASE_COLD_START_FIX_ENABLED;
    public boolean carLinkDayNightIsolationEnabled =
            SettingsStore.DEFAULT_CARLINK_DAY_NIGHT_ISOLATION_ENABLED;
    public boolean carLinkPeriodicRedrawDisabled =
            SettingsStore.DEFAULT_CARLINK_PERIODIC_REDRAW_DISABLED;
    public boolean carLinkTouchLogFilterEnabled =
            SettingsStore.DEFAULT_CARLINK_TOUCH_LOG_FILTER_ENABLED;
    public boolean carLinkTaskListenerCleanupEnabled =
            SettingsStore.DEFAULT_CARLINK_TASK_LISTENER_CLEANUP_ENABLED;
    public boolean mbackNavBarTransparent = SettingsStore.DEFAULT_MBACK_NAV_BAR_TRANSPARENT;
    public boolean mbackNavigationEnabled = SettingsStore.DEFAULT_MBACK_NAVIGATION_ENABLED;
    public boolean notificationAppIconEnabled = SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_ENABLED;
    public boolean anipIconEnabled = SettingsStore.DEFAULT_ANIP_ICON_ENABLED;
    public String anipIconMode = SettingsStore.DEFAULT_ANIP_ICON_MODE;

    /**
     * The persisted per-application ANIP overrides, or the empty default.
     *
     * <p>Lives here rather than in a helper class so callers do not need an extra indirection for a
     * single null check.
     */
    public String anipOverrides() {
        return anipIconMode == null ? SettingsStore.DEFAULT_ANIP_ICON_MODE : anipIconMode;
    }
    public int anipIconColorMode = SettingsStore.DEFAULT_ANIP_ICON_COLOR_MODE;
    public int notificationAppIconSizeDp = SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP;
    public int notificationAppIconPaddingDp = SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_PADDING_DP;
    public boolean notificationCardCornerRadiusEnabled =
            SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED;
    public int notificationCardCornerRadiusDp =
            SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_DP;
    public boolean launcherRecentsCardCornerRadiusEnabled =
            SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED;
    public int launcherRecentsCardCornerRadiusDp =
            SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP;
    public boolean launcherIosStackRecentsEnabled =
            SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_ENABLED;
    public boolean launcherIosStackRecentsBlurEnabled =
            SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED;
    public boolean launcherIosStackRecentsShadowEnabled =
            SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED;
    public boolean launcherIosStackRecentsClearAllButtonEnabled =
            SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED;
    public boolean launcherStackCurrentAppCentered =
            SettingsStore.DEFAULT_LAUNCHER_STACK_CURRENT_APP_CENTERED;
    public int launcherStackRightVisiblePercent = SettingsStore.DEFAULT_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT;
    public int launcherStackLeftMovePercent = SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_MOVE_PERCENT;
    public int launcherStackLeftRestInsetPercent = SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT;
    public int launcherStackMinScalePercent = SettingsStore.DEFAULT_LAUNCHER_STACK_MIN_SCALE_PERCENT;
    public int launcherStackScaleCurveX1Percent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT;
    public int launcherStackScaleCurveY1Percent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT;
    public int launcherStackScaleCurveX2Percent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT;
    public int launcherStackScaleCurveY2Percent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT;
    public int launcherStackMaxLayers = SettingsStore.DEFAULT_LAUNCHER_STACK_MAX_LAYERS;
    public int launcherStackEntryLiftPercent = SettingsStore.DEFAULT_LAUNCHER_STACK_ENTRY_LIFT_PERCENT;
    public int launcherStackEntryInitialSpreadPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT;
    public int launcherStackReleaseInitialSpreadPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT;
    public int launcherStackDesktopEntryVisibleCount =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT;
    public int launcherStackDesktopEntryAnchorIndex =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX;
    public int launcherStackGestureReleaseDurationMs =
            SettingsStore.DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS;
    public int launcherStackStableVisibleRadius =
            SettingsStore.DEFAULT_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS;
    public int launcherStackEntryLightRadius =
            SettingsStore.DEFAULT_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS;
    public int launcherStackGestureReleaseCoreRadius =
            SettingsStore.DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS;
    public int launcherStackAppFlowLightRadius =
            SettingsStore.DEFAULT_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS;
    public int launcherStackRightBaseSpeedupPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT;
    public int launcherStackRightSpeedupPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT;
    public int launcherStackHorizontalDragResistancePercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT;
    public int launcherStackHorizontalPageThresholdPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT;
    public int launcherStackHorizontalFlingVelocityDp =
            SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP;
    public int launcherStackHorizontalSnapDurationMs =
            SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS;
    public int launcherStackBlankExitScaleDeltaPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT;
    public int launcherStackBlankExitExtraTravelPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT;
    public int launcherStackTaskLaunchExtraWidthPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT;
    public int launcherStackDismissSuccessAnimMs =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS;
    public int launcherStackDismissCancelAnimMs =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS;
    public int launcherStackDismissRelayoutAnimMs =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS;
    public int launcherStackDismissDragRelayoutMaxPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT;
    public int launcherStackDismissSecondaryDominancePercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT;
    public int launcherStackDismissMinFlingVelocity =
            SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY;
    public int launcherStackMenuPullThresholdDp =
            SettingsStore.DEFAULT_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP;
    public int launcherStackContentMaxBlurDp = SettingsStore.DEFAULT_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP;
    public int launcherStackShadowElevationDp =
            SettingsStore.DEFAULT_LAUNCHER_STACK_SHADOW_ELEVATION_DP;
    public int launcherStackContentBlurStartAlphaPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT;
    public int launcherStackLeftFadeDistancePercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT;
    public int launcherStackTitleFadeDistancePercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT;
    public int launcherStackLeftReleaseAlphaThresholdPercent =
            SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT;
    public boolean launcherPageIndicatorSwipeEnabled =
            SettingsStore.DEFAULT_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED;
    public boolean launcherAppCloseAnyIconEnabled =
            SettingsStore.DEFAULT_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED;
    public boolean launcherAicyEntryEnabled = SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_ENABLED;
    public String launcherAicyEntryText = SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TEXT;
    public String launcherAicyEntryTarget = SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TARGET;
    public String launcherFolderBgColor = SettingsStore.DEFAULT_LAUNCHER_FOLDER_BG_COLOR;
    public boolean notificationSystemBlurOnlyEnabled =
            SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED;
    public int notificationSystemBlurCarrierColorMode =
            SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE;
    public String notificationSystemBlurLightColor =
            SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR;
    public String notificationSystemBlurDarkColor =
            SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR;
    public boolean notificationTextFollowStatusBarEnabled =
            SettingsStore.DEFAULT_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED;
    public boolean mbackHidePill = SettingsStore.DEFAULT_MBACK_HIDE_PILL;
    public int mbackInsetSize = SettingsStore.DEFAULT_MBACK_INSET_SIZE;
    public int mbackNavBarHeight = SettingsStore.DEFAULT_MBACK_NAV_BAR_HEIGHT;
    public int mbackPillLength = SettingsStore.DEFAULT_MBACK_PILL_LENGTH;
    public int mbackPillThickness = SettingsStore.DEFAULT_MBACK_PILL_THICKNESS;
    public boolean mbackPillInteractionSyncEnabled =
            SettingsStore.DEFAULT_MBACK_PILL_INTERACTION_SYNC_ENABLED;
    public boolean imeToolbarEnabled = SettingsStore.DEFAULT_IME_TOOLBAR_ENABLED;
    public boolean imeReplaceOriginalControlBar = SettingsStore.DEFAULT_IME_REPLACE_ORIGINAL_CONTROL_BAR;
    public boolean imeControlBarExpansionEnabled = SettingsStore.DEFAULT_IME_CONTROL_BAR_EXPANSION_ENABLED;
    public boolean imeVerificationCodeAutoCopyEnabled =
            SettingsStore.DEFAULT_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED;
    public String imeControlBarButtonSlots = SettingsStore.DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS;
    public String imeControlBarTextSlots = SettingsStore.DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS;
    public int imeControlBarIconScalePercent = SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_SCALE_PERCENT;
    public int imeControlBarIconAlphaPercent = SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_ALPHA_PERCENT;
    public int imeControlBarYOffsetTenthDp = SettingsStore.DEFAULT_IME_CONTROL_BAR_Y_OFFSET_DP * 10;
    public int imeControlBarLandscapeFloatingMode =
            SettingsStore.DEFAULT_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE;
    public boolean telephonyDebugEnabled = SettingsStore.DEFAULT_TELEPHONY_DEBUG_ENABLED;
    public boolean wifiPerfLoggingEnabled = SettingsStore.DEFAULT_WIFI_PERF_LOGGING_ENABLED;
    public boolean wifiSharePasswordEnabled = SettingsStore.DEFAULT_WIFI_SHARE_PASSWORD_ENABLED;
    public boolean oneMindPerfDisableEnabled = SettingsStore.DEFAULT_ONEMIND_PERF_DISABLE_ENABLED;
    public boolean mzSafeBackgroundOptimizationEnabled =
            SettingsStore.DEFAULT_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED;
    public boolean packageInstallerSafetyBypassEnabled =
            SettingsStore.DEFAULT_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED;
    public boolean packageInstallerDetailsEnabled =
            SettingsStore.DEFAULT_PACKAGE_INSTALLER_DETAILS_ENABLED;
    public boolean oneMindLogcatEnabled = SettingsStore.DEFAULT_ONEMIND_LOGCAT_ENABLED;
    public int telephonyDebugSimCount = SettingsStore.DEFAULT_TELEPHONY_DEBUG_SIM_COUNT;
    public int telephonyDebugDefaultDataSlot = SettingsStore.DEFAULT_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT;
    public int telephonyDebugSlot1NetworkProfile = SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE;
    public int telephonyDebugSlot1SignalLevel = SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL;
    public int telephonyDebugSlot2NetworkProfile = SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE;
    public int telephonyDebugSlot2SignalLevel = SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL;

    public boolean isRingerVectorIconEnabled(RingerIconLibrary.Target target) {
        if (target == null) {
            return false;
        }
        return switch (target) {
            case SILENT -> statusBarSilentVectorIconEnabled;
            case VIBRATE -> statusBarVibrateVectorIconEnabled;
            case ALARM -> statusBarAlarmVectorIconEnabled;
        };
    }

    // Flyme can construct this config before system_server initializes the default typeface.
    public BluetoothIconLibrary bluetoothIcons() {
        BluetoothIconLibrary icons = bluetoothIcons;
        if (icons == null) {
            icons = BluetoothIconLibrary.load(bluetoothIconLibrary, legacyBluetoothIconLibrary, null);
            bluetoothIcons = icons;
        }
        return icons;
    }

    public BatteryIconPack batteryIconPack() {
        BatteryIconPack pack = batteryIconPack;
        if (pack == null) {
            pack = BatteryIconLibrary.load(batteryIconLibrary, legacyBatteryIconStyle).selectedEntry().pack();
            batteryIconPack = pack;
        }
        return pack;
    }

    public SignalIconLibrary.Entry signalIconEntry() {
        SignalIconLibrary.Entry entry = signalIconEntry;
        if (entry == null) {
            entry = SignalIconLibrary.load(signalIconLibrary).selectedEntry();
            signalIconEntry = entry;
        }
        return entry;
    }

    public SignalIconPack signalIconPack() {
        return signalIconEntry().pack();
    }

    public WifiIconLibrary.Entry wifiIconEntry() {
        WifiIconLibrary.Entry entry = wifiIconEntry;
        if (entry == null) {
            entry = WifiIconLibrary.load(wifiIconLibrary).selectedEntry();
            wifiIconEntry = entry;
        }
        return entry;
    }

    public WifiIconPack wifiIconPack() {
        return wifiIconEntry().pack();
    }

    public static ModuleConfig load(Context context) {
        if (context != null) {
            rememberSystemUiContext(context);
        }
        ModuleConfig cached = activeConfig;
        if (cached != null) {
            return cached;
        }
        synchronized (CACHE_LOCK) {
            if (activeConfig != null) {
                return activeConfig;
            }
            activeConfig = new ModuleConfig();
            return activeConfig;
        }
    }

    public static void setConfigChangedCallback(Runnable callback) {
        configChangedCallback = callback;
    }

    public static ModuleConfig attachToModule(XposedModule module, boolean readNotificationRules) {
        synchronized (CACHE_LOCK) {
            if (startupConfig != null) {
                return startupConfig;
            }
            readsNotificationRules = readNotificationRules;
            try {
                remotePrefs = module.getRemotePreferences(SettingsStore.PREFS);
                I18n.updateLanguage(remotePrefs);
                if (SettingsStore.readBoolean(remotePrefs,
                        SettingsStore.KEY_ENABLED, SettingsStore.DEFAULT_ENABLED)) {
                    startupConfig = fromSharedPreferences(remotePrefs, null, readsNotificationRules);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Failed to obtain remote preferences from Xposed runtime", t);
            }
            if (startupConfig == null) {
                startupConfig = new ModuleConfig();
            }
            activeConfig = startupConfig;
            if (startupConfig.enabled) {
                try {
                    remotePrefs.registerOnSharedPreferenceChangeListener(REMOTE_PREFS_LISTENER);
                } catch (Throwable t) {
                    Log.w(TAG, "Failed to observe remote module preferences", t);
                }
            }
            return startupConfig;
        }
    }

    public static boolean areNotificationRulesEnabledForProcess() {
        ModuleConfig config = startupConfig;
        return config != null && readsNotificationRules && config.enabled && config.notificationRulesEnabled;
    }

    public boolean needsWorkspace() {
        return workspaceLinkEnabled || workspaceTileEnabled || usesOneHandedWorkspace()
                || hasGestureAction(SettingsStore.SIDE_GESTURE_ACTION_TASK_SCALE);
    }

    public record WorkspaceRegistration(boolean required, boolean oneHanded, boolean link) {}

    public static WorkspaceRegistration readWorkspaceRegistration(SharedPreferences prefs) {
        ModuleConfig config = new ModuleConfig();
        config.readGestureRegistrationSettings(prefs, null);
        return new WorkspaceRegistration(config.needsWorkspace(), config.usesOneHandedWorkspace(),
                config.workspaceLinkEnabled);
    }

    private boolean usesOneHandedWorkspace() {
        return oneHandedModeEnabled && oneHandedModeAction == SettingsStore.ONE_HANDED_MODE_ACTION_TASK_SCALE;
    }

    private void readGestureRegistrationSettings(SharedPreferences prefs, ModuleConfig startup) {
        workspaceLinkEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_WORKSPACE_LINK_ENABLED, SettingsStore.DEFAULT_WORKSPACE_LINK_ENABLED);
        workspaceTileEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_WORKSPACE_TILE_ENABLED, SettingsStore.DEFAULT_WORKSPACE_TILE_ENABLED);
        oneHandedModeEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_ONE_HANDED_MODE_ENABLED, SettingsStore.DEFAULT_ONE_HANDED_MODE_ENABLED);
        oneHandedModeAction = SettingsStore.normalizeOneHandedModeAction(SettingsStore.readInt(prefs,
                SettingsStore.KEY_ONE_HANDED_MODE_ACTION, SettingsStore.DEFAULT_ONE_HANDED_MODE_ACTION));
        assistantGestureEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_ASSISTANT_GESTURE_ENABLED, SettingsStore.DEFAULT_ASSISTANT_GESTURE_ENABLED);
        sideGestureMode = SettingsStore.readInt(prefs, SettingsStore.KEY_SIDE_GESTURE_MODE,
                SettingsStore.SIDE_GESTURE_MODE_DIRECTION) == SettingsStore.SIDE_GESTURE_MODE_FAN
                ? SettingsStore.SIDE_GESTURE_MODE_FAN : SettingsStore.SIDE_GESTURE_MODE_DIRECTION;
        sideGestureActions = SettingsStore.readSideGestureActions(prefs, true);
        sideGestureFanActions = SettingsStore.readSideGestureFanActions(prefs);
        assistantGestureDistanceSplitEnabled = startup == null ? SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED)
                : startup.assistantGestureDistanceSplitEnabled;
        assistantGestureFarEnabled = startup == null ? assistantGestureDistanceSplitEnabled
                && SettingsStore.readBoolean(prefs, SettingsStore.KEY_ASSISTANT_GESTURE_FAR_ENABLED, false)
                : startup.assistantGestureFarEnabled;
        windowModeSideGestureEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_WINDOWMODE_SIDE_GESTURE_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_SIDE_GESTURE_ENABLED);
        cornerGestureActions = SettingsStore.readCornerGestureActions(prefs, true);
        cornerGestureSplitEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_CORNER_GESTURE_SPLIT_ENABLED, false);
        cornerGestureFarEnabled = cornerGestureSplitEnabled
                && SettingsStore.readBoolean(prefs, SettingsStore.KEY_CORNER_GESTURE_FAR_ENABLED, false);
    }

    public static boolean hasGestureHookDependencies(int action) {
        ModuleConfig startup = startupConfig;
        if (startup == null || !startup.enabled) return false;
        return switch (action) {
            case SettingsStore.SIDE_GESTURE_ACTION_QUICK_TOOLS,
                 SettingsStore.SIDE_GESTURE_ACTION_WINDOWMODE_PANEL -> startup.hasGestureAction(action);
            case SettingsStore.SIDE_GESTURE_ACTION_TASK_SWITCHER -> startup.needsWorkspace()
                    || startup.hasGestureAction(action);
            case SettingsStore.SIDE_GESTURE_ACTION_END_CURRENT_TASK -> startup.needsWorkspace()
                    || startup.hasGestureAction(SettingsStore.SIDE_GESTURE_ACTION_TASK_SWITCHER)
                    || startup.hasGestureAction(action);
            default -> true;
        };
    }

    public boolean hasGestureAction(int action) {
        if (!assistantGestureEnabled) {
            return false;
        }
        boolean fan = sideGestureMode == SettingsStore.SIDE_GESTURE_MODE_FAN;
        int[][] actions = fan ? sideGestureFanActions : sideGestureActions;
        int tiers = fan ? actions.length
                : assistantGestureFarEnabled ? 3 : assistantGestureDistanceSplitEnabled ? 2 : 1;
        return containsGestureAction(actions, tiers, action)
                || (windowModeSideGestureEnabled && containsGestureAction(cornerGestureActions,
                cornerGestureFarEnabled ? 3 : cornerGestureSplitEnabled ? 2 : 1, action));
    }

    private static boolean containsGestureAction(int[][] actions, int tiers, int action) {
        for (int tier = 0; tier < tiers; tier++) {
            for (int configuredAction : actions[tier]) {
                if (configuredAction == action) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void rememberSystemUiContext(Context context) {
        if (context == null) {
            return;
        }
        I18n.initHost(context);
        if (systemUiContext != null) {
            return;
        }
        systemUiContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;
    }

    public static SharedPreferences getRemotePreferences() {
        return remotePrefs;
    }

    public static Context getSystemUiContext() {
        return systemUiContext;
    }

    public static ModuleConfig readDesiredHookSettings() {
        return fromSharedPreferences(remotePrefs, null, false);
    }

    private static ModuleConfig fromSharedPreferences(SharedPreferences prefs, ModuleConfig startup,
            boolean readNotificationRules) {
        if (prefs == null) {
            return null;
        }
        try {
            ModuleConfig config = new ModuleConfig();
            config.shareTargetsEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_SHARE_TARGETS_ENABLED, SettingsStore.DEFAULT_SHARE_TARGETS_ENABLED);
            config.shareTargetProfiles = ShareTargetProfiles.parse(
                    SettingsStore.readString(prefs, SettingsStore.KEY_SHARE_TARGET_PROFILES, ""));
            config.shareTargetRules = ShareTargetRules.parse(
                    SettingsStore.readString(prefs, SettingsStore.KEY_SHARE_TARGET_ORDER, ""),
                    SettingsStore.readString(prefs, SettingsStore.KEY_SHARE_HIDDEN_TARGETS, ""));
            config.openWithTargetsEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_OPEN_WITH_TARGETS_ENABLED,
                    SettingsStore.DEFAULT_OPEN_WITH_TARGETS_ENABLED);
            config.openWithTargetProfiles = OpenWithTargetProfiles.parse(
                    SettingsStore.readString(prefs, SettingsStore.KEY_OPEN_WITH_TARGET_PROFILES, ""));
            config.openWithTargetRules = ShareTargetRules.parse(
                    SettingsStore.readString(prefs, SettingsStore.KEY_OPEN_WITH_TARGET_ORDER, ""),
                    SettingsStore.readString(prefs, SettingsStore.KEY_OPEN_WITH_HIDDEN_TARGETS, ""));
            config.enabled = startup == null
                    ? SettingsStore.readBoolean(prefs, SettingsStore.KEY_ENABLED, SettingsStore.DEFAULT_ENABLED)
                    : startup.enabled;
            config.notificationRulesEnabled = startup == null
                    ? SettingsStore.readBoolean(prefs, SettingsStore.KEY_NOTIFICATION_RULES_ENABLED,
                            SettingsStore.DEFAULT_NOTIFICATION_RULES_ENABLED)
                    : startup.notificationRulesEnabled;
            if (readNotificationRules && config.enabled && config.notificationRulesEnabled) {
                config.notificationRules = NotificationRules.parseEnabled(
                        SettingsStore.readString(prefs, NotificationRules.KEY, ""));
            }
            config.statusBarDoubleTapLockEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED,
                    SettingsStore.DEFAULT_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED);
            config.hiddenStatusBarSlots = startup == null
                    ? StatusBarIconVisibility.readHiddenSlots(key -> SettingsStore.readBoolean(prefs, key, false))
                    : startup.hiddenStatusBarSlots;
            config.statusBarTintEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_STATUS_BAR_TINT_ENABLED, SettingsStore.DEFAULT_STATUS_BAR_TINT_ENABLED);
            config.statusBarSystemColorOpacityTenthPercent = Math.max(0, Math.min(1000,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT,
                            SettingsStore.DEFAULT_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT)));
            config.statusBarSilentVectorIconEnabled = SettingsStore.readRingerVectorIconEnabled(
                    prefs, SettingsStore.KEY_STATUS_BAR_SILENT_VECTOR_ICON_ENABLED);
            config.statusBarVibrateVectorIconEnabled = SettingsStore.readRingerVectorIconEnabled(
                    prefs, SettingsStore.KEY_STATUS_BAR_VIBRATE_VECTOR_ICON_ENABLED);
            config.statusBarAlarmVectorIconEnabled = SettingsStore.readRingerVectorIconEnabled(
                    prefs, SettingsStore.KEY_STATUS_BAR_ALARM_VECTOR_ICON_ENABLED);
            RingerIconLibrary.Entry silentIcon = RingerIconLibrary.load(prefs, true).selectedEntry();
            RingerIconLibrary.Entry vibrateIcon = RingerIconLibrary.load(prefs, false).selectedEntry();
            RingerIconLibrary.Entry alarmIcon = RingerIconLibrary.load(
                    prefs, RingerIconLibrary.Target.ALARM).selectedEntry();
            config.silentIconVector = silentIcon == null ? null : silentIcon.vector();
            config.vibrateIconVector = vibrateIcon == null ? null : vibrateIcon.vector();
            config.alarmIconVector = alarmIcon == null ? null : alarmIcon.vector();
            config.statusBarBluetoothVectorIconsEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
                    SettingsStore.DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED);
            config.bluetoothIconLibrary = SettingsStore.readString(prefs, SettingsStore.KEY_STATUS_BAR_BLUETOOTH_ICON_PACKS, "");
            if (config.bluetoothIconLibrary.isEmpty()) {
                config.legacyBluetoothIconLibrary = true;
                config.bluetoothIconLibrary = SettingsStore.readString(prefs, SettingsStore.KEY_STATUS_BAR_BLUETOOTH_ICON_LIBRARY, "");
            }
            config.hideIdleCameraCutout = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_HIDE_IDLE_CAMERA_CUTOUT, SettingsStore.DEFAULT_HIDE_IDLE_CAMERA_CUTOUT);
            config.controlCenterMaskEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_MASK_ENABLED,
                    SettingsStore.DEFAULT_CONTROL_CENTER_MASK_ENABLED);
            config.controlCenterMaskLightColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_MASK_LIGHT_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_COLOR);
            config.controlCenterMaskLightOpacityPercent = Math.max(0, Math.min(100,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT,
                            SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT)));
            config.controlCenterMaskDarkColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_MASK_DARK_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_COLOR);
            config.controlCenterMaskDarkOpacityPercent = Math.max(0, Math.min(100,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT,
                            SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT)));
            config.controlCenterTileBgEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_BG_ENABLED,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_ENABLED);
            config.controlCenterTileBgLightColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_BG_LIGHT_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_COLOR);
            config.controlCenterTileBgLightOpacityPercent = Math.max(0, Math.min(100,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT,
                            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT)));
            config.controlCenterTileBgDarkColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_BG_DARK_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_COLOR);
            config.controlCenterTileBgDarkOpacityPercent = Math.max(0, Math.min(100,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT,
                            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT)));
            config.controlCenterTileActiveEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_ENABLED,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_ENABLED);
            config.controlCenterTileActiveKeepSystemColor = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_KEEP_SYSTEM_COLOR);
            config.controlCenterTileActiveLightColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR);
            config.controlCenterTileActiveLightOpacityPercent = Math.max(0, Math.min(100,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT,
                            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT)));
            config.controlCenterTileActiveDarkColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR);
            config.controlCenterTileActiveDarkOpacityPercent = Math.max(0, Math.min(100,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT,
                            SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT)));
            config.controlCenterTileActiveBrightLightColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR);
            config.controlCenterTileActiveBrightDarkColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR);
            config.controlCenterTileActiveMobileLightColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR);
            config.controlCenterTileActiveMobileDarkColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR,
                    SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR);
            config.controlCenterSliderBgEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CONTROL_CENTER_SLIDER_BG_ENABLED,
                    SettingsStore.DEFAULT_CONTROL_CENTER_SLIDER_BG_ENABLED);
            for (int i = 0; i < config.statusBarTintModes.length; i++) {
                int mode = SettingsStore.readInt(prefs, SettingsStore.STATUS_BAR_TINT_KEYS[i], 0);
                config.statusBarTintModes[i] = mode == 1 || mode == 2 ? mode : 0;
            }
            config.batteryCodeDrawEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_BATTERY_CODE_DRAW_ENABLED,
                    SettingsStore.DEFAULT_BATTERY_CODE_DRAW_ENABLED);
            config.batteryChargingPowerEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_BATTERY_CHARGING_POWER_ENABLED,
                    SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_ENABLED);
            config.batteryPowerAlwaysEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_BATTERY_POWER_ALWAYS_ENABLED,
                    SettingsStore.DEFAULT_BATTERY_POWER_ALWAYS_ENABLED);
            config.batteryChargingPowerFontWeight = Math.max(100, Math.min(900,
                    SettingsStore.readInt(prefs, SettingsStore.KEY_BATTERY_CHARGING_POWER_FONT_WEIGHT,
                            SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_FONT_WEIGHT)));
            config.batteryChargingPowerTextSizeSp = Math.max(7, Math.min(14,
                    SettingsStore.readInt(prefs, SettingsStore.KEY_BATTERY_CHARGING_POWER_TEXT_SIZE_SP,
                            SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_TEXT_SIZE_SP)));
            config.circleAnimation = CircleBatteryAnimationConfig.load(prefs);
            config.cameraCircleBatteryEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_ENABLED,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED);
            config.cameraCircleBatteryHideIconEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED);
            // Legacy tint is consumed by animation migration; the fallback paint follows the new palette.
            config.cameraCircleBatteryTintEnabled =
                    config.circleAnimation.palette == CircleBatteryAnimationConfig.RAINBOW;
            config.cameraCircleBatteryTransparencyTenthPercent = Math.max(0, Math.min(1000,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT,
                            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT)));
            config.cameraCircleBatteryNormalLightColor = 0xFF000000 | SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR);
            config.cameraCircleBatteryNormalDarkColor = 0xFF000000 | SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR);
            config.cameraCircleBatteryChargingColor = 0xFF000000 | SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR);
            config.cameraCircleBatteryPowerSaveColor = 0xFF000000 | SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR);
            config.cameraCircleBatteryLowColor = 0xFF000000 | SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_LOW_COLOR,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_LOW_COLOR);
            config.cameraCircleBatteryRadiusPercent = Math.max(80, Math.min(200,
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT,
                            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT)));
            config.cameraCircleBatteryStrokePercent = Math.max(50, Math.min(300,
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT,
                            SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT)));
            config.cameraCircleBatteryXOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP * 100);
            config.cameraCircleBatteryYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP * 100);
            config.signalCodeDrawEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_SIGNAL_CODE_DRAW_ENABLED,
                    SettingsStore.DEFAULT_SIGNAL_CODE_DRAW_ENABLED);
            config.signalMobileTypeBadgeEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_ENABLED,
                    SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_ENABLED);
            config.signalMobileTypeBadge5gText = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT,
                    SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT);
            config.signalMobileTypeBadge5gaText = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT,
                    SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT);
            config.signalMobileTypeBadgeNon5gText = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT,
                    SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT);
            config.wifiCodeDrawEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WIFI_CODE_DRAW_ENABLED,
                    SettingsStore.DEFAULT_WIFI_CODE_DRAW_ENABLED);
            config.wifiIconStyle = WifiIconStyles.normalize(SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_WIFI_ICON_STYLE,
                    SettingsStore.DEFAULT_WIFI_ICON_STYLE));
            config.wifiBandCornerPercent = Math.max(0, Math.min(45, SettingsStore.readInt(
                    prefs, SettingsStore.KEY_WIFI_BAND_CORNER_PERCENT,
                    SettingsStore.DEFAULT_WIFI_BAND_CORNER_PERCENT)));
            config.wifiTipCornerPercent = Math.max(0, Math.min(30, SettingsStore.readInt(
                    prefs, SettingsStore.KEY_WIFI_TIP_CORNER_PERCENT,
                    SettingsStore.DEFAULT_WIFI_TIP_CORNER_PERCENT)));
            config.wifiBandGapPercent = Math.max(40, Math.min(120, SettingsStore.readInt(
                    prefs, SettingsStore.KEY_WIFI_BAND_GAP_PERCENT,
                    SettingsStore.DEFAULT_WIFI_BAND_GAP_PERCENT)));
            config.signalWifiSwapEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_SIGNAL_WIFI_SWAP_ENABLED,
                    SettingsStore.DEFAULT_SIGNAL_WIFI_SWAP_ENABLED);
            config.batteryLevelTextEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_BATTERY_LEVEL_TEXT_ENABLED,
                    SettingsStore.DEFAULT_BATTERY_LEVEL_TEXT_ENABLED);
            config.batteryHollowEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_BATTERY_HOLLOW_ENABLED,
                    SettingsStore.DEFAULT_BATTERY_HOLLOW_ENABLED);
            config.batteryHollowFillFollowsLevel = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL,
                    SettingsStore.DEFAULT_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL);
            config.batteryIconLibrary = SettingsStore.readString(prefs, SettingsStore.KEY_BATTERY_ICON_LIBRARY, "");
            config.signalIconLibrary = SettingsStore.readString(prefs, SettingsStore.KEY_SIGNAL_ICON_LIBRARY, "");
            config.wifiIconLibrary = SettingsStore.readString(prefs, SettingsStore.KEY_WIFI_ICON_LIBRARY, "");
            config.legacyBatteryIconStyle = SettingsStore.readInt(prefs, SettingsStore.KEY_BATTERY_ICON_STYLE, 0);
            config.statusBarIconScalePercent = SettingsStore.normalizeScalePercent(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_STATUS_BAR_ICON_SCALE_PERCENT,
                            SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT));
            config.batteryInnerTextScalePercent = SettingsStore.normalizeScalePercent(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_BATTERY_INNER_TEXT_SCALE_PERCENT,
                            SettingsStore.DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT));
            config.batteryIconYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_BATTERY_ICON_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_BATTERY_ICON_Y_OFFSET_DP * 10);
            config.batteryBoltYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_BATTERY_BOLT_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_BATTERY_BOLT_Y_OFFSET_DP * 10);
            config.signalSingleYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_SIGNAL_SINGLE_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_SIGNAL_SINGLE_Y_OFFSET_DP * 10);
            config.signalBadgeYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_SIGNAL_BADGE_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_SIGNAL_BADGE_Y_OFFSET_DP * 10);
            config.signalDualYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_SIGNAL_DUAL_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_SIGNAL_DUAL_Y_OFFSET_DP * 10);
            config.signalBar1HeightPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs, SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT, SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT)));
            config.signalBar2HeightPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs, SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT, SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT)));
            config.signalBar3HeightPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs, SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT, SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT)));
            config.signalBarCornerRadiusPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs, SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT, SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT)));
            config.signalDotCornerRadiusPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs, SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT, SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT)));
            config.wifiYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_WIFI_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_WIFI_Y_OFFSET_DP * 10);
            config.clockRightPaddingOffsetTenthDp =
                    SettingsStore.normalizeClockRightPaddingOffsetTenthDp(
                            SettingsStore.readPositionOffsetTenthDp(
                                    prefs,
                                    SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP,
                                    SettingsStore.DEFAULT_CLOCK_RIGHT_PADDING_OFFSET_DP * 10));
            config.connectionRateThresholdEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED,
                    SettingsStore.DEFAULT_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED);
            config.connectionRateShowThresholdKb = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_CONNECTION_RATE_SHOW_THRESHOLD_KB,
                    SettingsStore.DEFAULT_CONNECTION_RATE_SHOW_THRESHOLD_KB);
            config.connectionRateHideThresholdKb = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_CONNECTION_RATE_HIDE_THRESHOLD_KB,
                    SettingsStore.DEFAULT_CONNECTION_RATE_HIDE_THRESHOLD_KB);
            config.connectionRateShowSampleCount = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_CONNECTION_RATE_SHOW_SAMPLE_COUNT,
                    SettingsStore.DEFAULT_CONNECTION_RATE_SHOW_SAMPLE_COUNT);
            config.connectionRateHideSampleCount = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_CONNECTION_RATE_HIDE_SAMPLE_COUNT,
                    SettingsStore.DEFAULT_CONNECTION_RATE_HIDE_SAMPLE_COUNT);
            config.clockCustomFormat = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_CLOCK_CUSTOM_FORMAT,
                    SettingsStore.DEFAULT_CLOCK_CUSTOM_FORMAT);
            config.lockscreenCarrierText = SettingsStore.readString(
                    prefs, SettingsStore.KEY_CLOCK_LOCKSCREEN_CARRIER_TEXT, "").trim();
            config.controlCenterClockSecondsEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED,
                    SettingsStore.DEFAULT_CONTROL_CENTER_CLOCK_SECONDS_ENABLED);
            config.clockBoldEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CLOCK_BOLD_ENABLED,
                    SettingsStore.DEFAULT_CLOCK_BOLD_ENABLED);
            config.clockFontWeight = Math.max(100, Math.min(900,
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_CLOCK_FONT_WEIGHT,
                            SettingsStore.DEFAULT_CLOCK_FONT_WEIGHT)));
            config.clockAndCarrierTextSizePercent = SettingsStore.normalizeScalePercent(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT,
                            SettingsStore.DEFAULT_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT));
            config.lockscreenCanvasClockEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED,
                    SettingsStore.DEFAULT_LOCKSCREEN_CANVAS_CLOCK_ENABLED);
            config.clockDetailPopupEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CLOCK_DETAIL_POPUP_ENABLED,
                    SettingsStore.DEFAULT_CLOCK_DETAIL_POPUP_ENABLED);
            config.clockDetailLunarDateEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CLOCK_DETAIL_LUNAR_DATE_ENABLED,
                    SettingsStore.DEFAULT_CLOCK_DETAIL_LUNAR_DATE_ENABLED);
            config.clockDetailActionGridEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CLOCK_DETAIL_ACTION_GRID_ENABLED,
                    SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ENABLED);
            config.clockDetailActionGridItemsJson = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON,
                    SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON);
            config.clockDetailAssistantActionCacheJson = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON,
                    SettingsStore.DEFAULT_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON);
            config.mbackLongTouchIntentEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_MBACK_LONG_TOUCH_URL_ENABLED,
                    SettingsStore.DEFAULT_MBACK_LONG_TOUCH_URL_ENABLED);
            config.assistantBackgroundImage = SettingsStore.readString(prefs,
                    SettingsStore.KEY_ASSISTANT_BACKGROUND_IMAGE, "");
            config.assistantBackgroundForegroundMode = SettingsStore.normalizeAssistantForegroundMode(
                    SettingsStore.readInt(prefs, SettingsStore.KEY_ASSISTANT_BACKGROUND_FOREGROUND_MODE,
                            SettingsStore.ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR));
            config.assistantBackgroundCustom = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_ASSISTANT_BACKGROUND_CUSTOM, false);
            config.assistantBackgroundBlur = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_ASSISTANT_BACKGROUND_BLUR, SettingsStore.DEFAULT_ASSISTANT_BACKGROUND_BLUR);
            config.readGestureRegistrationSettings(prefs, startup);
            config.launcherSideGestureEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_LAUNCHER_SIDE_GESTURE_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_SIDE_GESTURE_ENABLED);
            config.sideBackAnimationStyle = SettingsStore.normalizeSideBackAnimationStyle(
                    SettingsStore.readInt(prefs, SettingsStore.KEY_SIDE_BACK_ANIMATION_STYLE,
                            SettingsStore.DEFAULT_SIDE_BACK_ANIMATION_STYLE));
            config.sideBackArrowLengthDp = Math.max(3, Math.min(20, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_LENGTH_DP,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_LENGTH_DP)));
            config.sideBackArrowStrokeDp = Math.max(1, Math.min(8, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_STROKE_DP,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_STROKE_DP)));
            config.sideBackArrowOpeningAngle = Math.max(40, Math.min(140, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_OPENING_ANGLE,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_OPENING_ANGLE)));
            config.sideBackArrowEdgeOffsetDp = Math.max(0, Math.min(48, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_EDGE_OFFSET_DP,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_EDGE_OFFSET_DP)));
            config.sideBackArrowLongExtraDistanceDp = Math.max(0, Math.min(80,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP,
                            SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP)));
            config.sideBackArrowAnimationDurationMs = Math.max(80, Math.min(500,
                    SettingsStore.readInt(prefs,
                            SettingsStore.KEY_SIDE_BACK_ARROW_ANIMATION_DURATION_MS,
                            SettingsStore.DEFAULT_SIDE_BACK_ARROW_ANIMATION_DURATION_MS)));
            config.sideBackArrowShortColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_SHORT_COLOR,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_SHORT_COLOR);
            config.sideBackArrowLongColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_LONG_COLOR,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_COLOR);
            config.sideBackArrowShortOutlineColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR);
            config.sideBackArrowLongOutlineColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR,
                    SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR);
            config.assistantGesturePreviewEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_PREVIEW_ENABLED,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_PREVIEW_ENABLED);
            config.assistantGestureIconPreviewEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED);
            config.assistantGestureZoneOverlayEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED);
            config.assistantGestureZoneRadiusDp = Math.max(40, Math.min(240, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_RADIUS_DP,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_RADIUS_DP)));
            config.assistantGestureZoneCorePercent = Math.max(0, Math.min(95, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_CORE_PERCENT,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_CORE_PERCENT)));
            config.assistantGestureZoneFillOpacityPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT)));
            config.assistantGestureZoneStrokeOpacityPercent = Math.max(0, Math.min(100, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT)));
            config.assistantGestureZoneStrokeWidthTenthDp = Math.max(0, Math.min(50, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP)));
            config.assistantGestureZoneFadeInMs = Math.max(0, Math.min(500, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FADE_IN_MS,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_IN_MS)));
            config.assistantGestureZoneFadeOutMs = Math.max(0, Math.min(500, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS)));
            config.assistantGestureZoneShortColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_SHORT_COLOR,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_COLOR);
            config.assistantGestureZoneLongColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_LONG_COLOR,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_COLOR);
            config.assistantGestureZoneFarColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FAR_COLOR,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_COLOR);
            config.assistantGestureZoneShortStrokeColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR);
            config.assistantGestureZoneLongStrokeColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR);
            config.assistantGestureZoneFarStrokeColor = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR);
            for (int side = 0; side < 2; side++) {
                config.sideGestureFanShortBoundaries[side] = SettingsStore.readSideGestureFanBoundaries(prefs,
                        SettingsStore.SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[side],
                        new int[]{SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_1,
                                SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_2});
                config.sideGestureFanLongBoundaries[side] = SettingsStore.readSideGestureFanBoundaries(prefs,
                        SettingsStore.SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[side],
                        new int[]{SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_1,
                                SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_2,
                                SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_3,
                                SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_4});
            }
            config.sideGestureFanCornerDistanceDp = Math.max(0, Math.min(240,
                    SettingsStore.readInt(prefs, SettingsStore.KEY_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP,
                            SettingsStore.DEFAULT_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP)));
            config.sideGestureTargetApp = SettingsStore.readString(prefs,
                    SettingsStore.KEY_SIDE_GESTURE_TARGET_APP, "");
            config.sideGestureTargetActivity = SettingsStore.readString(prefs,
                    SettingsStore.KEY_SIDE_GESTURE_TARGET_ACTIVITY, "");
            config.sideGestureTargetIntentUri = SettingsStore.readString(prefs,
                    SettingsStore.KEY_SIDE_GESTURE_TARGET_INTENT_URI, "");
            config.sideGestureTargetSchemeUrl = SettingsStore.readString(prefs,
                    SettingsStore.KEY_SIDE_GESTURE_TARGET_SCHEME_URL, "");
            config.sideGestureTargetsJson = SideGestureTargetStore.readRaw(prefs);
            config.assistantGestureScenes = SettingsStore.normalizeAssistantGestureScenes(SettingsStore.readInt(prefs,
                    SettingsStore.KEY_ASSISTANT_GESTURE_SCENES, SettingsStore.DEFAULT_ASSISTANT_GESTURE_SCENES));
            config.assistantGestureDistanceDp = Math.max(
                    SettingsStore.MIN_ASSISTANT_GESTURE_DISTANCE_DP,
                    Math.min(SettingsStore.MAX_ASSISTANT_GESTURE_DISTANCE_DP, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_DP,
                            SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_DP)));
            config.assistantGestureUpAngle = Math.max(
                    SettingsStore.MIN_ASSISTANT_GESTURE_ANGLE,
                    Math.min(SettingsStore.MAX_ASSISTANT_GESTURE_ANGLE, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_ASSISTANT_GESTURE_UP_ANGLE,
                            SettingsStore.DEFAULT_ASSISTANT_GESTURE_UP_ANGLE)));
            config.assistantGestureDownAngle = Math.max(
                    SettingsStore.MIN_ASSISTANT_GESTURE_ANGLE,
                    Math.min(SettingsStore.MAX_ASSISTANT_GESTURE_ANGLE, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_ASSISTANT_GESTURE_DOWN_ANGLE,
                            SettingsStore.DEFAULT_ASSISTANT_GESTURE_DOWN_ANGLE)));
            config.assistantGestureMinVerticalDp = Math.max(
                    SettingsStore.MIN_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                    Math.min(SettingsStore.MAX_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                            SettingsStore.readInt(prefs,
                                    SettingsStore.KEY_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_MIN_VERTICAL_DP)));
            config.assistantGestureTriggerMode = SettingsStore.normalizeAssistantGestureTriggerMode(
                    SettingsStore.readInt(prefs, SettingsStore.KEY_ASSISTANT_GESTURE_TRIGGER_MODE,
                            SettingsStore.DEFAULT_ASSISTANT_GESTURE_TRIGGER_MODE));
            config.assistantGestureLongDistanceDp = Math.max(
                    SettingsStore.MIN_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                    Math.min(SettingsStore.MAX_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                            SettingsStore.readInt(prefs, SettingsStore.KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_LONG_DISTANCE_DP)));
            if (config.assistantGestureFarEnabled) {
                config.assistantGestureLongDistanceDp = Math.max(config.assistantGestureDistanceDp + 1,
                        config.assistantGestureLongDistanceDp);
                config.assistantGestureFarDistanceDp = SettingsStore.readSideGestureFarDistance(
                        prefs, config.assistantGestureLongDistanceDp);
            }
            config.workspaceToolbarHeightDp = Math.max(
                    SettingsStore.MIN_WORKSPACE_TOOLBAR_HEIGHT_DP,
                    Math.min(SettingsStore.MAX_WORKSPACE_TOOLBAR_HEIGHT_DP, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_WORKSPACE_TOOLBAR_HEIGHT_DP,
                            SettingsStore.DEFAULT_WORKSPACE_TOOLBAR_HEIGHT_DP)));
            config.workspaceToolbarPositionDp = Math.max(
                    SettingsStore.MIN_WORKSPACE_TOOLBAR_POSITION_DP,
                    Math.min(SettingsStore.MAX_WORKSPACE_TOOLBAR_POSITION_DP, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_WORKSPACE_TOOLBAR_POSITION_DP,
                            SettingsStore.DEFAULT_WORKSPACE_TOOLBAR_POSITION_DP)));
            config.workspaceDefaultSidebarEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WORKSPACE_DEFAULT_SIDEBAR_ENABLED,
                    SettingsStore.DEFAULT_WORKSPACE_DEFAULT_SIDEBAR_ENABLED);
            config.oneHandedWorkspaceToolbarHeightDp = Math.max(
                    SettingsStore.MIN_WORKSPACE_TOOLBAR_HEIGHT_DP,
                    Math.min(SettingsStore.MAX_WORKSPACE_TOOLBAR_HEIGHT_DP, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP,
                            SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP)));
            config.oneHandedWorkspaceToolbarPositionDp = Math.max(
                    SettingsStore.MIN_WORKSPACE_TOOLBAR_POSITION_DP,
                    Math.min(SettingsStore.MAX_WORKSPACE_TOOLBAR_POSITION_DP, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP,
                            SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_POSITION_DP)));
            config.oneHandedWorkspaceDefaultSidebarEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED,
                    SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED);
            config.workspaceSidebarWidthPercent = Math.max(
                    SettingsStore.MIN_WORKSPACE_SIDEBAR_WIDTH_PERCENT,
                    Math.min(SettingsStore.MAX_WORKSPACE_SIDEBAR_WIDTH_PERCENT,
                            SettingsStore.readInt(prefs, SettingsStore.KEY_WORKSPACE_SIDEBAR_WIDTH_PERCENT,
                                    SettingsStore.DEFAULT_WORKSPACE_SIDEBAR_WIDTH_PERCENT)));
            config.mbackLongTouchAction = SettingsStore.normalizeMBackLongTouchAction(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_MBACK_LONG_TOUCH_ACTION,
                            SettingsStore.DEFAULT_MBACK_LONG_TOUCH_ACTION));
            config.mbackLongTouchIntentUri = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_MBACK_LONG_TOUCH_INTENT_URI,
                    SettingsStore.DEFAULT_MBACK_LONG_TOUCH_INTENT_URI);
            config.windowModeCustomizationEnabled = SettingsStore.readWindowModeCustomizationEnabled(prefs);
            config.cornerGestureDistanceDp = Math.max(0, Math.min(240, SettingsStore.readInt(prefs,
                    SettingsStore.KEY_CORNER_GESTURE_DISTANCE_DP,
                    SettingsStore.DEFAULT_CORNER_GESTURE_DISTANCE_DP)));
            config.cornerGestureLongDistanceDp = Math.max(config.cornerGestureDistanceDp + 1,
                    Math.min(480, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CORNER_GESTURE_LONG_DISTANCE_DP,
                            SettingsStore.DEFAULT_CORNER_GESTURE_LONG_DISTANCE_DP)));
            config.cornerGestureFarDistanceDp = Math.max(config.cornerGestureLongDistanceDp + 1,
                    Math.min(720, SettingsStore.readInt(prefs,
                            SettingsStore.KEY_CORNER_GESTURE_FAR_DISTANCE_DP,
                            SettingsStore.DEFAULT_CORNER_GESTURE_FAR_DISTANCE_DP)));
            config.windowModeSideGesturePrewarmEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED,
                    SettingsStore.DEFAULT_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED);
            config.windowModeHoverFullscreenEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED,
                    SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED);
            config.windowModeHoverFullscreenTimeoutMs =
                    SettingsStore.normalizeWindowModeHoverFullscreenTimeoutMs(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS,
                                    SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS));
            config.windowModeTwoRingLauncherEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED,
                    SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED);
            config.windowModeTwoRingOuterAppCount =
                    SettingsStore.normalizeWindowModeTwoRingOuterAppCount(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_TWO_RING_OUTER_APP_COUNT,
                                    SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT));
            config.windowModeTwoRingInnerAppCount =
                    SettingsStore.normalizeWindowModeTwoRingInnerAppCount(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_TWO_RING_INNER_APP_COUNT,
                                    SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT));
            config.windowModeTwoRingInnerIconScalePercent =
                    SettingsStore.normalizeWindowModeTwoRingInnerIconScalePercent(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT,
                                    SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT));
            config.windowModeTwoRingInnerRadiusPercent =
                    SettingsStore.normalizeWindowModeTwoRingInnerRadiusPercent(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT,
                                    SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT));
            config.windowModeRecentInnerRingEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED,
                    SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED);
            config.windowModeRecentInnerRingAppCount =
                    SettingsStore.normalizeWindowModeRecentInnerRingAppCount(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_APP_COUNT,
                                    SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT));
            config.windowModeRecentInnerRingIconScalePercent =
                    SettingsStore.normalizeWindowModeRecentInnerRingIconScalePercent(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT,
                                    SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT));
            config.windowModeRecentInnerRingRadiusPercent =
                    SettingsStore.normalizeWindowModeRecentInnerRingRadiusPercent(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT,
                                    SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT));
            config.carLinkExpandAppsEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CARLINK_EXPAND_APPS_ENABLED,
                    SettingsStore.DEFAULT_CARLINK_EXPAND_APPS_ENABLED);
            config.carLinkNeteaseColdStartFixEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CARLINK_NETEASE_COLD_START_FIX_ENABLED,
                    SettingsStore.DEFAULT_CARLINK_NETEASE_COLD_START_FIX_ENABLED);
            config.carLinkDayNightIsolationEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CARLINK_DAY_NIGHT_ISOLATION_ENABLED,
                    SettingsStore.DEFAULT_CARLINK_DAY_NIGHT_ISOLATION_ENABLED);
            config.carLinkPeriodicRedrawDisabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CARLINK_PERIODIC_REDRAW_DISABLED,
                    SettingsStore.DEFAULT_CARLINK_PERIODIC_REDRAW_DISABLED);
            config.carLinkTouchLogFilterEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CARLINK_TOUCH_LOG_FILTER_ENABLED,
                    SettingsStore.DEFAULT_CARLINK_TOUCH_LOG_FILTER_ENABLED);
            config.carLinkTaskListenerCleanupEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_CARLINK_TASK_LISTENER_CLEANUP_ENABLED,
                    SettingsStore.DEFAULT_CARLINK_TASK_LISTENER_CLEANUP_ENABLED);
            config.mbackNavBarTransparent = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_MBACK_NAV_BAR_TRANSPARENT,
                    SettingsStore.DEFAULT_MBACK_NAV_BAR_TRANSPARENT);
            config.mbackNavigationEnabled = SettingsStore.readMBackNavigationEnabled(prefs);
            config.notificationAppIconEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_NOTIFICATION_APP_ICON_ENABLED,
                    SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_ENABLED);
            config.anipIconEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_ANIP_ICON_ENABLED,
                    SettingsStore.DEFAULT_ANIP_ICON_ENABLED);
            config.anipIconMode = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_ANIP_ICON_MODE,
                    SettingsStore.DEFAULT_ANIP_ICON_MODE);
            config.anipIconColorMode = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_ANIP_ICON_COLOR_MODE,
                    SettingsStore.DEFAULT_ANIP_ICON_COLOR_MODE);
            config.notificationAppIconSizeDp = SettingsStore.normalizeNotificationAppIconSizeDp(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_NOTIFICATION_APP_ICON_SIZE_DP,
                            SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP));
            config.notificationAppIconPaddingDp = SettingsStore.normalizeNotificationAppIconPaddingDp(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_NOTIFICATION_APP_ICON_PADDING_DP,
                            SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_PADDING_DP));
            config.notificationCardCornerRadiusEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED,
                    SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED);
            config.notificationCardCornerRadiusDp = SettingsStore.normalizeCardCornerRadiusDp(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_NOTIFICATION_CARD_CORNER_RADIUS_DP,
                            SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_DP));
            config.launcherRecentsCardCornerRadiusEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED);
            config.launcherRecentsCardCornerRadiusDp = SettingsStore.normalizeCardCornerRadiusDp(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP,
                            SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP));
            config.launcherIosStackRecentsEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_ENABLED);
            config.launcherIosStackRecentsBlurEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED);
            config.launcherIosStackRecentsShadowEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED);
            config.launcherIosStackRecentsClearAllButtonEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED);
            config.launcherStackCurrentAppCentered = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_CURRENT_APP_CENTERED);
            config.launcherStackRightVisiblePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT);
            config.launcherStackLeftMovePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT);
            config.launcherStackLeftRestInsetPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT);
            config.launcherStackMinScalePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT);
            config.launcherStackScaleCurveX1Percent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT);
            config.launcherStackScaleCurveY1Percent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT);
            config.launcherStackScaleCurveX2Percent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT);
            config.launcherStackScaleCurveY2Percent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT);
            config.launcherStackMaxLayers = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_MAX_LAYERS);
            config.launcherStackEntryLiftPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT);
            config.launcherStackEntryInitialSpreadPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT);
            config.launcherStackReleaseInitialSpreadPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT);
            config.launcherStackDesktopEntryVisibleCount = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT);
            config.launcherStackDesktopEntryAnchorIndex = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX);
            config.launcherStackGestureReleaseDurationMs = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS);
            config.launcherStackStableVisibleRadius = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS);
            config.launcherStackEntryLightRadius = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS);
            config.launcherStackGestureReleaseCoreRadius = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS);
            config.launcherStackAppFlowLightRadius = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS);
            config.launcherStackRightBaseSpeedupPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT);
            config.launcherStackRightSpeedupPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT);
            config.launcherStackHorizontalDragResistancePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT);
            config.launcherStackHorizontalPageThresholdPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT);
            config.launcherStackHorizontalFlingVelocityDp = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP);
            config.launcherStackHorizontalSnapDurationMs = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS);
            config.launcherStackBlankExitScaleDeltaPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT);
            config.launcherStackBlankExitExtraTravelPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT);
            config.launcherStackTaskLaunchExtraWidthPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT);
            config.launcherStackDismissSuccessAnimMs = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS);
            config.launcherStackDismissCancelAnimMs = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS);
            config.launcherStackDismissRelayoutAnimMs = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS);
            config.launcherStackDismissDragRelayoutMaxPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT);
            config.launcherStackDismissSecondaryDominancePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT);
            config.launcherStackDismissMinFlingVelocity = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY);
            config.launcherStackMenuPullThresholdDp = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP);
            config.launcherStackContentMaxBlurDp = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP);
            config.launcherStackShadowElevationDp = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP);
            config.launcherStackContentBlurStartAlphaPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT);
            config.launcherStackLeftFadeDistancePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT);
            config.launcherStackTitleFadeDistancePercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT);
            config.launcherStackLeftReleaseAlphaThresholdPercent = readLauncherStackParameter(
                    prefs, SettingsStore.KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT);
            config.launcherPageIndicatorSwipeEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED);
            config.launcherAppCloseAnyIconEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED);
            config.launcherAicyEntryEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_AICY_ENTRY_ENABLED,
                    SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_ENABLED);
            config.launcherAicyEntryText = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_AICY_ENTRY_TEXT,
                    SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TEXT);
            config.launcherAicyEntryTarget = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_LAUNCHER_AICY_ENTRY_TARGET,
                    SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TARGET);
            config.launcherFolderBgColor = SettingsStore.normalizeColorString(
                    SettingsStore.readString(
                            prefs,
                            SettingsStore.KEY_LAUNCHER_FOLDER_BG_COLOR,
                            SettingsStore.DEFAULT_LAUNCHER_FOLDER_BG_COLOR));
            config.notificationSystemBlurOnlyEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED,
                    SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED);
            config.notificationSystemBlurCarrierColorMode = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE,
                    SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE);
            config.notificationSystemBlurLightColor = SettingsStore.normalizeColorString(
                    SettingsStore.readString(
                            prefs,
                            SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR,
                            SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR));
            config.notificationSystemBlurDarkColor = SettingsStore.normalizeColorString(
                    SettingsStore.readString(
                            prefs,
                            SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR,
                            SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR));
            config.notificationTextFollowStatusBarEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED,
                    SettingsStore.DEFAULT_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED);
            config.mbackHidePill = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_MBACK_HIDE_PILL,
                    SettingsStore.DEFAULT_MBACK_HIDE_PILL);
            config.mbackInsetSize = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_MBACK_INSET_SIZE,
                    SettingsStore.DEFAULT_MBACK_INSET_SIZE);
            config.mbackNavBarHeight = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_MBACK_NAV_BAR_HEIGHT,
                    SettingsStore.DEFAULT_MBACK_NAV_BAR_HEIGHT);
            config.mbackPillLength = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_MBACK_PILL_LENGTH,
                    SettingsStore.DEFAULT_MBACK_PILL_LENGTH);
            config.mbackPillThickness = SettingsStore.readInt(
                    prefs,
                    SettingsStore.KEY_MBACK_PILL_THICKNESS,
                    SettingsStore.DEFAULT_MBACK_PILL_THICKNESS);
            config.mbackPillInteractionSyncEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_MBACK_PILL_INTERACTION_SYNC_ENABLED,
                    SettingsStore.DEFAULT_MBACK_PILL_INTERACTION_SYNC_ENABLED);
            config.imeToolbarEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_IME_TOOLBAR_ENABLED,
                    SettingsStore.DEFAULT_IME_TOOLBAR_ENABLED);
            config.weltWindowLinkEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_WELT_WINDOW_LINK_ENABLED, SettingsStore.DEFAULT_WELT_WINDOW_LINK_ENABLED);
            config.imeReplaceOriginalControlBar = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_IME_REPLACE_ORIGINAL_CONTROL_BAR,
                    SettingsStore.DEFAULT_IME_REPLACE_ORIGINAL_CONTROL_BAR);
            config.imeControlBarExpansionEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_IME_CONTROL_BAR_EXPANSION_ENABLED,
                    SettingsStore.DEFAULT_IME_CONTROL_BAR_EXPANSION_ENABLED);
            config.imeVerificationCodeAutoCopyEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED,
                    SettingsStore.DEFAULT_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED);
            config.imeControlBarButtonSlots = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_IME_CONTROL_BAR_BUTTON_SLOTS,
                    SettingsStore.DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS);
            config.imeControlBarTextSlots = SettingsStore.readString(
                    prefs,
                    SettingsStore.KEY_IME_CONTROL_BAR_TEXT_SLOTS,
                    SettingsStore.DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS);
            config.imeControlBarIconScalePercent = SettingsStore.normalizeImeControlBarIconScalePercent(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_IME_CONTROL_BAR_ICON_SCALE_PERCENT,
                            SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_SCALE_PERCENT));
            config.imeControlBarIconAlphaPercent = SettingsStore.normalizeImeControlBarIconAlphaPercent(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_IME_CONTROL_BAR_ICON_ALPHA_PERCENT,
                            SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_ALPHA_PERCENT));
            config.imeControlBarYOffsetTenthDp = SettingsStore.readPositionOffsetTenthDp(
                    prefs,
                    SettingsStore.KEY_IME_CONTROL_BAR_Y_OFFSET_DP,
                    SettingsStore.DEFAULT_IME_CONTROL_BAR_Y_OFFSET_DP * 10);
            config.imeControlBarLandscapeFloatingMode =
                    SettingsStore.normalizeImeControlBarLandscapeFloatingMode(
                            SettingsStore.readInt(
                                    prefs,
                                    SettingsStore.KEY_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE,
                                    SettingsStore.DEFAULT_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE));
            config.telephonyDebugEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_TELEPHONY_DEBUG_ENABLED,
                    SettingsStore.DEFAULT_TELEPHONY_DEBUG_ENABLED);
            config.wifiPerfLoggingEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WIFI_PERF_LOGGING_ENABLED,
                    SettingsStore.DEFAULT_WIFI_PERF_LOGGING_ENABLED);
            config.wifiSharePasswordEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WIFI_SHARE_PASSWORD_ENABLED,
                    SettingsStore.DEFAULT_WIFI_SHARE_PASSWORD_ENABLED);
            config.workspaceFlowLoggingEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_WORKSPACE_FLOW_LOGGING_ENABLED,
                    SettingsStore.DEFAULT_WORKSPACE_FLOW_LOGGING_ENABLED);
            config.oneMindPerfDisableEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_ONEMIND_PERF_DISABLE_ENABLED,
                    SettingsStore.DEFAULT_ONEMIND_PERF_DISABLE_ENABLED);
            config.mzSafeBackgroundOptimizationEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED,
                    SettingsStore.DEFAULT_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED);
            config.packageInstallerSafetyBypassEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED,
                    SettingsStore.DEFAULT_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED);
            config.packageInstallerDetailsEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_PACKAGE_INSTALLER_DETAILS_ENABLED,
                    SettingsStore.DEFAULT_PACKAGE_INSTALLER_DETAILS_ENABLED);
            config.oneMindLogcatEnabled = SettingsStore.readBoolean(
                    prefs,
                    SettingsStore.KEY_ONEMIND_LOGCAT_ENABLED,
                    SettingsStore.DEFAULT_ONEMIND_LOGCAT_ENABLED);
            config.telephonyDebugSimCount = SettingsStore.normalizeTelephonyDebugSimCount(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_TELEPHONY_DEBUG_SIM_COUNT,
                            SettingsStore.DEFAULT_TELEPHONY_DEBUG_SIM_COUNT));
            config.telephonyDebugDefaultDataSlot = SettingsStore.normalizeTelephonyDebugDefaultDataSlot(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT,
                            SettingsStore.DEFAULT_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT));
            config.telephonyDebugSlot1NetworkProfile = SettingsStore.normalizeTelephonyDebugNetworkProfile(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE,
                            SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE));
            config.telephonyDebugSlot1SignalLevel = SettingsStore.normalizeTelephonyDebugSignalLevel(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL,
                            SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL));
            config.telephonyDebugSlot2NetworkProfile = SettingsStore.normalizeTelephonyDebugNetworkProfile(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE,
                            SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE));
            config.telephonyDebugSlot2SignalLevel = SettingsStore.normalizeTelephonyDebugSignalLevel(
                    SettingsStore.readInt(
                            prefs,
                            SettingsStore.KEY_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL,
                            SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL));
            if (startup != null) {
                config.applyStartupHookSettings(startup);
            }
            return config;
        } catch (Throwable t) {
            Log.w(TAG, "Failed to load remote module config", t);
            return null;
        }
    }

    private static void notifyConfigChanged() {
        Runnable callback = configChangedCallback;
        if (callback == null) {
            return;
        }
        try {
            callback.run();
        } catch (Throwable t) {
            Log.w(TAG, "Failed to dispatch config change callback", t);
        }
    }

    private static int readLauncherStackParameter(SharedPreferences prefs, String key) {
        return SettingsStore.normalizeLauncherStackParameter(
                key,
                SettingsStore.readInt(prefs, key, SettingsStore.defaultInt(key)));
    }

    private void applyStartupHookSettings(ModuleConfig startup) {
        statusBarDoubleTapLockEnabled = startup.statusBarDoubleTapLockEnabled;
        shareTargetsEnabled = startup.shareTargetsEnabled;
        openWithTargetsEnabled = startup.openWithTargetsEnabled;
        statusBarTintEnabled = startup.statusBarTintEnabled;
        statusBarSilentVectorIconEnabled = startup.statusBarSilentVectorIconEnabled;
        statusBarVibrateVectorIconEnabled = startup.statusBarVibrateVectorIconEnabled;
        statusBarAlarmVectorIconEnabled = startup.statusBarAlarmVectorIconEnabled;
        statusBarBluetoothVectorIconsEnabled = startup.statusBarBluetoothVectorIconsEnabled;
        hideIdleCameraCutout = startup.hideIdleCameraCutout;
        controlCenterMaskEnabled = startup.controlCenterMaskEnabled;
        controlCenterTileBgEnabled = startup.controlCenterTileBgEnabled;
        batteryCodeDrawEnabled = startup.batteryCodeDrawEnabled;
        batteryChargingPowerEnabled = startup.batteryChargingPowerEnabled;
        batteryPowerAlwaysEnabled = startup.batteryPowerAlwaysEnabled;
        cameraCircleBatteryEnabled = startup.cameraCircleBatteryEnabled;
        cameraCircleBatteryHideIconEnabled = startup.cameraCircleBatteryHideIconEnabled;
        signalCodeDrawEnabled = startup.signalCodeDrawEnabled;
        signalMobileTypeBadgeEnabled = startup.signalMobileTypeBadgeEnabled;
        wifiCodeDrawEnabled = startup.wifiCodeDrawEnabled;
        signalWifiSwapEnabled = startup.signalWifiSwapEnabled;
        batteryLevelTextEnabled = startup.batteryLevelTextEnabled;
        batteryHollowEnabled = startup.batteryHollowEnabled;
        batteryHollowFillFollowsLevel = startup.batteryHollowFillFollowsLevel;
        connectionRateThresholdEnabled = startup.connectionRateThresholdEnabled;
        controlCenterClockSecondsEnabled = startup.controlCenterClockSecondsEnabled;
        clockBoldEnabled = startup.clockBoldEnabled;
        lockscreenCanvasClockEnabled = startup.lockscreenCanvasClockEnabled;
        clockDetailPopupEnabled = startup.clockDetailPopupEnabled;
        clockDetailLunarDateEnabled = startup.clockDetailLunarDateEnabled;
        clockDetailActionGridEnabled = startup.clockDetailActionGridEnabled;
        mbackLongTouchIntentEnabled = startup.mbackLongTouchIntentEnabled;
        assistantBackgroundCustom = startup.assistantBackgroundCustom;
        assistantBackgroundBlur = startup.assistantBackgroundBlur;
        assistantGestureEnabled = startup.assistantGestureEnabled;
        assistantGesturePreviewEnabled = startup.assistantGesturePreviewEnabled;
        assistantGestureIconPreviewEnabled = startup.assistantGestureIconPreviewEnabled;
        assistantGestureZoneOverlayEnabled = startup.assistantGestureZoneOverlayEnabled;
        launcherSideGestureEnabled = startup.launcherSideGestureEnabled;
        cornerGestureSplitEnabled = startup.cornerGestureSplitEnabled;
        cornerGestureFarEnabled = startup.cornerGestureFarEnabled;
        oneHandedModeEnabled = startup.oneHandedModeEnabled;
        oneHandedModeAction = startup.oneHandedModeAction;
        workspaceLinkEnabled = startup.workspaceLinkEnabled;
        workspaceDefaultSidebarEnabled = startup.workspaceDefaultSidebarEnabled;
        oneHandedWorkspaceDefaultSidebarEnabled = startup.oneHandedWorkspaceDefaultSidebarEnabled;
        workspaceFlowLoggingEnabled = startup.workspaceFlowLoggingEnabled;
        windowModeSideGestureEnabled = startup.windowModeSideGestureEnabled;
        windowModeCustomizationEnabled = startup.windowModeCustomizationEnabled;
        windowModeSideGesturePrewarmEnabled = startup.windowModeSideGesturePrewarmEnabled;
        windowModeHoverFullscreenEnabled = startup.windowModeHoverFullscreenEnabled;
        windowModeTwoRingLauncherEnabled = startup.windowModeTwoRingLauncherEnabled;
        windowModeRecentInnerRingEnabled = startup.windowModeRecentInnerRingEnabled;
        carLinkExpandAppsEnabled = startup.carLinkExpandAppsEnabled;
        carLinkNeteaseColdStartFixEnabled = startup.carLinkNeteaseColdStartFixEnabled;
        carLinkDayNightIsolationEnabled = startup.carLinkDayNightIsolationEnabled;
        carLinkPeriodicRedrawDisabled = startup.carLinkPeriodicRedrawDisabled;
        carLinkTouchLogFilterEnabled = startup.carLinkTouchLogFilterEnabled;
        carLinkTaskListenerCleanupEnabled = startup.carLinkTaskListenerCleanupEnabled;
        mbackNavigationEnabled = startup.mbackNavigationEnabled;
        mbackNavBarTransparent = startup.mbackNavBarTransparent;
        mbackHidePill = startup.mbackHidePill;
        mbackPillInteractionSyncEnabled = startup.mbackPillInteractionSyncEnabled;
        notificationAppIconEnabled = startup.notificationAppIconEnabled;
        anipIconEnabled = startup.anipIconEnabled;
        notificationCardCornerRadiusEnabled = startup.notificationCardCornerRadiusEnabled;
        launcherRecentsCardCornerRadiusEnabled = startup.launcherRecentsCardCornerRadiusEnabled;
        launcherIosStackRecentsEnabled = startup.launcherIosStackRecentsEnabled;
        launcherIosStackRecentsBlurEnabled = startup.launcherIosStackRecentsBlurEnabled;
        launcherIosStackRecentsShadowEnabled = startup.launcherIosStackRecentsShadowEnabled;
        launcherIosStackRecentsClearAllButtonEnabled = startup.launcherIosStackRecentsClearAllButtonEnabled;
        launcherStackCurrentAppCentered = startup.launcherStackCurrentAppCentered;
        launcherPageIndicatorSwipeEnabled = startup.launcherPageIndicatorSwipeEnabled;
        launcherAppCloseAnyIconEnabled = startup.launcherAppCloseAnyIconEnabled;
        launcherAicyEntryEnabled = startup.launcherAicyEntryEnabled;
        notificationSystemBlurOnlyEnabled = startup.notificationSystemBlurOnlyEnabled;
        notificationTextFollowStatusBarEnabled = startup.notificationTextFollowStatusBarEnabled;
        imeToolbarEnabled = startup.imeToolbarEnabled;
        weltWindowLinkEnabled = startup.weltWindowLinkEnabled;
        imeReplaceOriginalControlBar = startup.imeReplaceOriginalControlBar;
        imeControlBarExpansionEnabled = startup.imeControlBarExpansionEnabled;
        imeVerificationCodeAutoCopyEnabled = startup.imeVerificationCodeAutoCopyEnabled;
        telephonyDebugEnabled = startup.telephonyDebugEnabled;
        wifiPerfLoggingEnabled = startup.wifiPerfLoggingEnabled;
        wifiSharePasswordEnabled = startup.wifiSharePasswordEnabled;
        oneMindPerfDisableEnabled = startup.oneMindPerfDisableEnabled;
        oneMindLogcatEnabled = startup.oneMindLogcatEnabled;
        mzSafeBackgroundOptimizationEnabled = startup.mzSafeBackgroundOptimizationEnabled;
        packageInstallerSafetyBypassEnabled = startup.packageInstallerSafetyBypassEnabled;
        packageInstallerDetailsEnabled = startup.packageInstallerDetailsEnabled;
    }

    private static void refreshFromPreferences(SharedPreferences prefs) {
        synchronized (CACHE_LOCK) {
            I18n.updateLanguage(prefs);
            ModuleConfig refreshed = fromSharedPreferences(prefs, startupConfig, readsNotificationRules);
            if (refreshed == null) {
                return;
            }
            activeConfig = refreshed;
        }
        dispatchConfigChanged();
    }

    private static void dispatchConfigChanged() {
        Handler handler = ensureCallbackHandler();
        if (handler == null) {
            notifyConfigChanged();
            return;
        }
        synchronized (CALLBACK_DISPATCH_LOCK) {
            handler.removeCallbacks(CONFIG_CHANGE_DISPATCH_RUNNABLE);
            handler.postDelayed(CONFIG_CHANGE_DISPATCH_RUNNABLE, CONFIG_CHANGE_DEBOUNCE_MS);
        }
    }

    private static Handler ensureCallbackHandler() {
        Handler handler = callbackHandler;
        if (handler != null) {
            return handler;
        }
        Looper looper = Looper.getMainLooper();
        if (looper == null) {
            return null;
        }
        synchronized (CALLBACK_DISPATCH_LOCK) {
            if (callbackHandler == null) {
                callbackHandler = new Handler(looper);
            }
            return callbackHandler;
        }
    }
}
