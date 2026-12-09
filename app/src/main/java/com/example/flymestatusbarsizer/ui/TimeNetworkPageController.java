package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.widget.LinearLayout;

public final class TimeNetworkPageController {
    private TimeNetworkPageController() {
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        root.addView(activity.createConnectionRateSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(createWifiSharePasswordCard(activity), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createTimeExpressionSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createTimeInteractionSettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createTimeTypographySettingsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static LinearLayout createWifiSharePasswordCard(MainActivity activity) {
        LinearLayout card = activity.card(activity.surfaceSoftColor(), 20);
        activity.addSwitchRow(
                card,
                I18n.get(R.string.core_time_wifi_share_password_title),
                I18n.get(R.string.core_time_wifi_share_password_summary),
                SettingsStore.KEY_WIFI_SHARE_PASSWORD_ENABLED,
                SettingsStore.DEFAULT_WIFI_SHARE_PASSWORD_ENABLED);
        return card;
    }
}
