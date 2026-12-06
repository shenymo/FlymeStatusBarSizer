package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.StatusBarIconVisibility;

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
        activity.addSwitchRow(content, "使用矢量图标", null,
                SettingsStore.KEY_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
                SettingsStore.DEFAULT_STATUS_BAR_BLUETOOTH_VECTOR_ICONS_ENABLED,
                (button, enabled) -> states.setVisibility(enabled ? View.VISIBLE : View.GONE));
        content.addView(states);
        root.addView(activity.buildSectionCard("蓝牙图标", null, content),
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
            activity.addSwitchRow(content, target.switchTitle, null,
                    target.enabledKey, SettingsStore.defaultBoolean(target.enabledKey),
                    (button, isChecked) -> library.setVisibility(isChecked ? View.VISIBLE : View.GONE));
            content.addView(library);
        }
        root.addView(activity.buildSectionCard("静音、震动与闹钟", null, content),
                PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static void addVectorDrawableEditorCard(MainActivity activity, LinearLayout root) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        VectorIconLibraryController.addSettingsRow(activity, content);
        root.addView(activity.buildSectionCard("矢量图标编辑器",
                "解析 Android Vector Drawable 代码，修改属性并保存到图标库。", content),
                PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static void addIconVisibilityCard(MainActivity activity, LinearLayout root) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        String group = null;
        for (StatusBarIconVisibility.Icon icon : StatusBarIconVisibility.ICONS) {
            if (!icon.group.equals(group)) {
                activity.addProfileSectionHeader(content, icon.group, "");
                group = icon.group;
            } else {
                activity.addDivider(content);
            }
            activity.addSwitchRow(content, "隐藏" + icon.title, icon.description, icon.key, false);
        }
        root.addView(activity.buildSectionCard("隐藏状态图标",
                "开启后隐藏对应图标并释放占位，作用于状态栏、锁屏和下拉面板。时间、电池、网速、通知和权限提示仍由各自设置控制。切换后需重启 SystemUI 生效。",
                content), PageViewUtils.matchWrapWithTop(activity, 8));
    }
}
