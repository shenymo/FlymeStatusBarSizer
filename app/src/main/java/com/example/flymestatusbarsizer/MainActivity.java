package com.example.flymestatusbarsizer;

import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.config.SideGestureTargetStore;
import com.example.flymestatusbarsizer.config.RemoteSettingsSync;
import com.example.flymestatusbarsizer.config.ConfigBackup;
import com.example.flymestatusbarsizer.feature.clock.ClockDetailActionGridEditor;
import com.example.flymestatusbarsizer.feature.clock.ClockExpressionEditor;
import com.example.flymestatusbarsizer.feature.ime.ImeToolbarEditor;
import com.example.flymestatusbarsizer.feature.launcher.organizer.LauncherOrganizerPage;
import com.example.flymestatusbarsizer.feature.launcher.organizer.LauncherUsageSortPage;
import com.example.flymestatusbarsizer.feature.onemind.OneMindHookPointDetector;
import com.example.flymestatusbarsizer.status.ModuleStatusReader;
import com.example.flymestatusbarsizer.ui.AboutPageController;
import com.example.flymestatusbarsizer.ui.AdvancedDebugPageController;
import com.example.flymestatusbarsizer.ui.ConfigFeatureSelectionDialog;
import com.example.flymestatusbarsizer.ui.HomePageController;
import com.example.flymestatusbarsizer.ui.IconsBatteryPageController;
import com.example.flymestatusbarsizer.ui.LauncherStackParamsPageController;
import com.example.flymestatusbarsizer.ui.ModuleStatusPageController;
import com.example.flymestatusbarsizer.ui.NotificationArchivePageController;
import com.example.flymestatusbarsizer.ui.NotificationArchiveExportPageController;
import com.example.flymestatusbarsizer.ui.PageViewUtils;
import com.example.flymestatusbarsizer.ui.PositionTuningPageController;
import com.example.flymestatusbarsizer.ui.RestartTarget;
import com.example.flymestatusbarsizer.ui.SettingsCardFactory;
import com.example.flymestatusbarsizer.ui.SettingsUiFactory;
import com.example.flymestatusbarsizer.ui.SideGestureSettingsPageController;
import com.example.flymestatusbarsizer.ui.SideGestureZoneOverlay;
import com.example.flymestatusbarsizer.ui.SystemAppearancePageController;
import com.example.flymestatusbarsizer.ui.SystemInteractionPageController;
import com.example.flymestatusbarsizer.ui.TelephonyDebugPageController;
import com.example.flymestatusbarsizer.ui.TimeNetworkPageController;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.ReleaseUpdateChecker;

import android.app.Activity;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import android.widget.CompoundButton;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private static final String PREF_LONG_PRESS_HELP_HINT_SHOWN =
            "ui_long_press_help_hint_shown";
    private static final String STATE_CURRENT_PAGE = "state_current_page";
    private static final String STATE_NAVIGATION_STACK = "state_navigation_stack";
    private static final String STATE_HOME_SEARCH_EXPANDED = "state_home_search_expanded";
    private static final String STATE_PENDING_EXPORT_FEATURES = "state_pending_export_features";
    private static final Pattern SEARCH_TEXT_PATTERN = Pattern.compile("[^\\p{L}\\p{N}]");
    private static final int REQUEST_EXPORT_CONFIG = 1001;
    private static final int REQUEST_IMPORT_CONFIG = 1002;

    private static final int MENU_ABOUT = 1;
    public static final String IME_CONTROL_BAR_DRAG_LABEL = "ime_control_bar_button";
    public static final int IME_CONTROL_BAR_POOL_ROW_ITEM_COUNT = 3;
    private static final String PACKAGE_CARLINK = "com.upuphone.carlink";
    private static final String CARLINK_APP_MANAGER =
            "com.upuphone.carlink.settings.activity.AppManaActivity";
    private static final long SYSTEM_UI_RESTART_DELAY_MS = 600L;
    private static final long MODULE_STATUS_REFRESH_INTERVAL_MS = 10_000L;
    private static final long MODULE_STATUS_POST_RESTART_DELAY_MS = 2_000L;
    private static final String GITHUB_URL = "https://github.com/shenymo/FlymeStatusBarSizer";
    private static final String QQ_GROUP_URL = "https://qun.qq.com/universal-share/share?ac=1&authKey=WuaHYIEHdI6Y%2Fvn7SvcFMtyuUX%2Bwp%2FMedY0eMgPLq9Bbrz%2FPMRsiIgDttNOMbPWW&busi_data=eyJncm91cENvZGUiOiIxMTAyMTM4MzgxIiwidG9rZW4iOiJIb1hmV2xvaVUxWFk2YjAyOXl5MmIwelljU3A5bFRYejQrb3JtUlJwOXRMK1BLU3pnWWRaSG9VdHZ4M3Fld2xqIiwidWluIjoiMjI4OTU3MTk5MCJ9&data=O3ClX619ry0x93elARpxRoHiwSavPU_N00zhT1jj5d_rR0feICi-g7gudqIpU6sbrKtr1_CCPBpNQ-APojGliw&svctype=4&tempid=h5_group_info";
    private static final String QQ_GROUP_NUMBER = "1102138381";
    private static final String QQ_CHANNEL_URL = "https://pd.qq.com/s/ga4i8vkbn?b=9";
    public static final Pattern CLOCK_EXPRESSION_TOKEN_PATTERN = Pattern.compile("\\{([A-Za-z0-9_]+)\\}");
    static final String[][] CLOCK_EXPRESSION_TOKEN_ROWS = {
            {"HH", "H", "hh", "h"},
            {"mm", "ss", "ampm", "period"},
            {"week", "week_short", "week_1"},
            {"branch", "branch_alias"}
    };
    private static final int POSITION_OFFSET_MIN_DP = -24;
    private static final int POSITION_OFFSET_MAX_DP = 24;
    private static final int POSITION_OFFSET_MIN_TENTH_DP = POSITION_OFFSET_MIN_DP * 10;
    private static final int POSITION_OFFSET_MAX_TENTH_DP = POSITION_OFFSET_MAX_DP * 10;
    private static final String[] POSITION_TUNING_KEYS = {
            SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP,
            SettingsStore.KEY_BATTERY_ICON_Y_OFFSET_DP,
            SettingsStore.KEY_BATTERY_BOLT_Y_OFFSET_DP,
            SettingsStore.KEY_SIGNAL_SINGLE_Y_OFFSET_DP,
            SettingsStore.KEY_SIGNAL_BADGE_Y_OFFSET_DP,
            SettingsStore.KEY_SIGNAL_DUAL_Y_OFFSET_DP,
            SettingsStore.KEY_WIFI_Y_OFFSET_DP
    };

    private SharedPreferences prefs;
    private int colorBackground;
    private int colorSurface;
    private int colorSurfaceSoft;
    private int colorSurfaceStrong;
    private int colorFeatureSurface;
    private int colorFeatureStroke;
    private int colorText;
    private int colorSubtext;
    private int colorPrimary;
    private int colorPrimaryContainer;
    private int colorPrimaryDeep;
    private int colorStroke;
    private final ArrayList<PositionOffsetSliderBinding> positionTuningSliderBindings = new ArrayList<>();
    private final HashMap<String, Integer> pendingIntSliderValues = new HashMap<>();
    private final HashMap<String, Integer> pendingPositionOffsetValues = new HashMap<>();
    private View topBar;
    private ImageButton backButtonView;
    private ImageButton moreButtonView;
    private TextView topBarEyebrowView;
    private TextView topBarTitleView;
    private TextView topBarSubtitleView;
    private FrameLayout pageHostView;
    private OnBackInvokedCallback systemBackCallback;
    private boolean systemBackCallbackRegistered;
    private final Map<Page, View> pageViews = new LinkedHashMap<>();
    private final ArrayDeque<Page> navigationStack = new ArrayDeque<>();
    private Page currentPage = Page.HOME;
    private int pageTransitionGeneration;
    private View searchHighlightedView;
    private Drawable searchPreviousForeground;
    private final Runnable searchHighlightReset = this::clearSearchHighlight;
    private Runnable refreshSearchResults;
    private boolean homeSearchExpanded;
    private EditText homeSearchInput;
    private Runnable closeHomeSearch;
    private LinearLayout restartCardContent;
    private BottomSheetDialog quickRestartSheet;
    private View homeModuleCard;
    private View moduleStatusCard;
    private Consumer<ModuleStatusReader.Snapshot> moduleStatusDetailsRenderer;
    private ModuleStatusReader.Snapshot latestModuleStatus;
    private final Handler scopeHandler = new Handler(Looper.getMainLooper());
    private final Runnable scopeServiceListener = () -> scopeHandler.post(this::refreshRestartScope);
    private boolean scopeRefreshActive;
    private boolean scopeLoaded;
    private int scopeRefreshGeneration;
    private Set<String> latestEnabledScope;
    private int moduleStatusGeneration;
    private final Runnable moduleStatusRefreshRunnable = () -> requestModuleStatus(latestEnabledScope);
    private boolean batchRestartRunning;
    private boolean moduleProcessRestartRunning;
    private final ClockExpressionEditor clockExpressionEditor = new ClockExpressionEditor(this);
    private final ClockDetailActionGridEditor clockDetailActionGridEditor =
            new ClockDetailActionGridEditor(this);
    private final ImeToolbarEditor imeToolbarEditor = new ImeToolbarEditor(this);
    private final SettingsCardFactory settingsCardFactory = new SettingsCardFactory(this);
    private final SettingsUiFactory settingsUiFactory = new SettingsUiFactory(this);
    private boolean updateCheckStarted;
    private boolean updateCheckRunning;
    private SideGestureZoneOverlay sideGestureZoneOverlay;
    private Runnable sideGestureActionsChangedListener;
    private ModuleConfig.WorkspaceRegistration workspaceRegistration;
    private final Map<String, Integer> assistantGestureZoneDraft = new HashMap<>();
    private boolean keepAssistantGestureZoneDraft;
    private final Set<ConfigBackup.Feature> pendingExportFeatures = new LinkedHashSet<>();

    public enum Page {
        HOME(0, 0, 0, false),
        MODULE_STATUS(R.string.core_page_module_status_title, 0, 0, false),
        ICONS_BATTERY(R.string.core_page_icons_battery_title, R.string.core_page_icons_battery_subtitle, 0, true),
        TIME_NETWORK(R.string.core_page_time_network_title, R.string.core_page_time_network_subtitle, 0, true),
        SYSTEM_APPEARANCE(R.string.core_page_system_appearance_title, R.string.core_page_system_appearance_subtitle, 0, true),
        SYSTEM_INTERACTION(R.string.core_page_system_interaction_title, R.string.core_page_system_interaction_subtitle, 0, true),
        CORNER_GESTURE_SETTINGS(R.string.core_page_corner_gesture_title, R.string.core_page_corner_gesture_subtitle, 0, false),
        SIDE_GESTURE_SETTINGS(R.string.core_page_side_gesture_title, R.string.core_page_side_gesture_subtitle, 0, false),
        SIDE_BACK_ARROW_SETTINGS(R.string.core_page_side_back_arrow_title, R.string.core_page_side_back_arrow_subtitle, 0, false),
        SIDE_GESTURE_ZONE_APPEARANCE_SETTINGS(R.string.core_page_side_gesture_zone_appearance_title,
                R.string.core_page_side_gesture_zone_appearance_subtitle, 0, false),
        ADVANCED_DEBUG(R.string.core_page_advanced_debug_title, R.string.core_page_advanced_debug_subtitle, 0, true),
        NOTIFICATION_ARCHIVE(R.string.core_page_notification_archive_title, 0, 0, false),
        NOTIFICATION_EXPORT(R.string.core_page_notification_export_title, 0, 0, false),
        ABOUT(R.string.core_page_about_title, 0, 0, false),
        ABOUT_DETAILS(R.string.core_page_about_details_title, 0, 0, false),
        DONATION(R.string.core_page_donation_title, 0, 0, false),
        POSITION_TUNING(R.string.core_page_position_tuning_title, R.string.core_page_position_tuning_subtitle, 0, true),
        CAMERA_CIRCLE_POSITION(R.string.core_page_camera_circle_position_title,
                R.string.core_page_camera_circle_position_subtitle, 0, true),
        LAUNCHER_STACK_PARAMS(R.string.core_page_launcher_stack_params_title,
                R.string.core_page_launcher_stack_params_subtitle, 0, true),
        LAUNCHER_ORGANIZER(R.string.core_appearance_ai_organizer_title,
                R.string.core_page_launcher_organizer_subtitle, 0, true),
        LAUNCHER_ORGANIZER_AI_SETTINGS(R.string.core_page_launcher_organizer_ai_settings_title,
                R.string.core_page_launcher_organizer_ai_settings_subtitle, 0, false),
        LAUNCHER_USAGE_SORT(R.string.core_appearance_usage_sort_title,
                R.string.core_page_launcher_usage_sort_subtitle, 0, true),
        TELEPHONY_DEBUG(R.string.core_page_telephony_debug_title,
                R.string.core_page_telephony_debug_subtitle, 0, true);

        private final int titleRes;
        private final int subtitleRes;
        private final int eyebrowRes;
        final boolean showMore;

        Page(int titleRes, int subtitleRes, int eyebrowRes, boolean showMore) {
            this.titleRes = titleRes;
            this.subtitleRes = subtitleRes;
            this.eyebrowRes = eyebrowRes;
            this.showMore = showMore;
        }

        public String title() {
            return titleRes == 0 ? null : I18n.get(titleRes);
        }

        public String subtitle() {
            return subtitleRes == 0 ? null : I18n.get(subtitleRes);
        }

        public String eyebrow() {
            return eyebrowRes == 0 ? null : I18n.get(eyebrowRes);
        }
    }

    interface PageBinder {
        void bind(MainActivity activity, LinearLayout root);
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(I18n.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Page restoredPage = restorePage(savedInstanceState);
        restoreNavigationStack(savedInstanceState);
        restorePendingExportFeatures(savedInstanceState);
        homeSearchExpanded = savedInstanceState != null
                && savedInstanceState.getBoolean(STATE_HOME_SEARCH_EXPANDED, false);
        prefs = SettingsStore.prefs(this);
        SettingsStore.prepareRemoteSync(this);
        workspaceRegistration = ModuleConfig.readWorkspaceRegistration(prefs);
        initPalette();
        configureSystemBars();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        setContentView(R.layout.activity_main);
        bindHostViews();
        bindPages();
        showPage(restoredPage);
        checkForUpdates(false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(STATE_CURRENT_PAGE, currentPage.name());
        outState.putBoolean(STATE_HOME_SEARCH_EXPANDED, homeSearchExpanded);
        ArrayList<String> stack = new ArrayList<>(navigationStack.size());
        for (Page page : navigationStack) {
            stack.add(page.name());
        }
        outState.putStringArrayList(STATE_NAVIGATION_STACK, stack);
        if (!pendingExportFeatures.isEmpty()) {
            ArrayList<String> exportFeatures = new ArrayList<>(pendingExportFeatures.size());
            for (ConfigBackup.Feature feature : pendingExportFeatures) {
                exportFeatures.add(feature.name());
            }
            outState.putStringArrayList(STATE_PENDING_EXPORT_FEATURES, exportFeatures);
        }
        super.onSaveInstanceState(outState);
    }

    private void restorePendingExportFeatures(Bundle savedInstanceState) {
        ArrayList<String> names = savedInstanceState == null ? null
                : savedInstanceState.getStringArrayList(STATE_PENDING_EXPORT_FEATURES);
        if (names == null) {
            return;
        }
        for (ConfigBackup.Feature feature : ConfigBackup.Feature.values()) {
            if (names.contains(feature.name())) {
                pendingExportFeatures.add(feature);
            }
        }
    }

    private Page restorePage(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return Page.HOME;
        }
        String name = savedInstanceState.getString(STATE_CURRENT_PAGE);
        if (name == null) {
            return Page.HOME;
        }
        try {
            return Page.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return Page.HOME;
        }
    }

    private void restoreNavigationStack(Bundle savedInstanceState) {
        navigationStack.clear();
        if (savedInstanceState == null) {
            return;
        }
        ArrayList<String> stack = savedInstanceState.getStringArrayList(STATE_NAVIGATION_STACK);
        if (stack == null) {
            return;
        }
        for (int i = stack.size() - 1; i >= 0; i--) {
            try {
                navigationStack.push(Page.valueOf(stack.get(i)));
            } catch (IllegalArgumentException ignored) {
                // Ignore pages removed by a newer module version.
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        scopeRefreshActive = true;
        RemoteSettingsSync.addServiceListener(scopeServiceListener);
        refreshRestartScope();
        if (currentPage == Page.NOTIFICATION_ARCHIVE) {
            NotificationArchivePageController.refresh(pageViews.get(Page.NOTIFICATION_ARCHIVE));
        }
    }

    @Override
    protected void onPause() {
        scopeRefreshActive = false;
        scopeRefreshGeneration++;
        cancelModuleStatusRefresh();
        RemoteSettingsSync.removeServiceListener(scopeServiceListener);
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (handleBackNavigation()) {
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        scopeRefreshActive = false;
        scopeRefreshGeneration++;
        cancelModuleStatusRefresh();
        RemoteSettingsSync.removeServiceListener(scopeServiceListener);
        clearSearchHighlight();
        unregisterSystemBackCallback();
        if (quickRestartSheet != null) {
            quickRestartSheet.dismiss();
            quickRestartSheet = null;
        }
        restartCardContent = null;
        if (sideGestureZoneOverlay != null) sideGestureZoneOverlay.close(false);
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            if (requestCode == REQUEST_EXPORT_CONFIG) {
                pendingExportFeatures.clear();
            }
            return;
        }
        Uri uri = data.getData();
        if (com.example.flymestatusbarsizer.feature.assistant.AssistantBackgroundSettings.onResult(
                this, requestCode, uri)) return;
        if (requestCode == REQUEST_EXPORT_CONFIG) {
            exportConfig(uri);
        } else if (requestCode == REQUEST_IMPORT_CONFIG) {
            importConfig(uri);
        }
    }

    private void bindHostViews() {
        View mainRoot = findViewById(R.id.main_root);
        if (mainRoot != null) {
            mainRoot.setBackgroundColor(colorBackground);
            mainRoot.setOnApplyWindowInsetsListener((view, insets) -> {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                return insets;
            });
            mainRoot.requestApplyInsets();
        }
        topBar = findViewById(R.id.top_bar);
        backButtonView = findViewById(R.id.back_button);
        moreButtonView = findViewById(R.id.more_button);
        topBarEyebrowView = findViewById(R.id.top_bar_eyebrow);
        topBarTitleView = findViewById(R.id.top_bar_title);
        topBarSubtitleView = findViewById(R.id.top_bar_subtitle);
        pageHostView = findViewById(R.id.page_host);
        if (topBar != null) {
            topBar.setBackgroundColor(colorBackground);
        }
        if (pageHostView != null) {
            pageHostView.setBackgroundColor(colorBackground);
        }
        if (backButtonView != null) {
            backButtonView.setColorFilter(colorText);
        }
        if (moreButtonView != null) {
            moreButtonView.setColorFilter(colorText);
        }
        setTapClickListener(backButtonView, v -> onBackPressed());
        setTapClickListener(moreButtonView, this::showMoreMenu);
    }

    private void bindPages() {
        clearSearchHighlight();
        pageViews.clear();
        registerPage(Page.HOME, R.layout.page_home, HomePageController::bind);
        registerPage(Page.MODULE_STATUS, R.layout.page_module_status, ModuleStatusPageController::bind);
        View moduleStatusPage = pageViews.get(Page.MODULE_STATUS);
        if (moduleStatusPage != null) {
            addSearchItem(moduleStatusPage, Page.MODULE_STATUS.title(),
                    I18n.get(R.string.core_search_module_status_keywords));
        }
        registerPage(Page.ICONS_BATTERY, R.layout.page_icons_battery, IconsBatteryPageController::bind);
        registerPage(Page.TIME_NETWORK, R.layout.page_time_network, TimeNetworkPageController::bind);
        registerPage(Page.SYSTEM_APPEARANCE, R.layout.page_system_appearance,
                SystemAppearancePageController::bind);
        registerPage(Page.SYSTEM_INTERACTION, R.layout.page_system_interaction,
                SystemInteractionPageController::bind);
        registerPage(Page.SIDE_GESTURE_SETTINGS, R.layout.page_side_gesture,
                SideGestureSettingsPageController::bind);
        registerPage(Page.CORNER_GESTURE_SETTINGS, R.layout.page_side_gesture,
                com.example.flymestatusbarsizer.ui.CornerGestureSettingsPage::bind);
        registerPage(Page.SIDE_BACK_ARROW_SETTINGS, R.layout.page_side_gesture,
                (activity, root) -> root.addView(
                        settingsCardFactory.createSideBackArrowSettingsPage(), PageViewUtils.matchWrap()));
        registerPage(Page.SIDE_GESTURE_ZONE_APPEARANCE_SETTINGS, R.layout.page_side_gesture,
                (activity, root) -> root.addView(
                        settingsCardFactory.createSideGestureZoneAppearanceSettingsPage(),
                        PageViewUtils.matchWrap()));
        registerPage(Page.ADVANCED_DEBUG, R.layout.page_advanced_debug, AdvancedDebugPageController::bind);
        registerPage(Page.NOTIFICATION_ARCHIVE, R.layout.page_system_appearance,
                NotificationArchivePageController::bind);
        registerPage(Page.NOTIFICATION_EXPORT, R.layout.page_system_appearance,
                NotificationArchiveExportPageController::bind);
        registerPage(Page.ABOUT, R.layout.page_about, AboutPageController::bind);
        registerPage(Page.ABOUT_DETAILS, R.layout.page_about, AboutPageController::bindDetails);
        registerPage(Page.DONATION, R.layout.page_donation, null);
        registerPage(Page.POSITION_TUNING, R.layout.page_position_tuning, PositionTuningPageController::bind);
        registerPage(Page.CAMERA_CIRCLE_POSITION, R.layout.page_position_tuning,
                (activity, root) -> root.addView(
                        activity.createCameraCirclePositionCard(), PageViewUtils.matchWrap()));
        registerPage(Page.LAUNCHER_STACK_PARAMS, R.layout.page_launcher_stack_params,
                LauncherStackParamsPageController::bind);
        registerPage(Page.LAUNCHER_ORGANIZER, R.layout.page_system_appearance,
                LauncherOrganizerPage::bind);
        registerPage(Page.LAUNCHER_ORGANIZER_AI_SETTINGS, R.layout.page_system_appearance,
                com.example.flymestatusbarsizer.feature.launcher.organizer.LauncherOrganizerAiSettingsPage::bind);
        registerPage(Page.LAUNCHER_USAGE_SORT, R.layout.page_system_appearance,
                LauncherUsageSortPage::bind);
        registerPage(Page.TELEPHONY_DEBUG, R.layout.page_telephony_debug, TelephonyDebugPageController::bind);
    }

    private void registerPage(Page page, int layoutResId, PageBinder binder) {
        if (pageHostView == null) {
            return;
        }
        View pageView = getLayoutInflater().inflate(layoutResId, pageHostView, false);
        pageView.setBackgroundColor(colorBackground);
        LinearLayout container = pageView.findViewById(R.id.page_content);
        if (binder != null && container != null) {
            binder.bind(this, container);
        }
        pageView.setVisibility(View.GONE);
        pageHostView.addView(pageView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        pageViews.put(page, pageView);
        addSearchItem(pageView, page.title(), page.subtitle());
    }

    public void addSearchItem(View view, String title, String description) {
        if (!TextUtils.isEmpty(title)) {
            view.setTag(R.id.feature_search_metadata, new String[]{title, description});
        }
    }

    public LinearLayout addFeatureSearch(LinearLayout root, ImageButton searchButton) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(dp(28));
        card.setCardBackgroundColor(colorSurfaceStrong);
        card.setContentPadding(dp(8), 0, dp(8), 0);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setMinimumHeight(dp(52));
        card.addView(bar, matchWrap());

        ImageView collapse = new ImageView(this);
        collapse.setImageResource(R.drawable.ic_settings_back);
        collapse.setColorFilter(colorSubtext);
        collapse.setContentDescription(I18n.get(R.string.core_search_collapse_cd));
        collapse.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        collapse.setPadding(dp(10), dp(10), dp(10), dp(10));
        collapse.setBackground(roundRect(Color.TRANSPARENT, 20));
        setTapClickListener(collapse, v -> closeHomeSearch.run());
        bar.addView(collapse, new LinearLayout.LayoutParams(dp(40), dp(40)));

        EditText input = new EditText(this);
        input.setId(R.id.feature_search_input);
        input.setHint(I18n.get(R.string.core_search_settings_hint));
        input.setContentDescription(I18n.get(R.string.core_search_settings_cd));
        input.setTextSize(15);
        input.setTextColor(colorText);
        input.setHintTextColor(colorSubtext);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setBackground(null);
        input.setPadding(dp(4), dp(8), dp(8), dp(8));
        input.setMinHeight(dp(48));
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        homeSearchInput = input;
        bar.addView(input, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView clear = new TextView(this);
        clear.setText("✕");
        clear.setTextSize(16);
        clear.setTextColor(colorSubtext);
        clear.setGravity(Gravity.CENTER);
        clear.setContentDescription(I18n.get(R.string.core_search_clear_cd));
        clear.setBackground(roundRect(Color.TRANSPARENT, 20));
        clear.setVisibility(View.GONE);
        setTapClickListener(clear, v -> {
            input.setText("");
            input.requestFocus();
        });
        bar.addView(clear, new LinearLayout.LayoutParams(dp(40), dp(40)));
        root.addView(card, matchWrapWithTop(12));

        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setVisibility(View.GONE);
        root.addView(results, matchWrapWithTop(8));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, matchWrap());

        Consumer<Boolean> setSearchExpanded = expanded -> {
            homeSearchExpanded = expanded;
            card.setVisibility(expanded ? View.VISIBLE : View.GONE);
            searchButton.setBackground(roundRect(expanded ? colorPrimaryContainer : colorSurfaceStrong, 20));
            searchButton.setColorFilter(expanded ? colorPrimaryDeep : colorPrimary);
            searchButton.setContentDescription(I18n.get(
                    expanded ? R.string.core_search_collapse_cd : R.string.core_search_settings_cd));
            updateSystemBackCallbackRegistration();
        };
        setSearchExpanded.accept(homeSearchExpanded);
        closeHomeSearch = () -> {
            hideKeyboard(input);
            input.clearFocus();
            setSearchExpanded.accept(false);
            input.setText("");
            root.requestFocus();
        };
        setTapClickListener(searchButton, v -> {
            if (homeSearchExpanded) {
                closeHomeSearch.run();
                return;
            }
            setSearchExpanded.accept(true);
            input.requestFocus();
            input.post(() -> {
                if (homeSearchExpanded && currentPage == Page.HOME && input.hasFocus()) {
                    getSystemService(InputMethodManager.class).showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
                }
            });
        });
        refreshSearchResults = () -> updateFeatureSearch(input, results, content);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                clear.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
                if (s.length() > 0 && !homeSearchExpanded) {
                    setSearchExpanded.accept(true);
                }
                updateFeatureSearch(input, results, content);
            }
            @Override public void afterTextChanged(Editable text) { }
        });
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
            hideKeyboard(input);
            return true;
        });
        root.setFocusableInTouchMode(true);
        root.requestFocus();
        return content;
    }

    private void hideKeyboard(View view) {
        if (view == null) {
            return;
        }
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void updateFeatureSearch(EditText input, LinearLayout results, LinearLayout content) {
        String query = input.getText().toString().trim();
        boolean searching = !normalizeSearchText(query).isEmpty();
        content.setVisibility(searching ? View.GONE : View.VISIBLE);
        results.setVisibility(searching ? View.VISIBLE : View.GONE);
        results.removeAllViews();
        if (!searching) return;
        ArrayList<SearchResult> matches = new ArrayList<>();
        for (Map.Entry<Page, View> page : pageViews.entrySet()) {
            collectSearchResults(page.getValue(), page.getKey(),
                    page.getKey() == Page.HOME ? I18n.get(R.string.core_page_home_title) : page.getKey().title(),
                    query, matches);
        }
        matches.sort((a, b) -> Integer.compare(a.rank, b.rank));
        TextView count = new TextView(this);
        count.setText(matches.isEmpty()
                ? I18n.get(R.string.core_search_no_matches)
                : I18n.get(R.string.core_search_match_count_fmt, matches.size()));
        count.setTextColor(colorSubtext);
        count.setTextSize(13);
        results.addView(count, matchWrap());
        for (SearchResult match : matches) {
            MaterialCardView card = new MaterialCardView(this);
            card.setCardElevation(0);
            card.setStrokeWidth(0);
            card.setRadius(dp(16));
            card.setCardBackgroundColor(colorSurfaceSoft);
            card.setContentPadding(dp(16), dp(12), dp(16), dp(12));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(this);
            title.setText(match.title);
            title.setTextColor(colorText);
            title.setTextSize(15);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            row.addView(title, matchWrap());
            TextView path = new TextView(this);
            path.setText(match.path);
            path.setTextColor(colorSubtext);
            path.setTextSize(12);
            row.addView(path, matchWrapWithTop(3));
            card.addView(row, matchWrap());
            setTapClickListener(card, v -> showSearchResult(match));
            results.addView(card, matchWrapWithTop(8));
        }
    }

    private void collectSearchResults(View view, Page page, String path, String query,
            ArrayList<SearchResult> matches) {
        Object category = view.getTag(R.id.feature_search_category);
        if (category instanceof String) path += " › " + category;
        Object metadata = view.getTag(R.id.feature_search_metadata);
        if (metadata instanceof String[]) {
            String[] text = (String[]) metadata;
            int rank = searchRank(text[0], text[1], path, query);
            if (rank >= 0) matches.add(new SearchResult(view, page, text[0], path, rank));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectSearchResults(group.getChildAt(i), page, path, query, matches);
            }
        }
    }

    static String normalizeSearchText(String text) {
        return text == null ? "" : SEARCH_TEXT_PATTERN.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    static int searchRank(String title, String description, String path, String query) {
        String name = normalizeSearchText(title);
        String details = name + " " + normalizeSearchText(description);
        String all = details + " " + normalizeSearchText(path);
        boolean titleMatch = true;
        boolean detailMatch = true;
        if (normalizeSearchText(query).isEmpty()) return -1;
        for (String word : query.trim().split("\\s+")) {
            String token = normalizeSearchText(word);
            if (!all.contains(token)) return -1;
            titleMatch &= name.contains(token);
            detailMatch &= details.contains(token);
        }
        if (name.equals(normalizeSearchText(query))) return 0;
        return titleMatch ? 1 : detailMatch ? 2 : 3;
    }

    private void showSearchResult(SearchResult result) {
        View page = pageViews.get(result.page);
        View ancestor = result.target;
        while (ancestor != page && ancestor.getParent() instanceof View) {
            ancestor = (View) ancestor.getParent();
        }
        if (ancestor != page) {
            refreshSearchResults.run();
            showToast(I18n.get(R.string.core_search_list_updated_toast));
            return;
        }
        if (result.page == Page.HOME) {
            closeHomeSearch.run();
        }
        openPage(result.page);
        for (View node = result.target; node != page; ) {
            Object expand = node.getTag(R.id.feature_search_expand);
            if (expand instanceof Runnable) ((Runnable) expand).run();
            if (!(node.getParent() instanceof View)) break;
            node = (View) node.getParent();
        }
        View target = result.target;
        View hidden = null;
        for (View node = target; node != page; node = (View) node.getParent()) {
            if (node.getVisibility() != View.VISIBLE) hidden = node;
        }
        if (hidden != null) {
            ViewGroup parent = (ViewGroup) hidden.getParent();
            target = parent;
            String prerequisite = null;
            for (int i = parent.indexOfChild(hidden) - 1; i >= 0 && prerequisite == null; i--) {
                View sibling = parent.getChildAt(i);
                Object metadata = sibling.getTag(R.id.feature_search_metadata);
                if (!(metadata instanceof String[]) || !(sibling instanceof ViewGroup)
                        || sibling.getVisibility() != View.VISIBLE) continue;
                ViewGroup row = (ViewGroup) sibling;
                for (int j = 0; j < row.getChildCount(); j++) {
                    if (row.getChildAt(j) instanceof CompoundButton) {
                        target = sibling;
                        prerequisite = ((String[]) metadata)[0];
                        break;
                    }
                }
            }
            showToast(prerequisite == null
                    ? I18n.get(R.string.core_search_option_hidden_toast)
                    : I18n.get(R.string.core_search_enable_prerequisite_fmt, prerequisite));
        }
        View destination = target;
        page.post(() -> {
            if (currentPage != result.page || !destination.isAttachedToWindow()) return;
            if (page instanceof ScrollView) {
                ScrollView scroll = (ScrollView) page;
                Rect bounds = new Rect();
                destination.getDrawingRect(bounds);
                scroll.offsetDescendantRectToMyCoords(destination, bounds);
                scroll.smoothScrollTo(0, destination == page ? 0 : Math.max(0, bounds.top - dp(12)));
            }
            clearSearchHighlight();
            if (destination != page) {
                searchHighlightedView = destination;
                searchPreviousForeground = destination.getForeground();
                destination.setForeground(outlinedRect(Color.argb(0x28, Color.red(colorPrimary), Color.green(colorPrimary), Color.blue(colorPrimary)), colorPrimary, 2, 16));
                destination.postDelayed(searchHighlightReset, 1400);
            }
        });
    }

    private void clearSearchHighlight() {
        if (searchHighlightedView == null) return;
        searchHighlightedView.removeCallbacks(searchHighlightReset);
        searchHighlightedView.setForeground(searchPreviousForeground);
        searchHighlightedView = null;
        searchPreviousForeground = null;
    }

    private static final class SearchResult {
        final View target;
        final Page page;
        final String title;
        final String path;
        final int rank;

        SearchResult(View target, Page page, String title, String path, int rank) {
            this.target = target;
            this.page = page;
            this.title = title;
            this.path = path;
            this.rank = rank;
        }
    }

    public void openPage(Page page) {
        if (page == null || page == currentPage) {
            return;
        }
        navigationStack.push(currentPage);
        showPage(page, true, false);
    }

    void showPage(Page page) {
        showPage(page, false, false);
    }

    private void showPage(Page page, boolean animate, boolean returning) {
        if (page == null) {
            return;
        }
        Page previousPage = currentPage;
        View incomingView = pageViews.get(page);
        View outgoingView = pageViews.get(previousPage);
        int transition = ++pageTransitionGeneration;
        currentPage = page;
        for (Map.Entry<Page, View> entry : pageViews.entrySet()) {
            View pageView = entry.getValue();
            pageView.animate().cancel();
            boolean participates = entry.getKey() == page || entry.getKey() == previousPage;
            pageView.setVisibility(participates ? View.VISIBLE : View.GONE);
        }
        resetPageTransforms();
        if (animate && previousPage != page && incomingView != null && outgoingView != null
                && pageHostView != null) {
            pageHostView.bringChildToFront(incomingView);
            float direction = returning ? -1f : 1f;
            float distance = Math.min(pageHostView.getWidth() * 0.16f, dp(56));
            if (distance <= 0f) {
                distance = dp(56);
            }
            incomingView.setTranslationX(direction * distance);
            incomingView.setAlpha(0.82f);
            outgoingView.animate()
                    .translationX(-direction * distance * 0.35f)
                    .alpha(0.86f)
                    .setDuration(220L)
                    .setInterpolator(new DecelerateInterpolator(1.5f))
                    .start();
            incomingView.animate()
                    .translationX(0f)
                    .alpha(1f)
                    .setDuration(220L)
                    .setInterpolator(new DecelerateInterpolator(1.5f))
                    .withEndAction(() -> {
                        if (transition != pageTransitionGeneration) {
                            return;
                        }
                        outgoingView.setVisibility(View.GONE);
                        outgoingView.setTranslationX(0f);
                        outgoingView.setAlpha(1f);
                    })
                    .start();
        } else {
            for (Map.Entry<Page, View> entry : pageViews.entrySet()) {
                entry.getValue().setVisibility(entry.getKey() == page ? View.VISIBLE : View.GONE);
            }
        }
        if (displaysModuleStatus(previousPage) && !displaysModuleStatus(page)) {
            cancelModuleStatusRefresh();
        }
        if (previousPage == Page.HOME && page != Page.HOME) {
            if (homeSearchInput != null) {
                homeSearchInput.clearFocus();
                hideKeyboard(homeSearchInput);
            }
        }
        if (page == Page.HOME) {
            if (refreshSearchResults != null) refreshSearchResults.run();
            refreshRestartScope();
        } else if (page == Page.ADVANCED_DEBUG) {
            refreshModuleStatus();
        } else if (page == Page.MODULE_STATUS) {
            if (latestModuleStatus != null) moduleStatusDetailsRenderer.accept(latestModuleStatus);
            refreshModuleStatus();
        } else if (page == Page.NOTIFICATION_ARCHIVE) {
            if (previousPage == Page.HOME) {
                NotificationArchivePageController.enterFromHome(incomingView);
            } else {
                NotificationArchivePageController.refresh(incomingView);
            }
        } else if (page == Page.NOTIFICATION_EXPORT) {
            NotificationArchiveExportPageController.refresh(incomingView);
        }
        updateTopBar(page);
        showLongPressHelpHintIfNeeded(page);
        updateSystemBackCallbackRegistration();
    }

    private void showLongPressHelpHintIfNeeded(Page page) {
        if (page == null || page == Page.HOME || !page.showMore || getPreferences(MODE_PRIVATE)
                .getBoolean(PREF_LONG_PRESS_HELP_HINT_SHOWN, false)) {
            return;
        }
        getPreferences(MODE_PRIVATE).edit()
                .putBoolean(PREF_LONG_PRESS_HELP_HINT_SHOWN, true)
                .apply();
        showToast(I18n.get(R.string.core_long_press_help_hint_toast));
    }

    private void updateTopBar(Page page) {
        if (page == null) {
            return;
        }
        boolean onHome = page == Page.HOME && navigationStack.isEmpty();
        if (topBar != null) {
            topBar.setVisibility(onHome ? View.GONE : View.VISIBLE);
        }
        if (backButtonView != null) {
            backButtonView.setVisibility(onHome ? View.GONE : View.VISIBLE);
        }
        if (moreButtonView != null) {
            moreButtonView.setVisibility(!onHome && page.showMore ? View.VISIBLE : View.GONE);
        }
        if (topBarEyebrowView != null) {
            String eyebrow = page.eyebrow();
            if (TextUtils.isEmpty(eyebrow)) {
                topBarEyebrowView.setVisibility(View.GONE);
            } else {
                topBarEyebrowView.setText(eyebrow);
                topBarEyebrowView.setVisibility(View.VISIBLE);
            }
        }
        if (topBarTitleView != null) {
            topBarTitleView.setText(page.title());
            topBarTitleView.setTextSize(20f);
            topBarTitleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        if (topBarSubtitleView != null) {
            topBarSubtitleView.setText(null);
            topBarSubtitleView.setVisibility(View.GONE);
        }
    }

    private void showMoreMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, MENU_ABOUT, 0, I18n.get(R.string.core_page_about_title));
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == MENU_ABOUT) {
                performTapHaptic(anchor);
                openPage(Page.ABOUT);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private boolean handleBackNavigation() {
        if (sideGestureZoneOverlay != null) {
            sideGestureZoneOverlay.close(false);
            return true;
        }
        if (currentPage == Page.HOME && homeSearchExpanded) {
            closeHomeSearch.run();
            return true;
        }
        if (!navigationStack.isEmpty()) {
            showPage(navigationStack.pop(), true, true);
            return true;
        }
        if (currentPage != Page.HOME) {
            showPage(Page.HOME, true, true);
            return true;
        }
        return false;
    }

    public void setSideGestureActionsChangedListener(Runnable listener) {
        sideGestureActionsChangedListener = listener;
    }

    public void notifySideGestureActionsChanged() {
        if (sideGestureActionsChangedListener != null) {
            sideGestureActionsChangedListener.run();
        }
        checkWorkspaceRegistrationChange();
    }

    public void openSideGestureZoneOverlay() {
        boolean fan = SettingsStore.readInt(prefs, SettingsStore.KEY_SIDE_GESTURE_MODE,
                SettingsStore.SIDE_GESTURE_MODE_DIRECTION) == SettingsStore.SIDE_GESTURE_MODE_FAN;
        showSideGestureZoneOverlay(false, fan);
    }

    public void openCornerGestureZoneOverlay() {
        showSideGestureZoneOverlay(true);
    }

    public void commitSideGestureTarget(boolean cornerMode, int tier, int slot, int action,
            SideGestureTargetStore.Target target) {
        List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                SideGestureTargetStore.readRaw(prefs));
        if (target != null) {
            boolean replaced = false;
            for (int i = 0; i < targets.size(); i++) {
                if (targets.get(i).id == target.id) {
                    targets.set(i, target);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) targets.add(target);
        }
        String key = cornerMode ? SettingsStore.cornerGestureActionKey(tier, slot)
                : SettingsStore.sideGestureActionKey(tier, slot);
        prefs.edit().putInt(key, action)
                .putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                        SideGestureTargetStore.encode(targets)).apply();
        SettingsStore.notifyChanged(this);
        notifySideGestureActionsChanged();
    }

    public void commitSideGestureAction(boolean cornerMode, int tier, int slot, int action) {
        String key = cornerMode ? SettingsStore.cornerGestureActionKey(tier, slot)
                : SettingsStore.sideGestureActionKey(tier, slot);
        prefs.edit().putInt(key, action).apply();
        SettingsStore.notifyChanged(this);
        notifySideGestureActionsChanged();
    }

    public void commitSideGestureFanTarget(int band, int slot, int action,
            SideGestureTargetStore.Target target) {
        List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                SideGestureTargetStore.readRaw(prefs));
        if (target != null) {
            boolean replaced = false;
            for (int i = 0; i < targets.size(); i++) {
                if (targets.get(i).id == target.id) {
                    targets.set(i, target);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) targets.add(target);
        }
        prefs.edit().putInt(SettingsStore.SIDE_GESTURE_FAN_ACTION_KEYS[band][slot], action)
                .putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                        SideGestureTargetStore.encode(targets)).apply();
        SettingsStore.notifyChanged(this);
        notifySideGestureActionsChanged();
    }

    public void configureSideGestureTarget(int type, IntConsumer onSelected) {
        if (type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI
                || type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL) {
            boolean intentUri = type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI;
            LinearLayout form = new LinearLayout(this);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setPadding(dp(18), dp(4), dp(18), dp(8));
            EditText urlInput = activityTargetInput(intentUri
                    ? "intent:#Intent;...;end" : I18n.get(R.string.core_target_scheme_url_hint), false);
            urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
            EditText nameInput = activityTargetInput(I18n.get(R.string.core_target_action_name_hint), false);
            form.addView(urlInput);
            form.addView(nameInput);
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle(I18n.get(intentUri
                            ? R.string.core_target_enter_intent_uri : R.string.core_target_enter_scheme_url))
                    .setView(form)
                    .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                    .setPositiveButton(I18n.get(R.string.core_action_save), null)
                    .create();
            dialog.show();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String value = urlInput.getText().toString().trim();
                if (value.isEmpty()) {
                    urlInput.setError(I18n.get(R.string.core_target_err_enter_url));
                    return;
                }
                String customName = nameInput.getText().toString().trim();
                if (customName.isEmpty()) {
                    nameInput.setError(I18n.get(R.string.core_target_err_enter_action_name));
                    return;
                }
                int id = appendSideGestureTarget(type, value, value,
                        customName);
                if (onSelected != null) onSelected.accept(id);
                dialog.dismiss();
            });
            styleDialog(dialog);
            attachDialogButtonHaptics(dialog);
            return;
        }
        if (type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY) {
            showActivityAppPicker(onSelected);
            return;
        }
        showInstalledAppPicker(I18n.get(R.string.core_target_pick_app_title), true, choice ->
                showSideGestureNameDialog("", customName -> {
            int id = appendSideGestureTarget(type, choice.label, choice.packageName, customName);
            if (onSelected != null) onSelected.accept(id);
        }));
    }

    private void showSideGestureNameDialog(String currentName, Consumer<String> onSaved) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(4), dp(18), dp(8));
        EditText input = activityTargetInput(I18n.get(R.string.core_target_action_name_hint), false);
        input.setText(currentName);
        input.setSelection(input.length());
        form.addView(input);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_target_set_action_name_title))
                .setView(form)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                input.setError(I18n.get(R.string.core_target_err_enter_action_name));
                return;
            }
            onSaved.accept(value);
            dialog.dismiss();
        });
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    public void showSideGestureTargetDetails(SideGestureTargetStore.Target target,
            Runnable onReplace, IntConsumer onRenamed) {
        String title;
        switch (target.type) {
            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP:
                title = I18n.get(R.string.core_target_type_open_app);
                break;
            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY:
                title = I18n.get(R.string.core_target_type_open_activity);
                break;
            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI:
                title = I18n.get(R.string.core_target_type_open_intent);
                break;
            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL:
                title = I18n.get(R.string.core_target_type_open_scheme_url);
                break;
            default:
                title = I18n.get(R.string.core_target_type_default);
                break;
        }
        TextView details = new TextView(this);
        String detailText;
        if (target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY) {
            StringBuilder activityDetails = new StringBuilder(target.label)
                    .append("\n\n").append(I18n.get(R.string.core_target_detail_component_fmt, target.value));
            if (!target.action.isEmpty()) activityDetails.append("\nAction: ").append(target.action);
            if (!target.dataUri.isEmpty()) activityDetails.append("\nData: ").append(target.dataUri);
            if (!target.extras.trim().isEmpty()) activityDetails.append("\nExtras:\n").append(target.extras);
            activityDetails.append("\n").append(I18n.get(R.string.core_target_detail_new_task_fmt,
                    I18n.get(target.newTask ? R.string.core_state_on : R.string.core_state_off)))
                    .append("\n").append(I18n.get(R.string.core_target_detail_root_fmt,
                    I18n.get(target.root ? R.string.core_state_on : R.string.core_state_off)));
            detailText = activityDetails.toString();
        } else {
            detailText = target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI
                    || target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL
                    ? target.value : target.label + "\n\n" + target.value;
        }
        details.setText(I18n.get(R.string.core_action_details_fmt,
                target.customName.isEmpty() ? I18n.get(R.string.core_action_default) : target.customName,
                detailText));
        details.setTextSize(15f);
        details.setTextColor(colorText);
        details.setTextIsSelectable(true);
        details.setPadding(dp(24), dp(4), dp(24), dp(8));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(details)
                .setNegativeButton(I18n.get(R.string.core_action_close), null)
                .setNeutralButton(I18n.get(R.string.core_target_rename), (d, which) ->
                        showSideGestureNameDialog(target.customName, customName -> {
                            if (customName.equals(target.customName)) return;
                            List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                                    SideGestureTargetStore.readRaw(prefs));
                            for (int i = 0; i < targets.size(); i++) {
                                SideGestureTargetStore.Target current = targets.get(i);
                                if (current.id == target.id) {
                                    targets.set(i, new SideGestureTargetStore.Target(current.id,
                                            current.type, current.label, current.value,
                                            current.dataUri, current.extras, current.action,
                                            current.newTask, current.root, customName));
                                    break;
                                }
                            }
                            putStringSetting(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                                    SideGestureTargetStore.encode(targets));
                            onRenamed.accept(target.id);
                        }))
                .setPositiveButton(I18n.get(R.string.core_target_replace), (d, which) -> {
                    if (onReplace != null) onReplace.run();
                })
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    private void showActivityAppPicker(IntConsumer onSelected) {
        showInstalledAppPicker(I18n.get(R.string.core_target_pick_activity_app_title), false,
                choice -> {
                    if (choice.activityInfo != null) {
                        saveActivityTarget(choice.activityInfo, choice.label, onSelected);
                    } else {
                        showActivityPicker(choice.packageName, choice.label, onSelected);
                    }
                });
    }

    private static final class AppChoice {
        final String packageName;
        final String label;
        final ActivityInfo activityInfo;

        AppChoice(String packageName, String label) {
            this(packageName, label, null);
        }

        AppChoice(String packageName, String label, ActivityInfo activityInfo) {
            this.packageName = packageName;
            this.label = label;
            this.activityInfo = activityInfo;
        }
    }

    private void showInstalledAppPicker(String title, boolean requireLauncher,
            Consumer<AppChoice> onSelected) {
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint(I18n.get(requireLauncher
                ? R.string.core_picker_search_app_hint : R.string.core_picker_search_app_or_activity_hint));
        search.setTextColor(colorText);
        search.setHintTextColor(colorSubtext);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(roundRect(colorSurfaceStrong, 12));

        TextView status = new TextView(this);
        status.setText(I18n.get(R.string.core_picker_loading_apps));
        status.setTextColor(colorSubtext);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(12), dp(12), dp(12));

        ArrayList<AppChoice> visible = new ArrayList<>();
        ArrayList<AppChoice> loaded = new ArrayList<>();
        ArrayAdapter<AppChoice> adapter = new ArrayAdapter<AppChoice>(this, 0, visible) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView row = convertView instanceof TextView
                        ? (TextView) convertView : new TextView(MainActivity.this);
                AppChoice choice = getItem(position);
                String target = choice == null ? "" : choice.packageName
                        + (choice.activityInfo == null ? "" : "/" + choice.activityInfo.name);
                row.setText(choice == null ? "" : choice.label + "\n" + target);
                row.setTextColor(colorText);
                row.setTextSize(15f);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(18), dp(10), dp(18), dp(10));
                row.setMinHeight(dp(56));
                return row;
            }
        };
        ListView list = new ListView(this);
        list.setAdapter(adapter);
        list.setDivider(null);
        list.setVisibility(View.GONE);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), 0, dp(18), dp(8));
        content.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        content.addView(status, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(content)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }

        Handler mainHandler = new Handler(Looper.getMainLooper());
        Runnable[] pendingComponentSearch = new Runnable[1];
        Runnable filter = () -> {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            if (!requireLauncher && query.contains("/")) {
                visible.clear();
                adapter.notifyDataSetChanged();
                list.setVisibility(View.GONE);
                status.setText(I18n.get(R.string.core_picker_searching_activity));
                status.setVisibility(View.VISIBLE);
                String[] component = query.split("/", 2);
                String packageName = component[0].trim();
                String componentQuery = query;
                if (packageName.isEmpty()) return;
                if (pendingComponentSearch[0] != null) {
                    mainHandler.removeCallbacks(pendingComponentSearch[0]);
                }
                pendingComponentSearch[0] = () -> new Thread(() -> {
                        ArrayList<AppChoice> matches = new ArrayList<>();
                        try {
                            PackageInfo packageInfo = getPackageManager().getPackageInfo(packageName,
                                    PackageManager.GET_ACTIVITIES);
                            if (packageInfo.activities != null) {
                                for (ActivityInfo activityInfo : packageInfo.activities) {
                                    if (activityInfo == null) continue;
                                    String componentName = activityInfo.packageName + "/" + activityInfo.name;
                                    if (!componentName.toLowerCase(Locale.ROOT).contains(componentQuery)) continue;
                                    matches.add(new AppChoice(activityInfo.packageName,
                                            activityDisplayLabel(activityInfo), activityInfo));
                                }
                            }
                        } catch (PackageManager.NameNotFoundException ignored) {
                        }
                        mainHandler.post(() -> {
                            if (!search.getText().toString().trim().equalsIgnoreCase(componentQuery)) return;
                            visible.addAll(matches);
                            adapter.notifyDataSetChanged();
                            status.setText(matches.isEmpty() ? I18n.get(R.string.core_picker_no_matching_activity) : "");
                            status.setVisibility(matches.isEmpty() ? View.VISIBLE : View.GONE);
                            list.setVisibility(matches.isEmpty() ? View.GONE : View.VISIBLE);
                        });
                    }, "side-gesture-activity-search").start();
                mainHandler.postDelayed(pendingComponentSearch[0], 250);
                return;
            }
            if (pendingComponentSearch[0] != null) {
                mainHandler.removeCallbacks(pendingComponentSearch[0]);
                pendingComponentSearch[0] = null;
            }
            visible.clear();
            for (AppChoice choice : loaded) {
                if (query.isEmpty() || choice.label.toLowerCase(Locale.ROOT).contains(query)
                        || choice.packageName.toLowerCase(Locale.ROOT).contains(query)) {
                    visible.add(choice);
                }
            }
            adapter.notifyDataSetChanged();
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter.run();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            AppChoice choice = visible.get(position);
            dialog.dismiss();
            onSelected.accept(choice);
        });

        new Thread(() -> {
            List<ApplicationInfo> installed = getPackageManager().getInstalledApplications(
                    PackageManager.MATCH_ALL);
            ArrayList<AppChoice> batch = new ArrayList<>(24);
            for (ApplicationInfo appInfo : installed) {
                if (appInfo == null || !appInfo.enabled) continue;
                String packageName = appInfo.packageName;
                if (requireLauncher) {
                    if (getPackageManager().getLaunchIntentForPackage(packageName) == null) continue;
                } else {
                    try {
                        PackageInfo packageInfo = getPackageManager().getPackageInfo(packageName,
                                PackageManager.GET_ACTIVITIES);
                        if (packageInfo.activities == null || packageInfo.activities.length == 0) continue;
                    } catch (PackageManager.NameNotFoundException ignored) {
                        continue;
                    }
                }
                CharSequence label = appInfo.loadLabel(getPackageManager());
                batch.add(new AppChoice(packageName,
                        (label == null ? packageName : label).toString()));
                if (batch.size() >= 24) {
                    ArrayList<AppChoice> ready = new ArrayList<>(batch);
                    batch.clear();
                    mainHandler.post(() -> {
                        loaded.addAll(ready);
                        if (requireLauncher || !search.getText().toString().contains("/")) {
                            list.setVisibility(View.VISIBLE);
                            status.setVisibility(View.GONE);
                            filter.run();
                        }
                    });
                }
            }
            if (!batch.isEmpty()) {
                ArrayList<AppChoice> ready = new ArrayList<>(batch);
                mainHandler.post(() -> {
                    loaded.addAll(ready);
                    if (requireLauncher || !search.getText().toString().contains("/")) {
                        list.setVisibility(View.VISIBLE);
                        filter.run();
                    }
                });
            }
            mainHandler.post(() -> {
                if (loaded.isEmpty() && (requireLauncher
                        || !search.getText().toString().contains("/"))) {
                    status.setText(I18n.get(R.string.core_picker_no_selectable_apps));
                    status.setVisibility(View.VISIBLE);
                    list.setVisibility(View.GONE);
                } else {
                    status.setVisibility(View.GONE);
                }
            });
        }, "side-gesture-app-loader").start();
    }

    private void showActivityPicker(String packageName, String appLabel, IntConsumer onSelected) {
        ActivityInfo[] activities;
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(packageName,
                    PackageManager.GET_ACTIVITIES);
            activities = packageInfo.activities;
        } catch (PackageManager.NameNotFoundException error) {
            showToast(I18n.get(R.string.core_picker_app_uninstalled));
            return;
        }
        if (activities == null || activities.length == 0) {
            showToast(I18n.get(R.string.core_picker_no_selectable_activity));
            return;
        }
        LinkedHashMap<ActivityInfo, String> labels = new LinkedHashMap<>();
        for (ActivityInfo activityInfo : activities) {
            if (activityInfo == null) continue;
            labels.put(activityInfo, activityDisplayLabel(activityInfo));
        }
        if (labels.isEmpty()) {
            showToast(I18n.get(R.string.core_picker_no_launchable_activity));
            return;
        }
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint(I18n.get(R.string.core_picker_search_activity_hint));
        search.setTextColor(colorText);
        search.setHintTextColor(colorSubtext);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(roundRect(colorSurfaceStrong, 12));
        ArrayList<ActivityInfo> visible = new ArrayList<>();
        ArrayAdapter<ActivityInfo> adapter = new ArrayAdapter<ActivityInfo>(this, 0, visible) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView row = convertView instanceof TextView
                        ? (TextView) convertView : new TextView(MainActivity.this);
                ActivityInfo target = getItem(position);
                row.setText(target == null ? "" : labels.get(target) + "\n"
                        + target.packageName + "/" + target.name);
                row.setTextColor(colorText);
                row.setTextSize(14f);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(18), dp(10), dp(18), dp(10));
                row.setMinHeight(dp(56));
                return row;
            }
        };
        ListView list = new ListView(this);
        list.setAdapter(adapter);
        list.setDivider(null);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), 0, dp(18), dp(8));
        content.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_picker_select_activity_title))
                .setView(content)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        Runnable filter = () -> {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            visible.clear();
            for (Map.Entry<ActivityInfo, String> entry : labels.entrySet()) {
                ActivityInfo target = entry.getKey();
                String component = target.packageName + "/" + target.name;
                if (query.isEmpty() || entry.getValue().toLowerCase(Locale.ROOT).contains(query)
                        || component.toLowerCase(Locale.ROOT).contains(query)) {
                    visible.add(target);
                }
            }
            adapter.notifyDataSetChanged();
        };
        filter.run();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter.run();
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            saveActivityTarget(visible.get(position), appLabel, onSelected);
            dialog.dismiss();
        });
    }

    private void saveActivityTarget(ActivityInfo target, String appLabel, IntConsumer onSelected) {
        if (target.applicationInfo != null) {
            CharSequence installedAppLabel = target.applicationInfo.loadLabel(getPackageManager());
            if (installedAppLabel != null) appLabel = installedAppLabel.toString();
        }
        showActivityTargetConfig(target, appLabel, onSelected);
    }

    private void showActivityTargetConfig(ActivityInfo target, String appLabel,
            IntConsumer onSelected) {
        String component = target.packageName + "/" + target.name;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), 0, dp(18), dp(8));

        TextView componentView = new TextView(this);
        componentView.setText((appLabel == null ? target.packageName : appLabel)
                + "\n" + component);
        componentView.setTextColor(colorSubtext);
        componentView.setTextSize(13f);
        componentView.setPadding(0, dp(4), 0, dp(10));
        form.addView(componentView);

        EditText nameInput = activityTargetInput(I18n.get(R.string.core_target_action_name_hint), false);
        form.addView(nameInput);
        EditText dataInput = activityTargetInput(I18n.get(R.string.core_target_extra_data_hint), false);
        EditText extrasInput = activityTargetInput(I18n.get(R.string.core_target_extras_hint), true);
        form.addView(dataInput);
        form.addView(extrasInput);

        TextView actionTitle = new TextView(this);
        actionTitle.setText("Action");
        actionTitle.setTextColor(colorSubtext);
        actionTitle.setTextSize(14f);
        actionTitle.setPadding(0, dp(10), 0, dp(2));
        form.addView(actionTitle);

        RadioGroup actionGroup = new RadioGroup(this);
        actionGroup.setOrientation(RadioGroup.VERTICAL);
        RadioButton viewAction = new RadioButton(this);
        viewAction.setText("android.intent.action.VIEW");
        viewAction.setTextColor(colorText);
        RadioButton mainAction = new RadioButton(this);
        mainAction.setText("android.intent.action.MAIN");
        mainAction.setTextColor(colorText);
        RadioButton customAction = new RadioButton(this);
        customAction.setId(View.generateViewId());
        customAction.setText(I18n.get(R.string.core_target_custom_action));
        customAction.setTextColor(colorText);
        actionGroup.addView(viewAction);
        actionGroup.addView(mainAction);
        actionGroup.addView(customAction);
        viewAction.setChecked(true);
        form.addView(actionGroup);

        EditText customActionInput = activityTargetInput(I18n.get(R.string.core_target_custom_action_hint), false);
        customActionInput.setVisibility(View.GONE);
        form.addView(customActionInput);
        actionGroup.setOnCheckedChangeListener((group, checkedId) ->
                customActionInput.setVisibility(checkedId == customAction.getId()
                        ? View.VISIBLE : View.GONE));

        CheckBox newTask = new CheckBox(this);
        newTask.setText("Intent.FLAG_ACTIVITY_NEW_TASK");
        newTask.setTextColor(colorText);
        newTask.setChecked(true);
        form.addView(newTask);
        CheckBox root = new CheckBox(this);
        root.setText(I18n.get(R.string.core_target_open_with_root));
        root.setTextColor(colorText);
        form.addView(root);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_target_config_activity_title))
                .setView(scroll)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    String customName = nameInput.getText().toString().trim();
                    if (customName.isEmpty()) {
                        nameInput.setError(I18n.get(R.string.core_target_err_enter_action_name));
                        return;
                    }
                    String action = viewAction.isChecked()
                            ? "android.intent.action.VIEW"
                            : mainAction.isChecked() ? "android.intent.action.MAIN"
                            : customActionInput.getText().toString().trim();
                    int id = appendSideGestureActivityTarget(
                            appLabel == null ? target.packageName : appLabel.split("\\n", 2)[0],
                            component,
                            dataInput.getText().toString().trim(),
                            extrasInput.getText().toString(), action,
                            newTask.isChecked(), root.isChecked(),
                            customName);
                    if (onSelected != null) onSelected.accept(id);
                    dialog.dismiss();
                });
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    private EditText activityTargetInput(String hint, boolean multiline) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(colorText);
        input.setHintTextColor(colorSubtext);
        input.setTextSize(15f);
        input.setPadding(dp(12), dp(6), dp(12), dp(6));
        input.setBackground(outlinedRect(colorSurface, colorStroke, 1, 8));
        if (multiline) {
            input.setGravity(Gravity.TOP | Gravity.START);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            input.setMinHeight(dp(96));
        } else {
            input.setSingleLine(true);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setMinHeight(dp(48));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        input.setLayoutParams(params);
        return input;
    }

    private int appendSideGestureActivityTarget(String label, String component, String dataUri,
            String extras, String action, boolean newTask, boolean root, String customName) {
        List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                SideGestureTargetStore.readRaw(prefs));
        for (SideGestureTargetStore.Target target : targets) {
            if (target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY
                    && target.label.equals(label) && target.value.equals(component)
                    && target.dataUri.equals(dataUri) && target.extras.equals(extras)
                    && target.action.equals(action) && target.newTask == newTask
                    && target.root == root && target.customName.equals(customName)) {
                showToast(I18n.get(R.string.core_target_reused_toast));
                return target.id;
            }
        }
        int id = SideGestureTargetStore.nextId(targets);
        targets.add(new SideGestureTargetStore.Target(id,
                SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY, label, component,
                dataUri, extras, action, newTask, root, customName));
        putStringSetting(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                SideGestureTargetStore.encode(targets));
        showToast(I18n.get(R.string.core_target_added_toast));
        return id;
    }

    private String activityDisplayLabel(ActivityInfo activityInfo) {
        CharSequence label = activityInfo.loadLabel(getPackageManager());
        String text = (label == null ? activityInfo.name : label).toString();
        if (!activityInfo.enabled) return I18n.get(R.string.core_activity_disabled_fmt, text);
        if (!activityInfo.exported) return I18n.get(R.string.core_activity_not_exported_fmt, text);
        return text;
    }

    private int appendSideGestureTarget(int type, String label, String value, String customName) {
        List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                SideGestureTargetStore.readRaw(prefs));
        for (SideGestureTargetStore.Target target : targets) {
            if (target.type == type && target.label.equals(label) && target.value.equals(value)
                    && target.customName.equals(customName)) {
                showToast(I18n.get(R.string.core_target_reused_toast));
                return target.id;
            }
        }
        int id = SideGestureTargetStore.nextId(targets);
        targets.add(new SideGestureTargetStore.Target(id, type, label, value, customName));
        putStringSetting(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                SideGestureTargetStore.encode(targets));
        showToast(I18n.get(R.string.core_target_added_toast));
        return id;
    }

    private void showSideGestureZoneOverlay(boolean cornerMode) {
        showSideGestureZoneOverlay(cornerMode, false);
    }

    private void showSideGestureZoneOverlay(boolean cornerMode, boolean fanMode) {
        if (sideGestureZoneOverlay != null) return;
        sideGestureZoneOverlay = new SideGestureZoneOverlay(this, prefs, primaryColor(), cornerMode, fanMode,
                this::notifySideGestureActionsChanged, () -> {
                    sideGestureZoneOverlay = null;
                });
        if (sideGestureZoneOverlay.show()) {
            return;
        } else {
            sideGestureZoneOverlay = null;
            showToast(I18n.get(R.string.core_gesture_zone_overlay_failed_toast));
        }
    }

    private void updateSystemBackCallbackRegistration() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        boolean shouldIntercept = currentPage != Page.HOME || homeSearchExpanded;
        if (shouldIntercept) {
            registerSystemBackCallback();
        } else {
            unregisterSystemBackCallback();
        }
    }

    private void registerSystemBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || systemBackCallbackRegistered) {
            return;
        }
        if (systemBackCallback == null) {
            systemBackCallback = createSystemBackCallback();
        }
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                systemBackCallback);
        systemBackCallbackRegistered = true;
    }

    private void unregisterSystemBackCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || !systemBackCallbackRegistered
                || systemBackCallback == null) {
            return;
        }
        getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(systemBackCallback);
        systemBackCallbackRegistered = false;
    }

    private void handleSystemBackInvoked() {
        if (!handleBackNavigation()) {
            finish();
        }
    }

    private OnBackInvokedCallback createSystemBackCallback() {
        return this::handleSystemBackInvoked;
    }

    private void resetPageTransforms() {
        for (View pageView : pageViews.values()) {
            pageView.setTranslationX(0f);
            pageView.setTranslationY(0f);
            pageView.setScaleX(1f);
            pageView.setScaleY(1f);
            pageView.setAlpha(1f);
        }
    }

    public void showTelephonyDebugPage() {
        openPage(Page.TELEPHONY_DEBUG);
    }

    public void showPositionTuningPage() {
        openPage(Page.POSITION_TUNING);
    }

    public void showCameraCirclePositionPage() {
        openPage(Page.CAMERA_CIRCLE_POSITION);
    }

    public void showLauncherStackParamsPage() {
        openPage(Page.LAUNCHER_STACK_PARAMS);
    }

    public void showLauncherOrganizerPage() {
        openPage(Page.LAUNCHER_ORGANIZER);
    }

    public void showClockDetailActionGridEditor() {
        clockDetailActionGridEditor.show();
    }

    public MaterialSwitch addSwitchRow(LinearLayout root, String titleText, String subtitleText,
            String key, boolean defaultValue) {
        return addSwitchRow(root, titleText, subtitleText, key, defaultValue, null);
    }

    public MaterialSwitch addSwitchRow(LinearLayout root, String titleText, String subtitleText,
            String key, boolean defaultValue, CompoundButton.OnCheckedChangeListener extraListener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(56));
        row.setPadding(0, dp(4), 0, dp(4));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(15);
        textColumn.addView(title, matchWrap());

        if (subtitleText != null && !subtitleText.trim().isEmpty()) {
            TextView sub = new TextView(this);
            sub.setText(subtitleText);
            sub.setTextColor(colorSubtext);
            sub.setTextSize(12);
            textColumn.addView(sub, matchWrapWithTop(2));
        }

        MaterialSwitch toggle = new MaterialSwitch(this);
        styleSwitch(toggle);
        toggle.setChecked(SettingsStore.readBoolean(prefs, key, defaultValue));
        toggle.setOnCheckedChangeListener((CompoundButton buttonView, boolean isChecked) -> {
            if (buttonView.isPressed()) {
                performTapHaptic(buttonView);
            }
            putBooleanSetting(key, isChecked);
            if (extraListener != null) {
                extraListener.onCheckedChanged(buttonView, isChecked);
            }
        });

        row.addView(textColumn, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(row, titleText, subtitleText);
        toggle.setContentDescription(titleText);
        row.addView(toggle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        setTapClickListener(row, v -> {
            if (toggle.isEnabled()) {
                toggle.setChecked(!toggle.isChecked());
            }
        });
        root.addView(row, matchWrap());
        return toggle;
    }

    LinearLayout buildBatteryHollowOptions() {
        LinearLayout card = card(colorSurfaceSoft, 22);
        TextView title = new TextView(this);
        title.setText(I18n.get(R.string.core_battery_hollow_title));
        title.setTextColor(colorPrimary);
        title.setTextSize(13);
        card.addView(title, matchWrap());
        addDivider(card);
        addSwitchRow(card, I18n.get(R.string.core_battery_hollow_fill_title),
                I18n.get(R.string.core_battery_hollow_fill_summary),
                SettingsStore.KEY_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL,
                SettingsStore.DEFAULT_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL);
        return card;
    }

    public void addSliderRow(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, int min, int max, String suffix) {
        addSliderRow(root, titleText, subtitleText, key, defaultValue, min, max, suffix, false);
    }

    public void addTenthDpSliderRow(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValueTenthDp, int minTenthDp, int maxTenthDp) {
        addSliderRow(root, titleText, subtitleText, key, defaultValueTenthDp,
                minTenthDp, maxTenthDp, "dp", true);
    }

    private void addSliderRow(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, int min, int max, String suffix, boolean tenthDp) {
        int decimalScale = SettingsStore.isCameraCircleBatteryOffsetKey(key) ? 100 : 10;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(16);
        header.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(header, titleText, subtitleText);

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(13);
        valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        int current = readIntSetting(key, defaultValue);
        int clamped = Math.max(min, Math.min(max, current));
        valueView.setText(tenthDp ? formatDpValue(clamped, decimalScale) : formatValue(clamped, suffix));
        valueView.setPadding(dp(12), dp(4), dp(12), dp(4));
        valueView.setBackground(roundRect(colorSurfaceStrong, 8));
        valueView.setMinHeight(dp(32));
        valueView.setGravity(Gravity.CENTER);
        header.addView(valueView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        Slider slider = new Slider(this);
        slider.setValueFrom(min);
        slider.setValueTo(max);
        slider.setStepSize(1f);
        slider.setValue(clamped);
        slider.setLabelFormatter(value -> {
            int v = Math.round(value);
            return tenthDp ? formatDpValue(v, decimalScale) : formatValue(v, suffix);
        });
        slider.addOnChangeListener((s, value, fromUser) -> {
            int v = Math.round(value);
            valueView.setText(tenthDp ? formatDpValue(v, decimalScale) : formatValue(v, suffix));
            if (fromUser) {
                performSliderHaptic(s);
                putIntSetting(key, v);
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider s) {
            }

            @Override
            public void onStopTrackingTouch(Slider s) {
                putIntSetting(key, Math.round(s.getValue()));
            }
        });
        if (tenthDp) {
            setTapClickListener(valueView, v -> showDecimalInputDialog(
                    titleText,
                    Math.round(slider.getValue()),
                    min,
                    max,
                    decimalScale,
                    value -> {
                        valueView.setText(formatDpValue(value, decimalScale));
                        slider.setValue(value);
                        putIntSetting(key, value);
                    }));
        } else {
            setTapClickListener(valueView, v -> showIntInputDialog(
                    titleText,
                    Math.round(slider.getValue()),
                    min,
                    max,
                    suffix,
                    value -> {
                        valueView.setText(formatValue(value, suffix));
                        slider.setValue(value);
                        putIntSetting(key, value);
                    }));
        }

        row.addView(header, matchWrap());
        row.addView(slider, matchWrap());
        root.addView(row, matchWrap());
    }

    public void addPositionOffsetSliderRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValueTenthDp) {
        addPositionOffsetSliderRow(
                root,
                titleText,
                subtitleText,
                key,
                defaultValueTenthDp,
                getPositionOffsetMinTenthDp(key),
                getPositionOffsetMaxTenthDp(key));
    }

    void addPositionOffsetSliderRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValueTenthDp, int minTenthDp, int maxTenthDp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(16);
        header.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(header, titleText, subtitleText);

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(13);
        valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valueView.setPadding(dp(12), dp(4), dp(12), dp(4));
        valueView.setBackground(roundRect(colorSurfaceStrong, 8));
        valueView.setMinHeight(dp(32));
        valueView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        header.addView(valueView, valueLp);

        int minDp = minTenthDp / 10;
        int maxDp = maxTenthDp / 10;
        Slider slider = new Slider(this);
        slider.setValueFrom(minDp);
        slider.setValueTo(maxDp);
        slider.setStepSize(1f);
        slider.setLabelFormatter(value -> formatOffsetValue(Math.round(value) * 10));

        PositionOffsetSliderBinding binding =
                new PositionOffsetSliderBinding(valueView, slider, minTenthDp, maxTenthDp);
        int current = getPendingPositionOffsetValue(key, defaultValueTenthDp, minTenthDp, maxTenthDp);
        binding.setValue(current);

        slider.addOnChangeListener((s, value, fromUser) -> {
            int coarseDp = Math.round(value);
            int val = Math.max(minTenthDp, Math.min(maxTenthDp, coarseDp * 10));
            valueView.setText(formatOffsetValue(val));
            if (fromUser) {
                performSliderHaptic(s);
                updatePendingPositionOffsetValue(key, val, minTenthDp, maxTenthDp);
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider s) {
            }

            @Override
            public void onStopTrackingTouch(Slider s) {
                int coarseDp = Math.round(s.getValue());
                int val = Math.max(minTenthDp, Math.min(maxTenthDp, coarseDp * 10));
                updatePendingPositionOffsetValue(key, val, minTenthDp, maxTenthDp);
            }
        });
        setTapClickListener(valueView, v -> showDecimalInputDialog(
                titleText,
                getPendingPositionOffsetValue(key, defaultValueTenthDp, minTenthDp, maxTenthDp),
                minTenthDp,
                maxTenthDp,
                value -> {
                    binding.setValue(value);
                    updatePendingPositionOffsetValue(key, value, minTenthDp, maxTenthDp);
                }));

        positionTuningSliderBindings.add(binding);
        row.addView(header, matchWrap());
        row.addView(slider, matchWrap());
        root.addView(row, matchWrap());
    }

    public void addApplyPositionOffsetSliderRow(LinearLayout root, String titleText,
            String subtitleText, String key, int defaultValueTenthDp) {
        addApplyPositionOffsetSliderRow(
                root,
                titleText,
                subtitleText,
                key,
                defaultValueTenthDp,
                getPositionOffsetMinTenthDp(key),
                getPositionOffsetMaxTenthDp(key));
    }

    public void addApplyPositionOffsetSliderRow(LinearLayout root, String titleText,
            String subtitleText, String key, int defaultValueTenthDp,
            int minTenthDp, int maxTenthDp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(16);
        header.addView(title, new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f));
        addHelpButton(header, titleText, subtitleText);

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(14);
        valueView.setPadding(dp(10), dp(4), dp(10), dp(4));
        valueView.setBackground(roundRect(colorSurfaceSoft, 4));
        valueView.setMinHeight(dp(36));
        valueView.setGravity(Gravity.CENTER);
        header.addView(valueView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        int minDp = minTenthDp / 10;
        int maxDp = maxTenthDp / 10;
        Slider slider = new Slider(this);
        slider.setValueFrom(minDp);
        slider.setValueTo(maxDp);
        slider.setStepSize(1f);
        slider.setLabelFormatter(value -> formatOffsetValue(Math.round(value) * 10));

        PositionOffsetSliderBinding binding =
                new PositionOffsetSliderBinding(valueView, slider, minTenthDp, maxTenthDp);
        int current = getPendingPositionOffsetValue(key, defaultValueTenthDp, minTenthDp, maxTenthDp);
        binding.setValue(current);

        slider.addOnChangeListener((s, value, fromUser) -> {
            int coarseDp = Math.round(value);
            int val = Math.max(minTenthDp, Math.min(maxTenthDp, coarseDp * 10));
            valueView.setText(formatOffsetValue(val));
            if (fromUser) {
                performSliderHaptic(s);
                updatePendingPositionOffsetValue(key, val, minTenthDp, maxTenthDp);
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider s) {
            }

            @Override
            public void onStopTrackingTouch(Slider s) {
                int coarseDp = Math.round(s.getValue());
                int val = Math.max(minTenthDp, Math.min(maxTenthDp, coarseDp * 10));
                updatePendingPositionOffsetValue(key, val, minTenthDp, maxTenthDp);
            }
        });
        setTapClickListener(valueView, v -> showDecimalInputDialog(
                titleText,
                getPendingPositionOffsetValue(key, defaultValueTenthDp, minTenthDp, maxTenthDp),
                minTenthDp,
                maxTenthDp,
                value -> {
                    binding.setValue(value);
                    updatePendingPositionOffsetValue(key, value, minTenthDp, maxTenthDp);
                }));

        TextView applyButton = filledButton(I18n.get(R.string.core_action_apply), colorPrimary, Color.WHITE);
        setTapClickListener(applyButton,
                v -> applyPendingPositionOffsetValue(
                        key,
                        defaultValueTenthDp,
                        minTenthDp,
                        maxTenthDp,
                        titleText));
        LinearLayout.LayoutParams applyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        applyLp.leftMargin = dp(8);
        header.addView(applyButton, applyLp);

        row.addView(header, matchWrap());
        row.addView(slider, matchWrap());
        root.addView(row, matchWrap());
    }

    public void addApplySliderRow(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, int min, int max, String suffix) {
        addApplySliderRowInternal(root, titleText, subtitleText, key, defaultValue, min, max, suffix, false);
    }

    public void addApplySliderRow(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, int min, int max, String suffix, int valueScale) {
        addApplySliderRowInternal(root, titleText, subtitleText, key, defaultValue, min, max,
                suffix, false, valueScale);
    }

    public void addApplyInsetSliderRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValue, int min, int max) {
        addApplySliderRowInternal(root, titleText, subtitleText, key, defaultValue, min, max, "", true);
    }

    void addApplySliderRowInternal(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, int min, int max, String suffix, boolean insetValue) {
        addApplySliderRowInternal(root, titleText, subtitleText, key, defaultValue, min, max,
                suffix, insetValue, 1);
    }

    private void addApplySliderRowInternal(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, int min, int max, String suffix, boolean insetValue, int valueScale) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(16);
        header.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(header, titleText, subtitleText);

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(14);
        valueView.setPadding(dp(10), dp(4), dp(10), dp(4));
        valueView.setBackground(roundRect(colorSurfaceSoft, 4));
        valueView.setMinHeight(dp(36));
        valueView.setGravity(Gravity.CENTER);
        int clamped = getPendingIntSliderValue(key, defaultValue, min, max);
        valueView.setText(formatSliderDisplayValue(clamped, suffix, insetValue, valueScale));
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        header.addView(valueView, valueLp);

        Slider slider = new Slider(this);
        slider.setValueFrom(min);
        slider.setValueTo(max);
        slider.setStepSize(1f);
        slider.setValue(clamped);
        slider.setLabelFormatter(value -> formatSliderDisplayValue(Math.round(value), suffix, insetValue, valueScale));
        slider.addOnChangeListener((s, value, fromUser) -> {
            int intVal = Math.round(value);
            valueView.setText(formatSliderDisplayValue(intVal, suffix, insetValue, valueScale));
            if (fromUser) {
                performSliderHaptic(s);
                updatePendingIntSliderValue(key, intVal, min, max);
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider s) {
            }

            @Override
            public void onStopTrackingTouch(Slider s) {
                updatePendingIntSliderValue(key, Math.round(s.getValue()), min, max);
            }
        });
        setTapClickListener(valueView, v -> {
            IntValueConsumer onValue = value -> {
                updatePendingIntSliderValue(key, value, min, max);
                valueView.setText(formatSliderDisplayValue(value, suffix, insetValue, valueScale));
                slider.setValue(value);
            };
            if (valueScale == 1) {
                showIntInputDialog(titleText, Math.round(slider.getValue()), min, max,
                        insetValue ? "" : suffix, onValue);
            } else {
                showDecimalInputDialog(titleText, Math.round(slider.getValue()), min, max,
                        valueScale, suffix, onValue);
            }
        });

        TextView applyButton = filledButton(I18n.get(R.string.core_action_apply), colorPrimary, Color.WHITE);
        setTapClickListener(applyButton,
                v -> applyPendingIntSliderValue(key, defaultValue, min, max, titleText));
        LinearLayout.LayoutParams applyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        applyLp.leftMargin = dp(8);
        header.addView(applyButton, applyLp);

        row.addView(header, matchWrap());
        row.addView(slider, matchWrap());
        root.addView(row, matchWrap());
    }

    void addSliderRowWithFallback(LinearLayout root, String titleText, String subtitleText, String key,
            int defaultValue, String fallbackKey, int fallbackDefaultValue, int min, int max, String suffix) {
        int initialValue = getIntValueWithFallback(key, defaultValue, fallbackKey, fallbackDefaultValue);
        addSliderRow(root, titleText, subtitleText, key, initialValue, min, max, suffix);
    }

    public void addDefaultableSliderRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValue, int min, int max, String suffix) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(16);
        header.addView(title, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(header, titleText, subtitleText);

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(14);
        valueView.setPadding(dp(10), dp(4), dp(10), dp(4));
        valueView.setBackground(roundRect(colorSurfaceSoft, 4));
        valueView.setMinHeight(dp(36));
        valueView.setGravity(Gravity.CENTER);
        int clamped = Math.max(min, Math.min(max, SettingsStore.normalizeLauncherStackParameter(
                key, readIntSetting(key, defaultValue))));
        valueView.setText(formatValue(clamped, suffix));
        header.addView(valueView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView resetButton = filledButton(I18n.get(R.string.core_action_default), colorSurfaceStrong, colorText);
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        resetLp.leftMargin = dp(8);
        header.addView(resetButton, resetLp);

        Slider slider = new Slider(this);
        slider.setValueFrom(min);
        slider.setValueTo(max);
        slider.setStepSize(1f);
        slider.setValue(clamped);
        slider.setLabelFormatter(value -> formatValue(Math.round(value), suffix));
        slider.addOnChangeListener((s, value, fromUser) -> {
            int intVal = Math.round(value);
            valueView.setText(formatValue(intVal, suffix));
            if (fromUser) {
                performSliderHaptic(s);
                putIntSetting(key, intVal);
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider s) {
            }

            @Override
            public void onStopTrackingTouch(Slider s) {
                putIntSetting(key, Math.round(s.getValue()));
            }
        });
        setTapClickListener(valueView, v -> showIntInputDialog(
                titleText,
                Math.round(slider.getValue()),
                min,
                max,
                suffix,
                value -> {
                    valueView.setText(formatValue(value, suffix));
                    slider.setValue(value);
                    putIntSetting(key, value);
                }));
        setTapClickListener(resetButton, v -> {
            int value = Math.max(min, Math.min(max,
                    SettingsStore.normalizeLauncherStackParameter(key, defaultValue)));
            valueView.setText(formatValue(value, suffix));
            slider.setValue(value);
            putIntSetting(key, value);
            showToast(I18n.get(R.string.core_setting_restored_default_fmt, titleText));
        });

        row.addView(header, matchWrap());
        row.addView(slider, matchWrap());
        root.addView(row, matchWrap());
    }

    public void addTextSettingRow(LinearLayout root, String titleText, String subtitleText,
            String key, String defaultValue, String emptyLabel) {
        addTextSettingRow(root, titleText, subtitleText, key, defaultValue, emptyLabel, null, false);
    }

    public TextView addTextSettingRow(LinearLayout root, String titleText, String subtitleText,
            String key, String defaultValue, String emptyLabel, String inputHint, boolean plainTextInput) {
        return addTextSettingRow(root, titleText, subtitleText, key, defaultValue, emptyLabel,
                inputHint, plainTextInput, I18n.get(R.string.core_action_clear), "");
    }

    public TextView addTextSettingRow(LinearLayout root, String titleText, String subtitleText,
            String key, String defaultValue, String emptyLabel, String inputHint, boolean plainTextInput,
            String neutralButtonText, String neutralValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(15);
        textColumn.addView(title, matchWrap());

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(13);
        valueView.setPadding(dp(10), dp(4), dp(10), dp(4));
        valueView.setBackground(roundRect(colorSurfaceSoft, 4));
        valueView.setMinHeight(dp(36));
        valueView.setGravity(Gravity.CENTER);
        valueView.setMaxLines(1);
        valueView.setMaxWidth(dp(180));
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        updateTextSettingLabel(valueView, readStringSetting(key, defaultValue), emptyLabel);
        setTapClickListener(valueView, v -> showTextInputDialog(
                titleText,
                readStringSetting(key, defaultValue),
                subtitleText,
                inputHint,
                plainTextInput,
                neutralButtonText,
                neutralValue,
                value -> {
                    putStringSetting(key, value);
                    updateTextSettingLabel(valueView, value, emptyLabel);
                }));

        row.addView(textColumn, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(row, titleText, subtitleText);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        valueLp.leftMargin = dp(12);
        row.addView(valueView, valueLp);
        root.addView(row, matchWrap());
        return valueView;
    }

    public void addChoiceRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValue, int[] values, String[] labels) {
        addChoiceRow(root, titleText, subtitleText, key, defaultValue, values, labels, null);
    }

    public void addChoiceRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValue, int[] values, String[] labels,
            java.util.function.IntConsumer onChanged) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(15);
        textColumn.addView(title, matchWrap());

        TextView valueView = new TextView(this);
        valueView.setTextColor(colorPrimary);
        valueView.setTextSize(13);
        valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valueView.setPadding(dp(12), dp(4), dp(12), dp(4));
        valueView.setBackground(roundRect(colorSurfaceStrong, 8));
        valueView.setMinHeight(dp(32));
        valueView.setGravity(Gravity.CENTER);
        valueView.setMaxWidth(dp(160));
        valueView.setMaxLines(1);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        int currentValue = readIntSetting(key, defaultValue);
        valueView.setText(resolveChoiceLabel(currentValue, values, labels));
        setTapClickListener(valueView, v -> showChoiceMenu(v, key, defaultValue, values, labels, valueView, onChanged));

        row.addView(textColumn, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        addHelpButton(row, titleText, subtitleText);
        row.addView(valueView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(row, matchWrap());
    }

    public void addMultiChoiceRow(LinearLayout root, String titleText, String subtitleText,
            String key, int defaultValue, int[] values, String[] labels, String emptyLabel) {
        settingsUiFactory.addMultiChoiceRow(root, titleText, subtitleText,
                key, defaultValue, values, labels, emptyLabel);
    }

    public TextView addActionButtonRow(LinearLayout root, String titleText, String subtitleText,
            String buttonText, Runnable action) {
        return settingsUiFactory.addActionButtonRow(root, titleText, subtitleText, buttonText, action);
    }

    public void applyAllPositionOffsets() {
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : POSITION_TUNING_KEYS) {
            int value = getPendingPositionOffsetValue(
                    key,
                    0,
                    getPositionOffsetMinTenthDp(key),
                    getPositionOffsetMaxTenthDp(key));
            editor.putInt(key, value);
        }
        SettingsStore.markPositionOffsetStorageVersion(editor);
        editor.apply();
        SettingsStore.notifyChanged(this);
        invalidatePreview();
        showToast(I18n.get(R.string.core_position_offsets_applied_toast));
    }

    public void resetAllPositionOffsets() {
        for (String key : POSITION_TUNING_KEYS) {
            updatePendingPositionOffsetValue(
                    key,
                    0,
                    getPositionOffsetMinTenthDp(key),
                    getPositionOffsetMaxTenthDp(key));
        }
        for (PositionOffsetSliderBinding binding : positionTuningSliderBindings) {
            binding.setValue(0);
        }
        showToast(I18n.get(R.string.core_position_offsets_reset_toast));
    }

    public void addDivider(LinearLayout root) {
        settingsUiFactory.addDivider(root);
    }

    public void addProfileSectionHeader(LinearLayout root, String titleText, String subtitleText) {
        settingsUiFactory.addProfileSectionHeader(root, titleText, subtitleText);
    }

    public void addHelpButton(LinearLayout row, String titleText, String message) {
        settingsUiFactory.addHelpButton(row, titleText, message);
    }

    public void showHelpDialog(String titleText, String message) {
        if (TextUtils.isEmpty(message)) {
            return;
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(titleText)
                .setMessage(message)
                .setPositiveButton(I18n.get(R.string.core_action_got_it), null)
                .show();
        attachDialogButtonHaptics(dialog);
    }

    void showChoiceMenu(View anchor, String key, int defaultValue,
            int[] values, String[] labels, TextView valueView) {
        showChoiceMenu(anchor, key, defaultValue, values, labels, valueView, null);
    }

    private void showChoiceMenu(View anchor, String key, int defaultValue,
            int[] values, String[] labels, TextView valueView, java.util.function.IntConsumer onChanged) {
        PopupMenu popup = new PopupMenu(this, anchor);
        int currentValue = readIntSetting(key, defaultValue);
        for (int i = 0; i < values.length && i < labels.length; i++) {
            popup.getMenu().add(0, values[i], i, labels[i]);
        }
        popup.setOnMenuItemClickListener(item -> {
            performTapHaptic(anchor);
            int selectedValue = item.getItemId();
            putIntSetting(key, selectedValue);
            valueView.setText(resolveChoiceLabel(selectedValue, values, labels));
            if (onChanged != null) onChanged.accept(selectedValue);
            return true;
        });
        popup.show();
        valueView.setText(resolveChoiceLabel(currentValue, values, labels));
    }

    int readIntSetting(String key, int defaultValue) {
        if (key != null && assistantGestureZoneDraft.containsKey(key)) {
            return assistantGestureZoneDraft.get(key);
        }
        return SettingsStore.readInt(prefs, key, defaultValue);
    }

    int readPositionOffsetTenthDpSetting(String key, int defaultValue) {
        return SettingsStore.readPositionOffsetTenthDp(prefs, key, defaultValue);
    }

    String resolveChoiceLabel(int value, int[] values, String[] labels) {
        for (int i = 0; i < values.length && i < labels.length; i++) {
            if (values[i] == value) {
                return labels[i];
            }
        }
        return labels.length > 0 ? labels[0] : "";
    }

    public String readStringSetting(String key, String defaultValue) {
        return SettingsStore.readString(prefs, key, defaultValue);
    }

    int getIntValueWithFallback(String key, int defaultValue, String fallbackKey, int fallbackDefaultValue) {
        if (prefs.contains(key)) {
            return SettingsStore.readInt(prefs, key, defaultValue);
        }
        return SettingsStore.readInt(prefs, fallbackKey, fallbackDefaultValue);
    }

    public void putBooleanSetting(String key, boolean value) {
        boolean weltWindowLinkChanged = SettingsStore.KEY_WELT_WINDOW_LINK_ENABLED.equals(key)
                && value != SettingsStore.readBoolean(prefs, key, SettingsStore.DEFAULT_WELT_WINDOW_LINK_ENABLED);
        prefs.edit().putBoolean(key, value).apply();
        SettingsStore.notifyChanged(this);
        invalidatePreview();
        switch (key) {
            case SettingsStore.KEY_WORKSPACE_LINK_ENABLED,
                 SettingsStore.KEY_WORKSPACE_TILE_ENABLED,
                 SettingsStore.KEY_ONE_HANDED_MODE_ENABLED,
                 SettingsStore.KEY_ASSISTANT_GESTURE_ENABLED,
                 SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                 SettingsStore.KEY_ASSISTANT_GESTURE_FAR_ENABLED,
                 SettingsStore.KEY_WINDOWMODE_SIDE_GESTURE_ENABLED,
                 SettingsStore.KEY_CORNER_GESTURE_SPLIT_ENABLED,
                 SettingsStore.KEY_CORNER_GESTURE_FAR_ENABLED -> checkWorkspaceRegistrationChange();
        }
        if (weltWindowLinkChanged) {
            confirmSystemUiRestart(I18n.get(R.string.core_welt_link_restart_msg));
        }
    }

    public void putIntSetting(String key, int value) {
        if (key != null && key.startsWith("assistant_gesture_zone_")
                && !assistantGestureZoneDraft.isEmpty()) {
            putAssistantGestureZoneDraft(key, value);
            return;
        }
        SharedPreferences.Editor editor = prefs.edit().putInt(key, value);
        if (SettingsStore.isPositionOffsetKey(key)) {
            SettingsStore.markPositionOffsetStorageVersion(editor);
        }
        editor.apply();
        SettingsStore.notifyChanged(this);
        invalidatePreview();
        if (SettingsStore.KEY_ONE_HANDED_MODE_ACTION.equals(key)
                || SettingsStore.KEY_SIDE_GESTURE_MODE.equals(key)) {
            checkWorkspaceRegistrationChange();
        }
    }

    private void checkWorkspaceRegistrationChange() {
        ModuleConfig.WorkspaceRegistration current = ModuleConfig.readWorkspaceRegistration(prefs);
        ModuleConfig.WorkspaceRegistration previous = workspaceRegistration;
        workspaceRegistration = current;
        if (previous.equals(current) || isFinishing() || isDestroyed()) {
            return;
        }
        if (previous.required() != current.required()) {
            confirmDeviceRestart(I18n.get(current.required()
                    ? R.string.core_workspace_enabled_reboot_msg
                    : R.string.core_workspace_disabled_reboot_msg), I18n.get(R.string.core_action_later));
            return;
        }
        if (previous.oneHanded() != current.oneHanded() || previous.link() != current.link()) {
            confirmSystemUiRestart(I18n.get(R.string.core_workspace_entry_restart_msg));
        }
    }

    public void beginAssistantGestureZoneDraft() {
        if (keepAssistantGestureZoneDraft) {
            keepAssistantGestureZoneDraft = false;
            return;
        }
        assistantGestureZoneDraft.clear();
        for (String key : assistantGestureZoneDraftKeys()) {
            assistantGestureZoneDraft.put(key, SettingsStore.readInt(prefs, key,
                    SettingsStore.defaultInt(key)));
        }
    }

    private String[] assistantGestureZoneDraftKeys() {
        return new String[] {
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_RADIUS_DP,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_CORE_PERCENT,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FADE_IN_MS,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_SHORT_COLOR,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_LONG_COLOR,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FAR_COLOR,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR
        };
    }

    public int readAssistantGestureZoneDraft(String key, int defaultValue) {
        Integer value = assistantGestureZoneDraft.get(key);
        return value != null ? value : readIntSetting(key, defaultValue);
    }

    public void putAssistantGestureZoneDraft(String key, int value) {
        assistantGestureZoneDraft.put(key, value);
    }

    public void saveAssistantGestureZoneAppearance() {
        SharedPreferences.Editor editor = prefs.edit();
        for (Map.Entry<String, Integer> entry : assistantGestureZoneDraft.entrySet()) {
            editor.putInt(entry.getKey(), entry.getValue());
        }
        editor.apply();
        assistantGestureZoneDraft.clear();
        for (String key : assistantGestureZoneDraftKeys()) {
            assistantGestureZoneDraft.put(key, SettingsStore.readInt(prefs, key,
                    SettingsStore.defaultInt(key)));
        }
        SettingsStore.notifyChanged(this);
        invalidatePreview();
        showToast(I18n.get(R.string.core_gesture_zone_appearance_saved_toast));
    }

    public void resetAssistantGestureZoneAppearance() {
        String[] keys = assistantGestureZoneDraftKeys();
        assistantGestureZoneDraft.clear();
        for (String key : keys) assistantGestureZoneDraft.put(key, SettingsStore.defaultInt(key));
        keepAssistantGestureZoneDraft = true;
        showToast(I18n.get(R.string.core_reset_defaults_tap_save_toast));
        recreate();
    }

    public void putStringSetting(String key, String value) {
        prefs.edit().putString(key, value == null ? "" : value).apply();
        SettingsStore.notifyChanged(this);
        invalidatePreview();
    }

    public void resetLauncherStackParams() {
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : SettingsStore.LAUNCHER_STACK_PARAMETER_KEYS) {
            editor.putInt(key, SettingsStore.defaultInt(key));
        }
        editor.apply();
        SettingsStore.notifyChanged(this);
        invalidatePreview();
        showToast(I18n.get(R.string.core_recents_params_reset_toast));
        recreate();
    }

    public void exportLauncherStackParamsToClipboard() {
        try {
            JSONObject root = new JSONObject();
            JSONObject settings = new JSONObject();
            root.put("schema", "flyme_status_bar_sizer_stack_recents");
            root.put("version", 1);
            for (String key : SettingsStore.LAUNCHER_STACK_PARAMETER_KEYS) {
                settings.put(key, SettingsStore.normalizeLauncherStackParameter(
                        key,
                        readIntSetting(key, SettingsStore.defaultInt(key))));
            }
            root.put("settings", settings);
            ClipboardManager clipboard =
                    (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText(
                        "launcher_stack_params",
                        root.toString(2)));
            }
            showTextInputDialog(
                    I18n.get(R.string.core_recents_export_title),
                    root.toString(2),
                    I18n.get(R.string.core_copied_to_clipboard),
                    "",
                    true,
                    I18n.get(R.string.core_action_close),
                    root.toString(2),
                    value -> {
                    });
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_export_failed_fmt, t.getMessage()));
        }
    }

    public void showImportLauncherStackParamsDialog() {
        showTextInputDialog(
                I18n.get(R.string.core_recents_import_title),
                readClipboardText(),
                I18n.get(R.string.core_recents_import_message),
                "{\"schema\":\"flyme_status_bar_sizer_stack_recents\"...}",
                true,
                I18n.get(R.string.core_action_clear),
                "",
                this::importLauncherStackParams);
    }

    private void importLauncherStackParams(String text) {
        try {
            JSONObject root = new JSONObject(text == null ? "" : text.trim());
            if (!"flyme_status_bar_sizer_stack_recents".equals(root.optString("schema"))
                    || root.optInt("version", 0) != 1) {
                showToast(I18n.get(R.string.core_import_failed_invalid_format));
                return;
            }
            JSONObject settings = root.optJSONObject("settings");
            if (settings == null) {
                showToast(I18n.get(R.string.core_import_failed_missing_settings));
                return;
            }
            int count = 0;
            SharedPreferences.Editor editor = prefs.edit();
            for (String key : SettingsStore.LAUNCHER_STACK_PARAMETER_KEYS) {
                if (!settings.has(key)) {
                    continue;
                }
                editor.putInt(key, SettingsStore.normalizeLauncherStackParameter(
                        key,
                        settings.optInt(key, SettingsStore.defaultInt(key))));
                count++;
            }
            if (count <= 0) {
                showToast(I18n.get(R.string.core_import_failed_no_usable_params));
                return;
            }
            editor.apply();
            SettingsStore.notifyChanged(this);
            invalidatePreview();
            showToast(I18n.get(R.string.core_recents_params_imported_toast));
            recreate();
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_import_failed_fmt, t.getMessage()));
        }
    }

    private String readClipboardText() {
        try {
            ClipboardManager clipboard =
                    (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null || !clipboard.hasPrimaryClip()
                    || clipboard.getPrimaryClip() == null
                    || clipboard.getPrimaryClip().getItemCount() <= 0) {
                return "";
            }
            CharSequence text = clipboard.getPrimaryClip().getItemAt(0).coerceToText(this);
            return text == null ? "" : text.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    public void testLaunchMBackIntent() {
        testLaunchIntentSetting(
                SettingsStore.KEY_MBACK_LONG_TOUCH_INTENT_URI,
                SettingsStore.DEFAULT_MBACK_LONG_TOUCH_INTENT_URI);
    }

    public void openCarLinkAppManagement() {
        try {
            Intent intent = new Intent();
            intent.setClassName(PACKAGE_CARLINK, CARLINK_APP_MANAGER);
            intent.setData(Uri.parse("carlink://com.upuphone.carlink/linksettings"));
            intent.putExtra("carId", "");
            startActivity(intent);
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_carlink_app_mgmt_open_failed_toast));
        }
    }

    public void testLaunchLauncherAicyTarget() {
        testLaunchIntentSetting(
                SettingsStore.KEY_LAUNCHER_AICY_ENTRY_TARGET,
                SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TARGET,
                true);
    }

    private void testLaunchIntentSetting(String key, String defaultValue) {
        testLaunchIntentSetting(key, defaultValue, false);
    }

    private void testLaunchIntentSetting(String key, String defaultValue, boolean allowPackageName) {
        String raw = readStringSetting(
                key,
                defaultValue);
        if (TextUtils.isEmpty(raw) || TextUtils.isEmpty(raw.trim())) {
            showToast(I18n.get(R.string.core_test_launch_empty_url_toast));
            return;
        }
        try {
            Intent intent;
            String trimmed = raw.trim();
            if (trimmed.startsWith("intent:") || trimmed.contains("#Intent;")) {
                intent = Intent.parseUri(trimmed, Intent.URI_INTENT_SCHEME);
            } else if (allowPackageName
                    && trimmed.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) {
                if (Build.VERSION.SDK_INT >= 33) {
                    getPackageManager()
                            .getLaunchIntentSenderForPackage(trimmed)
                            .sendIntent(this, 0, null, null, null);
                    showToast(I18n.get(R.string.core_test_launch_sent_toast));
                    return;
                }
                intent = getPackageManager().getLaunchIntentForPackage(trimmed);
                if (intent == null) {
                    throw new IllegalArgumentException(I18n.get(R.string.core_test_launch_no_main_activity));
                }
            } else {
                intent = new Intent(Intent.ACTION_VIEW, Uri.parse(trimmed));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            showToast(I18n.get(R.string.core_test_launch_sent_toast));
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_test_launch_failed_fmt,
                    t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
        }
    }

    public void invalidatePreview() {
    }

    public void resetAllSettings() {
        prefs.edit().clear().apply();
        SettingsStore.notifyChanged(this);
        invalidatePreview();
        showToast(I18n.get(R.string.core_reset_all_done_toast));
        recreate();
    }

    public void confirmResetAllSettings() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_reset_all_title))
                .setMessage(I18n.get(R.string.core_reset_all_message))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_reset_all_confirm), (d, which) -> resetAllSettings())
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    String formatValue(int value, String suffix) {
        return suffix == null || suffix.length() == 0 ? Integer.toString(value) : value + suffix;
    }

    String formatOffsetValue(int valueTenthDp) {
        float offsetDp = SettingsStore.positionOffsetTenthDpToDp(valueTenthDp);
        return String.format(Locale.US, "%s%.1fdp", offsetDp > 0f ? "+" : "", offsetDp);
    }

    String formatDpValue(int value, int scale) {
        float offsetDp = value / (float) scale;
        return String.format(Locale.US, scale == 100 ? "%s%.2fdp" : "%s%.1fdp",
                offsetDp > 0f ? "+" : "", offsetDp);
    }

    int getPositionOffsetMinTenthDp(String key) {
        if (SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP.equals(key)) {
            return SettingsStore.CLOCK_RIGHT_PADDING_OFFSET_MIN_TENTH_DP;
        }
        return POSITION_OFFSET_MIN_TENTH_DP;
    }

    int getPositionOffsetMaxTenthDp(String key) {
        if (SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP.equals(key)) {
            return SettingsStore.CLOCK_RIGHT_PADDING_OFFSET_MAX_TENTH_DP;
        }
        return POSITION_OFFSET_MAX_TENTH_DP;
    }

    String formatInsetValue(int value) {
        return value < 0 ? I18n.get(R.string.core_system_default) : value + "dp";
    }

    public void startExportConfig() {
        pendingExportFeatures.clear();
        ConfigFeatureSelectionDialog.show(
                this,
                I18n.get(R.string.core_backup_select_export_title),
                I18n.get(R.string.core_backup_choose_file),
                null,
                selected -> {
                    pendingExportFeatures.addAll(selected);
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("application/json");
                    intent.putExtra(Intent.EXTRA_TITLE, "flyme_status_bar_sizer_module_config.json");
                    try {
                        startActivityForResult(intent, REQUEST_EXPORT_CONFIG);
                    } catch (ActivityNotFoundException e) {
                        pendingExportFeatures.clear();
                        showToast(I18n.get(R.string.core_backup_no_file_picker_toast));
                    }
                });
    }

    public void startImportConfig() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQUEST_IMPORT_CONFIG);
    }

    private void exportConfig(Uri uri) {
        if (pendingExportFeatures.isEmpty()) {
            showToast(I18n.get(R.string.core_backup_select_at_least_one));
            return;
        }
        try (OutputStream output = getContentResolver().openOutputStream(uri)) {
            if (output == null) {
                showToast(I18n.get(R.string.core_backup_open_export_file_failed));
                return;
            }
            JSONObject root = ConfigBackup.exportSettings(prefs, pendingExportFeatures);
            output.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            showToast(I18n.get(R.string.core_backup_exported_toast));
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_export_failed_fmt, t.getMessage()));
        } finally {
            pendingExportFeatures.clear();
        }
    }

    private void importConfig(Uri uri) {
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) {
                showToast(I18n.get(R.string.core_backup_open_import_file_failed));
                return;
            }
            JSONObject root = ConfigBackup.readBackup(readText(input));
            showImportFeatureDialog(root);
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_import_failed_fmt, t.getMessage()));
        }
    }

    private void showImportFeatureDialog(JSONObject root) {
        ConfigFeatureSelectionDialog.show(
                this,
                I18n.get(R.string.core_backup_select_import_title),
                I18n.get(R.string.core_action_next),
                ConfigBackup.includedFeatures(root),
                selected -> confirmImportConfig(root, selected));
    }

    private void confirmImportConfig(JSONObject root, Set<ConfigBackup.Feature> selectedFeatures) {
        ScrollView scroll = ConfigFeatureSelectionDialog.createBoundedScrollView(this, 0.52f);
        scroll.setPadding(dp(24), dp(8), dp(24), dp(4));
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (ConfigBackup.Category category : ConfigBackup.CATEGORIES) {
            boolean hasHeader = false;
            for (ConfigBackup.Feature feature : category.features()) {
                if (!selectedFeatures.contains(feature)) continue;
                if (!hasHeader) {
                    TextView header = new TextView(this);
                    header.setText(category.label());
                    header.setTextSize(14);
                    header.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    header.setTextColor(colorText);
                    list.addView(header, list.getChildCount() == 0 ? matchWrap() : matchWrapWithTop(10));
                    hasHeader = true;
                }
                TextView item = new TextView(this);
                item.setText(feature.label());
                item.setTextSize(14);
                item.setTextColor(colorSubtext);
                item.setPadding(dp(8), dp(3), 0, dp(2));
                list.addView(item, matchWrap());
            }
        }
        scroll.addView(list, matchWrap());

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(I18n.get(R.string.core_backup_confirm_import_title))
                .setView(scroll)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_backup_confirm_import_action), (d, which) -> {
                    ConfigBackup.importSettings(prefs, root, selectedFeatures);
                    SettingsStore.notifyChanged(this);
                    invalidatePreview();
                    showToast(I18n.get(R.string.core_backup_imported_toast));
                    recreate();
                })
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    String readText(InputStream input) throws java.io.IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        return output.toString(StandardCharsets.UTF_8.name());
    }

    public void showIntInputDialog(String titleText, int currentValue, int min, int max, String suffix,
            IntValueConsumer consumer) {
        TextInputLayout textInputLayout = new TextInputLayout(this);
        textInputLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        textInputLayout.setHint(min + " ~ " + max + (suffix == null ? "" : " " + suffix));

        TextInputEditText input = new TextInputEditText(textInputLayout.getContext());
        input.setText(String.valueOf(currentValue));
        input.setSelection(input.getText().length());
        input.setInputType(min < 0
                ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                : InputType.TYPE_CLASS_NUMBER);
        textInputLayout.addView(input);

        FrameLayout container = new FrameLayout(this);
        int padH = dp(24);
        int padV = dp(12);
        container.setPadding(padH, padV, padH, 0);
        container.addView(textInputLayout, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(titleText)
                .setMessage(I18n.get(R.string.core_input_range_int_fmt, min, max, suffix == null ? "" : suffix))
                .setView(container)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_confirm), (dialogInterface, which) -> {
                    String text = input.getText() == null ? "" : input.getText().toString().trim();
                    if (text.length() == 0) {
                        showToast(I18n.get(R.string.core_input_enter_number_toast));
                        return;
                    }
                    try {
                        int value = Integer.parseInt(text);
                        int clamped = Math.max(min, Math.min(max, value));
                        consumer.accept(clamped);
                    } catch (NumberFormatException ignored) {
                        showToast(I18n.get(R.string.core_input_invalid_format_toast));
                    }
                })
                .show();
        attachDialogButtonHaptics(dialog);
    }

    void showDecimalInputDialog(String titleText, int currentValueTenthDp,
            int minTenthDp, int maxTenthDp, IntValueConsumer consumer) {
        showDecimalInputDialog(titleText, currentValueTenthDp, minTenthDp, maxTenthDp, 10, consumer);
    }

    void showDecimalInputDialog(String titleText, int currentValue,
            int min, int max, int scale, IntValueConsumer consumer) {
        showDecimalInputDialog(titleText, currentValue, min, max, scale, "dp", consumer);
    }

    private void showDecimalInputDialog(String titleText, int currentValue,
            int min, int max, int scale, String suffix, IntValueConsumer consumer) {
        TextInputLayout textInputLayout = new TextInputLayout(this);
        textInputLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        textInputLayout.setHint(String.format(Locale.US, scale == 100 ? "%.2f ~ %.2f %s" : "%.1f ~ %.1f %s",
                min / (float) scale, max / (float) scale, suffix == null ? "" : suffix));

        TextInputEditText input = new TextInputEditText(textInputLayout.getContext());
        input.setText(String.format(Locale.US, scale == 100 ? "%.2f" : "%.1f",
                currentValue / (float) scale));
        input.setSelection(input.getText().length());
        input.setInputType((min < 0
                ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED
                : InputType.TYPE_CLASS_NUMBER)
                | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        textInputLayout.addView(input);

        FrameLayout container = new FrameLayout(this);
        int padH = dp(24);
        int padV = dp(12);
        container.setPadding(padH, padV, padH, 0);
        container.addView(textInputLayout, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(titleText)
                .setMessage(I18n.get(R.string.core_input_range_decimal_fmt,
                        String.format(Locale.US, "%s%s", min / (float) scale, suffix),
                        String.format(Locale.US, "%s%s", max / (float) scale, suffix)))
                .setView(container)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_confirm), (dialogInterface, which) -> {
                    String text = input.getText() == null ? "" : input.getText().toString().trim();
                    if (text.length() == 0) {
                        showToast(I18n.get(R.string.core_input_enter_number_toast));
                        return;
                    }
                    try {
                        int value = parseOffsetInput(text, scale);
                        int clamped = Math.max(min, Math.min(max, value));
                        consumer.accept(clamped);
                    } catch (NumberFormatException ignored) {
                        showToast(I18n.get(R.string.core_input_decimal_precision_fmt,
                                scale == 100 ? "0.01" : "0.1", suffix));
                    }
                })
                .show();
        attachDialogButtonHaptics(dialog);
    }

    void showTextInputDialog(String titleText, String currentValue, String message,
            String inputHint, boolean plainTextInput, TextValueConsumer consumer) {
        showTextInputDialog(titleText, currentValue, message, inputHint, plainTextInput,
                I18n.get(R.string.core_action_clear), "", consumer);
    }

    void showTextInputDialog(String titleText, String currentValue, String message,
            String inputHint, boolean plainTextInput, String neutralButtonText,
            String neutralValue, TextValueConsumer consumer) {
        TextInputLayout textInputLayout = new TextInputLayout(this);
        textInputLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        if (inputHint != null && !inputHint.isEmpty()) {
            textInputLayout.setHint(inputHint);
        }

        TextInputEditText input = new TextInputEditText(textInputLayout.getContext());
        input.setText(currentValue == null ? "" : currentValue);
        input.setSelection(input.getText().length());
        if (plainTextInput) {
            input.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        } else {
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        }
        input.setMinLines(2);
        input.setMaxLines(6);
        textInputLayout.addView(input);

        FrameLayout container = new FrameLayout(this);
        int padH = dp(24);
        int padV = dp(12);
        container.setPadding(padH, padV, padH, 0);
        container.addView(textInputLayout, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(titleText)
                .setView(container)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_confirm), (dialogInterface, which) ->
                        consumer.accept(input.getText() == null ? "" : input.getText().toString().trim()));
        if (message != null && !message.isEmpty()) {
            builder.setMessage(message);
        }
        if (neutralButtonText != null) {
            builder.setNeutralButton(neutralButtonText,
                    (dialogInterface, which) -> consumer.accept(neutralValue));
        }
        AlertDialog dialog = builder.show();
        attachDialogButtonHaptics(dialog);
    }

    void updateTextSettingLabel(TextView valueView, String value, String emptyLabel) {
        if (TextUtils.isEmpty(value)) {
            valueView.setText(emptyLabel);
            return;
        }
        valueView.setText(value);
    }

    int getPendingIntSliderValue(String key, int defaultValue, int min, int max) {
        Integer pending = pendingIntSliderValues.get(key);
        if (pending != null) {
            return Math.max(min, Math.min(max, pending));
        }
        int clamped = Math.max(min, Math.min(max, readIntSetting(key, defaultValue)));
        pendingIntSliderValues.put(key, clamped);
        return clamped;
    }

    void updatePendingIntSliderValue(String key, int value, int min, int max) {
        pendingIntSliderValues.put(key, Math.max(min, Math.min(max, value)));
    }

    void applyPendingIntSliderValue(String key, int defaultValue, int min, int max, String titleText) {
        int value = getPendingIntSliderValue(key, defaultValue, min, max);
        putIntSetting(key, value);
        showToast(I18n.get(R.string.core_setting_applied_fmt, titleText));
    }

    void applyPendingPositionOffsetValue(String key, int defaultValueTenthDp,
            int minTenthDp, int maxTenthDp, String titleText) {
        int value = getPendingPositionOffsetValue(key, defaultValueTenthDp, minTenthDp, maxTenthDp);
        putIntSetting(key, value);
        showToast(I18n.get(R.string.core_setting_applied_fmt, titleText));
    }

    int getPendingPositionOffsetValue(String key, int defaultValue, int min, int max) {
        Integer pending = pendingPositionOffsetValues.get(key);
        if (pending != null) {
            return Math.max(min, Math.min(max, pending));
        }
        int clamped = Math.max(min, Math.min(max, readPositionOffsetTenthDpSetting(key, defaultValue)));
        pendingPositionOffsetValues.put(key, clamped);
        return clamped;
    }

    void updatePendingPositionOffsetValue(String key, int value, int min, int max) {
        pendingPositionOffsetValues.put(key, Math.max(min, Math.min(max, value)));
    }

    int sliderProgressToPositionOffsetTenthDp(int progress, int minTenthDp, int maxTenthDp) {
        int minDp = minTenthDp / 10;
        int maxDp = maxTenthDp / 10;
        int coarseDp = minDp + progress;
        return Math.max(minTenthDp, Math.min(maxTenthDp, coarseDp * 10));
    }

    int positionOffsetTenthDpToSliderProgress(int valueTenthDp, int minTenthDp, int maxTenthDp) {
        int minDp = minTenthDp / 10;
        int maxDp = maxTenthDp / 10;
        int coarseDp = Math.max(minDp, Math.min(maxDp,
                Math.round(SettingsStore.positionOffsetTenthDpToDp(valueTenthDp))));
        return coarseDp - minDp;
    }

    String formatOffsetInputRangeHint(int minTenthDp, int maxTenthDp) {
        return String.format(Locale.US, "%.1f ~ %.1f",
                SettingsStore.positionOffsetTenthDpToDp(minTenthDp),
                SettingsStore.positionOffsetTenthDpToDp(maxTenthDp));
    }

    int parseOffsetInputToTenthDp(String text) {
        return parseOffsetInput(text, 10);
    }

    int parseOffsetInput(String text, int scale) {
        String normalized = text == null ? "" : text.trim().replace(',', '.');
        if (normalized.length() == 0) {
            throw new NumberFormatException("empty");
        }
        BigDecimal value = new BigDecimal(normalized);
        BigDecimal scaled = value.multiply(BigDecimal.valueOf(scale)).setScale(0, RoundingMode.HALF_UP);
        return scaled.intValueExact();
    }

    private String formatSliderDisplayValue(int value, String suffix, boolean insetValue, int valueScale) {
        if (valueScale != 1) return String.format(Locale.US, "%.1f%s", value / (float) valueScale, suffix);
        return insetValue ? formatInsetValue(value) : formatValue(value, suffix);
    }

    public void setTapClickListener(View view, View.OnClickListener listener) {
        if (view == null || listener == null) {
            return;
        }
        view.setHapticFeedbackEnabled(true);
        view.setFocusable(true);
        view.setClipToOutline(true);
        if (!(view.getForeground() instanceof RippleDrawable)) {
            view.setForeground(new RippleDrawable(
                    ColorStateList.valueOf(0x242F6FED), null, roundRect(Color.WHITE, 0)));
        }
        view.setOnClickListener(v -> {
            performTapHaptic(v);
            listener.onClick(v);
        });
    }

    public void styleSwitch(MaterialSwitch toggle) {
        if (toggle == null) {
            return;
        }
        toggle.setShowText(false);
        toggle.setMinHeight(dp(48));
    }

    public void styleSwitch(Switch toggle) {
        if (toggle == null) {
            return;
        }
        toggle.setShowText(false);
        toggle.setSplitTrack(false);
        toggle.setSwitchMinWidth(dp(52));
        toggle.setMinWidth(dp(52));
        toggle.setMinHeight(dp(48));
        toggle.setTrackTintList(null);
        toggle.setThumbTintList(null);
        toggle.setTrackDrawable(buildSwitchTrackDrawable());
        toggle.setThumbDrawable(buildSwitchThumbDrawable());
    }

    public void styleSeekBar(SeekBar seekBar) {
        if (seekBar == null) {
            return;
        }
        ColorStateList activeTint = ColorStateList.valueOf(colorPrimary);
        ColorStateList inactiveTint = ColorStateList.valueOf(colorSurfaceStrong);
        seekBar.setThumbTintList(activeTint);
        seekBar.setProgressTintList(activeTint);
        seekBar.setSecondaryProgressTintList(inactiveTint);
        seekBar.setProgressBackgroundTintList(inactiveTint);
    }

    public void styleDialog(AlertDialog dialog) {
        if (dialog == null) {
            return;
        }
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(roundRect(colorSurfaceSoft, 28));
        }
        TextView positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        TextView negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        TextView neutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        if (positive != null) {
            positive.setTextColor(colorPrimary);
            positive.setBackgroundColor(Color.TRANSPARENT);
            positive.setMinHeight(dp(48));
        }
        if (negative != null) {
            negative.setTextColor(colorPrimary);
        }
        if (neutral != null) {
            neutral.setTextColor(colorPrimary);
        }
    }

    public void styleDialog(android.app.AlertDialog dialog) {
        if (dialog == null) {
            return;
        }
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(roundRect(colorSurfaceSoft, 28));
        }
        TextView positive = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
        TextView negative = dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
        TextView neutral = dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL);
        if (positive != null) {
            positive.setTextColor(colorPrimary);
            positive.setBackgroundColor(Color.TRANSPARENT);
            positive.setMinHeight(dp(48));
        }
        if (negative != null) {
            negative.setTextColor(colorPrimary);
        }
        if (neutral != null) {
            neutral.setTextColor(colorPrimary);
        }
    }

    private StateListDrawable buildSwitchTrackDrawable() {
        StateListDrawable drawable = new StateListDrawable();
        drawable.addState(new int[]{android.R.attr.state_checked},
                buildSwitchTrackShape(colorPrimary));
        drawable.addState(new int[0], buildSwitchTrackShape(colorSurfaceStrong));
        return drawable;
    }

    private StateListDrawable buildSwitchThumbDrawable() {
        StateListDrawable drawable = new StateListDrawable();
        drawable.addState(new int[]{android.R.attr.state_checked},
                buildSwitchThumbShape(Color.WHITE, colorPrimary));
        drawable.addState(new int[0], buildSwitchThumbShape(Color.WHITE, colorStroke));
        return drawable;
    }

    private GradientDrawable buildSwitchTrackShape(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(color);
        drawable.setCornerRadius(dp(999));
        drawable.setSize(dp(44), dp(24));
        return drawable;
    }

    private GradientDrawable buildSwitchThumbShape(int color, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        drawable.setStroke(dp(1), strokeColor);
        drawable.setSize(dp(20), dp(20));
        return drawable;
    }

    public void performTapHaptic(View view) {
        if (view == null) {
            return;
        }
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    }

    void performSliderHaptic(View view) {
        if (view == null) {
            return;
        }
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    public void attachDialogButtonHaptics(AlertDialog dialog) {
        if (dialog == null) {
            return;
        }
        attachPressHaptic(dialog.getButton(AlertDialog.BUTTON_POSITIVE));
        attachPressHaptic(dialog.getButton(AlertDialog.BUTTON_NEGATIVE));
        attachPressHaptic(dialog.getButton(AlertDialog.BUTTON_NEUTRAL));
    }

    public void attachDialogButtonHaptics(android.app.AlertDialog dialog) {
        if (dialog == null) {
            return;
        }
        attachPressHaptic(dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE));
        attachPressHaptic(dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE));
        attachPressHaptic(dialog.getButton(android.app.AlertDialog.BUTTON_NEUTRAL));
    }

    void attachPressHaptic(View view) {
        if (view == null) {
            return;
        }
        view.setHapticFeedbackEnabled(true);
        view.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                performTapHaptic(v);
            }
            return false;
        });
    }

    public void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    public void checkForUpdatesManually() {
        checkForUpdates(true);
    }

    private void checkForUpdates(boolean manual) {
        if (updateCheckRunning) {
            if (manual) {
                showToast(I18n.get(R.string.core_update_checking_toast));
            }
            return;
        }
        if (!manual && updateCheckStarted) {
            return;
        }
        updateCheckStarted = true;
        updateCheckRunning = true;
        new Thread(() -> {
            ReleaseUpdateChecker.Result result = ReleaseUpdateChecker.check(BuildConfig.VERSION_NAME);
            scopeHandler.post(() -> {
                updateCheckRunning = false;
                if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                    return;
                }
                handleUpdateResult(result, manual);
            });
        }, "release-update-check").start();
    }

    private void handleUpdateResult(ReleaseUpdateChecker.Result result, boolean manual) {
        ReleaseUpdateChecker.ReleaseInfo release = result.release();
        if (!result.isSuccessful()) {
            if (manual) {
                showToast(I18n.get(R.string.core_update_check_failed_toast));
            }
            return;
        }
        if (release == null) {
            if (manual) {
                showToast(I18n.get(R.string.core_update_already_latest_toast));
            }
            return;
        }
        if (!manual && release.version().equals(
                prefs.getString(SettingsStore.KEY_UPDATE_LAST_PROMPTED_VERSION, ""))) {
            return;
        }
        prefs.edit().putString(SettingsStore.KEY_UPDATE_LAST_PROMPTED_VERSION, release.version()).apply();
        String changelog = release.changelog().isEmpty()
                ? I18n.get(R.string.core_update_no_changelog) : release.changelog();
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_update_new_version_title))
                .setMessage(I18n.get(R.string.core_update_dialog_message_fmt,
                        BuildConfig.VERSION_NAME, release.version(), changelog))
                .setNegativeButton(I18n.get(R.string.core_action_later), null)
                .setPositiveButton(I18n.get(R.string.core_update_open_release_page),
                        (d, which) -> openExternalLink(release.pageUrl()))
                .create();
        dialog.setOnShowListener(d -> attachDialogButtonHaptics(dialog));
        dialog.show();
    }

    public void bindHomeModuleCard(View card) {
        homeModuleCard = card;
        updateHomeModuleStatusView();
    }

    public void updateHomeModuleStatusView() {
        HomePageController.renderHomeModuleStatus(this, homeModuleCard,
                latestEnabledScope, latestModuleStatus, scopeLoaded);
    }

    public void showQuickRestartSheet() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (quickRestartSheet != null && quickRestartSheet.isShowing()) {
            return;
        }
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        restartCardContent = content;
        BottomSheetDialog dialog = HomePageController.createQuickRestartSheet(this, content);
        quickRestartSheet = dialog;
        dialog.setOnDismissListener(d -> {
            if (quickRestartSheet == dialog) {
                quickRestartSheet = null;
                restartCardContent = null;
            }
        });
        if (scopeLoaded && latestEnabledScope != null) {
            HomePageController.renderRestartTargets(this, content, latestEnabledScope, false);
        } else {
            HomePageController.renderRestartTargets(this, content, null, true);
            refreshRestartScope();
        }
        dialog.show();
    }

    public void bindModuleStatusCard(View card) {
        moduleStatusCard = card;
    }

    public void bindModuleStatusDetails(Consumer<ModuleStatusReader.Snapshot> renderer) {
        moduleStatusDetailsRenderer = renderer;
    }

    public void bindRestartCardContent(LinearLayout content) {
        restartCardContent = content;
        HomePageController.renderRestartTargets(this, content, null, true);
    }

    public void refreshRestartScope() {
        if (!scopeRefreshActive) {
            return;
        }
        int generation = ++scopeRefreshGeneration;
        if (restartCardContent != null) {
            HomePageController.renderRestartTargets(this, restartCardContent, null, true);
        }
        new Thread(() -> {
            Set<String> scope = RemoteSettingsSync.readEnabledScope();
            scopeHandler.post(() -> {
                if (!scopeRefreshActive || generation != scopeRefreshGeneration) {
                    return;
                }
                latestEnabledScope = scope;
                scopeLoaded = true;
                if (restartCardContent != null) {
                    HomePageController.renderRestartTargets(this, restartCardContent, scope, false);
                }
                updateHomeModuleStatusView();
                requestModuleStatus(scope);
                if (refreshSearchResults != null) refreshSearchResults.run();
            });
        }, "module-scope-reader").start();
    }

    public void refreshModuleStatus() {
        if (latestEnabledScope != null) {
            requestModuleStatus(latestEnabledScope);
        } else {
            refreshRestartScope();
        }
    }

    private void requestModuleStatus(Set<String> scope) {
        if (!scopeRefreshActive || !displaysModuleStatus(currentPage)
                || (moduleStatusCard == null && homeModuleCard == null)) {
            return;
        }
        cancelModuleStatusRefresh();
        int generation = moduleStatusGeneration;
        ModuleStatusReader.request(this, scope, snapshot -> {
            if (generation != moduleStatusGeneration) return;
            latestModuleStatus = snapshot;
            if (moduleStatusCard != null) {
                AdvancedDebugPageController.renderModuleStatus(this, moduleStatusCard,
                        snapshot.installed(), snapshot.pendingPoints());
            }
            updateHomeModuleStatusView();
            if (currentPage == Page.MODULE_STATUS) {
                moduleStatusDetailsRenderer.accept(snapshot);
            }
            if (scope != null && !scope.isEmpty()) {
                scopeHandler.postDelayed(moduleStatusRefreshRunnable, MODULE_STATUS_REFRESH_INTERVAL_MS);
            }
        });
    }

    private static boolean displaysModuleStatus(Page page) {
        return page == Page.HOME || page == Page.ADVANCED_DEBUG || page == Page.MODULE_STATUS;
    }

    private void cancelModuleStatusRefresh() {
        moduleStatusGeneration++;
        scopeHandler.removeCallbacks(moduleStatusRefreshRunnable);
    }

    public boolean isRestartTargetInstalled(RestartTarget target) {
        if (target == RestartTarget.FRAMEWORK) {
            return true;
        }
        try {
            getPackageManager().getPackageInfo(target.packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public void restartModuleProcess(ModuleStatusReader.RunningProcess process, String label) {
        if (batchRestartRunning || moduleProcessRestartRunning) {
            showToast(I18n.get(R.string.core_restart_busy_toast));
            return;
        }
        if (process.pid() <= 1 || process.pid() == android.os.Process.myPid() || !process.isAlive()) {
            showToast(I18n.get(R.string.core_restart_process_exited_or_unrestartable_toast));
            refreshModuleStatus();
            return;
        }
        if (process.framework()) {
            confirmDeviceRestart();
            return;
        }

        PackageManager packages = getPackageManager();
        Intent launch = packages.getLaunchIntentForPackage(process.packageName());
        ActivityInfo entry = launch == null ? null : launch.resolveActivityInfo(packages, 0);
        Intent relaunch = entry != null && process.name().equals(entry.processName) ? launch : null;
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_restart_target_title_fmt, label))
                .setMessage(process.name() + " · PID " + process.pid() + "\n\n"
                        + I18n.get(relaunch != null
                                ? R.string.core_restart_process_relaunch_msg
                                : R.string.core_restart_process_kill_msg))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_restart),
                        (d, which) -> restartReportedProcess(process, label, relaunch))
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    private void restartReportedProcess(ModuleStatusReader.RunningProcess process, String label, Intent relaunch) {
        if (batchRestartRunning || moduleProcessRestartRunning) {
            showToast(I18n.get(R.string.core_restart_busy_toast));
            return;
        }
        moduleProcessRestartRunning = true;
        showToast(I18n.get(R.string.core_restart_in_progress_fmt, label));
        int pid = process.pid();
        String proc = "/proc/" + pid;
        String name = "'" + process.name().replace("'", "'\\''") + "'";
        String changedMsg = "'" + I18n.get(R.string.core_restart_process_changed).replace("'", "'\\''") + "'";
        String command = "grep -Eq '^Uid:[[:space:]]+" + process.uid() + "[[:space:]]' " + proc + "/status 2>/dev/null"
                + " && [ \"$(tr '\\000' '\\n' 2>/dev/null < " + proc + "/cmdline | head -n 1)\" = " + name + " ]"
                + " || { echo " + changedMsg + "; exit 1; }; kill -KILL " + pid;
        new Thread(() -> {
            RootRestartResult result = process.isAlive()
                    ? executeRootCommands(new String[]{command}, true)
                    : new RootRestartResult(false, I18n.get(R.string.core_restart_process_exited));
            scopeHandler.post(() -> {
                moduleProcessRestartRunning = false;
                refreshModuleStatusAfterRestart();
                if (!result.success()) {
                    showRootRestartFailure(result.error());
                } else if (relaunch == null || isFinishing() || isDestroyed()) {
                    showToast(I18n.get(R.string.core_restart_process_killed_waiting_fmt, label));
                } else {
                    try {
                        startActivity(relaunch);
                    } catch (ActivityNotFoundException | SecurityException ignored) {
                        showToast(I18n.get(R.string.core_restart_process_killed_reopen_fmt, label));
                    }
                }
            });
        }, "module-process-restart").start();
    }

    public void restartScopeApp(RestartTarget target) {
        if (batchRestartRunning) {
            showToast(I18n.get(R.string.core_restart_batch_busy_toast));
            return;
        }
        if (!isRestartTargetInstalled(target)) {
            showToast(I18n.get(R.string.core_restart_target_not_installed_fmt, target.label()));
            return;
        }
        if (target == RestartTarget.FRAMEWORK) {
            confirmDeviceRestart();
        } else {
            confirmRestartTarget(target);
        }
    }

    private void confirmRestartTarget(RestartTarget target) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_restart_target_title_fmt, target.label()))
                .setMessage(target.summary() + "\n\n" + I18n.get(R.string.core_restart_target_brief_close_msg))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_restart), (d, which) -> {
                    if (target == RestartTarget.SYSTEM_UI) {
                        restartSystemUi();
                    } else {
                        restartRootCommands(target.label(), target.restartCommands(), target.stopOnFirstSuccess());
                    }
                })
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    public boolean isBatchRestartRunning() {
        return batchRestartRunning;
    }

    public List<RestartTarget> getBatchRestartTargets(Set<String> enabledScope) {
        List<RestartTarget> targets = new ArrayList<>();
        if (enabledScope == null) return targets;
        for (RestartTarget target : RestartTarget.values()) {
            if (target != RestartTarget.FRAMEWORK && enabledScope.contains(target.packageName)
                    && isRestartTargetInstalled(target)) {
                targets.add(target);
            }
        }
        // Restart UI hosts after the services and apps they may reconnect to.
        if (targets.remove(RestartTarget.LAUNCHER)) targets.add(RestartTarget.LAUNCHER);
        if (targets.remove(RestartTarget.SYSTEM_UI)) targets.add(RestartTarget.SYSTEM_UI);
        return targets;
    }

    public void restartAllScopeApps(Set<String> enabledScope) {
        if (batchRestartRunning) {
            showToast(I18n.get(R.string.core_restart_batch_busy_toast));
            return;
        }
        List<RestartTarget> targets = getBatchRestartTargets(enabledScope);
        if (targets.isEmpty()) {
            showToast(I18n.get(R.string.core_restart_batch_empty_toast));
            return;
        }
        List<String> labels = new ArrayList<>();
        for (RestartTarget target : targets) labels.add(target.label());
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_restart_all_title))
                .setMessage(I18n.get(R.string.core_restart_all_confirm_msg_fmt,
                        targets.size(), TextUtils.join(I18n.get(R.string.core_list_separator), labels)))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_restart_all_action),
                        (d, which) -> startRestartBatch(targets, enabledScope))
                .create();
        dialog.show();
        attachDialogButtonHaptics(dialog);
    }

    void startRestartBatch(List<RestartTarget> targets, Set<String> enabledScope) {
        if (batchRestartRunning) return;
        if (moduleProcessRestartRunning) {
            showToast(I18n.get(R.string.core_restart_busy_toast));
            return;
        }
        batchRestartRunning = true;
        if (restartCardContent != null) {
            HomePageController.renderRestartTargets(this, restartCardContent, enabledScope, false);
        }
        showToast(I18n.get(R.string.core_restart_batch_in_progress_fmt, targets.size()));
        Runnable start = () -> new Thread(() -> {
            String result = runRestartBatch(targets);
            scopeHandler.post(() -> {
                batchRestartRunning = false;
                Toast.makeText(this, result, Toast.LENGTH_LONG).show();
                refreshRestartScope();
            });
        }, "scope-app-restarter").start();
        if (targets.contains(RestartTarget.SYSTEM_UI)) {
            returnHomeForRestart();
            scopeHandler.postDelayed(start, SYSTEM_UI_RESTART_DELAY_MS);
        } else {
            start.run();
        }
    }

    String runRestartBatch(List<RestartTarget> targets) {
        int total = 0;
        int success = 0;
        List<String> failed = new ArrayList<>();
        for (RestartTarget target : targets) {
            if (target == RestartTarget.FRAMEWORK) continue;
            total++;
            if (isRestartTargetInstalled(target)
                    && executeRootCommands(target.restartCommands(), target.stopOnFirstSuccess()).success()) {
                success++;
            } else {
                failed.add(target.label());
            }
        }
        return failed.isEmpty()
                ? I18n.get(R.string.core_restart_batch_done_fmt, success, total)
                : I18n.get(R.string.core_restart_batch_done_with_failures_fmt, success, total,
                        TextUtils.join(I18n.get(R.string.core_list_separator), failed));
    }

    private void confirmDeviceRestart() {
        confirmDeviceRestart(
                I18n.get(R.string.core_restart_framework_reboot_msg), I18n.get(R.string.core_action_cancel));
    }

    private void confirmDeviceRestart(String message, String negativeText) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_action_reboot_device))
                .setMessage(message)
                .setNegativeButton(negativeText, null)
                .setPositiveButton(I18n.get(R.string.core_action_reboot_device), (d, which) ->
                        restartRootCommands(I18n.get(R.string.core_restart_device_label), new String[]{"reboot"}))
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    private void confirmSystemUiRestart(String message) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(I18n.get(R.string.core_restart_system_ui_title))
                .setMessage(message)
                .setNegativeButton(I18n.get(R.string.core_action_later), null)
                .setPositiveButton(I18n.get(R.string.core_restart_system_ui_title), (d, which) -> restartSystemUi())
                .create();
        dialog.show();
        styleDialog(dialog);
        attachDialogButtonHaptics(dialog);
    }

    public void restartSystemUi() {
        returnHomeForRestart();
        scopeHandler.postDelayed(() -> restartRootCommands("SystemUI", RestartTarget.SYSTEM_UI.restartCommands()),
                SYSTEM_UI_RESTART_DELAY_MS);
    }

    private void returnHomeForRestart() {
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(homeIntent);
        moveTaskToBack(true);
    }

    public void detectOneMindHookPoints(TextView statusView) {
        if (statusView != null) {
            statusView.setText(I18n.get(R.string.core_onemind_detecting));
        }
        new Thread(() -> {
            String result = OneMindHookPointDetector.detect(this);
            new Handler(Looper.getMainLooper()).post(() -> {
                if (statusView != null) {
                    statusView.setText(result);
                }
                showToast(result);
            });
        }).start();
    }

    private void restartRootCommands(String label, String[] commands) {
        restartRootCommands(label, commands, true);
    }

    void restartRootCommands(String label, String[] commands, boolean stopOnFirstSuccess) {
        showToast(I18n.get(R.string.core_restart_in_progress_fmt, label));
        new Thread(() -> {
            RootRestartResult result = executeRootCommands(commands, stopOnFirstSuccess);
            boolean finalSuccess = result.success();
            String finalError = result.error();
            scopeHandler.post(() -> {
                if (finalSuccess) {
                    showToast(I18n.get(R.string.core_restart_done_fmt, label));
                    refreshModuleStatusAfterRestart();
                } else {
                    showRootRestartFailure(finalError);
                }
            });
        }).start();
    }

    private void showRootRestartFailure(String error) {
        showToast(TextUtils.isEmpty(error)
                ? I18n.get(R.string.core_restart_failed_no_root_toast)
                : I18n.get(R.string.core_restart_failed_fmt, error));
    }

    private void refreshModuleStatusAfterRestart() {
        if (scopeRefreshActive && displaysModuleStatus(currentPage) && latestEnabledScope != null) {
            cancelModuleStatusRefresh();
            scopeHandler.postDelayed(moduleStatusRefreshRunnable, MODULE_STATUS_POST_RESTART_DELAY_MS);
        }
    }

    record RootRestartResult(boolean success, String error) {}

    RootRestartResult executeRootCommands(String[] commands, boolean stopOnFirstSuccess) {
        boolean success = false;
        String error = null;
        try {
            for (String command : commands) {
                Process process = new ProcessBuilder("su", "-c", command)
                        .redirectErrorStream(true).start();
                String output = readText(process.getInputStream()).trim();
                int exitCode = process.waitFor();
                if (exitCode == 0) {
                    success = true;
                    if (stopOnFirstSuccess) break;
                }
                if (!output.isEmpty()) error = output;
            }
        } catch (Throwable t) {
            error = t.getMessage();
        }
        return new RootRestartResult(success, error);
    }

    public LinearLayout card(int color, int radiusDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.setBackground(roundRect(color, Math.max(radiusDp, 16)));
        return card;
    }

    public TextView chip(String text, int backgroundColor, int textColor) {
        return settingsUiFactory.chip(text, backgroundColor, textColor);
    }

    public TextView filledButton(String text, int backgroundColor, int textColor) {
        return settingsUiFactory.filledButton(text, backgroundColor, textColor);
    }

    public int backgroundColor() {
        return colorBackground;
    }

    public int surfaceColor() {
        return colorSurface;
    }

    public int surfaceSoftColor() {
        return colorSurfaceSoft;
    }

    public int surfaceStrongColor() {
        return colorSurfaceStrong;
    }

    public int featureSurfaceColor() {
        return colorFeatureSurface;
    }

    public int featureStrokeColor() {
        return colorFeatureStroke;
    }

    public int textColor() {
        return colorText;
    }

    public int subtextColor() {
        return colorSubtext;
    }

    public int primaryColor() {
        return colorPrimary;
    }

    public int primaryContainerColor() {
        return colorPrimaryContainer;
    }

    public int primaryDeepColor() {
        return colorPrimaryDeep;
    }

    public int secondaryColor() {
        return getColor(R.color.flyme_secondary);
    }

    public int secondarySoftColor() {
        return getColor(R.color.flyme_secondary_soft);
    }

    public int tertiaryColor() {
        return 0xFF7D5260;
    }

    public int errorColor() {
        return 0xFFB3261E;
    }

    public int strokeColor() {
        return colorStroke;
    }

    public String githubUrl() {
        return GITHUB_URL;
    }

    public String qqGroupUrl() {
        return QQ_GROUP_URL;
    }

    public String qqGroupNumber() {
        return QQ_GROUP_NUMBER;
    }

    public String qqChannelUrl() {
        return QQ_CHANNEL_URL;
    }

    public String supportedScopesSummary() {
        return I18n.get(R.string.core_supported_scopes_summary);
    }

    public SharedPreferences prefs() {
        return prefs;
    }

    public ClockExpressionEditor clockExpressionEditor() {
        return clockExpressionEditor;
    }

    public ImeToolbarEditor imeToolbarEditor() {
        return imeToolbarEditor;
    }

    public ArrayList<PositionOffsetSliderBinding> positionTuningSliderBindings() {
        return positionTuningSliderBindings;
    }

    public void openExternalLink(String url) {
        if (TextUtils.isEmpty(url)) {
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            showToast(I18n.get(R.string.core_open_link_failed_fmt, url));
        }
    }

    public View createIconSizingCard() {
        return settingsCardFactory.createIconSizingCard();
    }

    public View createBatterySettingsCard() {
        return settingsCardFactory.createBatterySettingsCard();
    }

    public View createNotificationSettingsCard() {
        return settingsCardFactory.createNotificationSettingsCard();
    }

    public View createSignalSettingsCard() {
        return settingsCardFactory.createSignalSettingsCard();
    }

    public View createConnectionRateSettingsCard() {
        return settingsCardFactory.createConnectionRateSettingsCard();
    }

    public View createTimeExpressionSettingsCard() {
        return settingsCardFactory.createTimeExpressionSettingsCard();
    }

    public View createTimeInteractionSettingsCard() {
        return settingsCardFactory.createTimeInteractionSettingsCard();
    }

    public View createTimeTypographySettingsCard() {
        return settingsCardFactory.createTimeTypographySettingsCard();
    }

    public View createMBackActionSettingsCard() {
        return settingsCardFactory.createMBackActionSettingsCard();
    }

    public View createWindowModeSideGestureSettingsCard() {
        return settingsCardFactory.createWindowModeSideGestureSettingsCard();
    }

    public View createSideGestureSettingsCard() {
        return settingsCardFactory.createSideGestureSettingsCard();
    }

    public View createSideGestureSettingsPage() {
        return settingsCardFactory.createSideGestureSettingsPage();
    }

    public View createOneHandedModeSettingsCard() {
        return settingsCardFactory.createOneHandedModeSettingsCard();
    }

    public View createWorkspaceLinkSettingsCard() {
        return settingsCardFactory.createWorkspaceLinkSettingsCard();
    }

    public View createWeltWindowLinkSettingsCard() {
        return settingsCardFactory.createWeltWindowLinkSettingsCard();
    }

    public View createShareTargetsSettingsCard() {
        return settingsCardFactory.createShareTargetsSettingsCard();
    }

    public View createResolverTargetsSettingsCard() {
        return settingsCardFactory.createResolverTargetsSettingsCard();
    }

    public View createCarLinkSettingsCard() {
        return settingsCardFactory.createCarLinkSettingsCard();
    }

    public View createMBackNavigationSettingsCard() {
        return settingsCardFactory.createMBackNavigationSettingsCard();
    }

    public View createImeToolbarSettingsCard() {
        return settingsCardFactory.createImeToolbarSettingsCard();
    }

    public View createImeVerificationCodeSettingsCard() {
        return settingsCardFactory.createImeVerificationCodeSettingsCard();
    }

    public View createLauncherRecentsSettingsCard() {
        return settingsCardFactory.createLauncherRecentsSettingsCard();
    }

    public View createPackageInstallerSettingsCard() {
        return settingsCardFactory.createPackageInstallerSettingsCard();
    }

    public View createSystemAppearanceSettingsCard() {
        return settingsCardFactory.createSystemAppearanceSettingsCard();
    }

    public View createAdvancedToolsCard() {
        return settingsCardFactory.createAdvancedToolsCard();
    }

    public View createConfigManagementCard() {
        return settingsCardFactory.createConfigManagementCard();
    }

    public View createPerformanceDebugCard() {
        return settingsCardFactory.createPerformanceDebugCard();
    }

    public View createOneMindPerfControlCard() {
        return settingsCardFactory.createOneMindPerfControlCard();
    }

    public View createMzSafeOptimizationCard() {
        return settingsCardFactory.createMzSafeOptimizationCard();
    }

    public View createPositionTuningSettingsCard() {
        return settingsCardFactory.createPositionTuningSettingsCard();
    }

    View createCameraCirclePositionCard() {
        return settingsCardFactory.createCameraCirclePositionCard();
    }

    public View createLauncherStackParamsSettingsCard() {
        return settingsCardFactory.createLauncherStackParamsSettingsCard();
    }

    public View createTelephonyDebugSettingsCard() {
        return settingsCardFactory.createTelephonyDebugSettingsCard();
    }

    public View buildSectionCard(String titleText, String subtitleText, View content) {
        return buildSectionCard(titleText, subtitleText, content, false);
    }

    public View buildSectionCard(String titleText, String subtitleText, View content, boolean expanded) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(0f);
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(colorSurfaceSoft);
        card.setRadius(dp(20));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        card.addView(container, matchWrap());

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(12), dp(16), dp(12));
        header.setMinimumHeight(dp(56));

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextColor(colorText);
        title.setTextSize(16);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        container.addView(header, matchWrap());

        if (content != null) {
            settingsUiFactory.addHelpButton(header, titleText, subtitleText);
            ImageView arrow = new ImageView(this);
            arrow.setImageResource(R.drawable.ic_section_expand);
            arrow.setColorFilter(colorSubtext);
            arrow.setRotation(expanded ? 0f : -90f);
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            header.addView(arrow, new LinearLayout.LayoutParams(dp(20), dp(20)));
            content.setVisibility(expanded ? View.VISIBLE : View.GONE);
            LinearLayout.LayoutParams contentLp = matchWrapWithTop(0);
            contentLp.leftMargin = dp(16);
            contentLp.rightMargin = dp(16);
            contentLp.bottomMargin = dp(14);
            container.addView(content, contentLp);
            header.setPadding(dp(16), dp(12), dp(16), expanded ? dp(4) : dp(12));
            header.setContentDescription(I18n.get(expanded
                    ? R.string.core_section_expanded_tap_collapse_cd_fmt
                    : R.string.core_section_collapsed_tap_expand_cd_fmt, titleText));
            setTapClickListener(header, v -> {
                boolean expand = content.getVisibility() != View.VISIBLE;
                View focused = content.findFocus();
                if (!expand && focused != null) {
                    focused.clearFocus();
                    getSystemService(InputMethodManager.class)
                            .hideSoftInputFromWindow(content.getWindowToken(), 0);
                }
                content.setVisibility(expand ? View.VISIBLE : View.GONE);
                header.setPadding(dp(16), dp(12), dp(16), expand ? dp(4) : dp(12));
                arrow.setRotation(expand ? 0f : -90f);
                header.setContentDescription(I18n.get(expand
                        ? R.string.core_section_expanded_tap_collapse_cd_fmt
                        : R.string.core_section_collapsed_tap_expand_cd_fmt, titleText));
            });
            Runnable expandSection = () -> {
                if (content.getVisibility() != View.VISIBLE) header.performClick();
            };
            header.setTag(R.id.feature_search_expand, expandSection);
            content.setTag(R.id.feature_search_expand, expandSection);
            content.setTag(R.id.feature_search_category, titleText);
        }
        return card;
    }

    public View buildSectionCard(String titleText, String subtitleText, View content,
            boolean expanded, String switchKey, boolean switchDefaultValue) {
        return buildSectionCard(titleText, subtitleText, content, expanded,
                SettingsStore.readBoolean(prefs, switchKey, switchDefaultValue),
                (buttonView, isChecked) -> putBooleanSetting(switchKey, isChecked));
    }

    public View buildSectionCard(String titleText, String subtitleText, View content,
            boolean expanded, boolean checked, CompoundButton.OnCheckedChangeListener onToggle) {
        MaterialCardView card = (MaterialCardView) buildSectionCard(titleText, subtitleText, content, expanded);
        LinearLayout container = (LinearLayout) card.getChildAt(0);
        LinearLayout header = (LinearLayout) container.getChildAt(0);
        MaterialSwitch toggle = new MaterialSwitch(this);
        styleSwitch(toggle);
        toggle.setChecked(checked);
        toggle.setContentDescription(titleText);
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                performTapHaptic(buttonView);
            }
            if (onToggle != null) {
                onToggle.onCheckedChanged(buttonView, isChecked);
            }
            setEnabledRecursively(content, isChecked);
            content.setAlpha(isChecked ? 1f : 0.45f);
        });
        setEnabledRecursively(content, toggle.isChecked());
        content.setAlpha(toggle.isChecked() ? 1f : 0.45f);
        LinearLayout.LayoutParams toggleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        int insertIndex = Math.max(0, header.getChildCount() - 1);
        if (insertIndex > 0) {
            toggleLp.rightMargin = dp(8);
            header.addView(toggle, insertIndex, toggleLp);
        } else {
            header.addView(toggle, toggleLp);
        }
        return card;
    }

    public void setEnabledRecursively(View view, boolean enabled) {
        view.setEnabled(enabled);
        if (!(view instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            setEnabledRecursively(group.getChildAt(i), enabled);
        }
    }

    private final class PositionOffsetSliderBinding {
        private final TextView valueView;
        private final Slider slider;
        private final int minTenthDp;
        private final int maxTenthDp;

        private PositionOffsetSliderBinding(
                TextView valueView,
                Slider slider,
                int minTenthDp,
                int maxTenthDp) {
            this.valueView = valueView;
            this.slider = slider;
            this.minTenthDp = minTenthDp;
            this.maxTenthDp = maxTenthDp;
        }

        private void setValue(int value) {
            int normalized = Math.max(minTenthDp, Math.min(maxTenthDp, value));
            valueView.setText(formatOffsetValue(normalized));
            float sliderVal = Math.round(normalized / 10f);
            float minVal = slider.getValueFrom();
            float maxVal = slider.getValueTo();
            sliderVal = Math.max(minVal, Math.min(maxVal, sliderVal));
            if (slider.getValue() != sliderVal) {
                slider.setValue(sliderVal);
            }
        }
    }

    private interface TextValueConsumer {
        void accept(String value);
    }

    private void initPalette() {
        colorBackground = getColor(R.color.flyme_background);
        colorSurface = getColor(R.color.flyme_surface);
        colorSurfaceSoft = getColor(R.color.flyme_surface_container);
        colorSurfaceStrong = getColor(R.color.flyme_surface_container_high);
        colorFeatureSurface = getColor(R.color.flyme_primary_container);
        colorFeatureStroke = getColor(R.color.flyme_primary);
        colorText = getColor(R.color.flyme_text);
        colorSubtext = getColor(R.color.flyme_subtext);
        colorPrimary = getColor(R.color.flyme_primary);
        colorPrimaryContainer = getColor(R.color.flyme_primary_container);
        colorPrimaryDeep = getColor(R.color.flyme_primary_deep);
        colorStroke = getColor(R.color.flyme_outline_variant);
    }

    private void configureSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            getWindow().setStatusBarColor(colorBackground);
            getWindow().setNavigationBarColor(colorBackground);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            int flags = getWindow().getDecorView().getSystemUiVisibility();
            flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            boolean darkMode = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            if (!darkMode) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    public GradientDrawable roundRect(int color, int radiusDp) {
        return settingsUiFactory.roundRect(color, radiusDp);
    }

    public GradientDrawable outlinedRect(int color, int strokeColor, int strokeWidthDp, int radiusDp) {
        return settingsUiFactory.outlinedRect(color, strokeColor, strokeWidthDp, radiusDp);
    }

    public LinearLayout.LayoutParams matchWrap() {
        return settingsUiFactory.matchWrap();
    }

    public LinearLayout.LayoutParams matchWrapWithTop(int topDp) {
        return settingsUiFactory.matchWrapWithTop(topDp);
    }

    public int dp(int value) {
        return settingsUiFactory.dp(value);
    }

    private enum AppLanguage {
        SYSTEM(SettingsStore.APP_LANGUAGE_SYSTEM, R.string.app_language_system),
        ZH_CN(SettingsStore.APP_LANGUAGE_ZH_CN, R.string.app_language_zh_cn),
        EN(SettingsStore.APP_LANGUAGE_EN, R.string.app_language_en);

        final String value;
        final int labelRes;

        AppLanguage(String value, int labelRes) {
            this.value = value;
            this.labelRes = labelRes;
        }
    }

    private AppLanguage currentAppLanguage() {
        String current = SettingsStore.readAppLanguage(prefs());
        for (AppLanguage language : AppLanguage.values()) {
            if (language.value.equals(current)) {
                return language;
            }
        }
        return AppLanguage.SYSTEM;
    }

    public String currentAppLanguageLabel() {
        return I18n.get(currentAppLanguage().labelRes);
    }

    public void showAppLanguageDialog() {
        AppLanguage[] choices = AppLanguage.values();
        AppLanguage current = currentAppLanguage();
        CharSequence[] labels = new CharSequence[choices.length];
        for (int i = 0; i < choices.length; i++) {
            labels[i] = I18n.get(choices[i].labelRes);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(I18n.get(R.string.app_language_dialog_title))
                .setSingleChoiceItems(labels, current.ordinal(), (dialog, which) -> {
                    dialog.dismiss();
                    AppLanguage selected = choices[which];
                    if (selected == current) {
                        return;
                    }
                    putStringSetting(SettingsStore.KEY_APP_LANGUAGE, selected.value);
                    recreate();
                })
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .show();
    }

    public interface IntValueConsumer {
        void accept(int value);
    }

}
