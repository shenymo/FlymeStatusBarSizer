package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.MonetColorResolver;

import android.app.AlertDialog;
import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

public final class ColorPreferenceEditor {
    private final MainActivity activity;
    private boolean monetEnabled;

    public ColorPreferenceEditor(MainActivity activity) {
        this.activity = activity;
    }

    public ColorPreferenceEditor setMonetEnabled(boolean enabled) {
        this.monetEnabled = enabled;
        return this;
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
        boolean showMonet = monetEnabled && MonetColorResolver.isSupported();
        int initialStored = readColor(key, defaultColor);
        final int[] selectedMonet = {
                showMonet && MonetColorResolver.isMonetColor(initialStored) ? initialStored : 0
        };
        final boolean[] syncingFromMonet = { false };
        final Runnable[] refreshMonetUi = { null };

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(activity.dp(20), activity.dp(8), activity.dp(20), 0);

        TextView preview = new TextView(activity);
        preview.setGravity(Gravity.CENTER);
        preview.setTextSize(14);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(-1, activity.dp(44));
        previewLp.bottomMargin = activity.dp(10);
        container.addView(preview, previewLp);

        LinearLayout modeRow = new LinearLayout(activity);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams modeRowLp = new LinearLayout.LayoutParams(-1, -2);
        modeRowLp.bottomMargin = activity.dp(10);
        container.addView(modeRow, modeRowLp);

        // Tab 0: Custom (HEX + RGB sliders)
        LinearLayout customPane = new LinearLayout(activity);
        customPane.setOrientation(LinearLayout.VERTICAL);
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setHint(I18n.get(R.string.ed_color_hex_hint));
        input.setContentDescription(I18n.get(R.string.ed_color_hex_cd));
        customPane.addView(input, new LinearLayout.LayoutParams(-1, -2));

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
            customPane.addView(channelRow);
        }

        // Tab 1 (optional): Monet dynamic palette
        LinearLayout monetPane = showMonet ? buildMonetSection(selectedMonet, refreshMonetUi, token -> {
            selectedMonet[0] = token;
            int resolved = MonetColorResolver.resolveOpaqueColor(activity, token, defaultColor);
            syncingFromMonet[0] = true;
            input.setText(hex(resolved));
            syncingFromMonet[0] = false;
            updatePreview(preview, token, resolved);
            if (refreshMonetUi[0] != null) {
                refreshMonetUi[0].run();
            }
        }, defaultColor) : null;

        // Tab 2: Pinned & recent palette
        ColorPaletteView palette = new ColorPaletteView(activity, color -> input.setText(hex(color)));

        FrameLayout tabBody = new FrameLayout(activity);
        tabBody.addView(customPane, new FrameLayout.LayoutParams(-1, -2));
        if (monetPane != null) {
            tabBody.addView(monetPane, new FrameLayout.LayoutParams(-1, -2));
        }
        tabBody.addView(palette, new FrameLayout.LayoutParams(-1, -2));

        int maxScrollHeight = Math.max(activity.dp(220),
                (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.45f));
        ScrollView scroll = new ScrollView(activity) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int capped = MeasureSpec.makeMeasureSpec(maxScrollHeight, MeasureSpec.AT_MOST);
                super.onMeasure(widthMeasureSpec, capped);
            }
        };
        scroll.setFillViewport(false);
        scroll.addView(tabBody, new FrameLayout.LayoutParams(-1, -2));
        container.addView(scroll, new LinearLayout.LayoutParams(-1, -2));

        // Build segmented mode tabs
        int tabCount = showMonet ? 3 : 2;
        TextView[] modeTabs = new TextView[tabCount];
        String[] modeTitles = showMonet
                ? new String[]{
                        I18n.get(R.string.ed_color_tab_custom),
                        I18n.get(R.string.ed_color_tab_monet),
                        I18n.get(R.string.ed_color_tab_palette)
                }
                : new String[]{
                        I18n.get(R.string.ed_color_tab_custom),
                        I18n.get(R.string.ed_color_tab_palette)
                };
        View[] panes = showMonet
                ? new View[]{customPane, monetPane, palette}
                : new View[]{customPane, palette};
        final int[] activeTab = { showMonet && selectedMonet[0] != 0 ? 1 : 0 };
        Runnable applyTabSelection = () -> {
            for (int i = 0; i < tabCount; i++) {
                boolean selected = i == activeTab[0];
                modeTabs[i].setBackground(activity.outlinedRect(
                        selected ? activity.primaryColor() : activity.surfaceSoftColor(),
                        selected ? activity.primaryColor() : activity.strokeColor(), 1, 10));
                modeTabs[i].setTextColor(selected ? Color.WHITE : activity.textColor());
                panes[i].setVisibility(selected ? View.VISIBLE : View.GONE);
            }
            scroll.scrollTo(0, 0);
        };
        for (int i = 0; i < tabCount; i++) {
            final int idx = i;
            TextView tab = new TextView(activity);
            tab.setText(modeTitles[i]);
            tab.setTextSize(13);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) lp.leftMargin = activity.dp(6);
            modeRow.addView(tab, lp);
            modeTabs[i] = tab;
            activity.setTapClickListener(tab, v -> {
                activeTab[0] = idx;
                applyTabSelection.run();
            });
        }
        applyTabSelection.run();

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    int color = parseColor(s.toString());
                    input.setError(null);
                    if (!syncingFromMonet[0] && selectedMonet[0] != 0) {
                        selectedMonet[0] = 0;
                        if (refreshMonetUi[0] != null) {
                            refreshMonetUi[0].run();
                        }
                    }
                    if (selectedMonet[0] != 0) {
                        updatePreview(preview, selectedMonet[0], color);
                    } else {
                        updateSwatch(preview, color);
                    }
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
        int initialResolved = MonetColorResolver.resolveOpaqueColor(activity, initialStored, defaultColor);
        syncingFromMonet[0] = selectedMonet[0] != 0;
        input.setText(hex(initialResolved));
        syncingFromMonet[0] = false;
        if (selectedMonet[0] != 0) {
            updatePreview(preview, selectedMonet[0], initialResolved);
        }
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_color_dialog_title, title))
                .setView(container).setNegativeButton(I18n.get(R.string.core_action_cancel), null)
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
            if (selectedMonet[0] != 0) {
                putColor(key, selectedMonet[0]);
                updateSwatch(swatch, selectedMonet[0]);
                dialog.dismiss();
                return;
            }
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

    private LinearLayout buildMonetSection(int[] selectedMonet, Runnable[] refreshOut,
            java.util.function.IntConsumer onSelectToken, int fallbackColor) {
        LinearLayout section = new LinearLayout(activity);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(0, 0, 0, activity.dp(8));

        TextView header = new TextView(activity);
        header.setText(I18n.get(R.string.ed_color_monet_title));
        header.setTextSize(13);
        header.setTextColor(activity.textColor());
        header.setPadding(0, activity.dp(4), 0, activity.dp(6));
        section.addView(header);

        String[] groupLabels = {
                I18n.get(R.string.ed_color_monet_group_a1),
                I18n.get(R.string.ed_color_monet_group_a2),
                I18n.get(R.string.ed_color_monet_group_a3),
                I18n.get(R.string.ed_color_monet_group_n1),
                I18n.get(R.string.ed_color_monet_group_n2)
        };
        final int[] activeGroup = {
                selectedMonet[0] != 0 ? MonetColorResolver.getGroupIndex(selectedMonet[0]) : MonetColorResolver.GROUP_ACCENT1
        };

        LinearLayout tabRow = new LinearLayout(activity);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView[] tabs = new TextView[MonetColorResolver.GROUP_COUNT];
        for (int g = 0; g < MonetColorResolver.GROUP_COUNT; g++) {
            final int groupIdx = g;
            TextView tab = new TextView(activity);
            tab.setText(groupLabels[g]);
            tab.setTextSize(12);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(activity.dp(4), activity.dp(6), activity.dp(4), activity.dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (g > 0) lp.leftMargin = activity.dp(4);
            tabRow.addView(tab, lp);
            tabs[g] = tab;
            activity.setTapClickListener(tab, v -> {
                activeGroup[0] = groupIdx;
                if (refreshOut[0] != null) refreshOut[0].run();
            });
        }
        section.addView(tabRow, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout toneGrid = new LinearLayout(activity);
        toneGrid.setOrientation(LinearLayout.VERTICAL);
        toneGrid.setPadding(0, activity.dp(6), 0, 0);
        TextView[] toneViews = new TextView[MonetColorResolver.TONES.length];
        LinearLayout currentRow = null;
        for (int t = 0; t < MonetColorResolver.TONES.length; t++) {
            if (t % 5 == 0) {
                currentRow = new LinearLayout(activity);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
                if (t > 0) rowLp.topMargin = activity.dp(4);
                toneGrid.addView(currentRow, rowLp);
            }
            final int toneIdx = t;
            TextView chip = new TextView(activity);
            chip.setText(String.valueOf(MonetColorResolver.TONES[t]));
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(activity.dp(36));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (t % 5 != 0) lp.leftMargin = activity.dp(4);
            currentRow.addView(chip, lp);
            toneViews[t] = chip;
            activity.setTapClickListener(chip, v ->
                    onSelectToken.accept(MonetColorResolver.encode(activeGroup[0], toneIdx)));
        }
        section.addView(toneGrid, new LinearLayout.LayoutParams(-1, -2));

        refreshOut[0] = () -> {
            for (int g = 0; g < MonetColorResolver.GROUP_COUNT; g++) {
                boolean selected = g == activeGroup[0];
                tabs[g].setBackground(activity.outlinedRect(
                        selected ? activity.primaryColor() : activity.surfaceSoftColor(),
                        selected ? activity.primaryColor() : activity.strokeColor(), 1, 8));
                tabs[g].setTextColor(selected ? Color.WHITE : activity.textColor());
            }
            for (int t = 0; t < MonetColorResolver.TONES.length; t++) {
                int token = MonetColorResolver.encode(activeGroup[0], t);
                int opaque = MonetColorResolver.resolveOpaqueColor(activity, token, fallbackColor);
                boolean selected = selectedMonet[0] == token;
                toneViews[t].setBackground(activity.outlinedRect(
                        opaque,
                        selected ? activity.primaryColor() : activity.strokeColor(),
                        selected ? 2 : 1, 8));
                double lum = 0.299 * Color.red(opaque) + 0.587 * Color.green(opaque)
                        + 0.114 * Color.blue(opaque);
                toneViews[t].setTextColor(lum > 150 ? Color.BLACK : Color.WHITE);
            }
        };
        refreshOut[0].run();
        return section;
    }

    private void updatePreview(TextView view, int monetToken, int resolvedOpaque) {
        int opaque = resolvedOpaque | 0xFF000000;
        view.setText(MonetColorResolver.formatBadge(monetToken) + " (" + hex(opaque) + ")");
        view.setBackground(activity.outlinedRect(opaque, activity.strokeColor(), 1, 12));
        double luminance = 0.299 * Color.red(opaque) + 0.587 * Color.green(opaque)
                + 0.114 * Color.blue(opaque);
        view.setTextColor(luminance > 150 ? Color.BLACK : Color.WHITE);
    }

    private void updateSwatch(TextView view, int color) {
        if (MonetColorResolver.isMonetColor(color)) {
            int opaque = MonetColorResolver.resolveOpaqueColor(activity, color, Color.GRAY);
            view.setText(MonetColorResolver.formatBadge(color));
            view.setBackground(activity.outlinedRect(opaque, activity.strokeColor(), 1, 12));
            double luminance = 0.299 * Color.red(opaque) + 0.587 * Color.green(opaque)
                    + 0.114 * Color.blue(opaque);
            view.setTextColor(luminance > 150 ? Color.BLACK : Color.WHITE);
            return;
        }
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
