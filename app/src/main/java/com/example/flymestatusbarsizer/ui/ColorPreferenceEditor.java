package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.app.AlertDialog;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public final class ColorPreferenceEditor {
    private final MainActivity activity;

    public ColorPreferenceEditor(MainActivity activity) {
        this.activity = activity;
    }

    public void addColor(LinearLayout root, String title, String key, int defaultColor) {
        addColor(root, title, null, key, defaultColor);
    }

    public void addColor(LinearLayout root, String title, String helpMessage, String key, int defaultColor) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, activity.dp(4), 0, activity.dp(4));
        TextView label = new TextView(activity);
        label.setText(title);
        label.setTextSize(16);
        label.setTextColor(activity.textColor());
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        if (helpMessage != null && !helpMessage.trim().isEmpty()) {
            activity.addHelpButton(row, title, helpMessage);
        }

        TextView swatch = new TextView(activity);
        swatch.setTextSize(14);
        swatch.setGravity(Gravity.CENTER);
        swatch.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        swatch.setMinHeight(activity.dp(44));
        swatch.setContentDescription(I18n.get(R.string.ed_color_swatch_edit_cd, title));
        updateSwatch(swatch, readColor(key, defaultColor));
        row.addView(swatch);
        activity.setTapClickListener(swatch, v -> showColorDialog(title, key, defaultColor, swatch));
        root.addView(row);
    }

    private void showColorDialog(String title, String key, int defaultColor, TextView swatch) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(activity.dp(20), activity.dp(8), activity.dp(20), 0);
        TextView preview = new TextView(activity);
        preview.setGravity(Gravity.CENTER);
        content.addView(preview, new LinearLayout.LayoutParams(-1, activity.dp(44)));
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint(I18n.get(R.string.ed_color_hex_hint));
        input.setContentDescription(I18n.get(R.string.ed_color_hex_cd));
        content.addView(input);
        ColorPaletteView palette = new ColorPaletteView(activity, color -> input.setText(hex(color)));
        content.addView(palette, 0);
        SeekBar[] channels = new SeekBar[3];
        String[] labels = {
                I18n.get(R.string.ed_color_red),
                I18n.get(R.string.ed_color_green),
                I18n.get(R.string.ed_color_blue)
        };
        for (int i = 0; i < channels.length; i++) {
            LinearLayout channelRow = new LinearLayout(activity);
            channelRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView channelLabel = new TextView(activity);
            channelLabel.setText(labels[i]);
            channelLabel.setTextSize(15);
            channelLabel.setTextColor(activity.textColor());
            channelRow.addView(channelLabel, new LinearLayout.LayoutParams(
                    activity.dp(42), -2));
            SeekBar slider = new SeekBar(activity);
            slider.setMax(255);
            slider.setContentDescription(I18n.get(R.string.ed_color_channel_cd, labels[i]));
            activity.styleSeekBar(slider);
            channels[i] = slider;
            channelRow.addView(slider, new LinearLayout.LayoutParams(-1, activity.dp(40)));
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    if (fromUser) input.setText(hex(Color.rgb(channels[0].getProgress(),
                            channels[1].getProgress(), channels[2].getProgress())));
                }
                @Override public void onStartTrackingTouch(SeekBar bar) { }
                @Override public void onStopTrackingTouch(SeekBar bar) { }
            });
            content.addView(channelRow);
        }
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    int color = parseColor(s.toString());
                    input.setError(null);
                    updateSwatch(preview, color);
                    palette.setCurrentColor(color);
                    channels[0].setProgress(Color.red(color));
                    channels[1].setProgress(Color.green(color));
                    channels[2].setProgress(Color.blue(color));
                } catch (IllegalArgumentException ignored) {
                    palette.setCurrentColor(null);
                }
            }
            @Override public void afterTextChanged(Editable s) { }
        });
        input.setText(hex(readColor(key, defaultColor)));
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(content);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_color_dialog_title, title))
                .setMessage(I18n.get(R.string.ed_color_dialog_msg))
                .setView(scroll).setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setNeutralButton(I18n.get(R.string.ed_reset_default), (d, w) -> {
                    palette.recordApplied(defaultColor);
                    putColor(key, defaultColor);
                    updateSwatch(swatch, defaultColor);
                })
                .setPositiveButton(I18n.get(R.string.core_action_apply), null).create();
        dialog.show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                int color = parseColor(input.getText().toString());
                palette.recordApplied(color);
                putColor(key, color);
                updateSwatch(swatch, color);
                dialog.dismiss();
            } catch (IllegalArgumentException e) {
                input.setError(I18n.get(R.string.ed_color_hex_err));
            }
        });
    }

    private void updateSwatch(TextView view, int color) {
        int opaque = color | 0xFF000000;
        view.setText(hex(opaque));
        view.setBackground(activity.outlinedRect(opaque, activity.strokeColor(), 1, 12));
        double luminance = 0.299 * Color.red(opaque) + 0.587 * Color.green(opaque)
                + 0.114 * Color.blue(opaque);
        view.setTextColor(luminance > 150 ? Color.BLACK : Color.WHITE);
    }

    private int readColor(String key, int defaultColor) {
        return key.startsWith("assistant_gesture_zone_")
                ? activity.readAssistantGestureZoneDraft(key, defaultColor)
                : SettingsStore.readInt(activity.prefs(), key, defaultColor);
    }

    private void putColor(String key, int color) {
        if (key.startsWith("assistant_gesture_zone_")) {
            activity.putAssistantGestureZoneDraft(key, color);
        } else {
            activity.putIntSetting(key, color);
        }
    }

    private static int parseColor(String text) {
        String value = text.trim();
        if (value.startsWith("#")) value = value.substring(1);
        if (!value.matches("[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Invalid RGB");
        return 0xFF000000 | Integer.parseInt(value, 16);
    }

    private static String hex(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }
}
