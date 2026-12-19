package com.example.flymestatusbarsizer.ui;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary.Entry;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconPack;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconPainter;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.OnlineIconLibraryClient;

import org.json.JSONException;
import org.json.JSONObject;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class BatteryIconLibraryEditor {
    private static final String[] XML_KEYS = {"shellXml", "fillXml", "backgroundXml", "chargingXml", "quickChargingXml"};
    private static final String[] DIRECTIONS = {
            "left_to_right", "right_to_left", "bottom_to_top", "top_to_bottom", "clockwise", "counterclockwise"
    };
    private static final String[] TEXT_COLOR_MODES = {
            "contrast", "tint"
    };
    private static final String[] BOLT_COLOR_MODES = {
            "auto", "original", "tint"
    };
    private final MainActivity activity;
    private final Runnable onChanged;
    private BatteryIconLibrary library;
    private LinearLayout list;
    private TextView countView;

    private BatteryIconLibraryEditor(MainActivity activity, Runnable onChanged) {
        this.activity = activity;
        this.onChanged = onChanged;
        library = BatteryIconLibrary.load(activity.prefs());
    }

    public static void addSettingsRow(MainActivity activity, LinearLayout parent) {
        PreviewView preview = new PreviewView(activity, false, false);
        Runnable[] refreshRef = new Runnable[1];
        IconPackLibraryUi.SettingsRow row = IconPackLibraryUi.addSettingsRow(
                activity, parent, I18n.get(R.string.ed_bat_pack_title), preview, 76, 38, 2,
                () -> new BatteryIconLibraryEditor(activity, refreshRef[0]).show());
        refreshRef[0] = () -> {
            Entry entry = BatteryIconLibrary.load(activity.prefs()).selectedEntry();
            row.valueView.setText(entry.displayName());
            preview.pack = entry.pack();
            preview.invalidate();
        };
        refreshRef[0].run();
    }

    private void show() {
        LinearLayout actionBar = IconPackLibraryUi.createActionBar(
                activity, I18n.get(R.string.ed_new_icon_pack_btn), () -> edit(null, true),
                I18n.get(R.string.ed_paste_import), this::pastePack);
        IconPackLibraryUi.Page page = IconPackLibraryUi.createLibraryPage(
                activity, I18n.get(R.string.ed_bat_pack_title), this::showOnlineLibrary, actionBar);
        list = page.list;
        countView = page.countView;
        renderList();
        IconPackLibraryUi.showPage(activity, page.dialog, page.root);
        if (library.error != null) activity.showToast(library.error);
    }

    private void renderList() {
        list.removeAllViews();
        if (countView != null) {
            countView.setText(I18n.get(R.string.ed_pack_count, library.entries.size()));
        }
        for (Entry entry : library.entries) {
            boolean selected = library.selected.equals(entry.id());
            PreviewView icon = new PreviewView(activity, false, false);
            icon.pack = entry.pack();
            IconPackLibraryUi.addPackCard(
                    activity, list, icon, 76, 48, 4,
                    entry.displayName(),
                    IconPackLibraryUi.sourceTag(entry.builtIn(), entry.id()),
                    false, selected,
                    () -> persist(new BatteryIconLibrary(library.entries, entry.id())),
                    entry.builtIn() ? null : I18n.get(R.string.core_action_edit),
                    entry.builtIn() ? null : () -> edit(entry, false),
                    () -> menu(entry));
        }
    }

    private void menu(Entry entry) {
        String[] items = entry.builtIn()
                ? new String[]{I18n.get(R.string.ed_copy_and_edit), I18n.get(R.string.ed_sig_export_json)}
                : new String[]{
                        I18n.get(R.string.ed_copy_and_edit),
                        I18n.get(R.string.ed_rename),
                        I18n.get(R.string.ed_sig_export_json),
                        I18n.get(R.string.ed_delete)
                };
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(entry.displayName())
                .setItems(items, (d, index) -> {
                    if (entry.builtIn()) {
                        if (index == 0) {
                            edit(entry, true);
                        } else if (index == 1) {
                            IconPackLibraryUi.copyJsonToClipboard(activity, "battery_icon_pack", entry.pack().json);
                        }
                        return;
                    }
                    if (index == 0) {
                        edit(entry, true);
                    } else if (index == 1) {
                        rename(entry);
                    } else if (index == 2) {
                        IconPackLibraryUi.copyJsonToClipboard(activity, "battery_icon_pack", entry.pack().json);
                    } else if (index == 3) {
                        Runnable remove = () -> {
                            ArrayList<Entry> entries = new ArrayList<>(library.entries);
                            entries.remove(entry);
                            persist(new BatteryIconLibrary(entries, library.selected.equals(entry.id())
                                    ? BatteryIconLibrary.IOS : library.selected));
                        };
                        if (library.selected.equals(entry.id())) {
                            showAlert(new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_delete_pack_title))
                                    .setMessage(I18n.get(R.string.ed_bat_delete_pack_msg))
                                    .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                                    .setPositiveButton(I18n.get(R.string.ed_delete), (a, b) -> remove.run()).create());
                        } else remove.run();
                    }
                }).create();
        showAlert(dialog);
    }

    private String uniqueName(String base) {
        String name = base;
        for (int suffix = 2; library.hasCustomName(name, ""); suffix++) name = base + " " + suffix;
        return name;
    }

    private void rename(Entry entry) {
        EditText name = input(I18n.get(R.string.ed_name_hint), false);
        name.setText(entry.displayName());
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_rename))
                .setView(IconPackLibraryUi.wrapDialogInput(activity, name))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), null).create();
        showAlert(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            if (title.isEmpty() || library.hasCustomName(title, entry.id())) { name.setError(I18n.get(R.string.ed_name_empty_or_exists)); return; }
            try {
                BatteryIconPack pack = BatteryIconPack.parse(new JSONObject(entry.pack().json).put("name", title).toString());
                ArrayList<Entry> entries = new ArrayList<>(library.entries);
                entries.set(entries.indexOf(entry), new Entry(entry.id(), pack));
                persist(new BatteryIconLibrary(entries, library.selected));
                dialog.dismiss();
            } catch (JSONException invalid) { name.setError(invalid.getMessage()); }
        });
    }

    private void pastePack() {
        EditText json = input(I18n.get(R.string.ed_bat_paste_json_hint), true);
        json.setMinLines(6);
        String clipText = IconPackLibraryUi.readClipboardText(activity);
        if (clipText != null) json.setText(clipText);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_bat_paste_pack_title))
                .setView(IconPackLibraryUi.wrapDialogInput(activity, json))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.ed_import_and_edit), null).create();
        showAlert(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                BatteryIconPack pack = BatteryIconPack.parse(json.getText().toString());
                dialog.dismiss();
                edit(new Entry(UUID.randomUUID().toString(), pack), true);
            } catch (IllegalArgumentException invalid) {
                IconPackLibraryUi.showImportError(activity, invalid);
            }
        });
    }

    private void edit(Entry original, boolean duplicate) {
        BatteryIconPack template = original == null ? library.selectedEntry().pack() : original.pack();
        JSONObject source;
        try {
            source = new JSONObject(template.json);
            if (original == null) {
                source.put("textOffsetX", 0).put("textOffsetY", 0);
                template = BatteryIconPack.parse(source.toString());
            }
        }
        catch (JSONException impossible) { throw new IllegalStateException(impossible); }
        String id = original == null || duplicate ? UUID.randomUUID().toString() : original.id();
        Dialog dialog = new Dialog(activity);
        LinearLayout root = page(dialog, original == null || duplicate
                ? I18n.get(R.string.ed_bat_new_pack_title) : I18n.get(R.string.ed_bat_edit_pack_title));
        LinearLayout header = (LinearLayout) root.getChildAt(0);
        ScrollView scroll = new ScrollView(activity);
        LinearLayout content = column();
        content.setPadding(activity.dp(16), activity.dp(16), activity.dp(16), activity.dp(12));
        LinearLayout previewPanel = column();
        previewPanel.setPadding(activity.dp(16), 0, activity.dp(16), 0);
        LinearLayout previewTools = new LinearLayout(activity);
        previewTools.setOrientation(LinearLayout.VERTICAL);
        previewTools.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout previewRow = new LinearLayout(activity);
        previewRow.setGravity(Gravity.CENTER_VERTICAL);
        previewPanel.addView(previewRow);
        LinearLayout previews = new LinearLayout(activity);
        PreviewView light = new PreviewView(activity, false, true);
        PreviewView dark = new PreviewView(activity, true, true);
        light.pack = dark.pack = template;
        previews.addView(light, new LinearLayout.LayoutParams(0, activity.dp(60), 1));
        previews.addView(dark, new LinearLayout.LayoutParams(0, activity.dp(60), 1));
        previewRow.addView(previews, new LinearLayout.LayoutParams(0, activity.dp(60), 1));
        previewRow.addView(previewTools, new LinearLayout.LayoutParams(activity.dp(104), activity.dp(60)));
        LinearLayout levelRow = new LinearLayout(activity);
        levelRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView levelLabel = text("82%", 12);
        levelRow.addView(levelLabel, new LinearLayout.LayoutParams(activity.dp(48), -2));
        SeekBar level = new SeekBar(activity);
        level.setContentDescription(I18n.get(R.string.ed_bat_preview_level_cd));
        activity.styleSeekBar(level);
        level.setMax(100);
        level.setProgress(82);
        level.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean user) {
                light.level = dark.level = value;
                light.invalidate(); dark.invalidate(); levelLabel.setText(value + "%");
            }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        levelRow.addView(level, new LinearLayout.LayoutParams(0, activity.dp(36), 1));
        Switch numbers = new Switch(activity);
        activity.styleSwitch(numbers);
        numbers.setMinHeight(activity.dp(36));
        numbers.setText(I18n.get(R.string.ed_bat_preview_numbers));
        numbers.setTextSize(12);
        numbers.setTextColor(activity.textColor());
        numbers.setSwitchPadding(activity.dp(4));
        numbers.setContentDescription(I18n.get(R.string.ed_bat_preview_numbers_cd));
        numbers.setChecked(true);
        numbers.setOnCheckedChangeListener((button, checked) -> {
            activity.performTapHaptic(button);
            light.showNumbers = dark.showNumbers = checked;
            light.invalidate();
            dark.invalidate();
        });
        levelRow.addView(numbers, new LinearLayout.LayoutParams(-2, activity.dp(36)));
        previewPanel.addView(levelRow);
        Spinner state = spinner(new String[]{
                I18n.get(R.string.ed_bat_state_unplugged),
                I18n.get(R.string.ed_bat_state_plugged),
                I18n.get(R.string.ed_bat_state_charging),
                I18n.get(R.string.ed_bat_state_quick_charging)
        });
        state.setPadding(activity.dp(8), 0, 0, 0);
        state.setContentDescription(I18n.get(R.string.ed_bat_preview_state_cd));
        state.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long itemId) {
                TextView label = (TextView) view;
                label.setTextSize(12);
                label.setSingleLine(true);
                label.setPadding(0, 0, 0, 0);
                light.state = dark.state = position; light.invalidate(); dark.invalidate();
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        previewTools.addView(state, new LinearLayout.LayoutParams(-1, activity.dp(28)));
        root.addView(previewPanel);
        ImageView handle = new ImageView(activity);
        handle.setImageResource(R.drawable.ic_section_expand);
        handle.setImageTintList(ColorStateList.valueOf(activity.subtextColor()));
        handle.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        handle.setPadding(0, activity.dp(2), 0, activity.dp(2));
        handle.setRotation(180);
        handle.setContentDescription(I18n.get(R.string.ed_collapse_preview));
        activity.setTapClickListener(handle, v -> {
            boolean expanded = previewPanel.getVisibility() == View.VISIBLE;
            previewPanel.setVisibility(expanded ? View.GONE : View.VISIBLE);
            handle.setRotation(expanded ? 0 : 180);
            handle.setContentDescription(expanded ? I18n.get(R.string.ed_expand_preview) : I18n.get(R.string.ed_collapse_preview));
        });
        root.addView(handle, new LinearLayout.LayoutParams(-1, activity.dp(16)));
        LinkedHashMap<String, EditText> fields = new LinkedHashMap<>();
        LinkedHashMap<String, SeekBar> styleSliders = new LinkedHashMap<>();
        LinearLayout basic = editorSection(content, I18n.get(R.string.ed_bat_section_basic));
        LinearLayout typography = editorSection(content, I18n.get(R.string.ed_bat_section_typography));
        LinearLayout offsetRow = new LinearLayout(activity);
        LinearLayout styleRow = new LinearLayout(activity);
        LinearLayout alphaRow = new LinearLayout(activity);
        typography.addView(offsetRow, new LinearLayout.LayoutParams(-1, -2));
        typography.addView(styleRow, new LinearLayout.LayoutParams(-1, -2));
        typography.addView(alphaRow, new LinearLayout.LayoutParams(-1, -2));
        String[][] labels = {
                {"name", I18n.get(R.string.ed_name_hint), I18n.get(R.string.ed_name_hint)},
                {"textOffsetX", I18n.get(R.string.ed_bat_field_offset_x), I18n.get(R.string.ed_bat_field_offset_x_cd)},
                {"textOffsetY", I18n.get(R.string.ed_bat_field_offset_y), I18n.get(R.string.ed_bat_field_offset_y_cd)},
                {"textSize", I18n.get(R.string.ed_bat_field_text_size), I18n.get(R.string.ed_bat_field_text_size_cd)},
                {"textOutline", I18n.get(R.string.ed_bat_field_outline), I18n.get(R.string.ed_bat_field_outline_cd)},
                {"textAlpha", I18n.get(R.string.ed_bat_field_alpha), I18n.get(R.string.ed_bat_field_alpha_cd)}
        };
        for (int i = 0; i < labels.length; i++) {
            String[] label = labels[i];
            LinearLayout fieldRow = column();
            fieldRow.setPadding(0, activity.dp(8), 0, 0);
            TextView fieldLabel = text(label[1], i == 0 ? 13 : 11);
            if (i != 0) {
                fieldLabel.setTextColor(activity.subtextColor());
                fieldLabel.setTypeface(null, Typeface.BOLD);
            }
            fieldRow.addView(fieldLabel);
            EditText field = input(label[1], false);
            field.setContentDescription(label[2]);
            field.setMinHeight(activity.dp(48));
            field.setText(source.optString(label[0], label[0].equals("textAlpha") ? "1" : "0"));
            if (!label[0].equals("name")) {
                field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                        | InputType.TYPE_NUMBER_FLAG_SIGNED);
                field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
                field.setSelectAllOnFocus(true);
            }
            if (label[0].equals("name") && (original == null || duplicate)) {
                field.setText(uniqueName(original == null ? I18n.get(R.string.ed_bat_custom_default_name)
                        : library.entries.contains(original) ? I18n.get(R.string.ed_copy_suffix, original.displayName()) : template.name));
            }
            fields.put(label[0], field);
            if (i == 0) {
                fieldRow.addView(field, new LinearLayout.LayoutParams(-1, -2));
                basic.addView(fieldRow, new LinearLayout.LayoutParams(-1, -2));
            } else {
                SeekBar slider = new SeekBar(activity);
                activity.styleSeekBar(slider);
                slider.setContentDescription(label[2]);
                float factor = i == 5 ? 100f : 10f;
                float extent = i == 1 ? template.width : template.height;
                float maximum = switch (i) {
                    case 1, 2 -> extent / 2f;
                    case 3 -> extent * 2f;
                    case 4 -> extent / 5f;
                    default -> 1f;
                };
                int minimum = i <= 2 ? -Math.round(maximum * factor) : i == 3 ? 1 : 0;
                int current = Math.round((float) source.optDouble(label[0], 0) * factor);
                slider.setMin(Math.min(minimum, current));
                slider.setMax(Math.max(Math.round(maximum * factor), current));
                slider.setProgress(current);
                slider.setKeyProgressIncrement(1);
                styleSliders.put(label[0], slider);
                fieldRow.addView(new SliderValueView(activity, slider, field, factor),
                        new LinearLayout.LayoutParams(-1, activity.dp(88)));
                LinearLayout row = i <= 2 ? offsetRow : i <= 4 ? styleRow : alphaRow;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
                if (i == 1 || i == 3) params.rightMargin = activity.dp(12);
                row.addView(fieldRow, params);
            }
        }
        TextView textColorModeLabel = text(I18n.get(R.string.ed_bat_text_color_mode), 13);
        textColorModeLabel.setPadding(0, activity.dp(8), 0, 0);
        typography.addView(textColorModeLabel);
        Spinner textColorMode = spinner(new String[]{
                I18n.get(R.string.ed_bat_text_color_contrast),
                I18n.get(R.string.ed_bat_text_color_tint)
        });
        textColorMode.setContentDescription(I18n.get(R.string.ed_bat_text_color_mode));
        String currentTextColorMode = source.optString("textColorMode", "contrast");
        for (int i = 0; i < TEXT_COLOR_MODES.length; i++) {
            if (TEXT_COLOR_MODES[i].equals(currentTextColorMode)) textColorMode.setSelection(i);
        }
        typography.addView(textColorMode, new LinearLayout.LayoutParams(-1, activity.dp(48)));
        LinearLayout hideTextRow = new LinearLayout(activity);
        hideTextRow.setGravity(Gravity.CENTER_VERTICAL);
        hideTextRow.setPadding(0, activity.dp(6), 0, 0);
        TextView hideTextLabel = text(I18n.get(R.string.ed_bat_hide_text_when_charging), 13);
        hideTextRow.addView(hideTextLabel, new LinearLayout.LayoutParams(0, -2, 1));
        Switch hideTextWhenCharging = new Switch(activity);
        activity.styleSwitch(hideTextWhenCharging);
        hideTextWhenCharging.setMinHeight(activity.dp(44));
        hideTextWhenCharging.setContentDescription(I18n.get(R.string.ed_bat_hide_text_when_charging));
        hideTextWhenCharging.setChecked(source.optBoolean("hideTextWhenCharging", false));
        hideTextRow.addView(hideTextWhenCharging, new LinearLayout.LayoutParams(-2, -2));
        typography.addView(hideTextRow, new LinearLayout.LayoutParams(-1, -2));
        TextView directionLabel = text(I18n.get(R.string.ed_bat_fill_direction), 13);
        directionLabel.setPadding(0, activity.dp(8), 0, 0);
        basic.addView(directionLabel);
        Spinner direction = spinner(new String[]{
                I18n.get(R.string.ed_dir_ltr),
                I18n.get(R.string.ed_dir_rtl),
                I18n.get(R.string.ed_dir_btt),
                I18n.get(R.string.ed_dir_ttb),
                I18n.get(R.string.ed_dir_cw),
                I18n.get(R.string.ed_dir_ccw)
        });
        direction.setContentDescription(I18n.get(R.string.ed_bat_fill_direction));
        for (int i = 0; i < DIRECTIONS.length; i++) if (DIRECTIONS[i].equals(source.optString("fillDirection"))) direction.setSelection(i);
        basic.addView(direction, new LinearLayout.LayoutParams(-1, activity.dp(48)));
        LinearLayout xmlSection = editorSection(content, I18n.get(R.string.ed_bat_section_xml_layers));
        LinearLayout layers = new LinearLayout(activity);
        LinearLayout.LayoutParams layerParams = new LinearLayout.LayoutParams(-1, -2);
        layerParams.setMargins(0, activity.dp(8), 0, activity.dp(8));
        xmlSection.addView(layers, layerParams);
        String[] layerNames = {
                I18n.get(R.string.ed_bat_layer_shell),
                I18n.get(R.string.ed_bat_layer_fill),
                I18n.get(R.string.ed_bat_layer_empty_short),
                I18n.get(R.string.ed_bat_layer_charging),
                I18n.get(R.string.ed_bat_layer_quick_charging)
        };
        LinkedHashMap<String, String> layerXml = new LinkedHashMap<>();
        for (String key : XML_KEYS) layerXml.put(key, source.optString(key, ""));
        RingerVectorXml[] layerVectors = {template.shell, template.fill, template.background,
                template.charging, template.quickCharging};
        String[] boltColorLabels = {
                I18n.get(R.string.ed_bat_bolt_color_auto),
                I18n.get(R.string.ed_bat_bolt_color_original),
                I18n.get(R.string.ed_bat_bolt_color_tint)
        };
        TextView chargingColorModeLabel = text(I18n.get(R.string.ed_bat_charging_color_mode), 13);
        chargingColorModeLabel.setPadding(0, activity.dp(4), 0, 0);
        xmlSection.addView(chargingColorModeLabel);
        Spinner chargingColorMode = spinner(boltColorLabels);
        chargingColorMode.setContentDescription(I18n.get(R.string.ed_bat_charging_color_mode));
        String currentChargingColorMode = source.optString("chargingColorMode", "auto");
        for (int i = 0; i < BOLT_COLOR_MODES.length; i++) {
            if (BOLT_COLOR_MODES[i].equals(currentChargingColorMode)) chargingColorMode.setSelection(i);
        }
        xmlSection.addView(chargingColorMode, new LinearLayout.LayoutParams(-1, activity.dp(48)));
        TextView quickChargingColorModeLabel = text(I18n.get(R.string.ed_bat_quick_charging_color_mode), 13);
        quickChargingColorModeLabel.setPadding(0, activity.dp(4), 0, 0);
        xmlSection.addView(quickChargingColorModeLabel);
        Spinner quickChargingColorMode = spinner(boltColorLabels);
        quickChargingColorMode.setContentDescription(I18n.get(R.string.ed_bat_quick_charging_color_mode));
        String currentQuickChargingColorMode = source.optString("quickChargingColorMode",
                layerXml.get("quickChargingXml").isBlank() ? currentChargingColorMode : "auto");
        for (int i = 0; i < BOLT_COLOR_MODES.length; i++) {
            if (BOLT_COLOR_MODES[i].equals(currentQuickChargingColorMode)) quickChargingColorMode.setSelection(i);
        }
        xmlSection.addView(quickChargingColorMode, new LinearLayout.LayoutParams(-1, activity.dp(48)));
        LinearLayout cutoutRow = column();
        cutoutRow.setPadding(0, activity.dp(8), 0, 0);
        TextView cutoutLabel = text(I18n.get(R.string.ed_bat_field_bolt_cutout), 11);
        cutoutLabel.setTextColor(activity.subtextColor());
        cutoutLabel.setTypeface(null, Typeface.BOLD);
        cutoutRow.addView(cutoutLabel);
        EditText cutoutField = input(I18n.get(R.string.ed_bat_field_bolt_cutout), false);
        cutoutField.setContentDescription(I18n.get(R.string.ed_bat_field_bolt_cutout_cd));
        cutoutField.setMinHeight(activity.dp(48));
        cutoutField.setText(source.optString("boltCutout", "0"));
        cutoutField.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        cutoutField.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        cutoutField.setSelectAllOnFocus(true);
        fields.put("boltCutout", cutoutField);
        SeekBar cutoutSlider = new SeekBar(activity);
        activity.styleSeekBar(cutoutSlider);
        cutoutSlider.setContentDescription(I18n.get(R.string.ed_bat_field_bolt_cutout_cd));
        int currentCutout = Math.round((float) source.optDouble("boltCutout", 0) * 10f);
        cutoutSlider.setMin(0);
        cutoutSlider.setMax(Math.max(Math.round(template.height / 3f * 10f), Math.max(10, currentCutout)));
        cutoutSlider.setProgress(Math.max(0, currentCutout));
        cutoutSlider.setKeyProgressIncrement(1);
        styleSliders.put("boltCutout", cutoutSlider);
        cutoutRow.addView(new SliderValueView(activity, cutoutSlider, cutoutField, 10f),
                new LinearLayout.LayoutParams(-1, activity.dp(88)));
        xmlSection.addView(cutoutRow, new LinearLayout.LayoutParams(-1, -2));
        TextView error = text("", 13);
        error.setTextColor(0xFFD32F2F);
        error.setVisibility(View.GONE);
        content.addView(error);
        LayerPreviewView[] layerPreviews = new LayerPreviewView[XML_KEYS.length];
        Runnable syncLayerColorModes = () -> {
            if (layerPreviews[3] != null) {
                layerPreviews[3].colorMode = toPreviewMode(chargingColorMode.getSelectedItemPosition());
                layerPreviews[3].invalidate();
            }
            if (layerPreviews[4] != null) {
                layerPreviews[4].colorMode = toPreviewMode(quickChargingColorMode.getSelectedItemPosition());
                layerPreviews[4].invalidate();
            }
        };
        Consumer<Boolean> refreshPreview = showErrors -> {
            BatteryIconPack pack = readForm(fields, layerXml, direction, textColorMode,
                    chargingColorMode, quickChargingColorMode, hideTextWhenCharging, id, error, showErrors);
            if (pack == null) return;
            for (Map.Entry<String, SeekBar> control : styleSliders.entrySet()) {
                float value = switch (control.getKey()) {
                    case "textOffsetX" -> pack.textOffsetX;
                    case "textOffsetY" -> pack.textOffsetY;
                    case "textSize" -> pack.textSize;
                    case "textOutline" -> pack.textOutline;
                    case "boltCutout" -> pack.boltCutout;
                    default -> pack.textAlpha;
                };
                int progress = Math.round(value * (control.getKey().equals("textAlpha") ? 100f : 10f));
                SeekBar slider = control.getValue();
                slider.setMin(Math.min(slider.getMin(), progress));
                slider.setMax(Math.max(slider.getMax(), progress));
                slider.setProgress(progress);
                ((SliderValueView) slider.getParent()).positionValue();
            }
            light.pack = dark.pack = pack;
            light.invalidate();
            dark.invalidate();
        };
        for (int index = 0; index < XML_KEYS.length; index++) {
            int layerIndex = index;
            String key = XML_KEYS[index];
            String layerName = layerNames[index];
            LinearLayout card = column();
            card.setPadding(activity.dp(2), activity.dp(2), activity.dp(2), activity.dp(4));
            card.setBackground(activity.roundRect(activity.surfaceColor(), 8));
            card.setContentDescription(index >= 2
                    ? I18n.get(R.string.ed_bat_layer_card_cd_clearable, layerName)
                    : I18n.get(R.string.ed_bat_layer_card_cd, layerName));
            LayerPreviewView preview = new LayerPreviewView(activity, layerIndex == 3
                    ? toPreviewMode(chargingColorMode.getSelectedItemPosition())
                    : layerIndex == 4 ? toPreviewMode(quickChargingColorMode.getSelectedItemPosition())
                    : VectorDrawableEditor.ColorPreviewMode.TINT);
            layerPreviews[layerIndex] = preview;
            preview.vector = layerXml.get(key).isBlank() ? null : layerVectors[index];
            preview.message = preview.vector == null ? I18n.get(R.string.ed_not_set) : null;
            card.addView(preview, new LinearLayout.LayoutParams(-1, activity.dp(72)));
            TextView label = text(layerName, 11);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setAutoSizeTextTypeUniformWithConfiguration(9, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            card.addView(label, new LinearLayout.LayoutParams(-1, activity.dp(24)));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(0, -2, 1);
            cardParams.setMargins(activity.dp(2), 0, activity.dp(2), 0);
            layers.addView(card, cardParams);
            activity.setTapClickListener(card, v -> {
                VectorDrawableEditor.ColorPreviewMode editorMode = layerIndex == 3
                        ? toPreviewMode(chargingColorMode.getSelectedItemPosition())
                        : layerIndex == 4 ? toPreviewMode(quickChargingColorMode.getSelectedItemPosition())
                        : VectorDrawableEditor.ColorPreviewMode.TINT;
                new VectorDrawableEditor(activity).show(
                        layerXml.get(key), I18n.get(R.string.ed_bat_layer_title, layerName),
                        editorMode,
                        (xml, vector, onSaved) -> {
                            layerXml.put(key, xml);
                            preview.vector = vector;
                            preview.message = null;
                            preview.invalidate();
                            onSaved.run();
                            refreshPreview.accept(true);
                            activity.showToast(I18n.get(R.string.ed_bat_layer_updated));
                        }, null);
            });
            if (index >= 2) {
                card.setTooltipText(I18n.get(R.string.ed_bat_layer_long_clear_tip));
                card.setOnLongClickListener(v -> {
                    activity.performTapHaptic(v);
                    showAlert(new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_bat_layer_title, layerName))
                            .setItems(new String[]{I18n.get(R.string.ed_bat_layer_clear)}, (d, which) -> {
                                layerXml.put(key, "");
                                preview.vector = null;
                                preview.message = I18n.get(R.string.ed_not_set);
                                preview.invalidate();
                                refreshPreview.accept(true);
                            }).create());
                    return true;
                });
            }
        }
        for (Map.Entry<String, SeekBar> control : styleSliders.entrySet()) {
            EditText field = fields.get(control.getKey());
            float factor = control.getKey().equals("textAlpha") ? 100f : 10f;
            control.getValue().setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar bar, int progress, boolean user) {
                    ((SliderValueView) bar.getParent()).positionValue();
                    if (!user) return;
                    bar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    field.setText(BigDecimal.valueOf(progress)
                            .divide(BigDecimal.valueOf((int) factor)).stripTrailingZeros().toPlainString());
                    field.setSelection(field.length());
                }
                public void onStartTrackingTouch(SeekBar bar) {
                    ((SliderValueView) bar.getParent()).requestFocus();
                    InputMethodManager keyboard = activity.getSystemService(InputMethodManager.class);
                    keyboard.hideSoftInputFromWindow(field.getWindowToken(), 0);
                }
                public void onStopTrackingTouch(SeekBar bar) { }
            });
            field.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                public void onTextChanged(CharSequence s, int start, int before, int count) { }
                public void afterTextChanged(Editable value) { refreshPreview.accept(false); }
            });
        }
        AdapterView.OnItemSelectedListener previewSelectListener = new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long itemId) {
                syncLayerColorModes.run();
                refreshPreview.accept(false);
            }
            public void onNothingSelected(AdapterView<?> parent) { }
        };
        direction.setOnItemSelectedListener(previewSelectListener);
        textColorMode.setOnItemSelectedListener(previewSelectListener);
        chargingColorMode.setOnItemSelectedListener(previewSelectListener);
        quickChargingColorMode.setOnItemSelectedListener(previewSelectListener);
        hideTextWhenCharging.setOnCheckedChangeListener((button, checked) -> {
            activity.performTapHaptic(button);
            refreshPreview.accept(false);
        });
        addButton(previewTools, I18n.get(R.string.ed_update_preview), () -> refreshPreview.accept(true));
        TextView updatePreview = (TextView) previewTools.getChildAt(1);
        updatePreview.setMinHeight(0);
        updatePreview.setTextSize(12);
        updatePreview.setSingleLine(true);
        updatePreview.setPadding(0, 0, 0, 0);
        updatePreview.setLayoutParams(new LinearLayout.LayoutParams(-1, activity.dp(28)));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView copyJson = IconPackLibraryUi.headerPillButton(activity, I18n.get(R.string.ed_sig_export_json), false, () -> {
            BatteryIconPack pack = readForm(fields, layerXml, direction, textColorMode,
                    chargingColorMode, quickChargingColorMode, hideTextWhenCharging, id, error, true);
            if (pack != null) {
                IconPackLibraryUi.copyJsonToClipboard(activity, "battery_icon_pack", pack.json);
            }
        });
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(-2, activity.dp(36));
        copyLp.setMarginStart(activity.dp(6));
        header.addView(copyJson, copyLp);
        TextView save = IconPackLibraryUi.headerPillButton(activity, I18n.get(R.string.core_action_save), true, () -> {
            BatteryIconPack pack = readForm(fields, layerXml, direction, textColorMode,
                    chargingColorMode, quickChargingColorMode, hideTextWhenCharging, id, error, true);
            if (pack == null) return;
            ArrayList<Entry> entries = new ArrayList<>(library.entries);
            entries.removeIf(entry -> entry.id().equals(id));
            entries.add(new Entry(id, pack));
            persist(new BatteryIconLibrary(entries, library.selected));
            dialog.dismiss();
            activity.showToast(I18n.get(R.string.ed_saved));
        });
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(-2, activity.dp(36));
        saveLp.setMarginStart(activity.dp(6));
        header.addView(save, saveLp);
        showPage(dialog, root);
    }

    private LinearLayout editorSection(LinearLayout parent, String title) {
        LinearLayout section = column();
        section.setPadding(activity.dp(12), activity.dp(12), activity.dp(12), activity.dp(12));
        section.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        TextView heading = text(title, 14);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(activity.primaryColor());
        section.addView(heading);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = activity.dp(16);
        parent.addView(section, params);
        return section;
    }

    private static VectorDrawableEditor.ColorPreviewMode toPreviewMode(int selectedPosition) {
        if (selectedPosition == 1) return VectorDrawableEditor.ColorPreviewMode.FORCE_ORIGINAL;
        if (selectedPosition == 2) return VectorDrawableEditor.ColorPreviewMode.TINT;
        return VectorDrawableEditor.ColorPreviewMode.AUTO_ORIGINAL;
    }

    private BatteryIconPack readForm(Map<String, EditText> fields, Map<String, String> layerXml,
            Spinner direction, Spinner textColorMode, Spinner chargingColorMode,
            Spinner quickChargingColorMode, Switch hideTextWhenCharging, String id,
            TextView error, boolean showErrors) {
        try {
            JSONObject object = new JSONObject().put("version", 2)
                    .put("fillDirection", DIRECTIONS[direction.getSelectedItemPosition()])
                    .put("textColorMode", TEXT_COLOR_MODES[textColorMode.getSelectedItemPosition()])
                    .put("chargingColorMode", BOLT_COLOR_MODES[chargingColorMode.getSelectedItemPosition()])
                    .put("quickChargingColorMode", BOLT_COLOR_MODES[quickChargingColorMode.getSelectedItemPosition()])
                    .put("hideTextWhenCharging", hideTextWhenCharging.isChecked());
            for (Map.Entry<String, EditText> field : fields.entrySet()) {
                String key = field.getKey(), value = field.getValue().getText().toString().trim();
                if (key.equals("name")) object.put(key, value);
                else object.put(key, Double.parseDouble(value));
            }
            for (Map.Entry<String, String> layer : layerXml.entrySet()) {
                object.put(layer.getKey(), layer.getValue());
            }
            BatteryIconPack pack = BatteryIconPack.parse(object.toString());
            if (library.hasCustomName(pack.name, id)) throw new IllegalArgumentException(I18n.get(R.string.ed_pack_name_exists_modify));
            error.setVisibility(View.GONE);
            return pack;
        } catch (JSONException | IllegalArgumentException invalid) {
            if (showErrors) {
                error.setText(invalid.getMessage());
                error.setVisibility(View.VISIBLE);
                error.post(() -> error.requestRectangleOnScreen(new Rect(0, 0, error.getWidth(), error.getHeight()), false));
            }
            return null;
        }
    }

    private void persist(BatteryIconLibrary updated) {
        library = updated;
        activity.prefs().edit().putString(SettingsStore.KEY_BATTERY_ICON_LIBRARY, library.encode()).apply();
        SettingsStore.notifyChanged(activity);
        renderList();
        onChanged.run();
    }

    private void showOnlineLibrary() {
        OnlineIconLibraryDialog.show(activity, OnlineIconLibraryClient.TYPE_BATTERY, I18n.get(R.string.ed_bat_online_title),
                () -> {
                    return library.entries.stream().filter(entry -> !entry.builtIn())
                            .map(entry -> new OnlineIconLibraryDialog.UploadData(
                                    entry.pack().name, entry.pack().json)).toList();
                },
                icon -> {
                    String localId = "online:" + icon.id();
                    if (library.entries.stream().anyMatch(entry -> entry.id().equals(localId))) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_pack_already_downloaded));
                    }
                    BatteryIconPack pack = BatteryIconPack.parse(icon.payload());
                    if (!pack.name.equals(icon.name())) {
                        pack = BatteryIconPack.parse(new JSONObject(pack.json).put("name", icon.name()).toString());
                    }
                    pack = BatteryIconPack.parse(new JSONObject(pack.json)
                            .put("name", uniqueName(pack.name)).toString());
                    ArrayList<Entry> entries = new ArrayList<>(library.entries);
                    entries.add(new Entry(localId, pack));
                    persist(new BatteryIconLibrary(entries, library.selected));
                    return I18n.get(R.string.ed_downloaded_to_local);
                });
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(activity);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(activity);
        view.setText(value); view.setTextSize(size); view.setTextColor(activity.textColor());
        return view;
    }

    private void addButton(LinearLayout row, String title, Runnable action) {
        TextView button = text(title, 14);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(activity.dp(48));
        button.setBackground(activity.roundRect(activity.primaryContainerColor(), 8));
        button.setTextColor(activity.primaryColor());
        activity.setTapClickListener(button, v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        params.setMargins(activity.dp(4), activity.dp(4), activity.dp(4), activity.dp(4));
        row.addView(button, params);
    }

    private EditText input(String hint, boolean multiline) {
        return IconPackLibraryUi.createInput(activity, hint, multiline);
    }

    private LinearLayout page(Dialog dialog, String title) {
        return IconPackLibraryUi.createBasePage(activity, dialog, title);
    }

    private void showPage(Dialog dialog, LinearLayout root) {
        IconPackLibraryUi.showPage(activity, dialog, root);
    }

    private void showAlert(AlertDialog dialog) {
        IconPackLibraryUi.showAlert(activity, dialog);
    }

    private static final class SliderValueView extends FrameLayout {
        private final SeekBar slider;
        private final EditText value;
        private final TextView display;
        private final float factor;

        SliderValueView(MainActivity activity, SeekBar slider, EditText value, float factor) {
            super(activity);
            this.slider = slider;
            this.value = value;
            this.factor = factor;
            setFocusableInTouchMode(true);
            setDescendantFocusability(FOCUS_BEFORE_DESCENDANTS);
            slider.setSplitTrack(false);
            slider.setMinHeight(activity.dp(4));
            slider.setMaxHeight(activity.dp(4));
            GradientDrawable thumb = activity.roundRect(activity.primaryColor(), 8);
            thumb.setSize(activity.dp(16), activity.dp(16));
            slider.setThumb(thumb);
            slider.setThumbOffset(activity.dp(8));
            addView(slider, new FrameLayout.LayoutParams(-1, activity.dp(48), Gravity.BOTTOM));
            value.setTextSize(12);
            value.setTextColor(Color.TRANSPARENT);
            value.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            value.setGravity(Gravity.CENTER);
            value.setMinHeight(0);
            value.setMinWidth(0);
            value.setIncludeFontPadding(false);
            value.setPadding(activity.dp(4), 0, activity.dp(4), 0);
            value.setHint("");
            value.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
            value.setCursorVisible(false);
            addView(value, new FrameLayout.LayoutParams(activity.dp(64), activity.dp(40)));
            display = new TextView(activity);
            display.setTextSize(12);
            display.setTextColor(activity.primaryColor());
            display.setTypeface(value.getTypeface());
            display.setGravity(Gravity.CENTER);
            display.setIncludeFontPadding(false);
            display.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(display, new FrameLayout.LayoutParams(activity.dp(64), activity.dp(40)));
            value.setOnFocusChangeListener((view, focused) -> {
                GradientDrawable background = activity.roundRect(focused
                        ? activity.surfaceColor() : activity.primaryContainerColor(), 16);
                if (focused) background.setStroke(activity.dp(1), activity.primaryColor());
                value.setBackground(background);
                value.setTextColor(focused ? activity.primaryColor() : Color.TRANSPARENT);
                display.setVisibility(focused ? INVISIBLE : VISIBLE);
                value.setCursorVisible(focused);
                if (!focused) positionValue();
            });
            value.setOnEditorActionListener((view, action, event) -> {
                if (action != EditorInfo.IME_ACTION_DONE) return false;
                requestFocus();
                activity.getSystemService(InputMethodManager.class)
                        .hideSoftInputFromWindow(value.getWindowToken(), 0);
                return true;
            });
        }

        @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            super.onLayout(changed, left, top, right, bottom);
            positionValue();
        }

        void positionValue() {
            display.setText(BigDecimal.valueOf(slider.getProgress())
                    .divide(BigDecimal.valueOf((int) factor)).stripTrailingZeros().toPlainString());
            if (value.hasFocus()) return;
            float fraction = (slider.getProgress() - (float) slider.getMin())
                    / (slider.getMax() - (float) slider.getMin());
            if (slider.getLayoutDirection() == LAYOUT_DIRECTION_RTL) fraction = 1 - fraction;
            float center = slider.getLeft() + slider.getPaddingLeft()
                    + fraction * (slider.getWidth() - slider.getPaddingLeft() - slider.getPaddingRight());
            float inset = 2 * getResources().getDisplayMetrics().density;
            float x = Math.max(inset,
                    Math.min(getWidth() - value.getWidth() - inset, center - value.getWidth() / 2f));
            value.setTranslationX(x - value.getLeft());
            display.setTranslationX(x - display.getLeft());
        }
    }

    private static final class LayerPreviewView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private VectorDrawableEditor.ColorPreviewMode colorMode;
        private RingerVectorXml vector;
        private String message;

        LayerPreviewView(Context context, VectorDrawableEditor.ColorPreviewMode colorMode) {
            super(context);
            this.colorMode = colorMode;
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float density = getResources().getDisplayMetrics().density;
            float half = getHeight() / 2f;
            for (int i = 0; i < 2; i++) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(i == 0 ? 0xFFF4F5F6 : 0xFF202124);
                canvas.drawRect(0, i * half, getWidth(), (i + 1) * half, paint);
                int tint = i == 0 ? Color.BLACK : Color.WHITE;
                if (vector != null) {
                    float scale = Math.min((getWidth() - 8 * density) / vector.getViewportWidth(),
                            (half - 8 * density) / vector.getViewportHeight());
                    int saved = canvas.save();
                    canvas.translate((getWidth() - vector.getViewportWidth() * scale) / 2f,
                            i * half + (half - vector.getViewportHeight() * scale) / 2f);
                    canvas.scale(scale, scale);
                    boolean showOriginal = colorMode == VectorDrawableEditor.ColorPreviewMode.FORCE_ORIGINAL
                            || (colorMode == VectorDrawableEditor.ColorPreviewMode.AUTO_ORIGINAL
                            && vector.hasOriginalColors());
                    if (showOriginal) {
                        vector.drawOriginalColors(canvas, paint, 1f);
                    } else {
                        vector.drawRaw(canvas, paint, tint);
                    }
                    canvas.restoreToCount(saved);
                } else if (message != null) {
                    paint.setColor(tint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setTextSize(10 * getResources().getDisplayMetrics().scaledDensity);
                    float width = paint.measureText(message);
                    if (width > getWidth() - 4 * density) {
                        paint.setTextSize(paint.getTextSize() * (getWidth() - 4 * density) / width);
                    }
                    canvas.drawText(message, getWidth() / 2f,
                            i * half + half / 2f - (paint.ascent() + paint.descent()) / 2f, paint);
                }
            }
        }
    }

    static final class PreviewView extends View {
        BatteryIconPack pack = BatteryIconLibrary.defaultPack();
        private final boolean dark, enlarged;
        private final Rect bounds = new Rect();
        private int level = 82, state;
        private boolean showNumbers = true;

        PreviewView(Context context, boolean dark, boolean enlarged) {
            super(context);
            this.dark = dark; this.enlarged = enlarged;
        }

        PreviewView(Context context, BatteryIconPack pack, boolean dark, int state) {
            this(context, dark, true);
            this.pack = pack;
            this.state = state;
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (enlarged) canvas.drawColor(dark ? 0xFF202124 : 0xFFF4F5F6);
            ModuleConfig config = ModuleConfig.load(getContext());
            int tint = enlarged ? (dark ? Color.WHITE : Color.BLACK)
                    : ((MainActivity) getContext()).textColor();
            int textColor = (0.299 * Color.red(tint) + 0.587 * Color.green(tint) + 0.114 * Color.blue(tint)) >= 127.5
                    ? Color.BLACK : Color.WHITE;
            float density = getResources().getDisplayMetrics().density;
            int box = Math.round((enlarged ? 44 : 22) * density);
            int width = BatteryIconPainter.measureWidth(pack, box, state > 0);
            if (width > getWidth() - 8 * density) {
                box = Math.max(1, (int) (box * (getWidth() - 8 * density) / width));
                width = BatteryIconPainter.measureWidth(pack, box, state > 0);
            }
            int top = (getHeight() - box) / 2;
            int left = (getWidth() - width) / 2;
            bounds.set(left, top, left + width, top + box);
            BatteryIconPainter.draw(pack, canvas, bounds, level, state > 0, state > 1, state == 3,
                    tint, textColor, enlarged ? showNumbers : config.batteryLevelTextEnabled,
                    config.batteryInnerTextScalePercent / 100f,
                    SettingsStore.positionOffsetTenthDpToPx(getContext(), config.batteryIconYOffsetTenthDp),
                    SettingsStore.positionOffsetTenthDpToPx(getContext(), config.batteryBoltYOffsetTenthDp),
                    config.batteryHollowEnabled, config.batteryHollowFillFollowsLevel);
        }
    }
}
