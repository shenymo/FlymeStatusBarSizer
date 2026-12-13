package com.example.flymestatusbarsizer.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconLibrary.Entry;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconVectorHooks;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.OnlineIconLibraryClient;

import java.util.ArrayList;
import java.util.UUID;

public final class RingerIconLibraryEditor {
    private final MainActivity activity;
    private final RingerIconLibrary.Target target;
    private final Runnable onChanged;
    private RingerIconLibrary library;
    private LinearLayout list;
    private TextView countView;

    private RingerIconLibraryEditor(MainActivity activity, RingerIconLibrary.Target target,
            Runnable onChanged) {
        this.activity = activity;
        this.target = target;
        this.onChanged = onChanged;
        library = RingerIconLibrary.load(activity.prefs(), target);
    }

    public static void addSettingsRows(MainActivity activity, LinearLayout root) {
        for (RingerIconLibrary.Target target : RingerIconLibrary.Target.values()) {
            addSettingsRow(activity, root, target);
        }
    }

    public static void addSettingsRow(MainActivity activity, LinearLayout root,
            RingerIconLibrary.Target target) {
        ImageView preview = new ImageView(activity);
        Runnable[] refreshRef = new Runnable[1];
        IconPackLibraryUi.SettingsRow row = IconPackLibraryUi.addSettingsRow(
                activity, root, target.title(), preview, 38, 38, 6,
                () -> new RingerIconLibraryEditor(activity, target, refreshRef[0]).show());
        refreshRef[0] = () -> {
            Entry entry = RingerIconLibrary.load(activity.prefs(), target).selectedEntry();
            row.valueView.setText(entry == null ? I18n.get(R.string.ed_builtin_vector_icon) : entry.name());
            Drawable drawable = RingerIconVectorHooks.builtInPreview(activity, target);
            if (entry != null && entry.vector() != null) {
                try {
                    drawable = entry.vector().newDrawable(activity);
                } catch (IllegalArgumentException invalid) {
                    row.valueView.setText(I18n.get(R.string.ed_builtin_vector_icon));
                }
            }
            preview.setImageDrawable(drawable);
            preview.setImageTintList(ColorStateList.valueOf(activity.textColor()));
        };
        refreshRef[0].run();
    }

    private void show() {
        LinearLayout actionBar = IconPackLibraryUi.createActionBar(
                activity, I18n.get(R.string.ed_new_icon_btn), () -> edit(null, false),
                I18n.get(R.string.ed_paste_import), this::pasteIcon);
        IconPackLibraryUi.Page page = IconPackLibraryUi.createLibraryPage(
                activity, I18n.get(R.string.ed_ringer_pack_page_title, target.title()), this::showOnlineLibrary, actionBar);
        list = page.list;
        countView = page.countView;
        renderList();
        IconPackLibraryUi.showPage(activity, page.dialog, page.root);
    }

    private void renderList() {
        list.removeAllViews();
        if (countView != null) {
            countView.setText(I18n.get(R.string.ed_icon_count, library.entries.size() + 1));
        }
        addLibraryRow(null);
        for (Entry entry : library.entries) addLibraryRow(entry);
    }

    private void addLibraryRow(Entry entry) {
        String id = entry == null ? "" : entry.id();
        boolean selected = library.selected.equals(id);
        boolean builtIn = entry == null || entry.id().startsWith("builtin:");
        boolean invalid = entry != null && entry.vector() == null;
        ImageView icon = new ImageView(activity);
        icon.setImageDrawable(drawable(entry));
        icon.setImageTintList(ColorStateList.valueOf(activity.textColor()));
        String displayName = entry == null ? I18n.get(R.string.ed_builtin_vector_icon) : entry.name();
        String subtitle = invalid ? I18n.get(R.string.ed_code_needs_fix) : IconPackLibraryUi.sourceTag(builtIn, id);
        Runnable onMore = null;
        if (entry == null) {
            onMore = this::showBuiltInMenu;
        } else if (!entry.id().startsWith("builtin:")) {
            onMore = () -> showMenu(entry);
        }
        IconPackLibraryUi.addPackCard(
                activity, list, icon, 48, 48, 8,
                displayName, subtitle, invalid, selected,
                () -> {
                    if (invalid) {
                        edit(entry, true);
                        return;
                    }
                    persist(new RingerIconLibrary(library.entries, id));
                },
                builtIn ? null : I18n.get(R.string.core_action_edit),
                builtIn ? null : () -> edit(entry, true),
                onMore);
    }

    private void showMenu(Entry entry) {
        String[] items = new String[]{
                I18n.get(R.string.ed_copy_and_edit),
                I18n.get(R.string.ed_rename),
                I18n.get(R.string.ed_sig_export_json),
                I18n.get(R.string.ed_delete)
        };
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(entry.name())
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        edit(entry, false);
                    } else if (which == 1) {
                        rename(entry);
                    } else if (which == 2) {
                        IconPackLibraryUi.copyJsonToClipboard(activity, "ringer_icon_pack",
                                RingerIconLibrary.encodeEntryJson(entry.name(), entry.xml()));
                    } else if (which == 3) {
                        Runnable remove = () -> {
                            ArrayList<Entry> itemsList = new ArrayList<>(library.entries);
                            itemsList.removeIf(item -> item.id().equals(entry.id()));
                            persist(new RingerIconLibrary(itemsList, library.selected.equals(entry.id()) ? "" : library.selected));
                        };
                        if (library.selected.equals(entry.id())) {
                            AlertDialog confirm = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_delete_icon_title))
                                    .setMessage(I18n.get(R.string.ed_ringer_delete_icon_msg))
                                    .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                                    .setPositiveButton(I18n.get(R.string.ed_delete), (a, b) -> remove.run()).create();
                            showAlert(confirm);
                        } else remove.run();
                    }
                }).create();
        showAlert(dialog);
    }

    private void showBuiltInMenu() {
        String[] items = new String[]{
                I18n.get(R.string.ed_copy_and_edit),
                I18n.get(R.string.ed_sig_export_json)
        };
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_builtin_vector_icon))
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        edit(null, false);
                    } else if (which == 1) {
                        IconPackLibraryUi.copyJsonToClipboard(activity, "ringer_icon_pack",
                                RingerIconLibrary.encodeEntryJson(
                                        I18n.get(R.string.ed_builtin_vector_icon),
                                        RingerIconLibrary.builtInXml(target)));
                    }
                }).create();
        showAlert(dialog);
    }

    private void pasteIcon() {
        String text = IconPackLibraryUi.readClipboardText(activity);
        if (text == null) {
            activity.showToast(I18n.get(R.string.card_clipboard_unavailable));
            return;
        }
        try {
            String id = UUID.randomUUID().toString();
            Entry parsed = RingerIconLibrary.parseEntryJson(
                    id, I18n.get(R.string.ed_custom_vector_icon), text, activity);
            Entry unique = new Entry(id, uniqueName(parsed.name()), parsed.xml(), parsed.vector(), null);
            ArrayList<Entry> entries = new ArrayList<>(library.entries);
            entries.add(0, unique);
            persist(new RingerIconLibrary(entries, library.selected));
            activity.showToast(I18n.get(R.string.ed_saved));
        } catch (IllegalArgumentException invalid) {
            IconPackLibraryUi.showImportError(activity, invalid);
        }
    }

    private void rename(Entry entry) {
        EditText input = IconPackLibraryUi.createInput(activity, I18n.get(R.string.ed_name_hint), false);
        input.setText(entry.name());
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_rename))
                .setView(IconPackLibraryUi.wrapDialogInput(activity, input))
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), null).create();
        showAlert(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (!validateName(input, name, entry.id())) return;
            ArrayList<Entry> items = new ArrayList<>(library.entries);
            items.set(items.indexOf(entry), new Entry(entry.id(), name, entry.xml(), entry.vector(), entry.error()));
            persist(new RingerIconLibrary(items, library.selected));
            dialog.dismiss();
        });
    }

    private void edit(Entry original, boolean defaultReplace) {
        new VectorDrawableEditor(activity).show(
                original == null ? RingerIconLibrary.builtInXml(target) : original.xml(),
                original == null ? I18n.get(R.string.ed_new_icon_title) : original.name(),
                (xml, vector, onSaved) -> showSaveDialog(original, defaultReplace, xml, vector, onSaved),
                this::copyAiPrompt);
    }

    private void showSaveDialog(Entry original, boolean defaultReplace, String xml,
            RingerVectorXml vector, Runnable onSaved) {
        EditText name = IconPackLibraryUi.createInput(activity, I18n.get(R.string.ed_icon_name_hint), false);
        LinearLayout content = IconPackLibraryUi.wrapDialogInput(activity, name);
        RadioGroup mode = new RadioGroup(activity);
        mode.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton copy = new RadioButton(activity);
        copy.setId(View.generateViewId());
        copy.setText(I18n.get(R.string.ed_save_as_new_icon));
        copy.setTextColor(activity.textColor());
        RadioButton replace = new RadioButton(activity);
        replace.setId(View.generateViewId());
        replace.setText(I18n.get(R.string.ed_replace_original_icon));
        replace.setTextColor(activity.textColor());
        if (original != null) {
            mode.addView(copy);
            mode.addView(replace);
            mode.check(defaultReplace ? replace.getId() : copy.getId());
            content.addView(mode, PageViewUtils.matchWrapWithTop(activity, 8));
            String copyName = uniqueName(I18n.get(R.string.ed_copy_suffix, original.name()));
            name.setText(defaultReplace ? original.name() : copyName);
            mode.setOnCheckedChangeListener((group, checked) -> {
                name.setText(checked == replace.getId() ? original.name() : copyName);
                name.setError(null);
            });
        }
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_save_icon_title))
                .setView(content).setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setNeutralButton(I18n.get(R.string.ed_save_to_library), null)
                .setPositiveButton(I18n.get(R.string.ed_save_and_use), null).create();
        showAlert(dialog);
        for (boolean use : new boolean[]{false, true}) {
            dialog.getButton(use ? AlertDialog.BUTTON_POSITIVE : AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener(v -> {
                        boolean replacing = original != null && mode.getCheckedRadioButtonId() == replace.getId();
                        String title = name.getText().toString().trim();
                        if (!validateName(name, title, replacing ? original.id() : "")) return;
                        String id = replacing ? original.id() : UUID.randomUUID().toString();
                        Entry entry = new Entry(id, title, xml, vector, null);
                        ArrayList<Entry> entries = new ArrayList<>(library.entries);
                        if (replacing) entries.set(entries.indexOf(original), entry);
                        else entries.add(0, entry);
                        persist(new RingerIconLibrary(entries, use ? id : library.selected));
                        dialog.dismiss();
                        onSaved.run();
                        activity.showToast(use ? I18n.get(R.string.ed_saved_and_applied) : I18n.get(R.string.ed_saved_to_library));
                    });
        }
    }

    private void copyAiPrompt() {
        String prompt = I18n.get(R.string.ed_ringer_ai_prompt, target.title(), RingerIconLibrary.builtInXml(target));
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(
                android.content.Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(I18n.get(R.string.ed_ai_prompt_clip_label), prompt));
            activity.showToast(I18n.get(R.string.ed_ai_prompt_copied));
        }
    }

    private boolean validateName(EditText input, String name, String ownId) {
        if (name.isEmpty()) { input.setError(I18n.get(R.string.ed_enter_icon_name)); input.requestFocus(); return false; }
        if (library.hasCustomName(name, ownId)) { input.setError(I18n.get(R.string.ed_icon_name_exists)); input.requestFocus(); return false; }
        return true;
    }

    private void persist(RingerIconLibrary updated) {
        library = updated;
        activity.prefs().edit().putString(RingerIconLibrary.key(target), library.encode()).apply();
        SettingsStore.notifyChanged(activity);
        renderList();
        onChanged.run();
    }

    private void showOnlineLibrary() {
        OnlineIconLibraryDialog.show(activity,
                target.onlineType,
                I18n.get(R.string.ed_online_prefix, target.title()),
                () -> {
                    return library.entries.stream().filter(entry -> !entry.id().startsWith("builtin:"))
                            .map(entry -> new OnlineIconLibraryDialog.UploadData(entry.name(), entry.xml()))
                            .toList();
                },
                icon -> {
                    if (library.entries.stream().anyMatch(entry -> entry.id().equals("online:" + icon.id()))) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_icon_already_downloaded));
                    }
                    RingerVectorXml vector = RingerVectorXml.parse(icon.payload());
                    String name = uniqueName(icon.name());
                    ArrayList<Entry> entries = new ArrayList<>(library.entries);
                    entries.add(0, new Entry("online:" + icon.id(), name, icon.payload(), vector, null));
                    persist(new RingerIconLibrary(entries, library.selected));
                    return I18n.get(R.string.ed_downloaded_to_local);
                });
    }

    private String uniqueName(String base) {
        String name = base;
        for (int suffix = 2; library.hasCustomName(name, ""); suffix++) name = base + " " + suffix;
        return name;
    }

    private Drawable drawable(Entry entry) {
        if (entry == null) return RingerIconVectorHooks.builtInPreview(activity, target);
        if (entry.vector() == null) return activity.getDrawable(R.drawable.ic_settings_tune);
        try {
            return entry.vector().newDrawable(activity);
        } catch (IllegalArgumentException invalid) {
            return RingerIconVectorHooks.builtInPreview(activity, target);
        }
    }

    private void showAlert(AlertDialog dialog) {
        IconPackLibraryUi.showAlert(activity, dialog);
    }
}
