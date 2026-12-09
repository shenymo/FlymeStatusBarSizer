package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.widget.LinearLayout;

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
}
