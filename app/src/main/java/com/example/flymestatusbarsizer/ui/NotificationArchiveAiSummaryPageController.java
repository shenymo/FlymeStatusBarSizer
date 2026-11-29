package com.example.flymestatusbarsizer.ui;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Html;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ArrayAdapter;
import android.widget.HorizontalScrollView;

import androidx.appcompat.app.AlertDialog;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.notification.archive.NotificationArchive;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.divider.MaterialDivider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class NotificationArchiveAiSummaryPageController {
    private static final int QUERY_LIMIT = 200;
    private static final long SEARCH_DEBOUNCE_MS = 220L;
    private static final String PREF_AI_PROTOCOL_TYPE = "notification_archive_ai_protocol_type";
    private static final String PREF_AI_ENDPOINT_TYPE = "notification_archive_ai_endpoint_type";
    private static final String PREF_AI_ENDPOINT = "notification_archive_ai_endpoint";
    private static final String PREF_AI_API_ADDRESS = "notification_archive_ai_api_address";
    private static final String PREF_AI_MODEL = "notification_archive_ai_model";
    private static final String PREF_AI_API_KEY = "notification_archive_ai_api_key";
    private static final String PREF_AI_PROMPT = "notification_archive_ai_prompt";
    private static final ApiProtocol[] API_PROTOCOLS = {
            new ApiProtocol("chat_completions", "Chat Completions（/v1/chat/completions）",
                    "/v1/chat/completions"),
            new ApiProtocol("responses", "Responses（/v1/responses）",
                    "/v1/responses"),
            new ApiProtocol("custom", "自定义路径（按 Chat Completions 请求格式）", "")
    };
    private static final String[] EVENT_TYPES = {
            NotificationArchive.EVENT_POST,
            NotificationArchive.EVENT_UPDATE,
            NotificationArchive.EVENT_REMOVE
    };
    private static final String[] EVENT_LABELS = {"新增", "更新", "移除"};
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "notification-archive-ai-summary");
        thread.setPriority(Thread.NORM_PRIORITY);
        return thread;
    });
    private static final ExecutorService AI_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "notification-archive-ai-request");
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
    private long totalCount;
    private int offset;
    private boolean hasMore;
    private TextView dateFilter;
    private TextView appFilter;
    private TextView statusFilter;
    private TextView count;
    private LinearLayout resultList;
    private EditText keywordInput;
    private TextView selectionCount;
    private MaterialCardView summaryCard;
    private TextView summaryStatusView;
    private TextView summaryProcessView;
    private FrameLayout summaryWebContainer;
    private WebView summaryWebView;
    private TextView summaryCopyButton;
    private String latestSummaryCopyText = "";

    private NotificationArchiveAiSummaryPageController(MainActivity activity, LinearLayout root) {
        this.activity = activity;
        selectedEvents.addAll(List.of(EVENT_TYPES));
        buildUi(root);
        loadPackages();
        reload();
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        new NotificationArchiveAiSummaryPageController(activity, root);
    }

    private void buildUi(LinearLayout root) {
        LinearLayout toolbar = new LinearLayout(activity);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);

        count = text("筛选中", 12, activity.subtextColor());
        toolbar.addView(count, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView config = chip("AI配置");
        activity.setTapClickListener(config, v -> showConfig());
        toolbar.addView(config, PageViewUtils.wrapWrap());

        TextView summarize = chip("AI汇总");
        summarize.setBackground(activity.roundRect(activity.primaryContainerColor(), 16));
        summarize.setTextColor(activity.primaryDeepColor());
        LinearLayout.LayoutParams summarizeLp = PageViewUtils.wrapWrap();
        summarizeLp.leftMargin = activity.dp(8);
        toolbar.addView(summarize, summarizeLp);
        activity.setTapClickListener(summarize, v -> summarizeSelected());
        root.addView(toolbar, PageViewUtils.matchWrap());

        keywordInput = new EditText(activity);
        keywordInput.setHint("通知标题或正文");
        keywordInput.setSingleLine(true);
        keywordInput.setInputType(InputType.TYPE_CLASS_TEXT);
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

        LinearLayout filters = new LinearLayout(activity);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        dateFilter = chip("今天");
        dateFilter.setMaxLines(1);
        dateFilter.setEllipsize(TextUtils.TruncateAt.END);
        activity.setTapClickListener(dateFilter, v -> showDatePicker());
        filters.addView(dateFilter, PageViewUtils.wrapWrap());
        appFilter = chip("全部应用");
        appFilter.setMaxLines(1);
        appFilter.setEllipsize(TextUtils.TruncateAt.END);
        appFilter.setMaxWidth(activity.dp(180));
        LinearLayout.LayoutParams appLp = PageViewUtils.wrapWrap();
        appLp.leftMargin = activity.dp(8);
        filters.addView(appFilter, appLp);
        activity.setTapClickListener(appFilter, v -> showAppPicker());
        statusFilter = chip("全部状态");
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
        selectionCount = text("已选 0 条", 12, activity.subtextColor());
        selectionBar.addView(selectionCount, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView selectAll = chip("全选");
        selectionBar.addView(selectAll, PageViewUtils.wrapWrap());
        activity.setTapClickListener(selectAll, v -> selectFilteredRows(false));
        TextView invert = chip("反选");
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

        buildSummarySection(root);
    }

    private final Runnable debouncedReload = this::reload;
    private final Runnable scrollToSummaryRunnable = this::performScrollToSummarySection;

    private void loadPackages() {
        EXECUTOR.execute(() -> {
            List<String> packages;
            try {
                packages = NotificationArchive.packages(activity.getApplicationContext());
            } catch (Throwable ignored) {
                packages = new ArrayList<>();
            }
            List<String> finalPackages = packages;
            activity.runOnUiThread(() -> {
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
        EXECUTOR.execute(() -> {
            long total = 0;
            List<NotificationArchive.Row> result = new ArrayList<>();
            try {
                total = NotificationArchive.count(activity.getApplicationContext(), packages, day, query, events);
                result = NotificationArchive.query(activity.getApplicationContext(), packages, day, query,
                        QUERY_LIMIT, 0, events);
            } catch (Throwable ignored) {
            }
            final long finalTotal = total;
            final List<NotificationArchive.Row> finalRows = result;
            activity.runOnUiThread(() -> {
                if (requestGeneration != generation || activity.isDestroyed() || activity.isFinishing()) return;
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
        if (rows.isEmpty()) {
            TextView empty = text("没有符合条件的通知", 14, activity.subtextColor());
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(activity.dp(12), activity.dp(28), activity.dp(12), activity.dp(28));
            resultList.addView(empty, PageViewUtils.matchWrap());
            return;
        }
        SimpleDateFormat timeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        for (int i = 0; i < rows.size(); i++) {
            NotificationArchive.Row row = rows.get(i);
            if (i > 0) resultList.addView(new MaterialDivider(activity), PageViewUtils.matchWrap());
            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.HORIZONTAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
            CheckBox check = new CheckBox(activity);
            check.setButtonTintList(ColorStateList.valueOf(activity.primaryColor()));
            check.setContentDescription("选择通知");
            check.setChecked(selectedRows.contains(row.id));
            check.setOnCheckedChangeListener((button, checked) -> {
                if (checked) selectedRows.add(row.id);
                else selectedRows.remove(row.id);
                updateCount();
            });
            item.addView(check, new LinearLayout.LayoutParams(activity.dp(44), activity.dp(48)));

            LinearLayout details = new LinearLayout(activity);
            details.setOrientation(LinearLayout.VERTICAL);
            String appName = appName(row.packageName);
            TextView heading = text(appName + "  ·  " + timeFormat.format(new Date(row.time)),
                    12, activity.subtextColor());
            details.addView(heading, PageViewUtils.matchWrap());
            String summary = NotificationArchivePageController.summaryForAi(row);
            TextView body = text(summary, 14, activity.textColor());
            body.setMaxLines(3);
            details.addView(body, PageViewUtils.matchWrapWithTop(activity, 3));
            item.addView(details, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            resultList.addView(item, PageViewUtils.matchWrap());
        }
        if (hasMore) {
            TextView more = chip("加载更多");
            more.setGravity(Gravity.CENTER);
            activity.setTapClickListener(more, v -> loadMore());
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
        EXECUTOR.execute(() -> {
            List<NotificationArchive.Row> result;
            try {
                result = NotificationArchive.query(activity.getApplicationContext(), packages, day,
                        query, QUERY_LIMIT, queryOffset, events);
            } catch (Throwable ignored) {
                result = new ArrayList<>();
            }
            List<NotificationArchive.Row> next = result;
            activity.runOnUiThread(() -> {
                if (requestGeneration != generation || activity.isDestroyed() || activity.isFinishing()) return;
                rows.addAll(next);
                offset = rows.size();
                hasMore = next.size() >= QUERY_LIMIT;
                renderRows();
                updateCount();
            });
        });
    }

    private void updateCount() {
        if (count != null) count.setText("匹配 " + totalCount + " 条 · 已选 " + selectedRows.size() + " 条");
        if (selectionCount != null) selectionCount.setText("已选 " + selectedRows.size() + " 条");
    }

    private void selectFilteredRows(boolean invert) {
        if (selectingFilteredRows || totalCount == 0) return;
        selectingFilteredRows = true;
        selectionCount.setText("正在读取筛选结果…");
        final int requestGeneration = generation;
        final String day = selectedDay;
        final String query = keyword.isEmpty() ? null : keyword;
        final Set<String> packages = selectedPackages.isEmpty()
                ? null : new LinkedHashSet<>(selectedPackages);
        final Set<String> events = new LinkedHashSet<>(selectedEvents);
        EXECUTOR.execute(() -> {
            List<Long> matchingIds = new ArrayList<>();
            int queryOffset = 0;
            while (requestGeneration == generation) {
                List<NotificationArchive.Row> page;
                try {
                    page = NotificationArchive.query(activity.getApplicationContext(), packages, day,
                            query, QUERY_LIMIT, queryOffset, events);
                } catch (Throwable ignored) {
                    page = new ArrayList<>();
                }
                for (NotificationArchive.Row row : page) matchingIds.add(row.id);
                queryOffset += page.size();
                if (page.size() < QUERY_LIMIT) break;
            }
            activity.runOnUiThread(() -> {
                selectingFilteredRows = false;
                if (requestGeneration != generation || activity.isDestroyed() || activity.isFinishing()) return;
                if (invert) {
                    Set<Long> inverted = new HashSet<>();
                    for (Long id : matchingIds) {
                        if (!selectedRows.contains(id)) inverted.add(id);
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

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (!TextUtils.isEmpty(selectedDay)) {
            try {
                Date parsed = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDay);
                if (parsed != null) calendar.setTime(parsed);
            } catch (Exception ignored) {
            }
        }
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("筛选日期")
                .setItems(new String[]{"今天", "全部日期", "选择日期"}, (d, which) -> {
                    if (which == 0) selectedDay = today();
                    else if (which == 1) selectedDay = null;
                    else {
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
        dateFilter.setText(selectedDay == null ? "全部日期"
                : today().equals(selectedDay) ? "今天" : selectedDay);
        dateFilter.setContentDescription("筛选日期：" + dateFilter.getText());
    }

    private void showAppPicker() {
        if (knownPackages.isEmpty()) loadPackages();
        List<String> packages = new ArrayList<>(knownPackages);
        if (packages.isEmpty()) {
            activity.showToast("暂无归档应用");
            return;
        }
        String[] labels = new String[packages.size()];
        boolean[] checked = new boolean[packages.size()];
        for (int i = 0; i < packages.size(); i++) {
            String packageName = packages.get(i);
            labels[i] = appName(packageName);
            checked[i] = selectedPackages.contains(packageName);
        }
        Set<String> pending = new LinkedHashSet<>(selectedPackages);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("筛选应用")
                .setMultiChoiceItems(labels, checked, (d, which, value) -> {
                    String packageName = packages.get(which);
                    if (value) pending.add(packageName);
                    else pending.remove(packageName);
                })
                .setNeutralButton("全部", (d, which) -> {
                    selectedPackages.clear();
                    updateAppLabel();
                    reload();
                })
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, which) -> {
                    selectedPackages.clear();
                    selectedPackages.addAll(pending);
                    updateAppLabel();
                    reload();
                }).show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private void updateAppLabel() {
        appFilter.setText(selectedPackages.isEmpty() ? "全部应用"
                : selectedPackages.size() == 1 ? appName(selectedPackages.iterator().next())
                : selectedPackages.size() + " 个应用");
        appFilter.setContentDescription("筛选应用：" + appFilter.getText());
    }

    private void showStatusPicker() {
        boolean[] checked = new boolean[EVENT_TYPES.length];
        for (int i = 0; i < EVENT_TYPES.length; i++) checked[i] = selectedEvents.contains(EVENT_TYPES[i]);
        Set<String> pending = new LinkedHashSet<>(selectedEvents);
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("筛选状态")
                .setMultiChoiceItems(EVENT_LABELS, checked, (d, which, value) -> {
                    if (value) pending.add(EVENT_TYPES[which]);
                    else pending.remove(EVENT_TYPES[which]);
                })
                .setNegativeButton("取消", null)
                .setPositiveButton("确定", (d, which) -> {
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
            statusFilter.setText("全部状态");
        } else if (selectedEvents.isEmpty()) {
            statusFilter.setText("无状态");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < EVENT_TYPES.length; i++) {
                if (selectedEvents.contains(EVENT_TYPES[i])) {
                    if (sb.length() > 0) sb.append("、");
                    sb.append(EVENT_LABELS[i]);
                }
            }
            statusFilter.setText(sb.toString());
        }
        statusFilter.setContentDescription("筛选状态：" + statusFilter.getText());
        chipStyle(statusFilter, !selectedEvents.isEmpty());
    }

    private void showConfig() {
        LinearLayout fields = new LinearLayout(activity);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(activity.dp(20), activity.dp(8), activity.dp(20), activity.dp(4));

        String savedProtocolType = activity.prefs().getString(PREF_AI_PROTOCOL_TYPE, "");
        String legacyEndpointType = activity.prefs().getString(PREF_AI_ENDPOINT_TYPE, "");
        String savedEndpoint = activity.prefs().getString(PREF_AI_ENDPOINT, "");
        String savedApiAddress = activity.prefs().getString(PREF_AI_API_ADDRESS, "/v1/chat/completions");

        TextView protocolTypeLabel = text("API 类型", 12, activity.subtextColor());
        List<String> protocolTypeLabels = new ArrayList<>(API_PROTOCOLS.length);
        for (ApiProtocol protocol : API_PROTOCOLS) {
            protocolTypeLabels.add(protocol.label);
        }
        Spinner protocolType = new Spinner(activity);
        ArrayAdapter<String> protocolTypeAdapter = new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_item, protocolTypeLabels);
        protocolTypeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        protocolType.setAdapter(protocolTypeAdapter);
        int initialTypeIndex = resolveProtocolTypeIndex(
                savedProtocolType, legacyEndpointType, savedApiAddress);
        protocolType.setSelection(initialTypeIndex, false);
        LinearLayout protocolTypeContainer = wrapSpinnerWithArrow(protocolType);

        TextView endpointLabel = text("AI 端点", 12, activity.subtextColor());
        EditText endpoint = configInput("AI 端点，例如 https://api.openai.com",
                savedEndpoint, false);
        TextView apiAddressLabel = text(
                "API 地址（可修改，支持 /v1/chat/completions、/v1/responses、/chat/completions 或完整 URL）",
                12, activity.subtextColor());
        EditText apiAddress = configInput(
                "API 地址，如 /v1/chat/completions、/v1/responses 或完整 URL",
                savedApiAddress, false);

        final int[] lastSelectedTypeIndex = {initialTypeIndex};
        protocolType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == lastSelectedTypeIndex[0]
                        || position < 0 || position >= API_PROTOCOLS.length) {
                    return;
                }
                lastSelectedTypeIndex[0] = position;
                ApiProtocol protocol = API_PROTOCOLS[position];
                if (!protocol.defaultApiAddress.isEmpty()) {
                    apiAddress.setText(protocol.defaultApiAddress);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        String savedModel = activity.prefs().getString(PREF_AI_MODEL, "");
        List<String> modelOptions = new ArrayList<>();
        if (!savedModel.isEmpty()) modelOptions.add(savedModel);
        Spinner model = new Spinner(activity);
        ArrayAdapter<String> modelAdapter = new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_item, modelOptions);
        modelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        model.setAdapter(modelAdapter);
        LinearLayout modelContainer = wrapSpinnerWithArrow(model);
        TextView fetchModels = chip("获取模型");
        LinearLayout modelRow = new LinearLayout(activity);
        modelRow.setGravity(Gravity.CENTER_VERTICAL);
        modelRow.addView(modelContainer, new LinearLayout.LayoutParams(0,
                activity.dp(48), 1f));
        LinearLayout.LayoutParams fetchLp = PageViewUtils.wrapWrap();
        fetchLp.leftMargin = activity.dp(8);
        modelRow.addView(fetchModels, fetchLp);
        EditText key = configInput("API 密钥", activity.prefs().getString(PREF_AI_API_KEY, ""), true);
        EditText prompt = multilineConfigInput("提示词（可选，默认留空）",
                activity.prefs().getString(PREF_AI_PROMPT, ""));

        fields.addView(protocolTypeLabel, PageViewUtils.matchWrap());
        LinearLayout.LayoutParams protocolTypeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, activity.dp(48));
        protocolTypeLp.topMargin = activity.dp(4);
        fields.addView(protocolTypeContainer, protocolTypeLp);
        fields.addView(endpointLabel, PageViewUtils.matchWrapWithTop(activity, 10));
        fields.addView(endpoint, PageViewUtils.matchWrapWithTop(activity, 4));
        fields.addView(apiAddressLabel, PageViewUtils.matchWrapWithTop(activity, 10));
        fields.addView(apiAddress, PageViewUtils.matchWrapWithTop(activity, 4));
        fields.addView(modelRow, PageViewUtils.matchWrapWithTop(activity, 10));
        fields.addView(key, PageViewUtils.matchWrapWithTop(activity, 10));
        fields.addView(prompt, PageViewUtils.matchWrapWithTop(activity, 10));
        activity.setTapClickListener(fetchModels, v -> fetchModels(endpoint, apiAddress, key,
                model, modelAdapter, modelOptions));
        ScrollView dialogScroll = new ScrollView(activity);
        dialogScroll.addView(fields, PageViewUtils.matchWrap());
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("AI 汇总配置")
                .setView(dialogScroll)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, which) -> {
                    int selectedPos = protocolType.getSelectedItemPosition();
                    String protocolId = selectedPos >= 0 && selectedPos < API_PROTOCOLS.length
                            ? API_PROTOCOLS[selectedPos].id : API_PROTOCOLS[0].id;
                    activity.prefs().edit()
                            .putString(PREF_AI_PROTOCOL_TYPE, protocolId)
                            .putString(PREF_AI_ENDPOINT, endpoint.getText().toString().trim())
                            .putString(PREF_AI_API_ADDRESS, apiAddress.getText().toString().trim())
                            .putString(PREF_AI_MODEL, model.getSelectedItem() == null
                                    ? "" : String.valueOf(model.getSelectedItem()))
                            .putString(PREF_AI_API_KEY, key.getText().toString().trim())
                            .putString(PREF_AI_PROMPT, prompt.getText().toString().trim()).apply();
                })
                .show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }

    private int resolveProtocolTypeIndex(String savedProtocolType, String legacyEndpointType,
            String savedApiAddress) {
        if (!TextUtils.isEmpty(savedProtocolType)) {
            for (int i = 0; i < API_PROTOCOLS.length; i++) {
                if (API_PROTOCOLS[i].id.equals(savedProtocolType)
                        || API_PROTOCOLS[i].label.equals(savedProtocolType)) {
                    return i;
                }
            }
        }
        if (!TextUtils.isEmpty(legacyEndpointType)) {
            String normalizedLegacy = legacyEndpointType.trim().toLowerCase(Locale.US);
            if ("openai".equals(normalizedLegacy)
                    || "deepseek".equals(normalizedLegacy)
                    || "ollama".equals(normalizedLegacy)
                    || "openai 兼容".equals(normalizedLegacy)) {
                return 0;
            }
            if ("custom".equals(normalizedLegacy) || "本地自定义".equals(legacyEndpointType.trim())) {
                return 2;
            }
        }
        String normalizedAddress = savedApiAddress == null
                ? "" : savedApiAddress.trim().toLowerCase(Locale.US);
        if (normalizedAddress.endsWith("/responses")) {
            return 1;
        }
        return 0;
    }

    private static final class ApiProtocol {
        final String id;
        final String label;
        final String defaultApiAddress;

        ApiProtocol(String id, String label, String defaultApiAddress) {
            this.id = id;
            this.label = label;
            this.defaultApiAddress = defaultApiAddress;
        }
    }

    private LinearLayout wrapSpinnerWithArrow(Spinner spinner) {
        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setGravity(Gravity.CENTER_VERTICAL);
        container.setMinimumHeight(activity.dp(48));
        container.setBackground(activity.outlinedRect(
                activity.surfaceSoftColor(), activity.strokeColor(), 1, 10));
        container.setPadding(activity.dp(8), 0, activity.dp(12), 0);

        spinner.setBackground(null);
        spinner.setPadding(0, 0, activity.dp(4), 0);
        spinner.setMinimumHeight(activity.dp(48));
        container.addView(spinner, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        ImageView arrow = new ImageView(activity);
        arrow.setImageResource(R.drawable.ic_section_expand);
        arrow.setColorFilter(activity.textColor());
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams arrowLp = new LinearLayout.LayoutParams(
                activity.dp(20), activity.dp(20));
        arrowLp.leftMargin = activity.dp(4);
        container.addView(arrow, arrowLp);

        activity.setTapClickListener(container, v -> spinner.performClick());
        return container;
    }

    private EditText configInput(String hint, String value, boolean secret) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setText(value);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setTextColor(activity.textColor());
        input.setHintTextColor(activity.subtextColor());
        input.setInputType(secret ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setBackground(activity.roundRect(activity.surfaceSoftColor(), 10));
        input.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        return input;
    }

    private EditText multilineConfigInput(String hint, String value) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setText(value);
        input.setSingleLine(false);
        input.setMinLines(3);
        input.setMaxLines(6);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setTextSize(14);
        input.setTextColor(activity.textColor());
        input.setHintTextColor(activity.subtextColor());
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setBackground(activity.roundRect(activity.surfaceSoftColor(), 10));
        input.setPadding(activity.dp(12), activity.dp(8), activity.dp(12), activity.dp(8));
        input.setVerticalScrollBarEnabled(true);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        float[] lastY = {0f};
        input.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    lastY[0] = event.getY();
                    view.getParent().requestDisallowInterceptTouchEvent(
                            view.canScrollVertically(-1) || view.canScrollVertically(1));
                }
                case MotionEvent.ACTION_MOVE -> {
                    float delta = lastY[0] - event.getY();
                    if (delta != 0f) {
                        view.getParent().requestDisallowInterceptTouchEvent(
                                view.canScrollVertically(delta > 0f ? 1 : -1));
                    }
                    lastY[0] = event.getY();
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        view.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
        return input;
    }

    private void fetchModels(EditText endpoint, EditText apiAddress, EditText key, Spinner model,
            ArrayAdapter<String> adapter, List<String> options) {
        String endpointValue = endpoint.getText().toString().trim();
        String addressValue = apiAddress.getText().toString().trim();
        String keyValue = key.getText().toString().trim();
        if (endpointValue.isEmpty() || addressValue.isEmpty()) {
            activity.showToast("请先填写 AI 端点和 API 地址");
            return;
        }
        String currentModel = model.getSelectedItem() == null
                ? "" : String.valueOf(model.getSelectedItem());
        activity.showToast("正在获取模型");
        AI_EXECUTOR.execute(() -> {
            List<String> models;
            try {
                models = requestModels(endpointValue, addressValue, keyValue);
            } catch (Exception error) {
                activity.runOnUiThread(() -> activity.showToast("获取模型失败：" + error.getMessage()));
                return;
            }
            activity.runOnUiThread(() -> {
                if (activity.isDestroyed() || activity.isFinishing()) return;
                options.clear();
                options.addAll(models);
                adapter.notifyDataSetChanged();
                int selected = options.indexOf(currentModel);
                model.setSelection(selected >= 0 ? selected : 0);
                activity.showToast("已获取 " + models.size() + " 个模型");
            });
        });
    }

    private List<String> requestModels(String endpoint, String apiAddress, String apiKey)
            throws Exception {
        String url = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        if (apiAddress.startsWith("http://") || apiAddress.startsWith("https://")) {
            url = apiAddress;
        } else {
            url += apiAddress.startsWith("/") ? apiAddress : "/" + apiAddress;
        }
        if (url.endsWith("/chat/completions")) {
            url = url.substring(0, url.length() - "/chat/completions".length()) + "/models";
        } else if (url.endsWith("/completions")) {
            url = url.substring(0, url.length() - "/completions".length()) + "/models";
        } else if (url.endsWith("/responses")) {
            url = url.substring(0, url.length() - "/responses".length()) + "/models";
        } else if (url.endsWith("/")) {
            url += "models";
        } else {
            url += "/models";
        }
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        if (!apiKey.isEmpty()) {
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        }
        try {
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder response = new StringBuilder();
            if (stream != null) {
                try (InputStreamReader reader = new InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8)) {
                    char[] buffer = new char[2048];
                    int length;
                    while ((length = reader.read(buffer)) != -1) response.append(buffer, 0, length);
                }
            }
            if (status < 200 || status >= 300) throw new IOException("HTTP " + status + " " + response);
            JSONArray data = new JSONObject(response.toString()).optJSONArray("data");
            if (data == null) throw new IOException("模型列表格式不正确");
            List<String> models = new ArrayList<>();
            for (int i = 0; i < data.length(); i++) {
                String id = data.optJSONObject(i) == null ? ""
                        : data.optJSONObject(i).optString("id", "").trim();
                if (!id.isEmpty() && !models.contains(id)) models.add(id);
            }
            if (models.isEmpty()) throw new IOException("接口没有返回可用模型");
            return models;
        } finally {
            connection.disconnect();
        }
    }

    private void summarizeSelected() {
        if (selectedRows.isEmpty()) {
            activity.showToast("请先勾选通知");
            return;
        }
        String endpoint = activity.prefs().getString(PREF_AI_ENDPOINT, "").trim();
        String apiAddress = activity.prefs().getString(PREF_AI_API_ADDRESS,
                "/v1/chat/completions").trim();
        String model = activity.prefs().getString(PREF_AI_MODEL, "").trim();
        String apiKey = activity.prefs().getString(PREF_AI_API_KEY, "").trim();
        String protocolType = activity.prefs().getString(PREF_AI_PROTOCOL_TYPE, "").trim();
        if (protocolType.isEmpty()) {
            protocolType = apiAddress.toLowerCase(Locale.US).endsWith("/responses")
                    ? "responses" : "chat_completions";
        }
        final String selectedProtocolType = protocolType;
        if (endpoint.isEmpty() || apiAddress.isEmpty() || model.isEmpty()) {
            showConfig();
            return;
        }
        JSONArray notifications = new JSONArray();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        try {
            for (NotificationArchive.Row row : rows) {
                if (!selectedRows.contains(row.id)) continue;
                JSONObject item = new JSONObject();
                item.put("application", appName(row.packageName));
                item.put("title", NotificationArchivePageController.titleForAi(row));
                item.put("body", NotificationArchivePageController.bodyForAi(row));
                item.put("updated_at", format.format(new Date(row.time)));
                item.put("status", row.eventType);
                notifications.put(item);
            }
        } catch (Exception error) {
            activity.showToast("通知内容整理失败");
            return;
        }
        showSummaryProgress("已准备通知数据", "已整理 " + notifications.length()
                + " 条通知，模型：" + model + "\n正在请求 AI 并生成 HTML 页面…");
        String prompt = activity.prefs().getString(PREF_AI_PROMPT, "").trim();
        AI_EXECUTOR.execute(() -> {
            try {
                String result = requestSummary(endpoint, apiAddress, model, apiKey, selectedProtocolType,
                        prompt, notifications, partial -> activity.runOnUiThread(() -> {
                            if (!activity.isDestroyed() && !activity.isFinishing()) {
                                showSummaryProgress("AI 正在生成 HTML 页面…", partial);
                            }
                        }));
                activity.runOnUiThread(() -> {
                    if (!activity.isDestroyed() && !activity.isFinishing()) {
                        showSummaryProgress("正在渲染汇总页面…", result);
                        showSummaryHtml(normalizeSummaryHtml(result));
                    }
                });
            } catch (Exception error) {
                String message = "汇总失败：" + error.getMessage();
                activity.runOnUiThread(() -> {
                    if (!activity.isDestroyed() && !activity.isFinishing()) {
                        showSummaryError(message);
                    }
                });
            }
        });
    }

    private String requestSummary(String endpoint, String apiAddress, String model, String apiKey,
            String protocolType, String prompt, JSONArray notifications,
            Consumer<String> onProgress) throws Exception {
        String url = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        if (apiAddress.startsWith("http://") || apiAddress.startsWith("https://")) url = apiAddress;
        else url += apiAddress.startsWith("/") ? apiAddress : "/" + apiAddress;
        String systemPrompt = prompt.isEmpty()
                ? "你是通知归档分析助手。用中文准确分析通知，只依据提供的通知内容。"
                : prompt;
        String userPrompt = "请基于通知内容归纳主要事项、重要时间及重复或关联信息，并区分事实与推测。"
                + "最终仅输出一个完整、自包含的 HTML 页面，不要使用 Markdown 代码围栏，"
                + "不要引用外部脚本、样式或图片资源。\n" + notifications.toString();
        JSONObject request = new JSONObject();
        request.put("model", model);
        boolean responses = "responses".equals(protocolType)
                || apiAddress.toLowerCase(Locale.US).endsWith("/responses");
        if (responses) {
            request.put("instructions", systemPrompt);
            request.put("input", userPrompt);
        } else {
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "system").put("content", systemPrompt));
            messages.put(new JSONObject().put("role", "user").put("content", userPrompt));
            request.put("messages", messages);
        }
        request.put("stream", true);
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(60000);
        connection.setDoOutput(true);
        if (!apiKey.isEmpty()) {
            connection.setRequestProperty("Authorization", "Bearer " + apiKey);
        }
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        try {
            byte[] body = request.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder response = new StringBuilder();
            StringBuilder streamedContent = new StringBuilder();
            boolean sawStreamData = false;
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) {
                            if (!sawStreamData && !line.isEmpty()) response.append(line).append('\n');
                            continue;
                        }
                        sawStreamData = true;
                        String data = line.substring(5).trim();
                        if (data.isEmpty() || "[DONE]".equals(data)) continue;
                        JSONObject event;
                        try {
                            event = new JSONObject(data);
                        } catch (Exception ignored) {
                            continue;
                        }
                        JSONArray choices = event.optJSONArray("choices");
                        JSONObject choice = choices == null || choices.length() == 0
                                ? null : choices.optJSONObject(0);
                        JSONObject delta = choice == null ? null : choice.optJSONObject("delta");
                        String piece = delta == null ? "" : delta.optString("content", "");
                        if (piece.isEmpty() && "response.output_text.delta".equals(
                                event.optString("type", ""))) {
                            piece = event.optString("delta", "");
                        }
                        if (!piece.isEmpty()) {
                            streamedContent.append(piece);
                            onProgress.accept(streamedContent.toString());
                        }
                    }
                }
            }
            if (status < 200 || status >= 300) throw new IOException("HTTP " + status + " " + response);
            String content;
            if (sawStreamData) {
                content = streamedContent.toString().trim();
            } else {
                JSONObject responseJson = new JSONObject(response.toString());
                JSONArray choices = responseJson.optJSONArray("choices");
                JSONObject message = choices == null || choices.length() == 0
                        ? null : choices.optJSONObject(0).optJSONObject("message");
                content = message == null ? extractResponseContent(responseJson)
                        : message.optString("content", "").trim();
            }
            if (content.isEmpty()) throw new IOException("AI 未返回汇总内容");
            return content;
        } finally {
            connection.disconnect();
        }
    }

    private String extractResponseContent(JSONObject response) {
        String direct = response.optString("output_text", "").trim();
        if (!direct.isEmpty()) return direct;
        JSONArray output = response.optJSONArray("output");
        if (output == null) return "";
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < output.length(); i++) {
            JSONObject item = output.optJSONObject(i);
            if (item == null) continue;
            JSONArray parts = item.optJSONArray("content");
            if (parts == null) continue;
            for (int j = 0; j < parts.length(); j++) {
                JSONObject part = parts.optJSONObject(j);
                if (part == null) continue;
                String text = part.optString("text", "");
                if (!text.isEmpty()) content.append(text);
            }
        }
        return content.toString().trim();
    }

    private String normalizeSummaryHtml(String content) {
        String html = content.trim();
        if (html.startsWith("```") && html.endsWith("```")) {
            int firstLineEnd = html.indexOf('\n');
            if (firstLineEnd >= 0) html = html.substring(firstLineEnd + 1, html.length() - 3).trim();
        }
        return html;
    }

    private void buildSummarySection(LinearLayout root) {
        summaryCard = new MaterialCardView(activity);
        summaryCard.setCardElevation(0f);
        summaryCard.setStrokeWidth(activity.dp(1));
        summaryCard.setStrokeColor(activity.strokeColor());
        summaryCard.setRadius(activity.dp(16));
        summaryCard.setCardBackgroundColor(activity.surfaceSoftColor());
        summaryCard.setVisibility(View.GONE);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(activity.dp(14), activity.dp(12), activity.dp(14), activity.dp(14));

        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleView = text("AI 汇总", 15, activity.textColor());
        titleView.setTypeface(titleView.getTypeface(), Typeface.BOLD);
        headerRow.addView(titleView, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        summaryCopyButton = chip("复制结果");
        activity.setTapClickListener(summaryCopyButton, v -> copySummaryResult());
        headerRow.addView(summaryCopyButton, PageViewUtils.wrapWrap());

        TextView hideButton = chip("收起");
        chipStyle(hideButton, false);
        LinearLayout.LayoutParams hideLp = PageViewUtils.wrapWrap();
        hideLp.leftMargin = activity.dp(6);
        headerRow.addView(hideButton, hideLp);
        activity.setTapClickListener(hideButton, v -> summaryCard.setVisibility(View.GONE));

        container.addView(headerRow, PageViewUtils.matchWrap());

        summaryStatusView = text("", 12, activity.primaryDeepColor());
        summaryStatusView.setPadding(activity.dp(10), activity.dp(4), activity.dp(10), activity.dp(4));
        summaryStatusView.setBackground(activity.roundRect(activity.primaryContainerColor(), 10));
        container.addView(summaryStatusView, PageViewUtils.wrapWrapWithTop(activity, 8));

        summaryProcessView = text("", 13, activity.textColor());
        summaryProcessView.setTextIsSelectable(true);
        summaryProcessView.setLineSpacing(activity.dp(3), 1f);
        summaryProcessView.setPadding(activity.dp(10), activity.dp(8), activity.dp(10), activity.dp(8));
        summaryProcessView.setBackground(activity.roundRect(activity.surfaceColor(), 12));
        summaryProcessView.setVisibility(View.GONE);
        container.addView(summaryProcessView, PageViewUtils.matchWrapWithTop(activity, 8));

        summaryWebContainer = new FrameLayout(activity);
        summaryWebContainer.setVisibility(View.GONE);
        summaryWebView = createSummaryWebView();
        summaryWebContainer.addView(summaryWebView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        container.addView(summaryWebContainer, PageViewUtils.matchWrapWithTop(activity, 8));

        summaryCard.addView(container, PageViewUtils.matchWrap());
        root.addView(summaryCard, PageViewUtils.matchWrapWithTop(activity, 12));
    }

    private WebView createSummaryWebView() {
        WebView webView = new WebView(activity);
        webView.setBackgroundColor(Color.TRANSPARENT);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setBlockNetworkLoads(true);
        settings.setBlockNetworkImage(true);
        settings.setLoadsImagesAutomatically(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setDomStorageEnabled(false);
        settings.setDatabaseEnabled(false);
        settings.setGeolocationEnabled(false);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setDefaultTextEncodingName("utf-8");
        settings.setLoadWithOverviewMode(false);
        settings.setUseWideViewPort(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String scheme = request != null && request.getUrl() != null
                        ? request.getUrl().getScheme() : null;
                if ("about".equalsIgnoreCase(scheme) || "data".equalsIgnoreCase(scheme)) {
                    return null;
                }
                return new WebResourceResponse("text/plain", "utf-8",
                        new ByteArrayInputStream(new byte[0]));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.requestLayout();
                if (summaryWebContainer != null) summaryWebContainer.requestLayout();
            }
        });
        return webView;
    }

    private void showSummaryProgress(String status, String partialText) {
        if (summaryCard == null) return;
        summaryCard.setVisibility(View.VISIBLE);
        applySummaryStatus(TextUtils.isEmpty(status) ? "正在生成 AI 汇总…" : status, false);
        String content = partialText == null ? "" : partialText.trim();
        summaryProcessView.setVisibility(View.VISIBLE);
        if (content.isEmpty()) {
            summaryProcessView.setTextColor(activity.subtextColor());
            summaryProcessView.setText("等待模型输出…");
        } else {
            summaryProcessView.setTextColor(activity.textColor());
            summaryProcessView.setText(content);
        }
        summaryWebContainer.setVisibility(View.GONE);
        latestSummaryCopyText = content;
        scrollToSummarySection();
    }

    private void showSummaryHtml(String html) {
        if (summaryCard == null) return;
        String trimmed = html == null ? "" : html.trim();
        if (trimmed.isEmpty()) {
            showSummaryError("AI 未返回汇总内容");
            return;
        }
        summaryCard.setVisibility(View.VISIBLE);
        applySummaryStatus("汇总完成", false);
        summaryProcessView.setVisibility(View.GONE);
        summaryWebContainer.setVisibility(View.VISIBLE);
        summaryWebView.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        summaryWebView.loadDataWithBaseURL(null, wrapHtmlForDisplay(trimmed),
                "text/html", "utf-8", null);
        latestSummaryCopyText = extractCopyTextFromHtml(trimmed);
        scrollToSummarySection();
    }

    private void showSummaryError(String error) {
        if (summaryCard == null) return;
        String message = TextUtils.isEmpty(error) ? "AI 汇总失败" : error.trim();
        summaryCard.setVisibility(View.VISIBLE);
        applySummaryStatus("汇总失败", true);
        summaryProcessView.setVisibility(View.VISIBLE);
        summaryProcessView.setTextColor(activity.errorColor());
        summaryProcessView.setText(message);
        summaryWebContainer.setVisibility(View.GONE);
        latestSummaryCopyText = message;
        scrollToSummarySection();
    }

    private void applySummaryStatus(String status, boolean isError) {
        summaryStatusView.setText(status);
        if (isError) {
            int errorColor = activity.errorColor();
            int softErrorBg = Color.argb(0x1E, Color.red(errorColor),
                    Color.green(errorColor), Color.blue(errorColor));
            summaryStatusView.setBackground(activity.roundRect(softErrorBg, 10));
            summaryStatusView.setTextColor(errorColor);
        } else {
            summaryStatusView.setBackground(activity.roundRect(activity.primaryContainerColor(), 10));
            summaryStatusView.setTextColor(activity.primaryDeepColor());
        }
    }

    private void copySummaryResult() {
        if (TextUtils.isEmpty(latestSummaryCopyText)) {
            activity.showToast("暂无可复制的汇总结果");
            return;
        }
        ClipboardManager clipboard = (ClipboardManager)
                activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            activity.showToast("剪贴板不可用");
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("AI 汇总", latestSummaryCopyText));
        activity.showToast("已复制");
    }

    private void scrollToSummarySection() {
        if (summaryCard == null) return;
        summaryCard.removeCallbacks(scrollToSummaryRunnable);
        summaryCard.post(scrollToSummaryRunnable);
    }

    private void performScrollToSummarySection() {
        if (summaryCard == null || !summaryCard.isAttachedToWindow()
                || summaryCard.getVisibility() != View.VISIBLE
                || activity.isDestroyed() || activity.isFinishing()) {
            return;
        }
        ScrollView scrollView = findParentScrollView(summaryCard);
        if (scrollView == null) return;
        Rect bounds = new Rect();
        summaryCard.getDrawingRect(bounds);
        scrollView.offsetDescendantRectToMyCoords(summaryCard, bounds);
        scrollView.smoothScrollTo(0, Math.max(0, bounds.top - activity.dp(8)));
    }

    private ScrollView findParentScrollView(View view) {
        ViewParent parent = view.getParent();
        while (parent instanceof View) {
            if (parent instanceof ScrollView) {
                return (ScrollView) parent;
            }
            parent = parent.getParent();
        }
        return null;
    }

    private String wrapHtmlForDisplay(String raw) {
        String lower = raw.toLowerCase(Locale.US);
        if (lower.contains("<html") || lower.startsWith("<!doctype")) {
            return raw;
        }
        String bodyHtml = raw.contains("<") ? raw
                : TextUtils.htmlEncode(raw).replace("\r\n", "\n").replace("\n", "<br/>");
        String textHex = cssHex(activity.textColor());
        String subtextHex = cssHex(activity.subtextColor());
        String primaryHex = cssHex(activity.primaryColor());
        String surfaceHex = cssHex(activity.surfaceColor());
        String strokeHex = cssHex(activity.strokeColor());
        return "<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<style>"
                + "body{margin:0;padding:0;background:transparent;color:" + textHex
                + ";font-size:14px;line-height:1.6;word-wrap:break-word;overflow-wrap:anywhere;}"
                + "h1,h2,h3,h4{color:" + textHex + ";margin:10px 0 6px;line-height:1.35;}"
                + "h1{font-size:17px;}h2{font-size:16px;}h3,h4{font-size:15px;}"
                + "p{margin:6px 0;}"
                + "ul,ol{margin:6px 0;padding-left:20px;}li{margin:3px 0;}"
                + "a{color:" + primaryHex + ";}"
                + "blockquote{margin:8px 0;padding:6px 10px;border-left:3px solid " + primaryHex
                + ";color:" + subtextHex + ";background:" + surfaceHex + ";border-radius:6px;}"
                + "code,pre{background:" + surfaceHex + ";border-radius:6px;font-size:12.5px;}"
                + "code{padding:1px 4px;}"
                + "pre{padding:8px 10px;white-space:pre-wrap;word-break:break-word;}"
                + "table{width:100%;border-collapse:collapse;margin:8px 0;font-size:13px;}"
                + "th,td{border:1px solid " + strokeHex + ";padding:6px 8px;text-align:left;}"
                + "hr{border:none;border-top:1px solid " + strokeHex + ";margin:10px 0;}"
                + "</style></head><body>" + bodyHtml + "</body></html>";
    }

    private String extractCopyTextFromHtml(String html) {
        if (TextUtils.isEmpty(html)) return "";
        if (!html.contains("<")) return html.trim();
        String cleaned = html.replaceAll("(?is)<(head|style|script)[^>]*>.*?</\\1>", "");
        String plain = Html.fromHtml(cleaned, Html.FROM_HTML_MODE_LEGACY).toString().trim();
        return plain.isEmpty() ? html.trim() : plain;
    }

    private static String cssHex(int color) {
        return String.format(Locale.US, "#%06X", 0xFFFFFF & color);
    }

    private String appName(String packageName) {
        if (TextUtils.isEmpty(packageName)) return "未知应用";
        try {
            PackageManager pm = activity.getPackageManager();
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
