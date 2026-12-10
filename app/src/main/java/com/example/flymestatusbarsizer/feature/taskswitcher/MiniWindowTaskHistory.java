package com.example.flymestatusbarsizer.feature.taskswitcher;

import android.content.Context;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.os.Bundle;
import android.os.UserHandle;
import android.util.Log;

import com.example.flymestatusbarsizer.feature.tasks.OneStepRecentTasks;
import com.example.flymestatusbarsizer.feature.tasks.RecentTaskCard;
import com.example.flymestatusbarsizer.feature.windowmode.FlymeMiniWindowLauncher;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

final class MiniWindowTaskHistory {
    private static final String TAG = "FlymeRecentTaskSwitcher";
    private static final int MINI_WINDOW_MODE = 11;
    private static final int PIN_WINDOW_MODE = 12;
    private static final int FREEFORM_WINDOW_MODE = 1035;
    private static final int[] WINDOW_MODES = {MINI_WINDOW_MODE, PIN_WINDOW_MODE, FREEFORM_WINDOW_MODE};
    private static final int HISTORY_LIMIT = 16;

    private final Context context;
    private final Executor worker;
    private final LauncherApps launcherApps;
    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>();
    private Object windowManager;
    private Object listener;
    private Method unregister;
    private Method getFilteredTasks;
    private volatile int historyGeneration;

    MiniWindowTaskHistory(Context context, Executor worker) {
        this.context = context;
        this.worker = worker;
        launcherApps = context.getSystemService(LauncherApps.class);
    }

    void start() {
        if (listener != null) return;
        try {
            Class<?> type = Class.forName("flyme.view.WindowManagerExt");
            Class<?> listenerType = Class.forName("flyme.view.WindowManagerExt$WindowModeListener");
            windowManager = type.getMethod("getInstance", Context.class).invoke(null, context);
            Method register = type.getMethod("registerWindowModeListener", int.class, int.class, listenerType);
            unregister = type.getMethod("unregisterWindowModeListener", int.class, int.class, listenerType);
            getFilteredTasks = type.getMethod("getFilteredTasks", int.class, boolean.class, boolean.class, int.class);
            listener = Proxy.newProxyInstance(context.getClassLoader(), new Class<?>[]{listenerType},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "equals": return proxy == args[0];
                            case "hashCode": return System.identityHashCode(proxy);
                            case "toString": return TAG;
                            case "onTopActivityChanged":
                                enqueue(proxy, (int) args[2], (String) args[3], (int) args[5]);
                                break;
                            case "onStackWindowModeChanged":
                                if ((boolean) args[0] && args[1] instanceof Bundle) {
                                    Bundle data = (Bundle) args[1];
                                    enqueue(proxy, data.getInt("taskId", -1), data.getString("packageName"),
                                            data.getInt("uid", -1));
                                }
                                break;
                        }
                        return null;
                    });
            for (int mode : WINDOW_MODES) register.invoke(windowManager, 0, mode, listener);
        } catch (ReflectiveOperationException | RuntimeException error) {
            stop();
            Log.w(TAG, "Cannot observe Flyme mini windows", error);
            return;
        }
        List<?> running = runningTasks();
        for (int i = running.size() - 1; i >= 0; i--) {
            Object info = running.get(i);
            Object config = ReflectUtils.getField(info, "configuration");
            Object window = ReflectUtils.getField(config, "windowConfiguration");
            int mode = ReflectUtils.invokeNoArgInt(window, "getWindowingMode", -1);
            if (mode != MINI_WINDOW_MODE && mode != PIN_WINDOW_MODE && mode != FREEFORM_WINDOW_MODE) continue;
            RecentTaskCard card = OneStepRecentTasks.runningCandidate(info);
            if (card != null) record(card.taskId, card.lockPackageName, card.userId);
        }
    }

    void stop() {
        Object registered = listener;
        listener = null;
        if (registered == null) return;
        for (int mode : WINDOW_MODES) {
            try {
                unregister.invoke(windowManager, 0, mode, registered);
            } catch (ReflectiveOperationException error) {
                Log.w(TAG, "Cannot unregister Flyme mini window listener", error);
            }
        }
    }

    private void enqueue(Object source, int taskId, String packageName, int uid) {
        if (taskId <= 0 || uid < 0 || packageName == null || packageName.isEmpty()
                || "com.android.systemui".equals(packageName)) return;
        int userId = uid / 100000;
        int generation = historyGeneration;
        worker.execute(() -> {
            if (listener == source && historyGeneration == generation) record(taskId, packageName, userId);
        });
    }

    private void record(int taskId, String packageName, int userId) {
        String key = packageName + ":" + userId;
        Entry entry = entries.remove(key);
        if (entry == null || entry.taskId != taskId) entry = new Entry(taskId, packageName, userId);
        entries.put(key, entry);
        if (entries.size() > HISTORY_LIMIT) entries.remove(entries.keySet().iterator().next());
    }

    void appendTo(List<RecentTaskCard> cards, int currentUserId) {
        Set<String> visibleApps = new HashSet<>();
        Set<Integer> visibleTasks = new HashSet<>();
        for (RecentTaskCard card : cards) {
            visibleApps.add(FlymeRecentLockState.key(card));
            visibleTasks.add(card.taskId);
        }
        List<Entry> missing = new ArrayList<>();
        for (Entry entry : entries.values()) {
            if (entry.isForUser(currentUserId) && !visibleApps.contains(entry.key())
                    && !visibleTasks.contains(entry.taskId)) missing.add(entry);
        }
        if (missing.isEmpty()) return;

        List<?> running = runningTasks();
        for (int i = missing.size() - 1; i >= 0; i--) {
            Entry entry = missing.get(i);
            if (visibleApps.contains(entry.key()) || visibleTasks.contains(entry.taskId)) continue;
            RecentTaskCard card = findRunningTask(entry, running);
            if (card == null) card = launcherCard(entry);
            if (card != null) {
                cards.add(card);
                visibleApps.add(FlymeRecentLockState.key(card));
                visibleTasks.add(entry.taskId);
            }
        }
    }

    private List<?> runningTasks() {
        if (getFilteredTasks == null) return Collections.emptyList();
        try {
            Object result = getFilteredTasks.invoke(windowManager, 64, false, false, 0);
            if (result instanceof List) return (List<?>) result;
        } catch (ReflectiveOperationException error) {
            Log.w(TAG, "Cannot read Flyme running tasks", error);
        }
        return Collections.emptyList();
    }

    private static RecentTaskCard findRunningTask(Entry entry, List<?> running) {
        for (Object info : running) {
            if (ReflectUtils.getIntField(info, "taskId", -1) != entry.taskId) continue;
            RecentTaskCard card = OneStepRecentTasks.runningCandidate(info);
            if (card != null && card.userId == entry.userId && (entry.packageName.equals(card.lockPackageName)
                    || entry.packageName.equals(card.component.getPackageName()))) return card;
        }
        return null;
    }

    private RecentTaskCard launcherCard(Entry entry) {
        if (launcherApps == null) return null;
        UserHandle user = userHandle(entry.userId);
        try {
            if (entry.card != null && launcherApps.isActivityEnabled(entry.card.component, user)) return entry.card;
            List<LauncherActivityInfo> activities = launcherApps.getActivityList(entry.packageName, user);
            if (activities.isEmpty()) return null;
            // The removed task's ID has a separate stable range in the switcher.
            entry.card = new RecentTaskCard(~entry.taskId, entry.userId, entry, entry.packageName,
                    activities.get(0).getComponentName());
            return entry.card;
        } catch (SecurityException | IllegalStateException error) {
            return null;
        }
    }

    void reopen(RecentTaskCard card, boolean miniWindow) throws ReflectiveOperationException {
        UserHandle user = userHandle(card.userId);
        if (miniWindow) {
            FlymeMiniWindowLauncher.startLauncherActivityInMiniWindow(
                    context, launcherApps, card.component, user, card.lockPackageName);
        } else {
            launcherApps.startMainActivity(card.component, user, null, null);
        }
    }

    void forget(RecentTaskCard card) {
        historyGeneration++;
        int taskId = card.taskId < 0 ? ~card.taskId : card.taskId;
        entries.values().removeIf(entry -> entry.userId == card.userId
                && (entry.taskId == taskId || entry.packageName.equals(card.lockPackageName)));
    }

    void clearUnlocked(int currentUserId, Set<String> lockedApps) {
        historyGeneration++;
        entries.values().removeIf(entry -> entry.isForUser(currentUserId) && !lockedApps.contains(entry.key()));
    }

    private static UserHandle userHandle(int userId) {
        return UserHandle.getUserHandleForUid(userId * 100000);
    }

    private static final class Entry {
        final int taskId;
        final String packageName;
        final int userId;
        RecentTaskCard card;

        Entry(int taskId, String packageName, int userId) {
            this.taskId = taskId;
            this.packageName = packageName;
            this.userId = userId;
        }

        String key() { return packageName + ":" + userId; }

        boolean isForUser(int currentUserId) {
            return userId == currentUserId || (currentUserId == 0 && userId == OneStepRecentTasks.CLONE_USER_ID);
        }
    }
}
