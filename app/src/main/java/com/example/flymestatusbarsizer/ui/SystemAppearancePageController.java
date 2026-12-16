package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class SystemAppearancePageController {
    private SystemAppearancePageController() {
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        LinearLayout camera = new LinearLayout(activity);
        camera.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(camera, I18n.get(R.string.core_appearance_hide_idle_cutout_title),
                I18n.get(R.string.core_appearance_hide_idle_cutout_summary),
                SettingsStore.KEY_HIDE_IDLE_CAMERA_CUTOUT, SettingsStore.DEFAULT_HIDE_IDLE_CAMERA_CUTOUT);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_appearance_camera_cutout_section), "", camera),
                PageViewUtils.matchWrap());
        LinearLayout tint = new LinearLayout(activity);
        tint.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(tint, I18n.get(R.string.core_appearance_tint_enabled_title),
                I18n.get(R.string.core_appearance_tint_enabled_summary),
                SettingsStore.KEY_STATUS_BAR_TINT_ENABLED, SettingsStore.DEFAULT_STATUS_BAR_TINT_ENABLED);
        String[] scenes = {
                I18n.get(R.string.core_appearance_tint_scene_launcher),
                I18n.get(R.string.core_appearance_tint_scene_recents),
                I18n.get(R.string.core_appearance_tint_scene_shade),
                I18n.get(R.string.core_appearance_tint_scene_control_center),
                I18n.get(R.string.core_appearance_tint_scene_lockscreen)
        };
        String[] tintChoices = {
                I18n.get(R.string.core_appearance_tint_choice_system),
                I18n.get(R.string.core_appearance_tint_choice_black),
                I18n.get(R.string.core_appearance_tint_choice_white)
        };
        for (int i = 0; i < scenes.length; i++) {
            activity.addDivider(tint);
            activity.addChoiceRow(tint, scenes[i], "", SettingsStore.STATUS_BAR_TINT_KEYS[i],
                    0, new int[]{0, 1, 2}, tintChoices);
        }
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_appearance_tint_section_title),
                I18n.get(R.string.core_appearance_tint_section_summary), tint),
                PageViewUtils.matchWrapWithTop(activity, 8));
        boolean isNightNow = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        LinearLayout ccMask = new LinearLayout(activity);
        ccMask.setOrientation(LinearLayout.VERTICAL);
        activity.addCompactSwitchRow(ccMask, I18n.get(R.string.core_appearance_cc_mask_enabled_title),
                I18n.get(R.string.core_appearance_cc_mask_enabled_summary),
                SettingsStore.KEY_CONTROL_CENTER_MASK_ENABLED,
                SettingsStore.DEFAULT_CONTROL_CENTER_MASK_ENABLED);
        activity.addDivider(ccMask);
        ColorPreferenceEditor maskColors = new ColorPreferenceEditor(activity).setMonetEnabled(true);
        LinearLayout maskLightPane = new LinearLayout(activity);
        maskLightPane.setOrientation(LinearLayout.VERTICAL);
        maskColors.addColor(maskLightPane, I18n.get(R.string.core_appearance_cc_mask_color),
                SettingsStore.KEY_CONTROL_CENTER_MASK_LIGHT_COLOR,
                SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_COLOR);
        activity.addSliderRow(maskLightPane, I18n.get(R.string.core_appearance_cc_opacity_title),
                I18n.get(R.string.core_appearance_cc_mask_light_opacity_summary),
                SettingsStore.KEY_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT,
                SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_OPACITY_PERCENT, 0, 100, "%");
        LinearLayout maskDarkPane = new LinearLayout(activity);
        maskDarkPane.setOrientation(LinearLayout.VERTICAL);
        maskColors.addColor(maskDarkPane, I18n.get(R.string.core_appearance_cc_mask_color),
                SettingsStore.KEY_CONTROL_CENTER_MASK_DARK_COLOR,
                SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_COLOR);
        activity.addSliderRow(maskDarkPane, I18n.get(R.string.core_appearance_cc_opacity_title),
                I18n.get(R.string.core_appearance_cc_mask_dark_opacity_summary),
                SettingsStore.KEY_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT,
                SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_OPACITY_PERCENT, 0, 100, "%");
        addDayNightTabs(activity, ccMask, maskLightPane, maskDarkPane, isNightNow);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_appearance_cc_mask_section_title),
                I18n.get(R.string.core_appearance_cc_mask_section_summary), ccMask),
                PageViewUtils.matchWrapWithTop(activity, 8));

        LinearLayout ccTileBg = new LinearLayout(activity);
        ccTileBg.setOrientation(LinearLayout.VERTICAL);
        activity.addCompactSwitchRow(ccTileBg, I18n.get(R.string.core_appearance_cc_tile_bg_enabled_title),
                I18n.get(R.string.core_appearance_cc_tile_bg_enabled_summary),
                SettingsStore.KEY_CONTROL_CENTER_TILE_BG_ENABLED,
                SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_ENABLED);
        activity.addDivider(ccTileBg);
        ColorPreferenceEditor tileColors = new ColorPreferenceEditor(activity).setMonetEnabled(true);
        LinearLayout tileLightPane = buildTileModePane(activity, tileColors, false);
        LinearLayout tileDarkPane = buildTileModePane(activity, tileColors, true);
        addDayNightTabs(activity, ccTileBg, tileLightPane, tileDarkPane, isNightNow);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_appearance_cc_tile_bg_section_title),
                I18n.get(R.string.core_appearance_cc_tile_bg_section_summary), ccTileBg),
                PageViewUtils.matchWrapWithTop(activity, 8));
        LinearLayout organizer = new LinearLayout(activity);
        organizer.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(organizer, I18n.get(R.string.core_appearance_ai_organizer_title),
                I18n.get(R.string.core_appearance_ai_organizer_summary),
                I18n.get(R.string.core_action_open), activity::showLauncherOrganizerPage);
        activity.addActionButtonRow(organizer, I18n.get(R.string.core_appearance_usage_sort_title),
                I18n.get(R.string.core_appearance_usage_sort_summary),
                I18n.get(R.string.core_action_open), () -> activity.openPage(MainActivity.Page.LAUNCHER_USAGE_SORT));
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_appearance_organizer_section), "", organizer),
                PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createSystemAppearanceSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static LinearLayout buildTileModePane(MainActivity activity, ColorPreferenceEditor tileColors, boolean dark) {
        LinearLayout pane = new LinearLayout(activity);
        pane.setOrientation(LinearLayout.VERTICAL);

        addSubgroupLabel(activity, pane, I18n.get(R.string.core_appearance_cc_tile_bg_group_title), false);
        tileColors.addColor(pane, I18n.get(R.string.core_appearance_cc_tile_bg_color),
                dark ? SettingsStore.KEY_CONTROL_CENTER_TILE_BG_DARK_COLOR
                        : SettingsStore.KEY_CONTROL_CENTER_TILE_BG_LIGHT_COLOR,
                dark ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_COLOR
                        : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_COLOR);
        activity.addSliderRow(pane, I18n.get(R.string.core_appearance_cc_opacity_title),
                I18n.get(dark ? R.string.core_appearance_cc_tile_bg_dark_opacity_summary
                        : R.string.core_appearance_cc_tile_bg_light_opacity_summary),
                dark ? SettingsStore.KEY_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT
                        : SettingsStore.KEY_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT,
                dark ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_DARK_OPACITY_PERCENT
                        : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_BG_LIGHT_OPACITY_PERCENT,
                0, 100, "%");

        activity.addDivider(pane);
        addSubgroupLabel(activity, pane, I18n.get(R.string.core_appearance_cc_tile_active_group_title), true);
        tileColors.addColor(pane, I18n.get(R.string.core_appearance_cc_tile_active_color),
                I18n.get(R.string.core_appearance_cc_tile_active_keep_system_summary),
                dark ? SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR
                        : SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR,
                dark ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_COLOR
                        : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_COLOR);
        tileColors.addColor(pane, I18n.get(R.string.core_appearance_cc_tile_active_mobile_color),
                I18n.get(R.string.core_appearance_cc_tile_active_mobile_summary),
                dark ? SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR
                        : SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR,
                dark ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_DARK_COLOR
                        : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_MOBILE_LIGHT_COLOR);
        tileColors.addColor(pane, I18n.get(R.string.core_appearance_cc_tile_active_bright_color),
                I18n.get(R.string.core_appearance_cc_tile_active_bright_summary),
                dark ? SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR
                        : SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR,
                dark ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_DARK_COLOR
                        : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_BRIGHT_LIGHT_COLOR);
        activity.addSliderRow(pane, I18n.get(R.string.core_appearance_cc_opacity_title),
                I18n.get(dark ? R.string.core_appearance_cc_tile_active_dark_opacity_summary
                        : R.string.core_appearance_cc_tile_active_light_opacity_summary),
                dark ? SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT
                        : SettingsStore.KEY_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT,
                dark ? SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_DARK_OPACITY_PERCENT
                        : SettingsStore.DEFAULT_CONTROL_CENTER_TILE_ACTIVE_LIGHT_OPACITY_PERCENT,
                0, 100, "%");
        return pane;
    }

    private static void addSubgroupLabel(MainActivity activity, LinearLayout parent, String text, boolean topSpace) {
        TextView label = new TextView(activity);
        label.setText(text);
        label.setTextSize(12);
        label.setTextColor(activity.primaryColor());
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setPadding(0, topSpace ? activity.dp(4) : 0, 0, activity.dp(4));
        parent.addView(label, PageViewUtils.matchWrap());
    }

    private static void addDayNightTabs(MainActivity activity, LinearLayout parent,
            LinearLayout lightPane, LinearLayout darkPane, boolean initialDark) {
        LinearLayout tabRow = new LinearLayout(activity);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabRowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tabRowLp.topMargin = activity.dp(4);
        tabRowLp.bottomMargin = activity.dp(8);

        TextView lightTab = new TextView(activity);
        lightTab.setText(I18n.get(R.string.core_appearance_cc_mode_light));
        lightTab.setTextSize(13);
        lightTab.setGravity(Gravity.CENTER);
        lightTab.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));

        TextView darkTab = new TextView(activity);
        darkTab.setText(I18n.get(R.string.core_appearance_cc_mode_dark));
        darkTab.setTextSize(13);
        darkTab.setGravity(Gravity.CENTER);
        darkTab.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));

        tabRow.addView(lightTab, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams darkLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        darkLp.leftMargin = activity.dp(8);
        tabRow.addView(darkTab, darkLp);
        parent.addView(tabRow, tabRowLp);
        parent.addView(lightPane, PageViewUtils.matchWrap());
        parent.addView(darkPane, PageViewUtils.matchWrap());

        final boolean[] darkSelected = { initialDark };
        Runnable sync = () -> {
            boolean d = darkSelected[0];
            lightTab.setBackground(activity.outlinedRect(
                    d ? activity.surfaceSoftColor() : activity.primaryColor(),
                    d ? activity.strokeColor() : activity.primaryColor(), 1, 10));
            lightTab.setTextColor(d ? activity.textColor() : Color.WHITE);
            darkTab.setBackground(activity.outlinedRect(
                    d ? activity.primaryColor() : activity.surfaceSoftColor(),
                    d ? activity.primaryColor() : activity.strokeColor(), 1, 10));
            darkTab.setTextColor(d ? Color.WHITE : activity.textColor());
            lightPane.setVisibility(d ? View.GONE : View.VISIBLE);
            darkPane.setVisibility(d ? View.VISIBLE : View.GONE);
        };
        activity.setTapClickListener(lightTab, v -> {
            darkSelected[0] = false;
            sync.run();
        });
        activity.setTapClickListener(darkTab, v -> {
            darkSelected[0] = true;
            sync.run();
        });
        sync.run();
    }
}
