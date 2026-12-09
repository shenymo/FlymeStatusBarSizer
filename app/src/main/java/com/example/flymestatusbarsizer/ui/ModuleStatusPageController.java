package com.example.flymestatusbarsizer.ui;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Parcelable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.status.ModuleStatusReader;
import com.example.flymestatusbarsizer.util.I18n;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

public final class ModuleStatusPageController {
    private static final int INSTALLED = 0;
    private static final int PENDING = 1;
    private static final int PROCESSES = 2;

    private static final int TYPE_GROUP_HEADER = 0;
    private static final int TYPE_SIGNATURE = 1;
    private static final int TYPE_PROCESS = 2;

    private static final String FRAMEWORK_PACKAGE = "android";

    private final MainActivity activity;
    private final PackageManager packageManager;
    private final EditText searchInput;
    private final View searchClear;
    private final TabLayout tabs;
    private final TextView notice;
    private final View loading;
    private final TextView empty;
    private final RecyclerView list;
    private final LinearLayoutManager layoutManager;
    private final StatusAdapter adapter;
    private final Parcelable[] scrollStates = new Parcelable[3];
    private final Set<String> expandedInstalledGroups = new HashSet<>();
    private final Set<String> expandedPendingGroups = new HashSet<>();
    private final Map<String, AppMeta> appMetaCache = new HashMap<>();
    private Drawable defaultAppIcon;
    private ModuleStatusReader.Snapshot snapshot;
    private int selectedTab = INSTALLED;
    private String searchQuery = "";
    private boolean restoreScroll;

    private ModuleStatusPageController(MainActivity activity, LinearLayout root) {
        this.activity = activity;
        this.packageManager = activity.getPackageManager();
        searchInput = root.findViewById(R.id.module_status_search_input);
        searchClear = root.findViewById(R.id.module_status_search_clear);
        tabs = root.findViewById(R.id.module_status_tabs);
        notice = root.findViewById(R.id.module_status_notice);
        loading = root.findViewById(R.id.module_status_loading);
        empty = root.findViewById(R.id.module_status_empty);
        list = root.findViewById(R.id.module_status_list);
        notice.setBackground(activity.roundRect(activity.primaryContainerColor(), 14));

        layoutManager = new LinearLayoutManager(activity);
        adapter = new StatusAdapter(activity, this::resolveProcessIcon, this::toggleGroup);
        list.setLayoutManager(layoutManager);
        list.setAdapter(adapter);
        list.setItemAnimator(null);

        activity.setTapClickListener(searchClear, v -> searchInput.setText(""));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchClear.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
                String nextQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                if (nextQuery.equals(searchQuery)) return;
                searchQuery = nextQuery;
                if (snapshot != null) renderTab();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
            InputMethodManager imm = activity.getSystemService(InputMethodManager.class);
            if (imm != null) imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
            searchInput.clearFocus();
            return true;
        });

        tabs.addTab(tabs.newTab().setText(I18n.get(R.string.core_status_tab_installed)));
        tabs.addTab(tabs.newTab().setText(I18n.get(R.string.core_status_tab_pending)));
        tabs.addTab(tabs.newTab().setText(I18n.get(R.string.core_status_tab_processes)));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (!restoreScroll && list.getVisibility() == View.VISIBLE) {
                    scrollStates[selectedTab] = layoutManager.onSaveInstanceState();
                }
                selectedTab = tab.getPosition();
                restoreScroll = true;
                if (snapshot != null) renderTab();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    public static void bind(MainActivity activity, LinearLayout root) {
        ModuleStatusPageController controller = new ModuleStatusPageController(activity, root);
        activity.bindModuleStatusDetails(controller::render);
    }

    private void render(ModuleStatusReader.Snapshot next) {
        if (next.equals(snapshot)) return;
        snapshot = next;
        loading.setVisibility(View.GONE);
        tabs.getTabAt(INSTALLED).setText(tabLabel(I18n.get(R.string.core_status_tab_installed), next.installed()));
        tabs.getTabAt(PENDING).setText(tabLabel(I18n.get(R.string.core_status_tab_pending), next.pendingPoints()));
        tabs.getTabAt(PROCESSES).setText(tabLabel(I18n.get(R.string.core_status_tab_processes),
                next.installed() < 0 ? -1 : next.runningProcesses().size()));
        renderTab();
    }

    private void renderTab() {
        List<Row> rows = new ArrayList<>();
        boolean available = snapshot.installed() >= 0;
        boolean incomplete = false;
        boolean searching = !searchQuery.isEmpty();
        boolean sourceEmpty;
        String emptyText;
        switch (selectedTab) {
            case PENDING -> {
                available = snapshot.pendingPoints() >= 0;
                incomplete = available && snapshot.pendingIncomplete();
                List<ModuleStatusReader.HookGroup> groups = snapshot.pendingHookGroups();
                sourceEmpty = groups.isEmpty();
                appendHookGroupRows(rows, groups, expandedPendingGroups);
                emptyText = !sourceEmpty && searching
                        ? I18n.get(R.string.core_status_empty_no_matching_hooks)
                        : I18n.get(incomplete ? R.string.core_status_empty_pending_unconfirmed
                                : R.string.core_status_empty_no_pending);
            }
            case PROCESSES -> {
                List<ModuleStatusReader.RunningProcess> processes = snapshot.runningProcesses();
                sourceEmpty = processes.isEmpty();
                appendProcessRows(rows, processes);
                emptyText = I18n.get(!sourceEmpty && searching
                        ? R.string.core_status_empty_no_matching_processes
                        : R.string.core_status_empty_no_processes);
            }
            default -> {
                List<ModuleStatusReader.HookGroup> groups = snapshot.installedHookGroups();
                sourceEmpty = groups.isEmpty();
                appendHookGroupRows(rows, groups, expandedInstalledGroups);
                emptyText = I18n.get(!sourceEmpty && searching
                        ? R.string.core_status_empty_no_matching_hooks
                        : R.string.core_status_empty_no_installed);
            }
        }
        notice.setVisibility(incomplete && !sourceEmpty ? View.VISIBLE : View.GONE);
        empty.setText(available ? emptyText : I18n.get(R.string.core_status_empty_no_report));
        empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
        list.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
        adapter.submitList(rows, () -> {
            if (!restoreScroll) return;
            restoreScroll = false;
            Parcelable state = scrollStates[selectedTab];
            if (state == null) {
                layoutManager.scrollToPositionWithOffset(0, 0);
            } else {
                layoutManager.onRestoreInstanceState(state);
            }
        });
    }

    private void appendHookGroupRows(
            List<Row> rows,
            List<ModuleStatusReader.HookGroup> groups,
            Set<String> expandedGroups) {
        for (ModuleStatusReader.HookGroup group : groups) {
            String title = group.title();
            List<String> signatures = group.signatures();

            List<String> visibleSignatures;
            if (searchQuery.isEmpty()
                    || containsIgnoreCase(title, searchQuery)
                    || containsIgnoreCase(group.page(), searchQuery)) {
                visibleSignatures = signatures;
            } else {
                visibleSignatures = new ArrayList<>();
                for (String signature : signatures) {
                    if (containsIgnoreCase(signature, searchQuery)) {
                        visibleSignatures.add(signature);
                    }
                }
                if (visibleSignatures.isEmpty()) continue;
            }

            boolean expanded = expandedGroups.contains(title);
            rows.add(Row.groupHeader(selectedTab, title, visibleSignatures.size(), expanded, rows.isEmpty()));
            if (expanded) {
                for (String signature : visibleSignatures) {
                    rows.add(Row.signature(title, signature));
                }
            }
        }
    }

    private void appendProcessRows(List<Row> rows, List<ModuleStatusReader.RunningProcess> processes) {
        for (ModuleStatusReader.RunningProcess process : processes) {
            String appName = resolveProcessAppName(process);
            if (searchQuery.isEmpty() || matchesProcess(process, appName, searchQuery)) {
                rows.add(Row.process(process, appName));
            }
        }
    }

    private void toggleGroup(Row header) {
        if (header.tab() != selectedTab) return;
        Set<String> expandedGroups = selectedTab == PENDING
                ? expandedPendingGroups
                : expandedInstalledGroups;
        if (!expandedGroups.add(header.title())) {
            expandedGroups.remove(header.title());
        }
        renderTab();
    }

    private static boolean matchesProcess(
            ModuleStatusReader.RunningProcess process,
            String appName,
            String query) {
        return containsIgnoreCase(appName, query)
                || containsIgnoreCase(process.name(), query)
                || containsIgnoreCase(process.packageName(), query)
                || String.valueOf(process.pid()).contains(query);
    }

    private static boolean containsIgnoreCase(String text, String normalizedQuery) {
        return text.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }

    private String resolveProcessAppName(ModuleStatusReader.RunningProcess process) {
        if (process.framework()) {
            return I18n.get(R.string.core_restart_target_framework);
        }
        AppMeta meta = resolveAppMeta(process.packageName());
        return meta.label() != null ? meta.label() : process.name();
    }

    private Drawable resolveProcessIcon(ModuleStatusReader.RunningProcess process) {
        String targetPackage = process.framework() ? FRAMEWORK_PACKAGE : process.packageName();
        Drawable icon = resolveAppMeta(targetPackage).icon();
        Drawable.ConstantState state = icon.getConstantState();
        return state != null ? state.newDrawable(activity.getResources()) : icon;
    }

    private AppMeta resolveAppMeta(String packageName) {
        AppMeta cached = appMetaCache.get(packageName);
        if (cached != null) return cached;

        AppMeta resolved;
        try {
            ApplicationInfo info = packageManager.getApplicationInfo(packageName, 0);
            resolved = new AppMeta(info.loadLabel(packageManager).toString(), info.loadIcon(packageManager));
        } catch (PackageManager.NameNotFoundException ignored) {
            if (defaultAppIcon == null) {
                defaultAppIcon = packageManager.getDefaultActivityIcon();
            }
            resolved = new AppMeta(null, defaultAppIcon);
        }
        appMetaCache.put(packageName, resolved);
        return resolved;
    }

    private static String tabLabel(String title, int count) {
        return count < 0 ? title : title + " (" + count + ")";
    }

    private record AppMeta(String label, Drawable icon) {}

    private record Row(
            int type,
            int tab,
            String group,
            String title,
            int count,
            boolean expanded,
            boolean first,
            ModuleStatusReader.RunningProcess process) {

        static Row groupHeader(int tab, String title, int count, boolean expanded, boolean first) {
            return new Row(TYPE_GROUP_HEADER, tab, title, title, count, expanded, first, null);
        }

        static Row signature(String group, String signature) {
            return new Row(TYPE_SIGNATURE, -1, group, signature, 0, false, false, null);
        }

        static Row process(ModuleStatusReader.RunningProcess process, String appName) {
            return new Row(TYPE_PROCESS, PROCESSES, "", appName, 0, false, false, process);
        }
    }

    private interface IconResolver {
        Drawable resolve(ModuleStatusReader.RunningProcess process);
    }

    private static final class StatusAdapter extends ListAdapter<Row, RecyclerView.ViewHolder> {
        private final MainActivity activity;
        private final IconResolver iconResolver;
        private final Consumer<Row> onGroupToggle;

        StatusAdapter(MainActivity activity, IconResolver iconResolver, Consumer<Row> onGroupToggle) {
            super(new DiffUtil.ItemCallback<Row>() {
                @Override
                public boolean areItemsTheSame(@NonNull Row oldItem, @NonNull Row newItem) {
                    if (oldItem.type() != newItem.type()) return false;
                    return switch (oldItem.type()) {
                        case TYPE_GROUP_HEADER -> Objects.equals(oldItem.title(), newItem.title());
                        case TYPE_SIGNATURE -> Objects.equals(oldItem.group(), newItem.group())
                                && Objects.equals(oldItem.title(), newItem.title());
                        default -> oldItem.equals(newItem);
                    };
                }

                @Override
                public boolean areContentsTheSame(@NonNull Row oldItem, @NonNull Row newItem) {
                    return oldItem.equals(newItem);
                }
            });
            this.activity = activity;
            this.iconResolver = iconResolver;
            this.onGroupToggle = onGroupToggle;
        }

        @Override
        public int getItemViewType(int position) {
            return getItem(position).type();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return switch (viewType) {
                case TYPE_GROUP_HEADER -> createGroupHeaderHolder();
                case TYPE_PROCESS -> createProcessHolder();
                default -> createSignatureHolder();
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Row row = getItem(position);
            if (holder instanceof GroupHeaderHolder headerHolder) {
                headerHolder.bind(activity, row);
            } else if (holder instanceof ProcessHolder processHolder) {
                processHolder.bind(row, iconResolver.resolve(row.process()));
            } else if (holder instanceof SignatureHolder signatureHolder) {
                signatureHolder.title.setText(row.title());
            }
        }

        private GroupHeaderHolder createGroupHeaderHolder() {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(activity.dp(48));
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = activity.dp(6);
            row.setLayoutParams(params);
            row.setPadding(activity.dp(14), activity.dp(10), activity.dp(12), activity.dp(10));
            row.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));

            TextView title = new TextView(activity);
            title.setTextSize(15);
            title.setTextColor(activity.textColor());
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            title.setMaxLines(2);
            title.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(title, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView count = new TextView(activity);
            count.setTextSize(12);
            count.setTextColor(activity.primaryDeepColor());
            count.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            count.setFontFeatureSettings("tnum");
            count.setPadding(activity.dp(8), activity.dp(2), activity.dp(8), activity.dp(2));
            count.setBackground(activity.roundRect(activity.primaryContainerColor(), 10));
            LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            countParams.setMarginStart(activity.dp(10));
            countParams.setMarginEnd(activity.dp(8));
            row.addView(count, countParams);

            ImageView arrow = new ImageView(activity);
            arrow.setImageResource(R.drawable.ic_section_expand);
            arrow.setColorFilter(activity.subtextColor());
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(arrow, new LinearLayout.LayoutParams(activity.dp(20), activity.dp(20)));

            GroupHeaderHolder holder = new GroupHeaderHolder(row, title, count, arrow);
            activity.setTapClickListener(row, v -> {
                if (holder.boundRow != null) {
                    onGroupToggle.accept(holder.boundRow);
                }
            });
            return holder;
        }

        private SignatureHolder createSignatureHolder() {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            RecyclerView.LayoutParams rowParams = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.setMarginStart(activity.dp(12));
            rowParams.bottomMargin = activity.dp(6);
            row.setLayoutParams(rowParams);
            row.setPadding(activity.dp(14), activity.dp(10), activity.dp(14), activity.dp(10));
            row.setBackground(activity.outlinedRect(activity.surfaceColor(), activity.surfaceStrongColor(), 1, 12));

            TextView title = new TextView(activity);
            title.setTextSize(13);
            title.setTextColor(activity.textColor());
            title.setTextIsSelectable(true);
            row.addView(title, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            return new SignatureHolder(row, title);
        }

        private ProcessHolder createProcessHolder() {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            RecyclerView.LayoutParams rowParams = new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.bottomMargin = activity.dp(8);
            row.setLayoutParams(rowParams);
            row.setPadding(activity.dp(12), activity.dp(10), activity.dp(12), activity.dp(10));
            row.setBackground(activity.roundRect(activity.surfaceSoftColor(), 14));

            ImageView icon = new ImageView(activity);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(icon, new LinearLayout.LayoutParams(activity.dp(36), activity.dp(36)));

            LinearLayout labels = new LinearLayout(activity);
            labels.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams labelsParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            labelsParams.setMarginStart(activity.dp(12));
            labelsParams.setMarginEnd(activity.dp(10));

            TextView name = new TextView(activity);
            name.setTextSize(15);
            name.setTextColor(activity.textColor());
            name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            name.setMaxLines(1);
            name.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(name, PageViewUtils.matchWrap());

            TextView meta = new TextView(activity);
            meta.setTextSize(12);
            meta.setTextColor(activity.subtextColor());
            meta.setFontFeatureSettings("tnum");
            meta.setMaxLines(3);
            meta.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(meta, PageViewUtils.matchWrapWithTop(activity, 2));

            row.addView(labels, labelsParams);

            TextView restart = activity.filledButton("", activity.primaryColor(), Color.WHITE);
            restart.setTextSize(13);
            restart.setMaxLines(1);
            restart.setMinWidth(0);
            restart.setMinimumWidth(0);
            restart.setMinHeight(activity.dp(48));
            restart.setPadding(activity.dp(12), activity.dp(4), activity.dp(12), activity.dp(4));
            row.addView(restart, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            ProcessHolder holder = new ProcessHolder(row, icon, name, meta, restart);
            activity.setTapClickListener(restart, v -> {
                activity.restartModuleProcess(holder.boundRow.process(), holder.boundRow.title());
            });
            return holder;
        }
    }

    private static final class GroupHeaderHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView count;
        final ImageView arrow;
        Row boundRow;

        GroupHeaderHolder(View row, TextView title, TextView count, ImageView arrow) {
            super(row);
            this.title = title;
            this.count = count;
            this.arrow = arrow;
        }

        void bind(MainActivity activity, Row row) {
            boundRow = row;
            title.setText(row.title());
            count.setText(String.valueOf(row.count()));
            arrow.setRotation(row.expanded() ? 0f : -90f);
            itemView.setContentDescription(I18n.get(
                    row.expanded() ? R.string.core_status_group_cd_expanded_fmt
                            : R.string.core_status_group_cd_collapsed_fmt,
                    row.title(), row.count()));
            RecyclerView.LayoutParams params = (RecyclerView.LayoutParams) itemView.getLayoutParams();
            int expectedTop = activity.dp(row.first() ? 0 : 2);
            if (params.topMargin != expectedTop) {
                params.topMargin = expectedTop;
                itemView.setLayoutParams(params);
            }
        }
    }

    private static final class SignatureHolder extends RecyclerView.ViewHolder {
        final TextView title;

        SignatureHolder(View row, TextView title) {
            super(row);
            this.title = title;
        }
    }

    private static final class ProcessHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView meta;
        final TextView restart;
        Row boundRow;

        ProcessHolder(View row, ImageView icon, TextView name, TextView meta, TextView restart) {
            super(row);
            this.icon = icon;
            this.name = name;
            this.meta = meta;
            this.restart = restart;
        }

        void bind(Row row, Drawable appIcon) {
            boundRow = row;
            ModuleStatusReader.RunningProcess process = row.process();
            String appName = row.title();
            String processName = process.name();

            icon.setImageDrawable(appIcon);
            name.setText(appName);

            String pid = "PID\u00A0" + process.pid();
            meta.setText(processName.equals(appName) ? pid : processName + " · " + pid);

            String buttonText = I18n.get(process.framework()
                    ? R.string.core_action_reboot_device : R.string.core_action_restart);
            restart.setText(buttonText);
            restart.setContentDescription(I18n.get(R.string.core_action_target_cd_fmt, appName, buttonText));
        }
    }
}
