package com.example.flymestatusbarsizer.feature.battery;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.ui.ColorPreferenceEditor;
import com.example.flymestatusbarsizer.util.I18n;

import android.widget.LinearLayout;

public final class CircleBatteryAnimationEditor {
    private final MainActivity activity;
    public CircleBatteryAnimationEditor(MainActivity activity) { this.activity = activity; }

    public void addTo(LinearLayout root) {
        activity.addSwitchRow(root, I18n.get(R.string.ed_circle_anim_enable),
                I18n.get(R.string.ed_circle_anim_enable_desc),
                CircleBatteryAnimationConfig.ENABLED, true);
        activity.addChoiceRow(root, I18n.get(R.string.ed_circle_anim_normal),
                I18n.get(R.string.ed_circle_anim_normal_desc),
                CircleBatteryAnimationConfig.NORMAL, CircleBatteryAnimationConfig.FLOW,
                new int[]{0, 1, 3, 4}, new String[]{
                        I18n.get(R.string.ed_circle_anim_eff_static),
                        I18n.get(R.string.ed_circle_anim_eff_flow),
                        I18n.get(R.string.ed_circle_anim_eff_breathe),
                        I18n.get(R.string.ed_circle_anim_eff_rotate)
                });
        activity.addChoiceRow(root, I18n.get(R.string.ed_circle_anim_charging),
                I18n.get(R.string.ed_circle_anim_charging_desc),
                CircleBatteryAnimationConfig.CHARGING, CircleBatteryAnimationConfig.COMET,
                new int[]{0, 1, 2, 3, 4}, new String[]{
                        I18n.get(R.string.ed_circle_anim_eff_static),
                        I18n.get(R.string.ed_circle_anim_eff_flow),
                        I18n.get(R.string.ed_circle_anim_eff_comet),
                        I18n.get(R.string.ed_circle_anim_eff_breathe),
                        I18n.get(R.string.ed_circle_anim_eff_rotate)
                });
        activity.addChoiceRow(root, I18n.get(R.string.ed_circle_anim_palette),
                I18n.get(R.string.ed_circle_anim_palette_desc),
                CircleBatteryAnimationConfig.PALETTE, CircleBatteryAnimationConfig.STATE_COLOR,
                new int[]{0, 1, 2}, new String[]{
                        I18n.get(R.string.ed_circle_anim_pal_state),
                        I18n.get(R.string.ed_circle_anim_pal_gradient),
                        I18n.get(R.string.ed_circle_anim_pal_rainbow)
                });
        ColorPreferenceEditor colors = new ColorPreferenceEditor(activity);
        colors.addColor(root, I18n.get(R.string.ed_circle_anim_color_start), CircleBatteryAnimationConfig.COLOR_START, 0xFF088BFF);
        colors.addColor(root, I18n.get(R.string.ed_circle_anim_color_end), CircleBatteryAnimationConfig.COLOR_END, 0xFF00DCC8);
        activity.addChoiceRow(root, I18n.get(R.string.ed_circle_anim_speed),
                I18n.get(R.string.ed_circle_anim_speed_desc),
                CircleBatteryAnimationConfig.SPEED, 1,
                new int[]{0, 1, 2}, new String[]{
                        I18n.get(R.string.ed_circle_anim_speed_slow),
                        I18n.get(R.string.ed_circle_anim_speed_normal),
                        I18n.get(R.string.ed_circle_anim_speed_fast)
                });
        activity.addChoiceRow(root, I18n.get(R.string.ed_circle_anim_strength),
                I18n.get(R.string.ed_circle_anim_strength_desc),
                CircleBatteryAnimationConfig.STRENGTH, 1,
                new int[]{0, 1, 2}, new String[]{
                        I18n.get(R.string.ed_circle_anim_strength_low),
                        I18n.get(R.string.ed_circle_anim_speed_normal),
                        I18n.get(R.string.ed_circle_anim_strength_high)
                });
        activity.addSwitchRow(root, I18n.get(R.string.ed_circle_anim_charging_only),
                I18n.get(R.string.ed_circle_anim_charging_only_desc),
                CircleBatteryAnimationConfig.CHARGING_ONLY, false);
        activity.addSwitchRow(root, I18n.get(R.string.ed_circle_anim_events),
                I18n.get(R.string.ed_circle_anim_events_desc),
                CircleBatteryAnimationConfig.EVENTS, true);
        activity.addSwitchRow(root, I18n.get(R.string.ed_circle_anim_smooth),
                I18n.get(R.string.ed_circle_anim_smooth_desc),
                CircleBatteryAnimationConfig.SMOOTH, true);
    }
}
