package com.example.flymestatusbarsizer.ui;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;
import com.example.flymestatusbarsizer.util.IconPackJsonFormat;

/**
 * Shared Material 3 / Flyme UI primitives for all status bar icon pack / library screens
 * (battery, bluetooth, silent, vibrate, alarm).
 */
final class IconPackLibraryUi {
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    static final class Page {
        final Dialog dialog;
        final LinearLayout root;
        final LinearLayout header;
        final TextView titleView;
        final LinearLayout list;
        final TextView countView;

        Page(Dialog dialog, LinearLayout root, LinearLayout header, TextView titleView,
             LinearLayout list, TextView countView) {
            this.dialog = dialog;
            this.root = root;
            this.header = header;
            this.titleView = titleView;
            this.list = list;
            this.countView = countView;
        }
    }

    static final class SettingsRow {
        final LinearLayout root;
        final TextView valueView;

        SettingsRow(LinearLayout root, TextView valueView) {
            this.root = root;
            this.valueView = valueView;
        }
    }

    private IconPackLibraryUi() {
    }

    static SettingsRow addSettingsRow(MainActivity activity, LinearLayout parent,
            String titleText, View previewView, int previewWidthDp, int previewHeightDp,
            int previewPaddingDp, Runnable onClick) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(activity.dp(60));
        row.setPadding(0, activity.dp(6), 0, activity.dp(6));

        TextView title = new TextView(activity);
        title.setText(titleText);
        title.setTextSize(15);
        title.setTextColor(activity.textColor());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout badge = previewContainer(activity, previewView, previewPaddingDp, false, 10);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                activity.dp(previewWidthDp), activity.dp(previewHeightDp));
        badgeLp.setMarginStart(activity.dp(8));
        row.addView(badge, badgeLp);

        TextView value = new TextView(activity);
        value.setTextSize(13);
        value.setTextColor(activity.subtextColor());
        value.setMaxWidth(activity.dp(116));
        value.setSingleLine(true);
        value.setEllipsize(TextUtils.TruncateAt.END);
        value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueLp.setMarginStart(activity.dp(10));
        row.addView(value, valueLp);

        ImageView chevron = new ImageView(activity);
        chevron.setImageResource(R.drawable.ic_settings_chevron);
        chevron.setImageTintList(ColorStateList.valueOf(activity.subtextColor()));
        chevron.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                activity.dp(20), activity.dp(20));
        chevronLp.setMarginStart(activity.dp(4));
        row.addView(chevron, chevronLp);

        activity.setTapClickListener(row, v -> onClick.run());
        parent.addView(row, PageViewUtils.matchWrap());
        return new SettingsRow(row, value);
    }

    static Page createLibraryPage(MainActivity activity, String title, Runnable onOnlineLibrary,
            View actionBar) {
        Dialog dialog = new Dialog(activity);
        LinearLayout root = column(activity);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(activity.surfaceColor());

        LinearLayout header = buildHeader(activity, dialog, title);
        if (onOnlineLibrary != null) {
            TextView online = headerPillButton(activity, I18n.get(R.string.ed_online_icon_library), false, onOnlineLibrary);
            LinearLayout.LayoutParams onlineLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, activity.dp(36));
            onlineLp.setMarginStart(activity.dp(8));
            header.addView(online, onlineLp);
        }
        root.addView(header, PageViewUtils.matchWrap());

        if (actionBar != null) {
            root.addView(actionBar, PageViewUtils.matchWrap());
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setClipToPadding(false);

        LinearLayout scrollBody = column(activity);
        scrollBody.setPadding(activity.dp(16), activity.dp(4), activity.dp(16), activity.dp(28));

        LinearLayout sectionRow = new LinearLayout(activity);
        sectionRow.setOrientation(LinearLayout.HORIZONTAL);
        sectionRow.setGravity(Gravity.CENTER_VERTICAL);
        sectionRow.setPadding(activity.dp(4), activity.dp(6), activity.dp(4), activity.dp(10));

        TextView countView = new TextView(activity);
        countView.setTextSize(12);
        countView.setTypeface(MEDIUM);
        countView.setTextColor(activity.subtextColor());
        sectionRow.addView(countView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView hintView = new TextView(activity);
        hintView.setText(I18n.get(R.string.ed_tap_to_switch));
        hintView.setTextSize(12);
        hintView.setTextColor(activity.subtextColor());
        sectionRow.addView(hintView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollBody.addView(sectionRow, PageViewUtils.matchWrap());

        LinearLayout list = column(activity);
        scrollBody.addView(list, PageViewUtils.matchWrap());

        scroll.addView(scrollBody, PageViewUtils.matchWrap());
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView titleView = (TextView) header.getChildAt(1);
        return new Page(dialog, root, header, titleView, list, countView);
    }

    static LinearLayout createBasePage(MainActivity activity, Dialog dialog, String title) {
        LinearLayout root = column(activity);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(activity.surfaceColor());
        root.addView(buildHeader(activity, dialog, title), PageViewUtils.matchWrap());
        return root;
    }

    private static LinearLayout buildHeader(MainActivity activity, Dialog dialog, String title) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(activity.dp(56));
        header.setPadding(activity.dp(4), activity.dp(4), activity.dp(14), activity.dp(4));

        ImageView back = new ImageView(activity);
        back.setImageResource(R.drawable.ic_settings_back);
        back.setImageTintList(ColorStateList.valueOf(activity.textColor()));
        back.setScaleType(ImageView.ScaleType.CENTER);
        back.setContentDescription(I18n.get(R.string.cd_back));
        activity.setTapClickListener(back, v -> dialog.dismiss());
        header.addView(back, new LinearLayout.LayoutParams(activity.dp(48), activity.dp(48)));

        TextView heading = new TextView(activity);
        heading.setText(title);
        heading.setTextSize(20);
        heading.setTypeface(MEDIUM);
        heading.setTextColor(activity.textColor());
        heading.setSingleLine(true);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.setMarginStart(activity.dp(4));
        header.addView(heading, titleLp);
        return header;
    }

    static TextView headerPillButton(MainActivity activity, String label, boolean emphasized,
            Runnable action) {
        TextView button = new TextView(activity);
        button.setText(label);
        button.setTextSize(13);
        button.setTypeface(MEDIUM);
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        button.setPadding(activity.dp(14), 0, activity.dp(14), 0);
        applyHeaderPillStyle(activity, button, emphasized);
        if (action != null) {
            activity.setTapClickListener(button, v -> action.run());
        }
        return button;
    }

    static void applyHeaderPillStyle(MainActivity activity, TextView button, boolean emphasized) {
        if (emphasized) {
            button.setTextColor(onPrimaryColor(activity));
            button.setBackground(activity.roundRect(activity.primaryColor(), 18));
        } else {
            button.setTextColor(activity.primaryColor());
            button.setBackground(activity.outlinedRect(
                    activity.surfaceSoftColor(), activity.strokeColor(), 1, 18));
        }
    }

    static LinearLayout createActionBar(MainActivity activity, String primaryText,
            Runnable onPrimary, String secondaryText, Runnable onSecondary) {
        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(activity.dp(16), activity.dp(4), activity.dp(16), activity.dp(10));

        TextView primary = actionButton(activity, primaryText, true, onPrimary);
        LinearLayout.LayoutParams primaryLp = new LinearLayout.LayoutParams(
                0, activity.dp(44), secondaryText == null ? 1f : 1.15f);
        bar.addView(primary, primaryLp);

        if (secondaryText != null && onSecondary != null) {
            TextView secondary = actionButton(activity, secondaryText, false, onSecondary);
            LinearLayout.LayoutParams secondaryLp = new LinearLayout.LayoutParams(
                    0, activity.dp(44), 1f);
            secondaryLp.setMarginStart(activity.dp(10));
            bar.addView(secondary, secondaryLp);
        }
        return bar;
    }

    static TextView actionButton(MainActivity activity, String label, boolean primary,
            Runnable action) {
        TextView button = new TextView(activity);
        button.setText(label);
        button.setTextSize(14);
        button.setTypeface(MEDIUM);
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setPadding(activity.dp(14), 0, activity.dp(14), 0);
        if (primary) {
            button.setTextColor(onPrimaryColor(activity));
            button.setBackground(activity.roundRect(activity.primaryColor(), 14));
        } else {
            button.setTextColor(activity.primaryColor());
            button.setBackground(activity.roundRect(activity.primaryContainerColor(), 14));
        }
        activity.setTapClickListener(button, v -> action.run());
        return button;
    }

    static void addPackCard(MainActivity activity, LinearLayout parent,
            View previewView, int previewWidthDp, int previewHeightDp, int previewPaddingDp,
            String name, String subtitle, boolean isError, boolean selected,
            Runnable onSelect, String editLabel, Runnable onEdit, Runnable onMore) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setMinimumHeight(activity.dp(72));
        card.setPadding(activity.dp(12), activity.dp(10), activity.dp(6), activity.dp(10));
        if (selected) {
            GradientDrawable bg = activity.roundRect(activity.primaryContainerColor(), 16);
            bg.setStroke(Math.max(1, Math.round(1.5f * activity.getResources().getDisplayMetrics().density)),
                    activity.primaryColor());
            card.setBackground(bg);
        } else {
            card.setBackground(activity.roundRect(activity.surfaceSoftColor(), 16));
        }

        FrameLayout previewBox = previewContainer(activity, previewView, previewPaddingDp, selected, 12);
        card.addView(previewBox, new LinearLayout.LayoutParams(
                activity.dp(previewWidthDp), activity.dp(previewHeightDp)));

        LinearLayout info = column(activity);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        infoLp.setMarginStart(activity.dp(12));
        infoLp.setMarginEnd(activity.dp(6));

        TextView titleView = new TextView(activity);
        titleView.setText(name);
        titleView.setTextSize(15);
        titleView.setTypeface(MEDIUM);
        titleView.setTextColor(selected ? activity.primaryDeepColor() : activity.textColor());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(titleView, PageViewUtils.matchWrap());

        LinearLayout metaRow = new LinearLayout(activity);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams metaLp = PageViewUtils.matchWrapWithTop(activity, 4);

        if (selected) {
            TextView activeChip = new TextView(activity);
            activeChip.setText(I18n.get(R.string.ed_in_use));
            activeChip.setTextSize(10);
            activeChip.setTypeface(MEDIUM);
            activeChip.setTextColor(onPrimaryColor(activity));
            activeChip.setBackground(activity.roundRect(activity.primaryColor(), 6));
            activeChip.setPadding(activity.dp(7), activity.dp(2), activity.dp(7), activity.dp(2));
            activeChip.setSingleLine(true);
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.setMarginEnd(activity.dp(6));
            metaRow.addView(activeChip, chipLp);
        }

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subView = new TextView(activity);
            subView.setText(subtitle);
            subView.setTextSize(12);
            if (isError) {
                subView.setTextColor(activity.errorColor());
            } else if (selected) {
                int deep = activity.primaryDeepColor();
                subView.setTextColor(Color.argb(196, Color.red(deep), Color.green(deep), Color.blue(deep)));
            } else {
                subView.setTextColor(activity.subtextColor());
            }
            subView.setSingleLine(true);
            subView.setEllipsize(TextUtils.TruncateAt.END);
            metaRow.addView(subView, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }

        if (metaRow.getChildCount() > 0) {
            info.addView(metaRow, metaLp);
        }
        card.addView(info, infoLp);

        if (onEdit != null && editLabel != null) {
            TextView editBtn = new TextView(activity);
            editBtn.setText(editLabel);
            editBtn.setTextSize(13);
            editBtn.setTypeface(MEDIUM);
            editBtn.setGravity(Gravity.CENTER);
            editBtn.setSingleLine(true);
            editBtn.setTextColor(activity.primaryColor());
            editBtn.setBackground(activity.roundRect(
                    selected ? surfaceLowestColor(activity) : activity.surfaceStrongColor(), 17));
            editBtn.setPadding(activity.dp(12), 0, activity.dp(12), 0);
            editBtn.setContentDescription(editLabel + name);
            activity.setTapClickListener(editBtn, v -> onEdit.run());
            LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, activity.dp(34));
            editLp.setMarginEnd(activity.dp(2));
            card.addView(editBtn, editLp);
        }

        if (onMore != null) {
            ImageView more = new ImageView(activity);
            more.setImageResource(R.drawable.ic_settings_more);
            more.setImageTintList(ColorStateList.valueOf(
                    selected ? activity.primaryDeepColor() : activity.subtextColor()));
            more.setScaleType(ImageView.ScaleType.CENTER);
            more.setContentDescription(I18n.get(R.string.ed_more_actions_cd, name));
            activity.setTapClickListener(more, v -> onMore.run());
            card.addView(more, new LinearLayout.LayoutParams(activity.dp(40), activity.dp(40)));
        } else {
            card.setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10));
        }

        activity.setTapClickListener(card, v -> onSelect.run());

        LinearLayout.LayoutParams cardLp = PageViewUtils.matchWrap();
        cardLp.bottomMargin = activity.dp(10);
        parent.addView(card, cardLp);
    }

    static FrameLayout previewContainer(MainActivity activity, View content, int paddingDp,
            boolean selected, int radiusDp) {
        FrameLayout box = new FrameLayout(activity);
        box.setBackground(activity.roundRect(surfaceLowestColor(activity), radiusDp));
        int pad = activity.dp(paddingDp);
        box.setPadding(pad, pad, pad, pad);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER);
        box.addView(content, lp);
        return box;
    }

    static LinearLayout createInfoBanner(MainActivity activity, String message,
            String actionLabel, Runnable onAction) {
        LinearLayout banner = new LinearLayout(activity);
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));
        banner.setPadding(activity.dp(14), activity.dp(10), activity.dp(12), activity.dp(10));

        TextView text = new TextView(activity);
        text.setText(message);
        text.setTextSize(12);
        text.setTextColor(activity.subtextColor());
        text.setLineSpacing(activity.dp(2), 1f);
        banner.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (actionLabel != null && onAction != null) {
            TextView action = new TextView(activity);
            action.setText(actionLabel);
            action.setTextSize(12);
            action.setTypeface(MEDIUM);
            action.setTextColor(activity.primaryColor());
            action.setGravity(Gravity.CENTER);
            action.setSingleLine(true);
            action.setPadding(activity.dp(12), 0, activity.dp(12), 0);
            action.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
            activity.setTapClickListener(action, v -> onAction.run());
            LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, activity.dp(32));
            actionLp.setMarginStart(activity.dp(10));
            banner.addView(action, actionLp);
        }
        return banner;
    }

    static LinearLayout wrapDialogInput(MainActivity activity, EditText input) {
        LinearLayout container = column(activity);
        container.setPadding(activity.dp(20), activity.dp(10), activity.dp(20), activity.dp(4));
        input.setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10));
        input.setBackground(activity.outlinedRect(activity.surfaceSoftColor(), activity.strokeColor(), 1, 10));
        container.addView(input, PageViewUtils.matchWrap());
        return container;
    }

    static EditText createInput(MainActivity activity, String hint, boolean multiline) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setContentDescription(hint);
        input.setTextColor(activity.textColor());
        input.setHintTextColor(activity.subtextColor());
        input.setSingleLine(!multiline);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | (multiline ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        return input;
    }

    static LinearLayout column(MainActivity activity) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    static void showPage(MainActivity activity, Dialog dialog, LinearLayout root) {
        dialog.setContentView(root);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(activity.surfaceColor()));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
    }

    static void showAlert(MainActivity activity, AlertDialog dialog) {
        dialog.show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    static int onPrimaryColor(MainActivity activity) {
        return activity.getColor(R.color.flyme_on_primary);
    }

    static int surfaceLowestColor(MainActivity activity) {
        return activity.getColor(R.color.flyme_surface_container_lowest);
    }

    static String sourceTag(boolean builtIn, String id) {
        if (builtIn) return I18n.get(R.string.ed_tag_builtin);
        if (id != null && id.startsWith("online:")) return I18n.get(R.string.ed_tag_online);
        return I18n.get(R.string.ed_tag_custom);
    }

    static void copyJsonToClipboard(MainActivity activity, String clipLabel, String json) {
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        if (clipboard != null) {
            String formatted = IconPackJsonFormat.formatForExport(clipLabel, json);
            clipboard.setPrimaryClip(ClipData.newPlainText(clipLabel, formatted));
            activity.showToast(I18n.get(R.string.ed_sig_export_copied));
        }
    }

    static String readClipboardText(MainActivity activity) {
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        CharSequence text = clipboard != null && clipboard.hasPrimaryClip()
                && clipboard.getPrimaryClip() != null && clipboard.getPrimaryClip().getItemCount() > 0
                ? clipboard.getPrimaryClip().getItemAt(0).coerceToText(activity) : null;
        if (text == null || text.toString().isBlank()) {
            return null;
        }
        return text.toString();
    }

    static void showImportError(MainActivity activity, Throwable error) {
        String detail = error != null && error.getMessage() != null && !error.getMessage().isBlank()
                ? error.getMessage().trim()
                : I18n.get(R.string.ed_json_err_unknown);
        ClipboardManager clipboard = activity.getSystemService(ClipboardManager.class);
        boolean copied = false;
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("icon_pack_import_error", detail));
            copied = true;
        }

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        int padH = activity.dp(24);
        int padTop = activity.dp(12);
        container.setPadding(padH, padTop, padH, activity.dp(4));

        if (copied) {
            TextView hint = new TextView(activity);
            hint.setText(I18n.get(R.string.ed_json_import_error_copied_hint));
            hint.setTextColor(activity.subtextColor());
            hint.setTextSize(13);
            LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
            hintLp.bottomMargin = activity.dp(10);
            container.addView(hint, hintLp);
        }

        ScrollView scroll = new ScrollView(activity);
        TextView detailView = new TextView(activity);
        detailView.setText(detail);
        detailView.setTextColor(activity.textColor());
        detailView.setTextSize(13);
        detailView.setTypeface(Typeface.MONOSPACE);
        detailView.setTextIsSelectable(true);
        detailView.setLineSpacing(0f, 1.25f);
        int boxPad = activity.dp(12);
        detailView.setPadding(boxPad, boxPad, boxPad, boxPad);
        detailView.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        scroll.addView(detailView, new ScrollView.LayoutParams(-1, -2));
        container.addView(scroll, new LinearLayout.LayoutParams(-1, -2));

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(I18n.get(R.string.ed_json_import_error_title))
                .setView(container)
                .setNeutralButton(I18n.get(R.string.ed_json_import_error_copy_again), (d, w) -> {
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("icon_pack_import_error", detail));
                        activity.showToast(I18n.get(R.string.ed_json_import_error_copied_toast));
                    }
                })
                .setPositiveButton(I18n.get(R.string.core_action_confirm), null)
                .create();
        showAlert(activity, dialog);
    }
}
