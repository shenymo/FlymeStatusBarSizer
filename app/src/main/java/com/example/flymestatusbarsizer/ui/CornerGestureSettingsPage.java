package com.example.flymestatusbarsizer.ui;

import android.content.SharedPreferences;
import android.widget.LinearLayout;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

public final class CornerGestureSettingsPage {
    private CornerGestureSettingsPage() { }

    public static void bind(MainActivity activity, LinearLayout root) {
        root.removeAllViews();
        SharedPreferences prefs = activity.prefs();
        activity.notifySideGestureActionsChanged();
        LinearLayout editOptions = new LinearLayout(activity);
        editOptions.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(editOptions, I18n.get(R.string.core_corner_actions_zones_title), null,
                I18n.get(R.string.core_action_edit), activity::openCornerGestureZoneOverlay);
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_corner_gesture_section), null, editOptions, true),
                PageViewUtils.matchWrap());

        LinearLayout distanceOptions = new LinearLayout(activity);
        distanceOptions.setOrientation(LinearLayout.VERTICAL);
        boolean split = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_CORNER_GESTURE_SPLIT_ENABLED, false);
        activity.addSwitchRow(distanceOptions, I18n.get(R.string.core_corner_split_distance_title), null,
                SettingsStore.KEY_CORNER_GESTURE_SPLIT_ENABLED, false,
                (button, checked) -> bind(activity, root));
        if (split) {
            activity.addSwitchRow(distanceOptions, I18n.get(R.string.core_corner_far_action_title), null,
                    SettingsStore.KEY_CORNER_GESTURE_FAR_ENABLED, false,
                    (button, checked) -> bind(activity, root));
        }
        root.addView(activity.buildSectionCard(I18n.get(R.string.core_corner_distance_section), null,
                distanceOptions, true),
                activity.matchWrapWithTop(8));
    }
}
