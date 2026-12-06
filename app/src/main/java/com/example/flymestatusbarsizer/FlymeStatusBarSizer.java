package com.example.flymestatusbarsizer;

import com.example.flymestatusbarsizer.feature.share.GalleryShareTargetsHooks;
import com.example.flymestatusbarsizer.feature.share.ResolverTargetsHooks;
import com.example.flymestatusbarsizer.feature.resolver.ResolverQueryHooks;

import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconPack;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconPainter;
import com.example.flymestatusbarsizer.feature.battery.ChargingPowerDisplay;
import com.example.flymestatusbarsizer.feature.battery.ShadeChargingPowerHooks;
import com.example.flymestatusbarsizer.feature.statusbar.NativeStatusBarTextWeight;
import com.example.flymestatusbarsizer.feature.battery.CircleBatteryAppearance;
import com.example.flymestatusbarsizer.feature.battery.CircleBatteryDynamics;
import com.example.flymestatusbarsizer.feature.carlink.CarLinkHooks;
import com.example.flymestatusbarsizer.feature.clock.ClockHooks;
import com.example.flymestatusbarsizer.feature.ime.ImeHooks;
import com.example.flymestatusbarsizer.feature.launcher.LauncherAppearanceHooks;
import com.example.flymestatusbarsizer.feature.launcher.LauncherRecentsHooks;
import com.example.flymestatusbarsizer.feature.launcher.organizer.LauncherOrganizer;
import com.example.flymestatusbarsizer.feature.mback.MBackHooks;
import com.example.flymestatusbarsizer.feature.mzsafe.MzSafeOptimizationHooks;
import com.example.flymestatusbarsizer.feature.network.ConnectionRateHooks;
import com.example.flymestatusbarsizer.feature.notification.NotificationHooks;
import com.example.flymestatusbarsizer.feature.notification.NotificationRuleHooks;
import com.example.flymestatusbarsizer.feature.onemind.OneMindPerfHooks;
import com.example.flymestatusbarsizer.feature.signal.SignalIconDrawable;
import com.example.flymestatusbarsizer.feature.signal.SignalPreviewPainter;
import com.example.flymestatusbarsizer.feature.statusbar.IconMetrics;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarTintHooks;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarIconVisibilityHooks;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarTapHooks;
import com.example.flymestatusbarsizer.feature.statusbar.CameraCutoutHooks;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconDrawable;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconRenderer;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconStyles;
import com.example.flymestatusbarsizer.feature.windowmode.WindowModeSideGestureHooks;
import com.example.flymestatusbarsizer.feature.onehanded.OneStepFlowLog;
import com.example.flymestatusbarsizer.feature.assistant.AssistantHooks;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import android.content.ComponentCallbacks;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.Display;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.WeakHashMap;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModuleInterface;

public class FlymeStatusBarSizer extends XposedModule {
    private static final String TAG = "FlymeStatusBarSizer";
    public static final String ONEMIND_LOG_TAG = "FSS-OneMind";
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String PHONE_PACKAGE = "com.android.phone";
    private static final String FLYME_LAUNCHER = "com.meizu.flyme.launcher";
    private static final String FLYME_SYSTEMUI_TOOLS = "com.flyme.systemuitools";
    private static final String MEIZU_PPS = "com.meizu.pps";
    private static final String CARLINK = "com.upuphone.carlink";
    private static final String PACKAGE_INSTALLER = "com.android.packageinstaller";
    private static volatile FlymeStatusBarSizer MODULE;
    private static volatile NotificationConfigSnapshot notificationConfigSnapshot;
    private static volatile ModuleConfig launcherRecentsConfigSource;
    private static volatile LauncherRecentsConfigSnapshot launcherRecentsConfigSnapshot;

    private static final WeakHashMap<View, int[]> ORIGINAL_SIZES = new WeakHashMap<>();
    private static final WeakHashMap<View, int[]> ORIGINAL_MARGINS = new WeakHashMap<>();
    private static final WeakHashMap<View, int[]> ORIGINAL_PADDINGS = new WeakHashMap<>();
    private static final WeakHashMap<View, int[]> ORIGINAL_RUNTIME_SIZES = new WeakHashMap<>();
    private static final WeakHashMap<View, String> VIEW_ID_NAME_CACHE = new WeakHashMap<>();
    private static final WeakHashMap<View, BatteryViewState> BATTERY_VIEW_STATES = new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> TRACKED_BATTERY_VIEWS = new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> TRACKED_STATUS_BAR_ICON_VIEWS = new WeakHashMap<>();
    private static final WeakHashMap<Object, int[]> CAMERA_CIRCLE_WINDOW_SIZES = new WeakHashMap<>();
    private static volatile boolean STATUS_BAR_WINDOW_SHOWING = true;
    private static final WeakHashMap<ViewGroup, Boolean> TRACKED_STATUS_ICON_CONTAINERS =
            new WeakHashMap<>();
    private static final WeakHashMap<ImageView, Boolean> TRACKED_WIFI_SIGNAL_VIEWS =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> TRACKED_WIFI_ACTIVITY_ROOTS =
            new WeakHashMap<>();
    private static final WeakHashMap<ImageView, Long> WIFI_LAYOUT_SIGNATURES = new WeakHashMap<>();
    private static final WeakHashMap<Drawable, View> SIGNAL_DRAWABLE_OWNERS = new WeakHashMap<>();
    private static final WeakHashMap<View, SignalViewState> SIGNAL_VIEW_STATES = new WeakHashMap<>();
    private static final WeakHashMap<View, WeakReference<View>> BATTERY_TINT_SOURCE_CACHE =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Integer> ORIGINAL_SIGNAL_ACTIVITY_VISIBILITIES =
            new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> SIGNAL_ACTIVITY_HIDDEN_BY_MODULE =
            new WeakHashMap<>();
    private static final WeakHashMap<TelephonyManager, Integer> TELEPHONY_MANAGER_SUB_IDS = new WeakHashMap<>();
    private static final WeakHashMap<SignalStrength, Integer> SIGNAL_STRENGTH_SUB_IDS = new WeakHashMap<>();
    private static final WeakHashMap<ServiceState, Integer> SERVICE_STATE_SUB_IDS = new WeakHashMap<>();
    private static final WeakHashMap<TelephonyDisplayInfo, TelephonyDisplayInfoState> TELEPHONY_DISPLAY_INFO_STATES =
            new WeakHashMap<>();
    private static final HashMap<Integer, MobileTypeSubState> MOBILE_TYPE_SUB_STATES = new HashMap<>();
    private static final HashMap<Integer, SignalLevelSubState> SIGNAL_LEVEL_SUB_STATES = new HashMap<>();
    private static final HashMap<Integer, Integer> SIGNAL_SUB_SLOT_INDEX_CACHE = new HashMap<>();
    private static final WeakHashMap<View, Boolean> SIGNAL_DRAWABLE_APPLY_GUARDS = new WeakHashMap<>();
    private static final Object SIGNAL_ACTIVITY_FALSE_FLOW_LOCK = new Object();
    private static final Object CONFIG_REFRESH_LOCK = new Object();
    private static final Object ONEMIND_HOOK_STATUS_LOCK = new Object();
    private static final long[] INITIAL_RUNTIME_REFRESH_DELAYS_MS = {1000L, 3000L};
    private static volatile boolean CONFIG_REFRESH_REGISTERED;
    private static volatile boolean DEFAULT_NETWORK_CALLBACK_REGISTERED;
    private static volatile Object CAMERA_STATE_CONTROLLER;
    private static volatile Object SIGNAL_ACTIVITY_FALSE_FLOW;
    private static Handler MAIN_HANDLER;
    private static volatile int LAST_UI_MODE_NIGHT = -1;
    private static volatile int LAST_ORIENTATION = Configuration.ORIENTATION_UNDEFINED;
    private static volatile int LAST_BATTERY_RENDER_HEIGHT = -1;
    private static final Runnable SIGNAL_ICON_REFRESH_RUNNABLE = FlymeStatusBarSizer::refreshTrackedSignalIconViewsNow;
    private static final Runnable PRIMARY_SIGNAL_ICON_REFRESH_RUNNABLE =
            FlymeStatusBarSizer::refreshTrackedPrimarySignalIconViewsNow;
    private static final ConnectivityManager.NetworkCallback DEFAULT_NETWORK_CALLBACK =
            new ConnectivityManager.NetworkCallback() {
                @Override
                public void onAvailable(Network network) {
                    scheduleTrackedSignalIconRefresh();
                }

                @Override
                public void onLost(Network network) {
                    scheduleTrackedSignalIconRefresh();
                }

                @Override
                public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                    scheduleTrackedSignalIconRefresh();
                }
            };
    private static final HashMap<String, Integer> SYSTEM_UI_ID_CACHE = new HashMap<>();
    private static final int SIGNAL_IMAGE_ASSIGNMENT_RESOURCE = 1;
    private static final int SIGNAL_IMAGE_ASSIGNMENT_ICON = 2;
    private static final int SIGNAL_IMAGE_ASSIGNMENT_DRAWABLE = 3;
    private static final int TELEPHONY_DEBUG_SUB_ID_CARD1 = 910001;
    private static final int TELEPHONY_DEBUG_SUB_ID_CARD2 = 910002;
    private static final String WIFI_SLOT_PRIMARY = "wifi";
    private static final String WIFI_SLOT_VICE = "dual_wifi";
    private static final Object WIFI_PERF_LOCK = new Object();
    private static final ThreadLocal<Integer> INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH =
            ThreadLocal.withInitial(() -> 0);
    private static volatile int LAST_SIGNAL_LEVEL = -1;
    private static volatile int LAST_SIGNAL_SUB_ID = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    private static volatile int LAST_CELLULAR_LEVEL = -1;
    private static volatile int LAST_ACTIVE_SUBSCRIPTION_COUNT = -1;
    private static volatile int LAST_WIFI_LEVEL = -1;
    private static volatile int LAST_VICE_WIFI_LEVEL = -1;
    private static volatile boolean LAST_WIFI_CONNECTED;
    private static volatile boolean LAST_VICE_WIFI_CONNECTED;
    private static volatile boolean LAST_WIFI_ENABLED;
    private static volatile boolean LAST_VICE_WIFI_ENABLED;
    private static volatile int LAST_SERVICE_STATE_SUB_ID = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    private static volatile int LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID =
            SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    private static volatile int LAST_MOBILE_TYPE_RESOURCE_ID = 0;
    private static volatile int LAST_MOBILE_TYPE_ICON_RESOURCE_ID = 0;
    private static volatile int LAST_MOBILE_TYPE_VIEW_VISIBILITY = View.VISIBLE;
    private static volatile int LAST_MOBILE_TYPE_RAW_NETWORK_TYPE = Integer.MIN_VALUE;
    private static volatile int LAST_MOBILE_TYPE_NETWORK_TYPE = Integer.MIN_VALUE;
    private static volatile int LAST_MOBILE_TYPE_RAW_OVERRIDE_NETWORK_TYPE = Integer.MIN_VALUE;
    private static volatile int LAST_MOBILE_TYPE_OVERRIDE_NETWORK_TYPE = Integer.MIN_VALUE;
    private static volatile int LAST_MOBILE_TYPE_RAW_NR_STATE = Integer.MIN_VALUE;
    private static volatile int LAST_MOBILE_TYPE_NR_STATE = Integer.MIN_VALUE;
    private static volatile String LAST_MOBILE_TYPE_DEBUG_MODE = "";
    private static volatile String LAST_MOBILE_TYPE_SPOOF_PROFILE = "";
    private static volatile String LAST_MOBILE_TYPE_RAW_FLYME_ICON_GROUP = "";
    private static volatile String LAST_MOBILE_TYPE_FLYME_ICON_GROUP = "";
    private static volatile String LAST_MOBILE_TYPE_DEFAULT_ICON_GROUP = "";
    private static volatile String LAST_MOBILE_TYPE_NETWORK_TYPE_MODEL = "";
    private static volatile String LAST_MOBILE_TYPE_NETWORK_TYPE_MODEL_ICON_GROUP = "";
    private static volatile String LAST_MOBILE_TYPE_RESOURCE_NAME = "";
    private static volatile String LAST_MOBILE_TYPE_ICON_RESOURCE_NAME = "";
    private static volatile String LAST_MOBILE_TYPE_ICON_RESOURCE_PACKAGE = "";
    private static volatile String LAST_MOBILE_TYPE_ICON_TYPE = "";
    private static volatile String LAST_MOBILE_TYPE_DRAWABLE_CLASS = "";
    private static volatile String LAST_MOBILE_TYPE_RAW_NR_CA_STATE = "";
    private static volatile String LAST_MOBILE_TYPE_NR_CA_STATE = "";
    private static volatile int LAST_MOBILE_TYPE_NETWORK_TYPE_MODEL_ICON_ID;
    private static volatile long LAST_MOBILE_TYPE_DEBUG_PUSH_UPTIME;
    private static volatile String LAST_MOBILE_TYPE_DEBUG_SNAPSHOT = "";
    private static final ThreadLocal<Integer> INTERNAL_MOBILE_TYPE_QUERY_DEPTH =
            ThreadLocal.withInitial(() -> 0);
    private static final Runnable WIFI_ICON_REFRESH_RUNNABLE =
            FlymeStatusBarSizer::refreshTrackedWifiIconViewsNow;
    private static final Runnable CONFIG_CHANGED_REFRESH_RUNNABLE =
            FlymeStatusBarSizer::refreshTrackedRuntimeViews;
    private static volatile long LAST_WIFI_PERF_EVENT_ID;
    private static volatile long LAST_WIFI_PERF_NOTIFY_END_NS;
    private static volatile long LAST_WIFI_PERF_REFRESH_POST_NS;
    private static long WIFI_PERF_EVENT_SEQ;
    private static int ONEMIND_HOOK_INTERCEPT_COUNT;
    private static long ONEMIND_HOOK_LAST_WRITE_UPTIME_MS;
    private String processName;

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override
    public void onSystemServerStarting(XposedModuleInterface.SystemServerStartingParam param) {
        ModuleConfig config = ModuleConfig.attachToModule(this, true);
        if (!config.enabled) {
            return;
        }
        MODULE = this;
        ClassLoader loader = param.getClassLoader();
        if (config.notificationRulesEnabled) {
            ModuleConfig.setConfigChangedCallback(NotificationRuleHooks::refreshServer);
            NotificationRuleHooks.installServer(this, loader);
        }
        if (config.shareTargetsEnabled || config.openWithTargetsEnabled) {
            ResolverQueryHooks.install(this, loader);
        }
        if (config.needsWorkspace()) {
            OneStepFlowLog.info("server_lifecycle",
                    "phase=onSystemServerStarting pid=" + android.os.Process.myPid());
            com.example.flymestatusbarsizer.feature.onehanded.OneStepImePolicy.install(this, loader);
            com.example.flymestatusbarsizer.feature.onehanded.OneStepSystemResizePolicy.install(this, loader);
            if (config.workspaceFlowLoggingEnabled) {
                com.example.flymestatusbarsizer.feature.onehanded.OneStepImeDiagnostics.install(this, loader);
            }
            OneStepFlowLog.hookSummary("system_server.workspace_ime");
        }
    }

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        String packageName = param.getPackageName();
        boolean resolverPackage = ResolverTargetsHooks.PACKAGE.equals(packageName)
                || ResolverTargetsHooks.SYSTEM_PACKAGE.equals(packageName);
        if (!param.isFirstPackage() && !MEIZU_PPS.equals(packageName)
                && !PHONE_PACKAGE.equals(packageName) && !resolverPackage
                && !PACKAGE_INSTALLER.equals(packageName)) {
            return;
        }
        ModuleConfig config = ModuleConfig.attachToModule(this, SYSTEM_UI.equals(packageName));
        if (!config.enabled) {
            return;
        }
        MODULE = this;
        ClassLoader loader = param.getDefaultClassLoader();
        if (resolverPackage && (config.shareTargetsEnabled || config.openWithTargetsEnabled)) {
            ResolverTargetsHooks.install(this, loader, config.shareTargetsEnabled);
        }
        switch (packageName) {
            case GalleryShareTargetsHooks.PACKAGE -> {
                if (config.shareTargetsEnabled) GalleryShareTargetsHooks.install(this, loader);
            }
            case SYSTEM_UI -> hookSystemUi(loader, config);
            case FLYME_LAUNCHER -> hookFlymeLauncher(loader, config);
            case "com.meizu.assistant" -> {
                if (config.hasGestureAction(SettingsStore.SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT)) {
                    AssistantHooks.installAssistant(this, loader);
                }
            }
            case FLYME_SYSTEMUI_TOOLS -> WindowModeSideGestureHooks.install(this, loader, config);
            case MEIZU_PPS -> {
                if (config.oneMindLogcatEnabled) {
                    logOneMindConfigSnapshot("package loaded, firstPackage=" + param.isFirstPackage()
                            + ", pid=" + android.os.Process.myPid()
                            + ", loader=" + loader.getClass().getName());
                }
                if (config.oneMindPerfDisableEnabled || config.oneMindLogcatEnabled) {
                    OneMindPerfHooks.install(this, loader);
                }
            }
            case CARLINK -> CarLinkHooks.install(this, loader);
            case "com.meizu.safe" -> {
                if (config.mzSafeBackgroundOptimizationEnabled) MzSafeOptimizationHooks.install(this, loader);
            }
            case PACKAGE_INSTALLER -> {
                if (config.packageInstallerSafetyBypassEnabled) {
                    com.example.flymestatusbarsizer.feature.mzsafe.PackageInstallerHooks.install(this, loader);
                }
            }
            case PHONE_PACKAGE -> {
                if (config.imeVerificationCodeAutoCopyEnabled) {
                    com.example.flymestatusbarsizer.feature.ime.VerificationCodeHooks.install(this, loader);
                }
            }
        }
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        String packageName = param.getPackageName();
        if (!param.isFirstPackage() || "android".equals(packageName) || "system".equals(packageName)) {
            return;
        }
        ModuleConfig config = ModuleConfig.attachToModule(this, SYSTEM_UI.equals(packageName));
        if (!config.enabled) return;
        boolean workspace = config.needsWorkspace();
        if ((!config.imeToolbarEnabled && !workspace)
                || !ImeHooks.isInputMethodProcess(packageName, processName)) {
            return;
        }
        ClassLoader loader = param.getClassLoader();
        if (config.imeToolbarEnabled) {
            ImeHooks.install(this, loader);
            if (!SYSTEM_UI.equals(packageName) && !FLYME_LAUNCHER.equals(packageName)) {
                ModuleConfig.setConfigChangedCallback(ImeHooks::refreshTrackedInputMethodViews);
            }
        }
        if (workspace) {
            com.example.flymestatusbarsizer.feature.onehanded.OneStepImeRegionCollector.install(this, loader);
        }
    }

    private void hookSystemUi(ClassLoader loader, ModuleConfig config) {
        ModuleConfig.setConfigChangedCallback(FlymeStatusBarSizer::scheduleConfigChangedRefresh);
        if (config.imeToolbarEnabled || config.weltWindowLinkEnabled) {
            com.example.flymestatusbarsizer.feature.ime.ImeWindowModeBridge.install(this, loader,
                    config.imeToolbarEnabled, config.weltWindowLinkEnabled);
        }
        boolean workspace = config.needsWorkspace();
        if (workspace) {
            com.example.flymestatusbarsizer.feature.onehanded.OneHandedTaskHooks.install(this, loader, config);
        }
        if (config.hideIdleCameraCutout) CameraCutoutHooks.install(this, loader);
        // The system color opacity slider can change after startup.
        StatusBarTintHooks.installSystemUi(this, loader, config.statusBarTintEnabled);
        installStatusBarHooks(loader, config);
        installSignalHooks(loader, config);
        NotificationHooks.install(this, loader, config);
        if (config.notificationRulesEnabled) {
            NotificationRuleHooks.installSystemUi(this, loader);
        }
        MBackHooks.install(this, loader, config);
        if (config.assistantGestureEnabled || workspace) {
            AssistantHooks.installSystemUi(this, loader, config.assistantGestureEnabled, workspace);
        }
        installBatteryHooks(loader, config);
        ClockHooks.install(this, loader, config);
    }

    private void hookFlymeLauncher(ClassLoader loader, ModuleConfig config) {
        boolean workspace = config.needsWorkspace();
        boolean taskSwitcher = config.hasGestureAction(SettingsStore.SIDE_GESTURE_ACTION_TASK_SWITCHER);
        if (workspace || taskSwitcher
                || config.hasGestureAction(SettingsStore.SIDE_GESTURE_ACTION_END_CURRENT_TASK)) {
            com.example.flymestatusbarsizer.feature.tasks.TaskProcessStopper.installLauncher(this, loader);
        }
        if (workspace || taskSwitcher) {
            com.example.flymestatusbarsizer.feature.launcher.RecentLockSyncHooks.install(this, loader);
        }
        if (workspace) {
            com.example.flymestatusbarsizer.feature.onehanded.OneStepLauncherBridge.install(this, loader);
        }
        if (config.statusBarTintEnabled) StatusBarTintHooks.installLauncher(this, loader);
        if (config.assistantGestureEnabled && config.launcherSideGestureEnabled) {
            com.example.flymestatusbarsizer.feature.launcher.LauncherSideGestureHooks.install(this, loader);
        }
        LauncherOrganizer.install(this, loader);
        LauncherAppearanceHooks.install(this, loader, config);
        LauncherRecentsHooks.install(this, loader, config);
        if (config.launcherIosStackRecentsEnabled) {
            ModuleConfig.setConfigChangedCallback(LauncherRecentsHooks::refreshTrackedViews);
        }
    }

    private void installStatusBarHooks(ClassLoader loader, ModuleConfig config) {
        ConnectionRateHooks.install(this, loader);
        StatusBarIconVisibilityHooks.install(this, loader,
                config.signalWifiSwapEnabled ? FlymeStatusBarSizer::applyStatusIconWifiSignalTranslationSwap : null);
        if (config.statusBarDoubleTapLockEnabled) StatusBarTapHooks.install(this, loader);
        if (config.statusBarSilentVectorIconEnabled || config.statusBarVibrateVectorIconEnabled
                || config.statusBarAlarmVectorIconEnabled || config.statusBarBluetoothVectorIconsEnabled) {
            com.example.flymestatusbarsizer.feature.statusbar.RingerIconVectorHooks.install(this, loader);
        }
        hookStatusBarIconConstructors(loader);
    }

    private void installSignalHooks(ClassLoader loader, ModuleConfig config) {
        hookSignalImageAssignments();
        boolean wifiDrawing = isWifiCodeDrawEnabled(config);
        if (config.wifiPerfLoggingEnabled) hookFlymeWifiViewPerf(loader);
        if (wifiDrawing || config.wifiPerfLoggingEnabled) hookWifiSignalControllerState(loader);
        if (wifiDrawing) hookWifiActivityVisibility(loader);
        if (config.signalCodeDrawEnabled || config.telephonyDebugEnabled) {
            hookSignalDrawableLevelChanges(loader);
            hookTelephonyGetSignalStrength();
            hookSignalStrengthGetLevel();
            hookSignalStrengthCallbacks(loader);
        }
        if (config.signalCodeDrawEnabled) hookLocationBasedMobileActivityVisibility(loader);
        if (config.signalCodeDrawEnabled || config.telephonyDebugEnabled) {
            hookSubscriptionManager(config.telephonyDebugEnabled);
            hookTelephonyCreateForSubscriptionId();
            hookTelephonyGetServiceState();
            hookTelephonyDisplayInfoCallbacks(loader);
            hookTelephonyDisplayInfoAccess();
            hookServiceStateNrAccess();
            hookFlymeFiveGIconDecision(loader);
        }
        if (config.telephonyDebugEnabled) hookTelephonyGetDataNetworkType();
    }

    private void installBatteryHooks(ClassLoader loader, ModuleConfig config) {
        if (config.batteryChargingPowerEnabled) ShadeChargingPowerHooks.install(this, loader);
        if (config.cameraCircleBatteryEnabled) hookCameraCircleBatterySwitch(loader);
        if (config.cameraCircleBatteryEnabled || config.batteryChargingPowerEnabled) {
            hookStatusBarWindowState(loader);
        }
        if (config.batteryCodeDrawEnabled || config.cameraCircleBatteryEnabled
                || config.batteryChargingPowerEnabled) {
            installBatteryMeterHooks(loader, config);
        }
        if (config.clockBoldEnabled || config.batteryCodeDrawEnabled) {
            hookConstructors(loader, "com.flyme.statusbar.battery.FlymeBatteryTextView", view -> {
                if (!(view instanceof TextView textView)) return;
                if (config.clockBoldEnabled) NativeStatusBarTextWeight.track(textView);
                if (config.batteryCodeDrawEnabled) {
                    textView.setTextColor(Color.WHITE);
                    ReflectUtils.setIntField(textView, "mNormalColor", Color.WHITE);
                    ReflectUtils.setIntField(textView, "mLowColor", Color.WHITE);
                }
            });
        }
    }

    private void installBatteryMeterHooks(ClassLoader loader, ModuleConfig startup) {
        hookConstructors(loader, "com.flyme.statusbar.battery.FlymeBatteryMeterView", view -> {
            ModuleConfig config = ModuleConfig.load(view.getContext());
            TRACKED_BATTERY_VIEWS.put(view, Boolean.TRUE);
            ensureConfigRefreshObserver(view.getContext());
            if (!config.enabled) {
                return;
            }
            BatteryViewState state = rememberBatteryViewState(view);
            if (isBatteryCodeDrawEnabled(config)) {
                syncBatteryViewLayoutIfNeeded(view, config, true);
            }
            if (shouldHideBatteryIconForCameraCircle(config)) {
                state.hiddenByCameraCircle = true;
                view.setVisibility(View.GONE);
            }
        });
        if (startup.batteryCodeDrawEnabled) {
            hookFlymeBatteryMeterViewDraw(loader);
            hookFlymeBatteryMeterViewMeasure(loader);
            hookBatteryDrawable(loader);
        }
        hookFlymeBatteryMeterViewApply(loader);
        hookFlymeBatteryMeterViewBatteryLevelChanged(loader);
        hookFlymeBatteryMeterViewConfigurationChanged(loader);
        hookFlymeBatteryMeterViewDarkChanged(loader);
    }

    private void hookCameraCircleBatterySwitch(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView", false, loader);
            Method draw = clazz.getDeclaredMethod("onDraw", Canvas.class);
            draw.setAccessible(true);
            hook(draw).intercept(chain -> {
                if (CircleBatteryDynamics.draw(chain.getThisObject(), (Canvas) chain.getArg(0))) return null;
                return chain.proceed();
            });
            CircleBatteryDynamics.enableDrawing();
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Circle battery custom drawing unavailable", t);
        }

        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.camera.CameraStateController", false, loader);
            Method method = clazz.getDeclaredMethod("initBlackWindowLp");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                resetCameraCircleWindowSize(chain.getThisObject());
                scheduleCameraCircleBatteryRefresh(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CameraStateController.initBlackWindowLp", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.camera.CameraStateController", false, loader);
            Method method = clazz.getDeclaredMethod("initBatteryWindowLp");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object controller = chain.getThisObject();
                resetCameraCircleWindowSize(controller);
                applyCameraCircleBatteryPosition(controller, result, ModuleConfig.load(null));
                scheduleCameraCircleBatteryRefresh(controller);
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CameraStateController.initBatteryWindowLp", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.camera.CameraStateController", false, loader);
            Method method = clazz.getDeclaredMethod("isUserRequestCircleBattery");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                CAMERA_STATE_CONTROLLER = chain.getThisObject();
                ModuleConfig config = ModuleConfig.load(null);
                applyCameraCircleBatteryGeometry(CAMERA_STATE_CONTROLLER, config);
                scheduleCameraCircleBatteryRefresh(CAMERA_STATE_CONTROLLER);
                return isCameraCircleBatteryEnabled(config);
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CameraStateController.isUserRequestCircleBattery", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            Method method = clazz.getDeclaredMethod("isShowingCircleBattery");
            method.setAccessible(true);
            hook(method).intercept(chain ->
                    isCameraCircleBatteryEnabled(ModuleConfig.load(null)));
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook FlymeBatteryMeterView.isShowingCircleBattery", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView", false, loader);
            Method method = clazz.getDeclaredMethod("apply");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                applyCameraCircleBatteryTint(chain.getThisObject(), ModuleConfig.load(null));
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CircleBatteryLottieAnimationView.apply", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView", false, loader);
            Method method = clazz.getDeclaredMethod("onDarkChanged", ArrayList.class, float.class,
                    int.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                applyCameraCircleBatteryTint(chain.getThisObject(), ModuleConfig.load(null));
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CircleBatteryLottieAnimationView.onDarkChanged", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView", false, loader);
            Method method = clazz.getDeclaredMethod("onLockWallpaperColorChanged");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                applyCameraCircleBatteryTint(chain.getThisObject(), ModuleConfig.load(null));
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CircleBatteryLottieAnimationView.onLockWallpaperColorChanged", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.CircleBatteryLottieAnimationView", false, loader);
            Method method = clazz.getDeclaredMethod("onKeyguardVisibilityChanged", boolean.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                applyCameraCircleBatteryTint(chain.getThisObject(), ModuleConfig.load(null));
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CircleBatteryLottieAnimationView.onKeyguardVisibilityChanged", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.camera.CameraStateController", false, loader);
            Method method = clazz.getDeclaredMethod("shouldShowCircleBatteryView", boolean.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                return STATUS_BAR_WINDOW_SHOWING && Boolean.TRUE.equals(result);
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CameraStateController.shouldShowCircleBatteryView", t);
        }
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.camera.CameraStateController", false, loader);
            Method method = clazz.getDeclaredMethod("updateBatteryViewVisibility", boolean.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                hideTrackedBatteryIconsIfNeeded(ModuleConfig.load(null));
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook CameraStateController.updateBatteryViewVisibility", t);
        }
    }

    private void hookStatusBarWindowState(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.window.StatusBarWindowStateController",
                    false, loader);
            Method method = clazz.getDeclaredMethod("setWindowState", int.class, int.class,
                    int.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object windowType = chain.getArg(1);
                Object windowState = chain.getArg(2);
                if (windowType instanceof Integer && windowState instanceof Integer
                        && ((Integer) windowType) == 1) {
                    STATUS_BAR_WINDOW_SHOWING = ((Integer) windowState) == 0;
                    for (BatteryViewState state : BATTERY_VIEW_STATES.values()) {
                        if (state.chargingPower != null && state.phoneStatusBarBattery) {
                            state.chargingPower.setStatusBarVisible(STATUS_BAR_WINDOW_SHOWING);
                        }
                    }
                    CircleBatteryDynamics.setStatusBarVisible(STATUS_BAR_WINDOW_SHOWING);
                    refreshCameraCircleBatteryWindow();
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook StatusBarWindowStateController.setWindowState", t);
        }
    }

    public static MBackConfigSnapshot loadMBackConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        return new MBackConfigSnapshot(config);
    }

    public static WindowModeSideGestureConfigSnapshot loadWindowModeSideGestureConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        return new WindowModeSideGestureConfigSnapshot(config);
    }

    public static ImeConfigSnapshot loadImeConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        return new ImeConfigSnapshot(config);
    }

    public static ClockConfigSnapshot loadClockConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        return new ClockConfigSnapshot(config, context);
    }

    public static NotificationConfigSnapshot loadNotificationConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        NotificationConfigSnapshot snapshot = notificationConfigSnapshot;
        if (snapshot == null || snapshot.source != config) {
            snapshot = new NotificationConfigSnapshot(config);
            notificationConfigSnapshot = snapshot;
        }
        return snapshot;
    }

    public static LauncherRecentsConfigSnapshot loadLauncherRecentsConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        LauncherRecentsConfigSnapshot snapshot = launcherRecentsConfigSnapshot;
        if (launcherRecentsConfigSource == config && snapshot != null) {
            return snapshot;
        }
        snapshot = new LauncherRecentsConfigSnapshot(config);
        launcherRecentsConfigSnapshot = snapshot;
        launcherRecentsConfigSource = config;
        return snapshot;
    }

    public static LauncherAppearanceConfigSnapshot loadLauncherAppearanceConfig(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        return new LauncherAppearanceConfigSnapshot(config);
    }

    public static void logMBackWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static void logWindowModeWarning(String message, Throwable throwable) {
        if (!OneStepFlowLog.isEnabled()) {
            return;
        }
        android.util.Log.w(OneStepFlowLog.TAG,
                "flow=side-workbench event=windowmode_warning " + message, throwable);
    }

    public static boolean isCarLinkExpandAppsEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.carLinkExpandAppsEnabled;
    }

    public static boolean isCarLinkNeteaseColdStartFixEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.carLinkNeteaseColdStartFixEnabled;
    }

    public static boolean isCarLinkDayNightIsolationEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.carLinkDayNightIsolationEnabled;
    }

    public static boolean isCarLinkPeriodicRedrawDisabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.carLinkPeriodicRedrawDisabled;
    }

    public static boolean isCarLinkTouchLogFilterEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.carLinkTouchLogFilterEnabled;
    }

    public static boolean isCarLinkTaskListenerCleanupEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.carLinkTaskListenerCleanupEnabled;
    }

    public static void logCarLinkWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static void logImeWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static void logClockWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static void logConnectionRateWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static void logNotificationWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static void logLauncherWarning(String message, Throwable throwable) {
        FlymeStatusBarSizer module = MODULE;
        if (module != null) {
            module.log(android.util.Log.WARN, TAG, message, throwable);
        }
    }

    public static boolean isOneMindPerfDisableEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.oneMindPerfDisableEnabled;
    }

    public static boolean isMzSafeBackgroundOptimizationEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.mzSafeBackgroundOptimizationEnabled;
    }

    public static boolean isPackageInstallerSafetyBypassEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled && config.packageInstallerSafetyBypassEnabled;
    }

    public static boolean isPackageInstallerDetailsEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.enabled
                && config.packageInstallerSafetyBypassEnabled
                && config.packageInstallerDetailsEnabled;
    }

    public static boolean isOneMindLogcatEnabled() {
        ModuleConfig config = ModuleConfig.load(null);
        return config != null && config.oneMindLogcatEnabled;
    }

    public static void logOneMindStatus(String message) {
        if (isOneMindLogcatEnabled()) {
            android.util.Log.i(ONEMIND_LOG_TAG, message == null ? "" : message);
        }
    }

    public static void logOneMindWarning(String message, Throwable throwable) {
        if (isOneMindLogcatEnabled()) {
            android.util.Log.w(ONEMIND_LOG_TAG, message == null ? "" : message, throwable);
        }
    }

    public static void logOneMindConfigSnapshot(String prefix) {
        ModuleConfig config = ModuleConfig.load(null);
        if (config == null || !config.oneMindLogcatEnabled) {
            return;
        }
        android.util.Log.i(ONEMIND_LOG_TAG, (prefix == null ? "" : prefix)
                + ", moduleEnabled=" + config.enabled
                + ", disablePerf=" + config.oneMindPerfDisableEnabled
                + ", logcat=true");
    }

    public static void recordOneMindHooksInstalled() {
        synchronized (ONEMIND_HOOK_STATUS_LOCK) {
            ONEMIND_HOOK_INTERCEPT_COUNT = 0;
            ONEMIND_HOOK_LAST_WRITE_UPTIME_MS = 0L;
        }
        logOneMindStatus("hook loaded, status kept in PPS process/logcat");
    }

    public static void recordOneMindPerfIntercept(String hookPoint) {
        long now = SystemClock.elapsedRealtime();
        synchronized (ONEMIND_HOOK_STATUS_LOCK) {
            ONEMIND_HOOK_INTERCEPT_COUNT += 1;
            if (ONEMIND_HOOK_INTERCEPT_COUNT != 1
                    && now - ONEMIND_HOOK_LAST_WRITE_UPTIME_MS < 1000L) {
                return;
            }
            ONEMIND_HOOK_LAST_WRITE_UPTIME_MS = now;
            logOneMindStatus("intercepted " + hookPoint
                    + ", count=" + ONEMIND_HOOK_INTERCEPT_COUNT);
        }
    }

    private static boolean isWifiPerfLoggingEnabled() {
        ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
        return config != null && config.wifiPerfLoggingEnabled;
    }

    private static long nextWifiPerfEventId() {
        synchronized (WIFI_PERF_LOCK) {
            WIFI_PERF_EVENT_SEQ += 1L;
            return WIFI_PERF_EVENT_SEQ;
        }
    }

    private static void logWifiPerf(String stage, String message) {
        if (!isWifiPerfLoggingEnabled()) {
            return;
        }
        android.util.Log.d(TAG, "[wifi-perf][" + Thread.currentThread().getName()
                + "][" + stage + "] " + message);
    }

    private static void logWifiPerf(long eventId, String stage, String message) {
        if (!isWifiPerfLoggingEnabled()) {
            return;
        }
        android.util.Log.d(TAG, "[wifi-perf#" + eventId + "][" + Thread.currentThread().getName()
                + "][" + stage + "] " + message);
    }

    private static String formatDurationNs(long durationNs) {
        long micros = Math.max(0L, durationNs) / 1000L;
        long millis = micros / 1000L;
        long fraction = micros % 1000L;
        if (fraction < 10L) {
            return millis + ".00" + fraction + "ms";
        }
        if (fraction < 100L) {
            return millis + ".0" + fraction + "ms";
        }
        return millis + "." + fraction + "ms";
    }

    private static void appendWifiPerfChange(StringBuilder builder, String name,
                                             Object before, Object after) {
        if (builder == null) {
            return;
        }
        if (builder.length() > 0) {
            builder.append(", ");
        }
        builder.append(name).append('=').append(before).append("->").append(after);
    }

    private static String describeWifiViewForPerf(View view) {
        if (view == null) {
            return "view=null";
        }
        return "view@" + Integer.toHexString(System.identityHashCode(view))
                + ",id=" + getSystemUiIdName(view)
                + ",slot=" + resolveWifiSlot(view)
                + ",visibility=" + describeVisibility(view.getVisibility());
    }

    private static String describeWifiDrawableForPerf(Drawable drawable) {
        if (drawable == null) {
            return "drawable=null";
        }
        String className = drawable.getClass().getSimpleName();
        if (TextUtils.isEmpty(className)) {
            className = drawable.getClass().getName();
        }
        return "drawable=" + className + ",levelBits=" + drawable.getLevel();
    }

    private static String describeWifiAssignmentForPerf(ImageView view, int assignmentType, int resId,
                                                        Icon icon, Drawable drawable) {
        String type;
        switch (assignmentType) {
            case SIGNAL_IMAGE_ASSIGNMENT_RESOURCE:
                type = "resource";
                break;
            case SIGNAL_IMAGE_ASSIGNMENT_ICON:
                type = "icon";
                break;
            case SIGNAL_IMAGE_ASSIGNMENT_DRAWABLE:
                type = "drawable";
                break;
            default:
                type = "unknown";
                break;
        }
        int iconResId = resolveIconResourceId(icon);
        int effectiveResId = resId != 0 ? resId : iconResId;
        return "assignment=" + type
                + ",resId=" + effectiveResId
                + ",resName=" + resolveResourceName(view == null ? null : view.getContext(), effectiveResId)
                + ",iconType=" + describeIconType(icon)
                + ",drawable=" + describeWifiDrawableForPerf(drawable);
    }

    private static String describeWifiControllerStateForPerf(Object currentState) {
        if (currentState == null) {
            return "state=null";
        }
        return "level=" + ReflectUtils.getIntField(currentState, "level", -1)
                + ",viceLevel=" + ReflectUtils.getIntField(currentState, "viceLevel", -1)
                + ",connected=" + ReflectUtils.getBooleanField(currentState, "connected", false)
                + ",viceConnected=" + ReflectUtils.getBooleanField(currentState, "viceConnected", false)
                + ",enabled=" + ReflectUtils.getBooleanField(currentState, "enabled", false)
                + ",viceEnabled=" + ReflectUtils.getBooleanField(currentState, "viceEnabled", false)
                + ",activityIn=" + ReflectUtils.getBooleanField(currentState, "activityIn", false)
                + ",activityOut=" + ReflectUtils.getBooleanField(currentState, "activityOut", false)
                + ",inet=" + ReflectUtils.getIntField(currentState, "inetCondition", -1);
    }

    private static String describeWifiIconStateForPerf(Object wifiIconState) {
        if (wifiIconState == null) {
            return "wifiIconState=null";
        }
        return "slot=" + safeToString(ReflectUtils.getField(wifiIconState, "slot"))
                + ",resId=" + ReflectUtils.getIntField(wifiIconState, "resId", -1)
                + ",visible=" + ReflectUtils.getBooleanField(wifiIconState, "visible", false)
                + ",activityIn=" + ReflectUtils.getBooleanField(wifiIconState, "activityIn", false)
                + ",activityOut=" + ReflectUtils.getBooleanField(wifiIconState, "activityOut", false);
    }

    private static String describeFlymeWifiViewForPerf(Object wifiView) {
        if (!(wifiView instanceof View)) {
            return "flymeView=null";
        }
        View root = (View) wifiView;
        Object iconView = ReflectUtils.getField(wifiView, "mWifiIcon");
        return "root@" + Integer.toHexString(System.identityHashCode(root))
                + ",slot=" + safeToString(ReflectUtils.getField(wifiView, "mSlot"))
                + ",visibility=" + describeVisibility(root.getVisibility())
                + ",icon={" + describeWifiViewForPerf(iconView instanceof View ? (View) iconView : null) + "}";
    }

    public static void rememberSystemUiContext(Context context) {
        ModuleConfig.rememberSystemUiContext(context);
    }

    public void intercept(Method method, XposedInterface.Hooker hooker) {
        OneStepFlowLog.hookResolved(method);
        hook(method).intercept(hooker);
        OneStepFlowLog.hookInstalled(method);
    }

    public <T> void intercept(Constructor<T> constructor, XposedInterface.Hooker hooker) {
        OneStepFlowLog.hookResolved(constructor);
        hook(constructor).intercept(hooker);
        OneStepFlowLog.hookInstalled(constructor);
    }

    @SuppressWarnings("rawtypes")
    public static XposedInterface.Invoker getMethodInvokerCompat(Method method) {
        FlymeStatusBarSizer module = MODULE;
        if (module == null || method == null) {
            return null;
        }
        try {
            return module.getInvoker(method);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("rawtypes")
    public static XposedInterface.CtorInvoker getConstructorInvokerCompat(
            Constructor<?> constructor) {
        FlymeStatusBarSizer module = MODULE;
        if (module == null || constructor == null) {
            return null;
        }
        try {
            return module.getInvoker(constructor);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void hookSignalImageAssignments() {
        try {
            Method setImageResource = ImageView.class.getDeclaredMethod("setImageResource", int.class);
            setImageResource.setAccessible(true);
            hook(setImageResource).intercept(chain -> {
                Object target = chain.getThisObject();
                if (target instanceof ImageView
                        && interceptWifiImageAssignment((ImageView) target,
                                ((Integer) chain.getArg(0)).intValue(), null, null)) {
                    return null;
                }
                Object result = chain.proceed();
                if (target instanceof ImageView) {
                    onSignalImageResourceAssigned((ImageView) target, ((Integer) chain.getArg(0)).intValue());
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook ImageView.setImageResource", t);
        }
        try {
            Method setImageIcon = ImageView.class.getDeclaredMethod("setImageIcon", Icon.class);
            setImageIcon.setAccessible(true);
            hook(setImageIcon).intercept(chain -> {
                Object target = chain.getThisObject();
                if (target instanceof ImageView
                        && interceptWifiImageAssignment((ImageView) target,
                                0, (Icon) chain.getArg(0), null)) {
                    return null;
                }
                Object result = chain.proceed();
                if (target instanceof ImageView) {
                    onSignalImageIconAssigned((ImageView) target, (Icon) chain.getArg(0));
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook ImageView.setImageIcon", t);
        }
        try {
            Method setImageDrawable = ImageView.class.getDeclaredMethod("setImageDrawable", Drawable.class);
            setImageDrawable.setAccessible(true);
            hook(setImageDrawable).intercept(chain -> {
                Object target = chain.getThisObject();
                if (target instanceof ImageView
                        && interceptWifiImageAssignment((ImageView) target,
                                0, null, (Drawable) chain.getArg(0))) {
                    return null;
                }
                Object result = chain.proceed();
                if (target instanceof ImageView) {
                    onSignalImageDrawableAssigned((ImageView) target, (Drawable) chain.getArg(0));
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook ImageView.setImageDrawable", t);
        }
    }

    private void hookLocationBasedMobileActivityVisibility(ClassLoader loader) {
        hookLocationBasedMobileActivityVisibility(loader, "getActivityInVisible");
        hookLocationBasedMobileActivityVisibility(loader, "getActivityOutVisible");
        hookLocationBasedMobileActivityVisibility(loader, "getActivityContainerVisible");
    }

    private void hookWifiActivityVisibility(ClassLoader loader) {
        hookLocationBasedWifiActivityVisibility(loader, "isActivityInViewVisible");
        hookLocationBasedWifiActivityVisibility(loader, "isActivityOutViewVisible");
        hookLocationBasedWifiActivityVisibility(loader, "isActivityContainerVisible");
        hookFlymeViceWifiVisibility(loader);
        hookWifiSignalControllerIconIds(loader);
    }

    private void hookLocationBasedWifiActivityVisibility(ClassLoader loader, String methodName) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.pipeline.wifi.ui.viewmodel.LocationBasedWifiViewModel",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(methodName);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isWifiCodeDrawEnabled(config)) {
                    return result;
                }
                Object falseFlow = getSignalActivityFalseFlow(loader);
                return falseFlow != null ? falseFlow : result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook LocationBasedWifiViewModel." + methodName, t);
        }
    }

    private void hookFlymeWifiViewPerf(ClassLoader loader) {
        try {
            Class<?> viewClass = Class.forName(
                    "com.flyme.systemui.statusbar.net.wifi.FlymeStatusBarWifiView",
                    false,
                    loader);
            Class<?> stateClass = Class.forName(
                    "com.flyme.systemui.statusbar.net.wifi.WifiIconState",
                    false,
                    loader);
            Method applyWifiState = viewClass.getDeclaredMethod("applyWifiState", stateClass);
            applyWifiState.setAccessible(true);
            hook(applyWifiState).intercept(chain -> {
                boolean debug = isWifiPerfLoggingEnabled();
                long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
                Object result = chain.proceed();
                if (debug) {
                    long eventId = LAST_WIFI_PERF_EVENT_ID;
                    logWifiPerf(eventId, "flymeView.applyWifiState",
                            "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                    + ",state={" + describeWifiIconStateForPerf(chain.getArg(0)) + "},"
                                    + describeFlymeWifiViewForPerf(chain.getThisObject()));
                }
                return result;
            });
            Method updateState = viewClass.getDeclaredMethod("updateState", stateClass);
            updateState.setAccessible(true);
            hook(updateState).intercept(chain -> {
                boolean debug = isWifiPerfLoggingEnabled();
                long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
                Object result = chain.proceed();
                if (debug) {
                    long eventId = LAST_WIFI_PERF_EVENT_ID;
                    logWifiPerf(eventId, "flymeView.updateState",
                            "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                    + ",result=" + safeToString(result)
                                    + ",state={" + describeWifiIconStateForPerf(chain.getArg(0)) + "},"
                                    + describeFlymeWifiViewForPerf(chain.getThisObject()));
                }
                return result;
            });
            Method initViewState = viewClass.getDeclaredMethod("initViewState");
            initViewState.setAccessible(true);
            hook(initViewState).intercept(chain -> {
                boolean debug = isWifiPerfLoggingEnabled();
                long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
                Object result = chain.proceed();
                if (debug) {
                    long eventId = LAST_WIFI_PERF_EVENT_ID;
                    Object state = ReflectUtils.getField(chain.getThisObject(), "mState");
                    logWifiPerf(eventId, "flymeView.initViewState",
                            "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                    + ",state={" + describeWifiIconStateForPerf(state) + "},"
                                    + describeFlymeWifiViewForPerf(chain.getThisObject()));
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeStatusBarWifiView perf hooks", t);
        }
    }

    private void hookFlymeViceWifiVisibility(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.statusbar.net.wifi.FlymeWifiSignalPolicy",
                    false,
                    loader);
            Class<?> stateClass = Class.forName(
                    "com.flyme.systemui.statusbar.net.wifi.WifiIconState",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("updateViceWifiIconWithState", stateClass);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isWifiCodeDrawEnabled(config)) {
                    return chain.proceed();
                }
                Object iconController = ReflectUtils.getField(chain.getThisObject(), "mIconController");
                if (iconController != null) {
                    ReflectUtils.invokeMethod(iconController, "setIconVisibility",
                            new Class[]{String.class, boolean.class},
                            WIFI_SLOT_VICE,
                            false);
                }
                return null;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook FlymeWifiSignalPolicy.updateViceWifiIconWithState", t);
        }
    }

    private void hookWifiSignalControllerIconIds(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.connectivity.WifiSignalController",
                    false,
                    loader);
            Method currentMethod = clazz.getDeclaredMethod("getCurrentIconId");
            currentMethod.setAccessible(true);
            hook(currentMethod).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isWifiCodeDrawEnabled(config) || !(result instanceof Integer)) {
                    return result;
                }
                return resolveWifiSignalControllerInactiveIconId(chain.getThisObject(), false,
                        (Integer) result);
            });
            Method viceMethod = clazz.getDeclaredMethod("getViceCurrentIconId");
            viceMethod.setAccessible(true);
            hook(viceMethod).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isWifiCodeDrawEnabled(config) || !(result instanceof Integer)) {
                    return result;
                }
                return resolveWifiSignalControllerInactiveIconId(chain.getThisObject(), true,
                        (Integer) result);
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook WifiSignalController.getCurrentIconId/getViceCurrentIconId", t);
        }
    }

    private static int resolveWifiSignalControllerInactiveIconId(Object controller,
                                                                 boolean vice,
                                                                 int fallback) {
        if (controller == null) {
            return fallback;
        }
        Object currentState = ReflectUtils.getField(controller, "mCurrentState");
        if (currentState == null) {
            return fallback;
        }
        Object iconGroup = resolveWifiSignalControllerIconGroup(controller, currentState, vice);
        if (iconGroup == null) {
            return fallback;
        }
        int inetCondition = ReflectUtils.getIntField(currentState, "inetCondition", 0);
        inetCondition = Math.max(0, Math.min(inetCondition, 1));
        if (vice) {
            boolean connected = ReflectUtils.getBooleanField(currentState, "viceConnected", false);
            if (connected) {
                int[][] sbIcons = (int[][]) ReflectUtils.getField(iconGroup, "sbIcons");
                int level = sanitizeWifiLevel(ReflectUtils.getIntField(currentState, "viceLevel", -1));
                return resolveWifiSignalControllerSbIcon(sbIcons, inetCondition, level, fallback);
            }
            boolean enabled = ReflectUtils.getBooleanField(currentState, "viceEnabled", false);
            if (enabled) {
                return ReflectUtils.getIntField(iconGroup, "sbDiscState", fallback);
            }
            return ReflectUtils.getIntField(iconGroup, "sbNullState", fallback);
        }
        boolean connected = ReflectUtils.getBooleanField(currentState, "connected", false);
        if (connected) {
            int[][] sbIcons = (int[][]) ReflectUtils.getField(iconGroup, "sbIcons");
            int level = sanitizeWifiLevel(ReflectUtils.getIntField(currentState, "level", -1));
            return resolveWifiSignalControllerSbIcon(sbIcons, inetCondition, level, fallback);
        }
        boolean enabled = ReflectUtils.getBooleanField(currentState, "enabled", false);
        if (enabled) {
            return ReflectUtils.getIntField(iconGroup, "sbDiscState", fallback);
        }
        return ReflectUtils.getIntField(iconGroup, "sbNullState", fallback);
    }

    private static Object resolveWifiSignalControllerIconGroup(Object controller,
                                                               Object currentState,
                                                               boolean vice) {
        if (controller == null || currentState == null) {
            return null;
        }
        if (vice) {
            int standard = ReflectUtils.getIntField(currentState, "viceWifiStandard", 0);
            if (standard == 4) {
                return ReflectUtils.getField(controller, "mWifi4IconGroup");
            }
            if (standard == 5) {
                return ReflectUtils.getField(controller, "mWifi5IconGroup");
            }
            if (standard == 6) {
                return ReflectUtils.getField(controller, "mWifi6IconGroup");
            }
            return ReflectUtils.getField(controller, "mDefaultWifiIconGroup");
        }
        int standard = ReflectUtils.getIntField(currentState, "wifiStandard", 0);
        if (standard == 4) {
            return ReflectUtils.getField(controller, "mWifi4IconGroup");
        }
        if (standard == 5) {
            return ReflectUtils.getField(controller, "mWifi5IconGroup");
        }
        if (standard == 6) {
            return ReflectUtils.getField(controller, "mWifi6IconGroup");
        }
        if (standard == 8) {
            return ReflectUtils.getField(controller, "mWifi7IconGroup");
        }
        return ReflectUtils.getField(controller, "mDefaultWifiIconGroup");
    }

    private static int resolveWifiSignalControllerSbIcon(int[][] sbIcons,
                                                         int inetCondition,
                                                         int level,
                                                         int fallback) {
        if (sbIcons == null || sbIcons.length == 0) {
            return fallback;
        }
        int conditionIndex = Math.max(0, Math.min(inetCondition, sbIcons.length - 1));
        int[] icons = sbIcons[conditionIndex];
        if (icons == null || icons.length == 0) {
            return fallback;
        }
        int levelIndex = sanitizeWifiLevel(level);
        if (levelIndex < 0) {
            levelIndex = 0;
        }
        levelIndex = Math.min(levelIndex, icons.length - 1);
        return icons[levelIndex];
    }

    private void hookLocationBasedMobileActivityVisibility(ClassLoader loader, String methodName) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.pipeline.mobile.ui.viewmodel.LocationBasedMobileViewModel",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod(methodName);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isSignalCodeDrawEnabled(config)) {
                    return result;
                }
                Object falseFlow = getSignalActivityFalseFlow(loader);
                return falseFlow != null ? falseFlow : result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook LocationBasedMobileViewModel." + methodName, t);
        }
    }

    private static Object getSignalActivityFalseFlow(ClassLoader loader) {
        Object cached = SIGNAL_ACTIVITY_FALSE_FLOW;
        if (cached != null) {
            return cached;
        }
        synchronized (SIGNAL_ACTIVITY_FALSE_FLOW_LOCK) {
            cached = SIGNAL_ACTIVITY_FALSE_FLOW;
            if (cached != null) {
                return cached;
            }
            try {
                Class<?> stateFlowKtClass = Class.forName(
                        "kotlinx.coroutines.flow.StateFlowKt",
                        false,
                        loader);
                Method method = stateFlowKtClass.getDeclaredMethod("MutableStateFlow", Object.class);
                method.setAccessible(true);
                cached = method.invoke(null, Boolean.FALSE);
                SIGNAL_ACTIVITY_FALSE_FLOW = cached;
                return cached;
            } catch (Throwable t) {
                FlymeStatusBarSizer module = MODULE;
                if (module != null) {
                    module.log(android.util.Log.WARN, TAG,
                            "Failed to create constant false StateFlow for mobile activity visibility",
                            t);
                }
                return null;
            }
        }
    }

    private void hookSignalDrawableLevelChanges(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.android.settingslib.graph.SignalDrawable", false, loader);
            Method method = clazz.getDeclaredMethod("onLevelChange", int.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof Drawable) {
                    Drawable drawable = (Drawable) target;
                    int rawLevel = chain.getArg(0) instanceof Integer ? (Integer) chain.getArg(0) : drawable.getLevel();
                    onSignalDrawableLevelChanged(drawable, rawLevel);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook SignalDrawable.onLevelChange", t);
        }
    }

    private void hookSubscriptionManager(boolean simulateSubscriptions) {
        try {
            Method method = SubscriptionManager.class.getDeclaredMethod("getActiveSubscriptionInfoCount");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (isTelephonyDebugEnabled(config)) {
                    int count = resolveTelephonyDebugActiveSubscriptionCount(config);
                    LAST_ACTIVE_SUBSCRIPTION_COUNT = count;
                    return count;
                }
                if (result instanceof Integer) {
                    LAST_ACTIVE_SUBSCRIPTION_COUNT = (Integer) result;
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook SubscriptionManager.getActiveSubscriptionInfoCount", t);
        }
        if (!simulateSubscriptions) return;
        try {
            Method method = SubscriptionManager.class.getDeclaredMethod("getDefaultDataSubscriptionId");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (isTelephonyDebugEnabled(config)) {
                    return resolveTelephonyDebugDefaultDataSubId(config);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook SubscriptionManager.getDefaultDataSubscriptionId", t);
        }
    }

    private void hookTelephonyCreateForSubscriptionId() {
        try {
            Method method = TelephonyManager.class.getDeclaredMethod("createForSubscriptionId", int.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (result instanceof TelephonyManager && chain.getArg(0) instanceof Integer) {
                    TELEPHONY_MANAGER_SUB_IDS.put((TelephonyManager) result, (Integer) chain.getArg(0));
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook TelephonyManager.createForSubscriptionId", t);
        }
    }

    private void hookTelephonyGetDataNetworkType() {
        try {
            Method method = TelephonyManager.class.getDeclaredMethod("getDataNetworkType");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (!(chain.getThisObject() instanceof TelephonyManager)) {
                    return result;
                }
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                int subId = resolveEffectiveTelephonyDebugSubId(
                        config,
                        resolveSubIdFromTelephonyManager(chain.getThisObject()));
                int networkType = resolveTelephonyDebugNetworkType(config, subId);
                return networkType != Integer.MIN_VALUE ? networkType : result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook TelephonyManager.getDataNetworkType", t);
        }
    }

    private void hookTelephonyGetSignalStrength() {
        try {
            Method method = TelephonyManager.class.getDeclaredMethod("getSignalStrength");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isSignalCodeDrawEnabled(config)
                        && !isTelephonyDebugEnabled(config)) {
                    return result;
                }
                if (target instanceof TelephonyManager && result instanceof SignalStrength) {
                    int subId = resolveEffectiveTelephonyDebugSubId(
                            config,
                            resolveSubIdFromTelephonyManager(target));
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        SIGNAL_STRENGTH_SUB_IDS.put((SignalStrength) result, subId);
                        LAST_SIGNAL_SUB_ID = subId;
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook TelephonyManager.getSignalStrength", t);
        }
    }

    private void hookTelephonyGetServiceState() {
        try {
            Method method = TelephonyManager.class.getDeclaredMethod("getServiceState");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (!(chain.getThisObject() instanceof TelephonyManager) || !(result instanceof ServiceState)) {
                    return result;
                }
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                int subId = resolveEffectiveTelephonyDebugSubId(
                        config,
                        resolveSubIdFromTelephonyManager(chain.getThisObject()));
                if (SubscriptionManager.isValidSubscriptionId(subId)) {
                    SERVICE_STATE_SUB_IDS.put((ServiceState) result, subId);
                    rememberMobileTypeSubState(subId);
                    LAST_SERVICE_STATE_SUB_ID = subId;
                }
                if (isInternalMobileTypeQueryActive()) {
                    return result;
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook TelephonyManager.getServiceState", t);
        }
    }

    private void hookSignalStrengthGetLevel() {
        try {
            Method method = SignalStrength.class.getDeclaredMethod("getLevel");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                if (!isSignalCodeDrawEnabled(config)
                        && !isTelephonyDebugEnabled(config)) {
                    return result;
                }
                if (result instanceof Integer) {
                    Object target = chain.getThisObject();
                    int level = (Integer) result;
                    int subId = target instanceof SignalStrength
                            ? resolveEffectiveTelephonyDebugSubId(
                            config,
                            SIGNAL_STRENGTH_SUB_IDS.get(target) == null
                                    ? SubscriptionManager.INVALID_SUBSCRIPTION_ID
                                    : SIGNAL_STRENGTH_SUB_IDS.get(target))
                            : SubscriptionManager.INVALID_SUBSCRIPTION_ID;
                    int spoofedLevel = resolveTelephonyDebugSignalLevel(config, subId);
                    if (spoofedLevel >= 0) {
                        result = spoofedLevel;
                        level = spoofedLevel;
                    }
                    LAST_CELLULAR_LEVEL = level;
                    if (target instanceof SignalStrength) {
                        if (SubscriptionManager.isValidSubscriptionId(subId)
                                && !isInternalSignalLevelQueryActive()) {
                            LAST_SIGNAL_SUB_ID = subId;
                            updateSignalLevelSubState(subId, level, "SignalStrength.getLevel");
                        }
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook SignalStrength.getLevel", t);
        }
    }

    private void hookSignalStrengthCallbacks(ClassLoader loader) {
        hookSignalStrengthCallback(loader,
                "com.android.settingslib.mobile.MobileStatusTracker$MobileTelephonyCallback");
        hookSignalStrengthCallback(loader,
                "com.android.systemui.statusbar.pipeline.mobile.data.repository.prod.MobileConnectionRepositoryImpl$callbackEvents$1$1$callback$1");
        hookSignalStrengthCallback(loader,
                "com.android.systemui.statusbar.pipeline.mobile.data.repository.prod.MobileConnectionRepositoryKairosImpl$callbackEvents$1$2$callback$1");
    }

    private void hookSignalStrengthCallback(ClassLoader loader, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            Method method = clazz.getDeclaredMethod("onSignalStrengthsChanged", SignalStrength.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object arg = chain.getArg(0);
                if (!(arg instanceof SignalStrength)) {
                    return result;
                }
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                int subId = resolveEffectiveTelephonyDebugSubId(
                        config,
                        resolveTelephonyCallbackSubId(chain.getThisObject()));
                if (!SubscriptionManager.isValidSubscriptionId(subId)) {
                    return result;
                }
                SignalStrength signalStrength = (SignalStrength) arg;
                SIGNAL_STRENGTH_SUB_IDS.put(signalStrength, subId);
                LAST_SIGNAL_SUB_ID = subId;
                updateSignalLevelSubState(subId, signalStrength.getLevel(),
                        className + ".onSignalStrengthsChanged");
                scheduleTrackedSignalIconRefreshForSignalSubId(subId);
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook " + className + ".onSignalStrengthsChanged", t);
        }
    }

    private void hookTelephonyDisplayInfoAccess() {
        try {
            Method method = TelephonyDisplayInfo.class.getDeclaredMethod("getNetworkType");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (result instanceof Integer && chain.getThisObject() instanceof TelephonyDisplayInfo) {
                    TelephonyDisplayInfo displayInfo = (TelephonyDisplayInfo) chain.getThisObject();
                    int rawNetworkType = (Integer) result;
                    ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                    int previousDisplayInfoSubId = LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID;
                    int previousLastNetworkType = LAST_MOBILE_TYPE_NETWORK_TYPE;
                    TelephonyDisplayInfoState state = rememberTelephonyDisplayInfoState(displayInfo);
                    int subId = resolveEffectiveTelephonyDebugSubId(config, state.subId);
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        state.subId = subId;
                    }
                    int spoofedNetworkType = resolveTelephonyDebugNetworkType(config, state.subId);
                    if (spoofedNetworkType != Integer.MIN_VALUE) {
                        result = spoofedNetworkType;
                    }
                    LAST_MOBILE_TYPE_RAW_NETWORK_TYPE = rawNetworkType;
                    state.networkType = (Integer) result;
                    MobileTypeSubState subState = resolveObservedMobileTypeSubState(displayInfo, state);
                    int previousObservedNetworkType = subState == null
                            ? Integer.MIN_VALUE
                            : subState.networkType;
                    if (subState != null) {
                        subState.networkType = state.networkType;
                    }
                    LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID = state.subId;
                    LAST_MOBILE_TYPE_NETWORK_TYPE = state.networkType;
                    if (isInternalMobileTypeQueryActive()) {
                        return result;
                    }
                    boolean changed = previousDisplayInfoSubId != state.subId
                            || previousLastNetworkType != state.networkType
                            || (subState != null
                            && previousObservedNetworkType != subState.networkType);
                    if (!changed) {
                        return result;
                    }
                    scheduleTrackedSignalIconRefreshForMobileTypeSubId(state.subId);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook TelephonyDisplayInfo.getNetworkType", t);
        }
        try {
            Method method = TelephonyDisplayInfo.class.getDeclaredMethod("getOverrideNetworkType");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (result instanceof Integer && chain.getThisObject() instanceof TelephonyDisplayInfo) {
                    TelephonyDisplayInfo displayInfo = (TelephonyDisplayInfo) chain.getThisObject();
                    int rawOverrideNetworkType = (Integer) result;
                    ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                    int previousDisplayInfoSubId = LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID;
                    int previousLastOverrideNetworkType = LAST_MOBILE_TYPE_OVERRIDE_NETWORK_TYPE;
                    TelephonyDisplayInfoState state = rememberTelephonyDisplayInfoState(displayInfo);
                    int subId = resolveEffectiveTelephonyDebugSubId(config, state.subId);
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        state.subId = subId;
                    }
                    int spoofedOverrideNetworkType = resolveTelephonyDebugOverrideNetworkType(
                            config,
                            state.subId);
                    if (spoofedOverrideNetworkType != Integer.MIN_VALUE) {
                        result = spoofedOverrideNetworkType;
                    }
                    LAST_MOBILE_TYPE_RAW_OVERRIDE_NETWORK_TYPE = rawOverrideNetworkType;
                    state.overrideNetworkType = (Integer) result;
                    MobileTypeSubState subState = resolveObservedMobileTypeSubState(displayInfo, state);
                    int previousObservedOverrideNetworkType = subState == null
                            ? Integer.MIN_VALUE
                            : subState.overrideNetworkType;
                    if (subState != null) {
                        subState.overrideNetworkType = state.overrideNetworkType;
                    }
                    LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID = state.subId;
                    LAST_MOBILE_TYPE_OVERRIDE_NETWORK_TYPE = state.overrideNetworkType;
                    if (isInternalMobileTypeQueryActive()) {
                        return result;
                    }
                    boolean changed = previousDisplayInfoSubId != state.subId
                            || previousLastOverrideNetworkType != state.overrideNetworkType
                            || (subState != null
                            && previousObservedOverrideNetworkType != subState.overrideNetworkType);
                    if (!changed) {
                        return result;
                    }
                    scheduleTrackedSignalIconRefreshForMobileTypeSubId(state.subId);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook TelephonyDisplayInfo.getOverrideNetworkType", t);
        }
    }

    private void hookTelephonyDisplayInfoCallbacks(ClassLoader loader) {
        hookTelephonyDisplayInfoCallback(loader,
                "com.android.settingslib.mobile.MobileStatusTracker$MobileTelephonyCallback");
        hookTelephonyDisplayInfoCallback(loader,
                "com.android.systemui.statusbar.pipeline.mobile.data.repository.prod.MobileConnectionRepositoryImpl$callbackEvents$1$1$callback$1");
        hookTelephonyDisplayInfoCallback(loader,
                "com.android.systemui.statusbar.pipeline.mobile.data.repository.prod.MobileConnectionRepositoryKairosImpl$callbackEvents$1$2$callback$1");
        hookMobileTypeStateSyncCallback(loader,
                "com.android.settingslib.mobile.MobileStatusTracker$MobileTelephonyCallback");
        hookMobileTypeStateSyncCallback(loader,
                "com.android.systemui.statusbar.pipeline.mobile.data.repository.prod.MobileConnectionRepositoryImpl$callbackEvents$1$1$callback$1");
        hookMobileTypeStateSyncCallback(loader,
                "com.android.systemui.statusbar.pipeline.mobile.data.repository.prod.MobileConnectionRepositoryKairosImpl$callbackEvents$1$2$callback$1");
        hookActiveDataSubscriptionIdCallback(loader,
                "com.android.settingslib.mobile.MobileStatusTracker$MobileTelephonyCallback");
    }

    private void hookTelephonyDisplayInfoCallback(ClassLoader loader, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            Method method = clazz.getDeclaredMethod("onDisplayInfoChanged", TelephonyDisplayInfo.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object arg = chain.getArg(0);
                if (!(arg instanceof TelephonyDisplayInfo)) {
                    return result;
                }
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                int subId = resolveEffectiveTelephonyDebugSubId(
                        config,
                        resolveTelephonyCallbackSubId(chain.getThisObject()));
                if (!SubscriptionManager.isValidSubscriptionId(subId)) {
                    return result;
                }
                TelephonyDisplayInfo displayInfo = (TelephonyDisplayInfo) arg;
                bindTelephonyDisplayInfoToSubId(displayInfo, subId);
                primeTelephonyDisplayInfoState(displayInfo);
                scheduleTrackedSignalIconRefreshForMobileTypeSubId(subId);
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook " + className + ".onDisplayInfoChanged", t);
        }
    }

    private void hookActiveDataSubscriptionIdCallback(ClassLoader loader, String className) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            Method method = clazz.getDeclaredMethod("onActiveDataSubscriptionIdChanged", int.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                int subId = chain.getArg(0) instanceof Integer
                        ? (Integer) chain.getArg(0)
                        : SubscriptionManager.INVALID_SUBSCRIPTION_ID;
                subId = resolveEffectiveTelephonyDebugSubId(config, subId);
                syncMobileTypeSubStateFromLiveTelephony(ModuleConfig.getSystemUiContext(), subId);
                scheduleTrackedPrimarySignalIconRefresh();
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook " + className + ".onActiveDataSubscriptionIdChanged", t);
        }
    }

    private void hookMobileTypeStateSyncCallback(ClassLoader loader, String className) {
        hookMobileTypeStateSyncMethod(loader, className, "onServiceStateChanged", ServiceState.class);
        hookMobileTypeStateSyncMethod(loader, className, "onDataConnectionStateChanged",
                int.class, int.class);
    }

    private void hookMobileTypeStateSyncMethod(ClassLoader loader,
                                               String className,
                                               String methodName,
                                               Class<?>... parameterTypes) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            Method method = clazz.getDeclaredMethod(methodName, parameterTypes);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                int subId = resolveEffectiveTelephonyDebugSubId(
                        config,
                        resolveTelephonyCallbackSubId(chain.getThisObject()));
                if (!SubscriptionManager.isValidSubscriptionId(subId)) {
                    return result;
                }
                syncMobileTypeSubStateFromLiveTelephony(ModuleConfig.getSystemUiContext(), subId);
                scheduleTrackedSignalIconRefreshForMobileTypeSubId(subId);
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook " + className + "." + methodName, t);
        }
    }

    private void hookServiceStateNrAccess() {
        try {
            Method method = ServiceState.class.getDeclaredMethod("getNrState");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (result instanceof Integer && chain.getThisObject() instanceof ServiceState) {
                    ServiceState serviceState = (ServiceState) chain.getThisObject();
                    int rawNrState = (Integer) result;
                    ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                    int previousServiceStateSubId = LAST_SERVICE_STATE_SUB_ID;
                    int previousLastNrState = LAST_MOBILE_TYPE_NR_STATE;
                    int subId = resolveEffectiveTelephonyDebugSubId(
                            config,
                            SERVICE_STATE_SUB_IDS.get(serviceState) == null
                                    ? SubscriptionManager.INVALID_SUBSCRIPTION_ID
                                    : SERVICE_STATE_SUB_IDS.get(serviceState));
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        SERVICE_STATE_SUB_IDS.put(serviceState, subId);
                    }
                    int spoofedNrState = resolveTelephonyDebugNrState(config, subId);
                    if (spoofedNrState != Integer.MIN_VALUE) {
                        result = spoofedNrState;
                    }
                    MobileTypeSubState subState = SubscriptionManager.isValidSubscriptionId(subId)
                            ? rememberMobileTypeSubState(subId)
                            : null;
                    int previousObservedNrState = subState == null
                            ? Integer.MIN_VALUE
                            : subState.nrState;
                    LAST_MOBILE_TYPE_RAW_NR_STATE = rawNrState;
                    LAST_MOBILE_TYPE_NR_STATE = (Integer) result;
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        if (subState != null) {
                            subState.nrState = (Integer) result;
                        }
                        LAST_SERVICE_STATE_SUB_ID = subId;
                    }
                    if (isInternalMobileTypeQueryActive()) {
                        return result;
                    }
                    boolean changed = previousServiceStateSubId != LAST_SERVICE_STATE_SUB_ID
                            || previousLastNrState != LAST_MOBILE_TYPE_NR_STATE
                            || (subState != null && previousObservedNrState != subState.nrState);
                    if (!changed) {
                        return result;
                    }
                    scheduleTrackedSignalIconRefreshForMobileTypeSubId(subId);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook ServiceState.getNrState", t);
        }
        try {
            Method method = ServiceState.class.getDeclaredMethod("getNrCaState");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                if (chain.getThisObject() instanceof ServiceState) {
                    ServiceState serviceState = (ServiceState) chain.getThisObject();
                    Object rawNrCaState = result;
                    ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                    int previousServiceStateSubId = LAST_SERVICE_STATE_SUB_ID;
                    String previousLastNrCaState = LAST_MOBILE_TYPE_NR_CA_STATE;
                    int subId = resolveEffectiveTelephonyDebugSubId(
                            config,
                            SERVICE_STATE_SUB_IDS.get(serviceState) == null
                                    ? SubscriptionManager.INVALID_SUBSCRIPTION_ID
                                    : SERVICE_STATE_SUB_IDS.get(serviceState));
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        SERVICE_STATE_SUB_IDS.put(serviceState, subId);
                    }
                    Object spoofedNrCaState = resolveTelephonyDebugNrCaState(config, subId);
                    if (spoofedNrCaState != null) {
                        result = spoofedNrCaState;
                    }
                    MobileTypeSubState subState = SubscriptionManager.isValidSubscriptionId(subId)
                            ? rememberMobileTypeSubState(subId)
                            : null;
                    String previousObservedNrCaState = subState == null
                            ? ""
                            : nonNullText(subState.nrCaState);
                    String resolvedNrCaState = safeToString(result);
                    if (SubscriptionManager.isValidSubscriptionId(subId)) {
                        if (subState != null) {
                            subState.nrCaState = resolvedNrCaState;
                        }
                        LAST_SERVICE_STATE_SUB_ID = subId;
                    }
                    LAST_MOBILE_TYPE_RAW_NR_CA_STATE = safeToString(rawNrCaState);
                    LAST_MOBILE_TYPE_NR_CA_STATE = resolvedNrCaState;
                    if (isInternalMobileTypeQueryActive()) {
                        return result;
                    }
                    boolean changed = previousServiceStateSubId != LAST_SERVICE_STATE_SUB_ID
                            || !TextUtils.equals(previousLastNrCaState, LAST_MOBILE_TYPE_NR_CA_STATE)
                            || (subState != null
                            && !TextUtils.equals(previousObservedNrCaState, subState.nrCaState));
                    if (!changed) {
                        return result;
                    }
                    scheduleTrackedSignalIconRefreshForMobileTypeSubId(subId);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook ServiceState.getNrCaState", t);
        }
    }

    private void hookFlymeFiveGIconDecision(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.systemui.statusbar.net.FlymeMobileConnectionFeatureKt",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("getFlymeFiveGIcon", int.class, ServiceState.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                LAST_MOBILE_TYPE_RAW_FLYME_ICON_GROUP = describeMobileIconGroup(result);
                ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
                Object serviceStateArg = chain.getArg(1);
                int subId = serviceStateArg instanceof ServiceState
                        ? resolveEffectiveTelephonyDebugSubId(
                        config,
                        SERVICE_STATE_SUB_IDS.get(serviceStateArg) == null
                                ? SubscriptionManager.INVALID_SUBSCRIPTION_ID
                                : SERVICE_STATE_SUB_IDS.get(serviceStateArg))
                        : SubscriptionManager.INVALID_SUBSCRIPTION_ID;
                Object spoofedFlymeIcon = resolveTelephonyDebugFlymeFiveGIcon(config, subId, loader);
                int debugProfile = resolveTelephonyDebugNetworkProfile(config, subId);
                if (isTelephonyDebugEnabled(config)
                        && resolveTelephonyDebugActiveSubscriptionCount(config) <= 0) {
                    result = null;
                } else if (spoofedFlymeIcon != null
                        || debugProfile == SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G
                        || debugProfile == SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G
                        || debugProfile == SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G
                        || debugProfile == SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE) {
                    result = spoofedFlymeIcon;
                }
                LAST_MOBILE_TYPE_FLYME_ICON_GROUP = normalizeMobileIconGroupLabel(
                        describeMobileIconGroup(result));
                if (serviceStateArg instanceof ServiceState) {
                    MobileTypeSubState subState = rememberMobileTypeSubState(subId);
                    if (subState != null) {
                        subState.flymeIconGroup = LAST_MOBILE_TYPE_FLYME_ICON_GROUP;
                    }
                    scheduleTrackedSignalIconRefreshForMobileTypeSubId(
                            subId);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeMobileConnectionFeatureKt.getFlymeFiveGIcon", t);
        }
    }

    private void hookBatteryDrawable(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.statusbar.battery.BatteryMeterDrawable", false, loader);
            for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
                constructor.setAccessible(true);
                hook(constructor).intercept(chain -> {
                    Object result = chain.proceed();
                    applyIosBatteryStyleIfNeeded(chain.getThisObject());
                    return result;
                });
            }
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"draw".equals(method.getName()) || method.getParameterTypes().length != 1) {
                    continue;
                }
                method.setAccessible(true);
                hook(method).intercept(chain -> {
                    Object drawable = chain.getThisObject();
                    if (isTrackedBatteryDrawableOwner(drawable)) {
                        applyIosBatteryStyleIfNeeded(drawable);
                        return chain.proceed();
                    }
                    if (drawCustomBatteryIfNeeded(drawable, (Canvas) chain.getArg(0))) {
                        return null;
                    }
                    applyIosBatteryStyleIfNeeded(drawable);
                    return chain.proceed();
                });
            }
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook BatteryMeterDrawable", t);
        }
    }

    private void hookFlymeBatteryMeterViewDraw(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"onDraw".equals(method.getName()) || method.getParameterTypes().length != 1) {
                    continue;
                }
                method.setAccessible(true);
                hook(method).intercept(chain -> {
                    Object view = chain.getThisObject();
                    if (drawCustomBatteryViewIfNeeded(view, (Canvas) chain.getArg(0))) {
                        return null;
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeBatteryMeterView.onDraw", t);
        }
    }

    private void hookFlymeBatteryMeterViewMeasure(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            for (Method method : clazz.getDeclaredMethods()) {
                if (!"onMeasure".equals(method.getName()) || method.getParameterTypes().length != 2) {
                    continue;
                }
                method.setAccessible(true);
                hook(method).intercept(chain -> {
                    Object view = chain.getThisObject();
                    if (measureCustomBatteryViewIfNeeded(view,
                            (int) chain.getArg(0), (int) chain.getArg(1))) {
                        return null;
                    }
                    return chain.proceed();
                });
            }
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeBatteryMeterView.onMeasure", t);
        }
    }

    private void hookFlymeBatteryMeterViewApply(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            Method method = clazz.getDeclaredMethod("apply", boolean.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof View view) {
                    ModuleConfig config = ModuleConfig.load(view.getContext());
                    if (shouldHideBatteryIconForCameraCircle(config)) {
                        rememberBatteryViewState(view).hiddenByCameraCircle = true;
                        view.setVisibility(View.GONE);
                    }
                    BatteryViewState state = BATTERY_VIEW_STATES.get(view);
                    if (state == null || !state.deferringChargingPowerSync) {
                        syncChargingPowerView(view, config);
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeBatteryMeterView.apply", t);
        }
    }

    private void hookFlymeBatteryMeterViewBatteryLevelChanged(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            Method method = clazz.getDeclaredMethod(
                    "onBatteryLevelChanged",
                    int.class,
                    boolean.class,
                    boolean.class,
                    boolean.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object target = chain.getThisObject();
                if (!(target instanceof View batteryView)) {
                    return chain.proceed();
                }
                BatteryViewState state = BATTERY_VIEW_STATES.get(batteryView);
                if (state != null && state.deferringChargingPowerSync) {
                    return chain.proceed();
                }
                ModuleConfig config = ModuleConfig.load(batteryView.getContext());
                boolean pluggedIn = (boolean) chain.getArg(1);
                boolean charging = (boolean) chain.getArg(2);
                ChargingPowerDisplay.BatteryState corrected = resolveCorrectedBatteryStateIfNeeded(
                        batteryView, config, pluggedIn, charging);
                if (state == null && config.enabled && config.batteryChargingPowerEnabled) {
                    state = rememberBatteryViewState(batteryView);
                }
                if (state != null) state.deferringChargingPowerSync = true;
                Object result;
                try {
                    result = corrected == null
                            ? chain.proceed()
                            : chain.proceed(new Object[]{
                                    chain.getArg(0),
                                    corrected.pluggedIn(),
                                    corrected.charging(),
                                    chain.getArg(3)
                            });
                } finally {
                    if (state != null) state.deferringChargingPowerSync = false;
                }
                syncBatteryViewAfterStateChange(batteryView, config);
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeBatteryMeterView.onBatteryLevelChanged", t);
        }
    }

    private void hookFlymeBatteryMeterViewConfigurationChanged(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            Method method = clazz.getDeclaredMethod("onConfigurationChanged", Configuration.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    syncBatteryViewAfterConfigurationChanged((View) target);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeBatteryMeterView.onConfigurationChanged", t);
        }
    }

    private void hookFlymeBatteryMeterViewDarkChanged(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName("com.flyme.statusbar.battery.FlymeBatteryMeterView", false, loader);
            Method method = clazz.getDeclaredMethod("onDarkChanged", ArrayList.class, float.class, int.class);
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                Object result = chain.proceed();
                Object target = chain.getThisObject();
                if (target instanceof View) {
                    View batteryView = (View) target;
                    BatteryViewState state = rememberBatteryViewState(batteryView);
                    boolean hadSnapshot = state.hasRuntimeSnapshot;
                    int oldTint = state.tintColor;
                    if (refreshBatteryViewRuntimeSnapshot(batteryView, state)) {
                        batteryView.invalidate();
                    }
                    if ((!hadSnapshot || oldTint != state.tintColor) && batteryView.isShown()) {
                        NotificationHooks.refreshNotificationTextFollowStatusBarForTintChange(
                                batteryView);
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook FlymeBatteryMeterView.onDarkChanged", t);
        }
    }

    private static boolean drawCustomBatteryIfNeeded(Object drawable, Canvas canvas) {
        Context context = (Context) ReflectUtils.getField(drawable, "mContext");
        if (context == null || !(drawable instanceof Drawable)) {
            return false;
        }
        ModuleConfig config = ModuleConfig.load(context);
        if (!isBatteryCodeDrawEnabled(config)) {
            return false;
        }
        int level = ReflectUtils.getIntField(drawable, "mLevel", 0);
        boolean pluggedIn = ReflectUtils.getBooleanField(drawable, "mPluggedIn", false);
        boolean charging = ReflectUtils.getBooleanField(drawable, "mCharging", false);
        boolean quickCharging = resolveBatteryQuickCharging(drawable);
        int tintColor = resolveBatteryTintColor(drawable, Color.BLACK);
        int textColor = resolveBatteryTextColor(tintColor);
        boolean showLevelText = config.batteryLevelTextEnabled;
        drawBatteryPack(config, canvas, ((Drawable) drawable).getBounds(), level, pluggedIn, charging,
                quickCharging,
                tintColor, textColor, showLevelText);
        return true;
    }

    private static boolean drawCustomBatteryViewIfNeeded(Object view, Canvas canvas) {
        if (!(view instanceof View)) {
            return false;
        }
        View batteryView = (View) view;
        ModuleConfig config = ModuleConfig.load(batteryView.getContext());
        ChargingPowerDisplay chargingPower = showingChargingPower(batteryView);
        if (chargingPower != null) {
            int tint = resolveBatteryTintColor(batteryView, Color.BLACK);
            int drawableAlpha = ReflectUtils.getField(batteryView, "mDrawable") instanceof Drawable original
                    ? original.getAlpha() : 255;
            chargingPower.draw(batteryView, canvas,
                    ReflectUtils.getIntField(batteryView, "mLastLevel", 0), tint, drawableAlpha);
            return true;
        }
        if (!isBatteryCodeDrawEnabled(config)) {
            return false;
        }
        BatteryViewState state = rememberBatteryViewState(batteryView);
        ensureBatteryViewRuntimeSnapshot(batteryView, state);
        int size = resolveBatterySquareSize(batteryView, config);
        int width = resolveBatteryRenderWidth(size, config, state.showBolt);
        int height = resolveBatteryRenderHeight(size);
        int top = Math.round((batteryView.getHeight() - height) / 2f);
        boolean showLevelText = config.batteryLevelTextEnabled;
        state.drawBounds.set(0, top, width, top + height);
        if (height > 0) {
            LAST_BATTERY_RENDER_HEIGHT = height;
        }
        drawBatteryPack(config, canvas, state.drawBounds,
                state.level, state.pluggedIn, state.charging, state.quickCharging,
                state.tintColor, state.textColor, showLevelText);
        return true;
    }

    private static int resolveBatteryTextColor(int tintColor) {
        int color = normalizeIconColor(tintColor);
        double luminance = (0.299d * Color.red(color)
                + 0.587d * Color.green(color)
                + 0.114d * Color.blue(color)) / 255d;
        return luminance >= 0.5d ? Color.BLACK : Color.WHITE;
    }

    private static void drawBatteryPack(ModuleConfig config, Canvas canvas, Rect bounds, int level,
            boolean pluggedIn, boolean charging, boolean quickCharging,
            int fillColor, int textColor, boolean showLevelText) {
        float textScale = resolveBatteryInnerTextScale(config);
        boolean hollow = config != null && config.batteryHollowEnabled;
        boolean hollowFillFollowsLevel = config != null && config.batteryHollowFillFollowsLevel;
        Context densityContext = ModuleConfig.getSystemUiContext();
        float bodyYOffsetPx = resolveIconOffsetPx(densityContext, config == null
                ? SettingsStore.DEFAULT_BATTERY_ICON_Y_OFFSET_DP * 10
                : config.batteryIconYOffsetTenthDp);
        float boltYOffsetPx = resolveIconOffsetPx(densityContext, config == null
                ? SettingsStore.DEFAULT_BATTERY_BOLT_Y_OFFSET_DP * 10
                : config.batteryBoltYOffsetTenthDp);
        BatteryIconPainter.draw(resolveBatteryPack(config), canvas, bounds, level, pluggedIn, charging,
                quickCharging, fillColor, textColor, showLevelText, textScale,
                bodyYOffsetPx, boltYOffsetPx, hollow, hollowFillFollowsLevel);
    }

    private static float resolveIconOffsetPx(Context context, int offsetTenthDp) {
        return SettingsStore.positionOffsetTenthDpToPx(context, offsetTenthDp);
    }

    private static boolean resolveBatteryQuickCharging(Object target) {
        Object quickValue = ReflectUtils.getField(target, "mQuickCharging");
        if (quickValue instanceof Boolean) {
            return (Boolean) quickValue;
        }
        Object batteryController = ReflectUtils.getField(target, "mBatteryController");
        Object controllerValue = ReflectUtils.invokeNoArg(batteryController, "isQuickCharging");
        return controllerValue instanceof Boolean && (Boolean) controllerValue;
    }

    public static Integer resolveStatusBarIconTintColorCompat(View anchor) {
        Integer color = findTrackedStatusBarImageTintColor(anchor, "mobile_signal");
        if (color != null) {
            return color;
        }
        color = findTrackedStatusBarImageTintColor(anchor, "wifi_signal");
        if (color != null) {
            return color;
        }
        color = readBatteryTintColor(findBestBatteryTintSource(anchor));
        if (color != null) {
            return color;
        }
        ArrayList<View> batteryViews = new ArrayList<>(TRACKED_BATTERY_VIEWS.keySet());
        for (View batteryView : batteryViews) {
            color = readBatteryTintColor(batteryView);
            if (color != null) {
                return color;
            }
            BatteryViewState state = BATTERY_VIEW_STATES.get(batteryView);
            if (state != null && state.hasRuntimeSnapshot) {
                return normalizeIconColor(state.tintColor);
            }
        }
        return null;
    }

    private static Integer findTrackedStatusBarImageTintColor(View anchor, String idName) {
        View anchorRoot = anchor == null ? null : anchor.getRootView();
        Integer fallback = null;
        ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
        for (View view : views) {
            if (!(view instanceof ImageView)
                    || !idName.equals(getSystemUiIdName(view))
                    || view.getVisibility() != View.VISIBLE
                    || !view.isShown()
                    || view.getWindowToken() == null) {
                continue;
            }
            ColorStateList tintList = ((ImageView) view).getImageTintList();
            if (tintList == null) {
                continue;
            }
            int color = tintList.getColorForState(view.getDrawableState(), tintList.getDefaultColor());
            if (Color.alpha(color) == 0) {
                continue;
            }
            if (anchorRoot != null && view.getRootView() == anchorRoot) {
                return color;
            }
            if (fallback == null) {
                fallback = color;
            }
        }
        return fallback;
    }

    private static int resolveBatteryTintColor(Object target, int fallback) {
        Integer color = readBatteryTintColor(target);
        return color != null ? color : normalizeIconColor(fallback);
    }

    private static Integer readBatteryTintColor(Object target) {
        for (String name : new String[]{"mFilterColor", "mIconTint", "mLightModeFillColor", "mDarkModeFillColor"}) {
            Object color = ReflectUtils.getField(target, name);
            if (color instanceof Integer) return (Integer) color;
        }
        return null;
    }

    public static int resolveSignalMobileTypeBadgeFontWeight() {
        Context context = ModuleConfig.getSystemUiContext();
        ModuleConfig config = ModuleConfig.load(context);
        if (config == null || !config.enabled) {
            return 400;
        }
        return resolveClockFontWeight(config);
    }

    static int resolveSignalMobileTypeBadge(ModuleConfig config, Context context) {
        if (config == null || !config.signalMobileTypeBadgeEnabled) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
        }
        int badge = resolveSignalMobileTypeBadgeForActiveDataSubscription(context);
        if (badge == Integer.MIN_VALUE) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
        }
        if (badge == SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE) {
            badge = SignalPreviewPainter.MOBILE_TYPE_BADGE_CUSTOM;
        }
        return TextUtils.isEmpty(resolveSignalMobileTypeBadgeText(config, badge))
                ? SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE
                : badge;
    }

    static String resolveSignalMobileTypeBadgeText(ModuleConfig config, int mobileTypeBadge) {
        if (config == null) {
            return "";
        }
        String value;
        if (mobileTypeBadge == SignalPreviewPainter.MOBILE_TYPE_BADGE_5GA) {
            value = config.signalMobileTypeBadge5gaText;
        } else if (mobileTypeBadge == SignalPreviewPainter.MOBILE_TYPE_BADGE_CUSTOM) {
            value = config.signalMobileTypeBadgeNon5gText;
        } else {
            value = config.signalMobileTypeBadge5gText;
        }
        if (TextUtils.isEmpty(value)) {
            return "";
        }
        value = value.trim().replace('\n', ' ').replace('\r', ' ');
        return TextUtils.isEmpty(value) ? "" : value;
    }

    private static int resolveSignalMobileTypeBadgeFromText(String value) {
        if (TextUtils.isEmpty(value)) {
            return Integer.MIN_VALUE;
        }
        String normalized = value.toUpperCase(Locale.ROOT)
                .replace(" ", "")
                .replace("-", "")
                .replace("_", "")
                .replace(":", "")
                .replace(".", "")
                .replace("/", "");
        if (TextUtils.isEmpty(normalized)
                || "NULL".equals(normalized)
                || "UNKNOWN".equals(normalized)) {
            return Integer.MIN_VALUE;
        }
        if (containsAny(normalized,
                "5GA",
                "5GCA",
                "5GPLUS",
                "NRADVANCED",
                "FIVEGA",
                "FIVEGCA",
                "NR5GPLUS")) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_5GA;
        }
        if (containsAny(normalized,
                "5GBASIC",
                "FIVEGBASIC",
                "5G")) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_5G;
        }
        return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
    }

    private static boolean containsAny(String value, String... tokens) {
        if (TextUtils.isEmpty(value) || tokens == null) {
            return false;
        }
        for (String token : tokens) {
            if (!TextUtils.isEmpty(token) && value.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static int resolveSignalMobileTypeBadgeFromTelephonyState() {
        return resolveSignalMobileTypeBadgeFromTelephonyState(
                LAST_MOBILE_TYPE_NETWORK_TYPE,
                LAST_MOBILE_TYPE_OVERRIDE_NETWORK_TYPE,
                LAST_MOBILE_TYPE_NR_STATE,
                LAST_MOBILE_TYPE_NR_CA_STATE);
    }

    private static int resolveSignalMobileTypeBadgeFromTelephonyState(int networkType,
                                                                      int overrideNetworkType,
                                                                      int nrState,
                                                                      String nrCaState) {
        if (overrideNetworkType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_5GA;
        }
        if (overrideNetworkType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA
                || overrideNetworkType == TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_5G;
        }
        if (networkType == TelephonyManager.NETWORK_TYPE_NR) {
            return isNrCaStateEnabled(nrCaState)
                    ? SignalPreviewPainter.MOBILE_TYPE_BADGE_5GA
                    : SignalPreviewPainter.MOBILE_TYPE_BADGE_5G;
        }
        if (nrState == 2 || nrState == 3) {
            return isNrCaStateEnabled(nrCaState)
                    ? SignalPreviewPainter.MOBILE_TYPE_BADGE_5GA
                    : SignalPreviewPainter.MOBILE_TYPE_BADGE_5G;
        }
        return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
    }

    private static boolean isNrCaStateEnabled(String nrCaState) {
        return "true".equalsIgnoreCase(nrCaState);
    }

    private static int resolveSignalMobileTypeBadgeForActiveDataSubscription(Context context) {
        if (context == null || isUsingWifiOnlyInternet(context)) {
            return Integer.MIN_VALUE;
        }
        int subId = resolveDefaultDataSubscriptionId();
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return Integer.MIN_VALUE;
        }
        MobileTypeSubState state = snapshotResolvedMobileTypeSubState(subId);
        return resolveSignalMobileTypeBadgeFromSubState(state);
    }

    private static int resolveSignalMobileTypeBadgeFromSubState(MobileTypeSubState state) {
        if (state == null) {
            return Integer.MIN_VALUE;
        }
        int badge = resolveSignalMobileTypeBadgeFromTelephonyState(
                state.networkType,
                state.overrideNetworkType,
                state.nrState,
                state.nrCaState);
        if (badge != SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE) {
            return badge;
        }
        badge = resolveSignalMobileTypeBadgeFromText(state.flymeIconGroup);
        if (badge != Integer.MIN_VALUE) {
            return badge;
        }
        if (hasMeaningfulMobileTypeSubState(state)) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
        }
        return Integer.MIN_VALUE;
    }

    private static boolean hasMeaningfulMobileTypeSubState(MobileTypeSubState state) {
        return state != null
                && (state.networkType != Integer.MIN_VALUE
                || state.overrideNetworkType != Integer.MIN_VALUE
                || state.nrState != Integer.MIN_VALUE
                || !TextUtils.isEmpty(state.nrCaState)
                || !TextUtils.isEmpty(state.flymeIconGroup));
    }

    private static boolean isTelephonyDebugEnabled(ModuleConfig config) {
        return config != null && config.telephonyDebugEnabled;
    }

    private static int resolveTelephonyDebugActiveSubscriptionCount(ModuleConfig config) {
        if (!isTelephonyDebugEnabled(config)) {
            return -1;
        }
        return SettingsStore.normalizeTelephonyDebugSimCount(config.telephonyDebugSimCount);
    }

    private static int resolveTelephonyDebugDefaultDataSlot(ModuleConfig config) {
        int simCount = resolveTelephonyDebugActiveSubscriptionCount(config);
        if (simCount <= 0) {
            return SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_NONE;
        }
        int slot = SettingsStore.normalizeTelephonyDebugDefaultDataSlot(
                config.telephonyDebugDefaultDataSlot);
        if (slot == SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_NONE) {
            return slot;
        }
        if (slot >= simCount) {
            return SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD1;
        }
        return slot;
    }

    private static int resolveTelephonyDebugSubIdForSlot(int slot) {
        switch (slot) {
            case SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD1:
                return TELEPHONY_DEBUG_SUB_ID_CARD1;
            case SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD2:
                return TELEPHONY_DEBUG_SUB_ID_CARD2;
            default:
                return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
    }

    private static boolean isTelephonyDebugSubId(int subId) {
        return subId == TELEPHONY_DEBUG_SUB_ID_CARD1 || subId == TELEPHONY_DEBUG_SUB_ID_CARD2;
    }

    private static int resolveTelephonyDebugDefaultDataSubId(ModuleConfig config) {
        if (!isTelephonyDebugEnabled(config)) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        return resolveTelephonyDebugSubIdForSlot(resolveTelephonyDebugDefaultDataSlot(config));
    }

    private static int resolveTelephonyDebugPrimarySignalSubId(ModuleConfig config) {
        int subId = resolveTelephonyDebugDefaultDataSubId(config);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        int simCount = resolveTelephonyDebugActiveSubscriptionCount(config);
        if (simCount <= 0) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        return resolveTelephonyDebugSubIdForSlot(SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD1);
    }

    private static int resolveEffectiveTelephonyDebugSubId(ModuleConfig config, int subId) {
        if (!isTelephonyDebugEnabled(config)) {
            return subId;
        }
        int simCount = resolveTelephonyDebugActiveSubscriptionCount(config);
        if (simCount <= 0) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD1) {
            return subId;
        }
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD2) {
            return simCount >= 2 ? subId : SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        return resolveTelephonyDebugPrimarySignalSubId(config);
    }

    private static int resolveTelephonyDebugNetworkProfile(ModuleConfig config, int subId) {
        if (!isTelephonyDebugEnabled(config) || !isTelephonyDebugSubId(subId)) {
            return Integer.MIN_VALUE;
        }
        int simCount = resolveTelephonyDebugActiveSubscriptionCount(config);
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD1) {
            return simCount >= 1 ? config.telephonyDebugSlot1NetworkProfile : Integer.MIN_VALUE;
        }
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD2) {
            return simCount >= 2 ? config.telephonyDebugSlot2NetworkProfile : Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    private static int resolveTelephonyDebugSignalLevel(ModuleConfig config, int subId) {
        if (!isTelephonyDebugEnabled(config) || !isTelephonyDebugSubId(subId)) {
            return -1;
        }
        int simCount = resolveTelephonyDebugActiveSubscriptionCount(config);
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD1) {
            return simCount >= 1
                    ? SettingsStore.normalizeTelephonyDebugSignalLevel(config.telephonyDebugSlot1SignalLevel)
                    : -1;
        }
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD2) {
            return simCount >= 2
                    ? SettingsStore.normalizeTelephonyDebugSignalLevel(config.telephonyDebugSlot2SignalLevel)
                    : -1;
        }
        return -1;
    }

    private static int resolveTelephonyDebugNetworkType(ModuleConfig config, int subId) {
        if (isTelephonyDebugEnabled(config)
                && resolveTelephonyDebugActiveSubscriptionCount(config) <= 0) {
            return TelephonyManager.NETWORK_TYPE_UNKNOWN;
        }
        switch (resolveTelephonyDebugNetworkProfile(config, subId)) {
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE:
                return TelephonyManager.NETWORK_TYPE_UNKNOWN;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G:
                return TelephonyManager.NETWORK_TYPE_EDGE;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G:
                return TelephonyManager.NETWORK_TYPE_HSPA;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G:
                return TelephonyManager.NETWORK_TYPE_LTE;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return TelephonyManager.NETWORK_TYPE_NR;
            default:
                return Integer.MIN_VALUE;
        }
    }

    private static int resolveTelephonyDebugOverrideNetworkType(ModuleConfig config, int subId) {
        if (isTelephonyDebugEnabled(config)
                && resolveTelephonyDebugActiveSubscriptionCount(config) <= 0) {
            return TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE;
        }
        switch (resolveTelephonyDebugNetworkProfile(config, subId)) {
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
                return TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE;
            default:
                return Integer.MIN_VALUE;
        }
    }

    private static int resolveTelephonyDebugNrState(ModuleConfig config, int subId) {
        if (isTelephonyDebugEnabled(config)
                && resolveTelephonyDebugActiveSubscriptionCount(config) <= 0) {
            return 0;
        }
        switch (resolveTelephonyDebugNetworkProfile(config, subId)) {
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return 3;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G:
                return 0;
            default:
                return Integer.MIN_VALUE;
        }
    }

    private static Boolean resolveTelephonyDebugNrCaState(ModuleConfig config, int subId) {
        if (isTelephonyDebugEnabled(config)
                && resolveTelephonyDebugActiveSubscriptionCount(config) <= 0) {
            return Boolean.FALSE;
        }
        switch (resolveTelephonyDebugNetworkProfile(config, subId)) {
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return Boolean.TRUE;
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
                return Boolean.FALSE;
            default:
                return null;
        }
    }

    private static String resolveTelephonyDebugFlymeIconGroupLabel(ModuleConfig config, int subId) {
        switch (resolveTelephonyDebugNetworkProfile(config, subId)) {
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
                return "FIVE_G_BASIC";
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
                return "FIVE_G_CA";
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
                return "FIVE_G_A";
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return "NR_5G_PLUS";
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G:
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G:
                return "";
            default:
                return "";
        }
    }

    private static Object resolveTelephonyDebugFlymeFiveGIcon(ModuleConfig config,
                                                              int subId,
                                                              ClassLoader loader) {
        if (loader == null || !isTelephonyDebugEnabled(config)) {
            return null;
        }
        switch (resolveTelephonyDebugNetworkProfile(config, subId)) {
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G:
                return ReflectUtils.getStaticField(loader,
                        "com.android.settingslib.mobile.TelephonyIcons", "FIVE_G_BASIC");
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA:
                return ReflectUtils.getStaticField(loader,
                        "com.android.settingslib.mobile.TelephonyIcons", "FIVE_G_CA");
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA:
                return ReflectUtils.getStaticField(loader,
                        "com.android.settingslib.mobile.TelephonyIcons", "FIVE_G_A");
            case SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS:
                return ReflectUtils.getStaticField(loader,
                        "com.android.settingslib.mobile.TelephonyIcons", "NR_5G_PLUS");
            default:
                return null;
        }
    }

    private static MobileTypeSubState buildTelephonyDebugMobileTypeSubState(ModuleConfig config, int subId) {
        int networkType = resolveTelephonyDebugNetworkType(config, subId);
        if (networkType == Integer.MIN_VALUE) {
            return null;
        }
        MobileTypeSubState state = new MobileTypeSubState();
        state.networkType = networkType;
        state.overrideNetworkType = resolveTelephonyDebugOverrideNetworkType(config, subId);
        state.nrState = resolveTelephonyDebugNrState(config, subId);
        Boolean nrCaState = resolveTelephonyDebugNrCaState(config, subId);
        state.nrCaState = nrCaState == null ? "" : String.valueOf(nrCaState);
        state.flymeIconGroup = resolveTelephonyDebugFlymeIconGroupLabel(config, subId);
        return state;
    }

    private static int resolveDefaultDataSubscriptionId() {
        ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
        if (isTelephonyDebugEnabled(config)) {
            return resolveTelephonyDebugDefaultDataSubId(config);
        }
        try {
            return SubscriptionManager.getDefaultDataSubscriptionId();
        } catch (Throwable ignored) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
    }

    private static MobileTypeSubState resolveObservedMobileTypeSubState(
            TelephonyDisplayInfo displayInfo, TelephonyDisplayInfoState state) {
        int subId = state == null
                ? SubscriptionManager.INVALID_SUBSCRIPTION_ID
                : state.subId;
        if (!SubscriptionManager.isValidSubscriptionId(subId) && displayInfo != null) {
            TelephonyDisplayInfoState mappedState = TELEPHONY_DISPLAY_INFO_STATES.get(displayInfo);
            if (mappedState != null) {
                subId = mappedState.subId;
            }
        }
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return rememberMobileTypeSubState(subId);
        }
        return null;
    }

    private static boolean isUsingWifiOnlyInternet(Context context) {
        if (context == null) {
            return false;
        }
        try {
            ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
            if (manager == null) {
                return false;
            }
            Network activeNetwork = manager.getActiveNetwork();
            if (activeNetwork == null) {
                return false;
            }
            NetworkCapabilities capabilities = manager.getNetworkCapabilities(activeNetwork);
            if (capabilities == null) {
                return false;
            }
            return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    && !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static TelephonyManager getTelephonyManagerForSub(Context context, int subId) {
        if (context == null) {
            return null;
        }
        TelephonyManager baseManager = context.getSystemService(TelephonyManager.class);
        if (baseManager == null) {
            return null;
        }
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return baseManager;
        }
        try {
            TelephonyManager perSubManager = baseManager.createForSubscriptionId(subId);
            return perSubManager != null ? perSubManager : baseManager;
        } catch (Throwable ignored) {
            return baseManager;
        }
    }

    private static MobileTypeSubState queryLiveMobileTypeSubState(Context context, int subId) {
        beginInternalMobileTypeQuery();
        try {
            return snapshotLiveMobileTypeSubState(context, subId);
        } finally {
            endInternalMobileTypeQuery();
        }
    }

    private static void beginInternalMobileTypeQuery() {
        INTERNAL_MOBILE_TYPE_QUERY_DEPTH.set(INTERNAL_MOBILE_TYPE_QUERY_DEPTH.get() + 1);
    }

    private static void endInternalMobileTypeQuery() {
        int depth = INTERNAL_MOBILE_TYPE_QUERY_DEPTH.get();
        if (depth <= 1) {
            INTERNAL_MOBILE_TYPE_QUERY_DEPTH.remove();
        } else {
            INTERNAL_MOBILE_TYPE_QUERY_DEPTH.set(depth - 1);
        }
    }

    private static boolean isInternalMobileTypeQueryActive() {
        return INTERNAL_MOBILE_TYPE_QUERY_DEPTH.get() > 0;
    }

    private static MobileTypeSubState snapshotLiveMobileTypeSubState(Context context, int subId) {
        ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
        MobileTypeSubState debugState = buildTelephonyDebugMobileTypeSubState(config, subId);
        if (debugState != null) {
            return debugState;
        }
        TelephonyManager manager = getTelephonyManagerForSub(context, subId);
        if (manager == null) {
            return null;
        }
        MobileTypeSubState state = new MobileTypeSubState();
        try {
            state.networkType = manager.getDataNetworkType();
        } catch (Throwable ignored) {
        }
        ServiceState serviceState = null;
        try {
            serviceState = manager.getServiceState();
        } catch (Throwable ignored) {
        }
        if (serviceState != null) {
            state.nrState = ReflectUtils.invokeNoArgInt(serviceState, "getNrState", Integer.MIN_VALUE);
            state.nrCaState = normalizeMobileIconGroupLabel(
                    safeToString(ReflectUtils.invokeNoArg(serviceState, "getNrCaState")));
        }
        return hasMeaningfulMobileTypeSubState(state) ? state : null;
    }

    private static MobileTypeSubState snapshotResolvedMobileTypeSubState(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return null;
        }
        ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
        MobileTypeSubState debugState = buildTelephonyDebugMobileTypeSubState(config, subId);
        if (debugState != null) {
            return debugState;
        }
        MobileTypeSubState cachedState = snapshotMobileTypeSubState(subId);
        if (cachedState != null) {
            return cachedState;
        }
        return snapshotFallbackMobileTypeSubState(subId);
    }

    private static MobileTypeSubState snapshotFallbackMobileTypeSubState(int subId) {
        if (subId == LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID
                || subId == LAST_SERVICE_STATE_SUB_ID
                || subId == LAST_SIGNAL_SUB_ID) {
            MobileTypeSubState fallback = new MobileTypeSubState();
            fallback.networkType = LAST_MOBILE_TYPE_NETWORK_TYPE;
            fallback.overrideNetworkType = LAST_MOBILE_TYPE_OVERRIDE_NETWORK_TYPE;
            fallback.nrState = LAST_MOBILE_TYPE_NR_STATE;
            fallback.nrCaState = LAST_MOBILE_TYPE_NR_CA_STATE;
            fallback.flymeIconGroup = LAST_MOBILE_TYPE_FLYME_ICON_GROUP;
            if (hasMeaningfulMobileTypeSubState(fallback)) {
                return fallback;
            }
        }
        return null;
    }

    private static void syncMobileTypeSubStateFromLiveTelephony(Context context, int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return;
        }
        MobileTypeSubState liveState = queryLiveMobileTypeSubState(context, subId);
        MobileTypeSubState cachedState = rememberMobileTypeSubState(subId);
        if (cachedState == null) {
            return;
        }
        cachedState.networkType = liveState == null
                ? Integer.MIN_VALUE
                : liveState.networkType;
        cachedState.overrideNetworkType = liveState == null
                ? Integer.MIN_VALUE
                : liveState.overrideNetworkType;
        cachedState.nrState = liveState == null
                ? Integer.MIN_VALUE
                : liveState.nrState;
        cachedState.nrCaState = liveState == null
                ? ""
                : nonNullText(liveState.nrCaState);
        if (liveState == null
                || resolveSignalMobileTypeBadgeFromTelephonyState(
                cachedState.networkType,
                cachedState.overrideNetworkType,
                cachedState.nrState,
                cachedState.nrCaState) == SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE) {
            cachedState.flymeIconGroup = "";
        }
    }

    private static boolean shouldRefreshMobileTypeForSubId(int subId) {
        return SubscriptionManager.isValidSubscriptionId(subId)
                && subId == resolveDefaultDataSubscriptionId();
    }

    private static void scheduleTrackedSignalIconRefreshForMobileTypeSubId(int subId) {
        if (shouldRefreshMobileTypeForSubId(subId)) {
            scheduleTrackedPrimarySignalIconRefresh();
        }
    }

    private static MobileTypeSubState mergeMobileTypeSubStates(MobileTypeSubState baseState,
                                                               MobileTypeSubState overrideState) {
        if (baseState == null) {
            return overrideState;
        }
        if (overrideState == null) {
            return baseState;
        }
        MobileTypeSubState merged = new MobileTypeSubState();
        merged.networkType = overrideState.networkType != Integer.MIN_VALUE
                ? overrideState.networkType
                : baseState.networkType;
        merged.overrideNetworkType = overrideState.overrideNetworkType != Integer.MIN_VALUE
                ? overrideState.overrideNetworkType
                : baseState.overrideNetworkType;
        merged.nrState = overrideState.nrState != Integer.MIN_VALUE
                ? overrideState.nrState
                : baseState.nrState;
        merged.nrCaState = !TextUtils.isEmpty(overrideState.nrCaState)
                ? overrideState.nrCaState
                : baseState.nrCaState;
        merged.flymeIconGroup = !TextUtils.isEmpty(overrideState.flymeIconGroup)
                ? overrideState.flymeIconGroup
                : baseState.flymeIconGroup;
        return hasMeaningfulMobileTypeSubState(merged) ? merged : null;
    }

    private static View findBestBatteryTintSource(View anchor) {
        if (anchor == null) {
            return null;
        }
        View anchorRoot = anchor.getRootView();
        if (anchorRoot == null) {
            return null;
        }
        View cached = resolveCachedBatteryTintSource(anchor, anchorRoot);
        if (cached != null) {
            return cached;
        }
        View best = null;
        int bestScore = Integer.MAX_VALUE;
        int[] anchorLocation = getViewLocation(anchor);
        ArrayList<View> batteryViews = new ArrayList<>(TRACKED_BATTERY_VIEWS.keySet());
        for (View batteryView : batteryViews) {
            if (!isBatteryTintSourceCandidate(anchor, anchorRoot, batteryView)) {
                continue;
            }
            int score = calculateViewDistanceScore(anchorLocation, batteryView);
            if (best == null || score < bestScore) {
                best = batteryView;
                bestScore = score;
            }
        }
        rememberBatteryTintSource(anchor, best);
        return best;
    }

    private static boolean isBatteryTintSourceCandidate(View anchor, View anchorRoot, View batteryView) {
        if (anchor == null || anchorRoot == null || batteryView == null) {
            return false;
        }
        if (batteryView.getVisibility() != View.VISIBLE || !batteryView.isShown()) {
            return false;
        }
        if (batteryView.getWindowToken() == null) {
            return false;
        }
        return batteryView.getRootView() == anchorRoot;
    }

    private static int calculateViewDistanceScore(int[] anchorLocation, View target) {
        int[] targetLocation = getViewLocation(target);
        int dx = Math.abs(anchorLocation[0] - targetLocation[0]);
        int dy = Math.abs(anchorLocation[1] - targetLocation[1]);
        return dy * 1000 + dx;
    }

    private static int[] getViewLocation(View view) {
        int[] location = new int[]{0, 0};
        if (view == null) {
            return location;
        }
        try {
            view.getLocationOnScreen(location);
        } catch (Throwable ignored) {
        }
        return location;
    }

    private static View resolveCachedBatteryTintSource(View anchor, View anchorRoot) {
        if (anchor == null || anchorRoot == null) {
            return null;
        }
        WeakReference<View> reference = BATTERY_TINT_SOURCE_CACHE.get(anchor);
        View cached = reference == null ? null : reference.get();
        if (!isBatteryTintSourceCandidate(anchor, anchorRoot, cached)) {
            BATTERY_TINT_SOURCE_CACHE.remove(anchor);
            return null;
        }
        return cached;
    }

    private static void rememberBatteryTintSource(View anchor, View batteryView) {
        if (anchor == null) {
            return;
        }
        if (batteryView == null) {
            BATTERY_TINT_SOURCE_CACHE.remove(anchor);
            return;
        }
        BATTERY_TINT_SOURCE_CACHE.put(anchor, new WeakReference<>(batteryView));
    }

    private static void clearBatteryTintSourceCache() {
        BATTERY_TINT_SOURCE_CACHE.clear();
    }

    private static void clearBatteryTintSourceCacheForRoot(View rootView) {
        if (rootView == null) {
            clearBatteryTintSourceCache();
            return;
        }
        ArrayList<View> anchors = new ArrayList<>(BATTERY_TINT_SOURCE_CACHE.keySet());
        for (View anchor : anchors) {
            if (anchor == null || anchor.getRootView() == rootView) {
                BATTERY_TINT_SOURCE_CACHE.remove(anchor);
            }
        }
    }

    private static boolean isTrackedBatteryDrawableOwner(Object drawable) {
        if (!(drawable instanceof Drawable)) {
            return false;
        }
        Drawable.Callback callback = ((Drawable) drawable).getCallback();
        return callback instanceof View && TRACKED_BATTERY_VIEWS.containsKey((View) callback);
    }

    private static void ensureBatteryViewRuntimeSnapshot(View batteryView, BatteryViewState state) {
        if (batteryView == null || state == null || state.hasRuntimeSnapshot) {
            return;
        }
        refreshBatteryViewRuntimeSnapshot(batteryView, state);
    }

    private static boolean refreshBatteryViewRuntimeSnapshot(View batteryView, BatteryViewState state) {
        if (batteryView == null || state == null) {
            return false;
        }
        int level = ReflectUtils.getIntField(batteryView, "mLastLevel", 0);
        boolean pluggedIn = ReflectUtils.getBooleanField(batteryView, "mLastPlugged", false);
        boolean charging = ReflectUtils.getBooleanField(batteryView, "mCharging", false);
        boolean quickCharging = resolveBatteryQuickCharging(batteryView);
        boolean showBolt = charging || pluggedIn;
        int tintColor = resolveBatteryTintColor(batteryView, Color.BLACK);
        int textColor = resolveBatteryTextColor(tintColor);
        boolean changed = !state.hasRuntimeSnapshot
                || state.level != level
                || state.pluggedIn != pluggedIn
                || state.charging != charging
                || state.quickCharging != quickCharging
                || state.showBolt != showBolt
                || state.tintColor != tintColor
                || state.textColor != textColor;
        state.level = level;
        state.pluggedIn = pluggedIn;
        state.charging = charging;
        state.quickCharging = quickCharging;
        state.showBolt = showBolt;
        state.tintColor = tintColor;
        state.textColor = textColor;
        state.hasRuntimeSnapshot = true;
        return changed;
    }

    private static void syncBatteryViewAfterStateChange(View batteryView, ModuleConfig config) {
        syncChargingPowerView(batteryView, config);
        if (!isBatteryCodeDrawEnabled(config)) {
            return;
        }
        BatteryViewState state = rememberBatteryViewState(batteryView);
        boolean hadSnapshot = state.hasRuntimeSnapshot;
        boolean previousShowBolt = state.showBolt;
        boolean snapshotChanged = refreshBatteryViewRuntimeSnapshot(batteryView, state);
        boolean layoutRelevantChanged = !hadSnapshot || previousShowBolt != state.showBolt;
        boolean layoutChanged = layoutRelevantChanged && syncBatteryViewLayoutIfNeeded(batteryView, config, false);
        if (snapshotChanged || layoutChanged) {
            batteryView.invalidate();
        }
    }

    private static void syncBatteryViewAfterConfigurationChanged(View batteryView) {
        if (batteryView == null) {
            return;
        }
        ModuleConfig config = ModuleConfig.load(batteryView.getContext());
        clearBatteryTintSourceCacheForRoot(batteryView.getRootView());
        syncChargingPowerView(batteryView, config);
        if (isBatteryCodeDrawEnabled(config)) {
            refreshBatteryViewRuntimeSnapshot(batteryView, rememberBatteryViewState(batteryView));
            syncBatteryViewLayoutIfNeeded(batteryView, config, true);
            batteryView.invalidate();
            return;
        }
        syncBatteryViewLayoutIfNeeded(batteryView, config, true);
    }

    private static BatteryViewState rememberBatteryViewState(View view) {
        if (view == null) {
            return new BatteryViewState();
        }
        BatteryViewState state = BATTERY_VIEW_STATES.get(view);
        if (state != null) {
            return state;
        }
        state = new BatteryViewState();
        BATTERY_VIEW_STATES.put(view, state);
        return state;
    }

    private static boolean measureCustomBatteryViewIfNeeded(Object view, int widthSpec, int heightSpec) {
        if (!(view instanceof View)) {
            return false;
        }
        View batteryView = (View) view;
        ModuleConfig config = ModuleConfig.load(batteryView.getContext());
        ChargingPowerDisplay chargingPower = showingChargingPower(batteryView);
        if (chargingPower != null) {
            int height = View.resolveSize(chargingPower.height(), heightSpec);
            float scale = Math.min(1f, (float) height / chargingPower.height());
            ReflectUtils.setMeasuredDimension(batteryView,
                    View.resolveSize((int) Math.ceil(chargingPower.width() * scale), widthSpec), height);
            return true;
        }
        if (!isBatteryCodeDrawEnabled(config)) {
            return false;
        }
        BatteryViewState state = rememberBatteryViewState(batteryView);
        ensureBatteryViewRuntimeSnapshot(batteryView, state);
        ReflectUtils.setMeasuredDimension(batteryView,
                customBatteryMeasuredWidth(batteryView, config, state.showBolt),
                customBatteryMeasuredHeight(batteryView, config));
        return true;
    }

    private static void syncChargingPowerView(View view, ModuleConfig config) {
        BatteryViewState state = BATTERY_VIEW_STATES.get(view);
        ChargingPowerDisplay display = state == null ? null : state.chargingPower;
        boolean enabled = config.enabled && config.batteryChargingPowerEnabled
                && !shouldHideBatteryIconForCameraCircle(config)
                && view.isAttachedToWindow()
                && (config.batteryPowerAlwaysEnabled
                        ? ReflectUtils.getIntField(view, "mLastLevel", -1) >= 0
                        : ReflectUtils.getBooleanField(view, "mLastPlugged", false)
                                && ReflectUtils.getBooleanField(view, "mCharging", false));
        if (display == null && enabled && isStatusIconsBattery(view)) {
            display = new ChargingPowerDisplay(view, FlymeStatusBarSizer::onChargingPowerSizeChanged);
            state = rememberBatteryViewState(view);
            state.chargingPower = display;
            state.phoneStatusBarBattery = isPhoneStatusBarBattery(view);
            if (state.phoneStatusBarBattery) display.setStatusBarVisible(STATUS_BAR_WINDOW_SHOWING);
        }
        if (display != null) display.update(enabled, config);
    }

    private static boolean isStatusIconsBattery(View view) {
        return view.getParent() instanceof View parent
                && "system_icons".equals(getSystemUiIdName(parent));
    }

    private static ChargingPowerDisplay.BatteryState resolveCorrectedBatteryStateIfNeeded(
            View batteryView, ModuleConfig config, boolean reportedPlugged, boolean reportedCharging) {
        if ((!reportedPlugged && !reportedCharging)
                || !config.enabled || !config.batteryChargingPowerEnabled
                || !isStatusIconsBattery(batteryView)) {
            return null;
        }
        ChargingPowerDisplay.BatteryState actual =
                ChargingPowerDisplay.readBatteryState(batteryView.getContext());
        if (actual == null) {
            return null;
        }
        boolean correctedPlugged = reportedPlugged && actual.pluggedIn();
        boolean correctedCharging = reportedCharging && actual.charging();
        if (correctedPlugged == reportedPlugged && correctedCharging == reportedCharging) {
            return null;
        }
        return new ChargingPowerDisplay.BatteryState(correctedPlugged, correctedCharging);
    }

    private static void clearStaleBatteryChargingStateIfNeeded(View batteryView, ModuleConfig config) {
        boolean reportedPlugged = ReflectUtils.getBooleanField(batteryView, "mLastPlugged", false);
        boolean reportedCharging = ReflectUtils.getBooleanField(batteryView, "mCharging", false);
        ChargingPowerDisplay.BatteryState corrected = resolveCorrectedBatteryStateIfNeeded(
                batteryView, config, reportedPlugged, reportedCharging);
        if (corrected == null) {
            return;
        }
        int level = ReflectUtils.getIntField(batteryView, "mLastLevel", -1);
        if (level < 0) {
            return;
        }
        boolean quickCharging = ReflectUtils.getBooleanField(batteryView, "mQuickCharging", false);
        ReflectUtils.invokeMethod(
                batteryView,
                "onBatteryLevelChanged",
                new Class[]{int.class, boolean.class, boolean.class, boolean.class},
                level,
                corrected.pluggedIn(),
                corrected.charging(),
                quickCharging);
    }

    private static boolean isPhoneStatusBarBattery(View view) {
        Context context = view.getContext();
        if (view.getId() != getSystemUiId(context, "battery")) return false;
        int containerId = getSystemUiId(context, "status_bar_end_side_container");
        for (ViewParent parent = view.getParent(); parent instanceof View ancestor;
                parent = ancestor.getParent()) {
            if (ancestor.getId() == containerId) return true;
        }
        return false;
    }

    private static ChargingPowerDisplay showingChargingPower(View view) {
        BatteryViewState state = BATTERY_VIEW_STATES.get(view);
        ChargingPowerDisplay display = state == null ? null : state.chargingPower;
        return display != null && display.isShowing() ? display : null;
    }

    private static void onChargingPowerSizeChanged(View view) {
        BatteryViewState state = BATTERY_VIEW_STATES.get(view);
        boolean showing = state.chargingPower.isShowing();
        if (state.chargingPowerShowing != showing) {
            state.chargingPowerShowing = showing;
            if (syncBatteryViewLayoutIfNeeded(view, ModuleConfig.load(view.getContext()), false)) {
                return;
            }
        }
        view.requestLayout();
    }

    private static boolean isBatteryCodeDrawEnabled(ModuleConfig config) {
        return config != null && config.enabled && config.batteryCodeDrawEnabled;
    }

    private static boolean isCameraCircleBatteryEnabled(ModuleConfig config) {
        return config != null && config.enabled && config.cameraCircleBatteryEnabled;
    }

    private static boolean shouldHideBatteryIconForCameraCircle(ModuleConfig config) {
        return isCameraCircleBatteryEnabled(config)
                && config.cameraCircleBatteryHideIconEnabled;
    }

    private static boolean isSignalCodeDrawEnabled(ModuleConfig config) {
        return config != null && config.enabled && config.signalCodeDrawEnabled;
    }

    private static boolean isWifiCodeDrawEnabled(ModuleConfig config) {
        return isSignalCodeDrawEnabled(config)
                && config != null
                && config.wifiCodeDrawEnabled;
    }

    private void hookWifiSignalControllerState(ClassLoader loader) {
        try {
            Class<?> clazz = Class.forName(
                    "com.android.systemui.statusbar.connectivity.WifiSignalController",
                    false,
                    loader);
            Method method = clazz.getDeclaredMethod("notifyListenersIfNecessary");
            method.setAccessible(true);
            hook(method).intercept(chain -> {
                boolean debug = isWifiPerfLoggingEnabled();
                long eventId = debug ? nextWifiPerfEventId() : 0L;
                long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
                Object result = chain.proceed();
                if (debug) {
                    long endNs = SystemClock.elapsedRealtimeNanos();
                    LAST_WIFI_PERF_EVENT_ID = eventId;
                    LAST_WIFI_PERF_NOTIFY_END_NS = endNs;
                    Object state = ReflectUtils.getField(chain.getThisObject(), "mCurrentState");
                    logWifiPerf(eventId, "controller.notifyListenersIfNecessary",
                            "dur=" + formatDurationNs(endNs - startNs)
                                    + ",state={" + describeWifiControllerStateForPerf(state) + "}");
                    onWifiControllerStateChanged(chain.getThisObject(), eventId, endNs);
                } else {
                    onWifiControllerStateChanged(chain.getThisObject(), 0L, 0L);
                }
                return result;
            });
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG,
                    "Failed to hook WifiSignalController.notifyListenersIfNecessary", t);
        }
    }

    private static float resolveStatusBarIconScale(ModuleConfig config) {
        int percent = config == null
                ? SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT
                : SettingsStore.normalizeScalePercent(config.statusBarIconScalePercent);
        return percent / 100f;
    }

    private static float resolveBatteryInnerTextScale(ModuleConfig config) {
        int percent = config == null
                ? SettingsStore.DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT
                : SettingsStore.normalizeScalePercent(config.batteryInnerTextScalePercent);
        return percent / 100f;
    }

    private static float resolveClockAndCarrierTextScale(ModuleConfig config) {
        int percent = config == null
                ? SettingsStore.DEFAULT_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT
                : SettingsStore.normalizeScalePercent(config.clockAndCarrierTextSizePercent);
        return percent / 100f;
    }

    private static int resolveClockFontWeight(ModuleConfig config) {
        if (config == null || !config.clockBoldEnabled) {
            return 400;
        }
        return Math.max(100, Math.min(900, config.clockFontWeight));
    }

    private static int normalizeIconColor(int color) {
        return Color.alpha(color) == 0 ? Color.BLACK : color;
    }

    private static boolean syncBatteryViewLayoutIfNeeded(View view, ModuleConfig config, boolean force) {
        if (view == null) {
            return false;
        }
        BatteryViewState state = rememberBatteryViewState(view);
        captureOriginalBatteryViewLayoutIfNeeded(view, state);
        boolean codeDrawEnabled = isBatteryCodeDrawEnabled(config);
        boolean changed = false;
        if (!codeDrawEnabled) {
            if (restoreOriginalBatteryViewLayoutIfNeeded(view, state)) {
                changed = true;
            }
            if (restoreOriginalBatteryViewMarginsIfNeeded(view, state)) {
                changed = true;
            }
            state.codeDrawEnabled = false;
            state.hasLayoutSignature = false;
            return changed;
        }
        ensureBatteryViewRuntimeSnapshot(view, state);
        boolean showBolt = state.showBolt;
        ChargingPowerDisplay chargingPower = showingChargingPower(view);
        int width = chargingPower != null ? ViewGroup.LayoutParams.WRAP_CONTENT
                : customBatteryMeasuredWidth(view, config, showBolt);
        int height = chargingPower != null ? ViewGroup.LayoutParams.MATCH_PARENT
                : customBatteryMeasuredHeight(view, config);
        int marginStart = resolveEffectiveBatteryMarginStart(view, state, config);
        int marginEnd = resolveBatteryMarginEnd(view, config);
        long layoutSignature = getBatteryLayoutSignature(config, showBolt, width, height, marginStart, marginEnd);
        if (force || !state.hasLayoutSignature || state.layoutSignature != layoutSignature) {
            boolean hasLayoutParams = view.getLayoutParams() != null;
            if (resizeCustomBatteryView(view, width, height)) {
                changed = true;
            }
            if (applyBatteryViewMarginsIfNeeded(view, state, marginStart, marginEnd)) {
                changed = true;
            }
            if (hasLayoutParams) {
                state.layoutSignature = layoutSignature;
                state.hasLayoutSignature = true;
            } else {
                state.hasLayoutSignature = false;
            }
        }
        state.codeDrawEnabled = true;
        return changed;
    }

    private static void captureOriginalBatteryViewLayoutIfNeeded(View view, BatteryViewState state) {
        if (view == null || state == null || state.originalLayoutCaptured) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        state.originalLayoutWidth = lp.width;
        state.originalLayoutHeight = lp.height;
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
            state.originalMarginStart = mlp.getMarginStart();
            state.originalMarginEnd = mlp.getMarginEnd();
            state.originalLeftMargin = mlp.leftMargin;
            state.originalTopMargin = mlp.topMargin;
            state.originalRightMargin = mlp.rightMargin;
            state.originalBottomMargin = mlp.bottomMargin;
            state.originalMarginsCaptured = true;
        }
        state.originalLayoutCaptured = true;
    }

    private static boolean restoreOriginalBatteryViewLayoutIfNeeded(View view, BatteryViewState state) {
        if (view == null || state == null || !state.originalLayoutCaptured) {
            return false;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return false;
        }
        boolean changed = false;
        if (lp.width != state.originalLayoutWidth) {
            lp.width = state.originalLayoutWidth;
            changed = true;
        }
        if (lp.height != state.originalLayoutHeight) {
            lp.height = state.originalLayoutHeight;
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(lp);
            view.requestLayout();
        }
        return changed;
    }

    private static boolean restoreOriginalBatteryViewMarginsIfNeeded(View view, BatteryViewState state) {
        if (view == null || state == null || !state.originalMarginsCaptured) {
            return false;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
            return false;
        }
        ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
        boolean changed = false;
        if (mlp.leftMargin != state.originalLeftMargin
                || mlp.topMargin != state.originalTopMargin
                || mlp.rightMargin != state.originalRightMargin
                || mlp.bottomMargin != state.originalBottomMargin) {
            mlp.setMargins(
                    state.originalLeftMargin,
                    state.originalTopMargin,
                    state.originalRightMargin,
                    state.originalBottomMargin);
            changed = true;
        }
        if (mlp.getMarginStart() != state.originalMarginStart) {
            mlp.setMarginStart(state.originalMarginStart);
            changed = true;
        }
        if (mlp.getMarginEnd() != state.originalMarginEnd) {
            mlp.setMarginEnd(state.originalMarginEnd);
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(mlp);
            view.requestLayout();
        }
        return changed;
    }

    private static boolean applyBatteryViewMarginsIfNeeded(View view, BatteryViewState state,
                                                           int marginStart, int marginEnd) {
        if (view == null || state == null) {
            return false;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (!(lp instanceof ViewGroup.MarginLayoutParams)) {
            return false;
        }
        ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
        boolean changed = false;
        if (mlp.topMargin != 0 || mlp.bottomMargin != 0) {
            mlp.topMargin = 0;
            mlp.bottomMargin = 0;
            changed = true;
        }
        if (mlp.getMarginStart() != marginStart) {
            mlp.setMarginStart(marginStart);
            changed = true;
        }
        if (mlp.getMarginEnd() != marginEnd) {
            mlp.setMarginEnd(marginEnd);
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(mlp);
            view.requestLayout();
        }
        return changed;
    }

    private static boolean resizeCustomBatteryView(View view, int width, int height) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return false;
        }
        boolean changed = false;
        if (lp.width != width) {
            lp.width = width;
            changed = true;
        }
        if (lp.height != height) {
            lp.height = height;
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(lp);
            view.requestLayout();
        }
        return changed;
    }

    private static int customBatteryMeasuredWidth(View view, ModuleConfig config, boolean showBolt) {
        return resolveBatteryRenderWidth(resolveBatterySquareSize(view, config), config, showBolt);
    }

    private static int customBatteryMeasuredHeight(View view, ModuleConfig config) {
        return resolveBatteryRenderHeight(resolveBatterySquareSize(view, config));
    }

    private static long getBatteryLayoutSignature(ModuleConfig config, boolean showBolt,
                                                  int width, int height,
                                                  int marginStart, int marginEnd) {
        long signature = 17L;
        signature = signature * 31L + (isBatteryCodeDrawEnabled(config) ? 1L : 0L);
        signature = signature * 31L + resolveBatteryPack(config).json.hashCode();
        signature = signature * 31L + (showBolt ? 1L : 0L);
        signature = signature * 31L + SettingsStore.normalizeScalePercent(config == null
                ? SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT
                : config.statusBarIconScalePercent);
        signature = signature * 31L + SettingsStore.normalizeScalePercent(config == null
                ? SettingsStore.DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT
                : config.batteryInnerTextScalePercent);
        signature = signature * 31L + width;
        signature = signature * 31L + height;
        signature = signature * 31L + marginStart;
        signature = signature * 31L + marginEnd;
        return signature;
    }

    private static long getBatteryRenderConfigSignature(ModuleConfig config) {
        long signature = 17L;
        signature = signature * 31L + (isBatteryCodeDrawEnabled(config) ? 1L : 0L);
        signature = signature * 31L + resolveBatteryPack(config).json.hashCode();
        signature = signature * 31L + SettingsStore.normalizeScalePercent(config == null
                ? SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT
                : config.statusBarIconScalePercent);
        signature = signature * 31L + SettingsStore.normalizeScalePercent(config == null
                ? SettingsStore.DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT
                : config.batteryInnerTextScalePercent);
        signature = signature * 31L + (config != null && config.batteryLevelTextEnabled ? 1L : 0L);
        signature = signature * 31L + (config != null && config.batteryHollowEnabled ? 1L : 0L);
        signature = signature * 31L + (config != null && config.batteryHollowFillFollowsLevel ? 1L : 0L);
        signature = signature * 31L + (config == null ? 0 : config.batteryIconYOffsetTenthDp);
        signature = signature * 31L + (config == null ? 0 : config.batteryBoltYOffsetTenthDp);
        return signature;
    }

    private static int resolveBatterySquareSize(View batteryView, ModuleConfig config) {
        return IconMetrics.resolveBatteryBoxHeight(
                batteryView == null ? null : batteryView.getContext(),
                resolveStatusBarIconScale(config));
    }

    private static int resolveBatteryMarginStart(View batteryView, ModuleConfig config) {
        return IconMetrics.resolveBatteryMarginStart(
                batteryView == null ? null : batteryView.getContext(),
                resolveStatusBarIconScale(config));
    }

    private static int resolveEffectiveBatteryMarginStart(View batteryView, BatteryViewState state,
            ModuleConfig config) {
        if (state != null && state.originalMarginsCaptured
                && state.originalMarginStart != Integer.MIN_VALUE) {
            return state.originalMarginStart;
        }
        return resolveBatteryMarginStart(batteryView, config);
    }

    private static int resolveBatteryMarginEnd(View batteryView, ModuleConfig config) {
        return IconMetrics.resolveBatteryMarginEnd(
                batteryView == null ? null : batteryView.getContext(),
                resolveStatusBarIconScale(config));
    }

    private static int resolveBatteryRenderHeight(int size) {
        return size;
    }

    private static int resolveBatteryRenderWidth(int size, ModuleConfig config, boolean showBolt) {
        return BatteryIconPainter.measureWidth(resolveBatteryPack(config), size, showBolt);
    }

    private static BatteryIconPack resolveBatteryPack(ModuleConfig config) {
        return config == null ? BatteryIconLibrary.defaultPack() : config.batteryIconPack;
    }

    private static void applyIosBatteryStyleIfNeeded(Object drawable) {
        Context context = (Context) ReflectUtils.getField(drawable, "mContext");
        if (context == null) {
            return;
        }
        ModuleConfig config = ModuleConfig.load(context);
        if (!isBatteryCodeDrawEnabled(config)) {
            return;
        }
        ReflectUtils.setIntField(drawable, "mDarkModeBackgroundColor", Color.BLACK);
        ReflectUtils.setIntField(drawable, "mLightModeBackgroundColor", Color.BLACK);
        ReflectUtils.setIntField(drawable, "mDarkModeFillColor", Color.BLACK);
        ReflectUtils.setIntField(drawable, "mLightModeFillColor", Color.BLACK);
        ReflectUtils.setIntField(drawable, "mIconTint", Color.BLACK);
        ReflectUtils.setPaintColor(drawable, "mFramePaint", Color.BLACK);
        ReflectUtils.setPaintColor(drawable, "mBatteryPaint", Color.BLACK);
        ReflectUtils.setPaintColor(drawable, "mTextPaint", Color.WHITE);
        ReflectUtils.setPaintColor(drawable, "mWarningTextPaint", Color.WHITE);
        ReflectUtils.setPaintColor(drawable, "mBoltPaint", Color.WHITE);
        ReflectUtils.setPaintColor(drawable, "mPlusPaint", Color.WHITE);
    }

    private void hookConstructors(ClassLoader loader, String className, ViewAction action) {
        try {
            Class<?> clazz = Class.forName(className, false, loader);
            for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
                constructor.setAccessible(true);
                hook(constructor).intercept(chain -> {
                    Object result = chain.proceed();
                    Object thisObject = chain.getThisObject();
                    if (thisObject instanceof View) {
                        View view = (View) thisObject;
                        view.post(() -> action.apply(view));
                    }
                    return result;
                });
            }
        } catch (Throwable t) {
            log(android.util.Log.WARN, TAG, "Failed to hook " + className, t);
        }
    }

    private static boolean isSignalWifiSwapEnabled(ModuleConfig config) {
        return config != null && config.enabled && config.signalWifiSwapEnabled;
    }

    private static void trackStatusIconContainer(ViewGroup parent) {
        if (parent != null && isStatusIconsContainer(parent)) {
            TRACKED_STATUS_ICON_CONTAINERS.put(parent, Boolean.TRUE);
        }
    }

    private static boolean isStatusIconsContainer(View view) {
        return view != null && "statusIcons".equals(getSystemUiIdName(view));
    }

    private static void applyStatusIconWifiSignalTranslationSwap(ViewGroup parent) {
        if (parent == null || !isStatusIconsContainer(parent)) {
            return;
        }
        trackStatusIconContainer(parent);
        ModuleConfig config = ModuleConfig.load(parent.getContext());
        if (!isSignalWifiSwapEnabled(config)) {
            return;
        }
        View wifiView = findPrimaryWifiIconView(parent);
        ArrayList<View> mobileViews = findOccupiedMobileIconViews(parent);
        if (wifiView == null || mobileViews.isEmpty() || mobileViews.contains(wifiView)) {
            return;
        }
        Object wifiState = getStatusIconViewState(wifiView);
        if (wifiState == null) {
            return;
        }
        float wifiX = getStatusIconStateX(wifiState);
        View firstMobileView = mobileViews.get(0);
        View lastMobileView = mobileViews.get(mobileViews.size() - 1);
        Object firstMobileState = getStatusIconViewState(firstMobileView);
        Object lastMobileState = getStatusIconViewState(lastMobileView);
        if (firstMobileState == null || lastMobileState == null) {
            return;
        }
        float mobileStartX = getStatusIconStateX(firstMobileState);
        float mobileEndX = getStatusIconStateX(lastMobileState)
                + getStatusIconViewTotalWidth(lastMobileView);
        if (wifiX > mobileStartX) {
            return;
        }
        int wifiWidth = getStatusIconViewTotalWidth(wifiView);
        float mobileGroupWidth = mobileEndX - mobileStartX;
        if (wifiWidth <= 0 || mobileGroupWidth <= 0f) {
            return;
        }
        float spacing = Math.max(0f, mobileStartX - (wifiX + wifiWidth));
        float mobileOffset = wifiX - mobileStartX;
        for (View mobileView : mobileViews) {
            Object mobileState = getStatusIconViewState(mobileView);
            if (mobileState != null) {
                setStatusIconStateX(mobileState,
                        getStatusIconStateX(mobileState) + mobileOffset);
            }
        }
        setStatusIconStateX(wifiState, wifiX + mobileGroupWidth + spacing);
    }

    private static Object getStatusIconViewState(View view) {
        if (view == null) {
            return null;
        }
        int tagId = getSystemUiId(view.getContext(), "status_bar_view_state_tag");
        return tagId == 0 ? null : view.getTag(tagId);
    }

    private static float getStatusIconStateX(Object state) {
        Object value = ReflectUtils.invokeNoArg(state, "getXTranslation");
        return value instanceof Number ? ((Number) value).floatValue() : 0f;
    }

    private static void setStatusIconStateX(Object state, float x) {
        ReflectUtils.invokeMethod(state, "setXTranslation", new Class[]{float.class}, x);
    }

    private static int getStatusIconViewTotalWidth(View view) {
        return view == null ? 0 : view.getWidth() + view.getPaddingStart() + view.getPaddingEnd();
    }

    private static boolean isStatusIconStateVisible(View view) {
        Object state = getStatusIconViewState(view);
        return state != null && ReflectUtils.getIntField(state, "visibleState", 2) == 0;
    }

    private static View findPrimaryWifiIconView(ViewGroup parent) {
        if (parent == null) {
            return null;
        }
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (isPrimaryWifiIconContainer(child) && isStatusIconStateVisible(child)) {
                return child;
            }
        }
        return null;
    }

    private static ArrayList<View> findOccupiedMobileIconViews(ViewGroup parent) {
        ArrayList<View> result = new ArrayList<>();
        if (parent == null) {
            return result;
        }
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (isOccupiedMobileIconContainer(child)) {
                result.add(child);
            }
        }
        Collections.sort(result, (left, right) -> Float.compare(
                getStatusIconStateX(getStatusIconViewState(left)),
                getStatusIconStateX(getStatusIconViewState(right))));
        return result;
    }

    private static boolean isPrimaryWifiIconContainer(View view) {
        return view != null
                && findSystemUiChild(view, "wifi_signal") != null
                && WIFI_SLOT_PRIMARY.equals(resolveWifiSlot(view));
    }

    private static boolean isMobileIconContainer(View view) {
        return view != null && findSystemUiChild(view, "mobile_signal") != null;
    }

    private static boolean isOccupiedMobileIconContainer(View view) {
        if (!isMobileIconContainer(view)
                || !isStatusIconStateVisible(view)
                || !isViewVisibleWithWidth(view)) {
            return false;
        }
        return isViewVisibleWithWidth(findSystemUiChild(view, "mobile_signal"));
    }

    private static boolean isViewVisibleWithWidth(View view) {
        return view != null && view.getVisibility() == View.VISIBLE && view.getWidth() > 0;
    }

    private static void trackStatusBarIconView(View view) {
        if (view == null) {
            return;
        }
        trackSingleStatusBarIconView(view);
        ViewParent parent = view.getParent();
        while (parent instanceof View) {
            View ancestor = (View) parent;
            if (isStatusBarContainerView(ancestor)) {
                trackSingleStatusBarIconView(ancestor);
            }
            parent = ancestor.getParent();
        }
    }

    private static void trackSingleStatusBarIconView(View view) {
        if (!shouldTrackStatusBarIconView(view)) {
            return;
        }
        boolean alreadyTracked = TRACKED_STATUS_BAR_ICON_VIEWS.containsKey(view);
        TRACKED_STATUS_BAR_ICON_VIEWS.put(view, Boolean.TRUE);
        ensureConfigRefreshObserver(view.getContext());
        if (alreadyTracked) {
            return;
        }
        view.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (left == oldLeft && top == oldTop && right == oldRight && bottom == oldBottom) {
                return;
            }
            v.post(() -> onSignalViewLayoutChanged(v));
        });
    }

    private static void trackWifiRefreshTarget(View view) {
        if (view == null) {
            return;
        }
        if (view instanceof ImageView && "wifi_signal".equals(getSystemUiIdName(view))) {
            TRACKED_WIFI_SIGNAL_VIEWS.put((ImageView) view, Boolean.TRUE);
        }
        View activityRoot = findWifiActivityRoot(view);
        if (activityRoot != null) {
            TRACKED_WIFI_ACTIVITY_ROOTS.put(activityRoot, Boolean.TRUE);
        }
    }

    private static boolean shouldTrackStatusBarIconView(View view) {
        if (view == null) {
            return false;
        }
        if (isPrivacyChipView(view) || isNotificationBackedStatusBarIconView(view)) {
            return true;
        }
        String className = view.getClass().getName();
        if ("com.android.systemui.statusbar.StatusBarIconView".equals(className)
                || "com.android.systemui.statusbar.pipeline.shared.ui.view.SingleBindableStatusBarIconView".equals(className)) {
            return true;
        }
        String idName = getSystemUiIdName(view);
        return "mobile_signal".equals(idName)
                || isStandaloneStatusBarImageView(view)
                || isStatusBarContainerView(view);
    }

    private static void applyStatusBarScaleIfNeeded(View view) {
        if (view == null) {
            return;
        }
        if (isNotificationIconView(view)) {
            return;
        }
        if (isPrivacyChipView(view)) {
            return;
        }
        ModuleConfig config = ModuleConfig.load(view.getContext());
        String idName = getSystemUiIdName(view);
        syncWifiActivityIndicatorsVisibility(view,
                config.enabled && isWifiCodeDrawEnabled(config));
        if (isMobileSignalRelatedId(idName)) {
            syncMobileActivityIndicatorsVisibility(view,
                    config.enabled && isSignalCodeDrawEnabled(config));
        }
        if (!config.enabled) {
            return;
        }
        if ("wifi_signal".equals(idName) && view instanceof ImageView) {
            ImageView imageView = (ImageView) view;
            if (isWifiCodeDrawEnabled(config)) {
                syncWifiIconLayout(imageView, config);
            } else {
                applyStandaloneStatusBarImageScale(view, config);
            }
            return;
        }
        if ("mobile_signal".equals(idName) && view instanceof ImageView) {
            if (isSignalCodeDrawEnabled(config)) {
                resetStandaloneImageScale((ImageView) view);
                applySignalIconOverride((ImageView) view);
            } else {
                applyStandaloneStatusBarImageScale(view, config);
            }
            return;
        }
        String className = view.getClass().getName();
        if ("com.android.systemui.statusbar.StatusBarIconView".equals(className)) {
            applyStatusBarIconViewScale(view, config);
            return;
        }
        if ("com.android.systemui.statusbar.pipeline.shared.ui.view.SingleBindableStatusBarIconView".equals(className)) {
            applyBindableStatusBarIconScale(view, config);
            return;
        }
        if (isStandaloneStatusBarImageView(view)) {
            applyStandaloneStatusBarImageScale(view, config);
            return;
        }
        if (isStatusBarContainerView(view)) {
            applyStatusBarContainerScale(view, config);
            return;
        }
    }

    private static void onSignalImageResourceAssigned(ImageView view, int resId) {
        onSignalImageAssigned(view, SIGNAL_IMAGE_ASSIGNMENT_RESOURCE, resId, null, null);
    }

    private static void onSignalImageIconAssigned(ImageView view, Icon icon) {
        onSignalImageAssigned(view, SIGNAL_IMAGE_ASSIGNMENT_ICON, 0, icon, null);
    }

    private void hookStatusBarIconConstructors(ClassLoader loader) {
        hookConstructors(loader, "com.android.systemui.statusbar.StatusBarIconView", view -> {
            trackStatusBarIconView(view);
            applyStatusBarScaleIfNeeded(view);
        });
        hookConstructors(loader, "com.android.systemui.statusbar.pipeline.shared.ui.view.SingleBindableStatusBarIconView", view -> {
            trackStatusBarIconView(view);
            applyStatusBarScaleIfNeeded(view);
        });
        hookConstructors(loader, "com.android.systemui.privacy.OngoingPrivacyChip", view -> {
            trackStatusBarIconView(view);
            applyStatusBarScaleIfNeeded(view);
        });
        hookConstructors(loader, "com.flyme.systemui.privacy.FlymeOngoingPrivacyChip", view -> {
            trackStatusBarIconView(view);
            applyStatusBarScaleIfNeeded(view);
        });
    }

    private static void onSignalImageDrawableAssigned(ImageView view, Drawable drawable) {
        onSignalImageAssigned(view, SIGNAL_IMAGE_ASSIGNMENT_DRAWABLE, 0, null, drawable);
    }

    private static void onSignalImageAssigned(ImageView view, int assignmentType, int resId,
                                              Icon icon, Drawable drawable) {
        trackStatusBarIconView(view);
        trackWifiRefreshTarget(view);
        if (assignmentType == SIGNAL_IMAGE_ASSIGNMENT_DRAWABLE
                && isSignalDrawableApplyGuardActive(view)) {
            if (isWifiPerfLoggingEnabled() && "wifi_signal".equals(getSystemUiIdName(view))) {
                logWifiPerf(LAST_WIFI_PERF_EVENT_ID, "image.assign.guardSkip",
                        describeWifiAssignmentForPerf(view, assignmentType, resId, icon, drawable)
                                + "," + describeWifiViewForPerf(view));
            }
            return;
        }
        String idName = getSystemUiIdName(view);
        if ("mobile_type".equals(idName)) {
            recordMobileTypeImageAssignment(view, assignmentType, resId, icon, drawable);
        }
        if (!isMobileSignalRelatedId(idName)) {
            applyStatusBarScaleIfNeeded(view);
            return;
        }
        ModuleConfig config = ModuleConfig.load(view.getContext());
        if (!isSignalCodeDrawEnabled(config)) {
            if ("mobile_type".equals(idName)) {
                setMobileTypeVisibility(view, true);
            }
            applyStatusBarScaleIfNeeded(view);
            return;
        }
        if ("mobile_type".equals(idName)) {
            setMobileTypeVisibility(view, false);
            refreshLinkedSignalViews(view);
            return;
        }
        if ("mobile_signal".equals(idName) && drawable != null) {
            SIGNAL_DRAWABLE_OWNERS.put(drawable, view);
        }
        if ("mobile_signal".equals(idName)) {
            bindSignalViewState(view);
            applySignalIconOverride(view);
            return;
        }
        applyStatusBarScaleIfNeeded(view);
    }

    private static void recordMobileTypeImageAssignment(ImageView view, int assignmentType, int resId,
                                                        Icon icon, Drawable drawable) {
        switch (assignmentType) {
            case SIGNAL_IMAGE_ASSIGNMENT_RESOURCE:
                recordMobileTypeResourceAssignment(view, resId);
                return;
            case SIGNAL_IMAGE_ASSIGNMENT_ICON:
                recordMobileTypeIconAssignment(view, icon);
                return;
            case SIGNAL_IMAGE_ASSIGNMENT_DRAWABLE:
                recordMobileTypeDrawableAssignment(view, drawable);
                return;
            default:
                return;
        }
    }

    private static void onSignalViewLayoutChanged(View view) {
        trackStatusBarIconView(view);
        trackWifiRefreshTarget(view);
        String idName = getSystemUiIdName(view);
        if ("wifi_signal".equals(idName) && view instanceof ImageView) {
            ModuleConfig config = ModuleConfig.load(view.getContext());
            if (isWifiCodeDrawEnabled(config)) {
                syncWifiIconLayout((ImageView) view, config);
            } else {
                applyStatusBarScaleIfNeeded(view);
            }
            return;
        }
        if (!isMobileSignalRelatedId(idName)) {
            if (isStatusBarIconCandidate(view)) {
                applyStatusBarScaleIfNeeded(view);
            }
            return;
        }
        ModuleConfig config = ModuleConfig.load(view.getContext());
        if (!isSignalCodeDrawEnabled(config)) {
            if ("mobile_type".equals(idName)) {
                setMobileTypeVisibility(view, true);
            }
            applyStatusBarScaleIfNeeded(view);
            return;
        }
        if ("mobile_type".equals(idName)) {
            setMobileTypeVisibility(view, false);
            refreshLinkedSignalViews(view);
            return;
        }
        if ("mobile_signal".equals(idName) && view instanceof ImageView) {
            bindSignalViewState(view);
            applySignalIconOverride((ImageView) view);
            return;
        }
        applyStatusBarScaleIfNeeded(view);
    }

    private static void onSignalDrawableLevelChanged(Drawable drawable, int rawLevel) {
        if (drawable == null) {
            return;
        }
        View owner = SIGNAL_DRAWABLE_OWNERS.get(drawable);
        ModuleConfig config = owner == null ? ModuleConfig.load(ModuleConfig.getSystemUiContext())
                : ModuleConfig.load(owner.getContext());
        if (!isSignalCodeDrawEnabled(config)
                && !isTelephonyDebugEnabled(config)) {
            return;
        }
        if (!isSignalCodeDrawEnabled(config)) {
            LAST_SIGNAL_LEVEL = normalizeSignalLevel(rawLevel);
        }
    }

    private static TelephonyDisplayInfoState rememberTelephonyDisplayInfoState(TelephonyDisplayInfo displayInfo) {
        TelephonyDisplayInfoState state = TELEPHONY_DISPLAY_INFO_STATES.get(displayInfo);
        if (state == null) {
            state = new TelephonyDisplayInfoState();
            TELEPHONY_DISPLAY_INFO_STATES.put(displayInfo, state);
        }
        return state;
    }

    private static void bindTelephonyDisplayInfoToSubId(TelephonyDisplayInfo displayInfo, int subId) {
        if (displayInfo == null || !SubscriptionManager.isValidSubscriptionId(subId)) {
            return;
        }
        ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
        subId = resolveEffectiveTelephonyDebugSubId(config, subId);
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return;
        }
        TelephonyDisplayInfoState state = rememberTelephonyDisplayInfoState(displayInfo);
        state.subId = subId;
        LAST_MOBILE_TYPE_DISPLAY_INFO_SUB_ID = subId;
        MobileTypeSubState subState = rememberMobileTypeSubState(subId);
        if (subState != null) {
            if (state.networkType != Integer.MIN_VALUE) {
                subState.networkType = state.networkType;
            }
            if (state.overrideNetworkType != Integer.MIN_VALUE) {
                subState.overrideNetworkType = state.overrideNetworkType;
            }
        }
    }

    private static void primeTelephonyDisplayInfoState(TelephonyDisplayInfo displayInfo) {
        if (displayInfo == null) {
            return;
        }
        beginInternalMobileTypeQuery();
        try {
            try {
                displayInfo.getNetworkType();
            } catch (Throwable ignored) {
            }
            try {
                displayInfo.getOverrideNetworkType();
            } catch (Throwable ignored) {
            }
        } finally {
            endInternalMobileTypeQuery();
        }
    }

    private static int resolveTelephonyCallbackSubId(Object callback) {
        if (callback == null) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        int subId = resolveSubIdFromCarrierCallbackOwner(ReflectUtils.getField(callback, "$this_run"));
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        subId = resolveSubIdFromCarrierCallbackOwner(ReflectUtils.getField(callback, "this$0"));
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        return resolveSubIdFromCarrierCallbackOwner(callback);
    }

    private static int resolveSubIdFromCarrierCallbackOwner(Object owner) {
        if (owner == null) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        int subId = ReflectUtils.invokeNoArgInt(owner, "getSubId",
                SubscriptionManager.INVALID_SUBSCRIPTION_ID);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        subId = ReflectUtils.getIntField(owner, "subId", SubscriptionManager.INVALID_SUBSCRIPTION_ID);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        subId = ReflectUtils.getIntField(owner, "mSubId", SubscriptionManager.INVALID_SUBSCRIPTION_ID);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        subId = resolveSubIdFromTelephonyManager(ReflectUtils.getField(owner, "telephonyManager"));
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        subId = resolveSubIdFromTelephonyManager(ReflectUtils.getField(owner, "mPhone"));
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        Object subscriptionInfo = ReflectUtils.getField(owner, "mSubscriptionInfo");
        if (subscriptionInfo instanceof SubscriptionInfo) {
            return ((SubscriptionInfo) subscriptionInfo).getSubscriptionId();
        }
        return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    }

    private static int resolveSubIdFromTelephonyManager(Object object) {
        if (!(object instanceof TelephonyManager)) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        TelephonyManager manager = (TelephonyManager) object;
        Integer mappedSubId = TELEPHONY_MANAGER_SUB_IDS.get(manager);
        if (mappedSubId != null && SubscriptionManager.isValidSubscriptionId(mappedSubId)) {
            return mappedSubId;
        }
        try {
            return manager.getSubscriptionId();
        } catch (Throwable ignored) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
    }

    private static MobileTypeSubState rememberMobileTypeSubState(Integer subId) {
        if (subId == null || !SubscriptionManager.isValidSubscriptionId(subId)) {
            return null;
        }
        synchronized (MOBILE_TYPE_SUB_STATES) {
            MobileTypeSubState state = MOBILE_TYPE_SUB_STATES.get(subId);
            if (state == null) {
                state = new MobileTypeSubState();
                MOBILE_TYPE_SUB_STATES.put(subId, state);
            }
            return state;
        }
    }

    private static MobileTypeSubState snapshotMobileTypeSubState(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return null;
        }
        synchronized (MOBILE_TYPE_SUB_STATES) {
            MobileTypeSubState state = MOBILE_TYPE_SUB_STATES.get(subId);
            if (state == null) {
                return null;
            }
            MobileTypeSubState snapshot = new MobileTypeSubState();
            snapshot.networkType = state.networkType;
            snapshot.overrideNetworkType = state.overrideNetworkType;
            snapshot.nrState = state.nrState;
            snapshot.nrCaState = state.nrCaState;
            snapshot.flymeIconGroup = state.flymeIconGroup;
            return snapshot;
        }
    }

    private static void recordMobileTypeResourceAssignment(ImageView view, int resId) {
        LAST_MOBILE_TYPE_RESOURCE_ID = resId;
        LAST_MOBILE_TYPE_RESOURCE_NAME = resolveResourceName(view == null ? null : view.getContext(), resId);
        LAST_MOBILE_TYPE_ICON_TYPE = "";
        LAST_MOBILE_TYPE_ICON_RESOURCE_ID = 0;
        LAST_MOBILE_TYPE_ICON_RESOURCE_PACKAGE = "";
        LAST_MOBILE_TYPE_ICON_RESOURCE_NAME = "";
        LAST_MOBILE_TYPE_DRAWABLE_CLASS = view == null || view.getDrawable() == null
                ? ""
                : view.getDrawable().getClass().getName();
        LAST_MOBILE_TYPE_VIEW_VISIBILITY = view == null ? View.VISIBLE : view.getVisibility();
    }

    private static void recordMobileTypeIconAssignment(ImageView view, Icon icon) {
        LAST_MOBILE_TYPE_RESOURCE_ID = 0;
        LAST_MOBILE_TYPE_RESOURCE_NAME = "";
        LAST_MOBILE_TYPE_ICON_TYPE = describeIconType(icon);
        LAST_MOBILE_TYPE_ICON_RESOURCE_PACKAGE = resolveIconResourcePackage(icon);
        LAST_MOBILE_TYPE_ICON_RESOURCE_ID = resolveIconResourceId(icon);
        LAST_MOBILE_TYPE_ICON_RESOURCE_NAME = resolveIconResourceName(view == null ? null : view.getContext(), icon);
        LAST_MOBILE_TYPE_DRAWABLE_CLASS = view == null || view.getDrawable() == null
                ? ""
                : view.getDrawable().getClass().getName();
        LAST_MOBILE_TYPE_VIEW_VISIBILITY = view == null ? View.VISIBLE : view.getVisibility();
    }

    private static void recordMobileTypeDrawableAssignment(ImageView view, Drawable drawable) {
        LAST_MOBILE_TYPE_DRAWABLE_CLASS = drawable == null ? "null" : drawable.getClass().getName();
        LAST_MOBILE_TYPE_VIEW_VISIBILITY = view == null ? View.VISIBLE : view.getVisibility();
    }

    private static String describeMobileIconGroup(Object iconGroup) {
        if (iconGroup == null) {
            return "null";
        }
        Object name = ReflectUtils.getField(iconGroup, "name");
        if (name != null) {
            return String.valueOf(name);
        }
        return safeToString(iconGroup);
    }

    private static String normalizeMobileIconGroupLabel(String value) {
        if (TextUtils.isEmpty(value)) {
            return "";
        }
        String normalized = value.trim();
        if (TextUtils.isEmpty(normalized)
                || "null".equalsIgnoreCase(normalized)
                || "unknown".equalsIgnoreCase(normalized)
                || "-".equals(normalized)) {
            return "";
        }
        return normalized;
    }

    private static String resolveResourceName(Context context, int resId) {
        if (resId == 0) {
            return "0";
        }
        if (context == null) {
            return "0x" + Integer.toHexString(resId);
        }
        try {
            return context.getResources().getResourceName(resId);
        } catch (Throwable ignored) {
            return "0x" + Integer.toHexString(resId);
        }
    }

    private static String resolveIconResourceName(Context context, Icon icon) {
        if (icon == null) {
            return "";
        }
        try {
            if (icon.getType() != Icon.TYPE_RESOURCE) {
                return describeIconType(icon);
            }
            int resId = resolveIconResourceId(icon);
            String packageName = resolveIconResourcePackage(icon);
            if (resId == 0) {
                return "0";
            }
            if (context == null || TextUtils.isEmpty(packageName)
                    || packageName.equals(context.getPackageName())) {
                return resolveResourceName(context, resId);
            }
            PackageManager packageManager = context.getPackageManager();
            Resources resources = packageManager == null ? null : packageManager.getResourcesForApplication(packageName);
            if (resources != null) {
                return resources.getResourceName(resId);
            }
        } catch (Throwable ignored) {
        }
        return "0x" + Integer.toHexString(resolveIconResourceId(icon));
    }

    private static int resolveIconResourceId(Icon icon) {
        if (icon == null) {
            return 0;
        }
        try {
            return icon.getType() == Icon.TYPE_RESOURCE ? icon.getResId() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static String resolveIconResourcePackage(Icon icon) {
        if (icon == null) {
            return "";
        }
        try {
            return icon.getType() == Icon.TYPE_RESOURCE ? safeToString(icon.getResPackage()) : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String describeIconType(Icon icon) {
        if (icon == null) {
            return "null";
        }
        switch (icon.getType()) {
            case Icon.TYPE_BITMAP:
                return "BITMAP";
            case Icon.TYPE_RESOURCE:
                return "RESOURCE";
            case Icon.TYPE_DATA:
                return "DATA";
            case Icon.TYPE_URI:
                return "URI";
            case Icon.TYPE_ADAPTIVE_BITMAP:
                return "ADAPTIVE_BITMAP";
            case Icon.TYPE_URI_ADAPTIVE_BITMAP:
                return "URI_ADAPTIVE_BITMAP";
            default:
                return "type=" + icon.getType();
        }
    }

    private static String describeVisibility(int visibility) {
        switch (visibility) {
            case View.VISIBLE:
                return "VISIBLE";
            case View.INVISIBLE:
                return "INVISIBLE";
            case View.GONE:
                return "GONE";
            default:
                return String.valueOf(visibility);
        }
    }

    private static String describeNetworkType(int networkType) {
        if (networkType == Integer.MIN_VALUE) {
            return "unknown";
        }
        String label;
        switch (networkType) {
            case TelephonyManager.NETWORK_TYPE_UNKNOWN:
                label = "UNKNOWN";
                break;
            case TelephonyManager.NETWORK_TYPE_GPRS:
                label = "GPRS";
                break;
            case TelephonyManager.NETWORK_TYPE_EDGE:
                label = "EDGE";
                break;
            case TelephonyManager.NETWORK_TYPE_UMTS:
                label = "UMTS";
                break;
            case TelephonyManager.NETWORK_TYPE_CDMA:
                label = "CDMA";
                break;
            case TelephonyManager.NETWORK_TYPE_EVDO_0:
                label = "EVDO_0";
                break;
            case TelephonyManager.NETWORK_TYPE_EVDO_A:
                label = "EVDO_A";
                break;
            case TelephonyManager.NETWORK_TYPE_1xRTT:
                label = "1xRTT";
                break;
            case TelephonyManager.NETWORK_TYPE_HSDPA:
                label = "HSDPA";
                break;
            case TelephonyManager.NETWORK_TYPE_HSUPA:
                label = "HSUPA";
                break;
            case TelephonyManager.NETWORK_TYPE_HSPA:
                label = "HSPA";
                break;
            case TelephonyManager.NETWORK_TYPE_IDEN:
                label = "IDEN";
                break;
            case TelephonyManager.NETWORK_TYPE_EVDO_B:
                label = "EVDO_B";
                break;
            case TelephonyManager.NETWORK_TYPE_LTE:
                label = "LTE";
                break;
            case TelephonyManager.NETWORK_TYPE_EHRPD:
                label = "EHRPD";
                break;
            case TelephonyManager.NETWORK_TYPE_HSPAP:
                label = "HSPAP";
                break;
            case TelephonyManager.NETWORK_TYPE_GSM:
                label = "GSM";
                break;
            case TelephonyManager.NETWORK_TYPE_TD_SCDMA:
                label = "TD_SCDMA";
                break;
            case TelephonyManager.NETWORK_TYPE_IWLAN:
                label = "IWLAN";
                break;
            case TelephonyManager.NETWORK_TYPE_NR:
                label = "NR";
                break;
            default:
                label = "unknown";
                break;
        }
        return networkType + " (" + label + ")";
    }

    private static String describeOverrideNetworkType(int overrideNetworkType) {
        if (overrideNetworkType == Integer.MIN_VALUE) {
            return "unknown";
        }
        String label;
        switch (overrideNetworkType) {
            case TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE:
                label = "NONE";
                break;
            case TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA:
                label = "LTE_CA";
                break;
            case TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_ADVANCED_PRO:
                label = "LTE_ADVANCED_PRO";
                break;
            case TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA:
                label = "NR_NSA";
                break;
            case TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE:
                label = "NR_NSA_MMWAVE";
                break;
            case TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED:
                label = "NR_ADVANCED";
                break;
            default:
                label = "unknown";
                break;
        }
        return overrideNetworkType + " (" + label + ")";
    }

    private static String describeNrState(int nrState) {
        if (nrState == Integer.MIN_VALUE) {
            return "unknown";
        }
        String label;
        switch (nrState) {
            case 0:
                label = "NONE";
                break;
            case 1:
                label = "RESTRICTED";
                break;
            case 2:
                label = "NOT_RESTRICTED";
                break;
            case 3:
                label = "CONNECTED";
                break;
            default:
                label = "unknown";
                break;
        }
        return nrState + " (" + label + ")";
    }

    private static String describeMobileTypeBadge(int badge) {
        switch (badge) {
            case Integer.MIN_VALUE:
                return "UNRESOLVED";
            case SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE:
                return "NONE";
            case SignalPreviewPainter.MOBILE_TYPE_BADGE_5G:
                return "5G";
            case SignalPreviewPainter.MOBILE_TYPE_BADGE_5GA:
                return "5GA";
            case SignalPreviewPainter.MOBILE_TYPE_BADGE_CUSTOM:
                return "NON_5G";
            default:
                return "UNKNOWN(" + badge + ")";
        }
    }

    private static int resolveSignalMobileTypeBadgeFromCachedState(Context context) {
        if (context != null && isUsingWifiOnlyInternet(context)) {
            return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
        }
        int subId = resolveDefaultDataSubscriptionId();
        MobileTypeSubState state = snapshotResolvedMobileTypeSubState(subId);
        int badge = resolveSignalMobileTypeBadgeFromSubState(state);
        if (badge != Integer.MIN_VALUE) {
            return badge;
        }
        return SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE;
    }

    private static String nonEmpty(String value) {
        return TextUtils.isEmpty(value) ? "-" : value;
    }

    private static String nonNullText(String value) {
        return value == null ? "" : value;
    }

    private static String safeToString(Object value) {
        try {
            return value == null ? "" : String.valueOf(value);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static int resolveSignalBars(String idName, View view) {
        if ("mobile_signal".equals(idName)) {
            int level = resolveSignalLevelForSubId(
                    view == null ? null : view.getContext(),
                    resolveSignalViewSubId(view));
            if (level >= 0) {
                return level;
            }
            if (LAST_SIGNAL_LEVEL >= 0) {
                return LAST_SIGNAL_LEVEL;
            }
        }
        return LAST_CELLULAR_LEVEL >= 0 ? normalizeSignalLevel(LAST_CELLULAR_LEVEL) : -1;
    }

    private static int resolveSignalLevelForSubId(Context context, int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return -1;
        }
        ModuleConfig config = ModuleConfig.load(
                context == null ? ModuleConfig.getSystemUiContext() : context);
        int debugLevel = resolveTelephonyDebugSignalLevel(config, subId);
        if (debugLevel >= 0) {
            return debugLevel;
        }
        SignalLevelSubState state = snapshotSignalLevelSubState(subId);
        if (state != null && state.level >= 0) {
            return state.level;
        }
        return -1;
    }

    private static MergedSignalLevels resolveMergedSignalLevels(ImageView view, View mobileGroup) {
        MergedSignalLevels levels = new MergedSignalLevels();
        int fallbackLevel = resolveSignalBars("mobile_signal", view);
        levels.primaryLevel = fallbackLevel;
        levels.secondaryLevel = fallbackLevel;
        Context context = view == null ? null : view.getContext();
        ModuleConfig config = ModuleConfig.load(
                context == null ? ModuleConfig.getSystemUiContext() : context);
        if (isTelephonyDebugEnabled(config)) {
            int simCount = resolveTelephonyDebugActiveSubscriptionCount(config);
            if (simCount >= 1) {
                int primaryLevel = resolveSignalLevelForSubId(context, TELEPHONY_DEBUG_SUB_ID_CARD1);
                if (primaryLevel >= 0) {
                    levels.primaryLevel = primaryLevel;
                }
            }
            if (simCount >= 2) {
                int secondaryLevel = resolveSignalLevelForSubId(context, TELEPHONY_DEBUG_SUB_ID_CARD2);
                if (secondaryLevel >= 0) {
                    levels.secondaryLevel = secondaryLevel;
                }
            } else {
                levels.secondaryLevel = levels.primaryLevel;
            }
            normalizeMergedSignalLevels(levels);
            return levels;
        }

        ArrayList<View> groups = collectSiblingMobileSignalGroups(mobileGroup);
        int slot1SubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        int slot2SubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        int firstObservedSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        int secondObservedSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        for (int i = 0; i < groups.size(); i++) {
            int subId = resolveSubIdFromCarrierCallbackOwner(groups.get(i));
            if (!SubscriptionManager.isValidSubscriptionId(subId)) {
                continue;
            }
            if (!SubscriptionManager.isValidSubscriptionId(firstObservedSubId)) {
                firstObservedSubId = subId;
            } else if (subId != firstObservedSubId
                    && !SubscriptionManager.isValidSubscriptionId(secondObservedSubId)) {
                secondObservedSubId = subId;
            }
            int simSlotIndex = resolveSignalSubSlotIndex(context, subId);
            if (simSlotIndex == 0 && !SubscriptionManager.isValidSubscriptionId(slot1SubId)) {
                slot1SubId = subId;
            } else if (simSlotIndex == 1
                    && subId != slot1SubId
                    && !SubscriptionManager.isValidSubscriptionId(slot2SubId)) {
                slot2SubId = subId;
            }
        }

        int primarySubId = SubscriptionManager.isValidSubscriptionId(slot1SubId)
                ? slot1SubId
                : firstObservedSubId;
        int secondarySubId = SubscriptionManager.isValidSubscriptionId(slot2SubId)
                ? slot2SubId
                : secondObservedSubId;
        if (!SubscriptionManager.isValidSubscriptionId(secondarySubId)
                || secondarySubId == primarySubId) {
            secondarySubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }

        int primaryLevel = resolveSignalLevelForSubId(context, primarySubId);
        if (primaryLevel >= 0) {
            levels.primaryLevel = primaryLevel;
        }
        int secondaryLevel = resolveSignalLevelForSubId(context, secondarySubId);
        if (secondaryLevel >= 0) {
            levels.secondaryLevel = secondaryLevel;
        }
        normalizeMergedSignalLevels(levels);
        return levels;
    }

    private static void normalizeMergedSignalLevels(MergedSignalLevels levels) {
        if (levels == null) {
            return;
        }
        if (levels.primaryLevel < 0 && levels.secondaryLevel >= 0) {
            levels.primaryLevel = levels.secondaryLevel;
        }
        if (levels.secondaryLevel < 0 && levels.primaryLevel >= 0) {
            levels.secondaryLevel = levels.primaryLevel;
        }
        if (levels.primaryLevel < 0) {
            levels.primaryLevel = 0;
        }
        if (levels.secondaryLevel < 0) {
            levels.secondaryLevel = levels.primaryLevel;
        }
    }

    private static int resolveSignalSubSlotIndex(Context context, int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return -1;
        }
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD1) {
            return 0;
        }
        if (subId == TELEPHONY_DEBUG_SUB_ID_CARD2) {
            return 1;
        }
        synchronized (SIGNAL_SUB_SLOT_INDEX_CACHE) {
            Integer cached = SIGNAL_SUB_SLOT_INDEX_CACHE.get(subId);
            if (cached != null) {
                return cached;
            }
        }
        if (context == null) {
            return -1;
        }
        try {
            SubscriptionManager manager = context.getSystemService(SubscriptionManager.class);
            if (manager == null) {
                return -1;
            }
            SubscriptionInfo info = manager.getActiveSubscriptionInfo(subId);
            int slotIndex = info == null ? -1 : info.getSimSlotIndex();
            if (slotIndex >= 0) {
                synchronized (SIGNAL_SUB_SLOT_INDEX_CACHE) {
                    SIGNAL_SUB_SLOT_INDEX_CACHE.put(subId, slotIndex);
                }
            }
            return slotIndex;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private static void clearSignalSubSlotIndexCache() {
        synchronized (SIGNAL_SUB_SLOT_INDEX_CACHE) {
            SIGNAL_SUB_SLOT_INDEX_CACHE.clear();
        }
    }

    private static int normalizeSignalLevel(int rawLevel) {
        if (rawLevel < 0) {
            return -1;
        }
        int level = rawLevel & 0xff;
        if (level <= 4) {
            return level;
        }
        return 0;
    }

    private static int resolveActiveSubscriptionCount(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        if (isTelephonyDebugEnabled(config)) {
            int count = resolveTelephonyDebugActiveSubscriptionCount(config);
            if (count != LAST_ACTIVE_SUBSCRIPTION_COUNT) {
                clearSignalSubSlotIndexCache();
            }
            LAST_ACTIVE_SUBSCRIPTION_COUNT = count;
            return count;
        }
        if (context == null) {
            return LAST_ACTIVE_SUBSCRIPTION_COUNT;
        }
        try {
            SubscriptionManager manager = context.getSystemService(SubscriptionManager.class);
            if (manager == null) {
                return LAST_ACTIVE_SUBSCRIPTION_COUNT;
            }
            int count = manager.getActiveSubscriptionInfoCount();
            if (count != LAST_ACTIVE_SUBSCRIPTION_COUNT) {
                clearSignalSubSlotIndexCache();
            }
            LAST_ACTIVE_SUBSCRIPTION_COUNT = count;
            return count;
        } catch (Throwable ignored) {
            return LAST_ACTIVE_SUBSCRIPTION_COUNT;
        }
    }

    private static void applySignalIconOverride(ImageView view) {
        if (view == null) {
            return;
        }
        Context context = view.getContext();
        ModuleConfig config = ModuleConfig.load(context);
        syncMobileActivityIndicatorsVisibility(view, isSignalCodeDrawEnabled(config));
        if (!isSignalCodeDrawEnabled(config)) {
            return;
        }
        int simCount = resolveActiveSubscriptionCount(context);
        boolean mergedDual = simCount >= 2;
        View mobileGroup = findMobileSignalGroup(view);
        updateSignalSlotVisibility(mobileGroup, simCount);
        if (simCount <= 0) {
            return;
        }
        if (!isPrimarySignalView(view, mobileGroup)) {
            return;
        }
        alignSignalIconVertically(view);
        bindSignalViewState(view);
        int mobileTypeBadge = resolveSignalMobileTypeBadge(config, context);
        String mobileTypeBadgeText = mobileTypeBadge == SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE
                ? null
                : resolveSignalMobileTypeBadgeText(config, mobileTypeBadge);
        MergedSignalLevels mergedSignalLevels = mergedDual
                ? resolveMergedSignalLevels(view, mobileGroup)
                : null;
        int signalLevel = mergedDual
                ? mergedSignalLevels.primaryLevel
                : resolveSignalBars("mobile_signal", view);
        int secondarySignalLevel = mergedDual
                ? mergedSignalLevels.secondaryLevel
                : signalLevel;
        int targetHeight = resolveTargetSignalIconBoxSize(view);
        resizeSignalIconView(view, mobileTypeBadge, mobileTypeBadgeText);
        int intrinsicHeight = SignalPreviewPainter.resolveIntrinsicHeight(targetHeight);
        int intrinsicWidth = SignalPreviewPainter.resolveIntrinsicWidth(
                intrinsicHeight, mobileTypeBadge, mobileTypeBadgeText);
        Drawable current = view.getDrawable();
        if (current instanceof SignalIconDrawable) {
            SignalIconDrawable signalDrawable = (SignalIconDrawable) current;
            if (signalDrawable.matchesGeometry(
                    mergedDual, intrinsicWidth, intrinsicHeight, mobileTypeBadge,
                    mobileTypeBadgeText)) {
                signalDrawable.setTintList(view.getImageTintList());
                signalDrawable.setSignalLevels(signalLevel, secondarySignalLevel);
                return;
            }
        }
        SignalIconDrawable drawable = new SignalIconDrawable(
                view, mergedDual, intrinsicWidth, intrinsicHeight, mobileTypeBadge,
                signalLevel, secondarySignalLevel, mobileTypeBadgeText);
        drawable.setAlpha(view.getImageAlpha());
        drawable.setState(view.getDrawableState());
        drawable.setTintList(view.getImageTintList());
        applySignalDrawableToView(view, drawable);
    }

    private static void applySignalDrawableToView(ImageView view, Drawable drawable) {
        if (view == null) {
            return;
        }
        synchronized (SIGNAL_DRAWABLE_APPLY_GUARDS) {
            if (Boolean.TRUE.equals(SIGNAL_DRAWABLE_APPLY_GUARDS.get(view))) {
                return;
            }
            SIGNAL_DRAWABLE_APPLY_GUARDS.put(view, Boolean.TRUE);
        }
        try {
            view.setImageDrawable(drawable);
            if (drawable != null) {
                SIGNAL_DRAWABLE_OWNERS.put(drawable, view);
            }
        } finally {
            synchronized (SIGNAL_DRAWABLE_APPLY_GUARDS) {
                SIGNAL_DRAWABLE_APPLY_GUARDS.remove(view);
            }
        }
    }

    private static void applyWifiDrawableToView(ImageView view, Drawable drawable) {
        applySignalDrawableToView(view, drawable);
    }

    private static boolean isSignalDrawableApplyGuardActive(ImageView view) {
        if (view == null) {
            return false;
        }
        synchronized (SIGNAL_DRAWABLE_APPLY_GUARDS) {
            return Boolean.TRUE.equals(SIGNAL_DRAWABLE_APPLY_GUARDS.get(view));
        }
    }

    private static void applyWifiIconOverride(ImageView view, int resId, Icon icon, Drawable drawable,
                                              String source) {
        if (view == null) {
            return;
        }
        boolean debug = isWifiPerfLoggingEnabled();
        long eventId = LAST_WIFI_PERF_EVENT_ID;
        long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
        ModuleConfig config = ModuleConfig.load(view.getContext());
        boolean mergedDualWifi = shouldMergeDualWifiIntoPrimary(config);
        if (!isWifiCodeDrawEnabled(config)) {
            if (debug) {
                logWifiPerf(eventId, "override.skip",
                        "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                + ",source=" + source
                                + ",reason=codeDrawDisabled,"
                                + describeWifiViewForPerf(view));
            }
            return;
        }
        WifiIconRenderer renderer = resolveWifiIconRenderer(view, config);
        syncWifiIconLayout(view, config, mergedDualWifi, renderer);
        int level = resolveWifiLevel(view, resId, icon, drawable);
        String slot = resolveWifiSlot(view);
        boolean showSecondaryBadge = mergedDualWifi && WIFI_SLOT_PRIMARY.equals(slot);
        int secondaryLevel = resolveMergedViceWifiLevel();
        int intrinsicHeight = resolveWifiIconIntrinsicHeight(view);
        int visualBandHeight = resolveWifiIconVisualBandHeight(view, config);
        int intrinsicWidth = resolveWifiIconIntrinsicWidth(view, intrinsicHeight);
        float verticalOffsetPx = SettingsStore.positionOffsetTenthDpToPx(view.getContext(),
                SettingsStore.normalizeIconYOffsetTenthDp(config.wifiYOffsetTenthDp));
        Drawable current = view.getDrawable();
        if (current instanceof WifiIconDrawable) {
            WifiIconDrawable wifiDrawable = (WifiIconDrawable) current;
            if (wifiDrawable.matchesConfiguration(renderer.getStyleId(),
                    intrinsicWidth, intrinsicHeight, visualBandHeight)) {
                boolean changed = wifiDrawable.setStateValues(
                        level, showSecondaryBadge, secondaryLevel, verticalOffsetPx);
                if (debug) {
                    logWifiPerf(eventId, "override.reuse",
                            "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                    + ",source=" + source
                                    + ",changed=" + changed
                                    + ",level=" + level
                                    + ",secondaryLevel=" + secondaryLevel
                                    + ",showSecondary=" + showSecondaryBadge
                                    + "," + describeWifiViewForPerf(view));
                }
                return;
            }
        }
        WifiIconDrawable wifiDrawable = new WifiIconDrawable(renderer,
                intrinsicWidth, intrinsicHeight, visualBandHeight,
                level, showSecondaryBadge, secondaryLevel, verticalOffsetPx);
        wifiDrawable.setAlpha(view.getImageAlpha());
        wifiDrawable.setState(view.getDrawableState());
        wifiDrawable.setTintList(view.getImageTintList());
        applyWifiDrawableToView(view, wifiDrawable);
        if (debug) {
            logWifiPerf(eventId, "override.create",
                    "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                            + ",source=" + source
                            + ",level=" + level
                            + ",secondaryLevel=" + secondaryLevel
                            + ",showSecondary=" + showSecondaryBadge
                            + "," + describeWifiDrawableForPerf(wifiDrawable)
                            + "," + describeWifiViewForPerf(view));
        }
    }

    private static boolean interceptWifiImageAssignment(ImageView view, int resId,
                                                        Icon icon, Drawable drawable) {
        if (isSignalDrawableApplyGuardActive(view)
                || !"wifi_signal".equals(getSystemUiIdName(view))
                || !isWifiCodeDrawEnabled(ModuleConfig.load(view.getContext()))) {
            return false;
        }
        trackStatusBarIconView(view);
        trackWifiRefreshTarget(view);
        // Keep the system drawable out of the view; reuse the custom drawable when possible.
        applyWifiIconOverride(view, resId, icon, drawable, "beforeImageAssignment");
        return true;
    }

    private static void syncWifiIconLayout(ImageView view, ModuleConfig config) {
        if (view == null || !isWifiCodeDrawEnabled(config)) {
            return;
        }
        syncWifiIconLayout(view, config, shouldMergeDualWifiIntoPrimary(config),
                resolveWifiIconRenderer(view, config));
    }

    private static WifiIconRenderer resolveWifiIconRenderer(ImageView view, ModuleConfig config) {
        int styleId = WifiIconStyles.normalize(config.wifiIconStyle);
        Drawable current = view.getDrawable();
        if (current instanceof WifiIconDrawable) {
            WifiIconDrawable wifiDrawable = (WifiIconDrawable) current;
            int visualBandHeight = resolveWifiIconVisualBandHeight(view, config);
            int intrinsicHeight = Math.max(1, visualBandHeight);
            int intrinsicWidth = resolveWifiIconIntrinsicWidth(view, intrinsicHeight);
            // Reuse scratch objects only when reusing their owning drawable.
            if (wifiDrawable.matchesConfiguration(styleId,
                    intrinsicWidth, intrinsicHeight, visualBandHeight)) {
                WifiIconRenderer renderer = wifiDrawable.getRenderer();
                if (renderer.setAppearance(config.wifiBandCornerPercent,
                        config.wifiTipCornerPercent, config.wifiBandGapPercent)) {
                    wifiDrawable.invalidateSelf();
                }
                return renderer;
            }
        }
        WifiIconRenderer renderer = WifiIconStyles.createRenderer(styleId);
        renderer.setAppearance(config.wifiBandCornerPercent,
                config.wifiTipCornerPercent, config.wifiBandGapPercent);
        return renderer;
    }

    private static void syncWifiIconLayout(ImageView view, ModuleConfig config,
                                           boolean mergedDualWifi, WifiIconRenderer renderer) {
        if (view == null) {
            return;
        }
        boolean debug = isWifiPerfLoggingEnabled();
        long eventId = LAST_WIFI_PERF_EVENT_ID;
        long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
        if (!isWifiCodeDrawEnabled(config)) {
            if (debug) {
                logWifiPerf(eventId, "layout.skip",
                        "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                + ",reason=codeDrawDisabled,"
                                + describeWifiViewForPerf(view));
            }
            return;
        }
        resetStandaloneImageScale(view);
        resetSignalWrapperScaleIfNeeded(view);
        alignSignalIconVertically(view);
        syncWifiWrapperSize(view, config);
        boolean showSecondaryBadge = mergedDualWifi && WIFI_SLOT_PRIMARY.equals(resolveWifiSlot(view));
        int intrinsicHeight = resolveWifiIconIntrinsicHeight(view);
        int intrinsicWidth = resolveWifiIconIntrinsicWidth(view, intrinsicHeight);
        int targetHeight = resolveTargetWifiIconBoxHeight(view, config);
        int targetWidth = renderer.measureWidth(targetHeight, showSecondaryBadge);
        long layoutSignature = getWifiLayoutSignature(config, renderer.getStyleId(),
                intrinsicWidth, intrinsicHeight, targetWidth, targetHeight, showSecondaryBadge);
        Long previousSignature = WIFI_LAYOUT_SIGNATURES.get(view);
        if (previousSignature != null && previousSignature.longValue() == layoutSignature) {
            if (debug) {
                logWifiPerf(eventId, "layout.noop",
                        "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                                + ",target=" + targetWidth + "x" + targetHeight
                                + ",showSecondary=" + showSecondaryBadge
                                + "," + describeWifiViewForPerf(view));
            }
            return;
        }
        resizeWifiIconView(view, targetWidth, targetHeight);
        WIFI_LAYOUT_SIGNATURES.put(view, layoutSignature);
        if (debug) {
            logWifiPerf(eventId, "layout.apply",
                    "dur=" + formatDurationNs(SystemClock.elapsedRealtimeNanos() - startNs)
                            + ",target=" + targetWidth + "x" + targetHeight
                            + ",showSecondary=" + showSecondaryBadge
                            + "," + describeWifiViewForPerf(view));
        }
    }

    private static void resizeWifiIconView(ImageView view, int targetWidth, int targetHeight) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        boolean changed = false;
        if (lp.width != targetWidth) {
            lp.width = targetWidth;
            changed = true;
        }
        if (lp.height != targetHeight) {
            lp.height = targetHeight;
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(lp);
            view.requestLayout();
        }
    }

    private static void syncWifiWrapperSize(ImageView view, ModuleConfig config) {
        View wrapper = resolveSignalWrapperView(view);
        if (wrapper == null) {
            return;
        }
        ViewGroup.LayoutParams lp = wrapper.getLayoutParams();
        if (lp == null) {
            return;
        }
        boolean changed = false;
        // Keep the wifi wrapper driven by the square icon slot instead of the painted glyph width.
        if (lp.width != ViewGroup.LayoutParams.WRAP_CONTENT) {
            lp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            changed = true;
        }
        if (lp.height != ViewGroup.LayoutParams.WRAP_CONTENT) {
            lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            changed = true;
        }
        if (changed) {
            wrapper.setLayoutParams(lp);
            wrapper.requestLayout();
            wrapper.invalidate();
        }
    }

    private static int resolveTargetWifiIconBoxHeight(ImageView view, ModuleConfig config) {
        if (view == null) {
            return 1;
        }
        return IconMetrics.resolveSignalBoxHeight(
                view.getContext(),
                resolveStatusBarIconScale(config));
    }

    private static int resolveWifiIconIntrinsicHeight(ImageView view) {
        if (view == null) {
            return 1;
        }
        ModuleConfig config = ModuleConfig.load(view.getContext());
        return Math.max(1, resolveWifiIconVisualBandHeight(view, config));
    }

    private static int resolveWifiIconIntrinsicWidth(ImageView view, int intrinsicHeight) {
        return Math.max(1, intrinsicHeight);
    }

    private static int resolveWifiIconVisualBandHeight(ImageView view, ModuleConfig config) {
        return IconMetrics.resolveSharedVisualBandHeight(
                view == null ? null : view.getContext(),
                resolveStatusBarIconScale(config));
    }

    private static long getWifiLayoutSignature(ModuleConfig config, int styleId,
                                               int intrinsicWidth, int intrinsicHeight,
                                               int targetWidth, int targetHeight,
                                               boolean showSecondaryBadge) {
        long signature = 17L;
        signature = signature * 31L + styleId;
        signature = signature * 31L + SettingsStore.normalizeScalePercent(config == null
                ? SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT
                : config.statusBarIconScalePercent);
        signature = signature * 31L + intrinsicWidth;
        signature = signature * 31L + intrinsicHeight;
        signature = signature * 31L + targetWidth;
        signature = signature * 31L + targetHeight;
        signature = signature * 31L + (showSecondaryBadge ? 1L : 0L);
        return signature;
    }

    private static int resolveWifiLevel(ImageView view, int resId, Icon icon, Drawable drawable) {
        int trackedLevel = resolveTrackedWifiLevel(view);
        if (trackedLevel >= 0) {
            return trackedLevel;
        }
        int level = resolveWifiLevelFromResource(view == null ? null : view.getContext(), resId);
        if (level >= 0) {
            return level;
        }
        level = resolveWifiLevelFromResource(view == null ? null : view.getContext(),
                resolveIconResourceId(icon));
        if (level >= 0) {
            return level;
        }
        level = resolveWifiLevelFromDrawable(drawable);
        if (level >= 0) {
            return level;
        }
        return LAST_WIFI_LEVEL >= 0 ? LAST_WIFI_LEVEL : 0;
    }

    private static int resolveTrackedWifiLevel(ImageView view) {
        if (view == null) {
            return -1;
        }
        String slot = resolveWifiSlot(view);
        if (WIFI_SLOT_VICE.equals(slot)) {
            return sanitizeWifiLevel(LAST_VICE_WIFI_LEVEL);
        }
        return sanitizeWifiLevel(LAST_WIFI_LEVEL);
    }

    private static boolean shouldMergeDualWifiIntoPrimary(ModuleConfig config) {
        return isWifiCodeDrawEnabled(config)
                // The merged badge belongs to the primary slot, so slot hiding alone cannot hide it.
                && !config.hiddenStatusBarSlots.contains(WIFI_SLOT_VICE)
                && LAST_WIFI_ENABLED
                && LAST_WIFI_CONNECTED
                && LAST_VICE_WIFI_ENABLED
                && LAST_VICE_WIFI_CONNECTED;
    }

    private static int resolveMergedViceWifiLevel() {
        int level = sanitizeWifiLevel(LAST_VICE_WIFI_LEVEL);
        return level >= 0 ? level : 0;
    }

    private static int sanitizeWifiLevel(int level) {
        if (level < 0) {
            return -1;
        }
        return Math.min(level, 4);
    }

    private static String resolveWifiSlot(View view) {
        View slotOwner = findWifiSlotOwnerView(view);
        if (slotOwner == null) {
            return WIFI_SLOT_PRIMARY;
        }
        String slot = safeToString(ReflectUtils.getField(slotOwner, "mSlot"));
        if (WIFI_SLOT_PRIMARY.equals(slot) || WIFI_SLOT_VICE.equals(slot)) {
            return slot;
        }
        slot = safeToString(ReflectUtils.invokeNoArg(slotOwner, "getSlot"));
        if (WIFI_SLOT_PRIMARY.equals(slot) || WIFI_SLOT_VICE.equals(slot)) {
            return slot;
        }
        return WIFI_SLOT_PRIMARY;
    }

    private static View findWifiSlotOwnerView(View view) {
        View current = view;
        while (current != null) {
            String slot = safeToString(ReflectUtils.getField(current, "mSlot"));
            if (WIFI_SLOT_PRIMARY.equals(slot) || WIFI_SLOT_VICE.equals(slot)) {
                return current;
            }
            slot = safeToString(ReflectUtils.invokeNoArg(current, "getSlot"));
            if (WIFI_SLOT_PRIMARY.equals(slot) || WIFI_SLOT_VICE.equals(slot)) {
                return current;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return null;
    }

    private static int resolveWifiLevelFromDrawable(Drawable drawable) {
        if (drawable == null) {
            return -1;
        }
        int level = resolveWifiLevelFromLevelBits(drawable.getLevel());
        if (level >= 0) {
            return level;
        }
        return resolveWifiLevelFromResourceName(resolveResourceNameFromDrawable(drawable));
    }

    private static int resolveWifiLevelFromLevelBits(int rawLevel) {
        if (rawLevel < 0) {
            return -1;
        }
        int normalized = rawLevel & 0xff;
        if (normalized >= 0 && normalized <= 4) {
            return normalized;
        }
        return -1;
    }

    private static int resolveWifiLevelFromResource(Context context, int resId) {
        if (resId == 0) {
            return -1;
        }
        return resolveWifiLevelFromResourceName(resolveResourceName(context, resId));
    }

    private static String resolveResourceNameFromDrawable(Drawable drawable) {
        if (drawable == null) {
            return "";
        }
        Object state = ReflectUtils.getField(drawable, "mState");
        int resId = ReflectUtils.getIntField(state, "mResId", 0);
        Context context = ModuleConfig.getSystemUiContext();
        return resolveResourceName(context, resId);
    }

    private static int resolveWifiLevelFromResourceName(String resourceName) {
        if (TextUtils.isEmpty(resourceName)) {
            return -1;
        }
        String name = resourceName;
        int slash = name.lastIndexOf('/');
        if (slash >= 0 && slash < name.length() - 1) {
            name = name.substring(slash + 1);
        }
        if (name.contains("signal_null")
                || name.contains("signal_6")
                || name.endsWith("signal_0")
                || name.endsWith("_0")) {
            return 0;
        }
        if (name.contains("signal_1")) {
            return 1;
        }
        if (name.contains("signal_2")) {
            return 2;
        }
        if (name.contains("signal_3")) {
            return 3;
        }
        if (name.contains("signal_4")) {
            return 4;
        }
        return -1;
    }

    private static void onWifiControllerStateChanged(Object controller, long eventId,
                                                     long notifyEndNs) {
        if (controller == null) {
            return;
        }
        Object currentState = ReflectUtils.getField(controller, "mCurrentState");
        if (currentState == null) {
            return;
        }
        boolean changed = false;
        StringBuilder changedFields = eventId > 0L ? new StringBuilder() : null;
        int wifiLevel = sanitizeWifiLevel(ReflectUtils.getIntField(currentState, "level", -1));
        if (LAST_WIFI_LEVEL != wifiLevel) {
            appendWifiPerfChange(changedFields, "level", LAST_WIFI_LEVEL, wifiLevel);
            LAST_WIFI_LEVEL = wifiLevel;
            changed = true;
        }
        int viceLevel = sanitizeWifiLevel(ReflectUtils.getIntField(currentState, "viceLevel", -1));
        if (LAST_VICE_WIFI_LEVEL != viceLevel) {
            appendWifiPerfChange(changedFields, "viceLevel", LAST_VICE_WIFI_LEVEL, viceLevel);
            LAST_VICE_WIFI_LEVEL = viceLevel;
            changed = true;
        }
        boolean wifiConnected = ReflectUtils.getBooleanField(currentState, "connected", LAST_WIFI_CONNECTED);
        if (LAST_WIFI_CONNECTED != wifiConnected) {
            appendWifiPerfChange(changedFields, "connected", LAST_WIFI_CONNECTED, wifiConnected);
            LAST_WIFI_CONNECTED = wifiConnected;
            changed = true;
        }
        boolean viceWifiConnected = ReflectUtils.getBooleanField(currentState, "viceConnected", LAST_VICE_WIFI_CONNECTED);
        if (LAST_VICE_WIFI_CONNECTED != viceWifiConnected) {
            appendWifiPerfChange(changedFields, "viceConnected", LAST_VICE_WIFI_CONNECTED, viceWifiConnected);
            LAST_VICE_WIFI_CONNECTED = viceWifiConnected;
            changed = true;
        }
        boolean wifiEnabled = ReflectUtils.getBooleanField(currentState, "enabled", LAST_WIFI_ENABLED);
        if (LAST_WIFI_ENABLED != wifiEnabled) {
            appendWifiPerfChange(changedFields, "enabled", LAST_WIFI_ENABLED, wifiEnabled);
            LAST_WIFI_ENABLED = wifiEnabled;
            changed = true;
        }
        boolean viceWifiEnabled = ReflectUtils.getBooleanField(currentState, "viceEnabled", LAST_VICE_WIFI_ENABLED);
        if (LAST_VICE_WIFI_ENABLED != viceWifiEnabled) {
            appendWifiPerfChange(changedFields, "viceEnabled", LAST_VICE_WIFI_ENABLED, viceWifiEnabled);
            LAST_VICE_WIFI_ENABLED = viceWifiEnabled;
            changed = true;
        }
        if (eventId > 0L) {
            LAST_WIFI_PERF_EVENT_ID = eventId;
            LAST_WIFI_PERF_NOTIFY_END_NS = notifyEndNs;
            logWifiPerf(eventId, changed ? "controller.state.changed" : "controller.state.unchanged",
                    "changes=" + (changedFields == null || changedFields.length() == 0
                            ? "none" : changedFields.toString())
                            + ",state={" + describeWifiControllerStateForPerf(currentState) + "}");
        }
        if (changed) {
            scheduleTrackedWifiIconRefresh(eventId);
        }
    }

    private static void scheduleTrackedWifiIconRefresh(long eventId) {
        Handler handler = MAIN_HANDLER;
        long enqueueNs = eventId > 0L ? SystemClock.elapsedRealtimeNanos() : 0L;
        if (eventId > 0L) {
            LAST_WIFI_PERF_EVENT_ID = eventId;
            LAST_WIFI_PERF_REFRESH_POST_NS = enqueueNs;
        }
        if (handler == null) {
            if (eventId > 0L) {
                logWifiPerf(eventId, "refresh.dispatch.inline", "reason=noMainHandler");
            }
            refreshTrackedWifiIconViewsNow();
            return;
        }
        handler.removeCallbacks(WIFI_ICON_REFRESH_RUNNABLE);
        handler.post(WIFI_ICON_REFRESH_RUNNABLE);
        if (eventId > 0L) {
            logWifiPerf(eventId, "refresh.post",
                    "trackedSignalViews=" + TRACKED_WIFI_SIGNAL_VIEWS.size()
                            + ",trackedActivityRoots=" + TRACKED_WIFI_ACTIVITY_ROOTS.size());
        }
    }

    private static void refreshTrackedWifiIconViewsNow() {
        boolean debug = isWifiPerfLoggingEnabled();
        long eventId = LAST_WIFI_PERF_EVENT_ID;
        long startNs = debug ? SystemClock.elapsedRealtimeNanos() : 0L;
        seedTrackedWifiTargetsFromTrackedViewsIfNeeded();
        ArrayList<View> activityRoots = new ArrayList<>(TRACKED_WIFI_ACTIVITY_ROOTS.keySet());
        int hiddenActivityRoots = 0;
        for (View root : activityRoots) {
            ModuleConfig config = ModuleConfig.load(root == null ? null : root.getContext());
            boolean hideIndicators = config != null && config.enabled && isWifiCodeDrawEnabled(config);
            syncWifiActivityIndicatorsVisibility(root, hideIndicators);
            if (hideIndicators) {
                hiddenActivityRoots += 1;
            }
        }
        ArrayList<ImageView> signalViews = new ArrayList<>(TRACKED_WIFI_SIGNAL_VIEWS.keySet());
        int codeDrawViews = 0;
        int scaledViews = 0;
        for (ImageView imageView : signalViews) {
            ModuleConfig config = ModuleConfig.load(imageView == null ? null : imageView.getContext());
            if (isWifiCodeDrawEnabled(config)) {
                codeDrawViews += 1;
                applyWifiIconOverride(imageView, 0, null, imageView.getDrawable(), "trackedRefresh");
            } else {
                scaledViews += 1;
                applyStatusBarScaleIfNeeded(imageView);
            }
        }
        if (debug) {
            long nowNs = SystemClock.elapsedRealtimeNanos();
            String queueDelay = LAST_WIFI_PERF_REFRESH_POST_NS > 0L
                    ? formatDurationNs(nowNs - LAST_WIFI_PERF_REFRESH_POST_NS)
                    : "n/a";
            String sinceNotify = LAST_WIFI_PERF_NOTIFY_END_NS > 0L
                    ? formatDurationNs(nowNs - LAST_WIFI_PERF_NOTIFY_END_NS)
                    : "n/a";
            logWifiPerf(eventId, "refresh.run",
                    "dur=" + formatDurationNs(nowNs - startNs)
                            + ",queueDelay=" + queueDelay
                            + ",sinceNotify=" + sinceNotify
                            + ",activityRoots=" + activityRoots.size()
                            + ",hiddenActivityRoots=" + hiddenActivityRoots
                            + ",signalViews=" + signalViews.size()
                            + ",codeDrawViews=" + codeDrawViews
                            + ",scaledViews=" + scaledViews);
        }
    }

    private static void seedTrackedWifiTargetsFromTrackedViewsIfNeeded() {
        if (!TRACKED_WIFI_SIGNAL_VIEWS.isEmpty() || !TRACKED_WIFI_ACTIVITY_ROOTS.isEmpty()) {
            return;
        }
        ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
        for (View view : views) {
            trackWifiRefreshTarget(view);
        }
    }

    private static void alignSignalIconVertically(ImageView view) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        if (!(layoutParams instanceof FrameLayout.LayoutParams)) {
            return;
        }
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) layoutParams;
        int targetGravity = Gravity.START | Gravity.CENTER_VERTICAL;
        if (lp.gravity == targetGravity) {
            return;
        }
        lp.gravity = targetGravity;
        view.setLayoutParams(lp);
    }

    private static void setMobileTypeVisibility(View view, boolean visible) {
        if (view == null) {
            return;
        }
        int targetVisibility = visible ? View.VISIBLE : View.GONE;
        if (view.getVisibility() == targetVisibility) {
            return;
        }
        view.setVisibility(targetVisibility);
        LAST_MOBILE_TYPE_VIEW_VISIBILITY = view.getVisibility();
        ViewParent parent = view.getParent();
        if (parent instanceof View) {
            ((View) parent).requestLayout();
        }
        view.requestLayout();
    }

    private static void syncMobileActivityIndicatorsVisibility(View anchorView, boolean hide) {
        if (anchorView == null) {
            return;
        }
        View searchRoot = findMobileSignalGroup(anchorView);
        if (searchRoot == null) {
            searchRoot = anchorView;
        }
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "mobile_in"), hide);
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "mobile_out"), hide);
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "mobile_inout"), hide);
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "inout_container"), hide);
    }

    private static void syncWifiActivityIndicatorsVisibility(View anchorView, boolean hide) {
        if (anchorView == null) {
            return;
        }
        View searchRoot = findWifiActivityRoot(anchorView);
        if (searchRoot == null) {
            searchRoot = anchorView;
        }
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "wifi_in"), hide);
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "wifi_out"), hide);
        syncSingleMobileActivityIndicatorVisibility(
                findSystemUiChild(searchRoot, "inout_container"), hide);
    }

    private static View findWifiActivityRoot(View view) {
        View current = view;
        while (current != null) {
            String idName = getSystemUiIdName(current);
            if ("wifi_group".equals(idName) || "wifi_combo".equals(idName)) {
                return current;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return null;
    }

    private static void syncSingleMobileActivityIndicatorVisibility(View view, boolean hide) {
        if (view == null) {
            return;
        }
        boolean changed = false;
        if (hide) {
            if (!Boolean.TRUE.equals(SIGNAL_ACTIVITY_HIDDEN_BY_MODULE.get(view))) {
                ORIGINAL_SIGNAL_ACTIVITY_VISIBILITIES.put(view, view.getVisibility());
                SIGNAL_ACTIVITY_HIDDEN_BY_MODULE.put(view, Boolean.TRUE);
            }
            if (view.getVisibility() != View.GONE) {
                view.setVisibility(View.GONE);
                changed = true;
            }
        } else {
            if (!Boolean.TRUE.equals(SIGNAL_ACTIVITY_HIDDEN_BY_MODULE.get(view))) {
                return;
            }
            SIGNAL_ACTIVITY_HIDDEN_BY_MODULE.remove(view);
            Integer originalVisibility = ORIGINAL_SIGNAL_ACTIVITY_VISIBILITIES.get(view);
            int targetVisibility = originalVisibility == null ? View.VISIBLE : originalVisibility;
            if (view.getVisibility() != targetVisibility) {
                view.setVisibility(targetVisibility);
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        ViewParent parent = view.getParent();
        if (parent instanceof View) {
            ((View) parent).requestLayout();
        }
        view.requestLayout();
    }

    private static void updateSignalSlotVisibility(View mobileGroup, int simCount) {
        ArrayList<View> groups = collectSiblingMobileSignalGroups(mobileGroup);
        if (groups.isEmpty()) {
            return;
        }
        View primaryGroup = findPrimaryMobileSignalGroup(mobileGroup, groups, simCount);
        for (int i = 0; i < groups.size(); i++) {
            View group = groups.get(i);
            boolean shouldShow = group == primaryGroup;
            updateSignalSlotFootprint(group, shouldShow);
            int visibility = shouldShow ? View.VISIBLE : View.GONE;
            if (group.getVisibility() != visibility) {
                group.setVisibility(visibility);
            }
        }
    }

    private static View findPrimaryMobileSignalGroup(View mobileGroup,
                                                     ArrayList<View> groups,
                                                     int simCount) {
        if (groups == null || groups.isEmpty() || simCount <= 0) {
            return null;
        }
        Context context = mobileGroup == null ? null : mobileGroup.getContext();
        ModuleConfig config = ModuleConfig.load(
                context == null ? ModuleConfig.getSystemUiContext() : context);
        if (isTelephonyDebugEnabled(config)) {
            return groups.get(0);
        }
        View firstValidGroup = null;
        View firstActiveGroup = null;
        View slotOneGroup = null;
        for (int i = 0; i < groups.size(); i++) {
            View group = groups.get(i);
            int subId = resolveSubIdFromCarrierCallbackOwner(group);
            if (!SubscriptionManager.isValidSubscriptionId(subId)) {
                continue;
            }
            if (firstValidGroup == null) {
                firstValidGroup = group;
            }
            int slotIndex = resolveSignalSubSlotIndex(context, subId);
            if (slotIndex >= 0 && firstActiveGroup == null) {
                firstActiveGroup = group;
            }
            if (slotIndex == 0) {
                slotOneGroup = group;
                break;
            }
        }
        if (simCount >= 2 && slotOneGroup != null) {
            return slotOneGroup;
        }
        if (firstActiveGroup != null) {
            return firstActiveGroup;
        }
        if (firstValidGroup != null) {
            return firstValidGroup;
        }
        return groups.get(0);
    }

    private static void refreshLinkedSignalViews(View anchorView) {
        if (anchorView == null) {
            return;
        }
        View root = anchorView.getRootView();
        ModuleConfig config = ModuleConfig.load(anchorView.getContext());
        boolean useRootOnlyRefresh = isTelephonyDebugEnabled(config);
        View anchorGroup = null;
        ArrayList<View> linkedGroups = null;
        int anchorSubId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        if (!useRootOnlyRefresh) {
            anchorGroup = findMobileSignalGroup(anchorView);
            linkedGroups = collectSiblingMobileSignalGroups(anchorGroup);
            anchorSubId = resolveSubIdFromSignalViewOwner(anchorView);
        }
        ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
        for (View trackedView : views) {
            if (!(trackedView instanceof ImageView)) {
                continue;
            }
            if (!"mobile_signal".equals(getSystemUiIdName(trackedView))) {
                continue;
            }
            if (root != null && trackedView.getRootView() != root) {
                continue;
            }
            if (!useRootOnlyRefresh) {
                View trackedGroup = findMobileSignalGroup(trackedView);
                boolean sameLinkedGroup = linkedGroups != null
                        && !linkedGroups.isEmpty()
                        && linkedGroups.contains(trackedGroup);
                boolean sameSubId = SubscriptionManager.isValidSubscriptionId(anchorSubId)
                        && resolveSignalViewSubId(trackedView) == anchorSubId;
                if (!sameLinkedGroup && !sameSubId) {
                    continue;
                }
            }
            applySignalIconOverride((ImageView) trackedView);
        }
    }

    private static boolean isPrimarySignalView(ImageView view, View mobileGroup) {
        ArrayList<View> groups = collectSiblingMobileSignalGroups(mobileGroup);
        if (groups.isEmpty()) {
            return true;
        }
        int simCount = resolveActiveSubscriptionCount(view == null ? null : view.getContext());
        View primaryGroup = findPrimaryMobileSignalGroup(mobileGroup, groups, simCount);
        if (primaryGroup == null) {
            return false;
        }
        View primarySignalView = findSystemUiChild(primaryGroup, "mobile_signal");
        return primarySignalView == view;
    }

    private static ArrayList<View> collectSiblingMobileSignalGroups(View mobileGroup) {
        ArrayList<View> groups = new ArrayList<>();
        if (mobileGroup == null) {
            return groups;
        }
        ViewGroup parent = asViewGroup(mobileGroup.getParent());
        if (parent == null) {
            groups.add(mobileGroup);
            return groups;
        }
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (isMobileSignalSlotView(child)) {
                groups.add(child);
            }
        }
        if (groups.isEmpty()) {
            groups.add(mobileGroup);
        }
        return groups;
    }

    private static View findMobileSignalGroup(View view) {
        View comboAncestor = findAncestorByIdName(view, "mobile_combo");
        if (comboAncestor != null) {
            return comboAncestor;
        }
        View current = view;
        while (current != null) {
            if (isMobileSignalSlotView(current)) {
                return current;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return null;
    }

    private static boolean isMobileSignalSlotView(View view) {
        if (view == null) {
            return false;
        }
        String idName = getSystemUiIdName(view);
        if ("mobile_combo".equals(idName)) {
            return true;
        }
        return isMobileSignalGroupView(view);
    }

    private static boolean isMobileSignalGroupView(View view) {
        if (view == null) {
            return false;
        }
        String name = view.getClass().getName();
        return "com.flyme.systemui.statusbar.net.mobile.ui.view.FlymeModernStatusBarMobileView".equals(name)
                || "com.android.systemui.statusbar.pipeline.mobile.ui.view.ModernStatusBarMobileView".equals(name)
                || "com.android.systemui.statusbar.pipeline.mobile.ui.view.ModernShadeCarrierGroupMobileView".equals(name);
    }

    private static ViewGroup asViewGroup(ViewParent parent) {
        return parent instanceof ViewGroup ? (ViewGroup) parent : null;
    }

    private static void updateSignalSlotFootprint(View group, boolean shouldShow) {
        if (group == null) {
            return;
        }
        ViewGroup.LayoutParams lp = group.getLayoutParams();
        if (lp == null) {
            return;
        }
        rememberOriginalSignalSlotLayout(group, lp);
        int[] originalSize = ORIGINAL_SIZES.get(group);
        int[] originalMargins = ORIGINAL_MARGINS.get(group);
        boolean changed = false;
        if (shouldShow) {
            if (originalSize != null) {
                if (lp.width != originalSize[0]) {
                    lp.width = originalSize[0];
                    changed = true;
                }
                if (lp.height != originalSize[1]) {
                    lp.height = originalSize[1];
                    changed = true;
                }
            }
            if (lp instanceof ViewGroup.MarginLayoutParams && originalMargins != null) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                if (mlp.leftMargin != originalMargins[0]
                        || mlp.topMargin != originalMargins[1]
                        || mlp.rightMargin != originalMargins[2]
                        || mlp.bottomMargin != originalMargins[3]) {
                    mlp.setMargins(originalMargins[0], originalMargins[1],
                            originalMargins[2], originalMargins[3]);
                    changed = true;
                }
            }
        } else {
            if (lp.width != 0) {
                lp.width = 0;
                changed = true;
            }
            if (lp.height != 0) {
                lp.height = 0;
                changed = true;
            }
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                if (mlp.leftMargin != 0 || mlp.topMargin != 0
                        || mlp.rightMargin != 0 || mlp.bottomMargin != 0) {
                    mlp.setMargins(0, 0, 0, 0);
                    changed = true;
                }
            }
        }
        if (changed) {
            group.setLayoutParams(lp);
            ViewParent parent = group.getParent();
            if (parent instanceof View) {
                ((View) parent).requestLayout();
            }
            group.requestLayout();
        }
    }

    private static void rememberOriginalSignalSlotLayout(View group, ViewGroup.LayoutParams lp) {
        if (group == null || lp == null) {
            return;
        }
        if (!ORIGINAL_SIZES.containsKey(group)) {
            ORIGINAL_SIZES.put(group, new int[]{lp.width, lp.height});
        }
        if (lp instanceof ViewGroup.MarginLayoutParams && !ORIGINAL_MARGINS.containsKey(group)) {
            ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
            ORIGINAL_MARGINS.put(group, new int[]{
                    mlp.leftMargin,
                    mlp.topMargin,
                    mlp.rightMargin,
                    mlp.bottomMargin
            });
        }
    }

    private static void resizeSignalIconView(ImageView view, int mobileTypeBadge,
                                             String mobileTypeBadgeText) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        int targetHeight = resolveTargetSignalIconBoxSize(view);
        int targetWidth = SignalPreviewPainter.resolveIntrinsicWidth(
                targetHeight, mobileTypeBadge, mobileTypeBadgeText);
        boolean changed = false;
        if (lp.width != targetWidth) {
            lp.width = targetWidth;
            changed = true;
        }
        if (lp.height != targetHeight) {
            lp.height = targetHeight;
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(lp);
            view.requestLayout();
        }
    }

    private static void rememberOriginalLayout(View view, ViewGroup.LayoutParams lp) {
        if (view == null || lp == null || ORIGINAL_SIZES.containsKey(view)) {
            return;
        }
        ORIGINAL_SIZES.put(view, new int[]{lp.width, lp.height});
    }

    private static void rememberOriginalMargins(View view, ViewGroup.MarginLayoutParams lp) {
        if (view == null || lp == null || ORIGINAL_MARGINS.containsKey(view)) {
            return;
        }
        ORIGINAL_MARGINS.put(view, new int[]{lp.leftMargin, lp.topMargin, lp.rightMargin, lp.bottomMargin});
    }

    private static void rememberOriginalPadding(View view) {
        if (view == null || ORIGINAL_PADDINGS.containsKey(view)) {
            return;
        }
        ORIGINAL_PADDINGS.put(view, new int[]{
                view.getPaddingLeft(),
                view.getPaddingTop(),
                view.getPaddingRight(),
                view.getPaddingBottom()
        });
    }

    private static void rememberOriginalNotificationIconPadding(View view) {
        if (view == null || ORIGINAL_PADDINGS.containsKey(view)) {
            return;
        }
        ORIGINAL_PADDINGS.put(view, readViewPaddingDirect(view));
    }

    private static int[] readViewPaddingDirect(View view) {
        if (view == null) {
            return new int[]{0, 0, 0, 0};
        }
        return new int[]{
                ReflectUtils.getIntField(view, "mPaddingLeft", 0),
                ReflectUtils.getIntField(view, "mPaddingTop", 0),
                ReflectUtils.getIntField(view, "mPaddingRight", 0),
                ReflectUtils.getIntField(view, "mPaddingBottom", 0)
        };
    }

    private static float resolveTextPivotX(TextView view, int width) {
        if (view == null || width <= 0) {
            return 0f;
        }
        int gravity = Gravity.getAbsoluteGravity(view.getGravity(), view.getLayoutDirection())
                & Gravity.HORIZONTAL_GRAVITY_MASK;
        if (gravity == Gravity.RIGHT) {
            return width;
        }
        if (gravity == Gravity.CENTER_HORIZONTAL) {
            return width / 2f;
        }
        return 0f;
    }

    private static boolean isPrivacyChipView(View view) {
        if (view == null) {
            return false;
        }
        String className = view.getClass().getName();
        return "com.android.systemui.privacy.OngoingPrivacyChip".equals(className)
                || "com.flyme.systemui.privacy.FlymeOngoingPrivacyChip".equals(className);
    }

    private static boolean isNotificationIconView(View view) {
        if (view == null) {
            return false;
        }
        if (isNotificationBackedStatusBarIconView(view)) {
            return true;
        }
        return findAncestorByIdName(view, "notificationIcons") != null;
    }

    private static boolean isNotificationBackedStatusBarIconView(View view) {
        if (view == null) {
            return false;
        }
        if (!"com.android.systemui.statusbar.StatusBarIconView".equals(view.getClass().getName())) {
            return false;
        }
        return ReflectUtils.invokeNoArg(view, "getNotification") != null;
    }

    private static boolean isStatusBarIconCandidate(View view) {
        if (view == null) {
            return false;
        }
        String className = view.getClass().getName();
        if ("com.android.systemui.statusbar.StatusBarIconView".equals(className)
                || "com.android.systemui.statusbar.pipeline.shared.ui.view.SingleBindableStatusBarIconView".equals(className)
                || isPrivacyChipView(view)) {
            return true;
        }
        String idName = getSystemUiIdName(view);
        return "wifi_signal".equals(idName)
                || "wifi_in".equals(idName)
                || "wifi_out".equals(idName)
                || "inout_container".equals(idName)
                || "mobile_signal".equals(idName)
                || "mobile_type".equals(idName)
                || "mobile_in".equals(idName)
                || "mobile_out".equals(idName)
                || "mobile_inout".equals(idName)
                || "mobile_type_container".equals(idName)
                || "mobile_roaming".equals(idName)
                || "mobile_roaming_space".equals(idName)
                || "mobile_group".equals(idName)
                || "wifi_group".equals(idName)
                || "battery".equals(idName)
                || "notificationIcons".equals(idName)
                || "statusIcons".equals(idName)
                || "privacy_chip".equals(idName)
                || "icons_container".equals(idName);
    }

    private static boolean isStandaloneStatusBarImageView(View view) {
        if (!(view instanceof ImageView)) {
            return false;
        }
        String idName = getSystemUiIdName(view);
        return "wifi_signal".equals(idName)
                || "wifi_in".equals(idName)
                || "wifi_out".equals(idName)
                || "mobile_type".equals(idName)
                || "mobile_in".equals(idName)
                || "mobile_out".equals(idName)
                || "mobile_inout".equals(idName)
                || "mobile_roaming".equals(idName);
    }

    private static boolean isStatusBarContainerView(View view) {
        if (view == null) {
            return false;
        }
        String idName = getSystemUiIdName(view);
        return "wifi_group".equals(idName)
                || "inout_container".equals(idName)
                || "mobile_group".equals(idName)
                || "mobile_type_container".equals(idName)
                || "mobile_roaming_space".equals(idName);
    }

    private static boolean isMobileSignalRelatedId(String idName) {
        return "mobile_signal".equals(idName)
                || "mobile_type".equals(idName)
                || "mobile_in".equals(idName)
                || "mobile_out".equals(idName)
                || "mobile_inout".equals(idName)
                || "mobile_type_container".equals(idName)
                || "mobile_roaming".equals(idName)
                || "mobile_roaming_space".equals(idName)
                || "mobile_group".equals(idName)
                || "inout_container".equals(idName);
    }

    private static int scaleSize(int original, float scale) {
        if (original == 0) {
            return 0;
        }
        if (original < 0) {
            return original;
        }
        return Math.max(1, Math.round(original * scale));
    }

    private static int scaleInsetSize(int original, float scale) {
        if (original == 0) {
            return 0;
        }
        return Math.round(original * scale);
    }

    private static int scaleLayoutSize(int original, float scale) {
        if (original == ViewGroup.LayoutParams.WRAP_CONTENT || original == ViewGroup.LayoutParams.MATCH_PARENT) {
            return Integer.MIN_VALUE;
        }
        return scaleSize(original, scale);
    }

    private static int resolveTargetSignalIconBoxSize(ImageView view) {
        if (LAST_BATTERY_RENDER_HEIGHT > 0) {
            return LAST_BATTERY_RENDER_HEIGHT;
        }
        ModuleConfig config = ModuleConfig.load(view.getContext());
        return IconMetrics.resolveSignalBoxHeight(
                view == null ? null : view.getContext(),
                resolveStatusBarIconScale(config));
    }

    private static void applyStatusBarIconViewScale(View view, ModuleConfig config) {
        if (!(view instanceof ImageView)) {
            return;
        }
        ImageView imageView = (ImageView) view;
        float scale = resolveStatusBarIconScale(config);
        ViewGroup.LayoutParams lp = imageView.getLayoutParams();
        if (lp != null) {
            rememberOriginalLayout(imageView, lp);
            int[] original = ORIGINAL_SIZES.get(imageView);
            if (original != null) {
                boolean changed = false;
                int width = scaleLayoutSize(original[0], scale);
                int height = scaleLayoutSize(original[1], scale);
                if (width != Integer.MIN_VALUE && lp.width != width) {
                    lp.width = width;
                    changed = true;
                }
                if (height != Integer.MIN_VALUE && lp.height != height) {
                    lp.height = height;
                    changed = true;
                }
                if (changed) {
                    imageView.setLayoutParams(lp);
                }
            }
        }
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setAdjustViewBounds(true);
        imageView.requestLayout();
        imageView.invalidate();
    }

    private static void applyBindableStatusBarIconScale(View view, ModuleConfig config) {
        if (!(view instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) view;
        applyScaleToLayoutParams(group, resolveStatusBarIconScale(config));
        View iconView = findSystemUiChild(group, "icon_view");
        if (iconView != null) {
            applyScaleToLayoutParams(iconView, resolveStatusBarIconScale(config));
            if (iconView instanceof ImageView) {
                ((ImageView) iconView).setScaleType(ImageView.ScaleType.FIT_CENTER);
                ((ImageView) iconView).setAdjustViewBounds(true);
            }
        }
    }

    private static void applyStandaloneStatusBarImageScale(View view, ModuleConfig config) {
        if (!(view instanceof ImageView)) {
            return;
        }
        ImageView imageView = (ImageView) view;
        float scale = resolveStatusBarIconScale(config);
        String idName = getSystemUiIdName(imageView);
        if ("wifi_signal".equals(idName)) {
            applyScaleToLayoutParams(imageView, 1f);
            applySignalWrapperScaleIfNeeded(imageView, scale);
            setImageViewRuntimeScale(imageView, scale);
        } else if ("mobile_signal".equals(idName)) {
            applyMeasuredMobileSignalScale(imageView, scale);
            resetStandaloneImageScale(imageView);
        } else {
            applyScaleToLayoutParams(imageView, scale);
            resetStandaloneImageScale(imageView);
        }
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imageView.setAdjustViewBounds(true);
        imageView.requestLayout();
        imageView.invalidate();
    }

    private static void applySignalWrapperScaleIfNeeded(ImageView imageView, float scale) {
        if (imageView == null) {
            return;
        }
        View wrapper = resolveSignalWrapperView(imageView);
        if (wrapper == null) {
            return;
        }
        applyRuntimeSizedViewScale(wrapper, scale);
    }

    private static void resetSignalWrapperScaleIfNeeded(ImageView imageView) {
        if (imageView == null) {
            return;
        }
        View wrapper = resolveSignalWrapperView(imageView);
        if (wrapper == null) {
            return;
        }
        restoreRuntimeSizedViewScale(wrapper);
    }

    private static View resolveSignalWrapperView(ImageView imageView) {
        if (imageView == null) {
            return null;
        }
        String idName = getSystemUiIdName(imageView);
        ViewParent parent = imageView.getParent();
        if (!(parent instanceof View)) {
            return null;
        }
        View wrapper = (View) parent;
        if ("wifi_signal".equals(idName)) {
            return "wifi_combo".equals(getSystemUiIdName(wrapper)) ? wrapper : null;
        }
        if ("mobile_signal".equals(idName)) {
            return wrapper;
        }
        return null;
    }

    private static void applyMeasuredMobileSignalScale(ImageView imageView, float scale) {
        if (imageView == null) {
            return;
        }
        ViewGroup.LayoutParams lp = imageView.getLayoutParams();
        if (lp == null) {
            return;
        }
        int baseHeight = resolveMobileSignalBaseHeight(imageView);
        if (baseHeight <= 0) {
            return;
        }
        float aspectRatio = resolveMobileSignalAspectRatio(imageView);
        int targetHeight = scaleSize(baseHeight, scale);
        int targetWidth = Math.max(1, Math.round(targetHeight * aspectRatio));
        boolean changed = false;
        if (lp.width != targetWidth) {
            lp.width = targetWidth;
            changed = true;
        }
        if (lp.height != targetHeight) {
            lp.height = targetHeight;
            changed = true;
        }
        if (changed) {
            imageView.setLayoutParams(lp);
        }
        View wrapper = resolveSignalWrapperView(imageView);
        if (wrapper != null) {
            applyMeasuredMobileSignalWrapperScale(wrapper, targetWidth, targetHeight);
        }
        imageView.requestLayout();
        imageView.invalidate();
    }

    private static void applyMeasuredMobileSignalWrapperScale(View wrapper, int targetWidth, int targetHeight) {
        if (wrapper == null) {
            return;
        }
        ViewGroup.LayoutParams lp = wrapper.getLayoutParams();
        if (lp == null) {
            return;
        }
        boolean changed = false;
        if (lp.width > 0 && lp.width != targetWidth) {
            lp.width = targetWidth;
            changed = true;
        }
        if (lp.height > 0 && lp.height != targetHeight) {
            lp.height = targetHeight;
            changed = true;
        }
        if (changed) {
            wrapper.setLayoutParams(lp);
        }
        wrapper.requestLayout();
        wrapper.invalidate();
    }

    private static int resolveMobileSignalBaseHeight(ImageView imageView) {
        if (imageView == null) {
            return 0;
        }
        int size = getSystemUiDimen(imageView.getContext(), "status_bar_bindable_icon_size");
        if (size > 0) {
            return size;
        }
        size = getSystemUiDimen(imageView.getContext(), "status_bar_icon_size_sp");
        if (size > 0) {
            return size;
        }
        size = getSystemUiDimen(imageView.getContext(), "status_bar_mobile_signal_size");
        if (size > 0) {
            return size;
        }
        int[] currentSize = resolveCurrentViewSize(imageView);
        if (currentSize != null && currentSize[1] > 0) {
            return currentSize[1];
        }
        return dp(imageView, 20);
    }

    private static float resolveMobileSignalAspectRatio(ImageView imageView) {
        if (imageView == null) {
            return 1f;
        }
        int[] currentSize = resolveCurrentViewSize(imageView);
        if (currentSize != null && currentSize[0] > 0 && currentSize[1] > 0) {
            return currentSize[0] / (float) currentSize[1];
        }
        Drawable drawable = imageView.getDrawable();
        if (drawable != null && drawable.getIntrinsicWidth() > 0 && drawable.getIntrinsicHeight() > 0) {
            return drawable.getIntrinsicWidth() / (float) drawable.getIntrinsicHeight();
        }
        return 1f;
    }

    private static void applyRuntimeSizedViewScale(View view, float scale) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        int[] runtimeSize = rememberOriginalRuntimeSize(view);
        if (runtimeSize == null || runtimeSize[0] <= 0 || runtimeSize[1] <= 0) {
            return;
        }
        int targetWidth = scaleSize(runtimeSize[0], scale);
        int targetHeight = scaleSize(runtimeSize[1], scale);
        boolean changed = false;
        if (lp.width != targetWidth) {
            lp.width = targetWidth;
            changed = true;
        }
        if (lp.height != targetHeight) {
            lp.height = targetHeight;
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(lp);
        }
        view.requestLayout();
        view.invalidate();
    }

    private static void restoreRuntimeSizedViewScale(View view) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        int[] runtimeSize = rememberOriginalRuntimeSize(view);
        if (runtimeSize == null || runtimeSize[0] <= 0 || runtimeSize[1] <= 0) {
            return;
        }
        boolean changed = false;
        if (lp.width != runtimeSize[0]) {
            lp.width = runtimeSize[0];
            changed = true;
        }
        if (lp.height != runtimeSize[1]) {
            lp.height = runtimeSize[1];
            changed = true;
        }
        if (changed) {
            view.setLayoutParams(lp);
        }
        view.requestLayout();
        view.invalidate();
    }

    private static int[] resolveCurrentViewSize(View view) {
        if (view == null) {
            return null;
        }
        int width = view.getWidth();
        int height = view.getHeight();
        if (width <= 0) {
            width = view.getMeasuredWidth();
        }
        if (height <= 0) {
            height = view.getMeasuredHeight();
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (width <= 0 && lp != null && lp.width > 0) {
            width = lp.width;
        }
        if (height <= 0 && lp != null && lp.height > 0) {
            height = lp.height;
        }
        if (width <= 0 || height <= 0) {
            return null;
        }
        return new int[]{width, height};
    }

    private static int[] rememberOriginalRuntimeSize(View view) {
        if (view == null) {
            return null;
        }
        int[] cached = ORIGINAL_RUNTIME_SIZES.get(view);
        if (cached != null && cached[0] > 0 && cached[1] > 0) {
            return cached;
        }
        int width = view.getWidth();
        int height = view.getHeight();
        if (width <= 0) {
            width = view.getMeasuredWidth();
        }
        if (height <= 0) {
            height = view.getMeasuredHeight();
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (width <= 0 && lp != null && lp.width > 0) {
            width = lp.width;
        }
        if (height <= 0 && lp != null && lp.height > 0) {
            height = lp.height;
        }
        if (width <= 0 || height <= 0) {
            return null;
        }
        int[] recorded = new int[]{width, height};
        ORIGINAL_RUNTIME_SIZES.put(view, recorded);
        return recorded;
    }

    private static void setImageViewRuntimeScale(ImageView imageView, float scale) {
        if (imageView == null) {
            return;
        }
        imageView.setScaleX(scale);
        imageView.setScaleY(scale);
    }

    private static void resetStandaloneImageScale(ImageView imageView) {
        setImageViewRuntimeScale(imageView, 1f);
    }

    private static void applyStatusBarContainerScale(View view, ModuleConfig config) {
        float scale = resolveStatusBarIconScale(config);
        if (isMobileSignalRelatedContainerView(view)) {
            return;
        }
        applyScaleToLayoutParams(view, scale);
        if (view instanceof ViewGroup) {
            applyScaleToChildren(view, scale);
        }
    }

    private static boolean isMobileSignalRelatedContainerView(View view) {
        if (view == null) {
            return false;
        }
        String idName = getSystemUiIdName(view);
        return "wifi_group".equals(idName)
                || "wifi_combo".equals(idName)
                || "mobile_group".equals(idName)
                || "mobile_type_container".equals(idName)
                || "inout_container".equals(idName)
                || "mobile_roaming_space".equals(idName)
                || "mobile_combo".equals(idName)
                || isMobileSignalGroupView(view);
    }

    private static void applyScaleToChildren(View view, float scale) {
        if (!(view instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            applyScaleToLayoutParams(child, scale);
            if (child instanceof ImageView) {
                ((ImageView) child).setScaleType(ImageView.ScaleType.FIT_CENTER);
                ((ImageView) child).setAdjustViewBounds(true);
            }
            applyScaleToChildren(child, scale);
        }
    }

    private static void applyScaleToLayoutParams(View view, float scale) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp == null) {
            return;
        }
        rememberOriginalLayout(view, lp);
        int[] original = ORIGINAL_SIZES.get(view);
        boolean changed = false;
        if (original != null) {
            int width = scaleLayoutSize(original[0], scale);
            int height = scaleLayoutSize(original[1], scale);
            if (width != Integer.MIN_VALUE && lp.width != width) {
                lp.width = width;
                changed = true;
            }
            if (height != Integer.MIN_VALUE && lp.height != height) {
                lp.height = height;
                changed = true;
            }
        }
        if (lp instanceof ViewGroup.MarginLayoutParams) {
            rememberOriginalMargins(view, (ViewGroup.MarginLayoutParams) lp);
            int[] margins = ORIGINAL_MARGINS.get(view);
            if (margins != null) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                int left = scaleInsetSize(margins[0], scale);
                int top = scaleInsetSize(margins[1], scale);
                int right = scaleInsetSize(margins[2], scale);
                int bottom = scaleInsetSize(margins[3], scale);
                if (mlp.leftMargin != left || mlp.topMargin != top
                        || mlp.rightMargin != right || mlp.bottomMargin != bottom) {
                    mlp.setMargins(left, top, right, bottom);
                    changed = true;
                }
            }
        }
        rememberOriginalPadding(view);
        int[] paddings = ORIGINAL_PADDINGS.get(view);
        if (paddings != null) {
            int left = scaleInsetSize(paddings[0], scale);
            int top = scaleInsetSize(paddings[1], scale);
            int right = scaleInsetSize(paddings[2], scale);
            int bottom = scaleInsetSize(paddings[3], scale);
            if (view.getPaddingLeft() != left || view.getPaddingTop() != top
                    || view.getPaddingRight() != right || view.getPaddingBottom() != bottom) {
                view.setPadding(left, top, right, bottom);
                changed = true;
            }
        }
        if (changed) {
            view.setLayoutParams(lp);
        }
        view.requestLayout();
        view.invalidate();
    }

    public static void ensureConfigRefreshObserver(Context context) {
        if (context == null || CONFIG_REFRESH_REGISTERED) {
            return;
        }
        ModuleConfig.rememberSystemUiContext(context);
        synchronized (CONFIG_REFRESH_LOCK) {
            if (CONFIG_REFRESH_REGISTERED) {
                return;
            }
            MAIN_HANDLER = new Handler(Looper.getMainLooper());
            registerConfigurationCallbacks(context);
            if (isSignalCodeDrawEnabled(ModuleConfig.load(context))) {
                registerDefaultNetworkCallback(context);
            }
            CONFIG_REFRESH_REGISTERED = true;
            NotificationHooks.syncAnipBundle();
            scheduleInitialRuntimeRefreshes();
        }
    }

    public static void postToMainHandler(Runnable runnable) {
        Handler handler = MAIN_HANDLER;
        if (handler == null || runnable == null) {
            return;
        }
        handler.post(runnable);
    }

    public static Handler getMainHandler() {
        return MAIN_HANDLER;
    }

    public static Context getSystemUiContextCompat() {
        return ModuleConfig.getSystemUiContext();
    }

    private static int readNightModeMask(Configuration configuration) {
        if (configuration == null) {
            return -1;
        }
        return configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK;
    }

    private static void registerConfigurationCallbacks(Context context) {
        Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        Configuration initialConfiguration = appContext.getResources().getConfiguration();
        LAST_UI_MODE_NIGHT = readNightModeMask(initialConfiguration);
        LAST_ORIENTATION = initialConfiguration.orientation;
        ComponentCallbacks callbacks = new ComponentCallbacks() {
            @Override
            public void onConfigurationChanged(Configuration newConfig) {
                int newNightMode = readNightModeMask(newConfig);
                int oldNightMode = LAST_UI_MODE_NIGHT;
                int oldOrientation = LAST_ORIENTATION;
                LAST_UI_MODE_NIGHT = newNightMode;
                LAST_ORIENTATION = newConfig.orientation;
                if (oldOrientation != Configuration.ORIENTATION_UNDEFINED
                        && oldOrientation != newConfig.orientation) {
                    Object controller = CAMERA_STATE_CONTROLLER;
                    resetCameraCircleWindowSize(controller);
                    scheduleCameraCircleBatteryRefresh(controller);

                    // ==================== 关键新增：横竖屏切换时强制刷新布局 ====================
                    Handler handler = MAIN_HANDLER;
                    if (handler != null) {
                        handler.post(AssistantHooks::dismissGesturePopupsForConfigurationChange);
                        handler.post(() -> refreshCameraCircleBatteryWindow());
                    } else {
                        AssistantHooks.dismissGesturePopupsForConfigurationChange();
                        refreshCameraCircleBatteryWindow();
                    }
                    // =========================================================================
                }
                if (oldNightMode == -1 || oldNightMode == newNightMode) {
                    return;
                }
                if (oldNightMode == -1 || oldNightMode == newNightMode) {
                    return;
                }
                Handler handler = MAIN_HANDLER;
                if (handler != null) {
                    handler.post(() -> {
                        AssistantHooks.refreshPopupThemes(newConfig);
                    });
                    handler.post(NotificationHooks::refreshNotificationAppIconsForUiModeChange);
                    handler.post(ImeHooks::refreshTrackedInputMethodViews);
                } else {
                    AssistantHooks.refreshPopupThemes(newConfig);
                    NotificationHooks.refreshNotificationAppIconsForUiModeChange();
                    ImeHooks.refreshTrackedInputMethodViews();
                }
            }

            @Override
            public void onLowMemory() {
            }
        };
        try {
            appContext.registerComponentCallbacks(callbacks);
        } catch (Throwable ignored) {
        }
    }

    private static void registerDefaultNetworkCallback(Context context) {
        if (context == null || DEFAULT_NETWORK_CALLBACK_REGISTERED) {
            return;
        }
        Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            return;
        }
        try {
            ConnectivityManager manager = appContext.getSystemService(ConnectivityManager.class);
            if (manager == null) {
                return;
            }
            manager.registerDefaultNetworkCallback(DEFAULT_NETWORK_CALLBACK, handler);
            DEFAULT_NETWORK_CALLBACK_REGISTERED = true;
        } catch (Throwable ignored) {
        }
    }

    private static void scheduleInitialRuntimeRefreshes() {
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            return;
        }
        for (long delay : INITIAL_RUNTIME_REFRESH_DELAYS_MS) {
            handler.postDelayed(FlymeStatusBarSizer::refreshTrackedRuntimeViews, delay);
        }
    }

    private static void refreshTrackedRuntimeViews() {
        refreshTrackedRuntimeViews(false);
    }

    private static void scheduleConfigChangedRefresh() {
        NotificationHooks.syncAnipBundle();
        NotificationHooks.clearRenderedNotificationAppIconCache();
        // The artwork for a package can switch between ANIP and the desktop icon, so the icons already
        // on screen have to be rebuilt. Clearing the cache alone is not enough: a view keeps the
        // drawable it was given until something re-resolves it.
        NotificationHooks.forceRefreshTrackedNotificationIcons();
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            refreshTrackedRuntimeViews();
            return;
        }
        handler.removeCallbacks(CONFIG_CHANGED_REFRESH_RUNNABLE);
        handler.post(CONFIG_CHANGED_REFRESH_RUNNABLE);
    }

    private static void refreshTrackedRuntimeViews(boolean forceSignalRequery) {
        AssistantHooks.refresh();
        com.example.flymestatusbarsizer.feature.onehanded.OneHandedTaskHooks.refresh();
        StatusBarTintHooks.refresh();
        StatusBarIconVisibilityHooks.refresh();
        if (ModuleConfig.areNotificationRulesEnabledForProcess()) {
            NotificationRuleHooks.refreshSystemUi();
        }
        com.example.flymestatusbarsizer.feature.statusbar.RingerIconVectorHooks.refresh();
        CameraCutoutHooks.refresh();
        clearBatteryTintSourceCache();
        clearSignalSubSlotIndexCache();
        ConnectionRateHooks.refreshTrackedViews();
        NativeStatusBarTextWeight.refreshTrackedViews();
        refreshTrackedBatteryViews();
        refreshCameraCircleBatteryWindow();
        refreshTrackedStatusBarIconViews();
        refreshTrackedStatusIconLayout();
        ClockHooks.refreshTrackedViews();
        MBackHooks.refreshTrackedView();
        refreshTrackedInputMethodViews();
        LauncherRecentsHooks.refreshTrackedViews();
    }

    private static void refreshTrackedStatusIconLayout() {
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            return;
        }
        handler.post(() -> {
            ArrayList<ViewGroup> parents = new ArrayList<>(TRACKED_STATUS_ICON_CONTAINERS.keySet());
            for (ViewGroup parent : parents) {
                if (parent != null) {
                    parent.requestLayout();
                    parent.invalidate();
                }
            }
        });
    }

    private static void refreshTrackedBatteryViews() {
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            return;
        }
        handler.post(() -> {
            ArrayList<View> batteryViews = new ArrayList<>(TRACKED_BATTERY_VIEWS.keySet());
            for (View batteryView : batteryViews) {
                if (batteryView != null) refreshTrackedBatteryView(batteryView);
            }
            ShadeChargingPowerHooks.refresh();
        });
    }

    private static void refreshTrackedBatteryView(View batteryView) {
        ModuleConfig config = ModuleConfig.load(batteryView.getContext());
        BatteryViewState state = rememberBatteryViewState(batteryView);
        state.deferringChargingPowerSync = true;
        try {
            ReflectUtils.setBooleanField(batteryView, "mShowingCircleBattery",
                    isCameraCircleBatteryEnabled(config));
            boolean hideBatteryIcon = shouldHideBatteryIconForCameraCircle(config);
            boolean wasHiddenByCameraCircle = state.hiddenByCameraCircle;
            state.hiddenByCameraCircle = hideBatteryIcon;
            if (!hideBatteryIcon && wasHiddenByCameraCircle) {
                ReflectUtils.invokeMethod(batteryView, "apply", new Class[]{boolean.class}, true);
                batteryView.requestLayout();
            }
            if (!config.batteryPowerAlwaysEnabled && state.chargingPower != null) {
                clearStaleBatteryChargingStateIfNeeded(batteryView, config);
            }
            syncChargingPowerView(batteryView, config);
            if (showingChargingPower(batteryView) != null) batteryView.invalidate();
            boolean wasCodeDrawEnabled = state.codeDrawEnabled;
            long previousRenderConfigSignature = state.renderConfigSignature;
            boolean hadRenderConfigSignature = state.hasRenderConfigSignature;
            boolean snapshotChanged = false;
            if (isBatteryCodeDrawEnabled(config)) {
                snapshotChanged = refreshBatteryViewRuntimeSnapshot(batteryView, state);
            }
            boolean layoutChanged = syncBatteryViewLayoutIfNeeded(batteryView, config, false);
            if (!isBatteryCodeDrawEnabled(config)) {
                state.hasRenderConfigSignature = false;
                state.renderConfigSignature = 0L;
                if (wasCodeDrawEnabled || layoutChanged) {
                    ReflectUtils.invokeMethod(batteryView, "apply", new Class[]{boolean.class}, true);
                    batteryView.invalidate();
                }
            } else {
                long renderConfigSignature = getBatteryRenderConfigSignature(config);
                boolean renderConfigChanged = !hadRenderConfigSignature
                        || previousRenderConfigSignature != renderConfigSignature;
                state.renderConfigSignature = renderConfigSignature;
                state.hasRenderConfigSignature = true;
                if (snapshotChanged || layoutChanged || renderConfigChanged || !wasCodeDrawEnabled) {
                    batteryView.invalidate();
                }
            }
            if (hideBatteryIcon) {
                batteryView.setVisibility(View.GONE);
            }
        } finally {
            state.deferringChargingPowerSync = false;
        }
    }

    private static void hideTrackedBatteryIconsIfNeeded(ModuleConfig config) {
        if (!shouldHideBatteryIconForCameraCircle(config)) {
            return;
        }
        ArrayList<View> batteryViews = new ArrayList<>(TRACKED_BATTERY_VIEWS.keySet());
        for (View batteryView : batteryViews) {
            if (batteryView != null) {
                rememberBatteryViewState(batteryView).hiddenByCameraCircle = true;
                batteryView.setVisibility(View.GONE);
            }
        }
    }

    private static void refreshCameraCircleBatteryWindow() {
        Object controller = CAMERA_STATE_CONTROLLER;
        if (controller == null) {
            return;
        }
        Runnable refresh = () -> {
            ModuleConfig config = ModuleConfig.load(null);
            applyCameraCircleBatteryGeometry(controller, config);
            ReflectUtils.setBooleanField(controller, "mShowCircleBattery",
                    STATUS_BAR_WINDOW_SHOWING && isCameraCircleBatteryEnabled(config));
            ReflectUtils.invokeNoArg(controller, "updateCircleBatteryWindowVisibility");
        };
        Handler handler = MAIN_HANDLER;
        if (handler != null) {
            handler.post(refresh);
            return;
        }
        Object view = ReflectUtils.getField(controller, "mBlackCircleView");
        if (view instanceof View) {
            ((View) view).post(refresh);
        }
    }

    private static void scheduleCameraCircleBatteryRefresh(Object controller) {
        if (controller == null) {
            return;
        }
        Runnable refresh = () -> {
            CAMERA_STATE_CONTROLLER = controller;
            applyCameraCircleBatteryGeometry(controller, ModuleConfig.load(null));
        };
        Handler handler = MAIN_HANDLER;
        if (handler != null) {
            handler.postDelayed(refresh, 120L);
            handler.postDelayed(refresh, 800L);
            return;
        }
        Object root = ReflectUtils.getField(controller, "mBlackCircleView");
        if (root instanceof View) {
            ((View) root).postDelayed(refresh, 120L);
        }
    }

    private static void resetCameraCircleWindowSize(Object controller) {
        if (controller == null) {
            return;
        }
        synchronized (CAMERA_CIRCLE_WINDOW_SIZES) {
            CAMERA_CIRCLE_WINDOW_SIZES.remove(controller);
        }
    }

    private static void applyCameraCircleBatteryGeometry(Object controller, ModuleConfig config) {
        Object value = ReflectUtils.getField(controller, "mCircleBatteryView");
        if (!(value instanceof View) || config == null) {
            return;
        }
        View view = (View) value;
        applyCameraCircleBatteryTint(view, config);
        float radiusScale = config.cameraCircleBatteryRadiusPercent / 100f;
        view.setScaleX(radiusScale);
        view.setScaleY(radiusScale);
        Object strokeValue = ReflectUtils.getField(view, "mStrokeWidth");
        if (strokeValue instanceof Float) {
            float strokeWidth = (Float) strokeValue
                    * config.cameraCircleBatteryStrokePercent / 100f / radiusScale;
            Object paint = ReflectUtils.getField(view, "mPaint");
            Object backgroundPaint = ReflectUtils.getField(view, "mBgPaint");
            if (paint instanceof Paint) {
                ((Paint) paint).setStrokeWidth(strokeWidth);
            }
            if (backgroundPaint instanceof Paint) {
                ((Paint) backgroundPaint).setStrokeWidth(strokeWidth);
            }
        }
        view.invalidate();
        Object lp = ReflectUtils.getField(controller, "mBatteryLpChanged");
        Object root = ReflectUtils.getField(controller, "mBlackCircleView");
        if (lp instanceof WindowManager.LayoutParams) {
            WindowManager.LayoutParams params = (WindowManager.LayoutParams) lp;
            int[] originalSize;
            synchronized (CAMERA_CIRCLE_WINDOW_SIZES) {
                originalSize = CAMERA_CIRCLE_WINDOW_SIZES.get(controller);
                if (originalSize == null && params.width > 0 && params.height > 0) {
                    originalSize = new int[]{params.width, params.height};
                    CAMERA_CIRCLE_WINDOW_SIZES.put(controller, originalSize);
                }
            }
            if (originalSize != null) {
                float baseStroke = strokeValue instanceof Float ? (Float) strokeValue : 0f;
                float scaledWidth = originalSize[0] * radiusScale + baseStroke
                        * config.cameraCircleBatteryStrokePercent / 100f * 2f;
                float scaledHeight = originalSize[1] * radiusScale + baseStroke
                        * config.cameraCircleBatteryStrokePercent / 100f * 2f;
                params.width = Math.max(originalSize[0], Math.round(scaledWidth));
                params.height = Math.max(originalSize[1], Math.round(scaledHeight));
            }
        }
        if (root instanceof ViewGroup) {
            ((ViewGroup) root).setClipChildren(false);
            ((ViewGroup) root).setClipToPadding(false);
        }
        if (root instanceof View) {
            ViewParent parent = ((View) root).getParent();
            while (parent instanceof ViewGroup) {
                ViewGroup group = (ViewGroup) parent;
                group.setClipChildren(false);
                group.setClipToPadding(false);
                parent = group.getParent();
            }
        }
        applyCameraCircleBatteryPosition(controller, lp, config);
        Object windowManager = ReflectUtils.getField(controller, "mWindowManager");
        if (lp instanceof WindowManager.LayoutParams
                && root instanceof View
                && windowManager instanceof WindowManager
                && ((View) root).isAttachedToWindow()
                && ReflectUtils.getBooleanField(controller, "mBatteryAttachToWindow", false)) {
            try {
                ((WindowManager) windowManager).updateViewLayout((View) root,
                        (WindowManager.LayoutParams) lp);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void applyCameraCircleBatteryTint(Object view, ModuleConfig config) {
        CircleBatteryAppearance.apply(view, config);
        CircleBatteryDynamics.update(view, config);
    }

    private static void applyCameraCircleBatteryPosition(
            Object controller, Object value, ModuleConfig config) {
        if (!(value instanceof WindowManager.LayoutParams) || config == null) {
            return;
        }
        Object contextValue = ReflectUtils.getField(controller, "mContext");
        if (!(contextValue instanceof Context)) {
            return;
        }
        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) value;
        WindowManager.LayoutParams blackLp = (WindowManager.LayoutParams)
                ReflectUtils.getField(controller, "mBlackLpChanged");
        Display display = ((Context) contextValue).getDisplay();
        if (blackLp != null && blackLp.width > 0 && blackLp.height > 0 && display != null) {
            int displayWidth = display.getWidth();
            int absoluteGravity = Gravity.getAbsoluteGravity(
                    blackLp.gravity,
                    ((Context) contextValue).getResources().getConfiguration().getLayoutDirection());
            int horizontalGravity = absoluteGravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            float centerX;
            if (horizontalGravity == Gravity.RIGHT) {
                centerX = displayWidth - blackLp.x - blackLp.width / 2f;
            } else if (horizontalGravity == Gravity.CENTER_HORIZONTAL) {
                centerX = displayWidth / 2f + blackLp.x;
            } else {
                centerX = blackLp.x + blackLp.width / 2f;
            }
            float centerY = blackLp.y + blackLp.height / 2f;
            float density = ((Context) contextValue).getResources().getDisplayMetrics().density;
            lp.gravity = Gravity.TOP | Gravity.START;
            lp.x = Math.round(centerX - lp.width / 2f
                    + config.cameraCircleBatteryXOffsetTenthDp / 100f * density);
            lp.y = Math.round(centerY - lp.height / 2f
                    + config.cameraCircleBatteryYOffsetTenthDp / 100f * density);
            return;
        }
        DisplayCutout cutout = display == null ? null : display.getCutout();
        if (cutout == null || cutout.getCutoutPath() == null) {
            return;
        }
        RectF bounds = new RectF();
        cutout.getCutoutPath().computeBounds(bounds, false);
        if (bounds.width() <= 0f || bounds.height() <= 0f) {
            return;
        }
        float density = ((Context) contextValue).getResources().getDisplayMetrics().density;
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = Math.round(bounds.centerX() - lp.width / 2f
                + config.cameraCircleBatteryXOffsetTenthDp / 100f * density);
        lp.y = Math.round(bounds.centerY() - lp.height / 2f
                + config.cameraCircleBatteryYOffsetTenthDp / 100f * density);
    }

    private static void scheduleTrackedSignalIconRefresh() {
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            refreshTrackedSignalIconViewsNow();
            return;
        }
        handler.removeCallbacks(PRIMARY_SIGNAL_ICON_REFRESH_RUNNABLE);
        handler.removeCallbacks(SIGNAL_ICON_REFRESH_RUNNABLE);
        handler.post(SIGNAL_ICON_REFRESH_RUNNABLE);
    }

    public static void refreshSignalIconsForClockColorCompat() {
        // Tint changes need a redraw, not SIM queries, signal binding or geometry recalculation.
        for (View view : new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet())) {
            if (view instanceof ImageView) {
                Drawable drawable = ((ImageView) view).getDrawable();
                if (drawable instanceof SignalIconDrawable) drawable.invalidateSelf();
            }
        }
    }

    private static void scheduleTrackedSignalIconRefreshForSignalSubId(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return;
        }
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            refreshTrackedSignalIconViewsNow();
            return;
        }
        handler.post(() -> refreshTrackedSignalIconViewsForSubId(subId));
    }

    private static void scheduleTrackedPrimarySignalIconRefresh() {
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            refreshTrackedPrimarySignalIconViewsNow();
            return;
        }
        handler.removeCallbacks(PRIMARY_SIGNAL_ICON_REFRESH_RUNNABLE);
        handler.post(PRIMARY_SIGNAL_ICON_REFRESH_RUNNABLE);
    }

    private static void refreshTrackedSignalIconViewsForSubId(int subId) {
        ModuleConfig config = ModuleConfig.load(ModuleConfig.getSystemUiContext());
        boolean useFastSubIdMatch = isTelephonyDebugEnabled(config);
        ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
        for (View view : views) {
            if (!(view instanceof ImageView)) {
                continue;
            }
            if (!"mobile_signal".equals(getSystemUiIdName(view))) {
                continue;
            }
            if (useFastSubIdMatch) {
                int viewSubId = resolveSignalViewSubId(view);
                if (!SubscriptionManager.isValidSubscriptionId(viewSubId) || viewSubId != subId) {
                    continue;
                }
            } else if (!shouldRefreshSignalViewForSubId((ImageView) view, subId)) {
                continue;
            }
            applySignalIconOverride((ImageView) view);
        }
    }

    private static void refreshTrackedPrimarySignalIconViewsNow() {
        ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
        for (View view : views) {
            if (!(view instanceof ImageView)) {
                continue;
            }
            if (!"mobile_signal".equals(getSystemUiIdName(view))) {
                continue;
            }
            View mobileGroup = findMobileSignalGroup(view);
            if (mobileGroup != null && !isPrimarySignalView((ImageView) view, mobileGroup)) {
                continue;
            }
            applySignalIconOverride((ImageView) view);
        }
    }

    private static void refreshTrackedSignalIconViewsNow() {
        ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
        for (View view : views) {
            if (!(view instanceof ImageView)) {
                continue;
            }
            if (!"mobile_signal".equals(getSystemUiIdName(view))) {
                continue;
            }
            applySignalIconOverride((ImageView) view);
        }
    }

    private static SignalViewState rememberSignalViewState(View view) {
        if (view == null) {
            return null;
        }
        SignalViewState state = SIGNAL_VIEW_STATES.get(view);
        if (state == null) {
            state = new SignalViewState();
            SIGNAL_VIEW_STATES.put(view, state);
        }
        return state;
    }

    private static void bindSignalViewState(View view) {
        if (view == null || !"mobile_signal".equals(getSystemUiIdName(view))) {
            return;
        }
        SignalViewState state = rememberSignalViewState(view);
        if (state == null) {
            return;
        }
        int subId = resolveSignalViewSubIdInternal(view, state);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            if (state.subId != subId) {
                state.subId = subId;
            }
        }
    }

    private static int resolveSignalViewSubId(View view) {
        SignalViewState state = rememberSignalViewState(view);
        return resolveSignalViewSubIdInternal(view, state);
    }

    private static int resolveSignalViewSubIdInternal(View view, SignalViewState state) {
        ModuleConfig config = ModuleConfig.load(view == null ? ModuleConfig.getSystemUiContext() : view.getContext());
        if (isTelephonyDebugEnabled(config)) {
            int debugSubId = resolveTelephonyDebugPrimarySignalSubId(config);
            if (state != null) {
                state.subId = debugSubId;
            }
            return debugSubId;
        }
        if (state != null
                && SubscriptionManager.isValidSubscriptionId(state.subId)
                && !isTelephonyDebugSubId(state.subId)) {
            return state.subId;
        }
        int subId = resolveSubIdFromSignalViewOwner(view);
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            subId = resolveDefaultDataSubscriptionId();
        }
        if (state != null && SubscriptionManager.isValidSubscriptionId(subId)) {
            state.subId = subId;
        }
        return subId;
    }

    private static int resolveSubIdFromSignalViewOwner(View view) {
        if (view == null) {
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        }
        View mobileGroup = findMobileSignalGroup(view);
        int subId = resolveSubIdFromCarrierCallbackOwner(mobileGroup);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        View combo = findAncestorByIdName(view, "mobile_combo");
        subId = resolveSubIdFromCarrierCallbackOwner(combo);
        if (SubscriptionManager.isValidSubscriptionId(subId)) {
            return subId;
        }
        Object parent = view.getParent();
        if (parent instanceof View) {
            subId = resolveSubIdFromCarrierCallbackOwner(parent);
            if (SubscriptionManager.isValidSubscriptionId(subId)) {
                return subId;
            }
        }
        return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    }

    private static boolean shouldRefreshSignalViewForSubId(ImageView view, int subId) {
        if (view == null || !SubscriptionManager.isValidSubscriptionId(subId)) {
            return false;
        }
        int viewSubId = resolveSignalViewSubId(view);
        if (SubscriptionManager.isValidSubscriptionId(viewSubId) && viewSubId == subId) {
            return true;
        }
        View mobileGroup = findMobileSignalGroup(view);
        if (mobileGroup == null || !isPrimarySignalView(view, mobileGroup)) {
            return false;
        }
        ArrayList<View> groups = collectSiblingMobileSignalGroups(mobileGroup);
        for (int i = 0; i < groups.size(); i++) {
            if (resolveSubIdFromCarrierCallbackOwner(groups.get(i)) == subId) {
                return true;
            }
        }
        return false;
    }

    private static void queryAndStoreLiveSignalLevel(Context context, int subId, String source) {
        if (context == null || !SubscriptionManager.isValidSubscriptionId(subId)) {
            return;
        }
        int level = queryLiveSignalLevel(context, subId);
        if (level < 0) {
            return;
        }
        updateSignalLevelSubState(subId, level, source + ":queryLive");
    }

    private static int queryLiveSignalLevel(Context context, int subId) {
        ModuleConfig config = ModuleConfig.load(context);
        int debugLevel = resolveTelephonyDebugSignalLevel(config, subId);
        if (debugLevel >= 0) {
            return debugLevel;
        }
        TelephonyManager manager = getTelephonyManagerForSub(context, subId);
        if (manager == null) {
            return -1;
        }
        pushInternalSignalLevelQuery();
        try {
            SignalStrength signalStrength = manager.getSignalStrength();
            if (signalStrength == null) {
                return -1;
            }
            SIGNAL_STRENGTH_SUB_IDS.put(signalStrength, subId);
            return normalizeSignalLevel(signalStrength.getLevel());
        } catch (Throwable ignored) {
            return -1;
        } finally {
            popInternalSignalLevelQuery();
        }
    }

    private static void updateSignalLevelSubState(int subId, int rawLevel, String source) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return;
        }
        int level = normalizeSignalLevel(rawLevel);
        SignalLevelSubState state = rememberSignalLevelSubState(subId);
        if (state == null) {
            return;
        }
        state.level = level;
        state.lastSource = source == null ? "" : source;
        state.lastUpdateElapsedRealtime = SystemClock.elapsedRealtime();
        LAST_SIGNAL_SUB_ID = subId;
        LAST_SIGNAL_LEVEL = level;
        LAST_CELLULAR_LEVEL = level;
    }

    private static SignalLevelSubState rememberSignalLevelSubState(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return null;
        }
        synchronized (SIGNAL_LEVEL_SUB_STATES) {
            SignalLevelSubState state = SIGNAL_LEVEL_SUB_STATES.get(subId);
            if (state == null) {
                state = new SignalLevelSubState();
                state.subId = subId;
                SIGNAL_LEVEL_SUB_STATES.put(subId, state);
            }
            return state;
        }
    }

    private static SignalLevelSubState snapshotSignalLevelSubState(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return null;
        }
        synchronized (SIGNAL_LEVEL_SUB_STATES) {
            return SIGNAL_LEVEL_SUB_STATES.get(subId);
        }
    }

    private static void pushInternalSignalLevelQuery() {
        INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH.set(INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH.get() + 1);
    }

    private static void popInternalSignalLevelQuery() {
        int depth = INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH.get();
        if (depth <= 1) {
            INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH.set(0);
            return;
        }
        INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH.set(depth - 1);
    }

    private static boolean isInternalSignalLevelQueryActive() {
        return INTERNAL_SIGNAL_LEVEL_QUERY_DEPTH.get() > 0;
    }

    private static void refreshTrackedStatusBarIconViews() {
        Handler handler = MAIN_HANDLER;
        if (handler == null) {
            return;
        }
        handler.post(() -> {
            ArrayList<View> views = new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
            for (View view : views) {
                if (view == null) {
                    continue;
                }
                if (isNotificationBackedStatusBarIconView(view) && view instanceof ImageView) {
                    NotificationHooks.applyNotificationStatusBarIconDrawable(view);
                    continue;
                }
                ModuleConfig config = ModuleConfig.load(view.getContext());
                String idName = getSystemUiIdName(view);
                if (!config.enabled) {
                    continue;
                }
                applyStatusBarScaleIfNeeded(view);
            }
            refreshTrackedWifiIconViewsNow();
        });
    }

    private static void refreshTrackedInputMethodViews() {
        ImeHooks.refreshTrackedInputMethodViews();
    }

    private static void disableChildClipping(View view) {
        if (!(view instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) view;
        group.setClipChildren(false);
        group.setClipToPadding(false);
        for (int i = 0; i < group.getChildCount(); i++) {
            disableChildClipping(group.getChildAt(i));
        }
    }

    private static View findSystemUiChild(View root, String idName) {
        int id = getSystemUiId(root.getContext(), idName);
        if (id == 0) {
            return null;
        }
        return root.findViewById(id);
    }

    private static View findAncestorByIdName(View view, String idName) {
        View current = view;
        while (current != null) {
            if (idName.equals(getSystemUiIdName(current))) {
                return current;
            }
            ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return null;
    }

    private static int getSystemUiId(Context context, String name) {
        if (context == null || name == null) {
            return 0;
        }
        synchronized (SYSTEM_UI_ID_CACHE) {
            Integer cached = SYSTEM_UI_ID_CACHE.get(name);
            if (cached != null) {
                return cached;
            }
        }
        Resources resources = context.getResources();
        int id = resources.getIdentifier(name, "id", SYSTEM_UI);
        synchronized (SYSTEM_UI_ID_CACHE) {
            SYSTEM_UI_ID_CACHE.put(name, id);
        }
        return id;
    }

    private static int getSystemUiDimen(Context context, String name) {
        Resources resources = context.getResources();
        int id = resources.getIdentifier(name, "dimen", SYSTEM_UI);
        return id == 0 ? 0 : resources.getDimensionPixelSize(id);
    }

    private static String getSystemUiIdName(View view) {
        if (view == null) {
            return "";
        }
        synchronized (VIEW_ID_NAME_CACHE) {
            String cached = VIEW_ID_NAME_CACHE.get(view);
            if (cached != null) {
                return cached;
            }
        }
        int id = view.getId();
        if (id == View.NO_ID) {
            synchronized (VIEW_ID_NAME_CACHE) {
                VIEW_ID_NAME_CACHE.put(view, "");
            }
            return "";
        }
        try {
            String name = view.getResources().getResourceEntryName(id);
            synchronized (VIEW_ID_NAME_CACHE) {
                VIEW_ID_NAME_CACHE.put(view, name);
            }
            return name;
        } catch (Resources.NotFoundException ignored) {
            synchronized (VIEW_ID_NAME_CACHE) {
                VIEW_ID_NAME_CACHE.put(view, "");
            }
            return "";
        }
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static int dp(View view, float value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    public static int dp(Context context, int value) {
        if (context == null) {
            return value;
        }
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static Object getFieldCompat(Object target, String name) {
        return ReflectUtils.getField(target, name);
    }

    public static void setFieldCompat(Object target, String name, Object value) {
        ReflectUtils.setField(target, name, value);
    }

    public static Object invokeNoArgCompat(Object target, String name) {
        return ReflectUtils.invokeNoArg(target, name);
    }

    public static Object invokeMethodCompat(
            Object target, String name, Class<?>[] parameterTypes, Object... args) {
        return ReflectUtils.invokeMethod(target, name, parameterTypes, args);
    }

    public static ArrayList<View> getTrackedStatusBarIconViewsSnapshot() {
        return new ArrayList<>(TRACKED_STATUS_BAR_ICON_VIEWS.keySet());
    }

    public static void rememberOriginalLayoutCompat(View view, ViewGroup.LayoutParams lp) {
        rememberOriginalLayout(view, lp);
    }

    public static void rememberOriginalNotificationIconPaddingCompat(View view) {
        rememberOriginalNotificationIconPadding(view);
    }

    public static int[] getOriginalSizeCompat(View view) {
        return ORIGINAL_SIZES.get(view);
    }

    public static int[] getOriginalPaddingCompat(View view) {
        return ORIGINAL_PADDINGS.get(view);
    }

    public static int[] readViewPaddingDirectCompat(View view) {
        return readViewPaddingDirect(view);
    }

    public static View findSystemUiChildCompat(View root, String idName) {
        return findSystemUiChild(root, idName);
    }

    public static String getSystemUiIdNameCompat(View view) {
        return getSystemUiIdName(view);
    }

    private interface ViewAction {
        void apply(View view);
    }

    private static final class BatteryViewState {
        final Rect drawBounds = new Rect();
        ChargingPowerDisplay chargingPower;
        boolean chargingPowerShowing;
        boolean deferringChargingPowerSync;
        boolean phoneStatusBarBattery;
        long layoutSignature;
        boolean hasLayoutSignature;
        long renderConfigSignature;
        boolean hasRenderConfigSignature;
        boolean codeDrawEnabled;
        boolean hiddenByCameraCircle;
        boolean hasRuntimeSnapshot;
        boolean originalLayoutCaptured;
        boolean originalMarginsCaptured;
        int originalLayoutWidth = Integer.MIN_VALUE;
        int originalLayoutHeight = Integer.MIN_VALUE;
        int originalMarginStart = Integer.MIN_VALUE;
        int originalMarginEnd = Integer.MIN_VALUE;
        int originalLeftMargin = Integer.MIN_VALUE;
        int originalTopMargin = Integer.MIN_VALUE;
        int originalRightMargin = Integer.MIN_VALUE;
        int originalBottomMargin = Integer.MIN_VALUE;
        int level;
        boolean pluggedIn;
        boolean charging;
        boolean quickCharging;
        boolean showBolt;
        int tintColor = Color.BLACK;
        int textColor = Color.WHITE;
    }

    private static final class TelephonyDisplayInfoState {
        volatile int subId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        int networkType = Integer.MIN_VALUE;
        int overrideNetworkType = Integer.MIN_VALUE;
    }

    private static final class SignalLevelSubState {
        volatile int subId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        volatile int level = -1;
        volatile String lastSource = "";
        volatile long lastUpdateElapsedRealtime;
    }

    private static final class SignalViewState {
        volatile int subId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    }

    public static final class MBackConfigSnapshot {
        public final boolean enabled;
        public final boolean mbackLongTouchIntentEnabled;
        public final int mbackLongTouchAction;
        public final String mbackLongTouchIntentUri;
        public final boolean mbackNavBarTransparent;
        public final boolean mbackHidePill;
        public final int mbackInsetSize;
        public final int mbackNavBarHeight;
        public final int mbackPillLength;
        public final int mbackPillThickness;
        public final boolean mbackPillInteractionSyncEnabled;

        private MBackConfigSnapshot(ModuleConfig config) {
            enabled = config != null && config.enabled;
            mbackLongTouchIntentEnabled = config != null && config.mbackLongTouchIntentEnabled;
            mbackLongTouchAction = config == null
                    ? SettingsStore.DEFAULT_MBACK_LONG_TOUCH_ACTION
                    : config.mbackLongTouchAction;
            mbackLongTouchIntentUri = config == null ? "" : config.mbackLongTouchIntentUri;
            boolean navigationEnabled = config != null && config.mbackNavigationEnabled;
            mbackNavBarTransparent = navigationEnabled && config.mbackNavBarTransparent;
            mbackHidePill = navigationEnabled && config.mbackHidePill;
            mbackInsetSize = navigationEnabled && config != null ? config.mbackInsetSize : -1;
            mbackNavBarHeight = navigationEnabled && config != null ? config.mbackNavBarHeight : -1;
            mbackPillLength = navigationEnabled && config != null ? config.mbackPillLength : -1;
            mbackPillThickness = navigationEnabled && config != null ? config.mbackPillThickness : -1;
            mbackPillInteractionSyncEnabled = navigationEnabled
                    && config.mbackPillInteractionSyncEnabled;
        }
    }

    public static final class WindowModeSideGestureConfigSnapshot {
        public final boolean enabled;
        public final boolean sideGestureEnabled;
        public final boolean sideGesturePrewarmEnabled;
        public final boolean hoverFullscreenEnabled;
        public final int hoverFullscreenTimeoutMs;
        public final boolean twoRingLauncherEnabled;
        public final int twoRingOuterAppCount;
        public final int twoRingInnerAppCount;
        public final int twoRingInnerIconScalePercent;
        public final int twoRingInnerRadiusPercent;
        public final boolean recentInnerRingEnabled;
        public final int recentInnerRingAppCount;
        public final int recentInnerRingIconScalePercent;
        public final int recentInnerRingRadiusPercent;

        private WindowModeSideGestureConfigSnapshot(ModuleConfig config) {
            enabled = config != null && config.enabled;
            sideGestureEnabled = enabled && config.assistantGestureEnabled
                    && config.windowModeSideGestureEnabled;
            sideGesturePrewarmEnabled = config != null
                    && config.windowModeCustomizationEnabled
                    && config.windowModeSideGesturePrewarmEnabled;
            hoverFullscreenEnabled = config != null
                    && config.windowModeCustomizationEnabled
                    && config.windowModeHoverFullscreenEnabled;
            hoverFullscreenTimeoutMs = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS
                    : config.windowModeHoverFullscreenTimeoutMs;
            twoRingLauncherEnabled = config != null
                    && config.windowModeCustomizationEnabled
                    && config.windowModeTwoRingLauncherEnabled;
            twoRingOuterAppCount = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT
                    : config.windowModeTwoRingOuterAppCount;
            twoRingInnerAppCount = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT
                    : config.windowModeTwoRingInnerAppCount;
            twoRingInnerIconScalePercent = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT
                    : config.windowModeTwoRingInnerIconScalePercent;
            twoRingInnerRadiusPercent = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT
                    : config.windowModeTwoRingInnerRadiusPercent;
            recentInnerRingEnabled = config != null
                    && config.windowModeCustomizationEnabled
                    && config.windowModeRecentInnerRingEnabled;
            recentInnerRingAppCount = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT
                    : config.windowModeRecentInnerRingAppCount;
            recentInnerRingIconScalePercent = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT
                    : config.windowModeRecentInnerRingIconScalePercent;
            recentInnerRingRadiusPercent = config == null
                    ? SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT
                    : config.windowModeRecentInnerRingRadiusPercent;
        }
    }

    public static final class ImeConfigSnapshot {
        public final boolean enabled;
        public final boolean imeToolbarEnabled;
        public final boolean imeReplaceOriginalControlBar;
        public final boolean imeControlBarExpansionEnabled;
        public final boolean imeVerificationCodeAutoCopyEnabled;
        public final String imeControlBarButtonSlots;
        public final String imeControlBarTextSlots;
        public final int imeControlBarIconScalePercent;
        public final int imeControlBarIconAlphaPercent;
        public final int imeControlBarYOffsetTenthDp;

        private ImeConfigSnapshot(ModuleConfig config) {
            enabled = config != null && config.enabled;
            imeToolbarEnabled = config != null && config.imeToolbarEnabled;
            imeReplaceOriginalControlBar = config != null && config.imeReplaceOriginalControlBar;
            imeControlBarExpansionEnabled = config != null
                    && config.imeControlBarExpansionEnabled;
            imeVerificationCodeAutoCopyEnabled = config != null
                    && config.imeVerificationCodeAutoCopyEnabled;
            imeControlBarButtonSlots = config == null
                    ? SettingsStore.DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS
                    : config.imeControlBarButtonSlots;
            imeControlBarTextSlots = config == null
                    ? SettingsStore.DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS
                    : config.imeControlBarTextSlots;
            imeControlBarIconScalePercent = config == null
                    ? SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_SCALE_PERCENT
                    : config.imeControlBarIconScalePercent;
            imeControlBarIconAlphaPercent = config == null
                    ? SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_ALPHA_PERCENT
                    : config.imeControlBarIconAlphaPercent;
            imeControlBarYOffsetTenthDp = config == null
                    ? SettingsStore.DEFAULT_IME_CONTROL_BAR_Y_OFFSET_DP * 10
                    : config.imeControlBarYOffsetTenthDp;
        }
    }

    public static final class ClockConfigSnapshot {
        public final boolean enabled;
        public final String clockCustomFormat;
        public final boolean controlCenterClockSecondsEnabled;
        public final int clockFontWeight;
        public final float clockAndCarrierTextScale;
        public final int clockRightPaddingOffsetPx;
        public final boolean lockscreenCanvasClockEnabled;
        public final boolean clockDetailPopupEnabled;
        public final boolean clockDetailLunarDateEnabled;
        public final boolean clockDetailActionGridEnabled;
        public final String clockDetailActionGridItemsJson;
        public final String clockDetailAssistantActionCacheJson;

        private ClockConfigSnapshot(ModuleConfig config, Context context) {
            enabled = config != null && config.enabled;
            clockCustomFormat = config == null ? "" : config.clockCustomFormat;
            controlCenterClockSecondsEnabled = enabled && config.controlCenterClockSecondsEnabled;
            clockFontWeight = resolveClockFontWeight(config);
            clockAndCarrierTextScale = enabled ? resolveClockAndCarrierTextScale(config) : 1f;
            clockRightPaddingOffsetPx = enabled && config != null
                    ? Math.round(SettingsStore.positionOffsetTenthDpToPx(
                            context,
                            config.clockRightPaddingOffsetTenthDp))
                    : 0;
            lockscreenCanvasClockEnabled = enabled
                    && config != null
                    && config.lockscreenCanvasClockEnabled;
            clockDetailPopupEnabled = enabled
                    && config != null
                    && config.clockDetailPopupEnabled;
            clockDetailLunarDateEnabled = enabled
                    && config != null
                    && config.clockDetailLunarDateEnabled;
            clockDetailActionGridEnabled = enabled
                    && config != null
                    && config.clockDetailActionGridEnabled;
            clockDetailActionGridItemsJson = config == null
                    ? SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ITEMS_JSON
                    : config.clockDetailActionGridItemsJson;
            clockDetailAssistantActionCacheJson = config == null
                    ? SettingsStore.DEFAULT_CLOCK_DETAIL_ASSISTANT_ACTION_CACHE_JSON
                    : config.clockDetailAssistantActionCacheJson;
        }
    }

    public static final class NotificationConfigSnapshot {
        private final ModuleConfig source;
        public final boolean enabled;
        public final boolean notificationAppIconEnabled;
        public final boolean anipIconEnabled;
        public final String anipIconMode;
        public final int anipIconColorMode;
        public final int notificationAppIconSizeDp;
        public final int notificationAppIconPaddingDp;
        public final boolean notificationCardCornerRadiusEnabled;
        public final int notificationCardCornerRadiusDp;
        public final boolean notificationSystemBlurOnlyEnabled;
        public final int notificationSystemBlurCarrierColorMode;
        public final int notificationSystemBlurLightColor;
        public final int notificationSystemBlurDarkColor;
        public final boolean notificationTextFollowStatusBarEnabled;

        private NotificationConfigSnapshot(ModuleConfig config) {
            source = config;
            enabled = config != null && config.enabled;
            notificationAppIconEnabled = config != null && config.notificationAppIconEnabled;
            // ANIP only ever replaces the desktop-icon fallback, so it needs that feature enabled and
            // the user's opt-in as well.
            anipIconEnabled = enabled
                    && config != null
                    && config.notificationAppIconEnabled
                    && config.anipIconEnabled;
            anipIconMode = config == null
                    ? SettingsStore.DEFAULT_ANIP_ICON_MODE
                    : config.anipOverrides();
            anipIconColorMode = config == null
                    ? SettingsStore.DEFAULT_ANIP_ICON_COLOR_MODE
                    : config.anipIconColorMode;
            notificationAppIconSizeDp = config == null ? 0 : config.notificationAppIconSizeDp;
            notificationAppIconPaddingDp = config == null ? 0 : config.notificationAppIconPaddingDp;
            notificationCardCornerRadiusEnabled = enabled
                    && config != null
                    && config.notificationCardCornerRadiusEnabled;
            notificationCardCornerRadiusDp = config == null
                    ? SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_DP
                    : config.notificationCardCornerRadiusDp;
            notificationSystemBlurOnlyEnabled = enabled
                    && config != null
                    && config.notificationSystemBlurOnlyEnabled;
            notificationSystemBlurCarrierColorMode = config == null
                    ? SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE
                    : config.notificationSystemBlurCarrierColorMode;
            Integer lightColor = config == null
                    ? null
                    : SettingsStore.parseColorString(config.notificationSystemBlurLightColor);
            Integer darkColor = config == null
                    ? null
                    : SettingsStore.parseColorString(config.notificationSystemBlurDarkColor);
            notificationSystemBlurLightColor = lightColor == null
                    ? SettingsStore.parseColorString(SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR)
                    : lightColor;
            notificationSystemBlurDarkColor = darkColor == null
                    ? SettingsStore.parseColorString(SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR)
                    : darkColor;
            notificationTextFollowStatusBarEnabled = notificationSystemBlurOnlyEnabled
                    && config.notificationTextFollowStatusBarEnabled;
        }
    }

    public static final class LauncherRecentsConfigSnapshot {
        public final boolean enabled;
        public final boolean launcherIosStackRecentsEnabled;
        public final boolean launcherIosStackRecentsBlurEnabled;
        public final boolean launcherIosStackRecentsShadowEnabled;
        public final boolean launcherIosStackRecentsClearAllButtonEnabled;
        public final boolean launcherRecentsCardCornerRadiusEnabled;
        public final int launcherRecentsCardCornerRadiusDp;
        public final boolean launcherStackCurrentAppCentered;
        public final float stackRightVisibleRatio;
        public final float stackLeftMoveRatio;
        public final float stackLeftRestInsetRatio;
        public final float stackMinScale;
        public final float stackScaleCurveX1;
        public final float stackScaleCurveY1;
        public final float stackScaleCurveX2;
        public final float stackScaleCurveY2;
        public final float maxStackLayers;
        public final float stackEntryLiftRatio;
        public final float stackEntryInitialSpreadRatio;
        public final float stackReleaseInitialSpreadRatio;
        public final int desktopEntryVisibleCount;
        public final int desktopEntryAnchorIndex;
        public final long gestureStackReleaseDurationMs;
        public final int stackStableVisibleRadius;
        public final int stackEntryLightRadius;
        public final int stackGestureReleaseCoreRadius;
        public final int stackAppFlowLightRadius;
        public final float stackRightBaseSpeedupRatio;
        public final float stackRightSpeedupRatio;
        public final float stackHorizontalDragResistance;
        public final float stackHorizontalPageThreshold;
        public final int stackHorizontalFlingVelocityDp;
        public final int stackHorizontalSnapDurationMs;
        public final float blankTapHomeExitScaleDelta;
        public final float blankTapHomeExitExtraTravelRatio;
        public final float taskLaunchSiblingExitExtraWidthRatio;
        public final long stackDismissSuccessAnimMs;
        public final long stackDismissCancelAnimMs;
        public final long stackDismissRelayoutAnimMs;
        public final float stackDismissDragRelayoutMaxProgress;
        public final float stackDismissSecondaryDominance;
        public final float stackDismissMinFlingVelocity;
        public final int stackMenuPullThresholdDp;
        public final int stackContentMaxBlurDp;
        public final int stackShadowElevationDp;
        public final float stackContentBlurStartAlpha;
        public final float stackLeftFadeDistanceRatio;
        public final float stackTitleFadeDistanceMultiplier;
        public final float stackLeftReleaseAlphaThreshold;

        private LauncherRecentsConfigSnapshot(ModuleConfig config) {
            enabled = config != null && config.enabled;
            launcherIosStackRecentsEnabled = enabled
                    && config != null
                    && config.launcherIosStackRecentsEnabled;
            launcherIosStackRecentsBlurEnabled = launcherIosStackRecentsEnabled
                    && config.launcherIosStackRecentsBlurEnabled;
            launcherIosStackRecentsShadowEnabled = launcherIosStackRecentsEnabled
                    && config.launcherIosStackRecentsShadowEnabled;
            launcherIosStackRecentsClearAllButtonEnabled = launcherIosStackRecentsEnabled
                    && config.launcherIosStackRecentsClearAllButtonEnabled;
            launcherRecentsCardCornerRadiusEnabled = enabled
                    && config != null
                    && config.launcherRecentsCardCornerRadiusEnabled;
            launcherRecentsCardCornerRadiusDp = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP
                    : config.launcherRecentsCardCornerRadiusDp;
            launcherStackCurrentAppCentered = launcherIosStackRecentsEnabled
                    && config.launcherStackCurrentAppCentered;
            stackRightVisibleRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT,
                    c -> c.launcherStackRightVisiblePercent);
            stackLeftMoveRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_MOVE_PERCENT,
                    c -> c.launcherStackLeftMovePercent);
            stackLeftRestInsetRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT,
                    c -> c.launcherStackLeftRestInsetPercent);
            stackMinScale = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_MIN_SCALE_PERCENT,
                    c -> c.launcherStackMinScalePercent);
            stackScaleCurveX1 = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X1_PERCENT,
                    c -> c.launcherStackScaleCurveX1Percent);
            stackScaleCurveY1 = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y1_PERCENT,
                    c -> c.launcherStackScaleCurveY1Percent);
            stackScaleCurveX2 = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_X2_PERCENT,
                    c -> c.launcherStackScaleCurveX2Percent);
            stackScaleCurveY2 = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_SCALE_CURVE_Y2_PERCENT,
                    c -> c.launcherStackScaleCurveY2Percent);
            maxStackLayers = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_MAX_LAYERS
                    : config.launcherStackMaxLayers;
            stackEntryLiftRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_ENTRY_LIFT_PERCENT,
                    c -> c.launcherStackEntryLiftPercent);
            stackEntryInitialSpreadRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT,
                    c -> c.launcherStackEntryInitialSpreadPercent);
            stackReleaseInitialSpreadRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT,
                    c -> c.launcherStackReleaseInitialSpreadPercent);
            desktopEntryVisibleCount = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT
                    : config.launcherStackDesktopEntryVisibleCount;
            desktopEntryAnchorIndex = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX
                    : config.launcherStackDesktopEntryAnchorIndex;
            gestureStackReleaseDurationMs = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS
                    : config.launcherStackGestureReleaseDurationMs;
            stackStableVisibleRadius = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS
                    : config.launcherStackStableVisibleRadius;
            stackEntryLightRadius = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS
                    : config.launcherStackEntryLightRadius;
            stackGestureReleaseCoreRadius = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS
                    : config.launcherStackGestureReleaseCoreRadius;
            stackAppFlowLightRadius = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS
                    : config.launcherStackAppFlowLightRadius;
            stackRightBaseSpeedupRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT,
                    c -> c.launcherStackRightBaseSpeedupPercent);
            stackRightSpeedupRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT,
                    c -> c.launcherStackRightSpeedupPercent);
            stackHorizontalDragResistance = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT,
                    c -> c.launcherStackHorizontalDragResistancePercent);
            stackHorizontalPageThreshold = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT,
                    c -> c.launcherStackHorizontalPageThresholdPercent);
            stackHorizontalFlingVelocityDp = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP
                    : config.launcherStackHorizontalFlingVelocityDp;
            stackHorizontalSnapDurationMs = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS
                    : config.launcherStackHorizontalSnapDurationMs;
            blankTapHomeExitScaleDelta = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT,
                    c -> c.launcherStackBlankExitScaleDeltaPercent);
            blankTapHomeExitExtraTravelRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT,
                    c -> c.launcherStackBlankExitExtraTravelPercent);
            taskLaunchSiblingExitExtraWidthRatio = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT,
                    c -> c.launcherStackTaskLaunchExtraWidthPercent);
            stackDismissSuccessAnimMs = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS
                    : config.launcherStackDismissSuccessAnimMs;
            stackDismissCancelAnimMs = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS
                    : config.launcherStackDismissCancelAnimMs;
            stackDismissRelayoutAnimMs = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS
                    : config.launcherStackDismissRelayoutAnimMs;
            stackDismissDragRelayoutMaxProgress = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT,
                    c -> c.launcherStackDismissDragRelayoutMaxPercent);
            stackDismissSecondaryDominance = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT,
                    c -> c.launcherStackDismissSecondaryDominancePercent);
            stackDismissMinFlingVelocity = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY
                    : config.launcherStackDismissMinFlingVelocity;
            stackMenuPullThresholdDp = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP
                    : config.launcherStackMenuPullThresholdDp;
            stackContentMaxBlurDp = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP
                    : config.launcherStackContentMaxBlurDp;
            stackShadowElevationDp = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_STACK_SHADOW_ELEVATION_DP
                    : config.launcherStackShadowElevationDp;
            stackContentBlurStartAlpha = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT,
                    c -> c.launcherStackContentBlurStartAlphaPercent);
            stackLeftFadeDistanceRatio = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT,
                    c -> c.launcherStackLeftFadeDistancePercent);
            stackTitleFadeDistanceMultiplier = percent(config,
                    SettingsStore.DEFAULT_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT,
                    c -> c.launcherStackTitleFadeDistancePercent);
            stackLeftReleaseAlphaThreshold = percent(config, SettingsStore.DEFAULT_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT,
                    c -> c.launcherStackLeftReleaseAlphaThresholdPercent);
        }

        private static float percent(ModuleConfig config, int defaultValue, StackPercentReader reader) {
            return (config == null ? defaultValue : reader.read(config)) / 100f;
        }
    }

    private interface StackPercentReader {
        int read(ModuleConfig config);
    }

    public static final class LauncherAppearanceConfigSnapshot {
        public final boolean enabled;
        public final boolean launcherPageIndicatorSwipeEnabled;
        public final boolean launcherAicyEntryEnabled;
        public final String launcherAicyEntryText;
        public final String launcherAicyEntryTarget;
        public final boolean launcherFolderBgColorEnabled;
        public final int launcherFolderBgColor;

        private LauncherAppearanceConfigSnapshot(ModuleConfig config) {
            enabled = config != null && config.enabled;
            launcherPageIndicatorSwipeEnabled = enabled && config.launcherPageIndicatorSwipeEnabled;
            launcherAicyEntryEnabled = enabled && config.launcherAicyEntryEnabled;
            launcherAicyEntryText = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TEXT
                    : config.launcherAicyEntryText;
            launcherAicyEntryTarget = config == null
                    ? SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TARGET
                    : config.launcherAicyEntryTarget;
            Integer color = config == null ? null : SettingsStore.parseColorString(config.launcherFolderBgColor);
            launcherFolderBgColorEnabled = enabled && color != null;
            launcherFolderBgColor = color == null ? 0 : color;
        }
    }

    private static final class MergedSignalLevels {
        volatile int primaryLevel = -1;
        volatile int secondaryLevel = -1;
    }

    private static final class MobileTypeSubState {
        volatile int networkType = Integer.MIN_VALUE;
        volatile int overrideNetworkType = Integer.MIN_VALUE;
        volatile int nrState = Integer.MIN_VALUE;
        volatile String nrCaState = "";
        volatile String flymeIconGroup = "";
    }

}
