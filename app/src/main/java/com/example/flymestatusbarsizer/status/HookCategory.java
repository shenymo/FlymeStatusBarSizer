package com.example.flymestatusbarsizer.status;

import java.util.EnumSet;

enum HookCategory {
    ICON_APPEARANCE(Page.ICONS, "图标外观"),
    ICON_VISIBILITY(Page.ICONS, "隐藏状态图标"),
    RINGER_ICONS(Page.ICONS, "静音、震动与闹钟"),
    BLUETOOTH_ICON(Page.ICONS, "蓝牙图标"),
    BATTERY_ICON(Page.ICONS, "电池图标"),
    CIRCLE_BATTERY(Page.ICONS, "环形电池"),
    CHARGING_POWER(Page.ICONS, "显示电池功率"),
    NOTIFICATION_ICONS(Page.ICONS, "通知图标"),
    NOTIFICATION_RULES(Page.ICONS, "通知规则"),
    MOBILE_ICON(Page.ICONS, "接管移动网络图标绘制"),
    WIFI_ICON(Page.ICONS, "接管 Wi-Fi 图标绘制"),
    SIGNAL_POSITION(Page.ICONS, "调换 Wi-Fi 和移动网络位置"),

    CONNECTION_RATE(Page.TIME, "实时网速显示"),
    TIME_FORMAT(Page.TIME, "时间显示格式"),
    CONTROL_CENTER_CLOCK(Page.TIME, "控制中心时钟显示秒数"),
    CLOCK_INTERACTION(Page.TIME, "时钟点击交互"),
    TYPOGRAPHY(Page.TIME, "状态栏文字"),
    CARRIER_TEXT(Page.TIME, "锁屏运营商文字"),
    LOCKSCREEN_CLOCK(Page.TIME, "锁屏大时钟"),

    CAMERA_CUTOUT(Page.APPEARANCE, "摄像头挖孔显示"),
    STATUS_BAR_COLOR(Page.APPEARANCE, "状态栏图标颜色"),
    DESKTOP_ORGANIZER(Page.DESKTOP, "AI 桌面整理"),
    DESKTOP_USAGE_SORT(Page.DESKTOP, "按使用情况排序"),
    NOTIFICATION_CORNERS(Page.APPEARANCE, "自定义通知卡片圆角"),
    RECENTS_CORNERS(Page.APPEARANCE, "自定义最近任务卡片圆角"),
    NOTIFICATION_BACKGROUND(Page.APPEARANCE, "通知背景"),
    NOTIFICATION_TEXT(Page.APPEARANCE, "通知文字跟随状态栏"),
    LAUNCHER_PAGE_SWIPE(Page.APPEARANCE, "桌面分页切换"),
    LAUNCHER_AICY(Page.APPEARANCE, "桌面 Aicy 入口"),
    LAUNCHER_FOLDER(Page.APPEARANCE, "桌面文件夹"),

    MBACK_ACTION(Page.INTERACTION, "MBack 长按动作"),
    GESTURES(Page.GESTURES, "侧边手势"),
    CORNER_GESTURES(Page.CORNER_GESTURES, "底角手势"),
    BACK_ANIMATION(Page.GESTURES, "返回动画"),
    GLOBAL_ASSISTANT(Page.GESTURES, "全局负一屏"),
    QUICK_TOOLS(Page.GESTURES, "快捷工具"),
    TASK_SWITCHER(Page.GESTURES, "任务切换器"),
    END_TASK(Page.GESTURES, "结束当前任务（App）"),
    STATUS_BAR_LOCK(Page.INTERACTION, "双击状态栏锁屏"),
    BOTTOM_SWIPE(Page.INTERACTION, "底部下滑模式"),
    WORKBENCH(Page.INTERACTION, "多应用工作台"),
    WORKBENCH_LINK(Page.INTERACTION, "工作台链接"),
    WELT_LINK(Page.INTERACTION, "贴边链接"),
    WINDOW_PANEL(Page.INTERACTION, "小窗选择面板"),
    WINDOW_PREWARM(Page.INTERACTION, "预热原生小窗面板"),
    WINDOW_HOVER(Page.INTERACTION, "长停全屏打开"),
    WINDOW_RINGS(Page.INTERACTION, "小窗环数扩展"),
    WINDOW_RECENTS(Page.INTERACTION, "最内环显示最近使用应用"),
    SHARE_PANEL(Page.INTERACTION, "分享面板"),
    OPEN_WITH(Page.INTERACTION, "打开方式"),
    NAVIGATION_BAR(Page.INTERACTION, "导航栏背景与抬高"),
    IME_TOOLBAR(Page.INTERACTION, "输入法工具栏"),
    VERIFICATION_CODE(Page.INTERACTION, "短信验证码自动复制"),
    RECENTS_STACK(Page.INTERACTION, "iOS 式堆叠最近任务"),
    PACKAGE_INSTALLER(Page.INTERACTION, "纯净安装器"),

    CARLINK_APPS(Page.CARLINK, "扩展可流转应用"),
    CARLINK_NETEASE(Page.CARLINK, "修复网易云首次加载"),
    CARLINK_DAY_NIGHT(Page.CARLINK, "忽略车机昼夜样式"),
    CARLINK_PERIODIC_REDRAW(Page.CARLINK, "停止周期性界面重绘"),
    CARLINK_TOUCH_LOGS(Page.CARLINK, "减少触摸调试日志"),
    CARLINK_TASK_LISTENER(Page.CARLINK, "清理任务监听器"),

    POSITION_TUNING(Page.TOOLS, "状态栏位置微调"),
    TELEPHONY_DEBUG(Page.TOOLS, "移动网络状态模拟"),
    WORKBENCH_LOGS(Page.TOOLS, "多应用工作台日志"),
    WIFI_LOGS(Page.TOOLS, "Wi-Fi 性能日志"),
    ONEMIND(Page.TOOLS, "OneMind 性能设置"),
    BACKGROUND_OPTIMIZATION(Page.TOOLS, "手机管家后台优化"),
    OTHER(Page.NONE, "其他 Hook");

    final String page;
    final String title;

    HookCategory(Page page, String title) {
        this.page = page.title;
        this.title = title;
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
        ICONS("状态栏图标与电池"),
        TIME("时间与网速"),
        APPEARANCE("系统外观"),
        DESKTOP("系统外观 · 桌面整理"),
        INTERACTION("手势与系统交互"),
        GESTURES("手势与系统交互 · 手势增强"),
        CORNER_GESTURES("手势与系统交互 · 手势增强 · 底角手势设置"),
        CARLINK("手势与系统交互 · CarLink"),
        TOOLS("工具与调试"),
        NONE("");

        final String title;

        Page(String title) {
            this.title = title;
        }
    }
}
