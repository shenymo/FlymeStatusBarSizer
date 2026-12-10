package com.example.flymestatusbarsizer.ui;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.content.Intent;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.notification.NotificationRules;
import com.example.flymestatusbarsizer.feature.notification.archive.NotificationArchive;
import com.example.flymestatusbarsizer.util.I18n;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.divider.MaterialDivider;
import com.google.android.material.materialswitch.MaterialSwitch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class NotificationArchivePageController {
    private static final int QUERY_LIMIT = 50;
    private static final long SEARCH_DEBOUNCE_MS = 220L;
    private static final int MIN_RETENTION_DAYS = 1;
    private static final int MAX_RETENTION_DAYS = 3650;
    private static final Typeface MEDIUM_TYPEFACE = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private static final String PREF_APP_FILTER_ENABLED = NotificationArchive.PREF_APP_FILTER_ENABLED;
    private static final String PREF_APP_FILTER_MODE = NotificationArchive.PREF_APP_FILTER_MODE;
    private static final String PREF_APP_FILTER_PACKAGES = NotificationArchive.PREF_APP_FILTER_PACKAGES;
    private static final String PREF_KEYWORD_FILTER_ENABLED = NotificationArchive.PREF_KEYWORD_FILTER_ENABLED;
    private static final String PREF_KEYWORD_FILTER_MODE = NotificationArchive.PREF_KEYWORD_FILTER_MODE;
    private static final String PREF_CHANNEL_FILTER_ENABLED = NotificationArchive.PREF_CHANNEL_FILTER_ENABLED;
    private static final String PREF_CHANNEL_FILTER_MODE = NotificationArchive.PREF_CHANNEL_FILTER_MODE;
    private static final String PREF_CHANNEL_FILTER_CHANNELS = NotificationArchive.PREF_CHANNEL_FILTER_CHANNELS;
    private static final int FILTER_MODE_BLACKLIST = NotificationArchive.FILTER_MODE_BLACKLIST;
    private static final int FILTER_MODE_WHITELIST = NotificationArchive.FILTER_MODE_WHITELIST;
    private static final int EVENT_COLOR_POST = Color.rgb(46, 160, 67);
    private static final int EVENT_COLOR_UPDATE = Color.rgb(232, 170, 35);
    private static final int EVENT_COLOR_REMOVE = Color.rgb(220, 53, 69);

    private static final WeakHashMap<LinearLayout, NotificationArchivePageController> CONTROLLERS =
            new WeakHashMap<>();
    private static final ExecutorService QUERY_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "notification-archive-ui");
        thread.setPriority(Thread.NORM_PRIORITY);
        return thread;
    });

    private final MainActivity activity;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Map<String, String> appLabelCache = new HashMap<>();
    private final Map<String, Drawable.ConstantState> appIconCache = new HashMap<>();
    private final Set<String> knownPackages = new LinkedHashSet<>();
    private final Set<String> selectedPackages = new LinkedHashSet<>();
    private final Set<String> selectedEventTypes = new LinkedHashSet<>();
    private final EventTypeFilterItem[] eventTypeFilters = {
            new EventTypeFilterItem(NotificationArchive.EVENT_POST, R.string.nsl_archive_event_post, EVENT_COLOR_POST),
            new EventTypeFilterItem(NotificationArchive.EVENT_UPDATE, R.string.nsl_archive_event_update, EVENT_COLOR_UPDATE),
            new EventTypeFilterItem(NotificationArchive.EVENT_REMOVE, R.string.nsl_archive_event_remove, EVENT_COLOR_REMOVE)
    };
    private final List<DisplayRow> displayedRows = new ArrayList<>();

    private EditText keywordInput;
    private TextView clearKeywordButton;
    private LinearLayout customDayChip;
    private TextView customDayChipLabel;
    private ImageView customDayChipArrow;
    private LinearLayout packageChip;
    private TextView packageChipLabel;
    private ImageView packageChipArrow;
    private TextView countView;
    private ImageView settingsButton;
    private LinearLayout listContent;
    private MaterialSwitch enabledSwitch;
    private TextView listenerAccessButton;
    private TextView loadMoreButton;

    private String selectedDay;
    private boolean allPackagesSelected = true;
    private String keyword = "";
    private int queryGeneration;
    private long totalCount;
    private boolean hasMoreRows;
    private boolean loadingMore;

    private final Runnable debouncedReload = this::reload;

    private NotificationArchivePageController(MainActivity activity, LinearLayout root) {
        this.activity = activity;
        this.selectedDay = todayDayString();
        for (EventTypeFilterItem item : eventTypeFilters) {
            this.selectedEventTypes.add(item.eventType);
        }
        buildUi(root);
        reload();
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        CONTROLLERS.put(root, new NotificationArchivePageController(activity, root));
    }

    public static void refresh(View pageView) {
        NotificationArchivePageController controller = findController(pageView);
        if (controller != null) {
            controller.updateFilterChips();
            controller.updateRuleButtonState();
            controller.updateListenerAccessButton();
            controller.reload();
        }
    }

    private void updateListenerAccessButton() {
        if (listenerAccessButton == null) return;
        boolean granted = NotificationArchive.isListenerAccessGranted(activity);
        listenerAccessButton.setText(I18n.get(granted ? R.string.nsl_archive_access_granted : R.string.nsl_archive_access_grant));
        listenerAccessButton.setAlpha(granted ? 0.7f : 1f);
    }

    private void openListenerAccessSettings() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Throwable ignored) {
            activity.showToast(I18n.get(R.string.nsl_archive_access_open_failed));
        }
    }

    public static void enterFromHome(View pageView) {
        NotificationArchivePageController controller = findController(pageView);
        if (controller != null) {
            controller.selectedDay = todayDayString();
            controller.updateFilterChips();
            controller.updateRuleButtonState();
            controller.reload();
        }
    }

    private static NotificationArchivePageController findController(View pageView) {
        if (pageView == null) {
            return null;
        }
        LinearLayout content = pageView.findViewById(R.id.page_content);
        return content == null ? null : CONTROLLERS.get(content);
    }

    private void buildUi(LinearLayout root) {
        LinearLayout topRow = new LinearLayout(activity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        enabledSwitch = new MaterialSwitch(activity);
        activity.styleSwitch(enabledSwitch);
        enabledSwitch.setText(I18n.get(R.string.nsl_archive_enable_switch));
        enabledSwitch.setTextSize(15);
        enabledSwitch.setTextColor(activity.textColor());
        enabledSwitch.setMaxLines(1);
        enabledSwitch.setEllipsize(TextUtils.TruncateAt.END);
        enabledSwitch.setChecked(activity.prefs().getBoolean(NotificationArchive.PREF_ENABLED,
                NotificationArchive.DEFAULT_ENABLED));
        enabledSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (button.isPressed()) {
                activity.performTapHaptic(button);
            }
            activity.prefs().edit().putBoolean(NotificationArchive.PREF_ENABLED, checked).apply();
            SettingsStore.notifyChanged(activity);
            if (checked && !NotificationArchive.isListenerAccessGranted(activity)) {
                openListenerAccessSettings();
                activity.showToast(I18n.get(R.string.nsl_archive_grant_access_toast));
            } else if (!checked) {
                final Context appContext = activity.getApplicationContext();
                QUERY_EXECUTOR.execute(() -> {
                    boolean revoked = NotificationArchive.revokeListenerAccess(appContext);
                    activity.runOnUiThread(() -> activity.showToast(I18n.get(revoked
                            ? R.string.nsl_archive_disabled_revoked
                            : R.string.nsl_archive_disabled_revoke_failed)));
                });
            } else {
                activity.showToast(I18n.get(R.string.nsl_archive_enabled_toast));
            }
        });
        topRow.addView(enabledSwitch, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        listenerAccessButton = buildChip("");
        listenerAccessButton.setBackground(activity.roundRect(activity.surfaceStrongColor(), 16));
        listenerAccessButton.setTextColor(activity.textColor());
        listenerAccessButton.setContentDescription(I18n.get(R.string.nsl_archive_access_desc));
        activity.setTapClickListener(listenerAccessButton, v -> openListenerAccessSettings());
        LinearLayout.LayoutParams accessLp = PageViewUtils.wrapWrap();
        accessLp.leftMargin = activity.dp(8);
        topRow.addView(listenerAccessButton, accessLp);
        updateListenerAccessButton();
        TextView exportButton = buildChip(I18n.get(R.string.nsl_archive_export));
        exportButton.setMaxLines(1);
        exportButton.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
        exportButton.setTextColor(activity.primaryDeepColor());
        exportButton.setContentDescription(I18n.get(R.string.nsl_archive_export));
        activity.setTapClickListener(exportButton,
                v -> activity.openPage(MainActivity.Page.NOTIFICATION_EXPORT));
        LinearLayout.LayoutParams exportLp = PageViewUtils.wrapWrap();
        exportLp.leftMargin = activity.dp(8);
        topRow.addView(exportButton, exportLp);
        root.addView(topRow, PageViewUtils.matchWrap());
        root.addView(buildSearchBar(), PageViewUtils.matchWrapWithTop(activity, 4));
        root.addView(buildFilterBar(), PageViewUtils.matchWrapWithTop(activity, 8));

        MaterialCardView listCard = new MaterialCardView(activity);
        listCard.setCardElevation(0f);
        listCard.setStrokeWidth(0);
        listCard.setRadius(activity.dp(20));
        listCard.setCardBackgroundColor(activity.surfaceSoftColor());
        listCard.setContentPadding(0, 0, 0, 0);

        listContent = new LinearLayout(activity);
        listContent.setOrientation(LinearLayout.VERTICAL);
        listCard.addView(listContent, PageViewUtils.matchWrap());
        root.addView(listCard, PageViewUtils.matchWrapWithTop(activity, 10));
        updateFilterChips();
        updateRuleButtonState();
    }

    private View buildSearchBar() {
        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0f);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(24));
        card.setCardBackgroundColor(activity.surfaceStrongColor());
        card.setContentPadding(activity.dp(14), 0, activity.dp(8), 0);

        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setMinimumHeight(activity.dp(48));
        card.addView(bar, PageViewUtils.matchWrap());

        ImageView searchIcon = new ImageView(activity);
        searchIcon.setImageResource(R.drawable.ic_feature_search);
        searchIcon.setColorFilter(activity.subtextColor());
        searchIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bar.addView(searchIcon, new LinearLayout.LayoutParams(activity.dp(18), activity.dp(18)));

        keywordInput = new EditText(activity);
        keywordInput.setHint(I18n.get(R.string.nsl_archive_keyword_hint));
        keywordInput.setContentDescription(I18n.get(R.string.nsl_archive_keyword_filter));
        keywordInput.setTextSize(14);
        keywordInput.setTextColor(activity.textColor());
        keywordInput.setHintTextColor(activity.subtextColor());
        keywordInput.setSingleLine(true);
        keywordInput.setInputType(InputType.TYPE_CLASS_TEXT);
        keywordInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        keywordInput.setBackground(null);
        keywordInput.setPadding(activity.dp(10), activity.dp(8), activity.dp(6), activity.dp(8));
        keywordInput.setMinHeight(activity.dp(44));
        keywordInput.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        bar.addView(keywordInput, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        clearKeywordButton = new TextView(activity);
        clearKeywordButton.setText("✕");
        clearKeywordButton.setTextSize(15);
        clearKeywordButton.setTextColor(activity.subtextColor());
        clearKeywordButton.setGravity(Gravity.CENTER);
        clearKeywordButton.setContentDescription(I18n.get(R.string.nsl_archive_clear_keyword));
        clearKeywordButton.setVisibility(View.GONE);
        activity.setTapClickListener(clearKeywordButton, v -> {
            keywordInput.setText("");
            mainHandler.removeCallbacks(debouncedReload);
            reload();
        });
        bar.addView(clearKeywordButton, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));

        keywordInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearKeywordButton.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
                keyword = s.toString().trim();
                mainHandler.removeCallbacks(debouncedReload);
                mainHandler.postDelayed(debouncedReload, SEARCH_DEBOUNCE_MS);
            }

            @Override public void afterTextChanged(Editable s) { }
        });
        keywordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            hideKeyboard(keywordInput);
            mainHandler.removeCallbacks(debouncedReload);
            reload();
            return true;
        });
        return card;
    }

    private View buildFilterBar() {
        HorizontalScrollView filterScroll = new HorizontalScrollView(activity);
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.setFillViewport(true);

        LinearLayout filterRow = new LinearLayout(activity);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setGravity(Gravity.CENTER_VERTICAL);

        customDayChip = buildDropdownChip(I18n.get(R.string.nsl_common_today));
        customDayChipLabel = (TextView) customDayChip.getChildAt(0);
        customDayChipArrow = (ImageView) customDayChip.getChildAt(1);
        activity.setTapClickListener(customDayChip, v -> showDayPicker());
        filterRow.addView(customDayChip, PageViewUtils.wrapWrap());

        for (int i = 0; i < eventTypeFilters.length; i++) {
            EventTypeFilterItem item = eventTypeFilters[i];
            buildEventTypeChip(item);
            LinearLayout.LayoutParams chipLp = PageViewUtils.wrapWrap();
            chipLp.leftMargin = activity.dp(i == 0 ? 8 : 2);
            filterRow.addView(item.chip, chipLp);
        }

        packageChip = buildDropdownChip(I18n.get(R.string.nsl_common_all_apps));
        packageChipLabel = (TextView) packageChip.getChildAt(0);
        packageChipArrow = (ImageView) packageChip.getChildAt(1);
        packageChipLabel.setMaxWidth(activity.dp(180));
        activity.setTapClickListener(packageChip, v -> showQueryPackagePicker());
        LinearLayout.LayoutParams packageLp = PageViewUtils.wrapWrap();
        packageLp.leftMargin = activity.dp(8);
        filterRow.addView(packageChip, packageLp);

        View spacer = new View(activity);
        filterRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        countView = new TextView(activity);
        countView.setTextSize(12);
        countView.setTextColor(activity.subtextColor());
        countView.setMaxLines(1);
        countView.setPadding(activity.dp(4), 0, activity.dp(4), 0);
        LinearLayout.LayoutParams countLp = PageViewUtils.wrapWrap();
        countLp.leftMargin = activity.dp(8);
        filterRow.addView(countView, countLp);

        ImageView refreshButton = new ImageView(activity);
        refreshButton.setImageResource(R.drawable.ic_refresh_24px);
        refreshButton.setColorFilter(activity.subtextColor());
        refreshButton.setContentDescription(I18n.get(R.string.nsl_common_refresh));
        refreshButton.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
        refreshButton.setBackground(activity.roundRect(Color.TRANSPARENT, 18));
        activity.setTapClickListener(refreshButton, v -> reload());
        filterRow.addView(refreshButton, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));

        settingsButton = new ImageView(activity);
        settingsButton.setImageResource(R.drawable.ic_settings_tune);
        settingsButton.setColorFilter(activity.subtextColor());
        settingsButton.setContentDescription(I18n.get(R.string.nsl_archive_rules_title));
        settingsButton.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
        activity.setTapClickListener(settingsButton, v -> showArchiveRules());
        filterRow.addView(settingsButton, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));

        filterScroll.addView(filterRow, new HorizontalScrollView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return filterScroll;
    }

    private void updateRuleButtonState() {
        if (settingsButton == null) {
            return;
        }
        boolean appEnabled = activity.prefs().getBoolean(PREF_APP_FILTER_ENABLED, false);
        boolean keywordEnabled = activity.prefs().getBoolean(PREF_KEYWORD_FILTER_ENABLED, false);
        boolean channelEnabled = activity.prefs().getBoolean(PREF_CHANNEL_FILTER_ENABLED, false);
        boolean active = appEnabled || keywordEnabled || channelEnabled;
        settingsButton.setColorFilter(active ? activity.primaryDeepColor() : activity.subtextColor());
        settingsButton.setBackground(activity.roundRect(
                active ? activity.primaryContainerColor() : Color.TRANSPARENT, 18));
    }

    private void showArchiveRules() {
        boolean initialAppEnabled = activity.prefs().getBoolean(PREF_APP_FILTER_ENABLED, false);
        int initialAppMode = readFilterMode(PREF_APP_FILTER_MODE);
        Set<String> savedAppPackages = activity.prefs().getStringSet(PREF_APP_FILTER_PACKAGES, null);
        Set<String> draftAppPackages = savedAppPackages == null
                ? new LinkedHashSet<>() : new LinkedHashSet<>(savedAppPackages);

        boolean initialKeywordEnabled = activity.prefs().getBoolean(PREF_KEYWORD_FILTER_ENABLED, false);
        int initialKeywordMode = readFilterMode(PREF_KEYWORD_FILTER_MODE);
        String savedKeywords = activity.prefs().getString(NotificationArchive.PREF_KEYWORDS, "");

        boolean initialChannelEnabled = activity.prefs().getBoolean(PREF_CHANNEL_FILTER_ENABLED, false);
        int initialChannelMode = readFilterMode(PREF_CHANNEL_FILTER_MODE);
        String savedChannels = activity.prefs().getString(PREF_CHANNEL_FILTER_CHANNELS, "");
        Set<String> initialRecordEventTypes = NotificationArchive.recordEventTypes(activity);

        int savedRetentionDays = activity.prefs().getInt(
                NotificationArchive.PREF_RETENTION_DAYS,
                NotificationArchive.DEFAULT_RETENTION_DAYS);
        if (savedRetentionDays < MIN_RETENTION_DAYS || savedRetentionDays > MAX_RETENTION_DAYS) {
            savedRetentionDays = NotificationArchive.DEFAULT_RETENTION_DAYS;
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(activity.dp(20), activity.dp(8), activity.dp(20), activity.dp(8));
        scroll.addView(body, PageViewUtils.matchWrap());

        // App filter section
        LinearLayout appCard = buildRuleSectionCard();
        MaterialSwitch appFilterSwitch = buildRuleSectionSwitch(I18n.get(R.string.nsl_archive_app_filter), initialAppEnabled);
        appCard.addView(appFilterSwitch, PageViewUtils.matchWrap());

        LinearLayout appFilterBody = new LinearLayout(activity);
        appFilterBody.setOrientation(LinearLayout.VERTICAL);
        appCard.addView(appFilterBody, PageViewUtils.matchWrapWithTop(activity, 6));

        int[] draftAppMode = {initialAppMode};
        appFilterBody.addView(buildModeSegmentedControl(
                I18n.get(R.string.nsl_archive_blacklist_selected),
                I18n.get(R.string.nsl_archive_whitelist_selected),
                initialAppMode,
                mode -> draftAppMode[0] = mode),
                PageViewUtils.matchWrap());

        LinearLayout appSelectorRow = new LinearLayout(activity);
        appSelectorRow.setOrientation(LinearLayout.HORIZONTAL);
        appSelectorRow.setGravity(Gravity.CENTER_VERTICAL);
        appSelectorRow.setMinimumHeight(activity.dp(46));
        appSelectorRow.setPadding(activity.dp(12), activity.dp(8), activity.dp(10), activity.dp(8));
        appSelectorRow.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));

        LinearLayout appIconStrip = new LinearLayout(activity);
        appIconStrip.setOrientation(LinearLayout.HORIZONTAL);
        appIconStrip.setGravity(Gravity.CENTER_VERTICAL);
        appSelectorRow.addView(appIconStrip, PageViewUtils.wrapWrap());

        TextView appSelectionSummary = new TextView(activity);
        appSelectionSummary.setTextSize(13);
        appSelectionSummary.setMaxLines(1);
        appSelectionSummary.setEllipsize(TextUtils.TruncateAt.END);
        appSelectorRow.addView(appSelectionSummary, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView appSelectorArrow = new ImageView(activity);
        appSelectorArrow.setImageResource(R.drawable.ic_section_expand);
        appSelectorArrow.setColorFilter(activity.subtextColor());
        appSelectorArrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(activity.dp(18), activity.dp(18));
        arrowLp.leftMargin = activity.dp(6);
        appSelectorRow.addView(appSelectorArrow, arrowLp);

        Runnable refreshAppSelectionRow = () -> updateRuleAppSelectorRow(
                appIconStrip, appSelectionSummary, draftAppPackages);
        refreshAppSelectionRow.run();

        activity.setTapClickListener(appSelectorRow, v -> {
            if (!appFilterSwitch.isChecked()) {
                return;
            }
            showAppMultiSelectDialog(I18n.get(R.string.nsl_archive_select_filter_apps), true, draftAppPackages, picked -> {
                draftAppPackages.clear();
                draftAppPackages.addAll(picked);
                refreshAppSelectionRow.run();
            });
        });
        appFilterBody.addView(appSelectorRow, PageViewUtils.matchWrapWithTop(activity, 10));
        bindRuleFilterSwitch(appFilterSwitch, appFilterBody);
        body.addView(appCard, PageViewUtils.matchWrap());

        // Keyword filter section
        LinearLayout keywordCard = buildRuleSectionCard();
        MaterialSwitch keywordFilterSwitch = buildRuleSectionSwitch(I18n.get(R.string.nsl_archive_keyword_filter), initialKeywordEnabled);
        keywordCard.addView(keywordFilterSwitch, PageViewUtils.matchWrap());

        LinearLayout keywordFilterBody = new LinearLayout(activity);
        keywordFilterBody.setOrientation(LinearLayout.VERTICAL);
        keywordCard.addView(keywordFilterBody, PageViewUtils.matchWrapWithTop(activity, 6));

        int[] draftKeywordMode = {initialKeywordMode};
        keywordFilterBody.addView(buildModeSegmentedControl(
                I18n.get(R.string.nsl_archive_blacklist_matched),
                I18n.get(R.string.nsl_archive_whitelist_matched),
                initialKeywordMode,
                mode -> draftKeywordMode[0] = mode),
                PageViewUtils.matchWrap());

        EditText keywordsInput = buildRuleMultilineInput(I18n.get(R.string.nsl_archive_keywords_input_hint), savedKeywords);
        keywordFilterBody.addView(keywordsInput, PageViewUtils.matchWrapWithTop(activity, 10));
        bindRuleFilterSwitch(keywordFilterSwitch, keywordFilterBody);
        body.addView(keywordCard, PageViewUtils.matchWrapWithTop(activity, 12));

        // Channel filter section
        LinearLayout channelCard = buildRuleSectionCard();
        MaterialSwitch channelFilterSwitch = buildRuleSectionSwitch(I18n.get(R.string.nsl_archive_channel_filter), initialChannelEnabled);
        channelCard.addView(channelFilterSwitch, PageViewUtils.matchWrap());

        LinearLayout channelFilterBody = new LinearLayout(activity);
        channelFilterBody.setOrientation(LinearLayout.VERTICAL);
        channelCard.addView(channelFilterBody, PageViewUtils.matchWrapWithTop(activity, 6));

        int[] draftChannelMode = {initialChannelMode};
        channelFilterBody.addView(buildModeSegmentedControl(
                I18n.get(R.string.nsl_archive_blacklist_matched),
                I18n.get(R.string.nsl_archive_whitelist_matched),
                initialChannelMode,
                mode -> draftChannelMode[0] = mode),
                PageViewUtils.matchWrap());

        EditText channelsInput = buildRuleMultilineInput(I18n.get(R.string.nsl_archive_channels_input_hint), savedChannels);
        channelFilterBody.addView(channelsInput, PageViewUtils.matchWrapWithTop(activity, 10));
        bindRuleFilterSwitch(channelFilterSwitch, channelFilterBody);
        body.addView(channelCard, PageViewUtils.matchWrapWithTop(activity, 12));

        // Record event types section
        LinearLayout eventTypeCard = buildRuleSectionCard();
        eventTypeCard.setPadding(activity.dp(14), activity.dp(14), activity.dp(14), activity.dp(10));

        TextView eventTypeTitle = new TextView(activity);
        eventTypeTitle.setText(I18n.get(R.string.nsl_archive_record_types));
        eventTypeTitle.setTextSize(15);
        eventTypeTitle.setTypeface(MEDIUM_TYPEFACE);
        eventTypeTitle.setTextColor(activity.textColor());
        eventTypeCard.addView(eventTypeTitle, PageViewUtils.matchWrap());

        LinearLayout eventTypeRow = new LinearLayout(activity);
        eventTypeRow.setOrientation(LinearLayout.HORIZONTAL);
        eventTypeRow.setGravity(Gravity.CENTER_VERTICAL);
        CheckBox[] eventTypeChecks = new CheckBox[eventTypeFilters.length];
        for (int i = 0; i < eventTypeFilters.length; i++) {
            EventTypeFilterItem item = eventTypeFilters[i];
            CheckBox check = new CheckBox(activity);
            check.setText(item.getLabel());
            check.setTextSize(14);
            check.setTextColor(activity.textColor());
            check.setButtonTintList(ColorStateList.valueOf(activity.primaryColor()));
            check.setMaxLines(1);
            check.setMinHeight(activity.dp(44));
            check.setChecked(initialRecordEventTypes.contains(item.eventType));
            check.setOnCheckedChangeListener((button, checked) -> {
                if (button.isPressed()) {
                    activity.performTapHaptic(button);
                }
            });
            eventTypeChecks[i] = check;
            eventTypeRow.addView(check, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        eventTypeCard.addView(eventTypeRow, PageViewUtils.matchWrapWithTop(activity, 6));
        body.addView(eventTypeCard, PageViewUtils.matchWrapWithTop(activity, 12));

        // Storage & retention section
        LinearLayout storageCard = buildRuleSectionCard();
        storageCard.setPadding(activity.dp(14), activity.dp(14), activity.dp(14), activity.dp(14));

        TextView storageSectionTitle = new TextView(activity);
        storageSectionTitle.setText(I18n.get(R.string.nsl_archive_storage_retention));
        storageSectionTitle.setTextSize(15);
        storageSectionTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        storageSectionTitle.setTextColor(activity.textColor());
        storageCard.addView(storageSectionTitle, PageViewUtils.matchWrap());

        LinearLayout storageUsageRow = new LinearLayout(activity);
        storageUsageRow.setOrientation(LinearLayout.HORIZONTAL);
        storageUsageRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView storageUsageLabel = new TextView(activity);
        storageUsageLabel.setText(I18n.get(R.string.nsl_archive_storage_usage));
        storageUsageLabel.setTextSize(13);
        storageUsageLabel.setTextColor(activity.subtextColor());
        storageUsageRow.addView(storageUsageLabel, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView storageUsageValue = new TextView(activity);
        storageUsageValue.setText(I18n.get(R.string.nsl_archive_calculating));
        storageUsageValue.setTextSize(13);
        storageUsageValue.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        storageUsageValue.setTextColor(activity.textColor());
        storageUsageRow.addView(storageUsageValue, PageViewUtils.wrapWrap());
        storageCard.addView(storageUsageRow, PageViewUtils.matchWrapWithTop(activity, 10));

        LinearLayout retentionRow = new LinearLayout(activity);
        retentionRow.setOrientation(LinearLayout.HORIZONTAL);
        retentionRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout retentionTextCol = new LinearLayout(activity);
        retentionTextCol.setOrientation(LinearLayout.VERTICAL);

        TextView retentionLabel = new TextView(activity);
        retentionLabel.setText(I18n.get(R.string.nsl_archive_retention_days));
        retentionLabel.setTextSize(14);
        retentionLabel.setTextColor(activity.textColor());
        retentionTextCol.addView(retentionLabel, PageViewUtils.matchWrap());

        TextView retentionHint = new TextView(activity);
        retentionHint.setText(I18n.get(R.string.nsl_archive_retention_hint,
                MIN_RETENTION_DAYS, MAX_RETENTION_DAYS, NotificationArchive.DEFAULT_RETENTION_DAYS));
        retentionHint.setTextSize(11);
        retentionHint.setTextColor(activity.subtextColor());
        retentionTextCol.addView(retentionHint, PageViewUtils.matchWrapWithTop(activity, 2));

        retentionRow.addView(retentionTextCol, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout retentionInputWrap = new LinearLayout(activity);
        retentionInputWrap.setOrientation(LinearLayout.HORIZONTAL);
        retentionInputWrap.setGravity(Gravity.CENTER_VERTICAL);

        EditText retentionInput = new EditText(activity);
        retentionInput.setHint(String.valueOf(NotificationArchive.DEFAULT_RETENTION_DAYS));
        retentionInput.setText(String.valueOf(savedRetentionDays));
        retentionInput.setTextSize(14);
        retentionInput.setTextColor(activity.textColor());
        retentionInput.setHintTextColor(activity.subtextColor());
        retentionInput.setSingleLine(true);
        retentionInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        retentionInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        retentionInput.setGravity(Gravity.CENTER);
        retentionInput.setMinWidth(activity.dp(72));
        retentionInput.setMinHeight(activity.dp(40));
        retentionInput.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        retentionInput.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        retentionInput.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        retentionInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            hideKeyboard(retentionInput);
            retentionInput.clearFocus();
            return true;
        });
        retentionInputWrap.addView(retentionInput, PageViewUtils.wrapWrap());

        TextView retentionUnit = new TextView(activity);
        retentionUnit.setText(I18n.get(R.string.nsl_archive_unit_days));
        retentionUnit.setTextSize(13);
        retentionUnit.setTextColor(activity.subtextColor());
        LinearLayout.LayoutParams unitLp = PageViewUtils.wrapWrap();
        unitLp.leftMargin = activity.dp(6);
        retentionInputWrap.addView(retentionUnit, unitLp);

        LinearLayout.LayoutParams inputWrapLp = PageViewUtils.wrapWrap();
        inputWrapLp.leftMargin = activity.dp(12);
        retentionRow.addView(retentionInputWrap, inputWrapLp);
        storageCard.addView(retentionRow, PageViewUtils.matchWrapWithTop(activity, 12));

        body.addView(storageCard, PageViewUtils.matchWrapWithTop(activity, 12));

        View.OnFocusChangeListener inputFocusListener = (v, hasFocus) -> {
            if (hasFocus) {
                scroll.post(() -> scroll.requestChildFocus(body, v));
            }
        };
        keywordsInput.setOnFocusChangeListener(inputFocusListener);
        channelsInput.setOnFocusChangeListener(inputFocusListener);
        retentionInput.setOnFocusChangeListener(inputFocusListener);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_archive_rules_title))
                .setView(scroll)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), (d, w) -> {
                    String keywordsText = keywordsInput.getText() == null
                            ? "" : keywordsInput.getText().toString().trim();
                    String channelsText = channelsInput.getText() == null
                            ? "" : channelsInput.getText().toString().trim();
                    int retentionDays = parseRetentionDays(retentionInput.getText() == null
                            ? "" : retentionInput.getText().toString());
                    Set<String> selectedRecordEventTypes = new HashSet<>();
                    for (int i = 0; i < eventTypeFilters.length; i++) {
                        if (eventTypeChecks[i].isChecked()) {
                            selectedRecordEventTypes.add(eventTypeFilters[i].eventType);
                        }
                    }
                    activity.prefs().edit()
                            .putBoolean(PREF_APP_FILTER_ENABLED, appFilterSwitch.isChecked())
                            .putInt(PREF_APP_FILTER_MODE, draftAppMode[0])
                            .putStringSet(PREF_APP_FILTER_PACKAGES, new HashSet<>(draftAppPackages))
                            .putBoolean(PREF_KEYWORD_FILTER_ENABLED, keywordFilterSwitch.isChecked())
                            .putInt(PREF_KEYWORD_FILTER_MODE, draftKeywordMode[0])
                            .putString(NotificationArchive.PREF_KEYWORDS, keywordsText)
                            .putBoolean(PREF_CHANNEL_FILTER_ENABLED, channelFilterSwitch.isChecked())
                            .putInt(PREF_CHANNEL_FILTER_MODE, draftChannelMode[0])
                            .putString(PREF_CHANNEL_FILTER_CHANNELS, channelsText)
                            .putStringSet(NotificationArchive.PREF_EVENT_TYPES, selectedRecordEventTypes)
                            .putInt(NotificationArchive.PREF_RETENTION_DAYS, retentionDays)
                            .apply();
                    SettingsStore.notifyChanged(activity);
                    if (activity.prefs().getBoolean(
                            NotificationArchive.PREF_ENABLED, NotificationArchive.DEFAULT_ENABLED)) {
                        final Context appContext = activity.getApplicationContext();
                        QUERY_EXECUTOR.execute(() -> {
                            try {
                                NotificationArchive.pruneExpired(appContext);
                            } catch (Throwable ignored) {
                            }
                        });
                    }
                    updateRuleButtonState();
                    reload();
                })
                .create();
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            int maxHeight = Math.round(activity.getResources().getDisplayMetrics().heightPixels * 0.8f);
            window.setLayout(window.getAttributes().width, maxHeight);
        }
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);

        final Context appContext = activity.getApplicationContext();
        QUERY_EXECUTOR.execute(() -> {
            long bytes = -1L;
            try {
                bytes = NotificationArchive.getStorageBytes(appContext);
            } catch (Throwable ignored) {
            }
            final String text = bytes >= 0L ? formatStorageBytes(bytes) : I18n.get(R.string.nsl_archive_read_failed);
            activity.runOnUiThread(() -> {
                if (!activity.isDestroyed() && !activity.isFinishing() && dialog.isShowing()) {
                    storageUsageValue.setText(text);
                }
            });
        });
    }

    private static int parseRetentionDays(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return NotificationArchive.DEFAULT_RETENTION_DAYS;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return Math.max(MIN_RETENTION_DAYS, Math.min(MAX_RETENTION_DAYS, parsed));
        } catch (NumberFormatException ignored) {
            return NotificationArchive.DEFAULT_RETENTION_DAYS;
        }
    }

    private static String formatStorageBytes(long bytes) {
        if (bytes <= 0L) {
            return "0 B";
        }
        if (bytes < 1024L) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0d;
        if (kb < 1024.0d) {
            return String.format(Locale.US, kb >= 100.0d ? "%.0f KB" : "%.1f KB", kb);
        }
        double mb = kb / 1024.0d;
        if (mb < 1024.0d) {
            return String.format(Locale.US, mb >= 100.0d ? "%.0f MB" : "%.2f MB", mb);
        }
        double gb = mb / 1024.0d;
        return String.format(Locale.US, "%.2f GB", gb);
    }

    private LinearLayout buildRuleSectionCard() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(activity.roundRect(activity.surfaceColor(), 16));
        card.setPadding(activity.dp(14), activity.dp(6), activity.dp(14), activity.dp(14));
        return card;
    }

    private MaterialSwitch buildRuleSectionSwitch(String title, boolean checked) {
        MaterialSwitch filterSwitch = new MaterialSwitch(activity);
        activity.styleSwitch(filterSwitch);
        filterSwitch.setText(title);
        filterSwitch.setTextSize(15);
        filterSwitch.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        filterSwitch.setTextColor(activity.textColor());
        filterSwitch.setChecked(checked);
        return filterSwitch;
    }

    private EditText buildRuleMultilineInput(String hint, String initialText) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setTextSize(13);
        input.setTextColor(activity.textColor());
        input.setHintTextColor(activity.subtextColor());
        input.setSingleLine(false);
        input.setMinLines(2);
        input.setMaxLines(4);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        input.setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10));
        input.setText(initialText);
        return input;
    }

    private void bindRuleFilterSwitch(MaterialSwitch filterSwitch, View filterBody) {
        Runnable syncEnabled = () -> {
            boolean enabled = filterSwitch.isChecked();
            activity.setEnabledRecursively(filterBody, enabled);
            filterBody.setAlpha(enabled ? 1f : 0.45f);
        };
        syncEnabled.run();
        filterSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (button.isPressed()) {
                activity.performTapHaptic(button);
            }
            syncEnabled.run();
        });
    }

    private View buildModeSegmentedControl(
            String blacklistLabel,
            String whitelistLabel,
            int initialMode,
            IntConsumer onModeSelected) {
        LinearLayout track = new LinearLayout(activity);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        track.setPadding(activity.dp(3), activity.dp(3), activity.dp(3), activity.dp(3));

        TextView blacklistBtn = buildSegmentOption(blacklistLabel);
        TextView whitelistBtn = buildSegmentOption(whitelistLabel);

        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        track.addView(blacklistBtn, segLp);
        track.addView(whitelistBtn, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        int[] currentMode = {initialMode == FILTER_MODE_WHITELIST ? FILTER_MODE_WHITELIST : FILTER_MODE_BLACKLIST};
        Runnable render = () -> {
            boolean isWhitelist = currentMode[0] == FILTER_MODE_WHITELIST;
            styleSegmentOption(blacklistBtn, !isWhitelist);
            styleSegmentOption(whitelistBtn, isWhitelist);
        };
        render.run();

        activity.setTapClickListener(blacklistBtn, v -> {
            if (currentMode[0] != FILTER_MODE_BLACKLIST) {
                currentMode[0] = FILTER_MODE_BLACKLIST;
                render.run();
                onModeSelected.accept(FILTER_MODE_BLACKLIST);
            }
        });
        activity.setTapClickListener(whitelistBtn, v -> {
            if (currentMode[0] != FILTER_MODE_WHITELIST) {
                currentMode[0] = FILTER_MODE_WHITELIST;
                render.run();
                onModeSelected.accept(FILTER_MODE_WHITELIST);
            }
        });
        return track;
    }

    private TextView buildSegmentOption(String text) {
        TextView option = new TextView(activity);
        option.setText(text);
        option.setTextSize(12);
        option.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        option.setGravity(Gravity.CENTER);
        option.setMinHeight(activity.dp(34));
        option.setMaxLines(1);
        option.setEllipsize(TextUtils.TruncateAt.END);
        option.setPadding(activity.dp(8), activity.dp(6), activity.dp(8), activity.dp(6));
        return option;
    }

    private void styleSegmentOption(TextView option, boolean selected) {
        option.setBackground(selected ? activity.roundRect(activity.primaryContainerColor(), 10) : null);
        option.setTextColor(selected ? activity.primaryDeepColor() : activity.subtextColor());
    }

    private void updateRuleAppSelectorRow(
            LinearLayout iconStrip,
            TextView summaryView,
            Set<String> selected) {
        iconStrip.removeAllViews();
        LinearLayout.LayoutParams summaryLp = (LinearLayout.LayoutParams) summaryView.getLayoutParams();
        if (selected.isEmpty()) {
            iconStrip.setVisibility(View.GONE);
            if (summaryLp != null) {
                summaryLp.leftMargin = 0;
            }
            summaryView.setText(I18n.get(R.string.nsl_archive_select_target_apps));
            summaryView.setTextColor(activity.subtextColor());
            return;
        }
        iconStrip.setVisibility(View.VISIBLE);
        int shownIcons = 0;
        String firstLabel = null;
        for (String pkg : selected) {
            if (firstLabel == null) {
                firstLabel = resolveAppLabel(pkg);
            }
            if (shownIcons < 3) {
                ImageView iconView = new ImageView(activity);
                iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iconView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                iconView.setImageDrawable(resolveAppIcon(pkg));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        activity.dp(20), activity.dp(20));
                lp.rightMargin = activity.dp(4);
                iconStrip.addView(iconView, lp);
                shownIcons++;
            } else {
                break;
            }
        }
        if (summaryLp != null) {
            summaryLp.leftMargin = activity.dp(4);
        }
        summaryView.setTextColor(activity.textColor());
        if (selected.size() == 1) {
            summaryView.setText(firstLabel);
        } else {
            summaryView.setText(I18n.get(R.string.nsl_archive_apps_summary, firstLabel, selected.size()));
        }
    }

    private int readFilterMode(String key) {
        return activity.prefs().getInt(key, FILTER_MODE_BLACKLIST) == FILTER_MODE_WHITELIST
                ? FILTER_MODE_WHITELIST : FILTER_MODE_BLACKLIST;
    }

    private TextView buildChip(String text) {
        TextView chip = new TextView(activity);
        chip.setText(text);
        chip.setTextSize(13);
        chip.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        chip.setGravity(Gravity.CENTER);
        chip.setMinHeight(activity.dp(34));
        chip.setPadding(activity.dp(12), activity.dp(6), activity.dp(12), activity.dp(6));
        return chip;
    }

    private LinearLayout buildDropdownChip(String text) {
        LinearLayout chip = new LinearLayout(activity);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setMinimumHeight(activity.dp(34));
        chip.setPadding(activity.dp(12), activity.dp(6), activity.dp(8), activity.dp(6));

        TextView label = new TextView(activity);
        label.setText(text);
        label.setTextSize(13);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setMaxLines(1);
        label.setEllipsize(TextUtils.TruncateAt.END);
        chip.addView(label, PageViewUtils.wrapWrap());

        ImageView arrow = new ImageView(activity);
        arrow.setImageResource(R.drawable.ic_section_expand);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(
                activity.dp(14), activity.dp(14));
        arrowLp.leftMargin = activity.dp(4);
        chip.addView(arrow, arrowLp);
        return chip;
    }

    private void updateFilterChips() {
        String today = todayDayString();
        boolean isToday = today.equals(selectedDay);
        boolean isAllDays = TextUtils.isEmpty(selectedDay);
        boolean isCustomDay = !isToday && !isAllDays;

        String yesterday = yesterdayDayString();
        if (isAllDays) {
            customDayChipLabel.setText(I18n.get(R.string.nsl_common_all_dates));
        } else if (isToday) {
            customDayChipLabel.setText(I18n.get(R.string.nsl_common_today));
        } else if (isCustomDay) {
            customDayChipLabel.setText(yesterday.equals(selectedDay) ? I18n.get(R.string.nsl_common_yesterday) : selectedDay);
        }
        styleDropdownChip(customDayChip, customDayChipLabel, customDayChipArrow, !isAllDays);
        customDayChip.setContentDescription(I18n.get(R.string.nsl_archive_filter_by_date_desc, customDayChipLabel.getText()));

        boolean pkgFiltered = !allPackagesSelected;
        if (allPackagesSelected) {
            packageChipLabel.setText(I18n.get(R.string.nsl_common_all_apps));
        } else if (selectedPackages.isEmpty()) {
            packageChipLabel.setText(I18n.get(R.string.nsl_archive_no_apps_selected));
        } else if (selectedPackages.size() == 1) {
            packageChipLabel.setText(resolveAppLabel(selectedPackages.iterator().next()));
        } else {
            String first = resolveAppLabel(selectedPackages.iterator().next());
            packageChipLabel.setText(I18n.get(R.string.nsl_archive_apps_chip_summary, first, selectedPackages.size()));
        }
        styleDropdownChip(packageChip, packageChipLabel, packageChipArrow, pkgFiltered);
        packageChip.setContentDescription(I18n.get(R.string.nsl_archive_filter_apps_desc, packageChipLabel.getText()));

        for (EventTypeFilterItem item : eventTypeFilters) {
            if (item.chip == null) {
                continue;
            }
            boolean active = selectedEventTypes.contains(item.eventType);
            item.chip.setSelected(active);
            String stateDesc = I18n.get(active
                    ? R.string.nsl_archive_event_filter_enabled
                    : R.string.nsl_archive_event_filter_disabled, item.getLabel());
            item.chip.setContentDescription(stateDesc);
            item.chip.setTooltipText(stateDesc);
            item.dot.setAlpha(active ? 1f : 0.3f);
        }
    }

    private void buildEventTypeChip(EventTypeFilterItem item) {
        LinearLayout chip = new LinearLayout(activity);
        chip.setGravity(Gravity.CENTER);
        chip.setMinimumWidth(activity.dp(32));
        chip.setMinimumHeight(activity.dp(36));
        chip.setBackground(activity.roundRect(Color.TRANSPARENT, 18));
        chip.setTooltipText(I18n.get(R.string.nsl_archive_event_filter_tooltip, item.getLabel()));

        View dot = new View(activity);
        GradientDrawable dotDrawable = new GradientDrawable();
        dotDrawable.setShape(GradientDrawable.OVAL);
        dotDrawable.setColor(item.dotColor);
        dot.setBackground(dotDrawable);
        dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        chip.addView(dot, new LinearLayout.LayoutParams(activity.dp(10), activity.dp(10)));

        activity.setTapClickListener(chip, v -> {
            if (selectedEventTypes.contains(item.eventType)) {
                selectedEventTypes.remove(item.eventType);
            } else {
                selectedEventTypes.add(item.eventType);
            }
            updateFilterChips();
            reload();
        });

        item.chip = chip;
        item.dot = dot;
    }

    private boolean isEventTypeFiltered() {
        return selectedEventTypes.size() < eventTypeFilters.length;
    }

    private Set<String> snapshotQueryEventTypes() {
        Set<String> types = new LinkedHashSet<>(selectedEventTypes);
        types.add(NotificationArchive.EVENT_LOST);
        return types;
    }

    private void styleDropdownChip(
            LinearLayout chip,
            TextView label,
            ImageView arrow,
            boolean active) {
        chip.setBackground(activity.roundRect(
                active ? activity.primaryContainerColor() : activity.surfaceSoftColor(), 16));
        int fg = active ? activity.primaryDeepColor() : activity.textColor();
        label.setTextColor(fg);
        arrow.setColorFilter(fg);
    }

    private void reload() {
        final int generation = ++queryGeneration;
        displayedRows.clear();
        hasMoreRows = false;
        loadingMore = false;
        setLoadMoreButtonLoading(false);
        final String queryDay = TextUtils.isEmpty(selectedDay) ? null : selectedDay;
        final String queryKeyword = TextUtils.isEmpty(keyword) ? null : keyword;
        final boolean queryAllPackages = allPackagesSelected;
        final Set<String> queryPackages = queryAllPackages
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> queryEventTypes = snapshotQueryEventTypes();
        final boolean queryEventFiltered = isEventTypeFiltered();
        final Context appContext = activity.getApplicationContext();

        QUERY_EXECUTOR.execute(() -> {
            long total = 0L;
            List<NotificationArchive.Row> rows = new ArrayList<>();
            List<String> packages = new ArrayList<>();
            try {
                NotificationArchive.Page page = NotificationArchive.queryPage(
                        appContext, queryPackages, queryDay, queryKeyword,
                        QUERY_LIMIT, queryEventTypes);
                total = page.total;
                rows = page.rows;
                packages = page.packages;
            } catch (Throwable ignored) {
            }
            final long finalTotal = total;
            final List<DisplayRow> finalDisplayRows = prepareDisplayRows(appContext, rows);
            final List<String> finalPackages = packages;
            final boolean finalHasMore = finalDisplayRows.size() >= QUERY_LIMIT;
            activity.runOnUiThread(() -> {
                if (generation != queryGeneration || activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                for (DisplayRow item : finalDisplayRows) {
                    if (!TextUtils.isEmpty(item.row.packageName)) {
                        knownPackages.add(item.row.packageName);
                    }
                }
                knownPackages.addAll(finalPackages);
                if (allPackagesSelected) {
                    selectedPackages.addAll(knownPackages);
                }
                displayedRows.addAll(finalDisplayRows);
                totalCount = finalTotal;
                hasMoreRows = finalHasMore;
                renderResults(displayedRows, finalTotal, hasMoreRows,
                        !allPackagesSelected || queryDay != null
                                || queryKeyword != null || queryEventFiltered);
            });
        });
    }

    private void loadMore() {
        if (loadingMore || !hasMoreRows) {
            return;
        }
        loadingMore = true;
        setLoadMoreButtonLoading(true);
        final int generation = queryGeneration;
        final String queryDay = TextUtils.isEmpty(selectedDay) ? null : selectedDay;
        final String queryKeyword = TextUtils.isEmpty(keyword) ? null : keyword;
        final Set<String> queryPackages = allPackagesSelected
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> queryEventTypes = snapshotQueryEventTypes();
        final int offset = displayedRows.size();
        final Context appContext = activity.getApplicationContext();
        QUERY_EXECUTOR.execute(() -> {
            List<NotificationArchive.Row> rows;
            try {
                rows = NotificationArchive.query(
                        appContext, queryPackages, queryDay, queryKeyword,
                        QUERY_LIMIT, offset, queryEventTypes);
            } catch (Throwable ignored) {
                rows = new ArrayList<>();
            }
            final List<DisplayRow> nextDisplayRows = prepareDisplayRows(appContext, rows);
            final boolean finalHasMore = nextDisplayRows.size() >= QUERY_LIMIT;
            activity.runOnUiThread(() -> {
                if (generation != queryGeneration || activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                loadingMore = false;
                boolean hadExistingRows = !displayedRows.isEmpty();
                displayedRows.addAll(nextDisplayRows);
                hasMoreRows = finalHasMore;
                appendMoreResults(nextDisplayRows, hadExistingRows, totalCount, hasMoreRows);
            });
        });
    }

    private List<DisplayRow> prepareDisplayRows(
            Context context,
            List<NotificationArchive.Row> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        SimpleDateFormat rowTimeFormat = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault());
        List<DisplayRow> prepared = new ArrayList<>(rows.size());
        for (NotificationArchive.Row row : rows) {
            String appLabel = TextUtils.isEmpty(row.packageName)
                    ? I18n.get(R.string.nsl_common_unknown)
                    : resolveAppLabel(context, row.packageName);
            String formattedTime = rowTimeFormat.format(new Date(row.time));
            String summary = extractSummary(row);
            prepared.add(new DisplayRow(row, appLabel, formattedTime, summary));
        }
        return prepared;
    }

    private void renderResults(
            List<DisplayRow> rows,
            long totalCount,
            boolean hasMore,
            boolean filtered) {
        updateCountView(rows.size(), totalCount);
        loadMoreButton = null;
        listContent.removeAllViews();
        if (rows.isEmpty()) {
            LinearLayout emptyBox = new LinearLayout(activity);
            emptyBox.setOrientation(LinearLayout.VERTICAL);
            emptyBox.setGravity(Gravity.CENTER);
            emptyBox.setPadding(activity.dp(16), activity.dp(32), activity.dp(16), activity.dp(32));

            TextView empty = new TextView(activity);
            boolean hasNonDayFilter = !allPackagesSelected
                    || !TextUtils.isEmpty(keyword)
                    || isEventTypeFiltered();
            if (hasNonDayFilter) {
                empty.setText(I18n.get(R.string.nsl_archive_empty_filtered));
            } else if (filtered && todayDayString().equals(selectedDay)) {
                empty.setText(I18n.get(R.string.nsl_archive_empty_today));
            } else {
                empty.setText(I18n.get(R.string.nsl_archive_empty_all));
            }
            empty.setTextSize(14);
            empty.setTextColor(activity.subtextColor());
            empty.setGravity(Gravity.CENTER);
            emptyBox.addView(empty, PageViewUtils.wrapWrap());

            if (!TextUtils.isEmpty(selectedDay)) {
                TextView switchAll = buildChip(I18n.get(R.string.nsl_archive_view_all_dates));
                switchAll.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
                switchAll.setTextColor(activity.primaryDeepColor());
                activity.setTapClickListener(switchAll, v -> {
                    selectedDay = null;
                    updateFilterChips();
                    reload();
                });
                LinearLayout.LayoutParams btnLp = PageViewUtils.wrapWrap();
                btnLp.topMargin = activity.dp(12);
                emptyBox.addView(switchAll, btnLp);
            }
            listContent.addView(emptyBox, PageViewUtils.matchWrap());
            return;
        }

        appendRowBatch(rows, false);
        if (hasMore && rows.size() < totalCount) {
            attachLoadMoreButton();
        }
    }

    private void appendMoreResults(
            List<DisplayRow> nextRows,
            boolean hadExistingRows,
            long totalCount,
            boolean hasMore) {
        updateCountView(displayedRows.size(), totalCount);
        if (loadMoreButton != null) {
            listContent.removeView(loadMoreButton);
            loadMoreButton = null;
        }
        appendRowBatch(nextRows, hadExistingRows);
        if (hasMore && displayedRows.size() < totalCount) {
            attachLoadMoreButton();
        }
    }

    private void appendRowBatch(List<DisplayRow> rows, boolean hasLeadingDivider) {
        for (int i = 0; i < rows.size(); i++) {
            if (hasLeadingDivider || i > 0) {
                listContent.addView(buildRowDivider(), buildRowDividerLayoutParams());
            }
            listContent.addView(buildRowView(rows.get(i)), PageViewUtils.matchWrap());
        }
    }

    private void updateCountView(int shownCount, long totalCount) {
        countView.setText(shownCount < totalCount
                ? shownCount + " / " + totalCount
                : String.valueOf(totalCount));
    }

    private void attachLoadMoreButton() {
        TextView more = new TextView(activity);
        more.setTextSize(13);
        more.setTextColor(activity.primaryDeepColor());
        more.setGravity(Gravity.CENTER);
        more.setMinHeight(activity.dp(44));
        activity.setTapClickListener(more, v -> loadMore());
        loadMoreButton = more;
        setLoadMoreButtonLoading(false);
        listContent.addView(more, PageViewUtils.matchWrap());
    }

    private void setLoadMoreButtonLoading(boolean loading) {
        if (loadMoreButton == null) {
            return;
        }
        loadMoreButton.setEnabled(!loading);
        loadMoreButton.setAlpha(loading ? 0.6f : 1f);
        loadMoreButton.setText(I18n.get(loading ? R.string.nsl_common_loading : R.string.nsl_common_load_more));
    }

    private View buildRowDivider() {
        View divider = new View(activity);
        divider.setBackgroundColor(activity.surfaceStrongColor());
        return divider;
    }

    private LinearLayout.LayoutParams buildRowDividerLayoutParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, activity.dp(1));
        int inset = activity.dp(16);
        lp.leftMargin = inset;
        lp.rightMargin = inset;
        return lp;
    }

    private View buildRowView(DisplayRow item) {
        NotificationArchive.Row row = item.row;
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setMinimumHeight(activity.dp(56));
        container.setPadding(activity.dp(16), activity.dp(12), activity.dp(16), activity.dp(12));
        activity.setTapClickListener(container, v -> showDetailDialog(row));

        LinearLayout top = new LinearLayout(activity);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView appView = new TextView(activity);
        appView.setText(item.appLabel);
        appView.setTextSize(15);
        appView.setTypeface(MEDIUM_TYPEFACE);
        appView.setTextColor(activity.textColor());
        appView.setMaxLines(1);
        appView.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(appView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        View badge = buildEventBadge(row.eventType);
        LinearLayout.LayoutParams badgeLp = PageViewUtils.wrapWrap();
        badgeLp.leftMargin = activity.dp(8);
        if (Boolean.TRUE.equals(badge.getTag())) {
            badgeLp.width = activity.dp(8);
            badgeLp.height = activity.dp(8);
        }
        top.addView(badge, badgeLp);

        TextView timeView = new TextView(activity);
        timeView.setText(item.formattedTime);
        timeView.setTextSize(12);
        timeView.setTextColor(activity.subtextColor());
        LinearLayout.LayoutParams timeLp = PageViewUtils.wrapWrap();
        timeLp.leftMargin = activity.dp(8);
        top.addView(timeView, timeLp);

        container.addView(top, PageViewUtils.matchWrap());

        if (!TextUtils.isEmpty(item.summary)) {
            TextView summaryView = new TextView(activity);
            summaryView.setText(item.summary);
            summaryView.setTextSize(13);
            summaryView.setTextColor(activity.subtextColor());
            summaryView.setMaxLines(2);
            summaryView.setEllipsize(TextUtils.TruncateAt.END);
            container.addView(summaryView, PageViewUtils.matchWrapWithTop(activity, 4));
        }
        return container;
    }

    private View buildEventBadge(String eventType) {
        String label;
        int color;
        if (NotificationArchive.EVENT_POST.equals(eventType)) {
            label = I18n.get(R.string.nsl_archive_event_post);
            color = EVENT_COLOR_POST;
        } else if (NotificationArchive.EVENT_UPDATE.equals(eventType)) {
            label = I18n.get(R.string.nsl_archive_event_update);
            color = EVENT_COLOR_UPDATE;
        } else if (NotificationArchive.EVENT_REMOVE.equals(eventType)) {
            label = I18n.get(R.string.nsl_archive_event_remove);
            color = EVENT_COLOR_REMOVE;
        } else {
            TextView badge = new TextView(activity);
            badge.setText(NotificationArchive.EVENT_LOST.equals(eventType)
                    ? I18n.get(R.string.nsl_archive_event_lost) : TextUtils.isEmpty(eventType) ? "-" : eventType);
            badge.setTextSize(11);
            badge.setTypeface(MEDIUM_TYPEFACE);
            badge.setTextColor(NotificationArchive.EVENT_LOST.equals(eventType)
                    ? activity.getColor(R.color.flyme_error) : activity.subtextColor());
            badge.setBackground(activity.roundRect(NotificationArchive.EVENT_LOST.equals(eventType)
                    ? activity.getColor(R.color.flyme_error_soft) : activity.surfaceStrongColor(), 8));
            badge.setPadding(activity.dp(8), activity.dp(2), activity.dp(8), activity.dp(2));
            return badge;
        }

        View badge = new View(activity);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        badge.setBackground(dot);
        badge.setContentDescription(label);
        badge.setTag(Boolean.TRUE);
        return badge;
    }

    private void showDayPicker() {
        String today = todayDayString();
        String yesterday = yesterdayDayString();

        String[] labels = {
                I18n.get(R.string.nsl_archive_day_today_fmt, today),
                I18n.get(R.string.nsl_archive_day_yesterday_fmt, yesterday),
                I18n.get(R.string.nsl_common_all_dates),
                I18n.get(R.string.nsl_archive_pick_date_ellipsis)
        };
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_archive_filter_by_date_title))
                .setItems(labels, (d, which) -> {
                    if (which == 0) {
                        selectedDay = today;
                        updateFilterChips();
                        reload();
                    } else if (which == 1) {
                        selectedDay = yesterday;
                        updateFilterChips();
                        reload();
                    } else if (which == 2) {
                        selectedDay = null;
                        updateFilterChips();
                        reload();
                    } else if (which == 3) {
                        showCalendarDialog();
                    }
                })
                .show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private void showCalendarDialog() {
        Calendar initial = Calendar.getInstance();
        if (!TextUtils.isEmpty(selectedDay)) {
            try {
                Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDay);
                if (parsed != null) {
                    initial.setTime(parsed);
                }
            } catch (Exception ignored) {
            }
        }
        DatePickerDialog picker = new DatePickerDialog(
                activity,
                (view, year, month, dayOfMonth) -> {
                    selectedDay = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                    updateFilterChips();
                    reload();
                },
                initial.get(Calendar.YEAR),
                initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        picker.show();
    }

    private void showQueryPackagePicker() {
        Set<String> initial = allPackagesSelected
                ? new LinkedHashSet<>(knownPackages)
                : new LinkedHashSet<>(selectedPackages);
        showAppMultiSelectDialog(I18n.get(R.string.nsl_archive_filter_apps_title), false, initial, picked -> {
            selectedPackages.clear();
            selectedPackages.addAll(picked);
            allPackagesSelected = knownPackages.isEmpty() || picked.containsAll(knownPackages);
            updateFilterChips();
            reload();
        });
    }

    private void showAppMultiSelectDialog(
            String title,
            boolean includeInstalledApps,
            Set<String> initialSelected,
            Consumer<Set<String>> onConfirm) {
        Set<String> pendingSelected = new LinkedHashSet<>(initialSelected);
        List<AppEntry> allEntries = new ArrayList<>();
        List<AppEntry> visibleEntries = new ArrayList<>();

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(activity.dp(18), activity.dp(4), activity.dp(18), activity.dp(4));

        // Search bar
        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setBackground(activity.roundRect(activity.surfaceStrongColor(), 12));
        searchRow.setPadding(activity.dp(12), 0, activity.dp(4), 0);

        ImageView searchIcon = new ImageView(activity);
        searchIcon.setImageResource(R.drawable.ic_feature_search);
        searchIcon.setColorFilter(activity.subtextColor());
        searchIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        searchRow.addView(searchIcon, new LinearLayout.LayoutParams(activity.dp(18), activity.dp(18)));

        EditText searchInput = new EditText(activity);
        searchInput.setHint(I18n.get(R.string.nsl_common_search_app_hint));
        searchInput.setTextSize(14);
        searchInput.setTextColor(activity.textColor());
        searchInput.setHintTextColor(activity.subtextColor());
        searchInput.setSingleLine(true);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        searchInput.setBackground(null);
        searchInput.setPadding(activity.dp(8), activity.dp(10), activity.dp(4), activity.dp(10));
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            hideKeyboard(searchInput);
            searchInput.clearFocus();
            return true;
        });
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView clearSearch = new ImageView(activity);
        clearSearch.setImageResource(R.drawable.ic_share_clear);
        clearSearch.setColorFilter(activity.subtextColor());
        clearSearch.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
        clearSearch.setContentDescription(I18n.get(R.string.nsl_common_clear_search));
        clearSearch.setVisibility(View.INVISIBLE);
        activity.setTapClickListener(clearSearch, v -> searchInput.setText(""));
        searchRow.addView(clearSearch, new LinearLayout.LayoutParams(activity.dp(34), activity.dp(34)));

        content.addView(searchRow, PageViewUtils.matchWrap());

        // Batch check header row ("全选 / 取消全选")
        LinearLayout batchRow = new LinearLayout(activity);
        batchRow.setOrientation(LinearLayout.HORIZONTAL);
        batchRow.setGravity(Gravity.CENTER_VERTICAL);
        batchRow.setPadding(activity.dp(2), activity.dp(8), activity.dp(2), activity.dp(6));

        LinearLayout selectAllGroup = new LinearLayout(activity);
        selectAllGroup.setOrientation(LinearLayout.HORIZONTAL);
        selectAllGroup.setGravity(Gravity.CENTER_VERTICAL);

        CheckBox masterCheck = new CheckBox(activity);
        masterCheck.setButtonTintList(ColorStateList.valueOf(activity.primaryColor()));
        masterCheck.setClickable(false);
        masterCheck.setFocusable(false);
        masterCheck.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        selectAllGroup.addView(masterCheck, PageViewUtils.wrapWrap());

        TextView masterLabel = new TextView(activity);
        masterLabel.setText(I18n.get(R.string.nsl_common_select_all));
        masterLabel.setTextSize(13);
        masterLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        masterLabel.setTextColor(activity.textColor());
        selectAllGroup.addView(masterLabel, PageViewUtils.wrapWrap());

        TextView countLabel = new TextView(activity);
        countLabel.setTextSize(12);
        countLabel.setTextColor(activity.subtextColor());
        LinearLayout.LayoutParams countLp = PageViewUtils.wrapWrap();
        countLp.leftMargin = activity.dp(8);
        selectAllGroup.addView(countLabel, countLp);

        batchRow.addView(selectAllGroup, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView deselectAllBtn = new TextView(activity);
        deselectAllBtn.setText(I18n.get(R.string.nsl_common_deselect_all));
        deselectAllBtn.setTextSize(12);
        deselectAllBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        deselectAllBtn.setTextColor(activity.primaryDeepColor());
        deselectAllBtn.setBackground(activity.roundRect(activity.primaryContainerColor(), 12));
        deselectAllBtn.setPadding(activity.dp(10), activity.dp(5), activity.dp(10), activity.dp(5));
        batchRow.addView(deselectAllBtn, PageViewUtils.wrapWrap());

        content.addView(batchRow, PageViewUtils.matchWrap());

        MaterialDivider divider = new MaterialDivider(activity);
        divider.setDividerColor(activity.surfaceStrongColor());
        divider.setDividerThickness(activity.dp(1));
        content.addView(divider, PageViewUtils.matchWrap());

        FrameLayout listContainer = new FrameLayout(activity);
        int listHeight = Math.min(activity.dp(340),
                (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.44f));

        ListView listView = new ListView(activity);
        listView.setDivider(new ColorDrawable(Color.TRANSPARENT));
        listView.setDividerHeight(0);
        listView.setSelector(new ColorDrawable(Color.TRANSPARENT));
        listView.setVisibility(View.GONE);
        listContainer.addView(listView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView statusView = new TextView(activity);
        statusView.setText(I18n.get(R.string.nsl_archive_loading_apps));
        statusView.setTextSize(13);
        statusView.setTextColor(activity.subtextColor());
        statusView.setGravity(Gravity.CENTER);
        listContainer.addView(statusView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, listHeight));

        Runnable updateBatchControls = () -> {
            int totalVisible = visibleEntries.size();
            int selectedVisible = 0;
            for (AppEntry entry : visibleEntries) {
                if (pendingSelected.contains(entry.packageName)) {
                    selectedVisible++;
                }
            }
            boolean allVisibleSelected = totalVisible > 0 && selectedVisible == totalVisible;
            masterCheck.setChecked(allVisibleSelected);
            masterLabel.setText(I18n.get(allVisibleSelected ? R.string.nsl_common_deselect_all : R.string.nsl_common_select_all));
            countLabel.setText(I18n.get(R.string.nsl_archive_selected_count_ratio, pendingSelected.size(), allEntries.size()));
            boolean hasAnyVisibleSelected = selectedVisible > 0;
            deselectAllBtn.setEnabled(hasAnyVisibleSelected);
            deselectAllBtn.setAlpha(hasAnyVisibleSelected ? 1f : 0.45f);
        };

        BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() {
                return visibleEntries.size();
            }

            @Override public AppEntry getItem(int position) {
                return visibleEntries.get(position);
            }

            @Override public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                AppRowHolder holder;
                View rowView = convertView;
                if (rowView == null) {
                    LinearLayout row = new LinearLayout(activity);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setMinimumHeight(activity.dp(54));
                    row.setPadding(activity.dp(4), activity.dp(6), activity.dp(4), activity.dp(6));

                    ImageView icon = new ImageView(activity);
                    icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    row.addView(icon, new LinearLayout.LayoutParams(activity.dp(34), activity.dp(34)));

                    LinearLayout textCol = new LinearLayout(activity);
                    textCol.setOrientation(LinearLayout.VERTICAL);
                    textCol.setPadding(activity.dp(12), 0, activity.dp(8), 0);

                    TextView labelView = new TextView(activity);
                    labelView.setTextSize(14);
                    labelView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                    labelView.setTextColor(activity.textColor());
                    labelView.setMaxLines(1);
                    labelView.setEllipsize(TextUtils.TruncateAt.END);
                    textCol.addView(labelView, PageViewUtils.matchWrap());

                    TextView pkgView = new TextView(activity);
                    pkgView.setTextSize(11);
                    pkgView.setTextColor(activity.subtextColor());
                    pkgView.setMaxLines(1);
                    pkgView.setEllipsize(TextUtils.TruncateAt.END);
                    textCol.addView(pkgView, PageViewUtils.matchWrap());

                    row.addView(textCol, new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                    CheckBox check = new CheckBox(activity);
                    check.setButtonTintList(ColorStateList.valueOf(activity.primaryColor()));
                    check.setClickable(false);
                    check.setFocusable(false);
                    check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    row.addView(check, PageViewUtils.wrapWrap());

                    holder = new AppRowHolder(icon, labelView, pkgView, check);
                    row.setTag(holder);
                    rowView = row;
                } else {
                    holder = (AppRowHolder) rowView.getTag();
                }

                AppEntry entry = getItem(position);
                holder.icon.setImageDrawable(entry.icon != null
                        ? entry.icon : resolveAppIcon(entry.packageName));
                holder.label.setText(entry.label);
                holder.pkg.setText(entry.packageName);
                holder.pkg.setVisibility(entry.label.equals(entry.packageName) ? View.GONE : View.VISIBLE);
                holder.check.setChecked(pendingSelected.contains(entry.packageName));
                activity.setTapClickListener(rowView, v -> {
                    if (pendingSelected.contains(entry.packageName)) {
                        pendingSelected.remove(entry.packageName);
                    } else {
                        pendingSelected.add(entry.packageName);
                    }
                    holder.check.setChecked(pendingSelected.contains(entry.packageName));
                    updateBatchControls.run();
                });
                return rowView;
            }
        };
        listView.setAdapter(adapter);

        Runnable applyFilter = () -> {
            String query = searchInput.getText() == null
                    ? "" : searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
            visibleEntries.clear();
            for (AppEntry entry : allEntries) {
                if (query.isEmpty()
                        || entry.label.toLowerCase(Locale.ROOT).contains(query)
                        || entry.packageName.toLowerCase(Locale.ROOT).contains(query)) {
                    visibleEntries.add(entry);
                }
            }
            if (allEntries.isEmpty()) {
                statusView.setText(I18n.get(R.string.nsl_archive_no_recorded_apps));
                statusView.setVisibility(View.VISIBLE);
                listView.setVisibility(View.GONE);
            } else if (visibleEntries.isEmpty()) {
                statusView.setText(I18n.get(R.string.nsl_common_no_matching_apps));
                statusView.setVisibility(View.VISIBLE);
                listView.setVisibility(View.GONE);
            } else {
                statusView.setVisibility(View.GONE);
                listView.setVisibility(View.VISIBLE);
            }
            updateBatchControls.run();
            adapter.notifyDataSetChanged();
        };

        activity.setTapClickListener(selectAllGroup, v -> {
            if (visibleEntries.isEmpty()) {
                return;
            }
            boolean allVisibleSelected = true;
            for (AppEntry entry : visibleEntries) {
                if (!pendingSelected.contains(entry.packageName)) {
                    allVisibleSelected = false;
                    break;
                }
            }
            for (AppEntry entry : visibleEntries) {
                if (allVisibleSelected) {
                    pendingSelected.remove(entry.packageName);
                } else {
                    pendingSelected.add(entry.packageName);
                }
            }
            updateBatchControls.run();
            adapter.notifyDataSetChanged();
        });

        activity.setTapClickListener(deselectAllBtn, v -> {
            if (visibleEntries.isEmpty()) {
                return;
            }
            for (AppEntry entry : visibleEntries) {
                pendingSelected.remove(entry.packageName);
            }
            updateBatchControls.run();
            adapter.notifyDataSetChanged();
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearSearch.setVisibility(s.length() == 0 ? View.INVISIBLE : View.VISIBLE);
                applyFilter.run();
            }

            @Override public void afterTextChanged(Editable s) { }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setView(content)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_confirm), (d, w) -> onConfirm.accept(new LinkedHashSet<>(pendingSelected)))
                .create();
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);

        final Set<String> knownSnapshot = new LinkedHashSet<>(knownPackages);
        final Set<String> selectedSnapshot = new LinkedHashSet<>(initialSelected);
        final Context appContext = activity.getApplicationContext();

        QUERY_EXECUTOR.execute(() -> {
            Set<String> packages = new LinkedHashSet<>(knownSnapshot);
            if (!includeInstalledApps && packages.isEmpty()) {
                try {
                    packages.addAll(NotificationArchive.packages(appContext));
                } catch (Throwable ignored) {
                }
            }
            if (includeInstalledApps) {
                packages.addAll(selectedSnapshot);
                try {
                    PackageManager pm = appContext.getPackageManager();
                    List<ApplicationInfo> installed = pm.getInstalledApplications(0);
                    if (installed != null) {
                        for (ApplicationInfo info : installed) {
                            if (info != null && !TextUtils.isEmpty(info.packageName)) {
                                packages.add(info.packageName);
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }

            List<AppEntry> built = new ArrayList<>(packages.size());
            for (String pkg : packages) {
                if (TextUtils.isEmpty(pkg)) {
                    continue;
                }
                String label = resolveAppLabel(pkg);
                Drawable icon = resolveAppIcon(pkg);
                built.add(new AppEntry(pkg, label, icon));
            }

            Collator collator = Collator.getInstance(Locale.getDefault());
            collator.setStrength(Collator.PRIMARY);
            built.sort((a, b) -> {
                if (includeInstalledApps) {
                    boolean aSel = selectedSnapshot.contains(a.packageName);
                    boolean bSel = selectedSnapshot.contains(b.packageName);
                    if (aSel != bSel) {
                        return aSel ? -1 : 1;
                    }
                    boolean aKnown = knownSnapshot.contains(a.packageName);
                    boolean bKnown = knownSnapshot.contains(b.packageName);
                    if (aKnown != bKnown) {
                        return aKnown ? -1 : 1;
                    }
                }
                int cmp = collator.compare(a.label, b.label);
                return cmp != 0 ? cmp : a.packageName.compareTo(b.packageName);
            });

            activity.runOnUiThread(() -> {
                if (activity.isDestroyed() || activity.isFinishing() || !dialog.isShowing()) {
                    return;
                }
                if (!includeInstalledApps) {
                    knownPackages.addAll(packages);
                    if (allPackagesSelected && initialSelected.isEmpty() && !packages.isEmpty()) {
                        pendingSelected.addAll(packages);
                    }
                }
                allEntries.clear();
                allEntries.addAll(built);
                applyFilter.run();
            });
        });
    }

    private void showDetailDialog(NotificationArchive.Row row) {
        QUERY_EXECUTOR.execute(() -> {
            String payload;
            try {
                payload = NotificationArchive.detail(activity.getApplicationContext(), row.id);
            } catch (Throwable ignored) {
                payload = row.payload;
            }
            if (TextUtils.isEmpty(payload)) {
                payload = row.payload;
            }
            String fullPayload = payload;
            activity.runOnUiThread(() -> {
                if (!activity.isDestroyed() && !activity.isFinishing()) {
                    showDetailDialog(row, fullPayload);
                }
            });
        });
    }

    private void showDetailDialog(NotificationArchive.Row row, String payload) {
        DetailInfo info = extractDetailInfo(row, payload);
        String formattedTime = info.time > 0
                ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
                        .format(new Date(info.time))
                : "";

        ScrollView scroll = new ScrollView(activity);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(activity.dp(20), activity.dp(12), activity.dp(20), activity.dp(8));
        scroll.addView(body, PageViewUtils.matchWrap());

        boolean hasContentCard = !TextUtils.isEmpty(info.title)
                || !TextUtils.isEmpty(info.text)
                || !TextUtils.isEmpty(info.subText);
        if (hasContentCard) {
            LinearLayout contentCard = new LinearLayout(activity);
            contentCard.setOrientation(LinearLayout.VERTICAL);
            contentCard.setBackground(activity.roundRect(activity.surfaceStrongColor(), 14));
            contentCard.setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12));

            boolean hasAbove = false;
            if (!TextUtils.isEmpty(info.title)) {
                addContentBlock(contentCard, I18n.get(R.string.nsl_archive_detail_notif_title), info.title, 15, true, false);
                hasAbove = true;
            }
            if (!TextUtils.isEmpty(info.text)) {
                addContentBlock(contentCard, I18n.get(R.string.nsl_archive_detail_notif_text), info.text, 13, false, hasAbove);
                hasAbove = true;
            }
            if (!TextUtils.isEmpty(info.subText)) {
                addContentBlock(contentCard, I18n.get(R.string.nsl_archive_detail_subtext), info.subText, 12, false, hasAbove);
            }

            LinearLayout.LayoutParams cardLp = PageViewUtils.matchWrap();
            cardLp.bottomMargin = activity.dp(8);
            body.addView(contentCard, cardLp);
        }

        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_pkg), info.packageName);
        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_channel), info.channel);
        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_time), formattedTime);
        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_event_type), formatEventType(info.eventType));
        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_event_reason), formatEventReason(info.eventType, info.reason));
        if (info.droppedCount > 0) {
            addDetailLine(body, I18n.get(R.string.nsl_archive_detail_dropped), String.valueOf(info.droppedCount));
        }
        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_category), info.category);
        addDetailLine(body, I18n.get(R.string.nsl_archive_detail_key), info.key);
        if (info.id > 0) {
            addDetailLine(body, I18n.get(R.string.nsl_archive_detail_record_id), String.valueOf(info.id));
        }

        MaterialButton addRuleButton = new MaterialButton(
                activity, null, com.google.android.material.R.attr.materialButtonStyle);
        addRuleButton.setText(I18n.get(R.string.nsl_archive_add_rule));
        addRuleButton.setTextColor(activity.primaryDeepColor());
        addRuleButton.setTextSize(14);
        addRuleButton.setTypeface(MEDIUM_TYPEFACE);
        addRuleButton.setGravity(Gravity.CENTER);
        addRuleButton.setMinHeight(activity.dp(40));
        addRuleButton.setCornerRadius(activity.dp(20));
        addRuleButton.setBackgroundTintList(
                ColorStateList.valueOf(activity.primaryContainerColor()));
        addRuleButton.setInsetTop(0);
        addRuleButton.setInsetBottom(0);
        activity.setTapClickListener(addRuleButton, v -> {
            ArchiveRulePrefill prefill = buildArchiveRulePrefill(row, payload, info);
            NotificationRulesEditor.showAddRule(
                    activity, prefill.rule, prefill.suggestedTitle, null);
        });
        body.addView(addRuleButton, PageViewUtils.matchWrapWithTop(activity, 12));

        String title = TextUtils.isEmpty(info.packageName) ? I18n.get(R.string.nsl_archive_event_detail_title) : resolveAppLabel(info.packageName);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton(I18n.get(R.string.core_action_close), null)
                .setNeutralButton(I18n.get(R.string.nsl_common_copy), (d, w) -> copyRowToClipboard(info, formattedTime));
        if (!TextUtils.isEmpty(info.packageName)) {
            builder.setNegativeButton(I18n.get(R.string.nsl_archive_only_this_app), (d, w) -> {
                allPackagesSelected = false;
                selectedPackages.clear();
                selectedPackages.add(info.packageName);
                knownPackages.add(info.packageName);
                updateFilterChips();
                reload();
            });
        }
        AlertDialog dialog = builder.show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private void addContentBlock(
            LinearLayout parent,
            String label,
            String value,
            int textSizeSp,
            boolean mediumWeight,
            boolean withTopMargin) {
        TextView labelView = new TextView(activity);
        labelView.setText(label);
        labelView.setTextSize(11);
        labelView.setTextColor(activity.subtextColor());
        parent.addView(labelView, withTopMargin
                ? PageViewUtils.matchWrapWithTop(activity, 8)
                : PageViewUtils.matchWrap());

        TextView valueView = new TextView(activity);
        valueView.setText(value);
        valueView.setTextSize(textSizeSp);
        if (mediumWeight) {
            valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        valueView.setTextColor(activity.textColor());
        valueView.setLineSpacing(0f, 1.15f);
        valueView.setTextIsSelectable(true);
        parent.addView(valueView, PageViewUtils.matchWrapWithTop(activity, 2));
    }

    private void addDetailLine(LinearLayout root, String label, String value) {
        if (TextUtils.isEmpty(value)) {
            return;
        }
        LinearLayout line = new LinearLayout(activity);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.TOP);
        line.setPadding(0, activity.dp(4), 0, activity.dp(4));

        TextView keyView = new TextView(activity);
        keyView.setText(label);
        keyView.setTextSize(12);
        keyView.setTextColor(activity.subtextColor());
        keyView.setMinWidth(activity.dp(60));
        line.addView(keyView, PageViewUtils.wrapWrap());

        TextView valView = new TextView(activity);
        valView.setText(value);
        valView.setTextSize(13);
        valView.setTextColor(activity.textColor());
        valView.setTextIsSelectable(true);
        LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        valLp.leftMargin = activity.dp(10);
        line.addView(valView, valLp);

        root.addView(line, PageViewUtils.matchWrap());
    }

    private void copyRowToClipboard(DetailInfo info, String formattedTime) {
        StringBuilder sb = new StringBuilder();
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_notif_title), info.title);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_notif_text), info.text);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_subtext), info.subText);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_pkg), info.packageName);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_channel), info.channel);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_time), formattedTime);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_event_type), formatEventType(info.eventType));
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_event_reason), formatEventReason(info.eventType, info.reason));
        if (info.droppedCount > 0) {
            appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_dropped), String.valueOf(info.droppedCount));
        }
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_category), info.category);
        appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_key), info.key);
        if (info.id > 0) {
            appendCopyLine(sb, I18n.get(R.string.nsl_archive_detail_record_id), String.valueOf(info.id));
        }
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("notification_archive_event", sb.toString()));
            activity.showToast(I18n.get(R.string.nsl_common_copied));
        }
    }

    private static void appendCopyLine(StringBuilder sb, String label, String value) {
        if (TextUtils.isEmpty(value)) {
            return;
        }
        if (sb.length() > 0) {
            sb.append('\n');
        }
        sb.append(label).append(": ").append(value);
    }

    private String resolveAppLabel(String packageName) {
        return resolveAppLabel(activity, packageName);
    }

    private String resolveAppLabel(Context context, String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return "";
        }
        synchronized (appLabelCache) {
            String cached = appLabelCache.get(packageName);
            if (cached != null) {
                return cached;
            }
        }
        String resolved = packageName;
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            CharSequence label = pm.getApplicationLabel(info);
            if (!TextUtils.isEmpty(label)) {
                resolved = label.toString();
            }
        } catch (Throwable ignored) {
        }
        synchronized (appLabelCache) {
            appLabelCache.put(packageName, resolved);
        }
        return resolved;
    }

    private Drawable resolveAppIcon(String packageName) {
        PackageManager pm = activity.getPackageManager();
        if (TextUtils.isEmpty(packageName)) {
            return pm.getDefaultActivityIcon();
        }
        Drawable.ConstantState cached;
        boolean hasCached;
        synchronized (appIconCache) {
            hasCached = appIconCache.containsKey(packageName);
            cached = appIconCache.get(packageName);
        }
        if (!hasCached) {
            Drawable loaded;
            try {
                loaded = pm.getApplicationIcon(packageName);
            } catch (Throwable ignored) {
                loaded = pm.getDefaultActivityIcon();
            }
            cached = loaded == null ? null : loaded.getConstantState();
            synchronized (appIconCache) {
                appIconCache.put(packageName, cached);
            }
        }
        if (cached != null) {
            return cached.newDrawable(activity.getResources());
        }
        return pm.getDefaultActivityIcon();
    }

    private static String todayDayString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String yesterdayDayString() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    static String extractSummary(NotificationArchive.Row row) {
        if (!TextUtils.isEmpty(row.payload)) {
            String trimmed = row.payload.trim();
            if (trimmed.startsWith("{")) {
                try {
                    JSONObject root = new JSONObject(trimmed);
                    JSONObject notification = root.optJSONObject("notification");
                    JSONObject source = notification != null ? notification : root;
                    JSONObject extras = unwrapObject(source.opt("extras"));
                    String title = firstNonEmpty(source, extras,
                            "title", "android.title", "conversationTitle");
                    String text = firstNonEmpty(source, extras,
                            "text", "android.text", "bigText", "android.bigText",
                            "subText", "android.subText", "ticker", "tickerText", "summaryText");
                    if (!TextUtils.isEmpty(title) && !TextUtils.isEmpty(text)) {
                        return title + " · " + text;
                    }
                    if (!TextUtils.isEmpty(title)) {
                        return title;
                    }
                    if (!TextUtils.isEmpty(text)) {
                        return text;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        if (!TextUtils.isEmpty(row.reason)) {
            return formatEventReason(row.eventType, row.reason);
        }
        return row.payload == null ? "" : row.payload.trim();
    }

    static DetailInfo extractDetailInfo(NotificationArchive.Row row, String payload) {
        String title = "";
        String text = "";
        String subText = "";
        String packageName = row.packageName == null ? "" : row.packageName;
        String channel = "";
        String eventType = row.eventType == null ? "" : row.eventType;
        String reason = row.reason == null ? "" : row.reason;
        String key = row.key == null ? "" : row.key;
        String category = "";
        long time = row.time;
        long droppedCount = 0L;

        String trimmed = payload == null ? "" : payload.trim();
        if (trimmed.startsWith("{")) {
            try {
                JSONObject root = new JSONObject(trimmed);
                JSONObject notification = root.optJSONObject("notification");
                JSONObject source = notification != null ? notification : root;
                JSONObject extras = unwrapObject(source.opt("extras"));
                if (extras == null && source != root) {
                    extras = unwrapObject(root.opt("extras"));
                }
                JSONObject style = unwrapObject(source.opt("style"));

                title = firstNonEmpty(source, extras,
                        "title", "android.title", "conversationTitle", "android.conversationTitle");
                if (title.isEmpty() && style != null) {
                    title = unwrapText(style.opt("conversationTitle"));
                }
                if (title.isEmpty() && source != root) {
                    title = firstNonEmpty(root, null,
                            "title", "android.title", "conversationTitle");
                }

                String bigText = firstNonEmpty(source, extras, "bigText", "android.bigText");
                if (bigText.isEmpty() && source != root) {
                    bigText = firstNonEmpty(root, null, "bigText", "android.bigText");
                }
                String plainText = firstNonEmpty(source, extras,
                        "text", "android.text", "body", "content");
                if (plainText.isEmpty() && source != root) {
                    plainText = firstNonEmpty(root, null,
                            "text", "android.text", "body", "content");
                }
                String textLines = firstNonEmpty(source, extras, "textLines", "android.textLines");
                if (textLines.isEmpty() && source != root) {
                    textLines = firstNonEmpty(root, null, "textLines", "android.textLines");
                }
                String extraSubText = firstNonEmpty(source, extras,
                        "subText", "android.subText", "summaryText", "android.summaryText",
                        "infoText", "android.infoText");
                if (extraSubText.isEmpty() && source != root) {
                    extraSubText = firstNonEmpty(root, null,
                            "subText", "android.subText", "summaryText", "android.summaryText");
                }
                String ticker = firstNonEmpty(source, extras, "ticker", "tickerText");
                if (ticker.isEmpty() && source != root) {
                    ticker = firstNonEmpty(root, null, "ticker", "tickerText");
                }

                if (!bigText.isEmpty()) {
                    text = bigText;
                } else if (!plainText.isEmpty()) {
                    text = plainText;
                } else if (!textLines.isEmpty()) {
                    text = textLines;
                } else if (!extraSubText.isEmpty()) {
                    text = extraSubText;
                } else if (!ticker.isEmpty()) {
                    text = ticker;
                }

                if (!extraSubText.isEmpty()
                        && !extraSubText.equals(title)
                        && !extraSubText.equals(text)) {
                    subText = extraSubText;
                }

                if (packageName.isEmpty()) {
                    packageName = firstNonEmpty(root, source, "package", "packageName", "pkg");
                }
                channel = firstNonEmpty(source, root, "channel", "channelId", "channel_id");
                if (channel.isEmpty() && extras != null) {
                    channel = firstNonEmpty(extras, null, "channel", "channelId", "android.channelId");
                }
                if (eventType.isEmpty()) {
                    eventType = firstNonEmpty(root, source, "eventType", "event_type");
                }
                if (reason.isEmpty()) {
                    reason = firstNonEmpty(root, source, "reason", "cancelReason");
                }
                if (key.isEmpty()) {
                    key = firstNonEmpty(root, source, "key", "notificationKey", "notification_key");
                }
                category = firstNonEmpty(source, root, "category");
                if (time <= 0) {
                    time = firstPositiveLong(root, source, "eventTime", "utcTime", "time", "when");
                }
                droppedCount = firstPositiveLong(root, source, "droppedCount", "dropped_count");
            } catch (Exception ignored) {
            }
        }

        if (title.isEmpty() && text.isEmpty()) {
            if (!trimmed.isEmpty() && !trimmed.startsWith("{") && !trimmed.startsWith("[")
                    && !trimmed.equals(reason)) {
                text = trimmed;
            } else if (!TextUtils.isEmpty(row.payload)) {
                String summary = row.payload.trim();
                if (!summary.isEmpty() && !summary.startsWith("{") && !summary.startsWith("[")
                        && !summary.equals(reason)) {
                    text = summary;
                }
            }
        }

        return new DetailInfo(row.id, title, text, subText, packageName, channel,
                time, eventType, reason, key, category, droppedCount);
    }

    private static String formatEventType(String eventType) {
        if (NotificationArchive.EVENT_POST.equals(eventType)) {
            return I18n.get(R.string.nsl_archive_event_post_detail);
        }
        if (NotificationArchive.EVENT_UPDATE.equals(eventType)) {
            return I18n.get(R.string.nsl_archive_event_update_detail);
        }
        if (NotificationArchive.EVENT_REMOVE.equals(eventType)) {
            return I18n.get(R.string.nsl_archive_event_remove_detail);
        }
        if (NotificationArchive.EVENT_LOST.equals(eventType)) {
            return I18n.get(R.string.nsl_archive_event_lost_detail);
        }
        return eventType == null ? "" : eventType;
    }

    private static String formatEventReason(String eventType, String reason) {
        if (!NotificationArchive.EVENT_REMOVE.equals(eventType) || TextUtils.isEmpty(reason)) {
            return reason == null ? "" : reason;
        }
        final int code;
        try {
            code = Integer.parseInt(reason.trim());
        } catch (NumberFormatException ignored) {
            return reason;
        }
        @StringRes int descRes = switch (code) {
            case 1 -> R.string.nsl_archive_reason_1;
            case 2 -> R.string.nsl_archive_reason_2;
            case 3 -> R.string.nsl_archive_reason_3;
            case 4 -> R.string.nsl_archive_reason_4;
            case 5 -> R.string.nsl_archive_reason_5;
            case 6 -> R.string.nsl_archive_reason_6;
            case 7 -> R.string.nsl_archive_reason_7;
            case 8 -> R.string.nsl_archive_reason_8;
            case 9 -> R.string.nsl_archive_reason_9;
            case 10 -> R.string.nsl_archive_reason_10;
            case 11 -> R.string.nsl_archive_reason_11;
            case 12 -> R.string.nsl_archive_reason_12;
            case 13 -> R.string.nsl_archive_reason_13;
            case 14 -> R.string.nsl_archive_reason_14;
            case 15 -> R.string.nsl_archive_reason_15;
            case 16 -> R.string.nsl_archive_reason_16;
            case 17 -> R.string.nsl_archive_reason_17;
            case 18 -> R.string.nsl_archive_reason_18;
            case 19 -> R.string.nsl_archive_reason_19;
            case 20 -> R.string.nsl_archive_reason_20;
            case 21 -> R.string.nsl_archive_reason_21;
            case 22 -> R.string.nsl_archive_reason_22;
            case 23 -> R.string.nsl_archive_reason_23;
            case 24 -> R.string.nsl_archive_reason_24;
            case 25 -> R.string.nsl_archive_reason_25;
            default -> code == 0 ? R.string.nsl_archive_reason_unknown : R.string.nsl_archive_reason_unrecognized;
        };
        return I18n.get(R.string.nsl_archive_reason_code_fmt, I18n.get(descRes), code);
    }

    private static long firstPositiveLong(JSONObject primary, JSONObject secondary, String... keys) {
        for (JSONObject obj : new JSONObject[]{primary, secondary}) {
            if (obj == null) {
                continue;
            }
            for (String key : keys) {
                long value = unwrapLong(obj.opt(key));
                if (value > 0) {
                    return value;
                }
            }
        }
        return 0L;
    }

    private static long unwrapLong(Object raw) {
        if (raw == null || raw == JSONObject.NULL) {
            return 0L;
        }
        if (raw instanceof JSONObject) {
            JSONObject obj = (JSONObject) raw;
            return obj.has("value") ? unwrapLong(obj.opt("value")) : 0L;
        }
        if (raw instanceof Number) {
            return ((Number) raw).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(raw).trim());
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private static JSONObject unwrapObject(Object raw) {
        if (!(raw instanceof JSONObject)) {
            return null;
        }
        JSONObject obj = (JSONObject) raw;
        Object inner = obj.opt("value");
        return inner instanceof JSONObject ? (JSONObject) inner : obj;
    }

    private static String unwrapText(Object raw) {
        if (raw == null || raw == JSONObject.NULL) {
            return "";
        }
        if (raw instanceof JSONObject) {
            JSONObject obj = (JSONObject) raw;
            if (obj.has("value")) {
                return unwrapText(obj.opt("value"));
            }
            return "";
        }
        if (raw instanceof JSONArray) {
            JSONArray array = (JSONArray) raw;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < array.length(); i++) {
                String item = unwrapText(array.opt(i));
                if (!item.isEmpty()) {
                    if (sb.length() > 0) {
                        sb.append('\n');
                    }
                    sb.append(item);
                }
            }
            return sb.toString();
        }
        String text = String.valueOf(raw).trim();
        return "null".equals(text) ? "" : text;
    }

    private static String firstNonEmpty(JSONObject primary, JSONObject secondary, String... keys) {
        if (primary != null) {
            for (String key : keys) {
                String value = unwrapText(primary.opt(key));
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        if (secondary != null) {
            for (String key : keys) {
                String value = unwrapText(secondary.opt(key));
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return "";
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = activity.getSystemService(InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private static ArchiveRulePrefill buildArchiveRulePrefill(
            NotificationArchive.Row row,
            String payload,
            DetailInfo info) {
        String packageName = info.packageName == null ? "" : info.packageName.trim();
        if (packageName.isEmpty()) {
            packageName = null;
        }
        String channelId = info.channel == null ? "" : info.channel.trim();
        if (channelId.isEmpty()) {
            channelId = null;
        }
        String suggestedTitle = info.title == null ? "" : info.title.trim();

        Integer notificationId = null;
        String tag = null;
        String jsonText = resolveJsonPayload(row, payload);
        if (!jsonText.isEmpty()) {
            try {
                JSONObject root = new JSONObject(jsonText);
                JSONObject notification = root.optJSONObject("notification");
                JSONObject source = notification != null ? notification : root;
                JSONObject fallback = source != root ? source : null;
                notificationId = firstInt(root, fallback, "id", "notificationId", "notification_id");
                String parsedTag = firstNonEmpty(root, fallback, "tag", "notificationTag", "notification_tag");
                if (!parsedTag.isEmpty()) {
                    tag = parsedTag;
                }
            } catch (Exception ignored) {
            }
        }

        NotificationRules.Rule rule = new NotificationRules.Rule(
                NotificationRules.Action.HIDE_ICON,
                packageName,
                channelId,
                null,
                notificationId,
                tag);
        return new ArchiveRulePrefill(rule, suggestedTitle);
    }

    private static String resolveJsonPayload(NotificationArchive.Row row, String payload) {
        if (payload != null) {
            String trimmed = payload.trim();
            if (trimmed.startsWith("{")) {
                return trimmed;
            }
        }
        if (row != null && row.payload != null) {
            String trimmed = row.payload.trim();
            if (trimmed.startsWith("{")) {
                return trimmed;
            }
        }
        return "";
    }

    private static Integer firstInt(JSONObject primary, JSONObject secondary, String... keys) {
        for (JSONObject obj : new JSONObject[]{primary, secondary}) {
            if (obj == null) {
                continue;
            }
            for (String key : keys) {
                if (!obj.has(key) || obj.isNull(key)) {
                    continue;
                }
                Integer value = unwrapInt(obj.opt(key));
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }

    private static Integer unwrapInt(Object raw) {
        if (raw == null || raw == JSONObject.NULL) {
            return null;
        }
        if (raw instanceof JSONObject) {
            JSONObject obj = (JSONObject) raw;
            return obj.has("value") ? unwrapInt(obj.opt("value")) : null;
        }
        if (raw instanceof Number) {
            return Integer.valueOf(((Number) raw).intValue());
        }
        String text = String.valueOf(raw).trim();
        if (text.isEmpty() || "null".equals(text)) {
            return null;
        }
        try {
            return Integer.valueOf(Integer.parseInt(text));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static final class ArchiveRulePrefill {
        final NotificationRules.Rule rule;
        final String suggestedTitle;

        ArchiveRulePrefill(NotificationRules.Rule rule, String suggestedTitle) {
            this.rule = rule;
            this.suggestedTitle = suggestedTitle;
        }
    }

    private static final class DisplayRow {
        final NotificationArchive.Row row;
        final String appLabel;
        final String formattedTime;
        final String summary;

        DisplayRow(
                NotificationArchive.Row row,
                String appLabel,
                String formattedTime,
                String summary) {
            this.row = row;
            this.appLabel = appLabel;
            this.formattedTime = formattedTime;
            this.summary = summary;
        }
    }

    static final class DetailInfo {
        final long id;
        final String title;
        final String text;
        final String subText;
        final String packageName;
        final String channel;
        final long time;
        final String eventType;
        final String reason;
        final String key;
        final String category;
        final long droppedCount;

        DetailInfo(
                long id,
                String title,
                String text,
                String subText,
                String packageName,
                String channel,
                long time,
                String eventType,
                String reason,
                String key,
                String category,
                long droppedCount) {
            this.id = id;
            this.title = title;
            this.text = text;
            this.subText = subText;
            this.packageName = packageName;
            this.channel = channel;
            this.time = time;
            this.eventType = eventType;
            this.reason = reason;
            this.key = key;
            this.category = category;
            this.droppedCount = droppedCount;
        }
    }

    private static final class AppEntry {
        final String packageName;
        final String label;
        final Drawable icon;

        AppEntry(String packageName, String label, Drawable icon) {
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
        }
    }

    private static final class AppRowHolder {
        final ImageView icon;
        final TextView label;
        final TextView pkg;
        final CheckBox check;

        AppRowHolder(ImageView icon, TextView label, TextView pkg, CheckBox check) {
            this.icon = icon;
            this.label = label;
            this.pkg = pkg;
            this.check = check;
        }
    }

    private static final class EventTypeFilterItem {
        final String eventType;
        @StringRes
        final int labelRes;
        final int dotColor;
        LinearLayout chip;
        View dot;

        EventTypeFilterItem(String eventType, @StringRes int labelRes, int dotColor) {
            this.eventType = eventType;
            this.labelRes = labelRes;
            this.dotColor = dotColor;
        }

        String getLabel() {
            return I18n.get(labelRes);
        }
    }
}
