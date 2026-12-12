package com.example.flymestatusbarsizer.ui;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.signal.SignalIconLibrary;
import com.example.flymestatusbarsizer.feature.signal.SignalIconPack;
import com.example.flymestatusbarsizer.feature.signal.SignalPreviewPainter;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.OnlineIconLibraryClient;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

public final class SignalIconLibraryEditor {
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final MainActivity activity;
    private final Runnable onChanged;
    private SignalIconLibrary library;
    private LinearLayout packList;
    private TextView packCount;
    private LinearLayout slotList;
    private String editingPackId;
    private TextView enablePackBtn;
    private PreviewView editorLightPreview;
    private PreviewView editorDarkPreview;
    private int previewPrimaryLevel = 3;
    private int previewSecondaryLevel = 2;

    private SignalIconLibraryEditor(MainActivity activity, Runnable onChanged) {
        this.activity = activity;
        this.onChanged = onChanged;
        this.library = SignalIconLibrary.load(activity.prefs());
    }

    public static void addSettingsRow(MainActivity activity, LinearLayout parent,
                                      Runnable onSelectionChanged) {
        PreviewView preview = new PreviewView(activity, null, false, true);
        Runnable[] refreshRef = new Runnable[1];
        IconPackLibraryUi.SettingsRow row = IconPackLibraryUi.addSettingsRow(
                activity, parent, I18n.get(R.string.ed_sig_pack_title), preview, 72, 38, 4,
                () -> new SignalIconLibraryEditor(activity, () -> {
                    refreshRef[0].run();
                    if (onSelectionChanged != null) onSelectionChanged.run();
                }).show());
        refreshRef[0] = () -> {
            SignalIconLibrary.Entry entry = SignalIconLibrary.load(activity.prefs()).selectedEntry();
            row.valueView.setText(entry.displayName());
            preview.setPack(entry.pack());
        };
        refreshRef[0].run();
    }

    public static void createPack(MainActivity activity,
                                  Consumer<SignalIconLibrary.Entry> onCreated) {
        SignalIconLibraryEditor editor = new SignalIconLibraryEditor(activity, () -> {});
        editor.chooseNewPackMode(onCreated);
    }

    private void show() {
        LinearLayout actionBar = IconPackLibraryUi.createActionBar(
                activity, I18n.get(R.string.ed_new_icon_pack_btn),
                () -> chooseNewPackMode(this::showPack),
                I18n.get(R.string.ed_paste_import), this::pastePack);
        IconPackLibraryUi.Page page = IconPackLibraryUi.createLibraryPage(
                activity, I18n.get(R.string.ed_sig_pack_title), this::showOnlineLibrary, actionBar);
        packList = page.list;
        packCount = page.countView;
        renderPacks();
        IconPackLibraryUi.showPage(activity, page.dialog, page.root);
        if (library.error != null) {
            activity.showToast(library.error);
        }
    }

    private void showOnlineLibrary() {
        OnlineIconLibraryDialog.show(activity, OnlineIconLibraryClient.TYPE_SIGNAL,
                I18n.get(R.string.ed_sig_online_title),
                () -> library.entries.stream()
                        .filter(entry -> !entry.builtIn() && entry.pack() != null)
                        .map(entry -> new OnlineIconLibraryDialog.UploadData(
                                entry.pack().name, entry.pack().json))
                        .toList(),
                icon -> {
                    String id = "online:" + icon.id();
                    if (library.entries.stream().anyMatch(entry -> entry.id().equals(id))) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_pack_already_downloaded));
                    }
                    SignalIconPack parsed = SignalIconPack.parse(icon.payload())
                            .withName(uniqueName(icon.name()));
                    persist(library.withPack(id, parsed));
                    return I18n.get(R.string.ed_downloaded_to_local);
                });
    }

    private void renderPacks() {
        if (packList == null) return;
        packList.removeAllViews();
        if (packCount != null) {
            packCount.setText(I18n.get(R.string.ed_pack_count, library.entries.size()));
        }
        for (SignalIconLibrary.Entry entry : library.entries) {
            boolean selected = library.selected.equals(entry.id());
            PreviewView preview = new PreviewView(activity, entry.pack(), false, true);
            String subtitle;
            if (entry.isClassic()) {
                subtitle = I18n.get(R.string.ed_sig_classic_tag);
            } else {
                subtitle = IconPackLibraryUi.sourceTag(entry.builtIn(), entry.id())
                        + " · " + entry.pack().mode.title();
            }
            IconPackLibraryUi.addPackCard(
                    activity, packList, preview, 76, 48, 4,
                    entry.displayName(),
                    subtitle,
                    false, selected,
                    () -> persist(library.withSelection(entry.id())),
                    entry.builtIn() ? null : I18n.get(R.string.core_action_edit),
                    entry.builtIn() ? null : () -> showPack(entry),
                    () -> menu(entry));
        }
    }

    private void menu(SignalIconLibrary.Entry entry) {
        String[] items;
        if (entry.isClassic()) {
            items = new String[]{I18n.get(R.string.ed_sig_copy_to_vector)};
        } else if (entry.builtIn()) {
            items = new String[]{
                    I18n.get(R.string.ed_sig_view_layers),
                    I18n.get(R.string.ed_copy_and_edit),
                    I18n.get(R.string.ed_sig_export_json)
            };
        } else {
            items = new String[]{
                    I18n.get(R.string.ed_copy_and_edit),
                    I18n.get(R.string.ed_rename),
                    I18n.get(R.string.ed_sig_export_json),
                    I18n.get(R.string.ed_delete)
            };
        }
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(entry.displayName())
                .setItems(items, (d, index) -> {
                    if (entry.isClassic()) {
                        SignalIconPack classicTemplate = buildClassicTemplate(
                                uniqueName(I18n.get(R.string.ed_custom_icon_pack)),
                                SignalIconPack.Mode.BARS);
                        nameAndSavePack(classicTemplate, null, false, this::showPack);
                    } else if (entry.builtIn()) {
                        if (index == 0) showPack(entry);
                        else if (index == 1) nameAndSavePack(entry.pack(), null, true, this::showPack);
                        else if (index == 2) copyJsonToClipboard(entry.pack().json);
                    } else {
                        if (index == 0) nameAndSavePack(entry.pack(), null, true, this::showPack);
                        else if (index == 1) nameAndSavePack(entry.pack(), entry.id(), false, ignored -> {});
                        else if (index == 2) copyJsonToClipboard(entry.pack().json);
                        else if (index == 3) confirmDelete(entry);
                    }
                }).create();
        IconPackLibraryUi.showAlert(activity, dialog);
    }

    private void confirmDelete(SignalIconLibrary.Entry entry) {
        if (library.selected.equals(entry.id())) {
            IconPackLibraryUi.showAlert(activity, new AlertDialog.Builder(activity)
                    .setTitle(I18n.get(R.string.ed_delete_pack_title))
                    .setMessage(I18n.get(R.string.ed_sig_delete_pack_msg))
                    .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                    .setPositiveButton(I18n.get(R.string.ed_delete),
                            (a, b) -> persist(library.withoutPack(entry.id())))
                    .create());
        } else {
            persist(library.withoutPack(entry.id()));
        }
    }

    private void chooseNewPackMode(Consumer<SignalIconLibrary.Entry> onCreated) {
        String[] options = {
                I18n.get(R.string.ed_sig_mode_bars_desc),
                I18n.get(R.string.ed_sig_mode_levels_desc)
        };
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(I18n.get(R.string.ed_sig_mode_choose_title))
                .setItems(options, (d, which) -> {
                    SignalIconPack.Mode mode = which == 0
                            ? SignalIconPack.Mode.BARS : SignalIconPack.Mode.LEVELS;
                    SignalIconPack template = buildClassicTemplate(
                            uniqueName(I18n.get(R.string.ed_custom_icon_pack)), mode);
                    nameAndSavePack(template, null, false, onCreated);
                })
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .create();
        IconPackLibraryUi.showAlert(activity, dialog);
    }

    private SignalIconPack buildClassicTemplate(String name, SignalIconPack.Mode mode) {
        int bar1 = SettingsStore.readInt(activity.prefs(),
                SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT);
        int bar2 = SettingsStore.readInt(activity.prefs(),
                SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT);
        int bar3 = SettingsStore.readInt(activity.prefs(),
                SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT);
        int barCorner = SettingsStore.readInt(activity.prefs(),
                SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT);
        int dotCorner = SettingsStore.readInt(activity.prefs(),
                SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT,
                SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT);
        return mode == SignalIconPack.Mode.BARS
                ? SignalIconPack.createClassicVectorTemplate(name, bar1, bar2, bar3, barCorner, dotCorner)
                : SignalIconPack.createDefaultLevelsTemplate(name, bar1, bar2, bar3, barCorner, dotCorner);
    }

    private void nameAndSavePack(SignalIconPack source, String renameId,
                                 boolean appendCopySuffix,
                                 Consumer<SignalIconLibrary.Entry> onSaved) {
        boolean isRename = renameId != null;
        EditText input = IconPackLibraryUi.createInput(activity,
                I18n.get(R.string.ed_pack_name_hint), false);
        String defaultName = isRename
                ? source.name
                : (appendCopySuffix
                ? uniqueName(I18n.get(R.string.ed_copy_suffix, source.name))
                : uniqueName(source.name));
        input.setText(defaultName);
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(isRename
                        ? I18n.get(R.string.ed_rename_pack_title)
                        : I18n.get(R.string.ed_new_pack_title))
                .setView(IconPackLibraryUi.wrapDialogInput(activity, input))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), null)
                .create();
        IconPackLibraryUi.showAlert(activity, dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = input.getText().toString().trim();
            if (title.isEmpty()) {
                input.setError(I18n.get(R.string.ed_enter_pack_name));
                return;
            }
            String id = isRename ? renameId : UUID.randomUUID().toString();
            if (library.hasCustomName(title, id)) {
                input.setError(I18n.get(R.string.ed_pack_name_exists));
                return;
            }
            SignalIconPack updated = source.withName(title);
            persist(library.withPack(id, updated));
            dialog.dismiss();
            onSaved.accept(new SignalIconLibrary.Entry(id, updated));
        });
    }

    private void pastePack() {
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        CharSequence text = clipboard != null && clipboard.hasPrimaryClip()
                && clipboard.getPrimaryClip() != null && clipboard.getPrimaryClip().getItemCount() > 0
                ? clipboard.getPrimaryClip().getItemAt(0).coerceToText(activity) : null;
        if (text == null || text.toString().isBlank()) {
            activity.showToast(I18n.get(R.string.card_clipboard_unavailable));
            return;
        }
        try {
            SignalIconPack parsed = SignalIconPack.parse(text.toString());
            SignalIconPack unique = parsed.withName(uniqueName(parsed.name));
            String id = UUID.randomUUID().toString();
            persist(library.withPack(id, unique));
            activity.showToast(I18n.get(R.string.ed_saved));
            showPack(new SignalIconLibrary.Entry(id, unique));
        } catch (IllegalArgumentException invalid) {
            activity.showToast(invalid.getMessage());
        }
    }

    private void copyJsonToClipboard(String json) {
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("signal_icon_pack", json));
            activity.showToast(I18n.get(R.string.ed_sig_export_copied));
        }
    }

    private String uniqueName(String base) {
        String name = base;
        for (int suffix = 2; library.hasCustomName(name, ""); suffix++) {
            name = base + " " + suffix;
        }
        return name;
    }

    private void showPack(SignalIconLibrary.Entry entry) {
        if (entry.isClassic() || entry.pack() == null) return;
        editingPackId = entry.id();
        Dialog dialog = new Dialog(activity);
        LinearLayout root = IconPackLibraryUi.createBasePage(activity, dialog, entry.displayName());
        LinearLayout header = (LinearLayout) root.getChildAt(0);

        TextView copyBtn = IconPackLibraryUi.headerPillButton(activity,
                I18n.get(R.string.ed_sig_export_json), false,
                () -> {
                    SignalIconLibrary.Entry current = library.entry(editingPackId);
                    if (current.pack() != null) copyJsonToClipboard(current.pack().json);
                });
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(-2, activity.dp(36));
        copyLp.setMarginStart(activity.dp(6));
        header.addView(copyBtn, copyLp);

        enablePackBtn = IconPackLibraryUi.headerPillButton(activity, "", true,
                () -> persist(library.withSelection(editingPackId)));
        LinearLayout.LayoutParams enableLp = new LinearLayout.LayoutParams(-2, activity.dp(36));
        enableLp.setMarginStart(activity.dp(6));
        header.addView(enablePackBtn, enableLp);

        if (entry.builtIn()) {
            LinearLayout banner = IconPackLibraryUi.createInfoBanner(
                    activity, I18n.get(R.string.ed_sig_builtin_banner),
                    I18n.get(R.string.ed_copy_and_edit),
                    () -> nameAndSavePack(entry.pack(), null, true, created -> {
                        dialog.dismiss();
                        showPack(created);
                    }));
            LinearLayout.LayoutParams bannerLp = PageViewUtils.matchWrap();
            bannerLp.setMargins(activity.dp(16), activity.dp(4), activity.dp(16), activity.dp(6));
            root.addView(banner, bannerLp);
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setClipToPadding(false);
        LinearLayout body = IconPackLibraryUi.column(activity);
        body.setPadding(activity.dp(16), activity.dp(8), activity.dp(16), activity.dp(28));

        body.addView(buildPreviewCard(entry), PageViewUtils.matchWrap());

        slotList = IconPackLibraryUi.column(activity);
        LinearLayout.LayoutParams slotListLp = PageViewUtils.matchWrapWithTop(activity, 12);
        body.addView(slotList, slotListLp);

        renderPackDetail();
        scroll.addView(body, PageViewUtils.matchWrap());
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog.setOnDismissListener(ignored -> {
            slotList = null;
            editingPackId = null;
            enablePackBtn = null;
            editorLightPreview = null;
            editorDarkPreview = null;
        });
        IconPackLibraryUi.showPage(activity, dialog, root);
    }

    private View buildPreviewCard(SignalIconLibrary.Entry entry) {
        LinearLayout card = IconPackLibraryUi.column(activity);
        card.setBackground(activity.roundRect(activity.surfaceSoftColor(), 16));
        card.setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12));

        LinearLayout previewRow = new LinearLayout(activity);
        previewRow.setOrientation(LinearLayout.HORIZONTAL);
        editorLightPreview = new PreviewView(activity, entry.pack(), false, false);
        editorDarkPreview = new PreviewView(activity, entry.pack(), true, false);
        editorLightPreview.setLevels(previewPrimaryLevel, previewSecondaryLevel);
        editorDarkPreview.setLevels(previewPrimaryLevel, previewSecondaryLevel);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, activity.dp(58), 1f);
        lp1.setMarginEnd(activity.dp(8));
        previewRow.addView(editorLightPreview, lp1);
        previewRow.addView(editorDarkPreview, new LinearLayout.LayoutParams(0, activity.dp(58), 1f));
        card.addView(previewRow, PageViewUtils.matchWrap());

        card.addView(buildLevelSlider(true), PageViewUtils.matchWrapWithTop(activity, 10));
        card.addView(buildLevelSlider(false), PageViewUtils.matchWrapWithTop(activity, 4));

        if (!entry.builtIn() && entry.pack() != null
                && entry.pack().mode == SignalIconPack.Mode.BARS) {
            card.addView(buildInactiveAlphaSlider(entry.pack().inactiveAlpha),
                    PageViewUtils.matchWrapWithTop(activity, 8));
        }
        return card;
    }

    private View buildLevelSlider(boolean primary) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(activity);
        label.setTextSize(12);
        label.setTextColor(activity.subtextColor());
        int init = primary ? previewPrimaryLevel : previewSecondaryLevel;
        label.setText(I18n.get(primary
                ? R.string.ed_sig_preview_primary : R.string.ed_sig_preview_secondary, init));
        row.addView(label, new LinearLayout.LayoutParams(activity.dp(106), -2));

        SeekBar bar = new SeekBar(activity);
        bar.setMax(4);
        bar.setProgress(init);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (primary) previewPrimaryLevel = progress;
                else previewSecondaryLevel = progress;
                label.setText(I18n.get(primary
                        ? R.string.ed_sig_preview_primary : R.string.ed_sig_preview_secondary, progress));
                if (editorLightPreview != null) {
                    editorLightPreview.setLevels(previewPrimaryLevel, previewSecondaryLevel);
                }
                if (editorDarkPreview != null) {
                    editorDarkPreview.setLevels(previewPrimaryLevel, previewSecondaryLevel);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private View buildInactiveAlphaSlider(float initialAlpha) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int initPct = Math.round(initialAlpha * 100f);
        TextView label = new TextView(activity);
        label.setTextSize(12);
        label.setTextColor(activity.subtextColor());
        label.setText(I18n.get(R.string.ed_sig_inactive_alpha) + " " + initPct + "%");
        row.addView(label, new LinearLayout.LayoutParams(activity.dp(136), -2));

        SeekBar bar = new SeekBar(activity);
        bar.setMax(100);
        bar.setProgress(initPct);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(I18n.get(R.string.ed_sig_inactive_alpha) + " " + progress + "%");
                if (fromUser && editingPackId != null) {
                    SignalIconLibrary.Entry current = library.entry(editingPackId);
                    if (!current.builtIn() && current.pack() != null) {
                        SignalIconPack previewPack = current.pack().withInactiveAlpha(progress / 100f);
                        if (editorLightPreview != null) editorLightPreview.setPack(previewPack);
                        if (editorDarkPreview != null) editorDarkPreview.setPack(previewPack);
                    }
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                SignalIconLibrary.Entry current = library.entry(editingPackId);
                if (current.builtIn() || current.pack() == null) return;
                SignalIconPack updated = current.pack().withInactiveAlpha(seekBar.getProgress() / 100f);
                persist(library.withPack(current.id(), updated));
            }
        });
        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private void renderPackDetail() {
        if (slotList == null || editingPackId == null) return;
        SignalIconLibrary.Entry entry = library.entry(editingPackId);
        if (entry.pack() == null) return;
        SignalIconPack pack = entry.pack();

        if (editorLightPreview != null) editorLightPreview.setPack(pack);
        if (editorDarkPreview != null) editorDarkPreview.setPack(pack);

        boolean selected = library.selected.equals(entry.id());
        if (enablePackBtn != null) {
            enablePackBtn.setText(selected ? I18n.get(R.string.ed_in_use) : I18n.get(R.string.ed_enable));
            enablePackBtn.setEnabled(!selected);
            enablePackBtn.setAlpha(selected ? 0.72f : 1f);
            IconPackLibraryUi.applyHeaderPillStyle(activity, enablePackBtn, !selected);
        }

        slotList.removeAllViews();
        List<SignalIconPack.Slot> slots = SignalIconPack.Slot.forMode(pack.mode);
        boolean addedSingleHeader = false;
        boolean addedDualHeader = false;
        for (SignalIconPack.Slot slot : slots) {
            if (!slot.dual && !addedSingleHeader) {
                addSectionTitle(slotList, I18n.get(R.string.ed_sig_section_single));
                addedSingleHeader = true;
            } else if (slot.dual && !addedDualHeader) {
                addSectionTitle(slotList, I18n.get(R.string.ed_sig_section_dual));
                addedDualHeader = true;
            }
            slotList.addView(buildSlotRow(entry, slot), PageViewUtils.matchWrap());
        }
    }

    private void addSectionTitle(LinearLayout parent, String text) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setTypeface(MEDIUM);
        tv.setTextColor(activity.subtextColor());
        tv.setPadding(activity.dp(4), activity.dp(8), activity.dp(4), activity.dp(6));
        parent.addView(tv, PageViewUtils.matchWrap());
    }

    private View buildSlotRow(SignalIconLibrary.Entry entry, SignalIconPack.Slot slot) {
        SignalIconPack pack = entry.pack();
        RingerVectorXml vector = pack.getSlotVector(slot);
        String xml = pack.getSlotXml(slot);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(activity.dp(60));
        row.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        row.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));

        ImageView icon = new ImageView(activity);
        if (vector != null) {
            icon.setImageDrawable(vector.newDrawable(activity));
            icon.setImageTintList(ColorStateList.valueOf(activity.textColor()));
        }
        row.addView(IconPackLibraryUi.previewContainer(activity, icon, 6, false, 10),
                new LinearLayout.LayoutParams(activity.dp(46), activity.dp(36)));

        LinearLayout labels = IconPackLibraryUi.column(activity);
        TextView title = new TextView(activity);
        title.setText(slot.title());
        title.setTextSize(14);
        title.setTypeface(MEDIUM);
        title.setTextColor(activity.textColor());
        labels.addView(title);

        TextView sub = new TextView(activity);
        sub.setText(entry.builtIn()
                ? I18n.get(R.string.ed_sig_slot_builtin)
                : (vector != null ? I18n.get(R.string.ed_sig_slot_configured)
                : I18n.get(R.string.ed_sig_slot_empty)));
        sub.setTextSize(12);
        sub.setTextColor(activity.subtextColor());
        labels.addView(sub, PageViewUtils.matchWrapWithTop(activity, 2));

        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(0, -2, 1f);
        labelLp.setMarginStart(activity.dp(12));
        labelLp.setMarginEnd(activity.dp(8));
        row.addView(labels, labelLp);

        if (!entry.builtIn()) {
            if (slot.optional && vector != null) {
                TextView clearBtn = new TextView(activity);
                clearBtn.setText(I18n.get(R.string.ed_sig_clear_optional));
                clearBtn.setTextSize(12);
                clearBtn.setTypeface(MEDIUM);
                clearBtn.setTextColor(activity.errorColor());
                clearBtn.setPadding(activity.dp(10), activity.dp(6), activity.dp(10), activity.dp(6));
                activity.setTapClickListener(clearBtn, v -> {
                    try {
                        SignalIconLibrary.Entry current = library.entry(entry.id());
                        if (current.builtIn() || current.pack() == null) return;
                        SignalIconPack updated = current.pack().withUpdatedSlot(slot, "");
                        persist(library.withPack(entry.id(), updated));
                    } catch (IllegalArgumentException err) {
                        activity.showToast(err.getMessage());
                    }
                });
                row.addView(clearBtn, new LinearLayout.LayoutParams(-2, -2));
            }
            ImageView chevron = new ImageView(activity);
            chevron.setImageResource(R.drawable.ic_settings_chevron);
            chevron.setImageTintList(ColorStateList.valueOf(activity.subtextColor()));
            chevron.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            row.addView(chevron, new LinearLayout.LayoutParams(activity.dp(20), activity.dp(20)));

            String initialXml = xml != null && !xml.isBlank()
                    ? xml : defaultBlankXmlForSlot(pack, slot);
            activity.setTapClickListener(row, v -> new VectorDrawableEditor(activity).show(
                    initialXml, entry.displayName() + " · " + slot.title(),
                    (editedXml, editedVector, onSaved) -> {
                        try {
                            SignalIconLibrary.Entry current = library.entry(entry.id());
                            if (current.builtIn() || current.pack() == null) return;
                            SignalIconPack updated = current.pack()
                                    .withUpdatedSlot(slot, editedXml);
                            persist(library.withPack(entry.id(), updated));
                            onSaved.run();
                            activity.showToast(I18n.get(R.string.ed_saved));
                        } catch (IllegalArgumentException err) {
                            activity.showToast(err.getMessage());
                        }
                    }, null));
        }

        LinearLayout wrapper = IconPackLibraryUi.column(activity);
        LinearLayout.LayoutParams rowLp = PageViewUtils.matchWrap();
        rowLp.bottomMargin = activity.dp(8);
        wrapper.addView(row, rowLp);
        return wrapper;
    }

    private static String defaultBlankXmlForSlot(SignalIconPack pack, SignalIconPack.Slot slot) {
        float w = slot.dual ? pack.dualWidth : pack.singleWidth;
        float h = slot.dual ? pack.dualHeight : pack.singleHeight;
        float left = w * 0.25f;
        float top = h * 0.25f;
        float right = w * 0.75f;
        float bottom = h * 0.75f;
        return String.format(Locale.US,
                "<vector xmlns:android=\"http://schemas.android.com/apk/res/android\" "
                        + "android:width=\"%.2fdp\" android:height=\"%.2fdp\" "
                        + "android:viewportWidth=\"%.2f\" android:viewportHeight=\"%.2f\">"
                        + "<path android:fillColor=\"#FFFFFFFF\" "
                        + "android:pathData=\"M%.2f,%.2fH%.2fV%.2fH%.2fZ\"/>"
                        + "</vector>",
                w, h, w, h, left, top, right, bottom, left);
    }

    private void persist(SignalIconLibrary updated) {
        library = updated;
        activity.prefs().edit()
                .putString(SettingsStore.KEY_SIGNAL_ICON_LIBRARY, library.encode())
                .apply();
        SettingsStore.notifyChanged(activity);
        renderPackDetail();
        renderPacks();
        onChanged.run();
    }

    public static final class PreviewView extends View {
        private SignalIconPack pack;
        private final boolean darkBackground;
        private final boolean compact;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Rect singleRect = new Rect();
        private final Rect dualRect = new Rect();
        private int primaryLevel = 3;
        private int secondaryLevel = 2;
        private boolean singleOnly;
        private boolean dualOnly;
        private final ModuleConfig classicStyle = new ModuleConfig();
        private final SharedPreferences prefs;
        private final SharedPreferences.OnSharedPreferenceChangeListener prefsListener = (sp, key) -> {
            if (SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT.equals(key)
                    || SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT.equals(key)
                    || SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT.equals(key)
                    || SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT.equals(key)
                    || SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT.equals(key)) {
                reloadClassicStyle();
                if (pack == null) {
                    invalidate();
                }
            }
        };

        public PreviewView(Context context, SignalIconPack pack, boolean darkBackground, boolean compact) {
            super(context);
            this.pack = pack;
            this.darkBackground = darkBackground;
            this.compact = compact;
            this.prefs = context instanceof MainActivity act ? act.prefs() : null;
            reloadClassicStyle();
        }

        private void reloadClassicStyle() {
            if (prefs == null) return;
            classicStyle.signalBar1HeightPercent = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIGNAL_BAR1_HEIGHT_PERCENT,
                    SettingsStore.DEFAULT_SIGNAL_BAR1_HEIGHT_PERCENT);
            classicStyle.signalBar2HeightPercent = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIGNAL_BAR2_HEIGHT_PERCENT,
                    SettingsStore.DEFAULT_SIGNAL_BAR2_HEIGHT_PERCENT);
            classicStyle.signalBar3HeightPercent = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIGNAL_BAR3_HEIGHT_PERCENT,
                    SettingsStore.DEFAULT_SIGNAL_BAR3_HEIGHT_PERCENT);
            classicStyle.signalBarCornerRadiusPercent = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIGNAL_BAR_CORNER_RADIUS_PERCENT,
                    SettingsStore.DEFAULT_SIGNAL_BAR_CORNER_RADIUS_PERCENT);
            classicStyle.signalDotCornerRadiusPercent = SettingsStore.readInt(prefs,
                    SettingsStore.KEY_SIGNAL_DOT_CORNER_RADIUS_PERCENT,
                    SettingsStore.DEFAULT_SIGNAL_DOT_CORNER_RADIUS_PERCENT);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (prefs != null) {
                prefs.registerOnSharedPreferenceChangeListener(prefsListener);
                reloadClassicStyle();
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            if (prefs != null) {
                prefs.unregisterOnSharedPreferenceChangeListener(prefsListener);
            }
            super.onDetachedFromWindow();
        }

        public void setPack(SignalIconPack pack) {
            this.pack = pack;
            invalidate();
        }

        public void setLevels(int primary, int secondary) {
            this.primaryLevel = primary;
            this.secondaryLevel = secondary;
            invalidate();
        }

        public void setSingleOnly(int level) {
            this.singleOnly = true;
            this.dualOnly = false;
            this.primaryLevel = level;
            invalidate();
        }

        public void setDualOnly(int primary, int secondary) {
            this.singleOnly = false;
            this.dualOnly = true;
            this.primaryLevel = primary;
            this.secondaryLevel = secondary;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float density = getResources().getDisplayMetrics().density;
            if (!compact) {
                bgPaint.setColor(darkBackground ? Color.rgb(24, 26, 30) : Color.rgb(240, 242, 247));
                float r = 12f * density;
                canvas.drawRoundRect(0, 0, w, h, r, r, bgPaint);
            }

            if (pack == null && prefs != null) {
                SignalPreviewPainter.configureStyle(classicStyle);
            }

            int tint;
            if (!compact) {
                tint = darkBackground ? Color.WHITE : Color.rgb(28, 27, 31);
            } else if (getContext() instanceof MainActivity act) {
                tint = act.textColor();
            } else {
                tint = Color.rgb(28, 27, 31);
            }

            int padX = compact ? 0 : Math.round(8f * density);
            int availW = Math.max(1, w - padX * 2);

            if (singleOnly) {
                singleRect.set(padX, 0, padX + availW, h);
                SignalPreviewPainter.drawSingleSim(canvas, singleRect, tint, null,
                        SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE, primaryLevel,
                        0f, 0f, null, pack);
                return;
            }
            if (dualOnly) {
                dualRect.set(padX, 0, padX + availW, h);
                SignalPreviewPainter.drawMergedDualSim(canvas, dualRect, tint, null,
                        SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE, primaryLevel, secondaryLevel,
                        0f, 0f, null, pack);
                return;
            }

            int gap = Math.round((compact ? 4f : 12f) * density);
            int slotW = Math.max(1, (availW - gap) / 2);

            singleRect.set(padX, 0, padX + slotW, h);
            dualRect.set(padX + slotW + gap, 0, padX + availW, h);
            SignalPreviewPainter.drawSingleSim(canvas, singleRect, tint, null,
                    SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE, primaryLevel,
                    0f, 0f, null, pack);
            SignalPreviewPainter.drawMergedDualSim(canvas, dualRect, tint, null,
                    SignalPreviewPainter.MOBILE_TYPE_BADGE_NONE, primaryLevel, secondaryLevel,
                    0f, 0f, null, pack);
        }
    }
}
