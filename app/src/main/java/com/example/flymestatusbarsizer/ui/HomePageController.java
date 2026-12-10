package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.status.ModuleStatusReader;
import com.example.flymestatusbarsizer.util.I18n;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.core.widget.TextViewCompat;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.divider.MaterialDivider;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.HashSet;
import java.util.Set;

public final class HomePageController {
    private HomePageController() {
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(activity.dp(4), activity.dp(8), activity.dp(4), activity.dp(4));

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(activity, "FlymeBarSizer", 24, activity.textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                title, 18, 24, 1, TypedValue.COMPLEX_UNIT_SP);
        titleCol.addView(title, PageViewUtils.matchWrap());

        TextView subtitle = text(activity, I18n.get(R.string.core_home_subtitle), 13, activity.subtextColor());
        subtitle.setMaxLines(1);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        titleCol.addView(subtitle, PageViewUtils.matchWrapWithTop(activity, 2));

        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMarginEnd(activity.dp(8));
        header.addView(titleCol, titleLp);

        ImageButton searchButton = new ImageButton(activity);
        searchButton.setImageResource(R.drawable.ic_feature_search);
        searchButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        searchButton.setPadding(activity.dp(9), activity.dp(9), activity.dp(9), activity.dp(9));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                activity.dp(40), activity.dp(40));
        searchLp.setMarginEnd(activity.dp(6));
        header.addView(searchButton, searchLp);

        MaterialCardView restartButton = buildHeaderActionButton(activity, R.drawable.ic_refresh_24px,
                I18n.get(R.string.core_home_quick_restart_title), 9, activity::showQuickRestartSheet);
        LinearLayout.LayoutParams restartLp = new LinearLayout.LayoutParams(
                activity.dp(40), activity.dp(40));
        restartLp.setMarginEnd(activity.dp(6));
        header.addView(restartButton, restartLp);

        MaterialCardView donateCard = buildHeaderActionButton(activity, R.drawable.ic_donate_copy,
                I18n.get(R.string.core_home_donate_cd), 10,
                () -> activity.openPage(MainActivity.Page.DONATION));
        header.addView(donateCard, new LinearLayout.LayoutParams(activity.dp(40), activity.dp(40)));

        root.addView(header, PageViewUtils.matchWrap());

        LinearLayout content = activity.addFeatureSearch(root, searchButton);
        View moduleCard = buildModuleToggleCard(activity);
        activity.bindHomeModuleCard(moduleCard);
        content.addView(moduleCard, PageViewUtils.matchWrapWithTop(activity, 12));

        LinearLayout personal = addGroup(activity, content, I18n.get(R.string.core_home_group_features));
        addEntry(activity, personal, I18n.get(R.string.core_page_icons_battery_title),
                I18n.get(R.string.core_home_entry_icons_battery_summary),
                R.drawable.ic_settings_battery, MainActivity.Page.ICONS_BATTERY);
        addEntry(activity, personal, I18n.get(R.string.core_page_time_network_title),
                I18n.get(R.string.core_home_entry_time_network_summary),
                R.drawable.ic_settings_clock, MainActivity.Page.TIME_NETWORK);
        addEntry(activity, personal, I18n.get(R.string.core_page_system_appearance_title),
                I18n.get(R.string.core_home_entry_system_appearance_summary),
                R.drawable.ic_settings_appearance, MainActivity.Page.SYSTEM_APPEARANCE);
        addEntry(activity, personal, I18n.get(R.string.core_page_system_interaction_title),
                I18n.get(R.string.core_home_entry_system_interaction_summary),
                R.drawable.ic_settings_interaction, MainActivity.Page.SYSTEM_INTERACTION);

        LinearLayout tools = addGroup(activity, content, I18n.get(R.string.core_home_group_tools));
        addEntry(activity, tools, I18n.get(R.string.core_page_notification_archive_title),
                I18n.get(R.string.core_home_entry_notification_archive_summary),
                R.drawable.ic_settings_archive, MainActivity.Page.NOTIFICATION_ARCHIVE);
        addEntry(activity, tools, I18n.get(R.string.core_page_advanced_debug_title),
                I18n.get(R.string.core_home_entry_advanced_debug_summary),
                R.drawable.ic_settings_tune, MainActivity.Page.ADVANCED_DEBUG);
        addEntry(activity, tools, I18n.get(R.string.core_page_about_title),
                I18n.get(R.string.core_home_entry_about_summary),
                R.drawable.ic_settings_info, MainActivity.Page.ABOUT);
    }

    private static MaterialCardView buildHeaderActionButton(MainActivity activity, int iconRes,
            String contentDescription, int iconPaddingDp, Runnable onClick) {
        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(20));
        card.setCardBackgroundColor(activity.surfaceStrongColor());
        ImageView icon = new ImageView(activity);
        icon.setImageResource(iconRes);
        icon.setColorFilter(activity.primaryColor());
        icon.setContentDescription(contentDescription);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = activity.dp(iconPaddingDp);
        icon.setPadding(pad, pad, pad, pad);
        card.addView(icon, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        activity.setTapClickListener(card, v -> onClick.run());
        return card;
    }

    public static BottomSheetDialog createQuickRestartSheet(MainActivity activity, LinearLayout content) {
        BottomSheetDialog dialog = new BottomSheetDialog(activity);

        LinearLayout sheet = new LinearLayout(activity);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(activity.backgroundColor());
        float topRadius = activity.dp(28);
        sheetBg.setCornerRadii(new float[]{
                topRadius, topRadius, topRadius, topRadius, 0f, 0f, 0f, 0f
        });
        sheet.setBackground(sheetBg);
        int sheetHorizontalPad = activity.dp(16);
        int sheetTopPad = activity.dp(10);
        int sheetBottomPad = activity.dp(24);
        sheet.setPadding(sheetHorizontalPad, sheetTopPad, sheetHorizontalPad, sheetBottomPad);
        ViewCompat.setOnApplyWindowInsetsListener(sheet, (v, insets) -> {
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(sheetHorizontalPad, sheetTopPad, sheetHorizontalPad, sheetBottomPad + nav.bottom);
            return insets;
        });

        View handle = new View(activity);
        handle.setBackground(activity.roundRect(
                ColorUtils.setAlphaComponent(activity.subtextColor(), 90), 2));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(
                activity.dp(36), activity.dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = activity.dp(14);
        sheet.addView(handle, handleLp);

        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.setPadding(activity.dp(4), 0, activity.dp(4), activity.dp(12));

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(activity, I18n.get(R.string.core_home_quick_restart_title),
                18, activity.textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleCol.addView(title, PageViewUtils.matchWrap());

        TextView subtitle = text(activity, I18n.get(R.string.core_home_quick_restart_summary),
                12, activity.subtextColor());
        titleCol.addView(subtitle, PageViewUtils.matchWrapWithTop(activity, 2));

        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMarginEnd(activity.dp(8));
        headerRow.addView(titleCol, titleLp);

        MaterialCardView refreshBtn = buildHeaderActionButton(activity, R.drawable.ic_refresh_24px,
                I18n.get(R.string.core_home_scope_reload_title), 8, activity::refreshRestartScope);
        refreshBtn.setRadius(activity.dp(18));
        headerRow.addView(refreshBtn, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));
        sheet.addView(headerRow, PageViewUtils.matchWrap());

        NestedScrollView scroll = new NestedScrollView(activity);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        MaterialCardView listCard = new MaterialCardView(activity);
        listCard.setCardElevation(0);
        listCard.setStrokeWidth(0);
        listCard.setRadius(activity.dp(24));
        listCard.setCardBackgroundColor(activity.surfaceSoftColor());
        listCard.setContentPadding(activity.dp(16), activity.dp(12), activity.dp(16), activity.dp(12));
        listCard.addView(content, PageViewUtils.matchWrap());
        scroll.addView(listCard, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sheet.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(sheet);
        dialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.TRANSPARENT);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        });
        return dialog;
    }

    private static View buildModuleToggleCard(MainActivity activity) {
        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(24));
        card.setContentPadding(activity.dp(16), activity.dp(14), activity.dp(16), activity.dp(14));
        card.setContentDescription(I18n.get(R.string.core_home_quick_restart_title));
        activity.setTapClickListener(card, v -> activity.showQuickRestartSheet());

        boolean enabled = SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_ENABLED, SettingsStore.DEFAULT_ENABLED);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout statusArea = new LinearLayout(activity);
        statusArea.setOrientation(LinearLayout.HORIZONTAL);
        statusArea.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(activity);
        icon.setImageResource(R.drawable.ic_module_power);
        icon.setPadding(activity.dp(10), activity.dp(10), activity.dp(10), activity.dp(10));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        statusArea.addView(icon, new LinearLayout.LayoutParams(activity.dp(44), activity.dp(44)));

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);

        LinearLayout titleRow = new LinearLayout(activity);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text(activity, I18n.get(R.string.core_home_module_switch_title), 16,
                enabled ? activity.primaryDeepColor() : activity.textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleRow.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        ImageView chevron = new ImageView(activity);
        chevron.setImageResource(R.drawable.ic_settings_chevron);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                activity.dp(16), activity.dp(16));
        chevronLp.setMarginStart(activity.dp(2));
        titleRow.addView(chevron, chevronLp);

        texts.addView(titleRow, PageViewUtils.matchWrap());

        TextView status = text(activity,
                I18n.get(enabled ? R.string.core_home_module_status_checking
                        : R.string.core_home_module_status_disabled),
                12, enabled ? activity.primaryDeepColor() : activity.subtextColor());
        status.setMaxLines(2);
        status.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(status, PageViewUtils.matchWrapWithTop(activity, 3));

        LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textsLp.setMarginStart(activity.dp(14));
        textsLp.setMarginEnd(activity.dp(8));
        statusArea.addView(texts, textsLp);

        LinearLayout.LayoutParams statusAreaLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        statusAreaLp.setMarginEnd(activity.dp(8));
        row.addView(statusArea, statusAreaLp);

        MaterialSwitch toggle = new MaterialSwitch(activity);
        activity.styleSwitch(toggle);
        toggle.setChecked(enabled);
        toggle.setContentDescription(I18n.get(R.string.core_home_module_switch_title));
        row.addView(toggle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        card.addView(row, PageViewUtils.matchWrap());

        HomeModuleCardViews views = new HomeModuleCardViews(card, icon, title, chevron, status, toggle);
        card.setTag(views);
        applyModuleToggleVisuals(activity, views, enabled, false);

        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                activity.performTapHaptic(buttonView);
            }
            activity.putBooleanSetting(SettingsStore.KEY_ENABLED, isChecked);
            applyModuleToggleVisuals(activity, views, isChecked, true);
            activity.updateHomeModuleStatusView();
            activity.refreshModuleStatus();
            activity.showToast(I18n.get(R.string.core_home_module_switch_saved_toast));
        });
        return card;
    }

    public static void renderHomeModuleStatus(MainActivity activity, View card,
            Set<String> enabledScope, ModuleStatusReader.Snapshot snapshot, boolean scopeLoaded) {
        if (card == null || !(card.getTag() instanceof HomeModuleCardViews views)) {
            return;
        }
        boolean enabled = views.toggle.isChecked();
        if (!enabled) {
            views.status.setText(I18n.get(R.string.core_home_module_status_disabled));
            return;
        }
        if (!scopeLoaded) {
            views.status.setText(I18n.get(R.string.core_home_module_status_checking));
            return;
        }
        if (enabledScope == null) {
            views.status.setText(I18n.get(R.string.core_home_module_status_scope_unavailable));
            return;
        }
        if (enabledScope.isEmpty()) {
            views.status.setText(I18n.get(R.string.core_home_module_status_scope_empty));
            return;
        }
        if (snapshot == null) {
            views.status.setText(I18n.get(R.string.core_home_module_status_checking));
            return;
        }
        Set<String> normalizedScope = new HashSet<>();
        for (String pkg : enabledScope) {
            if (pkg == null || pkg.isEmpty()) continue;
            normalizedScope.add("system".equals(pkg) ? "android" : pkg);
        }
        Set<String> activeScopes = new HashSet<>();
        for (ModuleStatusReader.RunningProcess process : snapshot.runningProcesses()) {
            if (process.isAlive() && normalizedScope.contains(process.packageName())) {
                activeScopes.add(process.packageName());
            }
        }
        int total = normalizedScope.size();
        int active = activeScopes.size();
        int pending = snapshot.pendingPoints();
        if (pending > 0) {
            views.status.setText(I18n.get(R.string.core_home_module_status_scope_pending_fmt,
                    active, total, pending));
        } else {
            views.status.setText(I18n.get(R.string.core_home_module_status_scope_active_fmt,
                    active, total));
        }
    }

    private static void applyModuleToggleVisuals(MainActivity activity, HomeModuleCardViews views,
            boolean enabled, boolean animate) {
        int targetBg = enabled ? activity.primaryContainerColor() : activity.surfaceSoftColor();
        views.card.setCardBackgroundColor(targetBg);
        views.card.setStrokeWidth(0);

        if (enabled) {
            views.icon.setColorFilter(activity.primaryDeepColor());
            views.icon.setBackground(activity.roundRect(
                    ColorUtils.setAlphaComponent(activity.primaryDeepColor(), 24), 14));
            views.title.setTextColor(activity.primaryDeepColor());
            views.chevron.setColorFilter(activity.primaryDeepColor());
            views.chevron.setAlpha(0.55f);
            views.status.setTextColor(activity.primaryDeepColor());
            views.status.setAlpha(0.8f);
        } else {
            views.icon.setColorFilter(activity.subtextColor());
            views.icon.setBackground(activity.roundRect(activity.surfaceStrongColor(), 14));
            views.title.setTextColor(activity.textColor());
            views.chevron.setColorFilter(activity.subtextColor());
            views.chevron.setAlpha(0.5f);
            views.status.setTextColor(activity.subtextColor());
            views.status.setAlpha(1.0f);
        }

        if (animate) {
            int prevBg = enabled ? activity.surfaceSoftColor() : activity.primaryContainerColor();
            ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(), prevBg, targetBg);
            animator.setDuration(220L);
            animator.addUpdateListener(value -> views.card.setCardBackgroundColor((Integer) value.getAnimatedValue()));
            animator.start();
        }
    }

    private static final class HomeModuleCardViews {
        final MaterialCardView card;
        final ImageView icon;
        final TextView title;
        final ImageView chevron;
        final TextView status;
        final MaterialSwitch toggle;

        HomeModuleCardViews(MaterialCardView card, ImageView icon, TextView title,
                ImageView chevron, TextView status, MaterialSwitch toggle) {
            this.card = card;
            this.icon = icon;
            this.title = title;
            this.chevron = chevron;
            this.status = status;
            this.toggle = toggle;
        }
    }

    public static void renderRestartTargets(MainActivity activity, LinearLayout content,
            Set<String> enabledScope, boolean loading) {
        content.removeAllViews();
        if (loading) {
            content.addView(text(activity, I18n.get(R.string.core_home_scope_loading), 14, activity.subtextColor()));
            return;
        }
        if (enabledScope == null) {
            content.addView(text(activity, I18n.get(R.string.core_home_scope_load_failed),
                    14, activity.subtextColor()));
            activity.addActionButtonRow(content, I18n.get(R.string.core_home_scope_reload_title),
                    I18n.get(R.string.core_home_scope_reload_summary),
                    I18n.get(R.string.core_action_retry), activity::refreshRestartScope);
            return;
        }
        int batchCount = activity.getBatchRestartTargets(enabledScope).size();
        boolean restarting = activity.isBatchRestartRunning();
        if (batchCount > 0) {
            TextView button = activity.addActionButtonRow(content, I18n.get(R.string.core_restart_all_title),
                    I18n.get(R.string.core_home_restart_all_summary),
                    I18n.get(restarting ? R.string.core_home_restarting : R.string.core_restart_all_action),
                    () -> activity.restartAllScopeApps(enabledScope));
            button.setEnabled(!restarting);
            button.setAlpha(restarting ? 0.4f : 1f);
            content.addView(text(activity, I18n.get(R.string.core_home_restart_batch_count_fmt, batchCount),
                    12, activity.subtextColor()));
        }
        for (RestartTarget target : RestartTarget.values()) {
            if (!enabledScope.contains(target.packageName) || !activity.isRestartTargetInstalled(target)) {
                continue;
            }
            if (content.getChildCount() > 0) {
                activity.addDivider(content);
            }
            String buttonText = I18n.get(target == RestartTarget.FRAMEWORK
                    ? R.string.core_action_reboot_device : R.string.core_action_restart);
            String targetLabel = target.label();
            TextView button = activity.addActionButtonRow(content, targetLabel, target.summary(),
                    buttonText, () -> activity.restartScopeApp(target));
            button.setContentDescription(I18n.get(R.string.core_action_target_cd_fmt, targetLabel, buttonText));
            button.setEnabled(!restarting);
            button.setAlpha(restarting ? 0.4f : 1f);
        }
        if (content.getChildCount() == 0) {
            String message = I18n.get(enabledScope.isEmpty()
                    ? R.string.core_home_scope_empty
                    : R.string.core_home_scope_no_restartable);
            content.addView(text(activity, message, 14, activity.subtextColor()));
        }
    }

    private static LinearLayout addGroup(MainActivity activity, LinearLayout root, String title) {
        TextView heading = text(activity, title, 13, activity.primaryColor());
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heading.setPadding(activity.dp(16), 0, 0, 0);
        root.addView(heading, PageViewUtils.matchWrapWithTop(activity, 20));

        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(24));
        card.setCardBackgroundColor(activity.surfaceSoftColor());
        card.setContentPadding(0, 0, 0, 0);

        LinearLayout group = new LinearLayout(activity);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setPadding(0, 0, 0, 0);
        card.addView(group, PageViewUtils.matchWrap());
        root.addView(card, PageViewUtils.matchWrapWithTop(activity, 8));
        return group;
    }

    private static void addEntry(MainActivity activity, LinearLayout group, String title,
            String summary, int iconRes, MainActivity.Page page) {
        if (group.getChildCount() > 0) {
            MaterialDivider divider = new MaterialDivider(activity);
            divider.setDividerColor(activity.surfaceStrongColor());
            divider.setDividerInsetStart(activity.dp(74));
            divider.setDividerInsetEnd(activity.dp(16));
            divider.setDividerThickness(activity.dp(1));
            group.addView(divider, PageViewUtils.matchWrap());
        }
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(activity.dp(68));
        row.setPadding(activity.dp(16), activity.dp(12), activity.dp(16), activity.dp(12));
        activity.setTapClickListener(row, v -> activity.openPage(page));

        ImageView icon = new ImageView(activity);
        icon.setImageResource(iconRes);
        icon.setColorFilter(activity.primaryColor());
        icon.setPadding(activity.dp(10), activity.dp(10), activity.dp(10), activity.dp(10));
        icon.setBackground(activity.roundRect(activity.secondarySoftColor(), 14));
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(icon, new LinearLayout.LayoutParams(activity.dp(44), activity.dp(44)));

        LinearLayout texts = new LinearLayout(activity);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(activity, title, 16, activity.textColor());
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        texts.addView(name, PageViewUtils.matchWrap());
        if (summary != null && !summary.isEmpty()) {
            TextView sumView = text(activity, summary, 12, activity.subtextColor());
            texts.addView(sumView, PageViewUtils.matchWrapWithTop(activity, 3));
        }
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textLp.leftMargin = activity.dp(14);
        textLp.rightMargin = activity.dp(8);
        row.addView(texts, textLp);

        ImageView chevron = new ImageView(activity);
        chevron.setImageResource(R.drawable.ic_settings_chevron);
        chevron.setColorFilter(activity.subtextColor());
        chevron.setAlpha(0.6f);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(chevron, new LinearLayout.LayoutParams(activity.dp(20), activity.dp(20)));
        group.addView(row, PageViewUtils.matchWrap());
    }

    private static TextView text(MainActivity activity, String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }
}
