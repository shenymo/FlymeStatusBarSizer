package com.example.flymestatusbarsizer.feature.ime;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.RemoteSettingsSync;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import android.content.ClipData;
import android.inputmethodservice.InputMethodService;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ScrollView;
import com.google.android.material.materialswitch.MaterialSwitch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.libxposed.service.XposedService;

public final class ImeToolbarEditor {
    private static final String PHONE_PACKAGE = "com.android.phone";
    private final MainActivity activity;
    private final ArrayList<String> buttonSlots = new ArrayList<>();
    private final ArrayList<String> textSlots = new ArrayList<>();

    private LinearLayout buttonContainer;
    private LinearLayout buttonPoolContainer;
    private LinearLayout buttonSlotContainer;
    private LinearLayout textSlotContainer;
    private LinearLayout textSlotSection;
    private TextView applyButton;
    private TextView applyStateView;
    private String appliedSlotsSerialized = SettingsStore.DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS;
    private String appliedTextSlotsSerialized = SettingsStore.DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS;

    public ImeToolbarEditor(MainActivity activity) {
        this.activity = activity;
    }

    public LinearLayout buildSettingsContent() {
        LinearLayout details = new LinearLayout(activity);
        details.setOrientation(LinearLayout.VERTICAL);

        activity.addActionButtonRow(details, I18n.get(activity, R.string.hk_ime_scope_title),
                I18n.get(activity, R.string.hk_ime_scope_desc),
                I18n.get(activity, R.string.hk_common_manage), this::showImeScopes);
        activity.addDivider(details);
        MaterialSwitch expansionSwitch = activity.addSwitchRow(details,
                I18n.get(activity, R.string.hk_ime_expansion_title),
                I18n.get(activity, R.string.hk_ime_expansion_desc),
                SettingsStore.KEY_IME_CONTROL_BAR_EXPANSION_ENABLED,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_EXPANSION_ENABLED,
                (buttonView, isChecked) -> {
                    if (textSlotSection != null) {
                        textSlotSection.setVisibility(isChecked ? View.VISIBLE : View.GONE);
                    }
                });
        activity.addDivider(details);

        buttonContainer = new LinearLayout(activity);
        buttonContainer.setOrientation(LinearLayout.VERTICAL);
        buttonContainer.setPadding(0, activity.dp(8), 0, 0);
        details.addView(buttonContainer, activity.matchWrap());
        loadConfig();
        renderEditor();
        textSlotSection.setVisibility(expansionSwitch.isChecked() ? View.VISIBLE : View.GONE);

        activity.addDivider(details);
        LinearLayout appearanceContent = new LinearLayout(activity);
        appearanceContent.setOrientation(LinearLayout.VERTICAL);
        activity.addChoiceRow(appearanceContent,
                I18n.get(activity, R.string.hk_ime_landscape_floating_mode_title),
                I18n.get(activity, R.string.hk_ime_landscape_floating_mode_desc),
                SettingsStore.KEY_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_LANDSCAPE_FLOATING_MODE,
                new int[]{
                        SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_FOLLOW,
                        SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_COMPACT,
                        SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_HIDE,
                        SettingsStore.IME_CONTROL_BAR_LANDSCAPE_FLOATING_DEFAULT
                },
                new String[]{
                        I18n.get(activity, R.string.hk_ime_landscape_floating_mode_follow),
                        I18n.get(activity, R.string.hk_ime_landscape_floating_mode_compact),
                        I18n.get(activity, R.string.hk_ime_landscape_floating_mode_hide),
                        I18n.get(activity, R.string.hk_ime_landscape_floating_mode_default)
                });
        activity.addDivider(appearanceContent);
        activity.addApplySliderRow(appearanceContent, I18n.get(activity, R.string.hk_ime_icon_size),
                null,
                SettingsStore.KEY_IME_CONTROL_BAR_ICON_SCALE_PERCENT,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_SCALE_PERCENT,
                60, 180, "%");
        activity.addDivider(appearanceContent);
        activity.addApplySliderRow(appearanceContent, I18n.get(activity, R.string.hk_ime_icon_alpha),
                I18n.get(activity, R.string.hk_ime_icon_alpha_desc),
                SettingsStore.KEY_IME_CONTROL_BAR_ICON_ALPHA_PERCENT,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_ICON_ALPHA_PERCENT,
                10, 100, "%");
        activity.addDivider(appearanceContent);
        activity.addApplyPositionOffsetSliderRow(appearanceContent, I18n.get(activity, R.string.hk_ime_y_offset),
                I18n.get(activity, R.string.hk_ime_y_offset_desc),
                SettingsStore.KEY_IME_CONTROL_BAR_Y_OFFSET_DP,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_Y_OFFSET_DP * 10);
        appearanceContent.setVisibility(View.GONE);

        LinearLayout appearanceHeader = new LinearLayout(activity);
        appearanceHeader.setOrientation(LinearLayout.HORIZONTAL);
        appearanceHeader.setGravity(Gravity.CENTER_VERTICAL);
        appearanceHeader.setMinimumHeight(activity.dp(52));
        appearanceHeader.setPadding(activity.dp(4), activity.dp(8), activity.dp(4), activity.dp(8));
        TextView appearanceTitle = new TextView(activity);
        appearanceTitle.setText(I18n.get(activity, R.string.hk_ime_appearance_title));
        appearanceTitle.setTextColor(activity.textColor());
        appearanceTitle.setTextSize(16);
        appearanceTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        appearanceHeader.addView(appearanceTitle, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        ImageView appearanceArrow = new ImageView(activity);
        appearanceArrow.setImageResource(R.drawable.ic_section_expand);
        appearanceArrow.setRotation(-90f);
        appearanceArrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        appearanceHeader.addView(appearanceArrow, new LinearLayout.LayoutParams(
                activity.dp(24), activity.dp(24)));
        appearanceHeader.setContentDescription(I18n.get(activity, R.string.hk_ime_appearance_collapsed_desc));
        activity.setTapClickListener(appearanceHeader, v -> {
            boolean expand = appearanceContent.getVisibility() != View.VISIBLE;
            appearanceContent.setVisibility(expand ? View.VISIBLE : View.GONE);
            appearanceArrow.setRotation(expand ? 0f : -90f);
            appearanceHeader.setContentDescription(I18n.get(activity, expand
                    ? R.string.hk_ime_appearance_expanded_desc
                    : R.string.hk_ime_appearance_collapsed_desc));
        });
        details.addView(appearanceHeader, activity.matchWrap());
        details.addView(appearanceContent, activity.matchWrap());
        return details;
    }

    public LinearLayout buildVerificationCodeSettingsContent() {
        LinearLayout details = new LinearLayout(activity);
        details.setOrientation(LinearLayout.VERTICAL);

        activity.addActionButtonRow(details, I18n.get(activity, R.string.hk_ime_phone_scope_title),
                I18n.get(activity, R.string.hk_ime_phone_scope_desc),
                I18n.get(activity, R.string.hk_common_manage), this::showPhoneScope);
        activity.addDivider(details);
        activity.addSwitchRow(details, I18n.get(activity, R.string.hk_ime_otp_title),
                I18n.get(activity, R.string.hk_ime_otp_desc),
                SettingsStore.KEY_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED,
                SettingsStore.DEFAULT_IME_VERIFICATION_CODE_AUTO_COPY_ENABLED);
        return details;
    }

    private void showImeScopes() {
        showScopeDialog(false);
    }

    private void showPhoneScope() {
        showScopeDialog(true);
    }

    private void showScopeDialog(boolean phoneOnly) {
        activity.showToast(I18n.get(activity, phoneOnly
                ? R.string.hk_ime_loading_phone_scope
                : R.string.hk_ime_loading_ime_scope));
        new Thread(() -> {
            Set<String> enabledScope = RemoteSettingsSync.readEnabledScope();
            List<InputMethodInfo> inputMethods = new ArrayList<>();
            if (!phoneOnly) {
                InputMethodManager manager = (InputMethodManager)
                        activity.getSystemService(InputMethodService.INPUT_METHOD_SERVICE);
                if (manager != null) {
                    inputMethods = manager.getEnabledInputMethodList();
                }
            }
            List<InputMethodInfo> scopes = inputMethods;
            activity.runOnUiThread(() -> renderScopes(scopes, enabledScope, phoneOnly));
        }, "ime-scope-reader").start();
    }

    private void renderScopes(List<InputMethodInfo> inputMethods, Set<String> enabledScope,
            boolean phoneOnly) {
        if (enabledScope == null) {
            activity.showToast(I18n.get(activity, R.string.hk_ime_lsposed_unavailable));
            return;
        }
        if (!phoneOnly && inputMethods.isEmpty()) {
            activity.showToast(I18n.get(activity, R.string.hk_ime_no_enabled_ime));
            return;
        }
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        Set<String> displayedPackages = new HashSet<>();
        if (phoneOnly && displayedPackages.add(PHONE_PACKAGE)) {
            addScopeCheckbox(list, I18n.get(activity, R.string.hk_ime_phone_scope_item), PHONE_PACKAGE,
                    enabledScope.contains(PHONE_PACKAGE));
        }
        for (InputMethodInfo inputMethod : inputMethods) {
            String packageName = inputMethod.getPackageName();
            if (!displayedPackages.add(packageName)) {
                continue;
            }
            addScopeCheckbox(list,
                    inputMethod.loadLabel(activity.getPackageManager()).toString(),
                    packageName, enabledScope.contains(packageName));
        }
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(list);
        new android.app.AlertDialog.Builder(activity)
                .setTitle(I18n.get(activity, phoneOnly
                        ? R.string.hk_ime_phone_scope_title
                        : R.string.hk_ime_scope_title))
                .setView(scroll)
                .setPositiveButton(I18n.get(activity, R.string.hk_common_done), null)
                .show();
    }

    private void addScopeCheckbox(LinearLayout list, String label, String packageName,
            boolean enabled) {
        CheckBox checkbox = new CheckBox(activity);
        checkbox.setText(label + "\n" + packageName);
        checkbox.setTextColor(activity.textColor());
        checkbox.setMinHeight(activity.dp(52));
        checkbox.setChecked(enabled);
        checkbox.setOnCheckedChangeListener((button, checked) -> {
            button.setEnabled(false);
            if (checked) {
                RemoteSettingsSync.requestScope(List.of(packageName),
                        new XposedService.OnScopeEventListener() {
                            @Override
                            public void onScopeRequestApproved(List<String> approved) {
                                activity.runOnUiThread(() -> {
                                    button.setEnabled(true);
                                    button.setChecked(true);
                                    activity.showToast(I18n.get(activity, R.string.hk_ime_scope_added));
                                });
                            }

                            @Override
                            public void onScopeRequestFailed(String message) {
                                activity.runOnUiThread(() -> {
                                    button.setEnabled(true);
                                    button.setChecked(false);
                                    activity.showToast(I18n.get(activity, R.string.hk_ime_scope_add_failed, message));
                                });
                            }
                        });
            } else {
                RemoteSettingsSync.removeScope(List.of(packageName));
                button.setEnabled(true);
                activity.showToast(I18n.get(activity, R.string.hk_ime_scope_removed));
            }
        });
        list.addView(checkbox, activity.matchWrap());
    }

    private void loadConfig() {
        appliedSlotsSerialized = activity.readStringSetting(
                SettingsStore.KEY_IME_CONTROL_BAR_BUTTON_SLOTS,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_BUTTON_SLOTS);
        appliedTextSlotsSerialized = activity.readStringSetting(
                SettingsStore.KEY_IME_CONTROL_BAR_TEXT_SLOTS,
                SettingsStore.DEFAULT_IME_CONTROL_BAR_TEXT_SLOTS);
        buttonSlots.clear();
        buttonSlots.addAll(ImeToolbarSpec.resolveButtonSlots(appliedSlotsSerialized));
        textSlots.clear();
        textSlots.addAll(ImeToolbarSpec.resolveTextSlots(appliedTextSlotsSerialized));
        appliedTextSlotsSerialized = ImeToolbarSpec.serializeTextSlots(textSlots);
        removeTextActionsFromButtonSlots();
    }

    private void renderEditor() {
        if (buttonContainer == null) {
            return;
        }
        buttonContainer.removeAllViews();
        buttonPoolContainer = new LinearLayout(activity);
        buttonPoolContainer.setOrientation(LinearLayout.VERTICAL);
        buttonPoolContainer.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        buttonPoolContainer.setBackground(buildPoolBackground(false));
        buttonPoolContainer.setOnDragListener(this::handlePoolDrag);
        buttonContainer.addView(buttonPoolContainer, activity.matchWrapWithTop(8));

        textSlotSection = new LinearLayout(activity);
        textSlotSection.setOrientation(LinearLayout.VERTICAL);
        TextView textSlotTitle = new TextView(activity);
        textSlotTitle.setText(I18n.get(activity, R.string.hk_ime_expansion_slots));
        textSlotTitle.setTextColor(activity.subtextColor());
        textSlotTitle.setTextSize(13);
        textSlotTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textSlotSection.addView(textSlotTitle, activity.matchWrap());
        textSlotContainer = new LinearLayout(activity);
        textSlotContainer.setOrientation(LinearLayout.HORIZONTAL);
        textSlotContainer.setPadding(0, activity.dp(8), 0, 0);
        textSlotSection.addView(textSlotContainer, activity.matchWrap());
        buttonContainer.addView(textSlotSection, activity.matchWrapWithTop(8));

        TextView buttonSlotTitle = new TextView(activity);
        buttonSlotTitle.setText(I18n.get(activity, R.string.hk_ime_main_slots));
        buttonSlotTitle.setTextColor(activity.subtextColor());
        buttonSlotTitle.setTextSize(13);
        buttonSlotTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        buttonContainer.addView(buttonSlotTitle, activity.matchWrapWithTop(12));
        buttonSlotContainer = new LinearLayout(activity);
        buttonSlotContainer.setOrientation(LinearLayout.HORIZONTAL);
        buttonSlotContainer.setPadding(0, activity.dp(8), 0, 0);
        buttonContainer.addView(buttonSlotContainer, activity.matchWrap());

        LinearLayout actionRow = new LinearLayout(activity);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);
        actionRow.setPadding(0, activity.dp(8), 0, 0);

        applyStateView = new TextView(activity);
        applyStateView.setTextColor(activity.subtextColor());
        applyStateView.setTextSize(12);
        actionRow.addView(applyStateView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        applyButton = activity.filledButton(I18n.get(activity, R.string.core_action_apply), activity.primaryColor(), android.graphics.Color.WHITE);
        activity.setTapClickListener(applyButton, v -> applyConfig());
        actionRow.addView(applyButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        buttonContainer.addView(actionRow, activity.matchWrap());
        syncEditor();
    }

    private void syncEditor() {
        renderPool();
        renderSlots();
        renderTextSlots();
        syncApplyState();
    }

    private void renderPool() {
        if (buttonPoolContainer == null) {
            return;
        }
        buttonPoolContainer.removeAllViews();
        ArrayList<String> poolButtons = ImeToolbarSpec.getAllButtons();
        for (String slotButton : buttonSlots) {
            if (!TextUtils.isEmpty(slotButton)) {
                poolButtons.remove(slotButton);
            }
        }
        for (String slotButton : textSlots) {
            if (!TextUtils.isEmpty(slotButton)) {
                poolButtons.remove(slotButton);
            }
        }
        if (poolButtons.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText(I18n.get(activity, R.string.hk_ime_pool_empty));
            empty.setTextColor(activity.subtextColor());
            empty.setTextSize(13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, activity.dp(8), 0, activity.dp(8));
            buttonPoolContainer.addView(empty, activity.matchWrap());
            return;
        }
        for (int i = 0; i < poolButtons.size(); i += MainActivity.IME_CONTROL_BAR_POOL_ROW_ITEM_COUNT) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            if (i > 0) {
                row.setPadding(0, activity.dp(6), 0, 0);
            }
            for (int j = 0; j < MainActivity.IME_CONTROL_BAR_POOL_ROW_ITEM_COUNT; j++) {
                int index = i + j;
                if (index >= poolButtons.size()) {
                    View spacer = new View(activity);
                    row.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));
                    continue;
                }
                TextView item = buildPoolItem(poolButtons.get(index));
                LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (j > 0) {
                    itemLp.leftMargin = activity.dp(8);
                }
                row.addView(item, itemLp);
            }
            buttonPoolContainer.addView(row, activity.matchWrap());
        }
    }

    private TextView buildPoolItem(String button) {
        TextView item = new TextView(activity);
        item.setText(ImeToolbarSpec.getButtonLabel(button));
        activity.addSearchItem(item, ImeToolbarSpec.getButtonLabel(button), I18n.get(activity, R.string.hk_ime_search_button));
        item.setTextColor(activity.textColor());
        item.setTextSize(14);
        item.setGravity(Gravity.CENTER);
        item.setMinHeight(activity.dp(40));
        item.setPadding(activity.dp(8), activity.dp(8), activity.dp(8), activity.dp(8));
        item.setBackground(activity.outlinedRect(activity.surfaceColor(), activity.strokeColor(), 1, 18));
        item.setOnLongClickListener(v -> startDrag(v, button, -1, false));
        return item;
    }

    private void renderSlots() {
        if (buttonSlotContainer == null) {
            return;
        }
        buttonSlotContainer.removeAllViews();
        for (int i = 0; i < ImeToolbarSpec.getButtonSlotCount(); i++) {
            String button = i < buttonSlots.size() ? buttonSlots.get(i) : null;
            int span = ImeToolbarSpec.getButtonSpan(button);
            View slotView = buildSlotView(i, button, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, span);
            if (i > 0) {
                lp.leftMargin = activity.dp(6);
            }
            buttonSlotContainer.addView(slotView, lp);
            if (span > 1) {
                i += span - 1;
            }
        }
    }

    private void renderTextSlots() {
        if (textSlotContainer == null) {
            return;
        }
        textSlotContainer.removeAllViews();
        for (int i = 0; i < ImeToolbarSpec.getButtonSlotCount(); i++) {
            String button = i < textSlots.size() ? textSlots.get(i) : null;
            int span = ImeToolbarSpec.getButtonSpan(button);
            View slotView = buildSlotView(i, button, true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, span);
            if (i > 0) {
                lp.leftMargin = activity.dp(6);
            }
            textSlotContainer.addView(slotView, lp);
            if (span > 1) {
                i += span - 1;
            }
        }
    }

    private View buildSlotView(int slotIndex, String button, boolean textRow) {
        ArrayList<String> slots = textRow ? textSlots : buttonSlots;
        boolean covered = isCoveredByWideButton(slots, slotIndex);
        LinearLayout slot = new LinearLayout(activity);
        slot.setOrientation(LinearLayout.VERTICAL);
        slot.setGravity(Gravity.CENTER);
        slot.setPadding(activity.dp(4), activity.dp(8), activity.dp(4), activity.dp(8));
        slot.setMinimumHeight(activity.dp(60));
        slot.setTag(Integer.valueOf(slotIndex));
        slot.setBackground(buildSlotBackground(!TextUtils.isEmpty(button) || covered, false));
        slot.setOnDragListener((target, event) -> handleSlotDrag(target, event, textRow));
        if (!TextUtils.isEmpty(button) && !covered) {
            activity.addSearchItem(slot, ImeToolbarSpec.getButtonLabel(button),
                    I18n.get(activity, textRow ? R.string.hk_ime_search_text : R.string.hk_ime_search_button));
            slot.setOnLongClickListener(v -> startDrag(v, button, slotIndex, textRow));
        }

        TextView label = new TextView(activity);
        label.setText(covered ? I18n.get(activity, R.string.hk_ime_slot_occupied)
                : (TextUtils.isEmpty(button) ? I18n.get(activity, R.string.hk_ime_slot_empty)
                        : ImeToolbarSpec.getButtonLabel(button)));
        label.setTextColor((TextUtils.isEmpty(button) && !covered) ? activity.subtextColor() : activity.textColor());
        label.setTextSize((TextUtils.isEmpty(button) && !covered) ? 11 : 13);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        slot.addView(label, activity.matchWrap());
        return slot;
    }

    private boolean startDrag(View view, String button, int sourceSlotIndex,
            boolean sourceTextRow) {
        if (view == null || TextUtils.isEmpty(button)) {
            return false;
        }
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        ClipData data = ClipData.newPlainText(MainActivity.IME_CONTROL_BAR_DRAG_LABEL, button);
        DragState state = new DragState(view, button, sourceSlotIndex, sourceTextRow);
        View.DragShadowBuilder shadow = new View.DragShadowBuilder(view);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            view.startDragAndDrop(data, shadow, state, 0);
        } else {
            view.startDrag(data, shadow, state, 0);
        }
        view.setAlpha(0.55f);
        return true;
    }

    private boolean handlePoolDrag(View target, DragEvent event) {
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                return event.getLocalState() instanceof DragState;
            case DragEvent.ACTION_DRAG_ENTERED:
                target.setBackground(buildPoolBackground(true));
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                target.setBackground(buildPoolBackground(false));
                return true;
            case DragEvent.ACTION_DROP:
                target.setBackground(buildPoolBackground(false));
                DragState state = event.getLocalState() instanceof DragState
                        ? (DragState) event.getLocalState() : null;
                if (state == null || state.sourceSlotIndex < 0) {
                    return false;
                }
                removeButtonFromSlots(state.button);
                syncEditor();
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                target.setBackground(buildPoolBackground(false));
                restoreDraggedView(event.getLocalState());
                return true;
            default:
                return true;
        }
    }

    private boolean handleSlotDrag(View target, DragEvent event, boolean textRow) {
        if (!(target.getTag() instanceof Integer)) {
            return false;
        }
        int slotIndex = (Integer) target.getTag();
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                DragState dragState = event.getLocalState() instanceof DragState
                        ? (DragState) event.getLocalState() : null;
                return dragState != null
                        && (!textRow || ImeToolbarSpec.isTextContentAction(dragState.button));
            case DragEvent.ACTION_DRAG_ENTERED:
                target.setBackground(buildSlotBackground(isOccupied(textRow ? textSlots : buttonSlots,
                        slotIndex), true));
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                target.setBackground(buildSlotBackground(isOccupied(textRow ? textSlots : buttonSlots,
                        slotIndex), false));
                return true;
            case DragEvent.ACTION_DROP:
                target.setBackground(buildSlotBackground(isOccupied(textRow ? textSlots : buttonSlots,
                        slotIndex), false));
                DragState state = event.getLocalState() instanceof DragState
                        ? (DragState) event.getLocalState() : null;
                if (state == null || (textRow
                        && !ImeToolbarSpec.isTextContentAction(state.button))) {
                    return false;
                }
                moveButtonToSlot(state, slotIndex, textRow);
                syncEditor();
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                target.setBackground(buildSlotBackground(isOccupied(textRow ? textSlots : buttonSlots,
                        slotIndex), false));
                restoreDraggedView(event.getLocalState());
                return true;
            default:
                return true;
        }
    }

    private void moveButtonToSlot(DragState state, int targetSlotIndex, boolean targetTextRow) {
        String button = state.button;
        ArrayList<String> targetSlots = targetTextRow ? textSlots : buttonSlots;
        ArrayList<String> sourceSlots = state.sourceTextRow ? textSlots : buttonSlots;
        if (TextUtils.isEmpty(button) || (targetTextRow
                && !ImeToolbarSpec.isTextContentAction(button))
                || targetSlotIndex < 0 || targetSlotIndex >= targetSlots.size()) {
            return;
        }
        int span = ImeToolbarSpec.getButtonSpan(button);
        if (targetSlotIndex + span > targetSlots.size()) {
            targetSlotIndex = targetSlots.size() - span;
        }
        int sourceSlotIndex = state.sourceSlotIndex < 0
                ? -1 : findButtonSlotIndex(sourceSlots, button);
        if (sourceSlots == targetSlots && sourceSlotIndex == targetSlotIndex) {
            return;
        }
        if (sourceSlotIndex >= 0) {
            clearButtonSpan(sourceSlots, sourceSlotIndex);
        }
        for (int i = 0; i < span; i++) {
            clearSlotOrOwner(targetSlots, targetSlotIndex + i);
        }
        targetSlots.set(targetSlotIndex, button);
        if (targetTextRow) {
            normalizeTextSlots();
        } else {
            normalizeButtonSlots();
        }
    }

    private void removeButtonFromSlots(String button) {
        int slotIndex = findButtonSlotIndex(buttonSlots, button);
        if (slotIndex >= 0) {
            clearButtonSpan(buttonSlots, slotIndex);
            normalizeButtonSlots();
        }
        slotIndex = findButtonSlotIndex(textSlots, button);
        if (slotIndex >= 0) {
            clearButtonSpan(textSlots, slotIndex);
            normalizeTextSlots();
        }
    }

    private void removeTextActionsFromButtonSlots() {
        for (int i = 0; i < textSlots.size(); i++) {
            String button = textSlots.get(i);
            if (!TextUtils.isEmpty(button)) {
                int lowerIndex = findButtonSlotIndex(buttonSlots, button);
                if (lowerIndex >= 0) {
                    clearButtonSpan(buttonSlots, lowerIndex);
                }
            }
        }
        normalizeButtonSlots();
    }

    private int findButtonSlotIndex(ArrayList<String> slots, String button) {
        if (TextUtils.isEmpty(button)) {
            return -1;
        }
        for (int i = 0; i < slots.size(); i++) {
            if (button.equals(slots.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private boolean isOccupied(ArrayList<String> slots, int slotIndex) {
        return slotIndex < slots.size()
                && (!TextUtils.isEmpty(slots.get(slotIndex))
                        || isCoveredByWideButton(slots, slotIndex));
    }

    private boolean isCoveredByWideButton(ArrayList<String> slots, int slotIndex) {
        int owner = findWideButtonOwner(slots, slotIndex);
        return owner >= 0 && owner != slotIndex;
    }

    private int findWideButtonOwner(ArrayList<String> slots, int slotIndex) {
        for (int i = 0; i < slots.size(); i++) {
            String button = slots.get(i);
            int span = ImeToolbarSpec.getButtonSpan(button);
            if (!TextUtils.isEmpty(button) && span > 1 && slotIndex >= i && slotIndex < i + span) {
                return i;
            }
        }
        return -1;
    }

    private void clearSlotOrOwner(ArrayList<String> slots, int slotIndex) {
        int owner = findWideButtonOwner(slots, slotIndex);
        if (owner >= 0) {
            clearButtonSpan(slots, owner);
        } else if (slotIndex >= 0 && slotIndex < slots.size()) {
            slots.set(slotIndex, null);
        }
    }

    private void clearButtonSpan(ArrayList<String> slots, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= slots.size()) {
            return;
        }
        String button = slots.get(slotIndex);
        int span = ImeToolbarSpec.getButtonSpan(button);
        for (int i = 0; i < span && slotIndex + i < slots.size(); i++) {
            slots.set(slotIndex + i, null);
        }
    }

    private void normalizeButtonSlots() {
        ArrayList<String> normalized =
                ImeToolbarSpec.resolveButtonSlots(ImeToolbarSpec.serializeButtonSlots(buttonSlots));
        buttonSlots.clear();
        buttonSlots.addAll(normalized);
    }

    private void normalizeTextSlots() {
        ArrayList<String> normalized =
                ImeToolbarSpec.resolveTextSlots(ImeToolbarSpec.serializeTextSlots(textSlots));
        textSlots.clear();
        textSlots.addAll(normalized);
    }

    private android.graphics.drawable.GradientDrawable buildPoolBackground(boolean active) {
        int background = active ? activity.surfaceStrongColor() : activity.surfaceSoftColor();
        int stroke = active ? activity.featureStrokeColor() : activity.strokeColor();
        return activity.outlinedRect(background, stroke, 1, 22);
    }

    private android.graphics.drawable.GradientDrawable buildSlotBackground(boolean occupied, boolean active) {
        int background = active
                ? activity.surfaceStrongColor()
                : (occupied ? activity.featureSurfaceColor() : activity.surfaceColor());
        int stroke = active
                ? activity.featureStrokeColor()
                : (occupied ? activity.primaryContainerColor() : activity.strokeColor());
        return activity.outlinedRect(background, stroke, 1, 18);
    }

    private void restoreDraggedView(Object localState) {
        if (!(localState instanceof DragState)) {
            return;
        }
        View sourceView = ((DragState) localState).sourceView;
        if (sourceView != null) {
            sourceView.setAlpha(1f);
        }
    }

    private boolean hasPendingChanges() {
        return !TextUtils.equals(ImeToolbarSpec.serializeButtonSlots(buttonSlots), appliedSlotsSerialized)
                || !TextUtils.equals(ImeToolbarSpec.serializeTextSlots(textSlots),
                        appliedTextSlotsSerialized);
    }

    private void syncApplyState() {
        boolean changed = hasPendingChanges();
        if (applyStateView != null) {
            applyStateView.setText(I18n.get(activity, changed
                    ? R.string.hk_ime_pending_changes
                    : R.string.hk_ime_changes_applied));
            applyStateView.setTextColor(changed ? activity.primaryColor() : activity.subtextColor());
        }
        if (applyButton != null) {
            applyButton.setEnabled(changed);
            applyButton.setAlpha(changed ? 1f : 0.55f);
        }
    }

    private void applyConfig() {
        if (!hasPendingChanges()) {
            activity.showToast(I18n.get(activity, R.string.hk_ime_no_new_changes));
            return;
        }
        saveConfig();
        syncApplyState();
        activity.showToast(I18n.get(activity, R.string.hk_ime_layout_applied));
    }

    private void saveConfig() {
        appliedSlotsSerialized = ImeToolbarSpec.serializeButtonSlots(buttonSlots);
        appliedTextSlotsSerialized = ImeToolbarSpec.serializeTextSlots(textSlots);
        SharedPreferences.Editor editor = activity.prefs().edit();
        editor.putString(SettingsStore.KEY_IME_CONTROL_BAR_BUTTON_SLOTS, appliedSlotsSerialized);
        editor.putString(SettingsStore.KEY_IME_CONTROL_BAR_TEXT_SLOTS, appliedTextSlotsSerialized);
        editor.remove(SettingsStore.KEY_IME_CONTROL_BAR_BUTTON_ORDER);
        editor.remove(SettingsStore.KEY_IME_CONTROL_BAR_HIDDEN_BUTTONS);
        editor.remove(SettingsStore.KEY_IME_CONTROL_BAR_ALIGNMENT);
        editor.apply();
        SettingsStore.notifyChanged(activity);
        activity.invalidatePreview();
    }

    private static final class DragState {
        private final View sourceView;
        private final String button;
        private final int sourceSlotIndex;
        private final boolean sourceTextRow;

        private DragState(View sourceView, String button, int sourceSlotIndex,
                boolean sourceTextRow) {
            this.sourceView = sourceView;
            this.button = button;
            this.sourceSlotIndex = sourceSlotIndex;
            this.sourceTextRow = sourceTextRow;
        }
    }
}
