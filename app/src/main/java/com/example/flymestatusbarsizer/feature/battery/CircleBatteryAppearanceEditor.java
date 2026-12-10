package com.example.flymestatusbarsizer.feature.battery;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.ui.ColorPreferenceEditor;
import com.example.flymestatusbarsizer.util.I18n;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

public final class CircleBatteryAppearanceEditor {
    private final MainActivity activity;
    private final ColorPreferenceEditor colors;

    public CircleBatteryAppearanceEditor(MainActivity activity) {
        this.activity = activity;
        colors = new ColorPreferenceEditor(activity);
    }

    public void addTo(LinearLayout root) {
        addTransparency(root);
        activity.addDivider(root);
        colors.addColor(root, I18n.get(R.string.ed_circle_bat_normal_light), SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_LIGHT_COLOR);
        colors.addColor(root, I18n.get(R.string.ed_circle_bat_normal_dark), SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_NORMAL_DARK_COLOR);
        colors.addColor(root, I18n.get(R.string.ed_circle_bat_charging), SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_CHARGING_COLOR);
        colors.addColor(root, I18n.get(R.string.ed_circle_bat_power_save), SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_POWER_SAVE_COLOR);
        colors.addColor(root, I18n.get(R.string.ed_circle_bat_low), SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_LOW_COLOR,
                SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_LOW_COLOR);
    }

    private void addTransparency(LinearLayout root) {
        String key = SettingsStore.KEY_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT;
        int defaultValue = SettingsStore.DEFAULT_CAMERA_CIRCLE_BATTERY_TRANSPARENCY_TENTH_PERCENT;
        LinearLayout header = row(I18n.get(R.string.ed_circle_bat_arc_transparency));
        activity.addHelpButton(header, I18n.get(R.string.ed_circle_bat_arc_transparency),
                I18n.get(R.string.ed_circle_bat_arc_transparency_help));
        TextView value = activity.chip("", activity.surfaceSoftColor(), activity.primaryColor());
        value.setContentDescription(I18n.get(R.string.ed_circle_bat_arc_transparency_cd));
        header.addView(value);
        root.addView(header);
        SeekBar slider = new SeekBar(activity);
        slider.setContentDescription(I18n.get(R.string.ed_circle_bat_arc_transparency));
        activity.styleSeekBar(slider);
        slider.setMax(1000);
        slider.setProgress(Math.max(0, Math.min(1000,
                SettingsStore.readInt(activity.prefs(), key, defaultValue))));
        value.setText(percent(slider.getProgress()));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText(percent(progress));
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                activity.putIntSetting(key, bar.getProgress());
            }
        });
        root.addView(slider, new LinearLayout.LayoutParams(-1, activity.dp(40)));
        activity.setTapClickListener(value, v -> {
            EditText input = new EditText(activity);
            input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            input.setText(String.format(Locale.US, "%.1f", slider.getProgress() / 10f));
            input.selectAll();
            AlertDialog dialog = new AlertDialog.Builder(activity)
                    .setTitle(I18n.get(R.string.ed_circle_bat_arc_transparency))
                    .setMessage(I18n.get(R.string.ed_circle_bat_arc_transparency_msg))
                    .setView(input).setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                    .setNeutralButton(I18n.get(R.string.ed_reset_default), (d, w) -> {
                        slider.setProgress(defaultValue);
                        activity.putIntSetting(key, defaultValue);
                    })
                    .setPositiveButton(I18n.get(R.string.core_action_apply), null).create();
            show(dialog);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
                try {
                    float number = Float.parseFloat(input.getText().toString().trim());
                    if (!Float.isFinite(number) || number < 0 || number > 100) {
                        throw new NumberFormatException();
                    }
                    int selected = Math.round(number * 10);
                    slider.setProgress(selected);
                    activity.putIntSetting(key, selected);
                    dialog.dismiss();
                } catch (NumberFormatException e) {
                    input.setError(I18n.get(R.string.ed_circle_bat_arc_transparency_err));
                }
            });
        });
    }

    private LinearLayout row(String title) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, activity.dp(4), 0, activity.dp(4));
        TextView label = new TextView(activity);
        label.setText(title);
        label.setTextSize(16);
        label.setTextColor(activity.textColor());
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private void show(AlertDialog dialog) {
        dialog.show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private static String percent(int value) {
        return String.format(Locale.US, "%.1f%%", value / 10f);
    }
}
