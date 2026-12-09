package com.example.flymestatusbarsizer.ui;

import android.app.Dialog;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.notification.NotificationRules;
import com.example.flymestatusbarsizer.util.I18n;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class NotificationRulesEditor {
    private static final int BLOCK_CONTAINER_COLOR = 0x1FB3261E;
    private static final Typeface MEDIUM_TYPEFACE =
            Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private final MainActivity activity;
    private final Map<String, String> appLabelCache = new HashMap<>();

    private TextView countView;
    private TextView emptyView;
    private LinearLayout listLayout;

    private NotificationRulesEditor(MainActivity activity) {
        this.activity = activity;
    }

    public static void showRulesPage(MainActivity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        new NotificationRulesEditor(activity).openRulesPage();
    }

    public static void showAddRule(
            MainActivity activity,
            NotificationRules.Rule prefill,
            Runnable onSaved) {
        showAddRule(activity, prefill, null, onSaved);
    }

    public static void showAddRule(
            MainActivity activity,
            NotificationRules.Rule prefill,
            String suggestedTitle,
            Runnable onSaved) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        new NotificationRulesEditor(activity)
                .showRuleEditorDialog(-1, prefill, suggestedTitle, onSaved);
    }

    private void openRulesPage() {
        Dialog pageDialog = new Dialog(activity);
        pageDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        pageDialog.setCanceledOnTouchOutside(false);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(activity.dp(16), activity.dp(4), activity.dp(16), 0);
        root.setBackgroundColor(activity.surfaceColor());

        root.addView(buildHeaderRow(pageDialog), activity.matchWrap());

        FrameLayout body = new FrameLayout(activity);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);

        listLayout = new LinearLayout(activity);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        listLayout.setPadding(0, activity.dp(8), 0, activity.dp(88));
        scroll.addView(listLayout, PageViewUtils.matchWrap());
        body.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyView = new TextView(activity);
        emptyView.setText(I18n.get(R.string.nsl_rules_empty));
        emptyView.setTextSize(14);
        emptyView.setTextColor(activity.subtextColor());
        emptyView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams emptyLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        body.addView(emptyView, emptyLp);

        TextView addButton = new TextView(activity);
        addButton.setText("＋");
        addButton.setTextSize(30);
        addButton.setGravity(Gravity.CENTER);
        addButton.setTextColor(activity.primaryColor());
        addButton.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
        addButton.setContentDescription(I18n.get(R.string.nsl_rules_add_desc));
        activity.setTapClickListener(addButton,
                v -> showRuleEditorDialog(-1, null, null, this::renderList));
        FrameLayout.LayoutParams addLp = new FrameLayout.LayoutParams(
                activity.dp(56), activity.dp(56), Gravity.BOTTOM | Gravity.END);
        addLp.setMargins(activity.dp(20), activity.dp(20), activity.dp(20), activity.dp(20));
        body.addView(addButton, addLp);

        root.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        renderList();

        pageDialog.setContentView(root);
        pageDialog.show();
        Window window = pageDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(activity.surfaceColor()));
            window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
    }

    private View buildHeaderRow(Dialog pageDialog) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView back = new ImageView(activity);
        back.setImageResource(R.drawable.ic_settings_back);
        back.setContentDescription(I18n.get(R.string.nsl_common_back));
        back.setScaleType(ImageView.ScaleType.CENTER);
        activity.setTapClickListener(back, v -> pageDialog.dismiss());
        row.addView(back, new LinearLayout.LayoutParams(activity.dp(48), activity.dp(48)));

        LinearLayout heading = new LinearLayout(activity);
        heading.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(activity);
        title.setText(I18n.get(R.string.nsl_rules_title));
        title.setTextColor(activity.textColor());
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        heading.addView(title, PageViewUtils.matchWrap());

        countView = new TextView(activity);
        countView.setTextColor(activity.subtextColor());
        countView.setTextSize(11);
        heading.addView(countView, PageViewUtils.matchWrap());

        row.addView(heading, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private void renderList() {
        if (listLayout == null) {
            return;
        }
        List<NotificationRules.Rule> rules = loadRules();
        countView.setText(rules.isEmpty()
                ? I18n.get(R.string.nsl_rules_empty)
                : I18n.get(R.string.nsl_rules_count, rules.size()));
        emptyView.setVisibility(rules.isEmpty() ? View.VISIBLE : View.GONE);
        listLayout.removeAllViews();

        for (int i = 0; i < rules.size(); i++) {
            View card = buildRuleCard(i, rules.get(i));
            LinearLayout.LayoutParams lp = i == 0
                    ? PageViewUtils.matchWrap()
                    : PageViewUtils.matchWrapWithTop(activity, 10);
            listLayout.addView(card, lp);
        }
    }

    private View buildRuleCard(int index, NotificationRules.Rule rule) {
        NotificationRules.Rule[] currentRule = { rule };

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(activity.roundRect(activity.surfaceSoftColor(), 16));
        card.setPadding(activity.dp(14), activity.dp(12), activity.dp(10), activity.dp(12));

        LinearLayout topRow = new LinearLayout(activity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        boolean isBlock = rule.action() == NotificationRules.Action.BLOCK;
        String actionText = I18n.get(isBlock ? R.string.nsl_rules_action_block : R.string.nsl_rules_action_hide_icon);
        TextView actionBadge = new TextView(activity);
        actionBadge.setText(actionText);
        actionBadge.setTextSize(11);
        actionBadge.setTypeface(MEDIUM_TYPEFACE);
        actionBadge.setTextColor(isBlock ? activity.errorColor() : activity.primaryDeepColor());
        actionBadge.setBackground(activity.roundRect(
                isBlock ? BLOCK_CONTAINER_COLOR : activity.primaryContainerColor(), 8));
        actionBadge.setPadding(activity.dp(8), activity.dp(3), activity.dp(8), activity.dp(3));
        topRow.addView(actionBadge, PageViewUtils.wrapWrap());

        String ruleTitle = TextUtils.isEmpty(rule.packageName())
                ? I18n.get(R.string.nsl_rules_any_app) : resolveAppLabel(rule.packageName());
        TextView title = new TextView(activity);
        title.setText(ruleTitle);
        title.setTextSize(14);
        title.setTypeface(MEDIUM_TYPEFACE);
        title.setTextColor(activity.textColor());
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleLp.leftMargin = activity.dp(8);
        titleLp.rightMargin = activity.dp(8);
        topRow.addView(title, titleLp);

        MaterialSwitch enabledSwitch = new MaterialSwitch(activity);
        activity.styleSwitch(enabledSwitch);
        enabledSwitch.setContentDescription(I18n.get(R.string.nsl_rules_switch_desc, ruleTitle, actionText));
        enabledSwitch.setChecked(rule.enabled());
        LinearLayout.LayoutParams switchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        switchLp.rightMargin = activity.dp(4);
        topRow.addView(enabledSwitch, switchLp);

        ImageView deleteBtn = new ImageView(activity);
        deleteBtn.setImageResource(R.drawable.ic_delete_24px);
        deleteBtn.setColorFilter(activity.subtextColor());
        deleteBtn.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
        deleteBtn.setContentDescription(I18n.get(R.string.nsl_rules_delete_title));
        activity.setTapClickListener(deleteBtn,
                v -> confirmDeleteRule(index, null, this::renderList));
        topRow.addView(deleteBtn, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));

        card.addView(topRow, PageViewUtils.matchWrap());

        LinearLayout conditions = new LinearLayout(activity);
        conditions.setOrientation(LinearLayout.VERTICAL);
        addConditionSummaryLine(conditions, I18n.get(R.string.nsl_rules_cond_pkg), rule.packageName());
        addConditionSummaryLine(conditions, I18n.get(R.string.nsl_rules_cond_channel), rule.channelId());
        addConditionSummaryLine(conditions, I18n.get(R.string.nsl_rules_cond_title), rule.titleKeyword());
        if (rule.notificationId() != null) {
            addConditionSummaryLine(conditions, "ID", String.valueOf(rule.notificationId()));
        }
        if (rule.tag() != null) {
            addConditionSummaryLine(conditions, "Tag", rule.tag().isEmpty() ? I18n.get(R.string.nsl_common_empty) : rule.tag());
        }
        card.addView(conditions, PageViewUtils.matchWrapWithTop(activity, 6));

        applyRuleEnabledVisuals(actionBadge, title, conditions, rule.enabled());

        enabledSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (buttonView.isPressed()) {
                activity.performTapHaptic(buttonView);
            }
            List<NotificationRules.Rule> latestRules = loadRules();
            if (index >= 0 && index < latestRules.size()) {
                NotificationRules.Rule latest = latestRules.get(index);
                if (latest.enabled() != isChecked) {
                    NotificationRules.Rule updatedRule = latest.withEnabled(isChecked);
                    latestRules.set(index, updatedRule);
                    NotificationRules.save(activity, latestRules);
                    currentRule[0] = updatedRule;
                } else {
                    currentRule[0] = latest;
                }
            } else {
                currentRule[0] = currentRule[0].withEnabled(isChecked);
            }
            applyRuleEnabledVisuals(actionBadge, title, conditions, isChecked);
        });

        activity.setTapClickListener(card, v -> {
            List<NotificationRules.Rule> latestRules = loadRules();
            NotificationRules.Rule latestRule = (index >= 0 && index < latestRules.size())
                    ? latestRules.get(index)
                    : currentRule[0];
            currentRule[0] = latestRule;
            showRuleEditorDialog(index, latestRule, null, this::renderList);
        });
        return card;
    }

    private static void applyRuleEnabledVisuals(
            View actionBadge,
            View title,
            View conditions,
            boolean enabled) {
        float alpha = enabled ? 1f : 0.45f;
        actionBadge.setAlpha(alpha);
        title.setAlpha(alpha);
        conditions.setAlpha(alpha);
    }

    private void addConditionSummaryLine(LinearLayout root, String label, String value) {
        if (value == null) {
            return;
        }
        LinearLayout line = new LinearLayout(activity);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, activity.dp(2), 0, activity.dp(2));

        TextView keyView = new TextView(activity);
        keyView.setText(label);
        keyView.setTextSize(12);
        keyView.setTextColor(activity.subtextColor());
        keyView.setMinWidth(activity.dp(34));
        line.addView(keyView, PageViewUtils.wrapWrap());

        TextView valView = new TextView(activity);
        valView.setText(value);
        valView.setTextSize(12);
        valView.setTextColor(activity.textColor());
        valView.setMaxLines(2);
        valView.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams valLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        valLp.leftMargin = activity.dp(8);
        line.addView(valView, valLp);

        root.addView(line, PageViewUtils.matchWrap());
    }

    private void showRuleEditorDialog(
            int editingIndex,
            NotificationRules.Rule initialRule,
            String suggestedTitle,
            Runnable onSaved) {
        boolean isEdit = editingIndex >= 0 && initialRule != null;
        NotificationRules.Action[] selectedAction = {
                initialRule != null && initialRule.action() != null
                        ? initialRule.action()
                        : NotificationRules.Action.HIDE_ICON
        };

        Dialog editorDialog = new Dialog(activity, R.style.AppTheme);
        editorDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout backdrop = new FrameLayout(activity);
        backdrop.setBackgroundColor(0x80000000);
        backdrop.setOnClickListener(v -> {
            hideKeyboard(backdrop);
            editorDialog.dismiss();
        });
        backdrop.setOnApplyWindowInsetsListener((view, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Insets barsAndIme = insets.getInsets(
                        WindowInsets.Type.systemBars()
                                | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.ime());
                left = barsAndIme.left;
                top = barsAndIme.top;
                right = barsAndIme.right;
                bottom = barsAndIme.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            int horizontalMargin = activity.dp(20);
            int verticalMargin = activity.dp(16);
            view.setPadding(
                    left + horizontalMargin,
                    top + verticalMargin,
                    right + horizontalMargin,
                    bottom + verticalMargin);
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? WindowInsets.CONSUMED
                    : insets.consumeSystemWindowInsets();
        });
        DialogCardLayout card = new DialogCardLayout(activity, activity.dp(440));
        card.setBackground(activity.roundRect(activity.surfaceSoftColor(), 28));
        card.setClipToOutline(true);
        card.setElevation(activity.dp(12));
        card.setClickable(true);
        card.setSoundEffectsEnabled(false);
        card.setFocusableInTouchMode(true);

        TextView titleView = new TextView(activity);
        titleView.setText(I18n.get(isEdit ? R.string.nsl_rules_edit_title : R.string.nsl_archive_add_rule));
        titleView.setTextSize(19);
        titleView.setTypeface(MEDIUM_TYPEFACE);
        titleView.setTextColor(activity.textColor());
        titleView.setPadding(activity.dp(22), activity.dp(18), activity.dp(22), activity.dp(10));
        card.addView(titleView, PageViewUtils.matchWrap());

        ScrollView scroll = new ScrollView(activity);
        scroll.setClipToPadding(false);

        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(activity.dp(20), activity.dp(4), activity.dp(20), activity.dp(10));
        scroll.addView(body, PageViewUtils.matchWrap());

        body.addView(buildActionSegmentedControl(selectedAction[0],
                action -> selectedAction[0] = action), PageViewUtils.matchWrap());

        TextView conditionsHeader = new TextView(activity);
        conditionsHeader.setText(I18n.get(R.string.nsl_rules_conditions_header));
        conditionsHeader.setTextSize(12);
        conditionsHeader.setTextColor(activity.subtextColor());
        body.addView(conditionsHeader, PageViewUtils.matchWrapWithTop(activity, 14));

        ConditionField packageField = buildConditionField(
                I18n.get(R.string.nsl_rules_cond_pkg),
                I18n.get(R.string.nsl_rules_pkg_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
                initialRule != null && initialRule.packageName() != null,
                initialRule != null && initialRule.packageName() != null
                        ? initialRule.packageName() : "",
                true);
        body.addView(packageField.card, PageViewUtils.matchWrapWithTop(activity, 8));

        ConditionField channelField = buildConditionField(
                I18n.get(R.string.nsl_rules_channel_id),
                I18n.get(R.string.nsl_rules_channel_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
                initialRule != null && initialRule.channelId() != null,
                initialRule != null && initialRule.channelId() != null
                        ? initialRule.channelId() : "",
                false);
        body.addView(channelField.card, PageViewUtils.matchWrapWithTop(activity, 8));

        String initialTitleText = initialRule != null && initialRule.titleKeyword() != null
                ? initialRule.titleKeyword()
                : (suggestedTitle != null ? suggestedTitle : "");
        ConditionField titleField = buildConditionField(
                I18n.get(R.string.nsl_rules_title_keyword),
                I18n.get(R.string.nsl_rules_title_hint),
                InputType.TYPE_CLASS_TEXT,
                initialRule != null && initialRule.titleKeyword() != null,
                initialTitleText,
                false);
        body.addView(titleField.card, PageViewUtils.matchWrapWithTop(activity, 8));

        ConditionField idField = buildConditionField(
                I18n.get(R.string.nsl_rules_notif_id),
                I18n.get(R.string.nsl_rules_notif_id_hint),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED,
                initialRule != null && initialRule.notificationId() != null,
                initialRule != null && initialRule.notificationId() != null
                        ? String.valueOf(initialRule.notificationId()) : "",
                false);
        body.addView(idField.card, PageViewUtils.matchWrapWithTop(activity, 8));

        ConditionField tagField = buildConditionField(
                "Tag",
                I18n.get(R.string.nsl_rules_tag_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
                initialRule != null && initialRule.tag() != null,
                initialRule != null && initialRule.tag() != null
                        ? initialRule.tag() : "",
                false);
        body.addView(tagField.card, PageViewUtils.matchWrapWithTop(activity, 8));

        Runnable scrollFocusedIntoView = () -> {
            View focused = body.findFocus();
            if (focused == null) {
                return;
            }
            Rect rect = new Rect();
            focused.getDrawingRect(rect);
            body.offsetDescendantRectToMyCoords(focused, rect);
            rect.top = Math.max(0, rect.top - activity.dp(8));
            rect.bottom += activity.dp(12);
            scroll.requestChildRectangleOnScreen(body, rect, false);
        };
        Runnable scheduleScrollFocused = () -> {
            scroll.removeCallbacks(scrollFocusedIntoView);
            scroll.post(scrollFocusedIntoView);
        };
        View.OnFocusChangeListener focusListener = (v, hasFocus) -> {
            if (hasFocus) {
                scheduleScrollFocused.run();
            }
        };
        packageField.input.setOnFocusChangeListener(focusListener);
        channelField.input.setOnFocusChangeListener(focusListener);
        titleField.input.setOnFocusChangeListener(focusListener);
        idField.input.setOnFocusChangeListener(focusListener);
        tagField.input.setOnFocusChangeListener(focusListener);
        scroll.addOnLayoutChangeListener((v, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            int newHeight = bottom - top;
            int oldHeight = oldBottom - oldTop;
            if (oldHeight > 0 && newHeight < oldHeight) {
                scheduleScrollFocused.run();
            }
        });

        card.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout buttonBar = new LinearLayout(activity);
        buttonBar.setOrientation(LinearLayout.HORIZONTAL);
        buttonBar.setGravity(Gravity.CENTER_VERTICAL);
        buttonBar.setPadding(activity.dp(16), activity.dp(8), activity.dp(16), activity.dp(14));

        if (isEdit) {
            TextView deleteButton = buildDialogActionButton(I18n.get(R.string.nsl_common_delete), activity.errorColor());
            activity.setTapClickListener(deleteButton, v -> {
                hideKeyboard(backdrop);
                confirmDeleteRule(editingIndex, editorDialog::dismiss, onSaved);
            });
            buttonBar.addView(deleteButton, PageViewUtils.wrapWrap());
        }

        View spacer = new View(activity);
        buttonBar.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));

        TextView cancelButton = buildDialogActionButton(I18n.get(R.string.nsl_common_cancel), activity.primaryColor());
        activity.setTapClickListener(cancelButton, v -> {
            hideKeyboard(backdrop);
            editorDialog.dismiss();
        });
        buttonBar.addView(cancelButton, PageViewUtils.wrapWrap());

        TextView saveButton = buildDialogActionButton(I18n.get(R.string.nsl_common_save), activity.primaryColor());
        activity.setTapClickListener(saveButton, v -> {
            NotificationRules.Rule built = validateAndBuildRule(
                    selectedAction[0], packageField, channelField, titleField, idField, tagField);
            if (built == null) {
                return;
            }
            List<NotificationRules.Rule> updated = loadRules();
            if (isEdit && editingIndex < updated.size()) {
                updated.set(editingIndex, built.withEnabled(updated.get(editingIndex).enabled()));
            } else {
                updated.add(isEdit ? built.withEnabled(initialRule.enabled()) : built);
            }
            NotificationRules.save(activity, updated);
            hideKeyboard(backdrop);
            editorDialog.dismiss();
            activity.showToast(I18n.get(R.string.nsl_rules_saved));
            if (onSaved != null) {
                onSaved.run();
            }
        });
        LinearLayout.LayoutParams saveLp = PageViewUtils.wrapWrap();
        saveLp.leftMargin = activity.dp(6);
        buttonBar.addView(saveButton, saveLp);

        card.addView(buttonBar, PageViewUtils.matchWrap());
        backdrop.addView(card, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));

        editorDialog.setContentView(backdrop);
        Window window = editorDialog.getWindow();
        configureTransparentOverlayWindow(window);
        editorDialog.show();
        if (window != null) {
            window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            applyLightBackdropSystemBarAppearance(window);
        }
        backdrop.requestApplyInsets();
    }

    private void configureTransparentOverlayWindow(Window window) {
        if (window == null) {
            return;
        }
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setFormat(PixelFormat.TRANSLUCENT);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
                | WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false);
        } else {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
    }

    private void applyLightBackdropSystemBarAppearance(Window window) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                controller.setSystemBarsAppearance(
                        0,
                        WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            }
        } else {
            int flags = window.getDecorView().getSystemUiVisibility()
                    & ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    private TextView buildDialogActionButton(String text, int textColor) {
        TextView button = new TextView(activity);
        button.setText(text);
        button.setTextSize(14);
        button.setTypeface(MEDIUM_TYPEFACE);
        button.setTextColor(textColor);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(activity.dp(44));
        button.setMinWidth(activity.dp(60));
        button.setPadding(activity.dp(14), activity.dp(8), activity.dp(14), activity.dp(8));
        button.setBackground(activity.roundRect(Color.TRANSPARENT, 22));
        return button;
    }

    private NotificationRules.Rule validateAndBuildRule(
            NotificationRules.Action action,
            ConditionField packageField,
            ConditionField channelField,
            ConditionField titleField,
            ConditionField idField,
            ConditionField tagField) {
        String packageName = null;
        if (packageField.check.isChecked()) {
            packageName = readTrimmed(packageField.input);
            if (packageName.isEmpty()) {
                packageField.input.setError(I18n.get(R.string.nsl_rules_err_pkg));
                packageField.input.requestFocus();
                return null;
            }
        }

        String channelId = null;
        if (channelField.check.isChecked()) {
            channelId = readTrimmed(channelField.input);
            if (channelId.isEmpty()) {
                channelField.input.setError(I18n.get(R.string.nsl_rules_err_channel));
                channelField.input.requestFocus();
                return null;
            }
        }

        String titleKeyword = null;
        if (titleField.check.isChecked()) {
            titleKeyword = readTrimmed(titleField.input);
            if (titleKeyword.isEmpty()) {
                titleField.input.setError(I18n.get(R.string.nsl_rules_err_title));
                titleField.input.requestFocus();
                return null;
            }
        }

        Integer notificationId = null;
        if (idField.check.isChecked()) {
            String rawId = readTrimmed(idField.input);
            if (rawId.isEmpty()) {
                idField.input.setError(I18n.get(R.string.nsl_rules_err_id));
                idField.input.requestFocus();
                return null;
            }
            try {
                notificationId = Integer.valueOf(Integer.parseInt(rawId));
            } catch (NumberFormatException ignored) {
                idField.input.setError(I18n.get(R.string.nsl_rules_err_int));
                idField.input.requestFocus();
                return null;
            }
        }

        String tag = null;
        if (tagField.check.isChecked()) {
            tag = readTrimmed(tagField.input);
        }

        if (packageName == null && channelId == null && titleKeyword == null
                && notificationId == null && tag == null) {
            activity.showToast(I18n.get(R.string.nsl_rules_err_no_condition));
            return null;
        }

        NotificationRules.Rule candidate = new NotificationRules.Rule(
                action, packageName, channelId, titleKeyword, notificationId, tag);
        if (!candidate.isValid()) {
            activity.showToast(I18n.get(R.string.nsl_rules_err_invalid));
            return null;
        }
        return candidate;
    }

    private View buildActionSegmentedControl(
            NotificationRules.Action initialAction,
            Consumer<NotificationRules.Action> onSelected) {
        LinearLayout track = new LinearLayout(activity);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(activity.roundRect(activity.surfaceColor(), 12));
        track.setPadding(activity.dp(3), activity.dp(3), activity.dp(3), activity.dp(3));

        TextView hideIconOption = buildSegmentOption(I18n.get(R.string.nsl_rules_action_hide_icon));
        TextView blockOption = buildSegmentOption(I18n.get(R.string.nsl_rules_action_block));

        track.addView(hideIconOption, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        track.addView(blockOption, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        NotificationRules.Action[] current = {
                initialAction == NotificationRules.Action.BLOCK
                        ? NotificationRules.Action.BLOCK
                        : NotificationRules.Action.HIDE_ICON
        };

        Runnable render = () -> {
            boolean isBlock = current[0] == NotificationRules.Action.BLOCK;
            styleActionOption(hideIconOption, !isBlock, false);
            styleActionOption(blockOption, isBlock, true);
        };
        render.run();

        activity.setTapClickListener(hideIconOption, v -> {
            if (current[0] != NotificationRules.Action.HIDE_ICON) {
                current[0] = NotificationRules.Action.HIDE_ICON;
                render.run();
                onSelected.accept(NotificationRules.Action.HIDE_ICON);
            }
        });
        activity.setTapClickListener(blockOption, v -> {
            if (current[0] != NotificationRules.Action.BLOCK) {
                current[0] = NotificationRules.Action.BLOCK;
                render.run();
                onSelected.accept(NotificationRules.Action.BLOCK);
            }
        });
        return track;
    }

    private TextView buildSegmentOption(String text) {
        TextView option = new TextView(activity);
        option.setText(text);
        option.setTextSize(13);
        option.setTypeface(MEDIUM_TYPEFACE);
        option.setGravity(Gravity.CENTER);
        option.setMinHeight(activity.dp(38));
        option.setMaxLines(1);
        option.setEllipsize(TextUtils.TruncateAt.END);
        option.setPadding(activity.dp(8), activity.dp(6), activity.dp(8), activity.dp(6));
        return option;
    }

    private void styleActionOption(TextView option, boolean selected, boolean blockStyle) {
        if (!selected) {
            option.setBackground(null);
            option.setTextColor(activity.subtextColor());
            return;
        }
        int bgColor = blockStyle ? BLOCK_CONTAINER_COLOR : activity.primaryContainerColor();
        int fgColor = blockStyle ? activity.errorColor() : activity.primaryDeepColor();
        option.setBackground(activity.roundRect(bgColor, 10));
        option.setTextColor(fgColor);
    }

    private ConditionField buildConditionField(
            String label,
            String hint,
            int inputType,
            boolean initialChecked,
            String initialValue,
            boolean withAppPicker) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(activity.roundRect(activity.surfaceColor(), 14));
        card.setPadding(activity.dp(10), activity.dp(6), activity.dp(12), activity.dp(10));

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        CheckBox check = new CheckBox(activity);
        check.setText(label);
        check.setTextSize(14);
        check.setTypeface(MEDIUM_TYPEFACE);
        check.setTextColor(activity.textColor());
        check.setButtonTintList(ColorStateList.valueOf(activity.primaryColor()));
        check.setMinHeight(activity.dp(36));
        check.setChecked(initialChecked);
        header.addView(check, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setText(initialValue);
        input.setTextSize(13);
        input.setTextColor(activity.textColor());
        input.setHintTextColor(activity.subtextColor());
        input.setSingleLine(true);
        input.setInputType(inputType);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setBackground(activity.roundRect(activity.surfaceSoftColor(), 10));
        input.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            hideKeyboard(input);
            input.clearFocus();
            return true;
        });

        if (withAppPicker) {
            TextView pickAppBtn = activity.chip(
                    I18n.get(R.string.nsl_rules_pick_app),
                    activity.primaryContainerColor(),
                    activity.primaryDeepColor());
            activity.setTapClickListener(pickAppBtn, v -> {
                hideKeyboard(pickAppBtn);
                showAppPicker(pkg -> {
                    check.setChecked(true);
                    input.setText(pkg);
                    input.setError(null);
                });
            });
            LinearLayout.LayoutParams pickLp = PageViewUtils.wrapWrap();
            pickLp.leftMargin = activity.dp(8);
            header.addView(pickAppBtn, pickLp);
        }

        card.addView(header, PageViewUtils.matchWrap());
        card.addView(input, PageViewUtils.matchWrapWithTop(activity, 4));

        Runnable syncState = () -> {
            boolean enabled = check.isChecked();
            input.setEnabled(enabled);
            input.setFocusableInTouchMode(enabled);
            input.setAlpha(enabled ? 1f : 0.45f);
            if (!enabled) {
                input.setError(null);
                if (input.hasFocus()) {
                    input.clearFocus();
                    hideKeyboard(input);
                }
            }
        };
        syncState.run();

        check.setOnCheckedChangeListener((button, checked) -> {
            if (button.isPressed()) {
                activity.performTapHaptic(button);
            }
            syncState.run();
            if (checked && readTrimmed(input).isEmpty()) {
                input.requestFocus();
            }
        });

        card.setOnClickListener(v -> {
            if (!check.isChecked()) {
                activity.performTapHaptic(card);
                check.setChecked(true);
            }
        });

        return new ConditionField(card, check, input);
    }

    private void confirmDeleteRule(
            int index,
            Runnable afterDeleted,
            Runnable onChanged) {
        AlertDialog confirm = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_rules_delete_title))
                .setMessage(I18n.get(R.string.nsl_rules_delete_confirm))
                .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                .setPositiveButton(I18n.get(R.string.nsl_common_delete), (d, w) -> {
                    List<NotificationRules.Rule> rules = loadRules();
                    if (index >= 0 && index < rules.size()) {
                        rules.remove(index);
                        NotificationRules.save(activity, rules);
                    }
                    if (afterDeleted != null) {
                        afterDeleted.run();
                    }
                    if (onChanged != null) {
                        onChanged.run();
                    }
                    activity.showToast(I18n.get(R.string.nsl_rules_deleted));
                })
                .create();
        confirm.show();
        activity.styleDialog(confirm);
        activity.attachDialogButtonHaptics(confirm);
        TextView pos = confirm.getButton(AlertDialog.BUTTON_POSITIVE);
        if (pos != null) {
            pos.setTextColor(activity.errorColor());
        }
    }

    private void showAppPicker(Consumer<String> onPicked) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(activity.dp(18), activity.dp(4), activity.dp(18), activity.dp(4));

        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setBackground(activity.roundRect(activity.surfaceStrongColor(), 12));
        searchRow.setPadding(activity.dp(12), 0, activity.dp(4), 0);

        ImageView searchIcon = new ImageView(activity);
        searchIcon.setImageResource(R.drawable.ic_feature_search);
        searchIcon.setColorFilter(activity.subtextColor());
        searchIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        searchRow.addView(searchIcon, new LinearLayout.LayoutParams(activity.dp(18), activity.dp(18)));

        EditText searchInput = new EditText(activity);
        searchInput.setHint(I18n.get(R.string.nsl_common_search_app_hint));
        searchInput.setTextSize(14);
        searchInput.setTextColor(activity.textColor());
        searchInput.setHintTextColor(activity.subtextColor());
        searchInput.setSingleLine(true);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        searchInput.setBackground(null);
        searchInput.setPadding(activity.dp(8), activity.dp(10), activity.dp(4), activity.dp(10));
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) {
                return false;
            }
            hideKeyboard(searchInput);
            searchInput.clearFocus();
            return true;
        });
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView clearSearch = new ImageView(activity);
        clearSearch.setImageResource(R.drawable.ic_share_clear);
        clearSearch.setColorFilter(activity.subtextColor());
        clearSearch.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
        clearSearch.setContentDescription(I18n.get(R.string.nsl_common_clear_search));
        clearSearch.setVisibility(View.INVISIBLE);
        activity.setTapClickListener(clearSearch, v -> searchInput.setText(""));
        searchRow.addView(clearSearch, new LinearLayout.LayoutParams(activity.dp(34), activity.dp(34)));

        content.addView(searchRow, PageViewUtils.matchWrap());

        TextView status = new TextView(activity);
        status.setText(I18n.get(R.string.nsl_rules_loading_apps));
        status.setTextSize(13);
        status.setTextColor(activity.subtextColor());
        status.setGravity(Gravity.CENTER);
        status.setPadding(activity.dp(12), activity.dp(20), activity.dp(12), activity.dp(20));
        content.addView(status, PageViewUtils.matchWrap());

        List<AppItem> allApps = new ArrayList<>();
        List<AppItem> visibleApps = new ArrayList<>();
        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return visibleApps.size();
            }

            @Override
            public Object getItem(int position) {
                return visibleApps.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                AppRowHolder holder;
                View row;
                if (convertView == null) {
                    LinearLayout item = new LinearLayout(activity);
                    item.setOrientation(LinearLayout.HORIZONTAL);
                    item.setGravity(Gravity.CENTER_VERTICAL);
                    item.setPadding(activity.dp(4), activity.dp(8), activity.dp(4), activity.dp(8));
                    item.setMinimumHeight(activity.dp(52));

                    ImageView icon = new ImageView(activity);
                    item.addView(icon, new LinearLayout.LayoutParams(activity.dp(32), activity.dp(32)));

                    LinearLayout textCol = new LinearLayout(activity);
                    textCol.setOrientation(LinearLayout.VERTICAL);
                    TextView label = new TextView(activity);
                    label.setTextSize(14);
                    label.setTypeface(MEDIUM_TYPEFACE);
                    label.setTextColor(activity.textColor());
                    label.setSingleLine(true);
                    label.setEllipsize(TextUtils.TruncateAt.END);
                    textCol.addView(label, PageViewUtils.matchWrap());

                    TextView pkg = new TextView(activity);
                    pkg.setTextSize(11);
                    pkg.setTextColor(activity.subtextColor());
                    pkg.setSingleLine(true);
                    pkg.setEllipsize(TextUtils.TruncateAt.END);
                    textCol.addView(pkg, PageViewUtils.matchWrap());

                    LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    colLp.leftMargin = activity.dp(10);
                    item.addView(textCol, colLp);

                    holder = new AppRowHolder(icon, label, pkg);
                    item.setTag(holder);
                    row = item;
                } else {
                    row = convertView;
                    holder = (AppRowHolder) row.getTag();
                }

                AppItem entry = visibleApps.get(position);
                holder.icon.setImageDrawable(entry.icon);
                holder.label.setText(entry.label);
                holder.pkg.setText(entry.packageName);
                return row;
            }
        };

        ListView list = new ListView(activity);
        list.setAdapter(adapter);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setVisibility(View.GONE);
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, activity.dp(320)));

        AlertDialog pickerDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_rules_pick_app))
                .setView(content)
                .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                .create();
        pickerDialog.show();
        Window window = pickerDialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        activity.styleDialog(pickerDialog);
        activity.attachDialogButtonHaptics(pickerDialog);

        Runnable applyFilter = () -> {
            String query = readTrimmed(searchInput).toLowerCase(Locale.ROOT);
            clearSearch.setVisibility(query.isEmpty() ? View.INVISIBLE : View.VISIBLE);
            visibleApps.clear();
            for (AppItem item : allApps) {
                if (query.isEmpty()
                        || item.label.toLowerCase(Locale.ROOT).contains(query)
                        || item.packageName.toLowerCase(Locale.ROOT).contains(query)) {
                    visibleApps.add(item);
                }
            }
            adapter.notifyDataSetChanged();
            if (visibleApps.isEmpty() && !allApps.isEmpty()) {
                status.setText(I18n.get(R.string.nsl_common_no_matching_apps));
                status.setVisibility(View.VISIBLE);
                list.setVisibility(View.GONE);
            } else if (!visibleApps.isEmpty()) {
                status.setVisibility(View.GONE);
                list.setVisibility(View.VISIBLE);
            }
        };

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                applyFilter.run();
            }
        });

        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < visibleApps.size()) {
                activity.performTapHaptic(view);
                onPicked.accept(visibleApps.get(position).packageName);
                pickerDialog.dismiss();
            }
        });

        Handler mainHandler = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            PackageManager pm = activity.getPackageManager();
            List<ApplicationInfo> installed = pm.getInstalledApplications(0);
            List<AppItem> loaded = new ArrayList<>(installed.size());
            for (ApplicationInfo appInfo : installed) {
                if (appInfo == null || TextUtils.isEmpty(appInfo.packageName)) {
                    continue;
                }
                CharSequence rawLabel = appInfo.loadLabel(pm);
                String label = TextUtils.isEmpty(rawLabel)
                        ? appInfo.packageName : rawLabel.toString();
                Drawable icon;
                try {
                    icon = appInfo.loadIcon(pm);
                } catch (Throwable ignored) {
                    icon = pm.getDefaultActivityIcon();
                }
                synchronized (appLabelCache) {
                    appLabelCache.put(appInfo.packageName, label);
                }
                loaded.add(new AppItem(appInfo.packageName, label, icon));
            }
            Collator collator = Collator.getInstance(Locale.CHINA);
            loaded.sort((a, b) -> {
                int cmp = collator.compare(a.label, b.label);
                return cmp != 0 ? cmp : a.packageName.compareTo(b.packageName);
            });
            mainHandler.post(() -> {
                if (activity.isDestroyed() || activity.isFinishing() || !pickerDialog.isShowing()) {
                    return;
                }
                allApps.clear();
                allApps.addAll(loaded);
                if (allApps.isEmpty()) {
                    status.setText(I18n.get(R.string.nsl_rules_no_installed_apps));
                    status.setVisibility(View.VISIBLE);
                    list.setVisibility(View.GONE);
                } else {
                    applyFilter.run();
                }
            });
        }, "notification-rule-app-picker").start();
    }

    private List<NotificationRules.Rule> loadRules() {
        List<NotificationRules.Rule> loaded = NotificationRules.load(activity);
        return loaded == null ? new ArrayList<>() : new ArrayList<>(loaded);
    }

    private String resolveAppLabel(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return "";
        }
        synchronized (appLabelCache) {
            String cached = appLabelCache.get(packageName);
            if (cached != null) {
                return cached;
            }
        }
        String resolved = packageName;
        try {
            PackageManager pm = activity.getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            CharSequence label = pm.getApplicationLabel(info);
            if (!TextUtils.isEmpty(label)) {
                resolved = label.toString();
            }
        } catch (Throwable ignored) {
        }
        synchronized (appLabelCache) {
            appLabelCache.put(packageName, resolved);
        }
        return resolved;
    }

    private static String readTrimmed(EditText input) {
        Editable text = input.getText();
        return text == null ? "" : text.toString().trim();
    }

    private void hideKeyboard(View view) {
        if (view == null || view.getWindowToken() == null) {
            return;
        }
        InputMethodManager imm = activity.getSystemService(InputMethodManager.class);
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private static final class DialogCardLayout extends LinearLayout {
        private final int maxWidthPx;

        DialogCardLayout(MainActivity activity, int maxWidthPx) {
            super(activity);
            this.maxWidthPx = maxWidthPx;
            setOrientation(VERTICAL);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int constrainedWidthSpec = widthMeasureSpec;
            int widthMode = MeasureSpec.getMode(widthMeasureSpec);
            int widthSize = MeasureSpec.getSize(widthMeasureSpec);
            if (widthSize > maxWidthPx) {
                constrainedWidthSpec = MeasureSpec.makeMeasureSpec(
                        maxWidthPx,
                        widthMode == MeasureSpec.UNSPECIFIED ? MeasureSpec.AT_MOST : widthMode);
            }

            super.onMeasure(constrainedWidthSpec, heightMeasureSpec);
        }
    }

    private static final class ConditionField {
        final LinearLayout card;
        final CheckBox check;
        final EditText input;

        ConditionField(LinearLayout card, CheckBox check, EditText input) {
            this.card = card;
            this.check = check;
            this.input = input;
        }
    }

    private static final class AppItem {
        final String packageName;
        final String label;
        final Drawable icon;

        AppItem(String packageName, String label, Drawable icon) {
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
        }
    }

    private static final class AppRowHolder {
        final ImageView icon;
        final TextView label;
        final TextView pkg;

        AppRowHolder(ImageView icon, TextView label, TextView pkg) {
            this.icon = icon;
            this.label = label;
            this.pkg = pkg;
        }
    }
}
