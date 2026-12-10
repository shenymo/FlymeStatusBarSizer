package com.example.flymestatusbarsizer.status;

import android.app.BroadcastOptions;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ResultReceiver;

import com.example.flymestatusbarsizer.BuildConfig;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

public final class ModuleStatusReader {
    static final String ACTION = BuildConfig.APPLICATION_ID + ".QUERY_HOOK_STATUS";
    static final String PERMISSION = BuildConfig.APPLICATION_ID + ".permission.QUERY_HOOK_STATUS";
    static final String REPLY = "reply";
    static final String VERSION = "version";
    private static final String LEGACY_VERSION = "legacy_version";
    static final String POINTS = "points";
    static final String PROCESS = "process";
    static final String OWNER = "owner";
    static final String PACKAGE = "package";
    static final String FRAMEWORK = "framework";
    static final String PID = "pid";
    static final String GROUPS = "groups";
    static final String PENDING = "pending";

    public record RunningProcess(String name, String packageName, int pid, int uid, boolean framework, IBinder token) {
        public boolean isAlive() {
            return token.isBinderAlive();
        }
    }

    public record HookGroup(String title, String page, List<String> signatures) {}

    public record Snapshot(int installed, List<HookGroup> installedHookGroups,
                           int pendingPoints, List<HookGroup> pendingHookGroups,
                           List<RunningProcess> runningProcesses, boolean pendingIncomplete) {}

    private record Report(RunningProcess process, Set<String> installed, Bundle groups,
                          ArrayList<String> pending) {}

    private ModuleStatusReader() {}

    public static void request(Context context, Set<String> scope, Consumer<Snapshot> callback) {
        Handler main = new Handler(Looper.getMainLooper());
        SharedPreferences history = context.getSharedPreferences("hook_status", Context.MODE_PRIVATE);
        if (scope == null || scope.isEmpty()) {
            main.post(() -> callback.accept(collect(history, Collections.emptyMap())));
            return;
        }

        Reports reports = new Reports(main);
        String storedVersion = history.getString(VERSION, null);
        String legacyVersion = history.getString(LEGACY_VERSION, null);
        if (storedVersion != null && !BuildConfig.BUILD_DATE.equals(storedVersion)) {
            legacyVersion = storedVersion;
        }
        Intent request = new Intent(ACTION)
                .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY | Intent.FLAG_RECEIVER_FOREGROUND)
                .putExtra(VERSION, BuildConfig.BUILD_DATE)
                .putExtra(REPLY, reports);
        Intent legacyRequest = (legacyVersion != null && !BuildConfig.BUILD_DATE.equals(legacyVersion))
                ? new Intent(ACTION)
                        .addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY | Intent.FLAG_RECEIVER_FOREGROUND)
                        .putExtra(VERSION, legacyVersion)
                        .putExtra(REPLY, reports)
                : null;
        Bundle options = Build.VERSION.SDK_INT >= 34
                ? BroadcastOptions.makeBasic().setDeferralPolicy(BroadcastOptions.DEFERRAL_POLICY_NONE).toBundle()
                : null;
        Set<String> targets = new HashSet<>(scope);
        if (targets.remove("system")) targets.add("android");
        for (String target : targets) {
            sendQueryBroadcast(context, request, target, options);
            if (legacyRequest != null) {
                sendQueryBroadcast(context, legacyRequest, target, options);
            }
        }
        main.postDelayed(() -> callback.accept(collect(history, reports.finish())), 1500);
    }

    private static void sendQueryBroadcast(Context context, Intent request, String target, Bundle options) {
        request.setPackage(target);
        if (options != null) {
            context.sendBroadcast(request, null, options);
        } else {
            context.sendBroadcast(request);
        }
    }

    private static Snapshot collect(SharedPreferences history, Map<IBinder, Report> reports) {
        boolean sameVersion = BuildConfig.BUILD_DATE.equals(history.getString(VERSION, null));
        Set<String> installed = new HashSet<>();
        Map<HookCategory, Set<String>> installedGroups = new EnumMap<>(HookCategory.class);
        Map<String, Set<String>> groupHistory = new HashMap<>();
        ArrayList<Report> alive = new ArrayList<>();
        ArrayList<RunningProcess> runningProcesses = new ArrayList<>();
        for (Report report : reports.values()) {
            boolean running = report.process.isAlive();
            for (String id : report.groups.keySet()) {
                String key = groupKey(report, id);
                List<String> points = report.groups.getStringArrayList(id);
                groupHistory.computeIfAbsent(key, k -> new HashSet<>(historyPoints(history, sameVersion, k)))
                        .addAll(points);
                if (running) addGroupedPoints(installedGroups, id, points);
            }
            if (!running) continue;
            alive.add(report);
            runningProcesses.add(report.process);
            installed.addAll(report.installed);
        }

        Set<String> ungrouped = new HashSet<>(installed);
        for (Set<String> points : installedGroups.values()) ungrouped.removeAll(points);
        if (!ungrouped.isEmpty()) {
            installedGroups.computeIfAbsent(HookCategory.OTHER, k -> new TreeSet<>()).addAll(ungrouped);
        }
        SharedPreferences.Editor editor = history.edit();
        if (!sameVersion) {
            String previousVersion = history.getString(VERSION, null);
            String existingLegacy = history.getString(LEGACY_VERSION, null);
            editor.clear().putString(VERSION, BuildConfig.BUILD_DATE);
            String keepLegacy = (previousVersion != null && !BuildConfig.BUILD_DATE.equals(previousVersion))
                    ? previousVersion : existingLegacy;
            if (keepLegacy != null && !BuildConfig.BUILD_DATE.equals(keepLegacy)) {
                editor.putString(LEGACY_VERSION, keepLegacy);
            }
        }
        groupHistory.forEach((key, points) -> {
            if (points.size() != historyPoints(history, sameVersion, key).size()) {
                editor.putStringSet(key, points);
            }
        });
        if (!reports.isEmpty()) editor.apply();

        Set<String> pendingPoints = new HashSet<>();
        Map<HookCategory, Set<String>> pendingGroups = new EnumMap<>(HookCategory.class);
        boolean pendingIncomplete = false;
        boolean pendingReported = false;
        for (Report report : alive) {
            if (report.pending == null) {
                pendingIncomplete = true;
                continue;
            }
            pendingReported = true;
            for (String id : report.pending) {
                String key = groupKey(report, id);
                Set<String> points = groupHistory.get(key);
                if (points == null) points = historyPoints(history, sameVersion, key);
                if (points.isEmpty()) pendingIncomplete = true;
                Set<String> missing = new HashSet<>(points);
                missing.removeAll(report.installed);
                pendingPoints.addAll(missing);
                addGroupedPoints(pendingGroups, id, missing);
            }
        }
        runningProcesses.sort(Comparator.comparing(RunningProcess::name).thenComparingInt(RunningProcess::pid));
        return new Snapshot(runningProcesses.isEmpty() ? -1 : installed.size(),
                buildGroups(installedGroups), pendingReported ? pendingPoints.size() : -1,
                buildGroups(pendingGroups), Collections.unmodifiableList(runningProcesses), pendingIncomplete);
    }

    private static void addGroupedPoints(Map<HookCategory, Set<String>> groups, String id,
            Collection<String> points) {
        if (points.isEmpty()) return;
        for (HookCategory category : HookCategory.forInstallGroup(id)) {
            groups.computeIfAbsent(category, key -> new TreeSet<>()).addAll(points);
        }
    }

    private static List<HookGroup> buildGroups(Map<HookCategory, Set<String>> groups) {
        List<HookGroup> result = new ArrayList<>();
        groups.forEach((category, points) -> result.add(new HookGroup(category.title(), category.page(),
                Collections.unmodifiableList(new ArrayList<>(points)))));
        return Collections.unmodifiableList(result);
    }

    private static Set<String> historyPoints(SharedPreferences history, boolean sameVersion, String key) {
        return sameVersion ? history.getStringSet(key, Collections.emptySet()) : Collections.emptySet();
    }

    private static String groupKey(Report report, String id) {
        return "group:" + report.process.name() + "/" + id;
    }

    private static final class Reports extends ResultReceiver {
        private final Handler main;
        private Map<IBinder, Report> replies = new HashMap<>();

        private Reports(Handler handler) {
            super(null);
            main = handler;
        }

        @Override protected void onReceiveResult(int resultCode, Bundle data) {
            int uid = Binder.getCallingUid();
            main.post(() -> recordReply(data, uid));
        }

        private void recordReply(Bundle data, int uid) {
            if (replies == null || data == null) return;
            IBinder process = data.getBinder(PROCESS);
            String owner = data.getString(OWNER);
            String packageName = data.getString(PACKAGE);
            ArrayList<String> points = data.getStringArrayList(POINTS);
            Bundle groups = data.getBundle(GROUPS);
            if (process != null && owner != null && packageName != null && points != null && groups != null) {
                RunningProcess running = new RunningProcess(owner, packageName, data.getInt(PID), uid,
                        data.getBoolean(FRAMEWORK) || "system_server".equals(owner), process);
                replies.put(process, new Report(running, new HashSet<>(points), groups,
                        data.getStringArrayList(PENDING)));
            }
        }

        private Map<IBinder, Report> finish() {
            Map<IBinder, Report> result = replies;
            replies = null;
            return result;
        }
    }
}
