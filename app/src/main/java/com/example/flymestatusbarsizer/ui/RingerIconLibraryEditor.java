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
                activity, root, target.title, preview, 38, 38, 6,
                () -> new RingerIconLibraryEditor(activity, target, refreshRef[0]).show());
        refreshRef[0] = () -> {
            Entry entry = RingerIconLibrary.load(activity.prefs(), target).selectedEntry();
            row.valueView.setText(entry == null ? "内置矢量图标" : entry.name());
            Drawable drawable = RingerIconVectorHooks.builtInPreview(activity, target);
            if (entry != null && entry.vector() != null) {
                try {
                    drawable = entry.vector().newDrawable(activity);
                } catch (IllegalArgumentException invalid) {
                    row.valueView.setText("内置矢量图标");
                }
            }
            preview.setImageDrawable(drawable);
            preview.setImageTintList(ColorStateList.valueOf(activity.textColor()));
        };
        refreshRef[0].run();
    }

    private void show() {
        LinearLayout actionBar = IconPackLibraryUi.createActionBar(
                activity, "＋ 新建图标", () -> edit(null, false), null, null);
        IconPackLibraryUi.Page page = IconPackLibraryUi.createLibraryPage(
                activity, target.title + "包", this::showOnlineLibrary, actionBar);
        list = page.list;
        countView = page.countView;
        renderList();
        IconPackLibraryUi.showPage(activity, page.dialog, page.root);
    }

    private void renderList() {
        list.removeAllViews();
        if (countView != null) {
            countView.setText("共 " + (library.entries.size() + 1) + " 个图标");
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
        String displayName = entry == null ? "内置矢量图标" : entry.name();
        String subtitle = invalid ? "代码需要修改" : IconPackLibraryUi.sourceTag(builtIn, id);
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
                builtIn ? null : "编辑",
                builtIn ? null : () -> edit(entry, true),
                onMore);
    }

    private void showMenu(Entry entry) {
        String[] items = new String[]{"复制并编辑", "重命名", "删除"};
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(entry.name())
                .setItems(items, (d, which) -> {
                    switch (items[which]) {
                        case "复制并编辑" -> edit(entry, false);
                        case "重命名" -> rename(entry);
                        case "删除" -> {
                            Runnable remove = () -> {
                                ArrayList<Entry> itemsList = new ArrayList<>(library.entries);
                                itemsList.removeIf(item -> item.id().equals(entry.id()));
                                persist(new RingerIconLibrary(itemsList, library.selected.equals(entry.id()) ? "" : library.selected));
                            };
                            if (library.selected.equals(entry.id())) {
                                AlertDialog confirm = new AlertDialog.Builder(activity).setTitle("删除图标？")
                                        .setMessage("该图标正在使用，删除后恢复内置矢量图标。")
                                        .setNegativeButton("取消", null).setPositiveButton("删除", (a, b) -> remove.run()).create();
                                showAlert(confirm);
                            } else remove.run();
                        }
                    }
                }).create();
        showAlert(dialog);
    }

    private void showBuiltInMenu() {
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("内置矢量图标")
                .setItems(new String[]{"复制并编辑"}, (d, which) -> edit(null, false)).create();
        showAlert(dialog);
    }

    private void rename(Entry entry) {
        EditText input = IconPackLibraryUi.createInput(activity, "名称", false);
        input.setText(entry.name());
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("重命名")
                .setView(IconPackLibraryUi.wrapDialogInput(activity, input))
                .setNegativeButton("取消", null).setPositiveButton("保存", null).create();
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
                original == null ? "新建图标" : original.name(),
                (xml, vector, onSaved) -> showSaveDialog(original, defaultReplace, xml, vector, onSaved),
                this::copyAiPrompt);
    }

    private void showSaveDialog(Entry original, boolean defaultReplace, String xml,
            RingerVectorXml vector, Runnable onSaved) {
        EditText name = IconPackLibraryUi.createInput(activity, "图标名称", false);
        LinearLayout content = IconPackLibraryUi.wrapDialogInput(activity, name);
        RadioGroup mode = new RadioGroup(activity);
        mode.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton copy = new RadioButton(activity);
        copy.setId(View.generateViewId());
        copy.setText("另存新图标");
        copy.setTextColor(activity.textColor());
        RadioButton replace = new RadioButton(activity);
        replace.setId(View.generateViewId());
        replace.setText("替换原图标");
        replace.setTextColor(activity.textColor());
        if (original != null) {
            mode.addView(copy);
            mode.addView(replace);
            mode.check(defaultReplace ? replace.getId() : copy.getId());
            content.addView(mode, PageViewUtils.matchWrapWithTop(activity, 8));
            String copyName = uniqueName(original.name() + " 副本");
            name.setText(defaultReplace ? original.name() : copyName);
            mode.setOnCheckedChangeListener((group, checked) -> {
                name.setText(checked == replace.getId() ? original.name() : copyName);
                name.setError(null);
            });
        }
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("保存图标")
                .setView(content).setNegativeButton("取消", null)
                .setNeutralButton("保存到库", null).setPositiveButton("保存并使用", null).create();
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
                        activity.showToast(use ? "已保存并选用" : "已保存到图标库");
                    });
        }
    }

    private void copyAiPrompt() {
        String prompt = "请基于下面的 Android Vector XML 模板，修改出一个图标。\n"
                + "图标图案描述：【在此输入图案描述，例如："
                + target.title + "】\n\n"
                + "请优先只修改 pathData；如果图案由多个部分组成，可以增加 path，"
                + "但保留 vector 根标签、尺寸和视口设置。\n"
                + "只输出最终的纯 XML 代码，不要 Markdown、代码块标记、前缀、后缀或解释文字。\n"
                + "图形用于状态栏单色显示，不要额外预留安全留白。保持宽高比等比放大并居中，"
                + "让图形较长方向铺满 24×24 视口，外沿到达坐标 0 和 24，不要缩成 18×18 或强行拉伸变形。"
                + "若有描边，以描边外沿为边界，不得超出视口。\n"
                + "请以当前内置图标 XML 为结构和尺寸参考，根据目标图案重新调整路径坐标，充分利用整个视口。\n"
                + "不要使用 SVG、动画、渐变、@color/、?attr/ 或其他外部资源引用。\n\n"
                + "模板：\n"
                + RingerIconLibrary.builtInXml(target);
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(
                android.content.Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Android Vector XML 提示词", prompt));
            activity.showToast("AI 提示词已复制");
        }
    }

    private boolean validateName(EditText input, String name, String ownId) {
        if (name.isEmpty()) { input.setError("请输入图标名称"); input.requestFocus(); return false; }
        if (nameExists(name, ownId)) { input.setError("同名图标已存在，请换一个名称"); input.requestFocus(); return false; }
        return true;
    }

    private boolean nameExists(String name, String ownId) {
        return name.equals("内置矢量图标") || library.entries.stream().anyMatch(entry -> !entry.id().equals(ownId) && entry.name().equals(name));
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
                "在线" + target.title,
                () -> {
                    return library.entries.stream().filter(entry -> !entry.id().startsWith("builtin:"))
                            .map(entry -> new OnlineIconLibraryDialog.UploadData(entry.name(), entry.xml()))
                            .toList();
                },
                icon -> {
                    if (library.entries.stream().anyMatch(entry -> entry.id().equals("online:" + icon.id()))) {
                        throw new IllegalArgumentException("该图标已经下载");
                    }
                    RingerVectorXml vector = RingerVectorXml.parse(icon.payload());
                    String name = uniqueName(icon.name());
                    ArrayList<Entry> entries = new ArrayList<>(library.entries);
                    entries.add(0, new Entry("online:" + icon.id(), name, icon.payload(), vector, null));
                    persist(new RingerIconLibrary(entries, library.selected));
                    return "已下载到本地图标库";
                });
    }

    private String uniqueName(String base) {
        String name = base;
        for (int suffix = 2; nameExists(name, ""); suffix++) name = base + " " + suffix;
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
