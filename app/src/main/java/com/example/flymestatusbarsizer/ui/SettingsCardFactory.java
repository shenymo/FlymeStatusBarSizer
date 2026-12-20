package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.share.ShareTargetsEditor;
import com.example.flymestatusbarsizer.feature.assistant.AssistantBackgroundSettings;
import com.example.flymestatusbarsizer.feature.battery.CircleBatteryAnimationEditor;
import com.example.flymestatusbarsizer.feature.battery.CircleBatteryAppearanceEditor;
import com.example.flymestatusbarsizer.feature.launcher.LauncherStackScaleCurveView;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipBundleStore;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipIconLibrary;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipIconLibraryEditor;
import com.example.flymestatusbarsizer.feature.notification.anip.AnipIconMode;
import com.example.flymestatusbarsizer.feature.onehanded.ImeWeltWindowProtocol;
import com.example.flymestatusbarsizer.feature.onehanded.OneStepWorkspaceProtocol;
import com.example.flymestatusbarsizer.feature.signal.SignalAppearancePreviewView;
import com.example.flymestatusbarsizer.feature.signal.SignalIconLibrary;
import com.example.flymestatusbarsizer.feature.wifi.WifiAppearancePreviewView;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconLibrary;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import android.widget.TextView;

public final class SettingsCardFactory {
    private final MainActivity activity;
    private LinearLayout batteryIconOptions;
    private LinearLayout batterySizingOptions;

    public SettingsCardFactory(MainActivity activity) {
        this.activity = activity;
    }

    public View createIconSizingCard() {
        return buildStatusBarIconScaleCard();
    }

    public View createBatterySettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout circleBatteryOptions = new LinearLayout(activity);
        circleBatteryOptions.setOrientation(LinearLayout.VERTICAL);
        circleBatteryOptions.setVisibility(SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_ENABLED,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED)
                ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(content, I18n.get(R.string.card_battery_circle_title),
                I18n.get(R.string.card_battery_circle_desc),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_ENABLED,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED,
                (buttonView, isChecked) -> {
                    circleBatteryOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                    updateBatteryOptionsVisibility();
                });
        activity.addSwitchRow(circleBatteryOptions, I18n.get(R.string.card_battery_circle_hide_icon_title),
                I18n.get(R.string.card_battery_circle_hide_icon_desc),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED,
                (buttonView, isChecked) -> updateBatteryOptionsVisibility());
        activity.addDivider(circleBatteryOptions);
        LinearLayout circleAppearance = new LinearLayout(activity);
        circleAppearance.setOrientation(LinearLayout.VERTICAL);
        activity.addSliderRow(circleAppearance, I18n.get(R.string.card_battery_circle_size_title),
                I18n.get(R.string.card_battery_circle_size_desc),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_RADIUS_PERCENT,
                80, 200, "%");
        activity.addSliderRow(circleAppearance, I18n.get(R.string.card_battery_circle_stroke_title),
                I18n.get(R.string.card_battery_circle_stroke_desc),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_STROKE_PERCENT,
                50, 300, "%");
        new CircleBatteryAppearanceEditor(activity).addTo(circleAppearance);
        circleBatteryOptions.addView(activity.buildSectionCard(I18n.get(R.string.card_battery_circle_appearance_title),
                I18n.get(R.string.card_battery_circle_appearance_desc), circleAppearance),
                PageViewUtils.matchWrap());
        LinearLayout dynamics = new LinearLayout(activity);
        dynamics.setOrientation(LinearLayout.VERTICAL);
        new CircleBatteryAnimationEditor(activity).addTo(dynamics);
        circleBatteryOptions.addView(activity.buildSectionCard(I18n.get(R.string.card_battery_circle_anim_title),
                I18n.get(R.string.card_battery_circle_anim_desc), dynamics),
                PageViewUtils.matchWrap());
        LinearLayout.LayoutParams circleBatteryOptionsLp = activity.matchWrapWithTop(10);
        circleBatteryOptionsLp.leftMargin = activity.dp(12);
        content.addView(circleBatteryOptions, circleBatteryOptionsLp);
        batteryIconOptions = new LinearLayout(activity);
        batteryIconOptions.setOrientation(LinearLayout.VERTICAL);
        activity.addDivider(batteryIconOptions);
        activity.addSwitchRow(batteryIconOptions, I18n.get(R.string.card_battery_code_draw_title),
                I18n.get(R.string.card_battery_code_draw_desc),
                SettingsStore.KEY_BATTERY_CODE_DRAW_ENABLED,
                SettingsStore.DEFAULT_BATTERY_CODE_DRAW_ENABLED);
        activity.addDivider(batteryIconOptions);
        BatteryIconLibraryEditor.addSettingsRow(activity, batteryIconOptions);
        activity.addDivider(batteryIconOptions);
        LinearLayout hollowSection = new LinearLayout(activity);
        hollowSection.setOrientation(LinearLayout.VERTICAL);
        hollowSection.setVisibility(SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_BATTERY_LEVEL_TEXT_ENABLED,
                SettingsStore.DEFAULT_BATTERY_LEVEL_TEXT_ENABLED) ? View.VISIBLE : View.GONE);
        LinearLayout hollowOptions = buildBatteryHollowOptions();
        hollowOptions.setVisibility(SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_BATTERY_HOLLOW_ENABLED,
                SettingsStore.DEFAULT_BATTERY_HOLLOW_ENABLED) ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(batteryIconOptions, I18n.get(R.string.card_battery_level_text_title),
                I18n.get(R.string.card_battery_level_text_desc),
                SettingsStore.KEY_BATTERY_LEVEL_TEXT_ENABLED,
                SettingsStore.DEFAULT_BATTERY_LEVEL_TEXT_ENABLED,
                (buttonView, isChecked) -> hollowSection.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        activity.addSwitchRow(hollowSection, I18n.get(R.string.card_battery_hollow_title),
                I18n.get(R.string.card_battery_hollow_desc),
                SettingsStore.KEY_BATTERY_HOLLOW_ENABLED,
                SettingsStore.DEFAULT_BATTERY_HOLLOW_ENABLED,
                (buttonView, isChecked) -> hollowOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        LinearLayout.LayoutParams hollowOptionsLp = activity.matchWrapWithTop(10);
        hollowOptionsLp.leftMargin = activity.dp(12);
        hollowSection.addView(hollowOptions, hollowOptionsLp);
        LinearLayout.LayoutParams hollowSectionLp = activity.matchWrapWithTop(10);
        hollowSectionLp.leftMargin = activity.dp(12);
        batteryIconOptions.addView(hollowSection, hollowSectionLp);
        content.addView(batteryIconOptions, PageViewUtils.matchWrap());
        activity.addDivider(content);
        LinearLayout chargingPowerOptions = new LinearLayout(activity);
        chargingPowerOptions.setOrientation(LinearLayout.VERTICAL);
        MaterialSwitch chargingPowerSwitch = activity.addSwitchRow(content, I18n.get(R.string.card_battery_power_title), null,
                SettingsStore.KEY_BATTERY_CHARGING_POWER_ENABLED,
                SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_ENABLED,
                (buttonView, isChecked) -> chargingPowerOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        chargingPowerOptions.setVisibility(
                chargingPowerSwitch.isChecked() ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(chargingPowerOptions, I18n.get(R.string.card_battery_power_always_title), null,
                SettingsStore.KEY_BATTERY_POWER_ALWAYS_ENABLED,
                SettingsStore.DEFAULT_BATTERY_POWER_ALWAYS_ENABLED);
        activity.addSliderRow(chargingPowerOptions, I18n.get(R.string.card_battery_power_font_weight_title), null,
                SettingsStore.KEY_BATTERY_CHARGING_POWER_FONT_WEIGHT,
                SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_FONT_WEIGHT,
                100, 900, "");
        activity.addSliderRow(chargingPowerOptions, I18n.get(R.string.card_battery_power_text_size_title), null,
                SettingsStore.KEY_BATTERY_CHARGING_POWER_TEXT_SIZE_SP,
                SettingsStore.DEFAULT_BATTERY_CHARGING_POWER_TEXT_SIZE_SP,
                7, 14, "sp");
        LinearLayout.LayoutParams chargingPowerOptionsLp = activity.matchWrapWithTop(10);
        chargingPowerOptionsLp.leftMargin = activity.dp(12);
        content.addView(chargingPowerOptions, chargingPowerOptionsLp);
        updateBatteryOptionsVisibility();
        return activity.buildSectionCard(
                I18n.get(R.string.card_battery_section_title),
                I18n.get(R.string.card_battery_section_desc),
                content);
    }

    private void updateBatteryOptionsVisibility() {
        boolean hideIcon = SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_ENABLED,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_ENABLED)
                && SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_HIDE_ICON_ENABLED);
        int visibility = hideIcon ? View.GONE : View.VISIBLE;
        if (batteryIconOptions != null) {
            batteryIconOptions.setVisibility(visibility);
        }
        if (batterySizingOptions != null) {
            batterySizingOptions.setVisibility(visibility);
        }
    }

    public View createNotificationSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout appIconOptions = buildNotificationAppIconOptions();
        appIconOptions.setVisibility(SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_NOTIFICATION_APP_ICON_ENABLED,
                SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_ENABLED) ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(content, I18n.get(R.string.card_notif_app_icon_title),
                I18n.get(R.string.card_notif_app_icon_desc),
                SettingsStore.KEY_NOTIFICATION_APP_ICON_ENABLED,
                SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_ENABLED,
                (buttonView, isChecked) -> appIconOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        LinearLayout.LayoutParams optionsLp = activity.matchWrapWithTop(10);
        optionsLp.leftMargin = activity.dp(12);
        content.addView(appIconOptions, optionsLp);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_notif_rules_enable_title), null,
                SettingsStore.KEY_NOTIFICATION_RULES_ENABLED,
                SettingsStore.DEFAULT_NOTIFICATION_RULES_ENABLED,
                (buttonView, isChecked) -> activity.showToast(I18n.get(R.string.card_notif_rules_reboot_toast)));
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_notif_rules_title),
                I18n.get(R.string.card_notif_rules_desc),
                I18n.get(R.string.card_action_manage), () -> NotificationRulesEditor.showRulesPage(activity));
        return activity.buildSectionCard(
                I18n.get(R.string.card_notif_section_title),
                I18n.get(R.string.card_notif_section_desc),
                content);
    }

    public View createSignalSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout signalOptions = new LinearLayout(activity);
        signalOptions.setOrientation(LinearLayout.VERTICAL);
        boolean signalEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_SIGNAL_CODE_DRAW_ENABLED,
                SettingsStore.DEFAULT_SIGNAL_CODE_DRAW_ENABLED);
        signalOptions.setVisibility(signalEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(content, I18n.get(R.string.card_signal_code_draw_title),
                I18n.get(R.string.card_signal_code_draw_desc),
                SettingsStore.KEY_SIGNAL_CODE_DRAW_ENABLED,
                SettingsStore.DEFAULT_SIGNAL_CODE_DRAW_ENABLED,
                (buttonView, isChecked) -> signalOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        activity.addDivider(signalOptions);
        LinearLayout signalAppearance = new LinearLayout(activity);
        signalAppearance.setOrientation(LinearLayout.VERTICAL);
        signalAppearance.addView(new SignalAppearancePreviewView(activity, activity.prefs(),
                activity.textColor()), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(112)));
        activity.addDefaultableSliderRow(signalAppearance, I18n.get(R.string.card_signal_bar1_height_title),
                I18n.get(R.string.card_signal_bar_height_desc),
                SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT, 0, 100, "%");
        activity.addDefaultableSliderRow(signalAppearance, I18n.get(R.string.card_signal_bar2_height_title),
                I18n.get(R.string.card_signal_bar_height_desc),
                SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT, 0, 100, "%");
        activity.addDefaultableSliderRow(signalAppearance, I18n.get(R.string.card_signal_bar3_height_title),
                I18n.get(R.string.card_signal_bar_height_desc),
                SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT, 0, 100, "%");
        activity.addDefaultableSliderRow(signalAppearance, I18n.get(R.string.card_signal_bar_corner_title),
                I18n.get(R.string.card_signal_bar_corner_desc),
                SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT, 0, 100, "%");
        activity.addDefaultableSliderRow(signalAppearance, I18n.get(R.string.card_signal_dot_corner_title),
                I18n.get(R.string.card_signal_dot_corner_desc),
                SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT, 0, 100, "%");
        View signalAppearanceCard = activity.buildSectionCard(I18n.get(R.string.card_signal_appearance_title),
                I18n.get(R.string.card_signal_appearance_desc),
                signalAppearance);
        Runnable syncClassicAppearanceVisibility = () -> signalAppearanceCard.setVisibility(
                SignalIconLibrary.load(activity.prefs()).selectedEntry().isClassic()
                        ? View.VISIBLE : View.GONE);
        SignalIconLibraryEditor.addSettingsRow(activity, signalOptions, syncClassicAppearanceVisibility);
        syncClassicAppearanceVisibility.run();
        signalOptions.addView(signalAppearanceCard, PageViewUtils.matchWrapWithTop(activity, 8));
        content.addView(signalOptions, PageViewUtils.matchWrap());
        activity.addDivider(content);
        LinearLayout badgeTextOptions = new LinearLayout(activity);
        badgeTextOptions.setOrientation(LinearLayout.VERTICAL);
        boolean badgeEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_ENABLED,
                SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_ENABLED);
        badgeTextOptions.setVisibility(badgeEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(content, I18n.get(R.string.card_signal_badge_enabled_title),
                I18n.get(R.string.card_signal_badge_enabled_desc),
                SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_ENABLED,
                SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_ENABLED,
                (buttonView, isChecked) -> badgeTextOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        activity.addDivider(badgeTextOptions);
        activity.addTextSettingRow(badgeTextOptions, I18n.get(R.string.card_signal_badge_5g_title),
                I18n.get(R.string.card_signal_badge_5g_desc),
                SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT,
                SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5G_TEXT,
                I18n.get(R.string.card_common_not_shown),
                I18n.get(R.string.card_signal_badge_5g_hint),
                true);
        activity.addDivider(badgeTextOptions);
        activity.addTextSettingRow(badgeTextOptions, I18n.get(R.string.card_signal_badge_5ga_title),
                I18n.get(R.string.card_signal_badge_5ga_desc),
                SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT,
                SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_5GA_TEXT,
                I18n.get(R.string.card_common_not_shown),
                I18n.get(R.string.card_signal_badge_5ga_hint),
                true);
        activity.addDivider(badgeTextOptions);
        activity.addTextSettingRow(badgeTextOptions, I18n.get(R.string.card_signal_badge_other_title),
                I18n.get(R.string.card_signal_badge_other_desc),
                SettingsStore.KEY_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT,
                SettingsStore.DEFAULT_SIGNAL_MOBILE_TYPE_BADGE_NON_5G_TEXT,
                I18n.get(R.string.card_common_not_shown),
                I18n.get(R.string.card_signal_badge_other_hint),
                true);
        LinearLayout.LayoutParams badgeTextOptionsLp = PageViewUtils.matchWrap();
        badgeTextOptionsLp.leftMargin = activity.dp(12);
        content.addView(badgeTextOptions, badgeTextOptionsLp);
        return activity.buildSectionCard(
                I18n.get(R.string.card_signal_section_title),
                I18n.get(R.string.card_signal_section_desc),
                content);
    }

    public View createWifiSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout wifiOptions = new LinearLayout(activity);
        wifiOptions.setOrientation(LinearLayout.VERTICAL);
        boolean wifiEnabled = SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_WIFI_CODE_DRAW_ENABLED,
                SettingsStore.DEFAULT_WIFI_CODE_DRAW_ENABLED);
        wifiOptions.setVisibility(wifiEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(content, I18n.get(R.string.card_wifi_code_draw_title),
                I18n.get(R.string.card_wifi_code_draw_desc),
                SettingsStore.KEY_WIFI_CODE_DRAW_ENABLED,
                SettingsStore.DEFAULT_WIFI_CODE_DRAW_ENABLED,
                (buttonView, isChecked) -> wifiOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        activity.addDivider(wifiOptions);
        LinearLayout wifiAppearance = new LinearLayout(activity);
        wifiAppearance.setOrientation(LinearLayout.VERTICAL);
        wifiAppearance.addView(new WifiAppearancePreviewView(activity, activity.prefs(),
                activity.textColor()), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(112)));
        activity.addDefaultableSliderRow(wifiAppearance, I18n.get(R.string.card_wifi_band_corner_title),
                I18n.get(R.string.card_wifi_band_corner_desc),
                SettingsStore.KEY_WIFI_BAND_CORNER_PERCENT,
                SettingsStore.DEFAULT_WIFI_BAND_CORNER_PERCENT, 0, 45, "%");
        activity.addDefaultableSliderRow(wifiAppearance, I18n.get(R.string.card_wifi_tip_corner_title),
                I18n.get(R.string.card_wifi_tip_corner_desc),
                SettingsStore.KEY_WIFI_TIP_CORNER_PERCENT,
                SettingsStore.DEFAULT_WIFI_TIP_CORNER_PERCENT, 0, 30, "%");
        activity.addDefaultableSliderRow(wifiAppearance, I18n.get(R.string.card_wifi_band_gap_title),
                I18n.get(R.string.card_wifi_band_gap_desc),
                SettingsStore.KEY_WIFI_BAND_GAP_PERCENT,
                SettingsStore.DEFAULT_WIFI_BAND_GAP_PERCENT, 40, 120, "%");
        View wifiAppearanceCard = activity.buildSectionCard(I18n.get(R.string.card_wifi_appearance_title),
                I18n.get(R.string.card_wifi_appearance_desc),
                wifiAppearance);
        Runnable syncWifiClassicAppearanceVisibility = () -> wifiAppearanceCard.setVisibility(
                WifiIconLibrary.load(activity.prefs()).selectedEntry().isClassic()
                        ? View.VISIBLE : View.GONE);
        WifiIconLibraryEditor.addSettingsRow(activity, wifiOptions, syncWifiClassicAppearanceVisibility);
        syncWifiClassicAppearanceVisibility.run();
        wifiOptions.addView(wifiAppearanceCard, PageViewUtils.matchWrapWithTop(activity, 8));
        content.addView(wifiOptions, PageViewUtils.matchWrap());
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_signal_wifi_swap_title),
                I18n.get(R.string.card_signal_wifi_swap_desc),
                SettingsStore.KEY_SIGNAL_WIFI_SWAP_ENABLED,
                SettingsStore.DEFAULT_SIGNAL_WIFI_SWAP_ENABLED);
        return activity.buildSectionCard(
                I18n.get(R.string.card_wifi_section_title),
                I18n.get(R.string.card_wifi_section_desc),
                content);
    }

    public View createConnectionRateSettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_rate_section_title),
                I18n.get(R.string.card_rate_section_desc),
                buildConnectionRateThresholdPage());
    }

    public View createTimeExpressionSettingsCard() {
        LinearLayout content = activity.clockExpressionEditor().buildPage();
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_time_cc_seconds_title), null,
                SettingsStore.KEY_CONTROL_CENTER_CLOCK_SECONDS_ENABLED,
                SettingsStore.DEFAULT_CONTROL_CENTER_CLOCK_SECONDS_ENABLED);
        return activity.buildSectionCard(
                I18n.get(R.string.card_time_format_title),
                I18n.get(R.string.card_time_format_desc),
                content);
    }

    public View createTimeInteractionSettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_time_interaction_title),
                I18n.get(R.string.card_time_interaction_desc),
                buildTimeInteractionPage());
    }

    public View createTimeTypographySettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_time_typography_title),
                I18n.get(R.string.card_time_typography_desc),
                buildTimeTypographyPage());
    }

    public View createMBackActionSettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_mback_action_card_title),
                I18n.get(R.string.card_mback_action_card_desc),
                buildMBackActionPage(), false,
                SettingsStore.KEY_MBACK_LONG_TOUCH_URL_ENABLED,
                SettingsStore.DEFAULT_MBACK_LONG_TOUCH_URL_ENABLED);
    }

    public View createWindowModeSideGestureSettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_winmode_panel_title),
                I18n.get(R.string.card_winmode_panel_desc),
                buildWindowModeSideGesturePage(), false,
                SettingsStore.KEY_WINDOWMODE_CUSTOMIZATION_ENABLED,
                SettingsStore.readWindowModeCustomizationEnabled(activity.prefs()));
    }

    public View createSideGestureSettingsCard() {
        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0f);
        card.setStrokeWidth(0);
        card.setCardBackgroundColor(activity.surfaceSoftColor());
        card.setRadius(activity.dp(20));

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(activity.dp(64));
        row.setPadding(activity.dp(16), activity.dp(10), activity.dp(16), activity.dp(10));

        String titleText = I18n.get(R.string.card_side_gesture_card_title);
        String entryText = I18n.get(R.string.card_side_gesture_entry_title);

        LinearLayout entryArea = new LinearLayout(activity);
        entryArea.setOrientation(LinearLayout.HORIZONTAL);
        entryArea.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(activity);
        title.setText(titleText);
        title.setTextColor(activity.textColor());
        title.setTextSize(16);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textCol.addView(title, PageViewUtils.matchWrap());

        TextView subtitle = new TextView(activity);
        subtitle.setText(entryText);
        subtitle.setTextColor(activity.subtextColor());
        subtitle.setTextSize(12);
        textCol.addView(subtitle, activity.matchWrapWithTop(2));

        entryArea.addView(textCol, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView chevron = new ImageView(activity);
        chevron.setImageResource(R.drawable.ic_settings_chevron);
        chevron.setColorFilter(activity.subtextColor());
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                activity.dp(18), activity.dp(18));
        chevronLp.leftMargin = activity.dp(8);
        chevronLp.rightMargin = activity.dp(10);
        entryArea.addView(chevron, chevronLp);

        activity.setTapClickListener(entryArea,
                v -> activity.openPage(MainActivity.Page.SIDE_GESTURE_SETTINGS));
        row.addView(entryArea, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        View divider = new View(activity);
        divider.setBackgroundColor(activity.surfaceStrongColor());
        LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(
                activity.dp(1), activity.dp(24));
        dividerLp.rightMargin = activity.dp(12);
        row.addView(divider, dividerLp);

        boolean enabled = SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_ASSISTANT_GESTURE_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ENABLED);
        MaterialSwitch toggle = new MaterialSwitch(activity);
        activity.styleSwitch(toggle);
        toggle.setChecked(enabled);
        toggle.setContentDescription(titleText);
        entryArea.setEnabled(enabled);
        entryArea.setAlpha(enabled ? 1f : 0.45f);
        toggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                activity.performTapHaptic(buttonView);
            }
            activity.putBooleanSetting(SettingsStore.KEY_ASSISTANT_GESTURE_ENABLED, isChecked);
            entryArea.setEnabled(isChecked);
            entryArea.setAlpha(isChecked ? 1f : 0.45f);
        });
        row.addView(toggle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        card.addView(row, PageViewUtils.matchWrap());
        activity.addSearchItem(card, titleText, entryText);
        return card;
    }

    public View createSideBackArrowSettingsPage() {
        LinearLayout arrowOptions = new LinearLayout(activity);
        arrowOptions.setOrientation(LinearLayout.VERTICAL);
        activity.addProfileSectionHeader(arrowOptions, I18n.get(R.string.card_back_arrow_shape_header), null);
        activity.addSliderRow(arrowOptions, I18n.get(R.string.card_back_arrow_length_title), I18n.get(R.string.card_back_arrow_length_desc),
                SettingsStore.KEY_SIDE_BACK_ARROW_LENGTH_DP,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_LENGTH_DP, 3, 20, "dp");
        activity.addSliderRow(arrowOptions, I18n.get(R.string.card_back_arrow_stroke_title), I18n.get(R.string.card_back_arrow_stroke_desc),
                SettingsStore.KEY_SIDE_BACK_ARROW_STROKE_DP,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_STROKE_DP, 1, 8, "dp");
        activity.addSliderRow(arrowOptions, I18n.get(R.string.card_back_arrow_angle_title), I18n.get(R.string.card_back_arrow_angle_desc),
                SettingsStore.KEY_SIDE_BACK_ARROW_OPENING_ANGLE,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_OPENING_ANGLE, 40, 140, "°");
        activity.addSliderRow(arrowOptions, I18n.get(R.string.card_back_arrow_edge_offset_title), I18n.get(R.string.card_back_arrow_edge_offset_desc),
                SettingsStore.KEY_SIDE_BACK_ARROW_EDGE_OFFSET_DP,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_EDGE_OFFSET_DP, 0, 48, "dp");
        activity.addDivider(arrowOptions);
        activity.addProfileSectionHeader(arrowOptions, I18n.get(R.string.card_common_animation), null);
        activity.addSliderRow(arrowOptions, I18n.get(R.string.card_back_arrow_long_extra_title), I18n.get(R.string.card_back_arrow_long_extra_desc),
                SettingsStore.KEY_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_EXTRA_DISTANCE_DP, 0, 80, "dp");
        activity.addSliderRow(arrowOptions, I18n.get(R.string.card_back_arrow_anim_dur_title), I18n.get(R.string.card_back_arrow_anim_dur_desc),
                SettingsStore.KEY_SIDE_BACK_ARROW_ANIMATION_DURATION_MS,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_ANIMATION_DURATION_MS, 80, 500, "ms");
        activity.addDivider(arrowOptions);
        activity.addProfileSectionHeader(arrowOptions, I18n.get(R.string.card_common_color), null);
        ColorPreferenceEditor colorEditor = new ColorPreferenceEditor(activity);
        colorEditor.addColor(arrowOptions, I18n.get(R.string.card_back_arrow_short_color),
                SettingsStore.KEY_SIDE_BACK_ARROW_SHORT_COLOR,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_SHORT_COLOR);
        colorEditor.addColor(arrowOptions, I18n.get(R.string.card_back_arrow_long_color),
                SettingsStore.KEY_SIDE_BACK_ARROW_LONG_COLOR,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_COLOR);
        colorEditor.addColor(arrowOptions, I18n.get(R.string.card_back_arrow_short_outline),
                SettingsStore.KEY_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_SHORT_OUTLINE_COLOR);
        colorEditor.addColor(arrowOptions, I18n.get(R.string.card_back_arrow_long_outline),
                SettingsStore.KEY_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR,
                SettingsStore.DEFAULT_SIDE_BACK_ARROW_LONG_OUTLINE_COLOR);
        return activity.buildSectionCard(I18n.get(R.string.card_back_arrow_card_title), null, arrowOptions, true);
    }

    public View createSideGestureZoneAppearanceSettingsPage() {
        activity.beginAssistantGestureZoneDraft();
        LinearLayout options = new LinearLayout(activity);
        options.setOrientation(LinearLayout.VERTICAL);
        activity.addProfileSectionHeader(options, I18n.get(R.string.card_zone_range_header), null);
        activity.addSliderRow(options, I18n.get(R.string.card_zone_radius_title), I18n.get(R.string.card_zone_radius_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_RADIUS_DP,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_RADIUS_DP, 40, 240, "dp");
        activity.addSliderRow(options, I18n.get(R.string.card_zone_core_title), I18n.get(R.string.card_zone_core_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_CORE_PERCENT,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_CORE_PERCENT, 0, 95, "%");
        activity.addDivider(options);
        activity.addProfileSectionHeader(options, I18n.get(R.string.card_zone_opacity_header), null);
        activity.addSliderRow(options, I18n.get(R.string.card_zone_fill_opacity_title), I18n.get(R.string.card_zone_fill_opacity_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FILL_OPACITY_PERCENT, 0, 100, "%");
        activity.addSliderRow(options, I18n.get(R.string.card_zone_stroke_opacity_title), I18n.get(R.string.card_zone_stroke_opacity_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_OPACITY_PERCENT, 0, 100, "%");
        activity.addTenthDpSliderRow(options, I18n.get(R.string.card_zone_stroke_width_title), I18n.get(R.string.card_zone_stroke_width_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_STROKE_WIDTH_TENTH_DP, 0, 50);
        activity.addDivider(options);
        activity.addProfileSectionHeader(options, I18n.get(R.string.card_common_color), null);
        ColorPreferenceEditor colors = new ColorPreferenceEditor(activity);
        colors.addColor(options, I18n.get(R.string.card_zone_short_fill), SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_SHORT_COLOR,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_COLOR);
        colors.addColor(options, I18n.get(R.string.card_zone_short_stroke),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_SHORT_STROKE_COLOR);
        colors.addColor(options, I18n.get(R.string.card_zone_long_fill), SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_LONG_COLOR,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_COLOR);
        colors.addColor(options, I18n.get(R.string.card_zone_long_stroke),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_LONG_STROKE_COLOR);
        colors.addColor(options, I18n.get(R.string.card_zone_far_fill), SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FAR_COLOR,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_COLOR);
        colors.addColor(options, I18n.get(R.string.card_zone_far_stroke),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FAR_STROKE_COLOR);
        activity.addDivider(options);
        activity.addProfileSectionHeader(options, I18n.get(R.string.card_common_animation), null);
        activity.addSliderRow(options, I18n.get(R.string.card_zone_fade_in_title), I18n.get(R.string.card_zone_fade_in_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FADE_IN_MS,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_IN_MS, 0, 500, "ms");
        activity.addSliderRow(options, I18n.get(R.string.card_zone_fade_out_title), I18n.get(R.string.card_zone_fade_out_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_FADE_OUT_MS, 0, 500, "ms");
        activity.addActionButtonRow(options, I18n.get(R.string.card_zone_save_title),
                I18n.get(R.string.card_zone_save_desc),
                I18n.get(R.string.core_action_save), activity::saveAssistantGestureZoneAppearance);
        activity.addActionButtonRow(options, I18n.get(R.string.card_zone_reset_title),
                I18n.get(R.string.card_zone_reset_desc),
                I18n.get(R.string.card_action_reset_default), activity::resetAssistantGestureZoneAppearance);
        return activity.buildSectionCard(I18n.get(R.string.card_zone_appearance_title), I18n.get(R.string.card_zone_appearance_desc),
                options, true);
    }

    public View createSideGestureSettingsPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout assistantOptions = new LinearLayout(activity);
        assistantOptions.setOrientation(LinearLayout.VERTICAL);
        activity.addMultiChoiceRow(assistantOptions, I18n.get(R.string.card_assistant_scenes_title),
                I18n.get(R.string.card_assistant_scenes_desc),
                SettingsStore.KEY_ASSISTANT_GESTURE_SCENES, SettingsStore.DEFAULT_ASSISTANT_GESTURE_SCENES,
                new int[]{SettingsStore.ASSISTANT_GESTURE_SCENE_NORMAL,
                        SettingsStore.ASSISTANT_GESTURE_SCENE_NOTIFICATION,
                        SettingsStore.ASSISTANT_GESTURE_SCENE_CONTROL_CENTER},
                new String[]{I18n.get(R.string.card_assistant_scene_normal), I18n.get(R.string.card_assistant_scene_notification), I18n.get(R.string.card_assistant_scene_control_center)}, I18n.get(R.string.card_assistant_scenes_empty));
        activity.addDivider(assistantOptions);
        AssistantBackgroundSettings.addRows(activity, assistantOptions);
        View appearanceCard = activity.buildSectionCard(I18n.get(R.string.card_assistant_card_title),
                I18n.get(R.string.card_assistant_card_desc), assistantOptions, true);
        appearanceCard.setBackground(activity.roundRect(activity.surfaceSoftColor(), 8));
        View workspaceCard = activity.buildSectionCard(I18n.get(R.string.card_workspace_card_title),
                I18n.get(R.string.card_workspace_card_desc),
                buildTaskWorkbenchOptions(false), true);
        workspaceCard.setBackground(activity.roundRect(activity.surfaceSoftColor(), 8));

        Runnable updateActionVisibility = () -> {
            boolean fanMode = SettingsStore.readInt(activity.prefs(), SettingsStore.KEY_SIDE_GESTURE_MODE,
                    SettingsStore.SIDE_GESTURE_MODE_DIRECTION) == SettingsStore.SIDE_GESTURE_MODE_FAN;
            boolean splitEnabled = SettingsStore.readBoolean(activity.prefs(),
                    SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED);
            boolean farEnabled = splitEnabled && SettingsStore.readBoolean(activity.prefs(),
                    SettingsStore.KEY_ASSISTANT_GESTURE_FAR_ENABLED, false);
            boolean hasAssistant = false;
            boolean hasWorkspace = false;
            if (fanMode) {
                for (int[] band : SettingsStore.readSideGestureFanActions(activity.prefs())) {
                    for (int action : band) {
                        hasAssistant |= action == SettingsStore.SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT;
                        hasWorkspace |= action == SettingsStore.SIDE_GESTURE_ACTION_TASK_SCALE;
                    }
                }
            } else {
                int tierCount = farEnabled ? 3 : splitEnabled ? 2 : 1;
                int[][] actions = SettingsStore.readSideGestureActions(activity.prefs(), true);
                for (int tier = 0; tier < tierCount; tier++) {
                    for (int action : actions[tier]) {
                        hasAssistant |= action == SettingsStore.SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT;
                        hasWorkspace |= action == SettingsStore.SIDE_GESTURE_ACTION_TASK_SCALE;
                    }
                }
            }
            if (SettingsStore.readBoolean(activity.prefs(),
                    SettingsStore.KEY_WINDOWMODE_SIDE_GESTURE_ENABLED, false)) {
                boolean cornerSplit = SettingsStore.readBoolean(activity.prefs(),
                        SettingsStore.KEY_CORNER_GESTURE_SPLIT_ENABLED, false);
                boolean cornerFar = cornerSplit && SettingsStore.readBoolean(activity.prefs(),
                        SettingsStore.KEY_CORNER_GESTURE_FAR_ENABLED, false);
                int cornerTierCount = cornerFar ? 3 : cornerSplit ? 2 : 1;
                int[][] cornerActions = SettingsStore.readCornerGestureActions(activity.prefs(), true);
                for (int tier = 0; tier < cornerTierCount; tier++) {
                    for (int action : cornerActions[tier]) {
                        hasAssistant |= action == SettingsStore.SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT;
                        hasWorkspace |= action == SettingsStore.SIDE_GESTURE_ACTION_TASK_SCALE;
                    }
                }
            }
            appearanceCard.setVisibility(hasAssistant ? View.VISIBLE : View.GONE);
            workspaceCard.setVisibility(hasWorkspace ? View.VISIBLE : View.GONE);
        };

        LinearLayout gestureOptions = new LinearLayout(activity);
        gestureOptions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout legacyOptions = new LinearLayout(activity);
        legacyOptions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout fanOptions = new LinearLayout(activity);
        fanOptions.setOrientation(LinearLayout.VERTICAL);
        boolean fanMode = SettingsStore.readInt(activity.prefs(), SettingsStore.KEY_SIDE_GESTURE_MODE,
                SettingsStore.SIDE_GESTURE_MODE_DIRECTION) == SettingsStore.SIDE_GESTURE_MODE_FAN;
        fanOptions.setVisibility(fanMode ? View.VISIBLE : View.GONE);
        legacyOptions.setVisibility(fanMode ? View.GONE : View.VISIBLE);
        activity.addChoiceRow(gestureOptions, I18n.get(R.string.card_side_gesture_mode_title), null,
                SettingsStore.KEY_SIDE_GESTURE_MODE, SettingsStore.SIDE_GESTURE_MODE_DIRECTION,
                new int[]{SettingsStore.SIDE_GESTURE_MODE_DIRECTION, SettingsStore.SIDE_GESTURE_MODE_FAN},
                new String[]{I18n.get(R.string.card_side_gesture_mode_direction), I18n.get(R.string.card_side_gesture_mode_fan)}, selected -> {
                    boolean useFan = selected == SettingsStore.SIDE_GESTURE_MODE_FAN;
                    legacyOptions.setVisibility(useFan ? View.GONE : View.VISIBLE);
                    fanOptions.setVisibility(useFan ? View.VISIBLE : View.GONE);
                    updateActionVisibility.run();
                });
        activity.addActionButtonRow(legacyOptions, I18n.get(R.string.card_common_trigger_zone_and_actions), null,
                I18n.get(R.string.core_action_edit), activity::openSideGestureZoneOverlay);
        activity.addDivider(gestureOptions);
        boolean splitEnabled = SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED);
        LinearLayout triggerOptions = new LinearLayout(activity);
        triggerOptions.setOrientation(LinearLayout.VERTICAL);
        triggerOptions.setVisibility(splitEnabled ? View.GONE : View.VISIBLE);
        activity.addChoiceRow(triggerOptions, I18n.get(R.string.card_side_gesture_trigger_mode_title), null,
                SettingsStore.KEY_ASSISTANT_GESTURE_TRIGGER_MODE,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_TRIGGER_MODE,
                new int[]{SettingsStore.ASSISTANT_GESTURE_TRIGGER_AT_DISTANCE,
                        SettingsStore.ASSISTANT_GESTURE_TRIGGER_ON_RELEASE},
                new String[]{I18n.get(R.string.card_side_gesture_trigger_at_dist), I18n.get(R.string.card_side_gesture_trigger_on_release)});
        LinearLayout farOptions = new LinearLayout(activity);
        farOptions.setOrientation(LinearLayout.VERTICAL);
        farOptions.setVisibility(splitEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(farOptions, I18n.get(R.string.card_side_gesture_far_title), null,
                SettingsStore.KEY_ASSISTANT_GESTURE_FAR_ENABLED, false,
                (buttonView, isChecked) -> updateActionVisibility.run());
        activity.addSwitchRow(legacyOptions, I18n.get(R.string.card_side_gesture_split_title), null,
                SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                (buttonView, isChecked) -> {
                    triggerOptions.setVisibility(isChecked ? View.GONE : View.VISIBLE);
                    farOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                    updateActionVisibility.run();
                });
        legacyOptions.addView(farOptions, PageViewUtils.matchWrap());
        legacyOptions.addView(triggerOptions, PageViewUtils.matchWrap());
        activity.addActionButtonRow(fanOptions, I18n.get(R.string.card_common_trigger_zone_and_actions), null,
                I18n.get(R.string.core_action_edit), activity::openSideGestureZoneOverlay);
        activity.addDivider(legacyOptions);
        gestureOptions.addView(legacyOptions, PageViewUtils.matchWrap());
        gestureOptions.addView(fanOptions, PageViewUtils.matchWrap());
        activity.addSwitchRow(gestureOptions, I18n.get(R.string.card_side_gesture_launcher_title), null,
                SettingsStore.KEY_LAUNCHER_SIDE_GESTURE_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_SIDE_GESTURE_ENABLED);
        page.addView(activity.buildSectionCard(I18n.get(R.string.card_side_gesture_section_title), null,
                gestureOptions, true), PageViewUtils.matchWrap());

        LinearLayout cornerOptions = new LinearLayout(activity);
        cornerOptions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout cornerEntry = new LinearLayout(activity);
        cornerEntry.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(cornerEntry, I18n.get(R.string.card_corner_gesture_entry_title),
                null, I18n.get(R.string.card_action_settings),
                () -> activity.openPage(MainActivity.Page.CORNER_GESTURE_SETTINGS));
        MaterialSwitch cornerSwitch = activity.addSwitchRow(cornerOptions, I18n.get(R.string.card_corner_gesture_custom_title), null,
                SettingsStore.KEY_WINDOWMODE_SIDE_GESTURE_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_SIDE_GESTURE_ENABLED,
                (buttonView, isChecked) -> {
                    activity.setEnabledRecursively(cornerEntry, isChecked);
                    cornerEntry.setAlpha(isChecked ? 1f : 0.45f);
                    updateActionVisibility.run();
                });
        cornerOptions.addView(cornerEntry, PageViewUtils.matchWrap());
        activity.setEnabledRecursively(cornerEntry, cornerSwitch.isChecked());
        cornerEntry.setAlpha(cornerSwitch.isChecked() ? 1f : 0.45f);
        page.addView(activity.buildSectionCard(I18n.get(R.string.card_corner_gesture_section_title), null, cornerOptions, true),
                activity.matchWrapWithTop(8));

        LinearLayout previewOptions = new LinearLayout(activity);
        previewOptions.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(previewOptions, I18n.get(R.string.card_swipe_preview_label_title), null,
                SettingsStore.KEY_ASSISTANT_GESTURE_PREVIEW_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_PREVIEW_ENABLED);
        activity.addSwitchRow(previewOptions, I18n.get(R.string.card_swipe_preview_icon_title), null,
                SettingsStore.KEY_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ICON_PREVIEW_ENABLED);
        activity.addSwitchRow(previewOptions, I18n.get(R.string.card_swipe_preview_zone_title), null,
                SettingsStore.KEY_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_ZONE_OVERLAY_ENABLED);
        activity.addActionButtonRow(previewOptions, I18n.get(R.string.card_zone_appearance_title), null, I18n.get(R.string.card_action_settings),
                () -> activity.openPage(MainActivity.Page.SIDE_GESTURE_ZONE_APPEARANCE_SETTINGS));
        page.addView(activity.buildSectionCard(I18n.get(R.string.card_swipe_preview_section_title), null, previewOptions, true),
                activity.matchWrapWithTop(8));

        LinearLayout animationOptions = new LinearLayout(activity);
        animationOptions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout arrowEntry = new LinearLayout(activity);
        arrowEntry.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(arrowEntry, I18n.get(R.string.card_back_arrow_card_title),
                null, I18n.get(R.string.card_action_settings),
                () -> activity.openPage(MainActivity.Page.SIDE_BACK_ARROW_SETTINGS));
        arrowEntry.setVisibility(SettingsStore.readInt(activity.prefs(),
                SettingsStore.KEY_SIDE_BACK_ANIMATION_STYLE,
                SettingsStore.DEFAULT_SIDE_BACK_ANIMATION_STYLE)
                == SettingsStore.SIDE_BACK_ANIMATION_FLOATING_ARROW ? View.VISIBLE : View.GONE);
        activity.addChoiceRow(animationOptions, I18n.get(R.string.card_back_anim_style_title), null,
                SettingsStore.KEY_SIDE_BACK_ANIMATION_STYLE,
                SettingsStore.DEFAULT_SIDE_BACK_ANIMATION_STYLE,
                new int[]{SettingsStore.SIDE_BACK_ANIMATION_RIBBON,
                        SettingsStore.SIDE_BACK_ANIMATION_FLOATING_ARROW},
                new String[]{I18n.get(R.string.card_back_anim_ribbon), I18n.get(R.string.card_back_anim_floating_arrow)},
                value -> arrowEntry.setVisibility(
                        value == SettingsStore.SIDE_BACK_ANIMATION_FLOATING_ARROW
                                ? View.VISIBLE : View.GONE));
        animationOptions.addView(arrowEntry, PageViewUtils.matchWrap());
        page.addView(activity.buildSectionCard(I18n.get(R.string.card_back_anim_section_title), null, animationOptions, true),
                activity.matchWrapWithTop(8));

        activity.setSideGestureActionsChangedListener(updateActionVisibility);
        updateActionVisibility.run();
        page.addView(appearanceCard, activity.matchWrapWithTop(8));
        page.addView(workspaceCard, activity.matchWrapWithTop(8));
        return page;
    }

    public View createOneHandedModeSettingsCard() {
        LinearLayout options = new LinearLayout(activity);
        options.setOrientation(LinearLayout.VERTICAL);
        activity.addChoiceRow(options, I18n.get(R.string.card_one_handed_action_title), I18n.get(R.string.card_one_handed_action_desc),
                SettingsStore.KEY_ONE_HANDED_MODE_ACTION, SettingsStore.DEFAULT_ONE_HANDED_MODE_ACTION,
                new int[]{SettingsStore.ONE_HANDED_MODE_ACTION_SYSTEM,
                        SettingsStore.ONE_HANDED_MODE_ACTION_TASK_SCALE},
                new String[]{I18n.get(R.string.card_one_handed_action_system), I18n.get(R.string.card_workspace_card_title)}, value ->
                        updateOneHandedWorkbenchVisibility(options, value));
        updateOneHandedWorkbenchVisibility(options,
                SettingsStore.normalizeOneHandedModeAction(SettingsStore.readInt(activity.prefs(),
                        SettingsStore.KEY_ONE_HANDED_MODE_ACTION,
                        SettingsStore.DEFAULT_ONE_HANDED_MODE_ACTION)));
        return activity.buildSectionCard(I18n.get(R.string.card_one_handed_card_title),
                I18n.get(R.string.card_one_handed_card_desc), options, false,
                SettingsStore.KEY_ONE_HANDED_MODE_ENABLED,
                SettingsStore.DEFAULT_ONE_HANDED_MODE_ENABLED);
    }

    public View createWorkspaceShortcutsSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(content, I18n.get(R.string.card_workspace_tile_title),
                I18n.get(R.string.card_workspace_tile_desc),
                SettingsStore.KEY_WORKSPACE_TILE_ENABLED,
                SettingsStore.DEFAULT_WORKSPACE_TILE_ENABLED);
        activity.addDivider(content);
        addDeepLinkGroup(content,
                I18n.get(R.string.card_workspace_link_title), null, OneStepWorkspaceProtocol.URI,
                SettingsStore.KEY_WORKSPACE_LINK_ENABLED,
                SettingsStore.DEFAULT_WORKSPACE_LINK_ENABLED);
        activity.addDivider(content);
        addDeepLinkGroup(content,
                I18n.get(R.string.card_welt_link_title), I18n.get(R.string.card_welt_link_desc),
                ImeWeltWindowProtocol.URI,
                SettingsStore.KEY_WELT_WINDOW_LINK_ENABLED,
                SettingsStore.DEFAULT_WELT_WINDOW_LINK_ENABLED);
        return activity.buildSectionCard(
                I18n.get(R.string.card_workspace_shortcuts_section_title),
                I18n.get(R.string.card_workspace_shortcuts_section_desc),
                content);
    }

    private void addDeepLinkGroup(LinearLayout parent, String title, String subtitle, String uri,
            String switchKey, boolean defaultValue) {
        LinearLayout actionWrap = new LinearLayout(activity);
        actionWrap.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(actionWrap, uri, null, I18n.get(R.string.card_deep_link_copy_btn), () -> {
            ClipboardManager clipboard = (ClipboardManager)
                    activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) {
                activity.showToast(I18n.get(R.string.card_clipboard_unavailable));
                return;
            }
            clipboard.setPrimaryClip(ClipData.newPlainText(title, uri));
            activity.showToast(I18n.get(R.string.card_deep_link_copied, title));
        });
        MaterialSwitch toggle = activity.addSwitchRow(parent, title, subtitle, switchKey, defaultValue,
                (buttonView, isChecked) -> {
                    activity.setEnabledRecursively(actionWrap, isChecked);
                    actionWrap.setAlpha(isChecked ? 1f : 0.45f);
                });
        activity.setEnabledRecursively(actionWrap, toggle.isChecked());
        actionWrap.setAlpha(toggle.isChecked() ? 1f : 0.45f);
        LinearLayout.LayoutParams lp = PageViewUtils.matchWrap();
        lp.leftMargin = activity.dp(12);
        parent.addView(actionWrap, lp);
    }

    private void updateOneHandedWorkbenchVisibility(LinearLayout options, int action) {
        View existing = options.findViewWithTag("one_handed_workbench_options");
        if (existing == null) {
            existing = buildTaskWorkbenchOptions(true);
            existing.setTag("one_handed_workbench_options");
            options.addView(existing, activity.matchWrapWithTop(8));
        }
        existing.setVisibility(action == SettingsStore.ONE_HANDED_MODE_ACTION_TASK_SCALE
                ? View.VISIBLE : View.GONE);
    }

    private LinearLayout buildTaskWorkbenchOptions(boolean oneHanded) {
        LinearLayout options = new LinearLayout(activity);
        options.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(options, I18n.get(R.string.card_workbench_layout_header), null);
        activity.addSliderRow(options, I18n.get(R.string.card_workbench_toolbar_height_title), null,
                oneHanded ? SettingsStore.KEY_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP
                        : SettingsStore.KEY_WORKSPACE_TOOLBAR_HEIGHT_DP,
                oneHanded ? SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_TOOLBAR_HEIGHT_DP
                        : SettingsStore.DEFAULT_WORKSPACE_TOOLBAR_HEIGHT_DP,
                SettingsStore.MIN_WORKSPACE_TOOLBAR_HEIGHT_DP,
                SettingsStore.MAX_WORKSPACE_TOOLBAR_HEIGHT_DP, "dp");
        activity.addSwitchRow(options, I18n.get(R.string.card_workbench_default_sidebar_title),
                I18n.get(R.string.card_workbench_default_sidebar_desc),
                oneHanded ? SettingsStore.KEY_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED
                        : SettingsStore.KEY_WORKSPACE_DEFAULT_SIDEBAR_ENABLED,
                oneHanded ? SettingsStore.DEFAULT_ONE_HANDED_WORKSPACE_DEFAULT_SIDEBAR_ENABLED
                        : SettingsStore.DEFAULT_WORKSPACE_DEFAULT_SIDEBAR_ENABLED);
        return options;
    }

    public View createShareResolverSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout shareManage = new LinearLayout(activity);
        shareManage.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(shareManage, I18n.get(R.string.card_share_manage_title),
                I18n.get(R.string.card_share_manage_desc),
                I18n.get(R.string.card_action_manage), () -> new ShareTargetsEditor(activity).show());
        MaterialSwitch shareToggle = activity.addSwitchRow(content,
                I18n.get(R.string.card_share_card_title),
                I18n.get(R.string.card_share_card_desc),
                SettingsStore.KEY_SHARE_TARGETS_ENABLED,
                SettingsStore.DEFAULT_SHARE_TARGETS_ENABLED,
                (buttonView, isChecked) -> {
                    activity.setEnabledRecursively(shareManage, isChecked);
                    shareManage.setAlpha(isChecked ? 1f : 0.45f);
                });
        activity.setEnabledRecursively(shareManage, shareToggle.isChecked());
        shareManage.setAlpha(shareToggle.isChecked() ? 1f : 0.45f);
        LinearLayout.LayoutParams shareLp = PageViewUtils.matchWrap();
        shareLp.leftMargin = activity.dp(12);
        content.addView(shareManage, shareLp);

        activity.addDivider(content);

        LinearLayout resolverManage = new LinearLayout(activity);
        resolverManage.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(resolverManage, I18n.get(R.string.card_resolver_manage_title),
                I18n.get(R.string.card_resolver_manage_desc),
                I18n.get(R.string.card_action_manage), () -> new ResolverTargetsEditor(activity).show());
        boolean resolverEnabled = ResolverTargetsUiApi.getProvider().isEnabled(activity);
        MaterialSwitch resolverToggle = activity.addSwitchRow(content,
                I18n.get(R.string.card_resolver_card_title),
                I18n.get(R.string.card_resolver_card_desc),
                resolverEnabled,
                (buttonView, isChecked) -> {
                    ResolverTargetsUiApi.getProvider().setEnabled(activity, isChecked);
                    activity.setEnabledRecursively(resolverManage, isChecked);
                    resolverManage.setAlpha(isChecked ? 1f : 0.45f);
                });
        activity.setEnabledRecursively(resolverManage, resolverToggle.isChecked());
        resolverManage.setAlpha(resolverToggle.isChecked() ? 1f : 0.45f);
        LinearLayout.LayoutParams resolverLp = PageViewUtils.matchWrap();
        resolverLp.leftMargin = activity.dp(12);
        content.addView(resolverManage, resolverLp);

        return activity.buildSectionCard(
                I18n.get(R.string.card_share_resolver_section_title),
                I18n.get(R.string.card_share_resolver_section_desc),
                content);
    }

    public View createCarLinkSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        TextView restartNote = new TextView(activity);
        restartNote.setText(I18n.get(R.string.card_carlink_restart_note));
        restartNote.setTextColor(activity.subtextColor());
        restartNote.setTextSize(12);
        LinearLayout.LayoutParams restartNoteLp = activity.matchWrapWithTop(4);
        restartNoteLp.leftMargin = activity.dp(16);
        restartNoteLp.rightMargin = activity.dp(16);
        content.addView(restartNote, restartNoteLp);
        activity.addSwitchRow(content, I18n.get(R.string.card_carlink_expand_apps_title),
                I18n.get(R.string.card_carlink_expand_apps_desc),
                SettingsStore.KEY_CARLINK_EXPAND_APPS_ENABLED,
                SettingsStore.DEFAULT_CARLINK_EXPAND_APPS_ENABLED);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_carlink_manage_apps_title),
                I18n.get(R.string.card_carlink_manage_apps_desc),
                I18n.get(R.string.core_action_open), activity::openCarLinkAppManagement);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_carlink_netease_title),
                I18n.get(R.string.card_carlink_netease_desc),
                SettingsStore.KEY_CARLINK_NETEASE_COLD_START_FIX_ENABLED,
                SettingsStore.DEFAULT_CARLINK_NETEASE_COLD_START_FIX_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_carlink_day_night_title),
                I18n.get(R.string.card_carlink_day_night_desc),
                SettingsStore.KEY_CARLINK_DAY_NIGHT_ISOLATION_ENABLED,
                SettingsStore.DEFAULT_CARLINK_DAY_NIGHT_ISOLATION_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_carlink_redraw_title),
                I18n.get(R.string.card_carlink_redraw_desc),
                SettingsStore.KEY_CARLINK_PERIODIC_REDRAW_DISABLED,
                SettingsStore.DEFAULT_CARLINK_PERIODIC_REDRAW_DISABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_carlink_touch_log_title),
                I18n.get(R.string.card_carlink_touch_log_desc),
                SettingsStore.KEY_CARLINK_TOUCH_LOG_FILTER_ENABLED,
                SettingsStore.DEFAULT_CARLINK_TOUCH_LOG_FILTER_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_carlink_listener_cleanup_title),
                I18n.get(R.string.card_carlink_listener_cleanup_desc),
                SettingsStore.KEY_CARLINK_TASK_LISTENER_CLEANUP_ENABLED,
                SettingsStore.DEFAULT_CARLINK_TASK_LISTENER_CLEANUP_ENABLED);
        return activity.buildSectionCard(
                "CarLink",
                I18n.get(R.string.card_carlink_card_desc),
                content);
    }

    public View createMBackNavigationSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(buildMBackImmersivePage(), activity.matchWrap());
        activity.addDivider(content);
        content.addView(buildMBackHeightPage(), activity.matchWrapWithTop(8));
        return activity.buildSectionCard(
                I18n.get(R.string.card_mback_nav_title),
                I18n.get(R.string.card_mback_nav_desc),
                content, false, SettingsStore.KEY_MBACK_NAVIGATION_ENABLED,
                SettingsStore.readMBackNavigationEnabled(activity.prefs()));
    }

    public View createImeToolbarSettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_ime_toolbar_title),
                I18n.get(R.string.card_ime_toolbar_desc),
                activity.imeToolbarEditor().buildSettingsContent(),
                false,
                SettingsStore.KEY_IME_TOOLBAR_ENABLED,
                SettingsStore.DEFAULT_IME_TOOLBAR_ENABLED);
    }

    public View createImeVerificationCodeSettingsCard() {
        return activity.buildSectionCard(
                I18n.get(R.string.card_ime_sms_code_title),
                null,
                activity.imeToolbarEditor().buildVerificationCodeSettingsContent());
    }

    public View createLauncherRecentsSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(content, I18n.get(R.string.card_recents_ios_stack_title),
                I18n.get(R.string.card_recents_ios_stack_desc),
                SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_recents_blur_title),
                I18n.get(R.string.card_recents_blur_desc),
                SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_BLUR_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_recents_shadow_title),
                I18n.get(R.string.card_recents_shadow_desc),
                SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_SHADOW_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_recents_clear_all_title),
                I18n.get(R.string.card_recents_clear_all_desc),
                SettingsStore.KEY_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_IOS_STACK_RECENTS_CLEAR_ALL_BUTTON_ENABLED);
        return activity.buildSectionCard(
                I18n.get(R.string.card_recents_card_title),
                I18n.get(R.string.card_recents_card_desc),
                content);
    }

    public View createPackageInstallerSettingsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout detailOptions = new LinearLayout(activity);
        detailOptions.setOrientation(LinearLayout.VERTICAL);
        MaterialSwitch masterSwitch = activity.addSwitchRow(content, I18n.get(R.string.card_installer_enable_title),
                I18n.get(R.string.card_installer_enable_desc),
                SettingsStore.KEY_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED,
                SettingsStore.DEFAULT_PACKAGE_INSTALLER_SAFETY_BYPASS_ENABLED,
                (buttonView, isChecked) -> {
                    activity.setEnabledRecursively(detailOptions, isChecked);
                    detailOptions.setAlpha(isChecked ? 1f : 0.45f);
                });
        LinearLayout.LayoutParams detailOptionsLp = PageViewUtils.matchWrap();
        detailOptionsLp.leftMargin = activity.dp(12);
        activity.addDivider(detailOptions);
        activity.addSwitchRow(detailOptions, I18n.get(R.string.card_installer_details_title),
                I18n.get(R.string.card_installer_details_desc),
                SettingsStore.KEY_PACKAGE_INSTALLER_DETAILS_ENABLED,
                SettingsStore.DEFAULT_PACKAGE_INSTALLER_DETAILS_ENABLED);
        activity.setEnabledRecursively(detailOptions, masterSwitch.isChecked());
        detailOptions.setAlpha(masterSwitch.isChecked() ? 1f : 0.45f);
        content.addView(detailOptions, detailOptionsLp);
        return activity.buildSectionCard(
                I18n.get(R.string.card_installer_card_title),
                I18n.get(R.string.card_installer_card_desc),
                content);
    }

    public View createSystemAppearanceSettingsCard() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout content = addSection(root, I18n.get(R.string.card_sys_corners_title), I18n.get(R.string.card_sys_corners_desc));
        LinearLayout notificationCornerOptions = new LinearLayout(activity);
        notificationCornerOptions.setOrientation(LinearLayout.VERTICAL);
        MaterialSwitch notificationCornerSwitch = activity.addSwitchRow(content, I18n.get(R.string.card_sys_notif_corner_title),
                I18n.get(R.string.card_sys_notif_corner_desc),
                SettingsStore.KEY_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED,
                SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_ENABLED,
                (buttonView, isChecked) -> notificationCornerOptions.setAlpha(
                        isChecked ? 1f : 0.45f));
        LinearLayout.LayoutParams cornerOptionsLp = PageViewUtils.matchWrap();
        cornerOptionsLp.leftMargin = activity.dp(12);
        activity.addSliderRow(notificationCornerOptions, I18n.get(R.string.card_common_corner_radius_size),
                I18n.get(R.string.card_sys_notif_corner_size_desc),
                SettingsStore.KEY_NOTIFICATION_CARD_CORNER_RADIUS_DP,
                SettingsStore.DEFAULT_NOTIFICATION_CARD_CORNER_RADIUS_DP,
                0, 40, "dp");
        notificationCornerOptions.setAlpha(notificationCornerSwitch.isChecked() ? 1f : 0.45f);
        content.addView(notificationCornerOptions, cornerOptionsLp);
        activity.addDivider(content);
        LinearLayout recentsCornerOptions = new LinearLayout(activity);
        recentsCornerOptions.setOrientation(LinearLayout.VERTICAL);
        MaterialSwitch recentsCornerSwitch = activity.addSwitchRow(content, I18n.get(R.string.card_sys_recents_corner_title),
                I18n.get(R.string.card_sys_recents_corner_desc),
                SettingsStore.KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_ENABLED,
                (buttonView, isChecked) -> recentsCornerOptions.setAlpha(
                        isChecked ? 1f : 0.45f));
        LinearLayout.LayoutParams recentsCornerOptionsLp = PageViewUtils.matchWrap();
        recentsCornerOptionsLp.leftMargin = activity.dp(12);
        activity.addSliderRow(recentsCornerOptions, I18n.get(R.string.card_common_corner_radius_size),
                I18n.get(R.string.card_sys_recents_corner_size_desc),
                SettingsStore.KEY_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP,
                SettingsStore.DEFAULT_LAUNCHER_RECENTS_CARD_CORNER_RADIUS_DP,
                0, 40, "dp");
        recentsCornerOptions.setAlpha(recentsCornerSwitch.isChecked() ? 1f : 0.45f);
        content.addView(recentsCornerOptions, recentsCornerOptionsLp);
        content = addSection(root, I18n.get(R.string.card_sys_notif_bg_title), I18n.get(R.string.card_sys_notif_bg_desc));
        LinearLayout blurOnlyOptions = new LinearLayout(activity);
        MaterialSwitch[] textColorSwitchHolder = new MaterialSwitch[1];
        MaterialSwitch blurOnlySwitch = activity.addSwitchRow(content, I18n.get(R.string.card_sys_notif_blur_only_title),
                I18n.get(R.string.card_sys_notif_blur_only_desc),
                SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_ONLY_ENABLED,
                (buttonView, isChecked) -> {
                    if (textColorSwitchHolder[0] != null) {
                        textColorSwitchHolder[0].setEnabled(isChecked);
                    }
                    blurOnlyOptions.setAlpha(isChecked ? 1f : 0.45f);
                });
        blurOnlyOptions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams blurOnlyOptionsLp = PageViewUtils.matchWrap();
        blurOnlyOptionsLp.leftMargin = activity.dp(12);
        activity.addChoiceRow(blurOnlyOptions, I18n.get(R.string.card_sys_notif_bg_mode_title),
                I18n.get(R.string.card_sys_notif_bg_mode_desc),
                SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_MODE,
                new int[]{
                        SettingsStore.NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_FOLLOW_SYSTEM,
                        SettingsStore.NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_LIGHT,
                        SettingsStore.NOTIFICATION_SYSTEM_BLUR_CARRIER_COLOR_DARK
                },
                new String[]{I18n.get(R.string.card_common_follow_system), I18n.get(R.string.card_sys_mode_light), I18n.get(R.string.card_sys_mode_dark)});
        activity.addTextSettingRow(blurOnlyOptions, I18n.get(R.string.card_sys_notif_bg_light_title),
                I18n.get(R.string.card_sys_notif_bg_light_desc),
                SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR,
                true,
                I18n.get(R.string.card_action_reset_default),
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_LIGHT_COLOR);
        activity.addTextSettingRow(blurOnlyOptions, I18n.get(R.string.card_sys_notif_bg_dark_title),
                I18n.get(R.string.card_sys_notif_bg_dark_desc),
                SettingsStore.KEY_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR,
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR,
                true,
                I18n.get(R.string.card_action_reset_default),
                SettingsStore.DEFAULT_NOTIFICATION_SYSTEM_BLUR_DARK_COLOR);
        MaterialSwitch textColorSwitch = activity.addSwitchRow(blurOnlyOptions, I18n.get(R.string.card_sys_notif_text_follow_title),
                I18n.get(R.string.card_sys_notif_text_follow_desc),
                SettingsStore.KEY_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED,
                SettingsStore.DEFAULT_NOTIFICATION_TEXT_FOLLOW_STATUS_BAR_ENABLED);
        textColorSwitchHolder[0] = textColorSwitch;
        textColorSwitch.setEnabled(blurOnlySwitch.isChecked());
        blurOnlyOptions.setAlpha(blurOnlySwitch.isChecked() ? 1f : 0.45f);
        content.addView(blurOnlyOptions, blurOnlyOptionsLp);
        content = addSection(root, I18n.get(R.string.card_sys_launcher_enhancements_title),
                I18n.get(R.string.card_sys_launcher_enhancements_desc));
        activity.addSwitchRow(content, I18n.get(R.string.card_sys_pager_swipe_title),
                I18n.get(R.string.card_sys_pager_swipe_desc),
                SettingsStore.KEY_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_PAGE_INDICATOR_SWIPE_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_sys_app_close_icon_enable_title),
                I18n.get(R.string.card_sys_app_close_icon_enable_desc),
                SettingsStore.KEY_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_APP_CLOSE_ANY_ICON_ENABLED);
        activity.addDivider(content);
        activity.addTextSettingRow(content, I18n.get(R.string.card_sys_folder_bg_title),
                I18n.get(R.string.card_sys_folder_bg_desc),
                SettingsStore.KEY_LAUNCHER_FOLDER_BG_COLOR,
                SettingsStore.DEFAULT_LAUNCHER_FOLDER_BG_COLOR,
                I18n.get(R.string.card_common_follow_system),
                "#73FFFFFF",
                true);
        content = addSection(root, I18n.get(R.string.card_sys_aicy_title), I18n.get(R.string.card_sys_aicy_desc));
        activity.addSwitchRow(content, I18n.get(R.string.card_sys_aicy_enable_title),
                I18n.get(R.string.card_sys_aicy_enable_desc),
                SettingsStore.KEY_LAUNCHER_AICY_ENTRY_ENABLED,
                SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_ENABLED);
        activity.addTextSettingRow(content, I18n.get(R.string.card_sys_aicy_text_title),
                I18n.get(R.string.card_sys_aicy_text_desc),
                SettingsStore.KEY_LAUNCHER_AICY_ENTRY_TEXT,
                SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TEXT,
                I18n.get(R.string.card_sys_aicy_text_empty),
                "Aicy",
                true);
        activity.addTextSettingRow(content, I18n.get(R.string.card_sys_aicy_target_title),
                I18n.get(R.string.card_sys_aicy_target_desc),
                SettingsStore.KEY_LAUNCHER_AICY_ENTRY_TARGET,
                SettingsStore.DEFAULT_LAUNCHER_AICY_ENTRY_TARGET,
                I18n.get(R.string.card_sys_aicy_target_empty),
                I18n.get(R.string.card_sys_aicy_target_hint),
                true);
        activity.addActionButtonRow(content, I18n.get(R.string.card_sys_aicy_test_title),
                I18n.get(R.string.card_sys_aicy_test_desc),
                I18n.get(R.string.card_action_test_now), activity::testLaunchLauncherAicyTarget);
        return root;
    }

    public View createAdvancedToolsCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(content, I18n.get(R.string.card_adv_position_title),
                I18n.get(R.string.card_adv_position_desc),
                I18n.get(R.string.core_action_open), activity::showPositionTuningPage);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_adv_circle_pos_title),
                I18n.get(R.string.card_adv_circle_pos_desc),
                I18n.get(R.string.core_action_open), activity::showCameraCirclePositionPage);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_adv_stack_params_title),
                I18n.get(R.string.card_adv_stack_params_desc),
                I18n.get(R.string.core_action_open), activity::showLauncherStackParamsPage);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_adv_telephony_title),
                I18n.get(R.string.card_adv_telephony_desc),
                I18n.get(R.string.core_action_open), activity::showTelephonyDebugPage);
        return activity.buildSectionCard(
                I18n.get(R.string.card_adv_section_title),
                I18n.get(R.string.card_adv_section_desc),
                content);
    }

    public View createConfigManagementCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addActionButtonRow(content, I18n.get(R.string.card_cfg_import_title),
                I18n.get(R.string.card_cfg_import_desc),
                I18n.get(R.string.card_action_import), activity::startImportConfig);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_cfg_export_title),
                I18n.get(R.string.card_cfg_export_desc),
                I18n.get(R.string.card_action_export), activity::startExportConfig);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_cfg_reset_title),
                I18n.get(R.string.card_cfg_reset_desc),
                I18n.get(R.string.card_action_reset_default), activity::confirmResetAllSettings);
        return activity.buildSectionCard(
                I18n.get(R.string.card_cfg_section_title),
                I18n.get(R.string.card_cfg_section_desc),
                content);
    }

    public View createPerformanceDebugCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(content, I18n.get(R.string.card_perf_workspace_log_title),
                I18n.get(R.string.card_perf_workspace_log_desc),
                SettingsStore.KEY_WORKSPACE_FLOW_LOGGING_ENABLED,
                SettingsStore.DEFAULT_WORKSPACE_FLOW_LOGGING_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_perf_wifi_log_title),
                I18n.get(R.string.card_perf_wifi_log_desc),
                SettingsStore.KEY_WIFI_PERF_LOGGING_ENABLED,
                SettingsStore.DEFAULT_WIFI_PERF_LOGGING_ENABLED);
        return activity.buildSectionCard(
                I18n.get(R.string.card_perf_section_title),
                I18n.get(R.string.card_perf_section_desc),
                content);
    }

    public View createLauncherStackParamsSettingsCard() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout content = addSection(root, I18n.get(R.string.card_stack_layout_title), I18n.get(R.string.card_stack_layout_desc));
        addStackParam(content, I18n.get(R.string.card_stack_right_visible_title), I18n.get(R.string.card_stack_right_visible_desc),
                SettingsStore.KEY_LAUNCHER_STACK_RIGHT_VISIBLE_PERCENT, 20, 120, "%");
        addStackParam(content, I18n.get(R.string.card_stack_left_move_title), I18n.get(R.string.card_stack_left_move_desc),
                SettingsStore.KEY_LAUNCHER_STACK_LEFT_MOVE_PERCENT, 0, 200, "%");
        addStackParam(content, I18n.get(R.string.card_stack_left_inset_title), I18n.get(R.string.card_stack_left_inset_desc),
                SettingsStore.KEY_LAUNCHER_STACK_LEFT_REST_INSET_PERCENT, -100, 60, "%");
        addStackParam(content, I18n.get(R.string.card_stack_min_scale_title), I18n.get(R.string.card_stack_min_scale_desc),
                SettingsStore.KEY_LAUNCHER_STACK_MIN_SCALE_PERCENT, 60, 110, "%");
        content = addSection(root, I18n.get(R.string.card_stack_curve_title), I18n.get(R.string.card_stack_curve_desc));
        content.addView(
                new LauncherStackScaleCurveView(activity),
                activity.matchWrapWithTop(8));
        addStackParam(content, I18n.get(R.string.card_stack_max_layers_title), I18n.get(R.string.card_stack_max_layers_desc),
                SettingsStore.KEY_LAUNCHER_STACK_MAX_LAYERS, 1, 10, "");

        content = addSection(root, I18n.get(R.string.card_stack_entry_title), I18n.get(R.string.card_stack_entry_desc));
        activity.addSwitchRow(content, I18n.get(R.string.card_stack_center_current_title),
                I18n.get(R.string.card_stack_center_current_desc),
                SettingsStore.KEY_LAUNCHER_STACK_CURRENT_APP_CENTERED,
                SettingsStore.DEFAULT_LAUNCHER_STACK_CURRENT_APP_CENTERED);
        activity.addDivider(content);
        addStackParam(content, I18n.get(R.string.card_stack_entry_lift_title), I18n.get(R.string.card_stack_entry_lift_desc),
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_LIFT_PERCENT, 0, 50, "%");
        addStackParam(content, I18n.get(R.string.card_stack_entry_spread_title), I18n.get(R.string.card_stack_entry_spread_desc),
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_INITIAL_SPREAD_PERCENT, 0, 250, "%");
        addStackParam(content, I18n.get(R.string.card_stack_release_spread_title), I18n.get(R.string.card_stack_release_spread_desc),
                SettingsStore.KEY_LAUNCHER_STACK_RELEASE_INITIAL_SPREAD_PERCENT, 0, 200, "%");
        addStackParam(content, I18n.get(R.string.card_stack_desktop_count_title), I18n.get(R.string.card_stack_desktop_count_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DESKTOP_ENTRY_VISIBLE_COUNT, 1, 10, "");
        addStackParam(content, I18n.get(R.string.card_stack_desktop_anchor_title), I18n.get(R.string.card_stack_desktop_anchor_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DESKTOP_ENTRY_ANCHOR_INDEX, 0, 9, "");
        addStackParam(content, I18n.get(R.string.card_stack_release_dur_title), I18n.get(R.string.card_stack_release_dur_desc),
                SettingsStore.KEY_LAUNCHER_STACK_GESTURE_RELEASE_DURATION_MS, 60, 1500, "ms");

        content = addSection(root, I18n.get(R.string.card_stack_range_title), I18n.get(R.string.card_stack_range_desc));
        addStackParam(content, I18n.get(R.string.card_stack_stable_radius_title), I18n.get(R.string.card_stack_stable_radius_desc),
                SettingsStore.KEY_LAUNCHER_STACK_STABLE_VISIBLE_RADIUS, 1, 8, "");
        addStackParam(content, I18n.get(R.string.card_stack_entry_radius_title), I18n.get(R.string.card_stack_entry_radius_desc),
                SettingsStore.KEY_LAUNCHER_STACK_ENTRY_LIGHT_RADIUS, 1, 6, "");
        addStackParam(content, I18n.get(R.string.card_stack_release_radius_title), I18n.get(R.string.card_stack_release_radius_desc),
                SettingsStore.KEY_LAUNCHER_STACK_GESTURE_RELEASE_CORE_RADIUS, 1, 8, "");
        addStackParam(content, I18n.get(R.string.card_stack_appflow_radius_title), I18n.get(R.string.card_stack_appflow_radius_desc),
                SettingsStore.KEY_LAUNCHER_STACK_APP_FLOW_LIGHT_RADIUS, 1, 8, "");
        addStackParam(content, I18n.get(R.string.card_stack_right_base_speed_title), I18n.get(R.string.card_stack_right_base_speed_desc),
                SettingsStore.KEY_LAUNCHER_STACK_RIGHT_BASE_SPEEDUP_PERCENT, 0, 120, "%");
        addStackParam(content, I18n.get(R.string.card_stack_right_deep_speed_title), I18n.get(R.string.card_stack_right_deep_speed_desc),
                SettingsStore.KEY_LAUNCHER_STACK_RIGHT_SPEEDUP_PERCENT, 0, 200, "%");

        content = addSection(root, I18n.get(R.string.card_stack_feel_title), I18n.get(R.string.card_stack_feel_desc));
        addStackParam(content, I18n.get(R.string.card_stack_drag_res_title), I18n.get(R.string.card_stack_drag_res_desc),
                SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_DRAG_RESISTANCE_PERCENT, -100, 95, "%");
        addStackParam(content, I18n.get(R.string.card_stack_page_thresh_title), I18n.get(R.string.card_stack_page_thresh_desc),
                SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_PAGE_THRESHOLD_PERCENT, 1, 80, "%");
        addStackParam(content, I18n.get(R.string.card_stack_fling_vel_title), I18n.get(R.string.card_stack_fling_vel_desc),
                SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_FLING_VELOCITY_DP, 50, 3000, "dp/s");
        addStackParam(content, I18n.get(R.string.card_stack_snap_dur_title), I18n.get(R.string.card_stack_snap_dur_desc),
                SettingsStore.KEY_LAUNCHER_STACK_HORIZONTAL_SNAP_DURATION_MS, 50, 2500, "ms");

        content = addSection(root, I18n.get(R.string.card_stack_exit_title), I18n.get(R.string.card_stack_exit_desc));
        addStackParam(content, I18n.get(R.string.card_stack_blank_scale_title), I18n.get(R.string.card_stack_blank_scale_desc),
                SettingsStore.KEY_LAUNCHER_STACK_BLANK_EXIT_SCALE_DELTA_PERCENT, 0, 50, "%");
        addStackParam(content, I18n.get(R.string.card_stack_blank_travel_title), I18n.get(R.string.card_stack_blank_travel_desc),
                SettingsStore.KEY_LAUNCHER_STACK_BLANK_EXIT_EXTRA_TRAVEL_PERCENT, 0, 150, "%");
        addStackParam(content, I18n.get(R.string.card_stack_launch_extra_title), I18n.get(R.string.card_stack_launch_extra_desc),
                SettingsStore.KEY_LAUNCHER_STACK_TASK_LAUNCH_EXTRA_WIDTH_PERCENT, 0, 200, "%");

        content = addSection(root, I18n.get(R.string.card_stack_dismiss_title), I18n.get(R.string.card_stack_dismiss_desc));
        addStackParam(content, I18n.get(R.string.card_stack_dismiss_ok_title), I18n.get(R.string.card_stack_dismiss_ok_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DISMISS_SUCCESS_ANIM_MS, 30, 1000, "ms");
        addStackParam(content, I18n.get(R.string.card_stack_dismiss_cancel_title), I18n.get(R.string.card_stack_dismiss_cancel_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DISMISS_CANCEL_ANIM_MS, 50, 1500, "ms");
        addStackParam(content, I18n.get(R.string.card_stack_dismiss_relayout_title), I18n.get(R.string.card_stack_dismiss_relayout_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DISMISS_RELAYOUT_ANIM_MS, 50, 1500, "ms");
        addStackParam(content, I18n.get(R.string.card_stack_dismiss_drag_relayout_title), I18n.get(R.string.card_stack_dismiss_drag_relayout_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DISMISS_DRAG_RELAYOUT_MAX_PERCENT, 0, 100, "%");
        addStackParam(content, I18n.get(R.string.card_stack_dismiss_dominance_title), I18n.get(R.string.card_stack_dismiss_dominance_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DISMISS_SECONDARY_DOMINANCE_PERCENT, 20, 400, "%");
        addStackParam(content, I18n.get(R.string.card_stack_dismiss_fling_title), I18n.get(R.string.card_stack_dismiss_fling_desc),
                SettingsStore.KEY_LAUNCHER_STACK_DISMISS_MIN_FLING_VELOCITY, 100, 6000, "");

        content = addSection(root, I18n.get(R.string.card_stack_menu_title), I18n.get(R.string.card_stack_menu_desc));
        addStackParam(content, I18n.get(R.string.card_stack_menu_dist_title), I18n.get(R.string.card_stack_menu_dist_desc),
                SettingsStore.KEY_LAUNCHER_STACK_MENU_PULL_THRESHOLD_DP, 10, 400, "dp");

        content = addSection(root, I18n.get(R.string.card_stack_visual_title), I18n.get(R.string.card_stack_visual_desc));
        addStackParam(content, I18n.get(R.string.card_stack_shadow_title), I18n.get(R.string.card_stack_shadow_desc),
                SettingsStore.KEY_LAUNCHER_STACK_SHADOW_ELEVATION_DP, 0, 16, "dp");
        addStackParam(content, I18n.get(R.string.card_stack_max_blur_title), I18n.get(R.string.card_stack_max_blur_desc),
                SettingsStore.KEY_LAUNCHER_STACK_CONTENT_MAX_BLUR_DP, 0, 80, "dp");
        addStackParam(content, I18n.get(R.string.card_stack_blur_alpha_title), I18n.get(R.string.card_stack_blur_alpha_desc),
                SettingsStore.KEY_LAUNCHER_STACK_CONTENT_BLUR_START_ALPHA_PERCENT, 0, 100, "%");
        addStackParam(content, I18n.get(R.string.card_stack_left_fade_title), I18n.get(R.string.card_stack_left_fade_desc),
                SettingsStore.KEY_LAUNCHER_STACK_LEFT_FADE_DISTANCE_PERCENT, 1, 150, "%");
        addStackParam(content, I18n.get(R.string.card_stack_title_fade_title), I18n.get(R.string.card_stack_title_fade_desc),
                SettingsStore.KEY_LAUNCHER_STACK_TITLE_FADE_DISTANCE_PERCENT, 100, 300, "%");
        addStackParam(content, I18n.get(R.string.card_stack_left_hide_title), I18n.get(R.string.card_stack_left_hide_desc),
                SettingsStore.KEY_LAUNCHER_STACK_LEFT_RELEASE_ALPHA_THRESHOLD_PERCENT, 0, 100, "%");

        content = addSection(root, I18n.get(R.string.card_stack_backup_title), "");
        activity.addActionButtonRow(content, I18n.get(R.string.card_stack_export_title),
                I18n.get(R.string.card_stack_export_desc),
                I18n.get(R.string.card_action_export), activity::exportLauncherStackParamsToClipboard);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_stack_import_title),
                I18n.get(R.string.card_stack_import_desc),
                I18n.get(R.string.card_action_import), activity::showImportLauncherStackParamsDialog);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_stack_reset_title),
                I18n.get(R.string.card_stack_reset_desc),
                I18n.get(R.string.card_action_restore), activity::resetLauncherStackParams);
        return root;
    }

    private LinearLayout addSection(LinearLayout root, String title, String subtitle) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(activity.buildSectionCard(title, subtitle, content),
                root.getChildCount() == 0 ? activity.matchWrap() : activity.matchWrapWithTop(8));
        return content;
    }

    private void addStackParam(LinearLayout content, String title, String subtitle,
            String key, int min, int max, String suffix) {
        activity.addDefaultableSliderRow(
                content,
                title,
                subtitle,
                key,
                SettingsStore.defaultInt(key),
                min,
                max,
                suffix);
    }

    public View createOneMindPerfControlCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addSwitchRow(content, I18n.get(R.string.card_onemind_disable_title),
                I18n.get(R.string.card_onemind_disable_desc),
                SettingsStore.KEY_ONEMIND_PERF_DISABLE_ENABLED,
                SettingsStore.DEFAULT_ONEMIND_PERF_DISABLE_ENABLED);
        activity.addDivider(content);
        activity.addSwitchRow(content, I18n.get(R.string.card_onemind_log_title),
                I18n.get(R.string.card_onemind_log_desc),
                SettingsStore.KEY_ONEMIND_LOGCAT_ENABLED,
                SettingsStore.DEFAULT_ONEMIND_LOGCAT_ENABLED);
        activity.addDivider(content);
        TextView status = new TextView(activity);
        status.setText(I18n.get(R.string.card_onemind_status_untested));
        status.setTextColor(activity.subtextColor());
        status.setTextSize(13);
        content.addView(status, activity.matchWrap());
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_onemind_detect_title),
                I18n.get(R.string.card_onemind_detect_desc),
                I18n.get(R.string.card_action_detect), () -> activity.detectOneMindHookPoints(status));
        return activity.buildSectionCard(
                I18n.get(R.string.card_onemind_section_title),
                I18n.get(R.string.card_onemind_section_desc),
                content);
    }

    public View createMzSafeOptimizationCard() {
        LinearLayout card = activity.buildFlatCard();
        activity.addSwitchRow(card, I18n.get(R.string.card_mzsafe_title),
                I18n.get(R.string.card_mzsafe_desc) + "\n" + I18n.get(R.string.card_mzsafe_section_desc),
                SettingsStore.KEY_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED,
                SettingsStore.DEFAULT_MZ_SAFE_BACKGROUND_OPTIMIZATION_ENABLED);
        return card;
    }

    public View createPositionTuningSettingsCard() {
        activity.positionTuningSliderBindings().clear();

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout content = addSection(root, I18n.get(R.string.card_pos_clock_section_title), I18n.get(R.string.card_pos_clock_section_desc));
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_pos_clock_right_title),
                I18n.get(R.string.card_pos_clock_right_desc),
                SettingsStore.KEY_CLOCK_RIGHT_PADDING_OFFSET_DP,
                SettingsStore.DEFAULT_CLOCK_RIGHT_PADDING_OFFSET_DP * 10);

        content = addSection(root, I18n.get(R.string.card_pos_battery_section_title), I18n.get(R.string.card_pos_battery_section_desc));
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_battery_section_title),
                I18n.get(R.string.card_pos_battery_icon_desc),
                SettingsStore.KEY_BATTERY_ICON_Y_OFFSET_DP,
                SettingsStore.DEFAULT_BATTERY_ICON_Y_OFFSET_DP * 10);
        activity.addDivider(content);
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_pos_bolt_title),
                I18n.get(R.string.card_pos_bolt_desc),
                SettingsStore.KEY_BATTERY_BOLT_Y_OFFSET_DP,
                SettingsStore.DEFAULT_BATTERY_BOLT_Y_OFFSET_DP * 10);

        content = addSection(root, I18n.get(R.string.card_pos_signal_section_title), I18n.get(R.string.card_pos_signal_section_desc));
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_pos_signal_single_title),
                I18n.get(R.string.card_pos_signal_single_desc),
                SettingsStore.KEY_SIGNAL_SINGLE_Y_OFFSET_DP,
                SettingsStore.DEFAULT_SIGNAL_SINGLE_Y_OFFSET_DP * 10);
        activity.addDivider(content);
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_pos_signal_badge_title),
                I18n.get(R.string.card_pos_signal_badge_desc),
                SettingsStore.KEY_SIGNAL_BADGE_Y_OFFSET_DP,
                SettingsStore.DEFAULT_SIGNAL_BADGE_Y_OFFSET_DP * 10);
        activity.addDivider(content);
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_pos_signal_dual_title),
                I18n.get(R.string.card_pos_signal_dual_desc),
                SettingsStore.KEY_SIGNAL_DUAL_Y_OFFSET_DP,
                SettingsStore.DEFAULT_SIGNAL_DUAL_Y_OFFSET_DP * 10);

        content = addSection(root, "Wi-Fi", I18n.get(R.string.card_pos_wifi_section_desc));
        activity.addPositionOffsetSliderRow(content, I18n.get(R.string.card_pos_wifi_icon_title),
                I18n.get(R.string.card_pos_wifi_icon_desc),
                SettingsStore.KEY_WIFI_Y_OFFSET_DP,
                SettingsStore.DEFAULT_WIFI_Y_OFFSET_DP * 10);

        content = addSection(root, I18n.get(R.string.card_pos_apply_section_title), "");
        activity.addActionButtonRow(content, I18n.get(R.string.card_pos_apply_title),
                I18n.get(R.string.card_pos_apply_desc),
                I18n.get(R.string.core_action_apply), activity::applyAllPositionOffsets);
        activity.addDivider(content);
        activity.addActionButtonRow(content, I18n.get(R.string.card_pos_reset_title),
                I18n.get(R.string.card_pos_reset_desc),
                I18n.get(R.string.card_action_zero), activity::resetAllPositionOffsets);
        return root;
    }

    public View createCameraCirclePositionCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        activity.addTenthDpSliderRow(content, I18n.get(R.string.card_circle_pos_x_title),
                I18n.get(R.string.card_circle_pos_x_desc),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_X_OFFSET_DP * 100,
                SettingsStore.CAMERA_CIRCLE_BATTERY_OFFSET_MIN_TENTH_DP,
                SettingsStore.CAMERA_CIRCLE_BATTERY_OFFSET_MAX_TENTH_DP);
        activity.addDivider(content);
        activity.addTenthDpSliderRow(content, I18n.get(R.string.card_circle_pos_y_title),
                I18n.get(R.string.card_circle_pos_y_desc),
                SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_Y_OFFSET_DP * 100,
                SettingsStore.CAMERA_CIRCLE_BATTERY_OFFSET_MIN_TENTH_DP,
                SettingsStore.CAMERA_CIRCLE_BATTERY_OFFSET_MAX_TENTH_DP);
        return activity.buildSectionCard(
                I18n.get(R.string.card_adv_circle_pos_title),
                I18n.get(R.string.card_circle_pos_card_desc),
                content);
    }

    public View createTelephonyDebugSettingsCard() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout content = addSection(root, I18n.get(R.string.card_tel_sim_section_title),
                I18n.get(R.string.card_tel_sim_section_desc));
        MaterialSwitch debugSwitch = activity.addSwitchRow(content, I18n.get(R.string.card_tel_sim_enable_title), null,
                SettingsStore.KEY_TELEPHONY_DEBUG_ENABLED,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_ENABLED);
        activity.addDivider(content);
        activity.addChoiceRow(content, I18n.get(R.string.card_tel_sim_count_title),
                I18n.get(R.string.card_tel_sim_count_desc),
                SettingsStore.KEY_TELEPHONY_DEBUG_SIM_COUNT,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_SIM_COUNT,
                new int[]{0, 1, 2},
                new String[]{I18n.get(R.string.card_tel_sim_count_0), I18n.get(R.string.card_tel_sim_count_1), I18n.get(R.string.card_tel_sim_count_2)});
        activity.addDivider(content);
        activity.addChoiceRow(content, I18n.get(R.string.card_tel_default_data_title),
                I18n.get(R.string.card_tel_default_data_desc),
                SettingsStore.KEY_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_DEFAULT_DATA_SLOT,
                new int[]{
                        SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_NONE,
                        SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD1,
                        SettingsStore.TELEPHONY_DEBUG_DEFAULT_DATA_SLOT_CARD2
                },
                new String[]{I18n.get(R.string.card_common_none), I18n.get(R.string.card_common_sim1), I18n.get(R.string.card_common_sim2)});

        addTelephonyDebugSlotSection(root,
                I18n.get(R.string.card_common_sim1),
                I18n.get(R.string.card_tel_slot1_desc),
                SettingsStore.KEY_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT1_NETWORK_PROFILE,
                SettingsStore.KEY_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT1_SIGNAL_LEVEL);

        addTelephonyDebugSlotSection(root,
                I18n.get(R.string.card_common_sim2),
                I18n.get(R.string.card_tel_slot2_desc),
                SettingsStore.KEY_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT2_NETWORK_PROFILE,
                SettingsStore.KEY_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL,
                SettingsStore.DEFAULT_TELEPHONY_DEBUG_SLOT2_SIGNAL_LEVEL);

        content = addSection(root, I18n.get(R.string.card_tel_restore_section_title), "");
        activity.addActionButtonRow(content, I18n.get(R.string.card_tel_restore_title),
                I18n.get(R.string.card_tel_restore_desc),
                I18n.get(R.string.card_action_restore), () -> {
                    debugSwitch.setChecked(false);
                    activity.showToast(I18n.get(R.string.card_tel_restore_toast));
                });
        return root;
    }

    private LinearLayout buildNotificationAppIconOptions() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(activity);
        title.setText(I18n.get(R.string.card_notif_icon_size_header));
        title.setTextColor(activity.primaryColor());
        title.setTextSize(13);
        card.addView(title, activity.matchWrap());

        activity.addDivider(card);
        activity.addApplySliderRow(card, I18n.get(R.string.card_notif_icon_size_title),
                I18n.get(R.string.card_notif_icon_size_desc),
                SettingsStore.KEY_NOTIFICATION_APP_ICON_SIZE_DP,
                SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_SIZE_DP,
                12, 28, "dp");
        activity.addDivider(card);
        activity.addApplySliderRow(card, I18n.get(R.string.card_notif_icon_padding_title),
                I18n.get(R.string.card_notif_icon_padding_desc),
                SettingsStore.KEY_NOTIFICATION_APP_ICON_PADDING_DP,
                SettingsStore.DEFAULT_NOTIFICATION_APP_ICON_PADDING_DP,
                0, 8, "dp");

        // ANIP only swaps the *source* of the icon; the sizing controls above still apply to it.
        activity.addDivider(card);
        LinearLayout anipHeader = new LinearLayout(activity);
        anipHeader.setOrientation(LinearLayout.VERTICAL);
        TextView anipTitle = new TextView(activity);
        anipTitle.setText(I18n.get(R.string.card_notif_icon_source_header));
        anipTitle.setTextColor(activity.primaryColor());
        anipTitle.setTextSize(13);
        anipHeader.addView(anipTitle);
        card.addView(anipHeader, activity.matchWrapWithTop(2));

        LinearLayout anipStatusRow = new LinearLayout(activity);
        anipStatusRow.setOrientation(LinearLayout.VERTICAL);
        TextView anipStatus = new TextView(activity);
        anipStatus.setTextColor(activity.subtextColor());
        anipStatus.setTextSize(11);
        anipStatus.setLineSpacing(activity.dp(3), 1f);
        anipStatusRow.addView(anipStatus);
        anipStatusRow.setVisibility(View.GONE);

        activity.addSwitchRow(card, I18n.get(R.string.card_anip_prefer_title),
                I18n.get(R.string.card_anip_prefer_desc),
                SettingsStore.KEY_ANIP_ICON_ENABLED,
                SettingsStore.DEFAULT_ANIP_ICON_ENABLED,
                (buttonView, isChecked) -> {
                    anipStatusRow.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                    updateAnipIconLibraryStatus(anipStatus);
                });
        card.addView(anipStatusRow, activity.matchWrapWithTop(2));

        activity.addActionButtonRow(card, I18n.get(R.string.card_anip_library_title),
                I18n.get(R.string.card_anip_library_desc),
                I18n.get(R.string.core_action_open), () -> new AnipIconLibraryEditor(activity).show());

        updateAnipIconLibraryStatus(anipStatus);
        anipStatusRow.setVisibility(SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_ANIP_ICON_ENABLED,
                SettingsStore.DEFAULT_ANIP_ICON_ENABLED) ? View.VISIBLE : View.GONE);
        return card;
    }

    /**
     * Refreshes the ANIP summary line.
     *
     * <p>The library parses its manifest from the APK, so this must not run while the card is being
     * built on the main thread; the count is filled in from a background read.
     */
    private void updateAnipIconLibraryStatus(TextView status) {
        if (status == null) {
            return;
        }
        status.setText(I18n.get(R.string.card_anip_status_loading));
        final android.content.Context appContext = activity.getApplicationContext();
        new Thread(() -> {
            String text;
            try {
                AnipIconLibrary library = AnipIconLibrary.get();
                AnipBundleStore.Installed installed = AnipBundleStore.resolve(appContext);
                library.load(installed == null ? null : installed.directory);
                int available = library.getRuleCount();
                int overrides = AnipIconMode.readOverrides(activity.prefs()).size();
                if (available <= 0) {
                    text = I18n.get(R.string.card_anip_status_not_downloaded);
                } else if (overrides > 0) {
                    text = I18n.get(R.string.card_anip_status_count_with_overrides, available, overrides);
                } else {
                    text = I18n.get(R.string.card_anip_status_count, available);
                }
            } catch (Throwable ignored) {
                text = I18n.get(R.string.card_anip_status_error);
            }
            final String result = text;
            activity.runOnUiThread(() -> status.setText(result));
        }, "anip-icon-library-status").start();
    }

    private View buildStatusBarIconScaleCard() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);

        activity.addApplySliderRow(content, I18n.get(R.string.card_scale_icon_title),
                I18n.get(R.string.card_scale_icon_desc),
                SettingsStore.KEY_STATUS_BAR_ICON_SCALE_PERCENT,
                SettingsStore.DEFAULT_STATUS_BAR_ICON_SCALE_PERCENT, 50, 200, "%");
        batterySizingOptions = new LinearLayout(activity);
        batterySizingOptions.setOrientation(LinearLayout.VERTICAL);
        activity.addDivider(batterySizingOptions);
        activity.addApplySliderRow(batterySizingOptions, I18n.get(R.string.card_scale_battery_inner_title),
                I18n.get(R.string.card_scale_battery_inner_desc),
                SettingsStore.KEY_BATTERY_INNER_TEXT_SCALE_PERCENT,
                SettingsStore.DEFAULT_BATTERY_INNER_TEXT_SCALE_PERCENT, 50, 200, "%");
        content.addView(batterySizingOptions, PageViewUtils.matchWrap());
        activity.addDivider(content);
        activity.addApplySliderRow(content, I18n.get(R.string.card_scale_sys_opacity_title),
                I18n.get(R.string.card_scale_sys_opacity_desc),
                SettingsStore.KEY_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT,
                SettingsStore.DEFAULT_STATUS_BAR_SYSTEM_COLOR_OPACITY_TENTH_PERCENT, 0, 1000, "%", 10);
        updateBatteryOptionsVisibility();
        return activity.buildSectionCard(I18n.get(R.string.card_scale_card_title), null, content);
    }

    private LinearLayout buildMBackActionPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_mback_action_header),
                I18n.get(R.string.card_mback_action_header_desc));
        activity.addChoiceRow(page, I18n.get(R.string.card_mback_long_touch_title),
                I18n.get(R.string.card_mback_long_touch_desc),
                SettingsStore.KEY_MBACK_LONG_TOUCH_ACTION,
                SettingsStore.DEFAULT_MBACK_LONG_TOUCH_ACTION,
                new int[]{
                        SettingsStore.MBACK_LONG_TOUCH_ACTION_INTENT_URI,
                        SettingsStore.MBACK_LONG_TOUCH_ACTION_CLOCK_POPUP,
                        SettingsStore.MBACK_LONG_TOUCH_ACTION_STAR_APPS
                },
                new String[]{"URL / Intent", I18n.get(R.string.card_mback_action_clock_popup), I18n.get(R.string.card_mback_action_star_apps)});
        activity.addDivider(page);
        activity.addTextSettingRow(page, I18n.get(R.string.card_mback_intent_uri_title),
                I18n.get(R.string.card_mback_intent_uri_desc),
                SettingsStore.KEY_MBACK_LONG_TOUCH_INTENT_URI,
                SettingsStore.DEFAULT_MBACK_LONG_TOUCH_INTENT_URI,
                I18n.get(R.string.card_common_not_set));
        activity.addDivider(page);
        activity.addActionButtonRow(page, I18n.get(R.string.card_mback_test_intent_title),
                I18n.get(R.string.card_mback_test_intent_desc),
                I18n.get(R.string.card_action_test_now), activity::testLaunchMBackIntent);
        return page;
    }

    private LinearLayout buildWindowModeSideGesturePage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_winmode_panel_title),
                I18n.get(R.string.card_winmode_panel_header_desc));
        activity.addSwitchRow(page, I18n.get(R.string.card_winmode_prewarm_title),
                I18n.get(R.string.card_winmode_prewarm_desc),
                SettingsStore.KEY_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_SIDE_GESTURE_PREWARM_ENABLED);
        activity.addDivider(page);
        LinearLayout hoverFullscreenOptions = buildWindowModeHoverFullscreenOptions();
        boolean hoverFullscreenEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED);
        hoverFullscreenOptions.setVisibility(hoverFullscreenEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(page, I18n.get(R.string.card_winmode_hover_fs_title),
                I18n.get(R.string.card_winmode_hover_fs_desc),
                SettingsStore.KEY_WINDOWMODE_HOVER_FULLSCREEN_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_ENABLED,
                (buttonView, isChecked) -> hoverFullscreenOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        LinearLayout.LayoutParams hoverFullscreenOptionsLp = PageViewUtils.matchWrap();
        hoverFullscreenOptionsLp.leftMargin = activity.dp(12);
        page.addView(hoverFullscreenOptions, hoverFullscreenOptionsLp);
        activity.addDivider(page);
        LinearLayout twoRingOptions = buildWindowModeTwoRingOptions();
        boolean twoRingEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED);
        twoRingOptions.setVisibility(twoRingEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(page, I18n.get(R.string.card_winmode_two_ring_title),
                I18n.get(R.string.card_winmode_two_ring_desc),
                SettingsStore.KEY_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_LAUNCHER_ENABLED,
                (buttonView, isChecked) -> twoRingOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        LinearLayout.LayoutParams twoRingOptionsLp = PageViewUtils.matchWrap();
        twoRingOptionsLp.leftMargin = activity.dp(12);
        page.addView(twoRingOptions, twoRingOptionsLp);
        return page;
    }

    private LinearLayout buildWindowModeTwoRingOptions() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(activity);
        title.setText(I18n.get(R.string.card_winmode_two_ring_header));
        title.setTextColor(activity.primaryColor());
        title.setTextSize(13);
        card.addView(title, activity.matchWrap());

        activity.addDivider(card);
        activity.addApplySliderRow(card, I18n.get(R.string.card_winmode_outer_count_title),
                I18n.get(R.string.card_winmode_outer_count_desc),
                SettingsStore.KEY_WINDOWMODE_TWO_RING_OUTER_APP_COUNT,
                SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT,
                0, SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_OUTER_APP_COUNT, I18n.get(R.string.card_unit_apps_suffix));
        activity.addDivider(card);
        activity.addApplySliderRow(card, I18n.get(R.string.card_winmode_inner_count_title),
                I18n.get(R.string.card_winmode_inner_count_desc),
                SettingsStore.KEY_WINDOWMODE_TWO_RING_INNER_APP_COUNT,
                SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT,
                0, SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_APP_COUNT, I18n.get(R.string.card_unit_apps_suffix));
        activity.addDivider(card);
        activity.addApplySliderRow(card, I18n.get(R.string.card_winmode_inner_scale_title),
                I18n.get(R.string.card_winmode_inner_scale_desc),
                SettingsStore.KEY_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT,
                SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_ICON_SCALE_PERCENT,
                10, 100, "%");
        activity.addDivider(card);
        activity.addApplySliderRow(card, I18n.get(R.string.card_winmode_inner_radius_title),
                I18n.get(R.string.card_winmode_inner_radius_desc),
                SettingsStore.KEY_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_WINDOWMODE_TWO_RING_INNER_RADIUS_PERCENT,
                10, 100, "%");
        activity.addDivider(card);
        LinearLayout recentOptions = new LinearLayout(activity);
        recentOptions.setOrientation(LinearLayout.VERTICAL);
        boolean recentEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED);
        recentOptions.setVisibility(recentEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(card, I18n.get(R.string.card_winmode_recent_ring_title),
                I18n.get(R.string.card_winmode_recent_ring_desc),
                SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_ENABLED,
                SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ENABLED,
                (buttonView, isChecked) -> recentOptions.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        activity.addDivider(recentOptions);
        activity.addApplySliderRow(recentOptions, I18n.get(R.string.card_winmode_recent_count_title),
                I18n.get(R.string.card_winmode_recent_count_desc),
                SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_APP_COUNT,
                SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT,
                0, SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_APP_COUNT, I18n.get(R.string.card_unit_apps_suffix));
        activity.addDivider(recentOptions);
        activity.addApplySliderRow(recentOptions, I18n.get(R.string.card_winmode_recent_scale_title),
                I18n.get(R.string.card_winmode_recent_scale_desc),
                SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT,
                SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_ICON_SCALE_PERCENT,
                10, 100, "%");
        activity.addDivider(recentOptions);
        activity.addApplySliderRow(recentOptions, I18n.get(R.string.card_winmode_recent_radius_title),
                I18n.get(R.string.card_winmode_recent_radius_desc),
                SettingsStore.KEY_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT,
                SettingsStore.DEFAULT_WINDOWMODE_RECENT_INNER_RING_RADIUS_PERCENT,
                10, 100, "%");
        LinearLayout.LayoutParams recentOptionsLp = PageViewUtils.matchWrap();
        recentOptionsLp.leftMargin = activity.dp(12);
        card.addView(recentOptions, recentOptionsLp);
        return card;
    }

    private LinearLayout buildWindowModeHoverFullscreenOptions() {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);

        activity.addSliderRow(card, I18n.get(R.string.card_winmode_hover_threshold_title),
                I18n.get(R.string.card_winmode_hover_threshold_desc),
                SettingsStore.KEY_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS,
                SettingsStore.DEFAULT_WINDOWMODE_HOVER_FULLSCREEN_TIMEOUT_MS,
                300, 2000, "ms");
        return card;
    }

    private LinearLayout buildMBackImmersivePage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_mback_nav_title),
                I18n.get(R.string.card_mback_nav_desc));
        activity.addSwitchRow(page, I18n.get(R.string.card_mback_nav_transparent_title),
                I18n.get(R.string.card_mback_nav_transparent_desc),
                SettingsStore.KEY_MBACK_NAV_BAR_TRANSPARENT,
                SettingsStore.DEFAULT_MBACK_NAV_BAR_TRANSPARENT);
        activity.addDivider(page);
        activity.addSwitchRow(page, I18n.get(R.string.card_mback_hide_pill_title),
                I18n.get(R.string.card_mback_hide_pill_desc),
                SettingsStore.KEY_MBACK_HIDE_PILL,
                SettingsStore.DEFAULT_MBACK_HIDE_PILL);
        activity.addDivider(page);
        activity.addApplyInsetSliderRow(page, I18n.get(R.string.card_mback_pill_length_title),
                I18n.get(R.string.card_mback_pill_length_desc),
                SettingsStore.KEY_MBACK_PILL_LENGTH,
                SettingsStore.DEFAULT_MBACK_PILL_LENGTH, -1, 200);
        activity.addDivider(page);
        activity.addApplyInsetSliderRow(page, I18n.get(R.string.card_mback_pill_thickness_title),
                I18n.get(R.string.card_mback_pill_thickness_desc),
                SettingsStore.KEY_MBACK_PILL_THICKNESS,
                SettingsStore.DEFAULT_MBACK_PILL_THICKNESS, -1, 12);
        activity.addDivider(page);
        activity.addSwitchRow(page, I18n.get(R.string.card_mback_pill_sync_title),
                I18n.get(R.string.card_mback_pill_sync_desc),
                SettingsStore.KEY_MBACK_PILL_INTERACTION_SYNC_ENABLED,
                SettingsStore.DEFAULT_MBACK_PILL_INTERACTION_SYNC_ENABLED);
        activity.addDivider(page);
        activity.addApplyInsetSliderRow(page, I18n.get(R.string.card_mback_inset_title),
                I18n.get(R.string.card_mback_inset_desc),
                SettingsStore.KEY_MBACK_INSET_SIZE,
                SettingsStore.DEFAULT_MBACK_INSET_SIZE, -1, 80);
        return page;
    }

    private LinearLayout buildMBackHeightPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_mback_height_header),
                I18n.get(R.string.card_mback_height_header_desc));
        activity.addApplyInsetSliderRow(page, I18n.get(R.string.card_mback_height_title),
                I18n.get(R.string.card_mback_height_desc),
                SettingsStore.KEY_MBACK_NAV_BAR_HEIGHT,
                SettingsStore.DEFAULT_MBACK_NAV_BAR_HEIGHT, -1, 80);
        return page;
    }

    private LinearLayout buildConnectionRateThresholdPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_rate_auto_header),
                I18n.get(R.string.card_rate_auto_desc));
        activity.addSwitchRow(page, I18n.get(R.string.card_rate_auto_switch_title),
                I18n.get(R.string.card_rate_auto_switch_desc),
                SettingsStore.KEY_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED,
                SettingsStore.DEFAULT_CONNECTION_RATE_AUTO_VISIBILITY_ENABLED);
        activity.addDivider(page);
        activity.addSliderRow(page, I18n.get(R.string.card_rate_show_threshold_title),
                I18n.get(R.string.card_rate_show_threshold_desc),
                SettingsStore.KEY_CONNECTION_RATE_SHOW_THRESHOLD_KB,
                SettingsStore.DEFAULT_CONNECTION_RATE_SHOW_THRESHOLD_KB, 0, 1024, "KB/s");
        activity.addDivider(page);
        activity.addSliderRow(page, I18n.get(R.string.card_rate_hide_threshold_title),
                I18n.get(R.string.card_rate_hide_threshold_desc),
                SettingsStore.KEY_CONNECTION_RATE_HIDE_THRESHOLD_KB,
                SettingsStore.DEFAULT_CONNECTION_RATE_HIDE_THRESHOLD_KB, 0, 1024, "KB/s");
        activity.addDivider(page);
        activity.addSliderRow(page, I18n.get(R.string.card_rate_show_count_title),
                I18n.get(R.string.card_rate_show_count_desc),
                SettingsStore.KEY_CONNECTION_RATE_SHOW_SAMPLE_COUNT,
                SettingsStore.DEFAULT_CONNECTION_RATE_SHOW_SAMPLE_COUNT, 1, 5, I18n.get(R.string.card_unit_times_suffix));
        activity.addDivider(page);
        activity.addSliderRow(page, I18n.get(R.string.card_rate_hide_count_title),
                I18n.get(R.string.card_rate_hide_count_desc),
                SettingsStore.KEY_CONNECTION_RATE_HIDE_SAMPLE_COUNT,
                SettingsStore.DEFAULT_CONNECTION_RATE_HIDE_SAMPLE_COUNT, 1, 5, I18n.get(R.string.card_unit_times_suffix));
        return page;
    }

    private LinearLayout buildTimeTypographyPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_time_typo_header),
                I18n.get(R.string.card_time_typo_header_desc));
        activity.addSwitchRow(page, I18n.get(R.string.card_time_bold_title),
                I18n.get(R.string.card_time_bold_desc),
                SettingsStore.KEY_CLOCK_BOLD_ENABLED, SettingsStore.DEFAULT_CLOCK_BOLD_ENABLED);
        activity.addDivider(page);
        activity.addApplySliderRow(page, I18n.get(R.string.card_time_font_weight_title),
                I18n.get(R.string.card_time_font_weight_desc),
                SettingsStore.KEY_CLOCK_FONT_WEIGHT, SettingsStore.DEFAULT_CLOCK_FONT_WEIGHT, 100, 900, "");
        activity.addDivider(page);
        activity.addApplySliderRow(page, I18n.get(R.string.card_time_text_size_title),
                I18n.get(R.string.card_time_text_size_desc),
                SettingsStore.KEY_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT,
                SettingsStore.DEFAULT_CLOCK_AND_CARRIER_TEXT_SIZE_PERCENT, 50, 200, "%");
        activity.addDivider(page);
        activity.addTextSettingRow(page, I18n.get(R.string.card_time_carrier_text_title),
                null,
                SettingsStore.KEY_CLOCK_LOCKSCREEN_CARRIER_TEXT,
                "",
                I18n.get(R.string.card_common_system_default),
                null,
                true,
                I18n.get(R.string.card_action_reset_default),
                "");
        activity.addDivider(page);
        activity.addSwitchRow(page, I18n.get(R.string.card_time_lockscreen_clock_title),
                I18n.get(R.string.card_time_lockscreen_clock_desc),
                SettingsStore.KEY_LOCKSCREEN_CANVAS_CLOCK_ENABLED,
                SettingsStore.DEFAULT_LOCKSCREEN_CANVAS_CLOCK_ENABLED);
        return page;
    }

    private LinearLayout buildTimeInteractionPage() {
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);

        activity.addProfileSectionHeader(page, I18n.get(R.string.card_time_main_clock_header),
                I18n.get(R.string.card_time_main_clock_desc));
        activity.addSwitchRow(page, I18n.get(R.string.card_time_detail_popup_title),
                I18n.get(R.string.card_time_detail_popup_desc),
                SettingsStore.KEY_CLOCK_DETAIL_POPUP_ENABLED,
                SettingsStore.DEFAULT_CLOCK_DETAIL_POPUP_ENABLED);
        activity.addDivider(page);
        activity.addSwitchRow(page, I18n.get(R.string.card_time_detail_lunar_title),
                I18n.get(R.string.card_time_detail_lunar_desc),
                SettingsStore.KEY_CLOCK_DETAIL_LUNAR_DATE_ENABLED,
                SettingsStore.DEFAULT_CLOCK_DETAIL_LUNAR_DATE_ENABLED);
        activity.addDivider(page);
        LinearLayout actionGridEditorSection = new LinearLayout(activity);
        actionGridEditorSection.setOrientation(LinearLayout.VERTICAL);
        boolean actionGridEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_CLOCK_DETAIL_ACTION_GRID_ENABLED,
                SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ENABLED);
        actionGridEditorSection.setVisibility(actionGridEnabled ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(page, I18n.get(R.string.card_time_detail_shortcuts_title),
                I18n.get(R.string.card_time_detail_shortcuts_desc),
                SettingsStore.KEY_CLOCK_DETAIL_ACTION_GRID_ENABLED,
                SettingsStore.DEFAULT_CLOCK_DETAIL_ACTION_GRID_ENABLED,
                (buttonView, isChecked) -> actionGridEditorSection.setVisibility(
                        isChecked ? View.VISIBLE : View.GONE));
        activity.addDivider(actionGridEditorSection);
        activity.addActionButtonRow(actionGridEditorSection, I18n.get(R.string.card_time_detail_shortcuts_edit_title),
                I18n.get(R.string.card_time_detail_shortcuts_edit_desc),
                I18n.get(R.string.core_action_edit), activity::showClockDetailActionGridEditor);
        page.addView(actionGridEditorSection, activity.matchWrap());
        return page;
    }

    private LinearLayout buildBatteryHollowOptions() {
        LinearLayout card = activity.card(activity.surfaceSoftColor(), 22);
        TextView title = new TextView(activity);
        title.setText(I18n.get(R.string.card_battery_hollow_card_title));
        title.setTextColor(activity.primaryColor());
        title.setTextSize(13);
        card.addView(title, activity.matchWrap());
        activity.addDivider(card);
        activity.addSwitchRow(card, I18n.get(R.string.card_battery_hollow_fill_follows_title),
                I18n.get(R.string.card_battery_hollow_fill_follows_desc),
                SettingsStore.KEY_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL,
                SettingsStore.DEFAULT_BATTERY_HOLLOW_FILL_FOLLOWS_LEVEL);
        return card;
    }

    private void addTelephonyDebugSlotSection(LinearLayout root,
            String titleText,
            String subtitleText,
            String networkKey,
            int defaultNetworkValue,
            String signalKey,
            int defaultSignalValue) {
        LinearLayout content = addSection(root, titleText, subtitleText);
        activity.addChoiceRow(content, I18n.get(R.string.card_tel_net_type_title),
                I18n.get(R.string.card_tel_net_type_desc),
                networkKey,
                defaultNetworkValue,
                new int[]{
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_OFFLINE,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_2G,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_3G,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_4G,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_CA,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5GA,
                        SettingsStore.TELEPHONY_DEBUG_NETWORK_PROFILE_5G_PLUS
                },
                new String[]{I18n.get(R.string.card_tel_net_offline), "2G", "3G", "4G", "5G", "5G CA", "5GA", "5G+"});
        activity.addDivider(content);
        activity.addChoiceRow(content, I18n.get(R.string.card_tel_signal_level_title),
                I18n.get(R.string.card_tel_signal_level_desc),
                signalKey,
                defaultSignalValue,
                new int[]{0, 1, 2, 3, 4},
                new String[]{I18n.get(R.string.card_tel_signal_0), I18n.get(R.string.card_tel_signal_1), I18n.get(R.string.card_tel_signal_2), I18n.get(R.string.card_tel_signal_3), I18n.get(R.string.card_tel_signal_4)});
    }

}
