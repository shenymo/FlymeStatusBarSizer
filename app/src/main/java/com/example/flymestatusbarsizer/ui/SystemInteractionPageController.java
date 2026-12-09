package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.widget.LinearLayout;

public final class SystemInteractionPageController {
    private SystemInteractionPageController() {
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        root.addView(activity.createMBackActionSettingsCard(), PageViewUtils.matchWrap());
        root.addView(activity.createSideGestureSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        LinearLayout otherGestures = new LinearLayout(activity);
        otherGestures.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(otherGestures, I18n.get(R.string.core_interaction_double_tap_lock_title), null,
                SettingsStore.KEY_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED,
                SettingsStore.DEFAULT_STATUS_BAR_DOUBLE_TAP_LOCK_ENABLED);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_interaction_other_gestures_section), null,
                otherGestures),
                PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createOneHandedModeSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createWorkspaceLinkSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createWeltWindowLinkSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createWindowModeSideGestureSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createCarLinkSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createShareTargetsSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createResolverTargetsSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createMBackNavigationSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createImeToolbarSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createImeVerificationCodeSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createLauncherRecentsSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createPackageInstallerSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
    }
}
