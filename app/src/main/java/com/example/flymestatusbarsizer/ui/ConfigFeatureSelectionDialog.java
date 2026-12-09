package com.example.flymestatusbarsizer.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.ConfigBackup;
import com.example.flymestatusbarsizer.util.I18n;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.divider.MaterialDivider;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public final class ConfigFeatureSelectionDialog {
    private static final float DIALOG_LIST_MAX_HEIGHT_RATIO = 0.52f;
    private static final Typeface MEDIUM_TYPEFACE =
            Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private ConfigFeatureSelectionDialog() {
    }

    public static void show(
            MainActivity activity,
            String title,
            String positiveLabel,
            Set<ConfigBackup.Feature> availableFeatures,
            Consumer<Set<ConfigBackup.Feature>> onConfirm) {
        List<VisibleGroup> groups = collectVisibleGroups(availableFeatures);
        Set<ConfigBackup.Feature> selected = new LinkedHashSet<>();
        for (VisibleGroup group : groups) {
            selected.addAll(group.features);
        }
        int totalCount = selected.size();

        LinearLayout dialogView = new LinearLayout(activity);
        dialogView.setOrientation(LinearLayout.VERTICAL);
        dialogView.setPadding(0, activity.dp(8), 0, 0);

        LinearLayout batchBar = new LinearLayout(activity);
        batchBar.setOrientation(LinearLayout.HORIZONTAL);
        batchBar.setGravity(Gravity.CENTER_VERTICAL);
        batchBar.setPadding(activity.dp(20), 0, activity.dp(20), activity.dp(8));

        TextView selectAllButton = createActionChip(
                activity, I18n.get(R.string.core_select_all),
                activity.primaryContainerColor(), activity.primaryDeepColor());
        TextView clearAllButton = createActionChip(
                activity, I18n.get(R.string.core_clear_all),
                activity.surfaceStrongColor(), activity.textColor());

        batchBar.addView(selectAllButton, PageViewUtils.wrapWrap());
        LinearLayout.LayoutParams clearLp = PageViewUtils.wrapWrap();
        clearLp.leftMargin = activity.dp(8);
        batchBar.addView(clearAllButton, clearLp);
        dialogView.addView(batchBar, PageViewUtils.matchWrap());

        ScrollView scrollView = createBoundedScrollView(activity, DIALOG_LIST_MAX_HEIGHT_RATIO);
        scrollView.setClipToPadding(false);
        scrollView.setPadding(activity.dp(20), activity.dp(2), activity.dp(20), activity.dp(8));

        LinearLayout categoryList = new LinearLayout(activity);
        categoryList.setOrientation(LinearLayout.VERTICAL);
        scrollView.addView(categoryList, PageViewUtils.matchWrap());
        dialogView.addView(scrollView, PageViewUtils.matchWrap());

        List<CategoryHolder> categoryHolders = new ArrayList<>(groups.size());
        Runnable syncState = () -> {
            for (CategoryHolder holder : categoryHolders) {
                holder.sync(selected);
            }
            updateBatchButtonState(selectAllButton, selected.size() < totalCount);
            updateBatchButtonState(clearAllButton, !selected.isEmpty());
        };

        for (int i = 0; i < groups.size(); i++) {
            CategoryHolder holder = buildCategoryCard(activity, groups.get(i), selected, syncState);
            categoryHolders.add(holder);
            categoryList.addView(holder.card, i == 0
                    ? PageViewUtils.matchWrap()
                    : PageViewUtils.matchWrapWithTop(activity, 8));
        }

        activity.setTapClickListener(selectAllButton, v -> {
            for (VisibleGroup group : groups) {
                selected.addAll(group.features);
            }
            syncState.run();
        });
        activity.setTapClickListener(clearAllButton, v -> {
            selected.clear();
            syncState.run();
        });
        syncState.run();

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setView(dialogView)
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(positiveLabel, null)
                .create();
        dialog.show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (selected.isEmpty()) {
                activity.showToast(I18n.get(R.string.core_backup_select_at_least_one));
                return;
            }
            dialog.dismiss();
            if (onConfirm != null) {
                onConfirm.accept(new LinkedHashSet<>(selected));
            }
        });
    }

    public static ScrollView createBoundedScrollView(MainActivity activity, float maxHeightRatio) {
        return new ScrollView(activity) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int maxHeight = (int) (activity.getResources().getDisplayMetrics().heightPixels * maxHeightRatio);
                int mode = MeasureSpec.getMode(heightMeasureSpec);
                int size = MeasureSpec.getSize(heightMeasureSpec);
                int bounded = mode == MeasureSpec.UNSPECIFIED ? maxHeight : Math.min(size, maxHeight);
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(bounded, MeasureSpec.AT_MOST));
            }
        };
    }

    private static List<VisibleGroup> collectVisibleGroups(Set<ConfigBackup.Feature> availableFeatures) {
        List<VisibleGroup> result = new ArrayList<>();
        for (ConfigBackup.Category category : ConfigBackup.CATEGORIES) {
            List<ConfigBackup.Feature> visible = new ArrayList<>();
            for (ConfigBackup.Feature feature : category.features()) {
                if (availableFeatures == null || availableFeatures.contains(feature)) {
                    visible.add(feature);
                }
            }
            if (!visible.isEmpty()) {
                result.add(new VisibleGroup(category, visible));
            }
        }
        return result;
    }

    private static CategoryHolder buildCategoryCard(
            MainActivity activity,
            VisibleGroup group,
            Set<ConfigBackup.Feature> selected,
            Runnable syncState) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(activity.roundRect(activity.surfaceStrongColor(), 16));
        card.setClipToOutline(true);

        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.setMinimumHeight(activity.dp(52));

        FrameLayout checkHitTarget = new FrameLayout(activity);
        checkHitTarget.setBackground(activity.roundRect(Color.TRANSPARENT, 16));
        MaterialCheckBox categoryCheck = createNonInteractiveCheckBox(activity);
        FrameLayout.LayoutParams checkLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        checkHitTarget.addView(categoryCheck, checkLp);
        headerRow.addView(checkHitTarget, new LinearLayout.LayoutParams(activity.dp(48), activity.dp(48)));

        LinearLayout expandTarget = new LinearLayout(activity);
        expandTarget.setOrientation(LinearLayout.HORIZONTAL);
        expandTarget.setGravity(Gravity.CENTER_VERTICAL);
        expandTarget.setMinimumHeight(activity.dp(52));
        expandTarget.setPadding(activity.dp(4), activity.dp(12), activity.dp(14), activity.dp(12));

        TextView titleView = new TextView(activity);
        titleView.setText(group.category.label());
        titleView.setTextSize(15);
        titleView.setTypeface(MEDIUM_TYPEFACE);
        titleView.setTextColor(activity.textColor());
        titleView.setMaxLines(2);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        expandTarget.addView(titleView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView expandArrow = new ImageView(activity);
        expandArrow.setImageResource(R.drawable.ic_section_expand);
        expandArrow.setColorFilter(activity.subtextColor());
        expandArrow.setRotation(-90f);
        expandArrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(activity.dp(20), activity.dp(20));
        arrowLp.leftMargin = activity.dp(8);
        expandTarget.addView(expandArrow, arrowLp);

        headerRow.addView(expandTarget, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(headerRow, PageViewUtils.matchWrap());

        LinearLayout featureSection = new LinearLayout(activity);
        featureSection.setOrientation(LinearLayout.VERTICAL);
        featureSection.setVisibility(View.GONE);
        featureSection.setPadding(0, 0, 0, activity.dp(4));

        addCardDivider(activity, featureSection, 14);

        List<FeatureHolder> featureHolders = new ArrayList<>(group.features.size());
        for (int i = 0; i < group.features.size(); i++) {
            if (i > 0) {
                addCardDivider(activity, featureSection, 54);
            }
            ConfigBackup.Feature feature = group.features.get(i);
            FeatureHolder featureHolder = buildFeatureRow(activity, feature, selected, syncState);
            featureHolders.add(featureHolder);
            featureSection.addView(featureHolder.checkBox, PageViewUtils.matchWrap());
        }
        card.addView(featureSection, PageViewUtils.matchWrap());

        activity.setTapClickListener(checkHitTarget, v -> {
            boolean allSelected = countSelected(group.features, selected) == group.features.size();
            if (allSelected) {
                selected.removeAll(group.features);
            } else {
                selected.addAll(group.features);
            }
            syncState.run();
        });

        expandTarget.setContentDescription(I18n.get(R.string.core_section_collapsed_cd_fmt, group.category.label()));
        activity.setTapClickListener(expandTarget, v -> {
            boolean expand = featureSection.getVisibility() != View.VISIBLE;
            featureSection.setVisibility(expand ? View.VISIBLE : View.GONE);
            expandArrow.animate().rotation(expand ? 0f : -90f).setDuration(150).start();
            expandTarget.setContentDescription(I18n.get(
                    expand ? R.string.core_section_expanded_cd_fmt : R.string.core_section_collapsed_cd_fmt,
                    group.category.label()));
        });

        return new CategoryHolder(group, card, checkHitTarget, categoryCheck, featureHolders);
    }

    private static FeatureHolder buildFeatureRow(
            MainActivity activity,
            ConfigBackup.Feature feature,
            Set<ConfigBackup.Feature> selected,
            Runnable syncState) {
        MaterialCheckBox checkBox = new MaterialCheckBox(activity);
        checkBox.setText(feature.label());
        checkBox.setTextSize(14);
        checkBox.setTextColor(activity.textColor());
        checkBox.setGravity(Gravity.CENTER_VERTICAL);
        checkBox.setMinimumHeight(activity.dp(48));
        checkBox.setPaddingRelative(activity.dp(20), activity.dp(4), activity.dp(14), activity.dp(4));
        checkBox.setClipToOutline(false);
        checkBox.setHapticFeedbackEnabled(true);
        checkBox.setOnClickListener(v -> {
            activity.performTapHaptic(v);
            if (checkBox.isChecked()) {
                selected.add(feature);
            } else {
                selected.remove(feature);
            }
            syncState.run();
        });

        return new FeatureHolder(feature, checkBox);
    }

    private static MaterialCheckBox createNonInteractiveCheckBox(MainActivity activity) {
        MaterialCheckBox checkBox = new MaterialCheckBox(activity);
        checkBox.setCenterIfNoTextEnabled(true);
        checkBox.setClickable(false);
        checkBox.setFocusable(false);
        checkBox.setBackground(null);
        checkBox.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return checkBox;
    }

    private static TextView createActionChip(
            MainActivity activity, String label, int backgroundColor, int textColor) {
        TextView view = new TextView(activity);
        view.setText(label);
        view.setTextSize(13);
        view.setTypeface(MEDIUM_TYPEFACE);
        view.setTextColor(textColor);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(activity.dp(34));
        view.setPadding(activity.dp(14), activity.dp(6), activity.dp(14), activity.dp(6));
        view.setBackground(activity.roundRect(backgroundColor, 16));
        return view;
    }

    private static void addCardDivider(MainActivity activity, LinearLayout parent, int insetStartDp) {
        MaterialDivider divider = new MaterialDivider(activity);
        divider.setDividerColor(activity.surfaceSoftColor());
        divider.setDividerThickness(activity.dp(1));
        divider.setDividerInsetStart(activity.dp(insetStartDp));
        divider.setDividerInsetEnd(activity.dp(14));
        parent.addView(divider, PageViewUtils.matchWrap());
    }

    private static void updateBatchButtonState(TextView button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.45f);
    }

    private static int countSelected(
            List<ConfigBackup.Feature> features, Set<ConfigBackup.Feature> selected) {
        int count = 0;
        for (ConfigBackup.Feature feature : features) {
            if (selected.contains(feature)) {
                count++;
            }
        }
        return count;
    }

    private record VisibleGroup(ConfigBackup.Category category, List<ConfigBackup.Feature> features) {
    }

    private static final class CategoryHolder {
        final VisibleGroup group;
        final LinearLayout card;
        final View checkHitTarget;
        final MaterialCheckBox categoryCheck;
        final List<FeatureHolder> featureHolders;

        CategoryHolder(
                VisibleGroup group,
                LinearLayout card,
                View checkHitTarget,
                MaterialCheckBox categoryCheck,
                List<FeatureHolder> featureHolders) {
            this.group = group;
            this.card = card;
            this.checkHitTarget = checkHitTarget;
            this.categoryCheck = categoryCheck;
            this.featureHolders = featureHolders;
        }

        void sync(Set<ConfigBackup.Feature> selected) {
            int count = countSelected(group.features, selected);
            int state;
            String stateDesc;
            if (count == 0) {
                state = MaterialCheckBox.STATE_UNCHECKED;
                stateDesc = I18n.get(R.string.core_checkbox_state_unchecked);
            } else if (count == group.features.size()) {
                state = MaterialCheckBox.STATE_CHECKED;
                stateDesc = I18n.get(R.string.core_checkbox_state_all_checked);
            } else {
                state = MaterialCheckBox.STATE_INDETERMINATE;
                stateDesc = I18n.get(R.string.core_checkbox_state_partial);
            }
            if (categoryCheck.getCheckedState() != state) {
                categoryCheck.setCheckedState(state);
            }
            checkHitTarget.setContentDescription(I18n.get(
                    R.string.core_action_target_cd_fmt, group.category.label(), stateDesc));
            for (FeatureHolder featureHolder : featureHolders) {
                boolean checked = selected.contains(featureHolder.feature);
                if (featureHolder.checkBox.isChecked() != checked) {
                    featureHolder.checkBox.setChecked(checked);
                }
            }
        }
    }

    private record FeatureHolder(ConfigBackup.Feature feature, MaterialCheckBox checkBox) { }
}
