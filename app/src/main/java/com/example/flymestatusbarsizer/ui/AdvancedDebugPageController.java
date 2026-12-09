package com.example.flymestatusbarsizer.ui;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.google.android.material.card.MaterialCardView;

public final class AdvancedDebugPageController {
    private AdvancedDebugPageController() {
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        View moduleStatusCard = buildModuleStatusCard(activity);
        activity.bindModuleStatusCard(moduleStatusCard);
        root.addView(moduleStatusCard, PageViewUtils.matchWrap());
        root.addView(activity.createAdvancedToolsCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createConfigManagementCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createPerformanceDebugCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createOneMindPerfControlCard(), PageViewUtils.matchWrapWithTop(activity, 8));
        root.addView(activity.createMzSafeOptimizationCard(), PageViewUtils.matchWrapWithTop(activity, 8));
    }

    private static View buildModuleStatusCard(MainActivity activity) {
        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0f);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(24));
        card.setCardBackgroundColor(activity.surfaceSoftColor());
        card.setContentPadding(activity.dp(16), activity.dp(12), activity.dp(16), activity.dp(12));

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text(activity, I18n.get(R.string.core_page_module_status_title), 15, activity.textColor());
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        header.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ProgressBar loading = new ProgressBar(activity, null, android.R.attr.progressBarStyleSmall);
        loading.setIndeterminate(true);
        loading.setIndeterminateTintList(ColorStateList.valueOf(activity.primaryColor()));
        loading.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams loadingLp = new LinearLayout.LayoutParams(
                activity.dp(14), activity.dp(14));
        loadingLp.leftMargin = activity.dp(6);
        header.addView(loading, loadingLp);

        ImageView chevron = new ImageView(activity);
        chevron.setImageResource(R.drawable.ic_settings_chevron);
        chevron.setColorFilter(activity.subtextColor());
        chevron.setAlpha(0.6f);
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                activity.dp(18), activity.dp(18));
        chevronLp.leftMargin = activity.dp(4);
        header.addView(chevron, chevronLp);
        container.addView(header, PageViewUtils.matchWrap());

        LinearLayout metrics = new LinearLayout(activity);
        metrics.setOrientation(LinearLayout.VERTICAL);
        TextView installedValue = addStatusMetricRow(activity, metrics,
                I18n.get(R.string.core_status_tab_installed), false);
        TextView pendingValue = addStatusMetricRow(activity, metrics,
                I18n.get(R.string.core_status_tab_pending), true);
        container.addView(metrics, PageViewUtils.matchWrapWithTop(activity, 8));

        card.addView(container, PageViewUtils.matchWrap());
        card.setTag(new ModuleStatusViews(installedValue, pendingValue, loading));
        card.setContentDescription(I18n.get(R.string.core_status_card_loading_cd));
        activity.setTapClickListener(card, v -> activity.openPage(MainActivity.Page.MODULE_STATUS));
        return card;
    }

    private static TextView addStatusMetricRow(MainActivity activity, LinearLayout parent,
            String label, boolean topSpacing) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView labelView = text(activity, label, 12, activity.subtextColor());
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        labelLp.rightMargin = activity.dp(8);
        row.addView(labelView, labelLp);

        TextView valueView = text(activity, "…", 13, activity.subtextColor());
        valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        valueView.setFontFeatureSettings("tnum");
        valueView.setGravity(Gravity.END);
        row.addView(valueView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        parent.addView(row, topSpacing
                ? PageViewUtils.matchWrapWithTop(activity, 4)
                : PageViewUtils.matchWrap());
        return valueView;
    }

    public static void renderModuleStatus(MainActivity activity, View card,
            int installed, int pendingPoints) {
        if (card == null || !(card.getTag() instanceof ModuleStatusViews views)) {
            return;
        }
        views.loadingView.setVisibility(View.GONE);
        applyStatusValue(activity, views.installedValue, installed);
        applyStatusValue(activity, views.pendingValue, pendingPoints);
        card.setContentDescription(I18n.get(R.string.core_status_card_loaded_cd_fmt,
                describeStatusValue(installed), describeStatusValue(pendingPoints)));
    }

    private static void applyStatusValue(MainActivity activity, TextView view, int value) {
        view.setText(value < 0 ? "—" : String.valueOf(value));
        view.setTextColor(value < 0 ? activity.subtextColor() : activity.textColor());
        view.setContentDescription(value < 0 ? I18n.get(R.string.core_state_unknown) : null);
    }

    private static String describeStatusValue(int value) {
        return value < 0 ? I18n.get(R.string.core_state_unknown) : String.valueOf(value);
    }

    private static TextView text(MainActivity activity, String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private static final class ModuleStatusViews {
        final TextView installedValue;
        final TextView pendingValue;
        final ProgressBar loadingView;

        ModuleStatusViews(TextView installedValue, TextView pendingValue, ProgressBar loadingView) {
            this.installedValue = installedValue;
            this.pendingValue = pendingValue;
            this.loadingView = loadingView;
        }
    }
}
