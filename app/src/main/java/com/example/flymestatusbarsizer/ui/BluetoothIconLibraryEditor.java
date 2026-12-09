package com.example.flymestatusbarsizer.ui;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.statusbar.BluetoothIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.BluetoothIconState;
import com.example.flymestatusbarsizer.util.OnlineIconLibraryClient;

import java.util.function.Consumer;
import java.util.UUID;

public final class BluetoothIconLibraryEditor {
    private final MainActivity activity;
    private final Runnable onChanged;
    private BluetoothIconLibrary library;
    private LinearLayout packList;
    private TextView packCount;
    private LinearLayout stateList;
    private String editingPack;
    private TextView enablePack;

    private BluetoothIconLibraryEditor(MainActivity activity, Runnable onChanged) {
        this.activity = activity;
        this.onChanged = onChanged;
        library = BluetoothIconLibrary.load(activity.prefs(), activity);
    }

    public static void addSettingsRows(MainActivity activity, LinearLayout root) {
        ImageView preview = new ImageView(activity);
        Runnable[] refreshRef = new Runnable[1];
        IconPackLibraryUi.SettingsRow row = IconPackLibraryUi.addSettingsRow(
                activity, root, "蓝牙图标包", preview, 38, 38, 6,
                () -> new BluetoothIconLibraryEditor(activity, refreshRef[0]).show());
        refreshRef[0] = () -> {
            BluetoothIconLibrary current = BluetoothIconLibrary.load(activity.prefs(), activity);
            preview.setImageDrawable(current.newDrawable(activity, BluetoothIconState.CONNECTED));
            preview.setImageTintList(ColorStateList.valueOf(activity.textColor()));
            row.valueView.setText(current.selectedPack().name());
        };
        refreshRef[0].run();
    }

    public static void createPack(MainActivity activity, Consumer<BluetoothIconLibrary.Pack> onCreated) {
        BluetoothIconLibraryEditor editor = new BluetoothIconLibraryEditor(activity, () -> {});
        editor.namePack(BluetoothIconLibrary.defaults().selectedPack(), true, onCreated);
    }

    private void show() {
        LinearLayout actionBar = IconPackLibraryUi.createActionBar(
                activity, "＋ 新建图标包",
                () -> namePack(BluetoothIconLibrary.defaults().selectedPack(), true, this::showPack),
                null, null);
        IconPackLibraryUi.Page page = IconPackLibraryUi.createLibraryPage(
                activity, "蓝牙图标包", this::showOnlineLibrary, actionBar);
        packList = page.list;
        packCount = page.countView;
        renderPacks();
        IconPackLibraryUi.showPage(activity, page.dialog, page.root);
    }

    private void showOnlineLibrary() {
        OnlineIconLibraryDialog.show(activity, OnlineIconLibraryClient.TYPE_BLUETOOTH, "在线蓝牙图标包",
                () -> library.packs().stream().filter(pack -> !pack.builtIn())
                        .map(pack -> new OnlineIconLibraryDialog.UploadData(pack.name(), pack.encodeOnline()))
                        .toList(),
                icon -> {
                    String id = "online:" + icon.id();
                    if (library.packs().stream().anyMatch(pack -> pack.id().equals(id))) {
                        throw new IllegalArgumentException("该图标包已经下载");
                    }
                    BluetoothIconLibrary.Pack pack = BluetoothIconLibrary.parseOnlinePack(
                            activity, id, uniqueName(icon.name()), icon.payload());
                    persist(library.withPack(pack));
                    return "已下载到本地图标库";
                });
    }

    private void renderPacks() {
        packList.removeAllViews();
        if (packCount != null) {
            packCount.setText("共 " + library.packs().size() + " 个图标包");
        }
        for (BluetoothIconLibrary.Pack pack : library.packs()) {
            boolean selected = library.selectedId().equals(pack.id());
            ImageView icon = previewImage(activity, pack.newDrawable(activity, BluetoothIconState.CONNECTED));
            IconPackLibraryUi.addPackCard(
                    activity, packList, icon, 48, 48, 8,
                    pack.name(),
                    IconPackLibraryUi.sourceTag(pack.builtIn(), pack.id()),
                    false, selected,
                    () -> persist(library.withSelection(pack.id())),
                    pack.builtIn() ? null : "编辑",
                    pack.builtIn() ? null : () -> showPack(pack),
                    () -> menu(pack));
        }
    }

    private void menu(BluetoothIconLibrary.Pack pack) {
        String[] items = pack.builtIn() ? new String[]{"查看各状态图标", "复制并编辑"}
                : new String[]{"复制并编辑", "重命名", "删除"};
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(pack.name())
                .setItems(items, (d, index) -> {
                    switch (items[index]) {
                        case "查看各状态图标" -> showPack(pack);
                        case "复制并编辑" -> namePack(pack, true, this::showPack);
                        case "重命名" -> namePack(pack, false, ignored -> {});
                        case "删除" -> {
                            if (library.selectedId().equals(pack.id())) {
                                showAlert(new AlertDialog.Builder(activity).setTitle("删除图标包？")
                                        .setMessage("删除后使用内置图标包。")
                                        .setNegativeButton("取消", null)
                                        .setPositiveButton("删除", (a, b) -> persist(library.withoutPack(pack.id()))).create());
                            } else persist(library.withoutPack(pack.id()));
                        }
                    }
                }).create();
        showAlert(dialog);
    }

    private void namePack(BluetoothIconLibrary.Pack source, boolean copy,
            Consumer<BluetoothIconLibrary.Pack> onSaved) {
        EditText name = IconPackLibraryUi.createInput(activity, "图标包名称", false);
        String base = copy ? source.builtIn() ? "自定义图标包" : source.name() + " 副本" : source.name();
        name.setText(copy ? uniqueName(base) : base);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(copy ? "新建图标包" : "重命名图标包")
                .setView(IconPackLibraryUi.wrapDialogInput(activity, name))
                .setNegativeButton("取消", null).setPositiveButton("保存", null).create();
        showAlert(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            if (title.isEmpty()) { name.setError("请输入图标包名称"); return; }
            String id = copy ? UUID.randomUUID().toString() : source.id();
            if (nameExists(title, id)) { name.setError("同名图标包已存在"); return; }
            BluetoothIconLibrary.Pack pack = new BluetoothIconLibrary.Pack(id, title, source.icons());
            persist(library.withPack(pack));
            dialog.dismiss();
            onSaved.accept(pack);
        });
    }

    private boolean nameExists(String name, String ownId) {
        return library.packs().stream().anyMatch(pack -> !pack.id().equals(ownId) && pack.name().equals(name));
    }

    private String uniqueName(String base) {
        String name = base;
        for (int suffix = 2; nameExists(name, ""); suffix++) name = base + " " + suffix;
        return name;
    }

    private void showPack(BluetoothIconLibrary.Pack pack) {
        editingPack = pack.id();
        Dialog dialog = new Dialog(activity);
        LinearLayout root = IconPackLibraryUi.createBasePage(activity, dialog, pack.name());
        enablePack = IconPackLibraryUi.headerPillButton(activity, "", true,
                () -> persist(library.withSelection(pack.id())));
        LinearLayout.LayoutParams enableLp = new LinearLayout.LayoutParams(-2, activity.dp(36));
        enableLp.setMarginStart(activity.dp(8));
        ((LinearLayout) root.getChildAt(0)).addView(enablePack, enableLp);
        if (pack.builtIn()) {
            LinearLayout banner = IconPackLibraryUi.createInfoBanner(
                    activity, "内置图标包仅支持查看，复制后即可自定义每个状态的图标。",
                    "复制并编辑", () -> namePack(pack, true, created -> {
                        dialog.dismiss();
                        showPack(created);
                    }));
            LinearLayout.LayoutParams bannerLp = PageViewUtils.matchWrap();
            bannerLp.setMargins(activity.dp(16), activity.dp(4), activity.dp(16), activity.dp(6));
            root.addView(banner, bannerLp);
        }
        ScrollView scroll = new ScrollView(activity);
        scroll.setClipToPadding(false);
        stateList = IconPackLibraryUi.column(activity);
        stateList.setPadding(activity.dp(16), activity.dp(8), activity.dp(16), activity.dp(28));
        renderStates();
        scroll.addView(stateList);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog.setOnDismissListener(ignored -> { stateList = null; editingPack = null; enablePack = null; });
        IconPackLibraryUi.showPage(activity, dialog, root);
    }

    private void renderStates() {
        stateList.removeAllViews();
        BluetoothIconLibrary.Pack pack = library.pack(editingPack);
        boolean selected = library.selectedId().equals(pack.id());
        enablePack.setText(selected ? "使用中" : "启用");
        enablePack.setEnabled(!selected);
        enablePack.setAlpha(selected ? 0.72f : 1f);
        IconPackLibraryUi.applyHeaderPillStyle(activity, enablePack, !selected);
        for (BluetoothIconState state : BluetoothIconState.values()) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(activity.dp(64));
            row.setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10));
            row.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));

            row.addView(IconPackLibraryUi.previewContainer(
                            activity, previewImage(activity, pack.newDrawable(activity, state)), 8, false, 10),
                    new LinearLayout.LayoutParams(activity.dp(44), activity.dp(44)));

            LinearLayout labels = IconPackLibraryUi.column(activity);
            TextView title = new TextView(activity);
            title.setText(state.title);
            title.setTextSize(15);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            title.setTextColor(activity.textColor());
            labels.addView(title);
            TextView sub = new TextView(activity);
            sub.setText(pack.builtIn() ? "内置状态图标" : "点击编辑此状态图标");
            sub.setTextSize(12);
            sub.setTextColor(activity.subtextColor());
            labels.addView(sub, PageViewUtils.matchWrapWithTop(activity, 2));
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(0, -2, 1);
            labelLp.setMarginStart(activity.dp(12));
            labelLp.setMarginEnd(activity.dp(8));
            row.addView(labels, labelLp);

            if (!pack.builtIn()) {
                ImageView chevron = new ImageView(activity);
                chevron.setImageResource(R.drawable.ic_settings_chevron);
                chevron.setImageTintList(ColorStateList.valueOf(activity.subtextColor()));
                chevron.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                row.addView(chevron, new LinearLayout.LayoutParams(activity.dp(20), activity.dp(20)));
                activity.setTapClickListener(row, v -> new VectorDrawableEditor(activity).show(
                        pack.icons().get(state).xml(), pack.name() + " · " + state.title,
                        (xml, vector, onSaved) -> {
                            persist(library.withPack(library.pack(pack.id()).withIcon(state,
                                    new BluetoothIconLibrary.Icon(xml, vector))));
                            onSaved.run();
                            activity.showToast("已保存");
                        }, null));
            }
            LinearLayout.LayoutParams rowLp = PageViewUtils.matchWrap();
            rowLp.bottomMargin = activity.dp(8);
            stateList.addView(row, rowLp);
        }
    }

    private void showAlert(AlertDialog dialog) {
        IconPackLibraryUi.showAlert(activity, dialog);
    }

    static ImageView previewImage(MainActivity activity, Drawable drawable) {
        ImageView image = new ImageView(activity);
        image.setImageDrawable(drawable);
        image.setImageTintList(ColorStateList.valueOf(activity.textColor()));
        if (drawable instanceof Animatable animation) {
            image.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View view) { animation.start(); }
                @Override public void onViewDetachedFromWindow(View view) { animation.stop(); }
            });
        }
        return image;
    }

    private void persist(BluetoothIconLibrary updated) {
        library = updated;
        activity.prefs().edit().putString(SettingsStore.KEY_STATUS_BAR_BLUETOOTH_ICON_PACKS,
                library.encode()).apply();
        SettingsStore.notifyChanged(activity);
        if (stateList != null) renderStates();
        if (packList != null) renderPacks();
        onChanged.run();
    }
}
