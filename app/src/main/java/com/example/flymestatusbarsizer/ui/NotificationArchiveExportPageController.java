package com.example.flymestatusbarsizer.ui;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;

import com.example.flymestatusbarsizer.BuildConfig;
import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.notification.archive.NotificationArchive;
import com.example.flymestatusbarsizer.util.I18n;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.divider.MaterialDivider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class NotificationArchiveExportPageController {
    private static final int QUERY_LIMIT = 200;
    private static final long SEARCH_DEBOUNCE_MS = 220L;
    private static final String[] EVENT_TYPES = {
            NotificationArchive.EVENT_POST,
            NotificationArchive.EVENT_UPDATE,
            NotificationArchive.EVENT_REMOVE
    };
    @StringRes
    private static final int[] EVENT_LABEL_RES = {
            R.string.nsl_archive_event_post,
            R.string.nsl_archive_event_update,
            R.string.nsl_archive_event_remove
    };

    private static String[] eventLabels() {
        String[] result = new String[EVENT_LABEL_RES.length];
        for (int i = 0; i < EVENT_LABEL_RES.length; i++) {
            result[i] = I18n.get(EVENT_LABEL_RES[i]);
        }
        return result;
    }
    private static final WeakHashMap<LinearLayout, NotificationArchiveExportPageController> CONTROLLERS =
            new WeakHashMap<>();
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "notification-archive-export");
        thread.setPriority(Thread.NORM_PRIORITY);
        return thread;
    });

    private final MainActivity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<NotificationArchive.Row> rows = new ArrayList<>();
    private final Set<Long> selectedRows = new HashSet<>();
    private final Set<String> selectedPackages = new LinkedHashSet<>();
    private final Set<String> selectedEvents = new LinkedHashSet<>();
    private final List<String> knownPackages = new ArrayList<>();
    private String selectedDay = today();
    private String keyword = "";
    private volatile int generation;
    private boolean selectingFilteredRows;
    private boolean exporting;
    private long totalCount;
    private int offset;
    private boolean hasMore;
    private TextView dateFilter;
    private TextView appFilter;
    private TextView statusFilter;
    private TextView count;
    private TextView exportButton;
    private TextView loadMoreButton;
    private LinearLayout resultList;
    private EditText keywordInput;
    private TextView selectionCount;

    private final Runnable debouncedReload = this::reload;

    private NotificationArchiveExportPageController(MainActivity activity, LinearLayout root) {
        this.activity = activity;
        selectedEvents.addAll(List.of(EVENT_TYPES));
        buildUi(root);
        loadPackages();
        reload();
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        CONTROLLERS.put(root, new NotificationArchiveExportPageController(activity, root));
    }

    public static void refresh(View pageView) {
        if (pageView == null) {
            return;
        }
        LinearLayout content = pageView.findViewById(R.id.page_content);
        NotificationArchiveExportPageController controller =
                content == null ? null : CONTROLLERS.get(content);
        if (controller != null) {
            controller.loadPackages();
            controller.reload();
        }
    }

    private void buildUi(LinearLayout root) {
        LinearLayout toolbar = new LinearLayout(activity);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);

        count = text(I18n.get(R.string.nsl_export_filtering), 12, activity.subtextColor());
        toolbar.addView(count, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        exportButton = chip(I18n.get(R.string.nsl_export_and_share));
        exportButton.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
        exportButton.setTextColor(activity.primaryDeepColor());
        exportButton.setContentDescription(I18n.get(R.string.nsl_export_and_share));
        activity.setTapClickListener(exportButton, v -> exportSelected());
        toolbar.addView(exportButton, PageViewUtils.wrapWrap());
        root.addView(toolbar, PageViewUtils.matchWrap());

        keywordInput = new EditText(activity);
        keywordInput.setHint(I18n.get(R.string.nsl_export_keyword_hint));
        keywordInput.setSingleLine(true);
        keywordInput.setInputType(InputType.TYPE_CLASS_TEXT);
        keywordInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        keywordInput.setTextSize(14);
        keywordInput.setTextColor(activity.textColor());
        keywordInput.setHintTextColor(activity.subtextColor());
        keywordInput.setPadding(activity.dp(14), activity.dp(8), activity.dp(14), activity.dp(8));
        keywordInput.setBackground(activity.roundRect(activity.surfaceSoftColor(), 12));
        root.addView(keywordInput, PageViewUtils.matchWrapWithTop(activity, 10));
        keywordInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                keyword = s.toString().trim();
                handler.removeCallbacks(debouncedReload);
                handler.postDelayed(debouncedReload, SEARCH_DEBOUNCE_MS);
            }

            @Override public void afterTextChanged(Editable s) { }
        });
        keywordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            InputMethodManager imm = activity.getSystemService(InputMethodManager.class);
            if (imm != null) {
                imm.hideSoftInputFromWindow(keywordInput.getWindowToken(), 0);
            }
            handler.removeCallbacks(debouncedReload);
            reload();
            return true;
        });

        LinearLayout filters = new LinearLayout(activity);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        dateFilter = chip(I18n.get(R.string.nsl_common_today));
        dateFilter.setMaxLines(1);
        dateFilter.setEllipsize(TextUtils.TruncateAt.END);
        activity.setTapClickListener(dateFilter, v -> showDatePicker());
        filters.addView(dateFilter, PageViewUtils.wrapWrap());

        appFilter = chip(I18n.get(R.string.nsl_common_all_apps));
        appFilter.setMaxLines(1);
        appFilter.setEllipsize(TextUtils.TruncateAt.END);
        appFilter.setMaxWidth(activity.dp(180));
        LinearLayout.LayoutParams appLp = PageViewUtils.wrapWrap();
        appLp.leftMargin = activity.dp(8);
        filters.addView(appFilter, appLp);
        activity.setTapClickListener(appFilter, v -> showAppPicker());

        statusFilter = chip(I18n.get(R.string.nsl_export_all_statuses));
        statusFilter.setMaxLines(1);
        statusFilter.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams statusLp = PageViewUtils.wrapWrap();
        statusLp.leftMargin = activity.dp(8);
        filters.addView(statusFilter, statusLp);
        activity.setTapClickListener(statusFilter, v -> showStatusPicker());

        HorizontalScrollView filterScroll = new HorizontalScrollView(activity);
        filterScroll.setHorizontalScrollBarEnabled(false);
        filterScroll.addView(filters, PageViewUtils.wrapWrap());
        root.addView(filterScroll, PageViewUtils.matchWrapWithTop(activity, 8));
        updateDateLabel();
        updateAppLabel();
        updateStatusLabel();

        LinearLayout selectionBar = new LinearLayout(activity);
        selectionBar.setGravity(Gravity.CENTER_VERTICAL);
        selectionCount = text(I18n.get(R.string.nsl_export_selected_count, 0), 12, activity.subtextColor());
        selectionBar.addView(selectionCount, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView selectAll = chip(I18n.get(R.string.nsl_common_select_all));
        selectionBar.addView(selectAll, PageViewUtils.wrapWrap());
        activity.setTapClickListener(selectAll, v -> selectFilteredRows(false));
        TextView invert = chip(I18n.get(R.string.nsl_export_invert_selection));
        LinearLayout.LayoutParams invertLp = PageViewUtils.wrapWrap();
        invertLp.leftMargin = activity.dp(6);
        selectionBar.addView(invert, invertLp);
        activity.setTapClickListener(invert, v -> selectFilteredRows(true));
        root.addView(selectionBar, PageViewUtils.matchWrapWithTop(activity, 8));

        MaterialCardView card = new MaterialCardView(activity);
        card.setCardElevation(0f);
        card.setStrokeWidth(0);
        card.setRadius(activity.dp(16));
        card.setCardBackgroundColor(activity.surfaceSoftColor());
        resultList = new LinearLayout(activity);
        resultList.setOrientation(LinearLayout.VERTICAL);
        card.addView(resultList, PageViewUtils.matchWrap());
        root.addView(card, PageViewUtils.matchWrapWithTop(activity, 10));
    }

    private void loadPackages() {
        final Context appContext = activity.getApplicationContext();
        EXECUTOR.execute(() -> {
            List<String> packages;
            try {
                packages = NotificationArchive.packages(appContext);
            } catch (Throwable ignored) {
                packages = new ArrayList<>();
            }
            List<String> finalPackages = packages;
            activity.runOnUiThread(() -> {
                if (activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                knownPackages.clear();
                knownPackages.addAll(finalPackages);
            });
        });
    }

    private void reload() {
        final int requestGeneration = ++generation;
        rows.clear();
        selectedRows.clear();
        offset = 0;
        hasMore = false;
        updateCount();
        final String day = selectedDay;
        final String query = keyword.isEmpty() ? null : keyword;
        final Set<String> packages = selectedPackages.isEmpty()
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> events = new LinkedHashSet<>(selectedEvents);
        final Context appContext = activity.getApplicationContext();
        EXECUTOR.execute(() -> {
            long total = 0;
            List<NotificationArchive.Row> result = new ArrayList<>();
            try {
                total = NotificationArchive.count(appContext, packages, day, query, events);
                result = NotificationArchive.query(appContext, packages, day, query,
                        QUERY_LIMIT, 0, events);
            } catch (Throwable ignored) {
            }
            final long finalTotal = total;
            final List<NotificationArchive.Row> finalRows = result;
            activity.runOnUiThread(() -> {
                if (requestGeneration != generation || activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                rows.addAll(finalRows);
                offset = rows.size();
                totalCount = finalTotal;
                hasMore = rows.size() >= QUERY_LIMIT;
                renderRows();
                updateCount();
            });
        });
    }

    private void renderRows() {
        resultList.removeAllViews();
        loadMoreButton = null;
        if (rows.isEmpty()) {
            TextView empty = text(I18n.get(R.string.nsl_export_empty), 14, activity.subtextColor());
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(activity.dp(12), activity.dp(28), activity.dp(12), activity.dp(28));
            resultList.addView(empty, PageViewUtils.matchWrap());
            return;
        }
        appendRows(0);
    }

    private void appendRows(int startIndex) {
        SimpleDateFormat timeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        for (int i = startIndex; i < rows.size(); i++) {
            NotificationArchive.Row row = rows.get(i);
            if (i > 0) {
                resultList.addView(new MaterialDivider(activity), PageViewUtils.matchWrap());
            }
            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
            CheckBox check = new CheckBox(activity);
            check.setButtonTintList(ColorStateList.valueOf(activity.primaryColor()));
            check.setContentDescription(I18n.get(R.string.nsl_export_select_notif_desc));
            check.setChecked(selectedRows.contains(row.id));
            check.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    selectedRows.add(row.id);
                } else {
                    selectedRows.remove(row.id);
                }
                updateCount();
            });
            item.addView(check, new LinearLayout.LayoutParams(activity.dp(44), activity.dp(48)));

            LinearLayout details = new LinearLayout(activity);
            details.setOrientation(LinearLayout.VERTICAL);
            String appName = appName(activity, row.packageName);
            TextView heading = text(appName + "  ·  " + timeFormat.format(new Date(row.time)),
                    12, activity.subtextColor());
            details.addView(heading, PageViewUtils.matchWrap());
            String summary = NotificationArchivePageController.extractSummary(row);
            TextView body = text(summary, 14, activity.textColor());
            body.setMaxLines(3);
            details.addView(body, PageViewUtils.matchWrapWithTop(activity, 3));
            item.addView(details, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            activity.setTapClickListener(item, v -> check.setChecked(!check.isChecked()));
            resultList.addView(item, PageViewUtils.matchWrap());
        }
        if (hasMore) {
            TextView more = chip(I18n.get(R.string.nsl_common_load_more));
            more.setGravity(Gravity.CENTER);
            activity.setTapClickListener(more, v -> loadMore());
            loadMoreButton = more;
            resultList.addView(more, PageViewUtils.matchWrapWithTop(activity, 8));
        }
    }

    private void loadMore() {
        final int requestGeneration = generation;
        final String day = selectedDay;
        final String query = keyword.isEmpty() ? null : keyword;
        final Set<String> packages = selectedPackages.isEmpty()
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> events = new LinkedHashSet<>(selectedEvents);
        final int queryOffset = offset;
        final Context appContext = activity.getApplicationContext();
        EXECUTOR.execute(() -> {
            List<NotificationArchive.Row> result;
            try {
                result = NotificationArchive.query(appContext, packages, day,
                        query, QUERY_LIMIT, queryOffset, events);
            } catch (Throwable ignored) {
                result = new ArrayList<>();
            }
            List<NotificationArchive.Row> next = result;
            activity.runOnUiThread(() -> {
                if (requestGeneration != generation || activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                int startIndex = rows.size();
                rows.addAll(next);
                offset = rows.size();
                hasMore = next.size() >= QUERY_LIMIT;
                if (loadMoreButton != null) {
                    resultList.removeView(loadMoreButton);
                    loadMoreButton = null;
                }
                appendRows(startIndex);
                updateCount();
            });
        });
    }

    private void updateCount() {
        if (count != null) {
            count.setText(I18n.get(R.string.nsl_export_count_summary, totalCount, selectedRows.size()));
        }
        if (selectionCount != null) {
            selectionCount.setText(I18n.get(R.string.nsl_export_selected_count, selectedRows.size()));
        }
    }

    private void selectFilteredRows(boolean invert) {
        if (selectingFilteredRows || totalCount == 0) {
            return;
        }
        selectingFilteredRows = true;
        selectionCount.setText(I18n.get(R.string.nsl_export_reading_filtered));
        final int requestGeneration = generation;
        final String day = selectedDay;
        final String query = keyword.isEmpty() ? null : keyword;
        final Set<String> packages = selectedPackages.isEmpty()
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> events = new LinkedHashSet<>(selectedEvents);
        final Context appContext = activity.getApplicationContext();
        EXECUTOR.execute(() -> {
            List<Long> matchingIds = new ArrayList<>();
            int queryOffset = 0;
            while (requestGeneration == generation) {
                List<NotificationArchive.Row> page;
                try {
                    page = NotificationArchive.query(appContext, packages, day,
                            query, QUERY_LIMIT, queryOffset, events);
                } catch (Throwable ignored) {
                    page = new ArrayList<>();
                }
                for (NotificationArchive.Row row : page) {
                    matchingIds.add(row.id);
                }
                queryOffset += page.size();
                if (page.size() < QUERY_LIMIT) {
                    break;
                }
            }
            activity.runOnUiThread(() -> {
                selectingFilteredRows = false;
                if (requestGeneration != generation || activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                if (invert) {
                    Set<Long> inverted = new HashSet<>();
                    for (Long id : matchingIds) {
                        if (!selectedRows.contains(id)) {
                            inverted.add(id);
                        }
                    }
                    selectedRows.clear();
                    selectedRows.addAll(inverted);
                } else {
                    selectedRows.addAll(matchingIds);
                }
                renderRows();
                updateCount();
            });
        });
    }

    private void exportSelected() {
        if (exporting) {
            return;
        }
        if (selectedRows.isEmpty()) {
            activity.showToast(I18n.get(R.string.nsl_export_select_first));
            return;
        }
        exporting = true;
        setExportButtonLoading(true);
        final Set<Long> selectedIds = new LinkedHashSet<>(selectedRows);
        final List<NotificationArchive.Row> loadedSnapshot = new ArrayList<>(rows);
        final String day = selectedDay;
        final String query = keyword.isEmpty() ? null : keyword;
        final Set<String> packages = selectedPackages.isEmpty()
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> events = new LinkedHashSet<>(selectedEvents);
        final Context appContext = activity.getApplicationContext();

        EXECUTOR.execute(() -> {
            File exportFile = null;
            String errorMessage = null;
            try {
                List<NotificationArchive.Row> targetRows = resolveSelectedRows(
                        appContext, selectedIds, loadedSnapshot, packages, day, query, events);
                if (targetRows.isEmpty()) {
                    throw new IOException(I18n.get(R.string.nsl_export_not_found));
                }
                exportFile = writeExportJson(appContext, targetRows);
            } catch (Throwable error) {
                errorMessage = error.getMessage();
                if (TextUtils.isEmpty(errorMessage)) {
                    errorMessage = I18n.get(R.string.nsl_common_unknown_error);
                }
            }
            final File finalFile = exportFile;
            final String finalError = errorMessage;
            activity.runOnUiThread(() -> {
                exporting = false;
                setExportButtonLoading(false);
                if (activity.isDestroyed() || activity.isFinishing()) {
                    return;
                }
                if (finalError != null || finalFile == null) {
                    activity.showToast(I18n.get(R.string.nsl_export_failed,
                            finalError == null ? I18n.get(R.string.nsl_common_unknown_error) : finalError));
                    return;
                }
                shareExportFile(finalFile);
            });
        });
    }

    private List<NotificationArchive.Row> resolveSelectedRows(
            Context appContext,
            Set<Long> selectedIds,
            List<NotificationArchive.Row> loadedSnapshot,
            Set<String> packages,
            String day,
            String query,
            Set<String> events) {
        Map<Long, NotificationArchive.Row> matchedById = new LinkedHashMap<>();
        for (NotificationArchive.Row row : loadedSnapshot) {
            if (selectedIds.contains(row.id)) {
                matchedById.put(row.id, row);
            }
        }
        if (matchedById.size() < selectedIds.size()) {
            int queryOffset = 0;
            for (;;) {
                List<NotificationArchive.Row> page = NotificationArchive.query(
                        appContext, packages, day, query, QUERY_LIMIT, queryOffset, events);
                for (NotificationArchive.Row row : page) {
                    if (selectedIds.contains(row.id) && !matchedById.containsKey(row.id)) {
                        matchedById.put(row.id, row);
                    }
                }
                if (matchedById.size() >= selectedIds.size() || page.size() < QUERY_LIMIT) {
                    break;
                }
                queryOffset += page.size();
            }
        }
        return new ArrayList<>(matchedById.values());
    }

    private File writeExportJson(Context appContext, List<NotificationArchive.Row> targetRows)
            throws Exception {
        Date now = new Date();
        SimpleDateFormat timeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        Map<String, String> appNameCache = new HashMap<>();
        JSONArray records = new JSONArray();
        for (NotificationArchive.Row row : targetRows) {
            String rawPayload = row.payload;
            try {
                String detail = NotificationArchive.detail(appContext, row.id);
                if (detail != null) {
                    rawPayload = detail;
                }
            } catch (Throwable ignored) {
            }
            String pkg = row.packageName == null ? "" : row.packageName;
            String appLabel = appNameCache.get(pkg);
            if (appLabel == null) {
                appLabel = appName(appContext, pkg);
                appNameCache.put(pkg, appLabel);
            }
            NotificationArchivePageController.DetailInfo detail =
                    NotificationArchivePageController.extractDetailInfo(row, rawPayload);
            JSONObject item = new JSONObject();
            item.put("time", timeFormat.format(new Date(detail.time)));
            item.put("name", appLabel);
            item.put("title", detail.title);
            item.put("content", detail.text);
            records.put(item);
        }

        File exportDir = new File(appContext.getCacheDir(), "exports");
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            throw new IOException(I18n.get(R.string.nsl_export_mkdir_failed));
        }
        String fileName = "notification_archive_"
                + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(now) + ".json";
        File exportFile = new File(exportDir, fileName);
        byte[] bytes = records.toString(2).getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream output = new FileOutputStream(exportFile)) {
            output.write(bytes);
            output.flush();
        }
        return exportFile;
    }

    private void shareExportFile(File exportFile) {
        Uri uri = FileProvider.getUriForFile(
                activity, BuildConfig.APPLICATION_ID + ".fileprovider", exportFile);
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/json");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, exportFile.getName());
        shareIntent.setClipData(ClipData.newRawUri(exportFile.getName(), uri));
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        Intent chooser = Intent.createChooser(shareIntent, I18n.get(R.string.nsl_export_and_share));
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            activity.startActivity(chooser);
        } catch (ActivityNotFoundException ignored) {
            activity.showToast(I18n.get(R.string.nsl_export_no_share_app));
        }
    }

    private void setExportButtonLoading(boolean loading) {
        if (exportButton == null) {
            return;
        }
        exportButton.setEnabled(!loading);
        exportButton.setAlpha(loading ? 0.6f : 1f);
        exportButton.setText(I18n.get(loading ? R.string.nsl_export_exporting : R.string.nsl_export_and_share));
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (!TextUtils.isEmpty(selectedDay)) {
            try {
                Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDay);
                if (parsed != null) {
                    calendar.setTime(parsed);
                }
            } catch (Exception ignored) {
            }
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_export_filter_date_title))
                .setItems(new String[]{
                        I18n.get(R.string.nsl_common_today),
                        I18n.get(R.string.nsl_common_all_dates),
                        I18n.get(R.string.nsl_export_pick_date)
                }, (d, which) -> {
                    if (which == 0) {
                        selectedDay = today();
                    } else if (which == 1) {
                        selectedDay = null;
                    } else {
                        new DatePickerDialog(activity, (view, year, month, day) -> {
                            selectedDay = String.format(Locale.US, "%04d-%02d-%02d", year,
                                    month + 1, day);
                            updateDateLabel();
                            reload();
                        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                                calendar.get(Calendar.DAY_OF_MONTH)).show();
                        return;
                    }
                    updateDateLabel();
                    reload();
                }).show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private void updateDateLabel() {
        dateFilter.setText(selectedDay == null ? I18n.get(R.string.nsl_common_all_dates)
                : today().equals(selectedDay) ? I18n.get(R.string.nsl_common_today) : selectedDay);
        dateFilter.setContentDescription(I18n.get(R.string.nsl_export_filter_date_desc, dateFilter.getText()));
    }

    private void showAppPicker() {
        if (knownPackages.isEmpty()) {
            loadPackages();
        }
        List<String> packages = new ArrayList<>(knownPackages);
        if (packages.isEmpty()) {
            activity.showToast(I18n.get(R.string.nsl_export_no_archived_apps));
            return;
        }
        String[] labels = new String[packages.size()];
        boolean[] checked = new boolean[packages.size()];
        for (int i = 0; i < packages.size(); i++) {
            String packageName = packages.get(i);
            labels[i] = appName(activity, packageName);
            checked[i] = selectedPackages.contains(packageName);
        }
        Set<String> pending = new LinkedHashSet<>(selectedPackages);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_archive_filter_apps_title))
                .setMultiChoiceItems(labels, checked, (d, which, value) -> {
                    String packageName = packages.get(which);
                    if (value) {
                        pending.add(packageName);
                    } else {
                        pending.remove(packageName);
                    }
                })
                .setNeutralButton(I18n.get(R.string.nsl_common_all), (d, which) -> {
                    selectedPackages.clear();
                    updateAppLabel();
                    reload();
                })
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_confirm), (d, which) -> {
                    selectedPackages.clear();
                    selectedPackages.addAll(pending);
                    updateAppLabel();
                    reload();
                }).show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private void updateAppLabel() {
        appFilter.setText(selectedPackages.isEmpty() ? I18n.get(R.string.nsl_common_all_apps)
                : selectedPackages.size() == 1 ? appName(activity, selectedPackages.iterator().next())
                : I18n.get(R.string.nsl_export_apps_count, selectedPackages.size()));
        appFilter.setContentDescription(I18n.get(R.string.nsl_archive_filter_apps_desc, appFilter.getText()));
    }

    private void showStatusPicker() {
        boolean[] checked = new boolean[EVENT_TYPES.length];
        for (int i = 0; i < EVENT_TYPES.length; i++) {
            checked[i] = selectedEvents.contains(EVENT_TYPES[i]);
        }
        Set<String> pending = new LinkedHashSet<>(selectedEvents);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(I18n.get(R.string.nsl_export_filter_status_title))
                .setMultiChoiceItems(eventLabels(), checked, (d, which, value) -> {
                    if (value) {
                        pending.add(EVENT_TYPES[which]);
                    } else {
                        pending.remove(EVENT_TYPES[which]);
                    }
                })
                .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_confirm), (d, which) -> {
                    selectedEvents.clear();
                    selectedEvents.addAll(pending);
                    updateStatusLabel();
                    reload();
                }).show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private void updateStatusLabel() {
        if (selectedEvents.size() == EVENT_TYPES.length) {
            statusFilter.setText(I18n.get(R.string.nsl_export_all_statuses));
        } else if (selectedEvents.isEmpty()) {
            statusFilter.setText(I18n.get(R.string.nsl_export_no_status));
        } else {
            StringBuilder sb = new StringBuilder();
            String sep = I18n.get(R.string.nsl_export_status_separator);
            for (int i = 0; i < EVENT_TYPES.length; i++) {
                if (selectedEvents.contains(EVENT_TYPES[i])) {
                    if (sb.length() > 0) {
                        sb.append(sep);
                    }
                    sb.append(I18n.get(EVENT_LABEL_RES[i]));
                }
            }
            statusFilter.setText(sb.toString());
        }
        statusFilter.setContentDescription(I18n.get(R.string.nsl_export_filter_status_desc, statusFilter.getText()));
        chipStyle(statusFilter, !selectedEvents.isEmpty());
    }

    private static String appName(Context context, String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return I18n.get(R.string.nsl_common_unknown_app);
        }
        try {
            PackageManager pm = context.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)));
        } catch (Exception ignored) {
            return packageName;
        }
    }

    private TextView chip(String label) {
        TextView view = text(label, 13, activity.textColor());
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(activity.dp(34));
        view.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        chipStyle(view, true);
        return view;
    }

    private void chipStyle(TextView chip, boolean active) {
        chip.setBackground(activity.roundRect(active
                ? activity.primaryContainerColor() : activity.surfaceSoftColor(), 14));
        chip.setTextColor(active ? activity.primaryDeepColor() : activity.textColor());
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }
}
