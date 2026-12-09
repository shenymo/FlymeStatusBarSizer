package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.divider.MaterialDivider;
import com.google.android.material.materialswitch.MaterialSwitch;
import android.widget.TextView;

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
        TextView title = text(activity, "FlymeBarSizer", 28, activity.textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleCol.addView(title, PageViewUtils.matchWrap());

        TextView subtitle = text(activity, I18n.get(R.string.core_home_subtitle), 13, activity.subtextColor());
        titleCol.addView(subtitle, PageViewUtils.matchWrapWithTop(activity, 2));

        header.addView(titleCol, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageButton searchButton = new ImageButton(activity);
        searchButton.setImageResource(R.drawable.ic_feature_search);
        searchButton.setScaleType(ImageView.ScaleType.CENTER);
        searchButton.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                activity.dp(48), activity.dp(48));
        searchLp.setMarginEnd(activity.dp(8));
        header.addView(searchButton, searchLp);

        MaterialCardView donateCard = new MaterialCardView(activity);
        donateCard.setCardElevation(0);
        donateCard.setStrokeWidth(0);
        donateCard.setRadius(activity.dp(20));
        donateCard.setCardBackgroundColor(activity.surfaceStrongColor());
        ImageView donate = new ImageView(activity);
        donate.setImageResource(R.drawable.ic_donate_copy);
        donate.setColorFilter(activity.primaryColor());
        donate.setContentDescription(I18n.get(R.string.core_home_donate_cd));
        donate.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        donate.setPadding(activity.dp(10), activity.dp(10), activity.dp(10), activity.dp(10));
        donateCard.addView(donate, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        activity.setTapClickListener(donateCard, v -> activity.openPage(MainActivity.Page.DONATION));
        header.addView(donateCard, new LinearLayout.LayoutParams(activity.dp(40), activity.dp(40)));

        root.addView(header, PageViewUtils.matchWrap());

        LinearLayout content = activity.addFeatureSearch(root, searchButton);
        content.addView(buildModuleToggleCard(activity), PageViewUtils.matchWrapWithTop(activity, 12));
        content.addView(buildRestartCard(activity),
                PageViewUtils.matchWrapWithTop(activity, 10));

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

    private static View buildRestartCard(MainActivity activity) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.bindRestartCardContent(content);
        View card = activity.buildSectionCard(I18n.get(R.string.core_home_quick_restart_title),
                I18n.get(R.string.core_home_quick_restart_summary), content);
        if (card instanceof MaterialCardView) {
            ((MaterialCardView) card).setCardBackgroundColor(activity.surfaceSoftColor());
            ((MaterialCardView) card).setStrokeWidth(0);
            ((MaterialCardView) card).setRadius(activity.dp(24));
        }
        return card;
    }

    private static View buildModuleToggleCard(MainActivity activity) {
        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(24));
        card.setContentPadding(activity.dp(16), activity.dp(12), activity.dp(16), activity.dp(12));

        boolean enabled = SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_ENABLED, SettingsStore.DEFAULT_ENABLED);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        TextView title = text(activity, I18n.get(R.string.core_home_module_switch_title), 15,
                enabled ? activity.primaryDeepColor() : activity.textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        container.addView(title, PageViewUtils.matchWrap());

        LinearLayout controlRow = new LinearLayout(activity);
        controlRow.setGravity(Gravity.CENTER_VERTICAL);
        controlRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView status = text(activity,
                I18n.get(enabled ? R.string.core_state_enabled : R.string.core_state_disabled), 13,
                enabled ? activity.primaryDeepColor() : activity.subtextColor());
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        statusLp.setMarginEnd(activity.dp(6));
        controlRow.addView(status, statusLp);

        MaterialSwitch toggle = new MaterialSwitch(activity);
        activity.styleSwitch(toggle);
        toggle.setChecked(enabled);
        toggle.setContentDescription(I18n.get(R.string.core_home_module_switch_title));
        controlRow.addView(toggle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        container.addView(controlRow, PageViewUtils.matchWrapWithTop(activity, 4));
        TextView restartHint = text(activity, I18n.get(R.string.core_home_module_switch_hint),
                12, activity.subtextColor());
        container.addView(restartHint, PageViewUtils.matchWrapWithTop(activity, 4));
        card.addView(container, PageViewUtils.matchWrap());

        applyModuleToggleVisuals(activity, card, title, status, enabled, false);

        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                activity.performTapHaptic(buttonView);
            }
            activity.putBooleanSetting(SettingsStore.KEY_ENABLED, isChecked);
            applyModuleToggleVisuals(activity, card, title, status, isChecked, true);
            activity.refreshModuleStatus();
            activity.showToast(I18n.get(R.string.core_home_module_switch_saved_toast));
        });
        activity.setTapClickListener(card, v -> toggle.setChecked(!toggle.isChecked()));
        return card;
    }

    private static void applyModuleToggleVisuals(MainActivity activity, MaterialCardView card,
            TextView title, TextView status, boolean enabled, boolean animate) {
        int targetBg = enabled ? activity.primaryContainerColor() : activity.surfaceSoftColor();
        card.setCardBackgroundColor(targetBg);
        card.setStrokeWidth(0);

        if (enabled) {
            title.setTextColor(activity.primaryDeepColor());
            status.setText(I18n.get(R.string.core_state_enabled));
            status.setTextColor(activity.primaryDeepColor());
            status.setAlpha(0.8f);
        } else {
            title.setTextColor(activity.textColor());
            status.setText(I18n.get(R.string.core_state_disabled));
            status.setTextColor(activity.subtextColor());
            status.setAlpha(1.0f);
        }

        if (animate) {
            int prevBg = enabled ? activity.surfaceSoftColor() : activity.primaryContainerColor();
            ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(), prevBg, targetBg);
            animator.setDuration(220L);
            animator.addUpdateListener(value -> card.setCardBackgroundColor((Integer) value.getAnimatedValue()));
            animator.start();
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
