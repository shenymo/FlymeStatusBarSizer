package com.example.flymestatusbarsizer.feature.notification.anip;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Searchable browser for the bundled ANIP icon library.
 *
 * <p>Shows what the bundle actually contains instead of replacing icons silently: how many
 * applications are covered, which artwork each one would use, and a per-application override so the
 * user can keep the desktop icon for the applications where ANIP's monochrome artwork is less
 * recognisable.
 */
public final class AnipIconLibraryEditor {
    private static final int MODE_FOLLOW_COLOR = 0xFF8A8A8E;
    private static final int MODE_ANIP_COLOR = 0xFF2AAE67;
    private static final int MODE_APPLICATION_COLOR = 0xFF6750A4;

    private final MainActivity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService loader = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "anip-icon-library");
        thread.setDaemon(true);
        return thread;
    });

    private Dialog dialog;
    private EditText search;
    private ListView list;
    private TextView summary;
    private TextView updateStatus;
    private TextView updateSourceHint;
    private android.widget.TextView updateButton;
    private boolean updateRunning;
    private View progress;
    private TextView emptyHint;

    /** Loaded rules, newest snapshot of the bundle; empty until {@link #load()} succeeds. */
    private List<AnipIconRule> rules = Collections.emptyList();
    private boolean loaded;
    private String query = "";
    private Map<String, Integer> overrides = Collections.emptyMap();
    private boolean anipEnabled;

    private final List<AnipIconRule> filtered = new ArrayList<>();
    private RuleAdapter adapter;
    private Dialog sheet;

    public AnipIconLibraryEditor(MainActivity activity) {
        this.activity = activity;
    }

    /** Opens the browser. */
    public void show() {
        anipEnabled = SettingsStore.readBoolean(
                activity.prefs(),
                SettingsStore.KEY_ANIP_ICON_ENABLED,
                SettingsStore.DEFAULT_ANIP_ICON_ENABLED);
        overrides = AnipIconMode.readOverrides(activity.prefs());

        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(activity.dp(16), activity.dp(4), activity.dp(16), 0);
        root.setBackgroundColor(activity.surfaceColor());

        root.addView(buildTitleRow(), activity.matchWrap());
        root.addView(buildSummary(), activity.matchWrapWithTop(4));
        root.addView(buildUpdateRow(), activity.matchWrapWithTop(10));
        root.addView(buildSearchRow(), activity.matchWrapWithTop(10));

        progress = statusText(I18n.get(R.string.nsl_anip_reading_library), 24);
        root.addView(progress, activity.matchWrapWithTop(12));

        emptyHint = statusText(I18n.get(R.string.nsl_common_no_matching_apps), 16);
        emptyHint.setVisibility(View.GONE);
        root.addView(emptyHint, activity.matchWrapWithTop(12));

        list = new ListView(activity);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setCacheColorHint(Color.TRANSPARENT);
        adapter = new RuleAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filtered.size()) {
                showModeSheet(filtered.get(position));
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        dialog.setContentView(root);
        dialog.setOnDismissListener(ignored -> {
            closeSheet();
            loader.shutdownNow();
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(activity.surfaceColor()));
            window.setLayout(-1, -1);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        load();
    }

    private View buildTitleRow() {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView back = new ImageView(activity);
        back.setImageResource(R.drawable.ic_settings_back);
        back.setContentDescription(I18n.get(R.string.nsl_common_back));
        back.setScaleType(ImageView.ScaleType.CENTER);
        activity.setTapClickListener(back, v -> dismiss());
        row.addView(back, new LinearLayout.LayoutParams(activity.dp(48), activity.dp(48)));

        LinearLayout heading = new LinearLayout(activity);
        heading.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(activity);
        title.setText(I18n.get(R.string.nsl_anip_title));
        title.setTextColor(activity.textColor());
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        heading.addView(title);
        summary = new TextView(activity);
        summary.setTextColor(activity.subtextColor());
        summary.setTextSize(11);
        heading.addView(summary);
        row.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private View buildSummary() {
        TextView hint = new TextView(activity);
        hint.setText(I18n.get(R.string.nsl_anip_intro));
        hint.setTextColor(activity.subtextColor());
        hint.setTextSize(11);
        hint.setLineSpacing(activity.dp(3), 1f);
        return hint;
    }

    /**
     * Update controls: shows where the catalog came from and lets the user pull a newer bundle.
     *
     * <p>The catalog is downloaded at runtime and synchronized with SystemUI.
     */
    private View buildUpdateRow() {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12));
        box.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));

        updateStatus = new TextView(activity);
        updateStatus.setTextColor(activity.textColor());
        updateStatus.setTextSize(13);
        box.addView(updateStatus);

        TextView source = new TextView(activity);
        source.setTextColor(activity.subtextColor());
        source.setTextSize(11);
        source.setPadding(0, activity.dp(2), 0, 0);
        box.addView(source);
        updateSourceHint = source;

        LinearLayout buttons = new LinearLayout(activity);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, activity.dp(10), 0, 0);
        updateButton = actionButton(I18n.get(R.string.nsl_anip_check_update), v -> checkForUpdate());
        buttons.addView(updateButton, actionParams());
        buttons.addView(actionButton(I18n.get(R.string.nsl_anip_update_source), v -> showSourceDialog()), actionParams());
        buttons.addView(actionButton(I18n.get(R.string.nsl_anip_delete_library), v -> removeDownloadedBundle()), actionParams());
        box.addView(buttons);
        refreshUpdateStatus();
        return box;
    }

    private android.widget.TextView actionButton(String text, View.OnClickListener listener) {
        android.widget.TextView button = new android.widget.TextView(activity);
        button.setText(text);
        button.setTextColor(activity.primaryColor());
        button.setTextSize(13);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(activity.dp(36));
        button.setBackground(activity.roundRect(activity.surfaceColor(), 12));
        activity.setTapClickListener(button, listener);
        return button;
    }

    private LinearLayout.LayoutParams actionParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.rightMargin = activity.dp(8);
        return lp;
    }

    private void refreshUpdateStatus() {
        if (updateStatus == null) {
            return;
        }
        updateStatus.setText(I18n.get(R.string.nsl_anip_library_status_fmt, AnipIconUpdater.describeInstalled(activity)));
        updateSourceHint.setText(I18n.get(R.string.nsl_anip_source_status_fmt, describeSource()));
    }

    private String describeSource() {
        int type = AnipIconUpdater.sourceType(activity);
        if (type == AnipRemoteSource.SOURCE_STATIC) {
            String base = AnipIconUpdater.baseUrl(activity);
            return base == null || base.isEmpty()
                    ? I18n.get(R.string.nsl_anip_source_custom_empty)
                    : I18n.get(R.string.nsl_anip_source_custom_fmt, base);
        }
        if (type == AnipRemoteSource.SOURCE_GITHUB_DIRECT) {
            return I18n.get(R.string.nsl_anip_source_github_direct);
        }
        return I18n.get(R.string.nsl_anip_source_github_mirror);
    }

    private void checkForUpdate() {
        if (updateRunning) {
            return;
        }
        updateRunning = true;
        updateButton.setEnabled(false);
        updateStatus.setText(I18n.get(R.string.nsl_anip_checking_update));
        loader.execute(() -> {
            final AnipIconUpdater.CheckResult result = AnipIconUpdater.check(activity);
            if (!result.success) {
                main.post(() -> {
                    updateRunning = false;
                    updateButton.setEnabled(true);
                    updateStatus.setText(result.message);
                });
                return;
            }
            if (!result.updateAvailable) {
                main.post(() -> {
                    updateRunning = false;
                    updateButton.setEnabled(true);
                    refreshUpdateStatus();
                    activity.showToast(result.message);
                });
                return;
            }
            main.post(() -> updateStatus.setText(I18n.get(R.string.nsl_anip_downloading_fmt, result.release.tag)));
            final boolean ok = AnipIconUpdater.download(activity, result.release);
            main.post(() -> {
                updateRunning = false;
                updateButton.setEnabled(true);
                if (ok) {
                    AnipIconUpdater.reloadLibrary(activity);
                    rules = new ArrayList<>(AnipIconLibrary.get().getRules());
                    query = "";
                    if (search != null) {
                        search.setText("");
                    }
                    refreshUpdateStatus();
                    applyQuery("");
                    activity.showToast(I18n.get(R.string.nsl_anip_updated_toast, result.release.tag));
                } else {
                    updateStatus.setText(I18n.get(R.string.nsl_anip_update_failed));
                }
            });
        });
    }

    /** Removes the downloaded bundle; without it the notification hook keeps the desktop icon. */
    private void removeDownloadedBundle() {
        // SystemUI may have completed its first-use download without a settings-app copy.
        new AlertDialog.Builder(activity)
                .setTitle(I18n.get(R.string.nsl_anip_delete_dialog_title))
                .setMessage(I18n.get(R.string.nsl_anip_delete_dialog_msg))
                .setPositiveButton(I18n.get(R.string.nsl_common_delete), (dialog, which) -> {
                    AnipIconUpdater.removeDownloadedBundle(activity);
                    rules = new ArrayList<>(AnipIconLibrary.get().getRules());
                    refreshUpdateStatus();
                    applyQuery(query);
                    activity.showToast(I18n.get(R.string.nsl_anip_deleted_toast));
                })
                .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                .show();
    }

    private void showSourceDialog() {
        final int current = AnipIconUpdater.sourceType(activity);
        final String[] labels = {
                I18n.get(R.string.nsl_anip_source_github_mirror_rec),
                I18n.get(R.string.nsl_anip_source_github_direct),
                I18n.get(R.string.nsl_anip_source_custom)
        };
        final int[] values = {AnipRemoteSource.SOURCE_GITHUB_PROXY,
                AnipRemoteSource.SOURCE_GITHUB_DIRECT, AnipRemoteSource.SOURCE_STATIC};
        new AlertDialog.Builder(activity)
                .setTitle(I18n.get(R.string.nsl_anip_update_source))
                .setSingleChoiceItems(labels, indexOf(values, current), (dialog, which) -> {
                    activity.putIntSetting(SettingsStore.KEY_ANIP_SOURCE_TYPE, values[which]);
                    if (values[which] == AnipRemoteSource.SOURCE_STATIC) {
                        showBaseUrlDialog();
                    } else {
                        refreshUpdateStatus();
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                .show();
    }

    private void showBaseUrlDialog() {
        final EditText input = new EditText(activity);
        input.setHint(I18n.get(R.string.nsl_anip_custom_url_hint));
        input.setText(AnipIconUpdater.baseUrl(activity));
        input.setTextSize(13);
        int pad = activity.dp(16);
        input.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(activity)
                .setTitle(I18n.get(R.string.nsl_anip_source_custom))
                .setMessage(I18n.get(R.string.nsl_anip_custom_url_msg))
                .setView(input)
                .setPositiveButton(I18n.get(R.string.nsl_common_save), (dialog, which) -> {
                    String value = input.getText() == null ? "" : input.getText().toString().trim();
                    activity.putStringSetting(SettingsStore.KEY_ANIP_BASE_URL, value);
                    refreshUpdateStatus();
                })
                .setNegativeButton(I18n.get(R.string.nsl_common_cancel), null)
                .show();
    }

    private static int indexOf(int[] values, int target) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == target) {
                return i;
            }
        }
        return 0;
    }

    private View buildSearchRow() {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(activity.roundRect(activity.surfaceSoftColor(), 18));
        row.setPadding(activity.dp(12), 0, activity.dp(8), 0);

        search = new EditText(activity);
        search.setHint(I18n.get(R.string.nsl_common_search_app_hint));
        search.setTextColor(activity.textColor());
        search.setHintTextColor(activity.subtextColor());
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setBackground(null);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override public void afterTextChanged(Editable s) {
                applyQuery(s == null ? "" : s.toString());
            }
        });
        row.addView(search, new LinearLayout.LayoutParams(0, activity.dp(46), 1f));

        ImageView clear = new ImageView(activity);
        clear.setImageResource(R.drawable.ic_share_clear);
        clear.setContentDescription(I18n.get(R.string.nsl_common_clear_search));
        clear.setScaleType(ImageView.ScaleType.CENTER);
        activity.setTapClickListener(clear, v -> search.setText(""));
        row.addView(clear, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));
        return row;
    }

    /** Centred secondary text block, used for both the loading state and the empty result. */
    private TextView statusText(String message, int verticalPaddingDp) {
        TextView text = new TextView(activity);
        text.setText(message);
        text.setTextColor(activity.subtextColor());
        text.setTextSize(13);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, activity.dp(verticalPaddingDp), 0, activity.dp(verticalPaddingDp));
        return text;
    }

    private void load() {
        loader.execute(() -> {
            final List<AnipIconRule> loadedRules;
            try {
                AnipIconLibrary library = AnipIconLibrary.get();
                AnipBundleStore.Installed installed = AnipBundleStore.resolve(activity);
                library.load(installed == null ? null : installed.directory);
                loadedRules = new ArrayList<>(library.getRules());
            } catch (Throwable ignored) {
                main.post(this::showLoadFailure);
                return;
            }
            main.post(() -> {
                if (dialog == null || !dialog.isShowing()) {
                    return;
                }
                rules = loadedRules;
                loaded = !rules.isEmpty();
                progress.setVisibility(View.GONE);
                refreshSummary();
                applyQuery(query);
            });
        });
    }

    private void showLoadFailure() {
        if (dialog == null || !dialog.isShowing()) {
            return;
        }
        progress.setVisibility(View.GONE);
        emptyHint.setVisibility(View.VISIBLE);
        summary.setText(I18n.get(R.string.nsl_anip_load_failed_summary));
        emptyHint.setText(I18n.get(R.string.nsl_anip_load_failed_detail));
    }

    private void applyQuery(String value) {
        query = value == null ? "" : value.trim();
        filtered.clear();
        if (loaded) {
            String needle = query.toLowerCase(Locale.ROOT);
            for (AnipIconRule rule : rules) {
                if (needle.isEmpty()
                        || rule.getLabel().toLowerCase(Locale.ROOT).contains(needle)
                        || rule.getPackageName().toLowerCase(Locale.ROOT).contains(needle)) {
                    filtered.add(rule);
                }
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        if (loaded) {
            emptyHint.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
            if (filtered.isEmpty()) {
                emptyHint.setText(I18n.get(R.string.nsl_common_no_matching_apps));
            }
        }
    }

    private void refreshSummary() {
        int available = rules.size();
        int anipCount = 0;
        int appCount = 0;
        for (AnipIconRule rule : rules) {
            int mode = effectiveMode(rule.getPackageName());
            if (mode == AnipIconMode.ANIP) {
                anipCount++;
            } else if (mode == AnipIconMode.APPLICATION) {
                appCount++;
            }
        }
        StringBuilder text = new StringBuilder();
        text.append(I18n.get(R.string.nsl_anip_summary_covered, available));
        if (!overrides.isEmpty()) {
            text.append(I18n.get(R.string.nsl_anip_summary_overrides, overrides.size()));
        }
        if (anipCount > 0 || appCount > 0) {
            text.append(I18n.get(R.string.nsl_anip_summary_forced, anipCount, appCount));
        }
        if (!anipEnabled) {
            text.append(I18n.get(R.string.nsl_anip_summary_disabled));
        }
        summary.setText(text.toString());
    }

    private int effectiveMode(String packageName) {
        Integer override = overrides.get(packageName);
        if (override != null) {
            return override.intValue();
        }
        return anipEnabled ? AnipIconMode.FOLLOW : AnipIconMode.APPLICATION;
    }

    private void showModeSheet(AnipIconRule rule) {
        closeSheet();
        sheet = new Dialog(activity);
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(activity.dp(16), activity.dp(12), activity.dp(16), activity.dp(16));
        box.setBackgroundColor(activity.surfaceColor());

        TextView title = new TextView(activity);
        title.setText(rule.getLabel());
        title.setTextColor(activity.textColor());
        title.setTextSize(17);
        title.setTypeface(null, Typeface.BOLD);
        box.addView(title);

        TextView pkg = new TextView(activity);
        pkg.setText(rule.getPackageName());
        pkg.setTextColor(activity.subtextColor());
        pkg.setTextSize(11);
        box.addView(pkg);

        activity.addDivider(box);
        int current = effectiveMode(rule.getPackageName());
        addModeOption(box, rule, AnipIconMode.FOLLOW, I18n.get(R.string.nsl_anip_mode_follow),
                I18n.get(R.string.nsl_anip_option_follow_sub), current);
        addModeOption(box, rule, AnipIconMode.ANIP, I18n.get(R.string.nsl_anip_option_anip_title),
                I18n.get(R.string.nsl_anip_option_anip_sub), current);
        addModeOption(box, rule, AnipIconMode.APPLICATION, I18n.get(R.string.nsl_anip_option_app_title),
                I18n.get(R.string.nsl_anip_option_app_sub), current);

        sheet.setContentView(box);
        sheet.show();
        Window window = sheet.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(activity.surfaceColor()));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
        }
    }

    private void addModeOption(LinearLayout root, AnipIconRule rule, int mode,
            String titleText, String subtitleText, int current) {
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12));
        row.setBackground(activity.roundRect(
                mode == current ? activity.primaryContainerColor() : activity.surfaceSoftColor(), 14));

        TextView title = new TextView(activity);
        title.setText(mode == current
                ? I18n.get(R.string.nsl_anip_option_current, titleText) : titleText);
        title.setTextColor(modeColor(mode));
        title.setTextSize(15);
        row.addView(title);

        TextView subtitle = new TextView(activity);
        subtitle.setText(subtitleText);
        subtitle.setTextColor(activity.subtextColor());
        subtitle.setTextSize(11);
        row.addView(subtitle);

        activity.setTapClickListener(row, v -> {
            applyMode(rule.getPackageName(), mode);
            closeSheet();
        });
        LinearLayout.LayoutParams lp = activity.matchWrap();
        lp.topMargin = activity.dp(8);
        root.addView(row, lp);
    }

    private static int modeColor(int mode) {
        switch (mode) {
            case AnipIconMode.ANIP:
                return MODE_ANIP_COLOR;
            case AnipIconMode.APPLICATION:
                return MODE_APPLICATION_COLOR;
            default:
                return MODE_FOLLOW_COLOR;
        }
    }

    private void applyMode(String packageName, int mode) {
        overrides = new LinkedHashMap<>(
                AnipIconMode.withOverride(overrides, packageName, mode));
        // Persisting through the activity keeps the cross-process sync and the preview refresh
        // behaviour identical to every other settings write in this module.
        activity.putStringSetting(
                SettingsStore.KEY_ANIP_ICON_MODE, AnipIconMode.encodeOverrides(overrides));
        refreshSummary();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void closeSheet() {
        if (sheet != null) {
            sheet.dismiss();
            sheet = null;
        }
    }

    private void dismiss() {
        closeSheet();
        if (dialog != null) {
            dialog.dismiss();
        }
    }

    /** Row renderer: label, package name and the effective artwork source. */
    private final class RuleAdapter extends BaseAdapter {
        @Override public int getCount() {
            return filtered.size();
        }

        @Override public Object getItem(int position) {
            return filtered.get(position);
        }

        @Override public long getItemId(int position) {
            return position;
        }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            if (convertView instanceof LinearLayout) {
                row = (LinearLayout) convertView;
            } else {
                row = buildRow();
            }
            AnipIconRule rule = filtered.get(position);
            TextView label = (TextView) row.getChildAt(0);
            TextView pkg = (TextView) row.getChildAt(1);
            TextView status = (TextView) row.getChildAt(2);
            label.setText(rule.getLabel());
            pkg.setText(rule.getPackageName());
            int mode = effectiveMode(rule.getPackageName());
            status.setText(statusText(mode));
            status.setTextColor(modeColor(mode));
            return row;
        }

        private LinearLayout buildRow() {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(12));
            row.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));

            TextView label = new TextView(activity);
            label.setTextColor(activity.textColor());
            label.setTextSize(15);
            row.addView(label);

            TextView pkg = new TextView(activity);
            pkg.setTextColor(activity.subtextColor());
            pkg.setTextSize(11);
            row.addView(pkg);

            TextView status = new TextView(activity);
            status.setTextSize(11);
            status.setPadding(0, activity.dp(2), 0, 0);
            row.addView(status);
            return row;
        }

        private String statusText(int mode) {
            switch (mode) {
                case AnipIconMode.ANIP:
                    return I18n.get(R.string.nsl_anip_status_anip);
                case AnipIconMode.APPLICATION:
                    return I18n.get(R.string.nsl_anip_status_app);
                default:
                    return I18n.get(anipEnabled
                            ? R.string.nsl_anip_status_follow_anip
                            : R.string.nsl_anip_status_follow_app);
            }
        }
    }
}
