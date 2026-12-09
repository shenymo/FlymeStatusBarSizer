package com.example.flymestatusbarsizer.status;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.EnumSet;

enum HookCategory {
    ICON_APPEARANCE(Page.ICONS, R.string.core_hook_cat_icon_appearance),
    ICON_VISIBILITY(Page.ICONS, R.string.core_icons_hide_section_title),
    RINGER_ICONS(Page.ICONS, R.string.core_icons_ringer_section),
    BLUETOOTH_ICON(Page.ICONS, R.string.core_icons_bluetooth_section),
    BATTERY_ICON(Page.ICONS, R.string.core_hook_cat_battery_icon),
    CIRCLE_BATTERY(Page.ICONS, R.string.core_hook_cat_circle_battery),
    CHARGING_POWER(Page.ICONS, R.string.core_hook_cat_charging_power),
    NOTIFICATION_ICONS(Page.ICONS, R.string.core_hook_cat_notification_icons),
    NOTIFICATION_RULES(Page.ICONS, R.string.core_hook_cat_notification_rules),
    MOBILE_ICON(Page.ICONS, R.string.core_hook_cat_mobile_icon),
    WIFI_ICON(Page.ICONS, R.string.core_hook_cat_wifi_icon),
    SIGNAL_POSITION(Page.ICONS, R.string.core_hook_cat_signal_position),

    CONNECTION_RATE(Page.TIME, R.string.core_hook_cat_connection_rate),
    TIME_FORMAT(Page.TIME, R.string.core_hook_cat_time_format),
    CONTROL_CENTER_CLOCK(Page.TIME, R.string.core_hook_cat_control_center_clock),
    CLOCK_INTERACTION(Page.TIME, R.string.core_hook_cat_clock_interaction),
    TYPOGRAPHY(Page.TIME, R.string.core_hook_cat_typography),
    CARRIER_TEXT(Page.TIME, R.string.core_hook_cat_carrier_text),
    LOCKSCREEN_CLOCK(Page.TIME, R.string.core_hook_cat_lockscreen_clock),

    CAMERA_CUTOUT(Page.APPEARANCE, R.string.core_appearance_camera_cutout_section),
    STATUS_BAR_COLOR(Page.APPEARANCE, R.string.core_appearance_tint_section_title),
    DESKTOP_ORGANIZER(Page.DESKTOP, R.string.core_appearance_ai_organizer_title),
    DESKTOP_USAGE_SORT(Page.DESKTOP, R.string.core_appearance_usage_sort_title),
    NOTIFICATION_CORNERS(Page.APPEARANCE, R.string.core_hook_cat_notification_corners),
    RECENTS_CORNERS(Page.APPEARANCE, R.string.core_hook_cat_recents_corners),
    NOTIFICATION_BACKGROUND(Page.APPEARANCE, R.string.core_hook_cat_notification_background),
    NOTIFICATION_TEXT(Page.APPEARANCE, R.string.core_hook_cat_notification_text),
    LAUNCHER_PAGE_SWIPE(Page.APPEARANCE, R.string.core_hook_cat_launcher_page_swipe),
    LAUNCHER_AICY(Page.APPEARANCE, R.string.core_hook_cat_launcher_aicy),
    LAUNCHER_FOLDER(Page.APPEARANCE, R.string.core_hook_cat_launcher_folder),

    MBACK_ACTION(Page.INTERACTION, R.string.core_hook_cat_mback_action),
    GESTURES(Page.GESTURES, R.string.core_hook_cat_gestures),
    CORNER_GESTURES(Page.CORNER_GESTURES, R.string.core_corner_gesture_section),
    BACK_ANIMATION(Page.GESTURES, R.string.core_hook_cat_back_animation),
    GLOBAL_ASSISTANT(Page.GESTURES, R.string.core_hook_cat_global_assistant),
    QUICK_TOOLS(Page.GESTURES, R.string.core_hook_cat_quick_tools),
    TASK_SWITCHER(Page.GESTURES, R.string.core_hook_cat_task_switcher),
    END_TASK(Page.GESTURES, R.string.core_hook_cat_end_task),
    STATUS_BAR_LOCK(Page.INTERACTION, R.string.core_interaction_double_tap_lock_title),
    BOTTOM_SWIPE(Page.INTERACTION, R.string.core_hook_cat_bottom_swipe),
    WORKBENCH(Page.INTERACTION, R.string.core_hook_cat_workbench),
    WORKBENCH_LINK(Page.INTERACTION, R.string.core_hook_cat_workbench_link),
    WELT_LINK(Page.INTERACTION, R.string.core_hook_cat_welt_link),
    WINDOW_PANEL(Page.INTERACTION, R.string.core_hook_cat_window_panel),
    WINDOW_PREWARM(Page.INTERACTION, R.string.core_hook_cat_window_prewarm),
    WINDOW_HOVER(Page.INTERACTION, R.string.core_hook_cat_window_hover),
    WINDOW_RINGS(Page.INTERACTION, R.string.core_hook_cat_window_rings),
    WINDOW_RECENTS(Page.INTERACTION, R.string.core_hook_cat_window_recents),
    SHARE_PANEL(Page.INTERACTION, R.string.core_hook_cat_share_panel),
    OPEN_WITH(Page.INTERACTION, R.string.core_hook_cat_open_with),
    NAVIGATION_BAR(Page.INTERACTION, R.string.core_hook_cat_navigation_bar),
    IME_TOOLBAR(Page.INTERACTION, R.string.core_hook_cat_ime_toolbar),
    VERIFICATION_CODE(Page.INTERACTION, R.string.core_hook_cat_verification_code),
    RECENTS_STACK(Page.INTERACTION, R.string.core_hook_cat_recents_stack),
    PACKAGE_INSTALLER(Page.INTERACTION, R.string.core_hook_cat_package_installer),

    CARLINK_APPS(Page.CARLINK, R.string.core_hook_cat_carlink_apps),
    CARLINK_NETEASE(Page.CARLINK, R.string.core_hook_cat_carlink_netease),
    CARLINK_DAY_NIGHT(Page.CARLINK, R.string.core_hook_cat_carlink_day_night),
    CARLINK_PERIODIC_REDRAW(Page.CARLINK, R.string.core_hook_cat_carlink_periodic_redraw),
    CARLINK_TOUCH_LOGS(Page.CARLINK, R.string.core_hook_cat_carlink_touch_logs),
    CARLINK_TASK_LISTENER(Page.CARLINK, R.string.core_hook_cat_carlink_task_listener),

    POSITION_TUNING(Page.TOOLS, R.string.core_page_position_tuning_title),
    TELEPHONY_DEBUG(Page.TOOLS, R.string.core_page_telephony_debug_title),
    WORKBENCH_LOGS(Page.TOOLS, R.string.core_hook_cat_workbench_logs),
    WIFI_LOGS(Page.TOOLS, R.string.core_hook_cat_wifi_logs),
    ONEMIND(Page.TOOLS, R.string.core_hook_cat_onemind),
    BACKGROUND_OPTIMIZATION(Page.TOOLS, R.string.core_hook_cat_background_optimization),
    OTHER(Page.NONE, R.string.core_hook_cat_other);

    private final Page page;
    @StringRes
    private final int titleRes;

    HookCategory(Page page, @StringRes int titleRes) {
        this.page = page;
        this.titleRes = titleRes;
    }

    String page() {
        return page.title();
    }

    String title() {
        return I18n.get(titleRes);
    }

    static EnumSet<HookCategory> forInstallGroup(String id) {
        return switch (id) {
            case "statusBarIconConstructors" -> EnumSet.of(ICON_APPEARANCE);
            case "statusBarSystemTint" -> EnumSet.of(ICON_APPEARANCE, STATUS_BAR_COLOR);
            case "statusBarIcons" -> EnumSet.of(ICON_VISIBILITY, SIGNAL_POSITION);
            case "statusBarVectorIcons" -> EnumSet.of(RINGER_ICONS, BLUETOOTH_ICON);
            case "batteryDrawing" -> EnumSet.of(BATTERY_ICON, POSITION_TUNING);
            case "batteryMeter" -> EnumSet.of(BATTERY_ICON, CIRCLE_BATTERY, CHARGING_POWER);
            case "batteryText" -> EnumSet.of(BATTERY_ICON, TYPOGRAPHY);
            case "cameraCircleBattery" -> EnumSet.of(CIRCLE_BATTERY);
            case "batteryWindowState" -> EnumSet.of(CIRCLE_BATTERY, CHARGING_POWER);
            case "chargingPower" -> EnumSet.of(CHARGING_POWER);
            case "notificationAppIcons" -> EnumSet.of(NOTIFICATION_ICONS);
            case "notificationRules" -> EnumSet.of(NOTIFICATION_RULES);
            case "signalImages" -> EnumSet.of(MOBILE_ICON, WIFI_ICON, POSITION_TUNING);
            case "signalClockTint", "mobileActivity" -> EnumSet.of(MOBILE_ICON);
            case "telephonyState", "telephonySignal" -> EnumSet.of(MOBILE_ICON, TELEPHONY_DEBUG);
            case "wifiSignalController" -> EnumSet.of(WIFI_ICON, WIFI_LOGS);
            case "wifiActivity" -> EnumSet.of(WIFI_ICON);
            case "connectionRate" -> EnumSet.of(CONNECTION_RATE, TYPOGRAPHY);
            case "clockExpression" -> EnumSet.of(TIME_FORMAT);
            case "controlCenterClock" -> EnumSet.of(CONTROL_CENTER_CLOCK);
            case "clockView" -> EnumSet.of(CLOCK_INTERACTION, TYPOGRAPHY, POSITION_TUNING);
            case "carrierTypography" -> EnumSet.of(TYPOGRAPHY);
            case "lockscreenCarrier" -> EnumSet.of(CARRIER_TEXT);
            case "lockscreenClock" -> EnumSet.of(LOCKSCREEN_CLOCK);
            case "cameraCutout" -> EnumSet.of(CAMERA_CUTOUT);
            case "statusBarTint" -> EnumSet.of(STATUS_BAR_COLOR);
            case "launcherOrganizer" -> EnumSet.of(DESKTOP_ORGANIZER, DESKTOP_USAGE_SORT);
            case "notificationCorners" -> EnumSet.of(NOTIFICATION_CORNERS);
            case "recentsCorners" -> EnumSet.of(RECENTS_CORNERS);
            case "notificationBlurMask" -> EnumSet.of(NOTIFICATION_BACKGROUND, NOTIFICATION_CORNERS);
            case "notificationBlur" -> EnumSet.of(NOTIFICATION_BACKGROUND);
            case "notificationTextTint" -> EnumSet.of(NOTIFICATION_TEXT);
            case "pageIndicatorSwipe" -> EnumSet.of(LAUNCHER_PAGE_SWIPE);
            case "aicyEntry" -> EnumSet.of(LAUNCHER_AICY);
            case "launcherAppearance" -> EnumSet.of(LAUNCHER_FOLDER);
            case "mbackLongTouch" -> EnumSet.of(MBACK_ACTION);
            case "mbackButton" -> EnumSet.of(MBACK_ACTION, NAVIGATION_BAR);
            case "assistantGestures", "launcherSideGesture" -> EnumSet.of(GESTURES);
            case "windowModeCornerGesture" -> EnumSet.of(CORNER_GESTURES, WINDOW_PANEL);
            case "sideBackAnimation" -> EnumSet.of(BACK_ANIMATION);
            case "globalAssistant" -> EnumSet.of(GLOBAL_ASSISTANT);
            case "quickTools" -> EnumSet.of(QUICK_TOOLS);
            case "taskStopper" -> EnumSet.of(TASK_SWITCHER, END_TASK, WORKBENCH);
            case "recentTaskLock" -> EnumSet.of(TASK_SWITCHER, WORKBENCH);
            case "statusBarDoubleTap" -> EnumSet.of(STATUS_BAR_LOCK);
            case "bottomSwipeWorkspace" -> EnumSet.of(BOTTOM_SWIPE);
            case "workspacePolicy", "workspaceSystemUi", "workspaceLauncher", "workspaceIme",
                    "workspaceEdgeTracking" -> EnumSet.of(WORKBENCH, WORKBENCH_LINK);
            case "imeWindowMode" -> EnumSet.of(WELT_LINK, IME_TOOLBAR);
            case "windowModePanel" -> EnumSet.of(WINDOW_PANEL);
            case "windowModePrewarm" -> EnumSet.of(WINDOW_PREWARM);
            case "windowModeHover" -> EnumSet.of(WINDOW_HOVER);
            case "windowModeTwoRing" -> EnumSet.of(WINDOW_RINGS);
            case "windowModeRecentRing" -> EnumSet.of(WINDOW_RECENTS);
            case "galleryShare" -> EnumSet.of(SHARE_PANEL);
            case "resolverTargets", "resolverQuery" -> EnumSet.of(SHARE_PANEL, OPEN_WITH);
            case "mbackTouchArea", "mbackTransparency", "mbackNavigation" -> EnumSet.of(NAVIGATION_BAR);
            case "imeToolbar" -> EnumSet.of(IME_TOOLBAR);
            case "verificationCode" -> EnumSet.of(VERIFICATION_CODE);
            case "recentsStack" -> EnumSet.of(RECENTS_STACK);
            case "packageInstaller" -> EnumSet.of(PACKAGE_INSTALLER);
            case "carLinkApps" -> EnumSet.of(CARLINK_APPS);
            case "carLinkNetease" -> EnumSet.of(CARLINK_NETEASE);
            case "carLinkDayNight" -> EnumSet.of(CARLINK_DAY_NIGHT);
            case "carLinkPeriodicRedraw" -> EnumSet.of(CARLINK_PERIODIC_REDRAW);
            case "carLinkTouchLogs" -> EnumSet.of(CARLINK_TOUCH_LOGS);
            case "carLinkTaskListener" -> EnumSet.of(CARLINK_TASK_LISTENER);
            case "telephonyNetworkType" -> EnumSet.of(TELEPHONY_DEBUG);
            case "workspaceDiagnostics" -> EnumSet.of(WORKBENCH_LOGS);
            case "wifiPerfLogging" -> EnumSet.of(WIFI_LOGS);
            case "oneMind" -> EnumSet.of(ONEMIND);
            case "backgroundOptimization" -> EnumSet.of(BACKGROUND_OPTIMIZATION);
            default -> EnumSet.of(OTHER);
        };
    }

    private enum Page {
        ICONS(R.string.core_page_icons_battery_title),
        TIME(R.string.core_page_time_network_title),
        APPEARANCE(R.string.core_page_system_appearance_title),
        DESKTOP(R.string.core_hook_page_desktop),
        INTERACTION(R.string.core_page_system_interaction_title),
        GESTURES(R.string.core_hook_page_gestures),
        CORNER_GESTURES(R.string.core_hook_page_corner_gestures),
        CARLINK(R.string.core_hook_page_carlink),
        TOOLS(R.string.core_page_advanced_debug_title),
        NONE(0);

        private final int titleRes;

        Page(int titleRes) {
            this.titleRes = titleRes;
        }

        String title() {
            return titleRes == 0 ? "" : I18n.get(titleRes);
        }
    }
}
