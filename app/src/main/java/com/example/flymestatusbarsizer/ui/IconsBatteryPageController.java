package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarIconVisibility;
import com.example.flymestatusbarsizer.util.I18n;

import android.widget.LinearLayout;
import android.view.View;
import com.example.flymestatusbarsizer.config.SettingsStore;

public final class IconsBatteryPageController {
    private IconsBatteryPageController() {
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        root.addView(activity.createIconSizingCard(), PageViewUtils.matchWrap());
        addIconVisibilityCard(activity, root);
        addRingerIconCard(activity, root);
        addBluetoothIconCard(activity, root);
        addVectorDrawableEditorCard(activity, root);
        root.addView(activity.createBatterySettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createNotificationSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createSignalSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createWifiSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static void addBluetoothIconCard(MainActivity activity, LinearLayout root) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout states = new LinearLayout(activity);
        states.setOrientation(LinearLayout.VERTICAL);
        BluetoothIconLibraryEditor.addSettingsRows(activity, states);
        states.setVisibility(SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
                SettingsStore.DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED)
                ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(content, I18n.get(R.string.core_icons_use_vector_icons), null,
                SettingsStore.KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
                SettingsStore.DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
                (button, enabled) -> states.setVisibility(enabled ? View.VISIBLE : View.GONE));
        content.addView(states);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_icons_bluetooth_section), null, content),
                PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static void addRingerIconCard(MainActivity activity, LinearLayout root) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        RingerIconLibrary.Target[] targets = RingerIconLibrary.Target.values();
        for (int i = 0; i < targets.length; i++) {
            if (i > 0) {
                activity.addDivider(content);
            }
            RingerIconLibrary.Target target = targets[i];
            LinearLayout library = new LinearLayout(activity);
            library.setOrientation(LinearLayout.VERTICAL);
            RingerIconLibraryEditor.addSettingsRow(activity, library, target);
            boolean enabled = SettingsStore.readRingerVectorIconEnabled(
                    activity.prefs(), target.enabledKey);
            library.setVisibility(enabled ? View.VISIBLE : View.GONE);
            activity.addSwitchRow(content, target.switchTitle(), null,
                    target.enabledKey, SettingsStore.defaultBoolean(target.enabledKey),
                    (button, isChecked) -> library.setVisibility(isChecked ? View.VISIBLE : View.GONE));
            content.addView(library);
        }
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_icons_ringer_section), null, content),
                PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static void addVectorDrawableEditorCard(MainActivity activity, LinearLayout root) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        VectorIconLibraryController.addSettingsRow(activity, content);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_icons_vector_editor_section),
                I18n.get(R.string.core_icons_vector_editor_summary), content),
                PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static void addIconVisibilityCard(MainActivity activity, LinearLayout root) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        String group = null;
        for (StatusBarIconVisibility.Icon icon : StatusBarIconVisibility.ICONS) {
            String iconGroup = icon.group();
            if (!iconGroup.equals(group)) {
                activity.addProfileSectionHeader(content, iconGroup, "");
                group = iconGroup;
            } else {
                activity.addDivider(content);
            }
            activity.addSwitchRow(content, I18n.get(R.string.core_icons_hide_item_fmt, icon.title()),
                    icon.description(), icon.key, false);
        }
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_icons_hide_section_title),
                I18n.get(R.string.core_icons_hide_section_summary),
                content), PageViewUtils.matchWrapWithTop(activity, 8));
    }
}
