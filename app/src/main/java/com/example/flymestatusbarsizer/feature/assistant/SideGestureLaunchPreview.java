package com.example.flymestatusbarsizer.feature.assistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;

import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.config.SideGestureTargetStore;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

final class SideGestureLaunchPreview {
    record Entry(boolean ready, String label, int actionType, Drawable icon) {}

    private record Request(Set<Integer> actions, boolean icons, String targets, String app,
            String activity, String intentUri, String schemeUrl) {
        boolean matches(ModuleConfig config) {
            return (!config.assistantGestureIconPreviewEnabled || icons)
                    && targets.equals(config.sideGestureTargetsJson)
                    && app.equals(config.sideGestureTargetApp)
                    && activity.equals(config.sideGestureTargetActivity)
                    && intentUri.equals(config.sideGestureTargetIntentUri)
                    && schemeUrl.equals(config.sideGestureTargetSchemeUrl);
        }
    }

    private record Snapshot(Request request, SparseArray<Entry> entries) {}

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Executor worker = new ThreadPoolExecutor(0, 1, 30, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>());
    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            invalidate();
        }
    };
    private Context receiverContext;
    private ModuleConfig config;
    private Request request;
    private volatile Snapshot snapshot;
    private boolean loading;
    private int generation;

    static boolean isLaunchAction(int actionId) {
        return SideGestureTargetStore.isTargetType(actionId)
                || SideGestureTargetStore.isDynamicAction(actionId);
    }

    Entry get(ModuleConfig gestureConfig, int actionId) {
        Snapshot current = snapshot;
        return current != null && current.request().matches(gestureConfig)
                ? current.entries().get(actionId) : null;
    }

    void refresh(Context context, ModuleConfig config) {
        Set<Integer> actions = new HashSet<>();
        if (config.enabled && config.assistantGestureEnabled
                && (config.assistantGesturePreviewEnabled || config.assistantGestureIconPreviewEnabled)) {
            boolean fan = config.sideGestureMode == SettingsStore.SIDE_GESTURE_MODE_FAN;
            int[][] configured = fan ? config.sideGestureFanActions : config.sideGestureActions;
            int tiers = fan || config.assistantGestureFarEnabled ? configured.length
                    : config.assistantGestureDistanceSplitEnabled ? 2 : 1;
            for (int tier = 0; tier < tiers; tier++) {
                for (int actionId : configured[tier]) {
                    if (isLaunchAction(actionId)) actions.add(actionId);
                }
            }
        }
        if (actions.isEmpty()) {
            if (request != null) {
                request = null;
                this.config = null;
                receiverContext.unregisterReceiver(packages);
                receiverContext = null;
                invalidate();
            }
            return;
        }
        Request next = new Request(actions, config.assistantGestureIconPreviewEnabled,
                config.sideGestureTargetsJson, config.sideGestureTargetApp,
                config.sideGestureTargetActivity, config.sideGestureTargetIntentUri,
                config.sideGestureTargetSchemeUrl);
        this.config = config;
        if (next.equals(request)) return;
        if (receiverContext == null) {
            IntentFilter filter = new IntentFilter();
            filter.addAction(Intent.ACTION_PACKAGE_ADDED);
            filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
            filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
            filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
            filter.addDataScheme("package");
            context.registerReceiver(packages, filter, null, main, Context.RECEIVER_EXPORTED);
            receiverContext = context;
        }
        request = next;
        invalidate();
    }

    private void invalidate() {
        snapshot = null;
        generation++;
        load();
    }

    private void load() {
        if (loading || request == null) return;
        int version = generation;
        Context context = receiverContext;
        ModuleConfig current = config;
        Request targets = request;
        loading = true;
        worker.execute(() -> {
            SparseArray<SideGestureTargetStore.Target> byId = new SparseArray<>();
            for (SideGestureTargetStore.Target target : SideGestureTargetStore.parse(targets.targets())) {
                if (byId.get(target.id) == null) byId.put(target.id, target);
            }
            SparseArray<Entry> result = new SparseArray<>();
            for (int actionId : targets.actions()) {
                SideGestureTargetStore.Target target = byId.get(actionId);
                int type = target == null ? actionId : target.type;
                try {
                    boolean ready = SideGestureLaunchAction.isReady(context, actionId, current, target);
                    String label = SideGestureActions.label(actionId, target);
                    Drawable icon = ready && targets.icons()
                            ? AssistantGestureActionOverlay.loadTargetIcon(context, type, current, target)
                            : null;
                    result.put(actionId, new Entry(ready, label, type, icon));
                } catch (RuntimeException error) {
                    AssistantHooks.warn("Cannot prepare side gesture preview", error);
                }
            }
            main.post(() -> {
                loading = false;
                if (version == generation) snapshot = new Snapshot(targets, result);
                else load();
            });
        });
    }
}
