package com.example.flymestatusbarsizer.status;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.ResultReceiver;
import android.util.Log;

import com.example.flymestatusbarsizer.BuildConfig;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

public final class HookStatusReporter {
    private static final String TAG = "FlymeHookStatus";
    private static final Set<String> INSTALLED = ConcurrentHashMap.newKeySet();
    private static final Binder PROCESS_TOKEN = new Binder();
    private static final AtomicBoolean REGISTERING = new AtomicBoolean();
    private static final Map<String, InstallGroup> GROUPS = new ConcurrentHashMap<>();
    private static final ThreadLocal<InstallGroup> INSTALLING = new ThreadLocal<>();
    private static volatile String processName;
    private static volatile boolean systemServer;
    private static volatile boolean moduleEnabledAtStartup;

    private record InstallGroup(boolean enabledAtStartup, Predicate<ModuleConfig> enabled,
                                Set<String> installed) {}

    @FunctionalInterface
    public interface Installer<E extends Throwable> {
        void run() throws E;
    }

    private HookStatusReporter() {}

    public static void observeProcess(String name, boolean inSystemServer, ModuleConfig startup) {
        processName = name;
        systemServer = inSystemServer;
        moduleEnabledAtStartup = startup.enabled;
        scheduleRegistration();
    }

    public static <E extends Throwable> void installIf(String id, ModuleConfig startup,
            Predicate<ModuleConfig> enabled, Installer<E> installer) throws E {
        boolean enabledAtStartup = enabled.test(startup);
        InstallGroup group = conditionalGroup(id, enabledAtStartup, enabled);
        if (enabledAtStartup) recordInstall(group, installer);
    }

    public static void registerPendingGroup(String id, ModuleConfig startup, Predicate<ModuleConfig> enabled) {
        conditionalGroup(id, enabled.test(startup), enabled);
    }

    private static InstallGroup conditionalGroup(String id, boolean enabledAtStartup, Predicate<ModuleConfig> enabled) {
        return GROUPS.computeIfAbsent(id, key ->
                new InstallGroup(enabledAtStartup, enabled, ConcurrentHashMap.newKeySet()));
    }

    public static <E extends Throwable> void installTracked(String id, Installer<E> installer) throws E {
        InstallGroup group = GROUPS.computeIfAbsent(id, key ->
                new InstallGroup(true, config -> true, ConcurrentHashMap.newKeySet()));
        recordInstall(group, installer);
    }

    private static <E extends Throwable> void recordInstall(InstallGroup group, Installer<E> installer) throws E {
        InstallGroup previous = INSTALLING.get();
        INSTALLING.set(group);
        try {
            installer.run();
        } finally {
            if (previous == null) INSTALLING.remove();
            else INSTALLING.set(previous);
        }
    }

    public static void installed(Executable target) {
        try {
            String point = target.toString();
            INSTALLED.add(point);
            InstallGroup group = INSTALLING.get();
            if (group != null) group.installed.add(point);
            scheduleRegistration();
        } catch (RuntimeException | LinkageError error) {
            Log.w(TAG, "Cannot record hook status", error);
        }
    }

    private static void scheduleRegistration() {
        if (REGISTERING.get()) return;
        Looper main = Looper.getMainLooper();
        if (main != null && REGISTERING.compareAndSet(false, true)) {
            Handler handler = new Handler(main);
            handler.post(() -> register(handler, systemServer, 10));
        }
    }

    private static void register(Handler handler, boolean systemServer, int retries) {
        try {
            Context context = resolveContext(systemServer);
            if (context == null) {
                if (retries > 0) {
                    handler.postDelayed(() -> register(handler, systemServer, retries - 1), 500);
                } else {
                    REGISTERING.set(false);
                }
                return;
            }
            IntentFilter filter = new IntentFilter(ModuleStatusReader.ACTION);
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override public void onReceive(Context context, Intent intent) {
                    if (!BuildConfig.BUILD_DATE.equals(intent.getStringExtra(ModuleStatusReader.VERSION))) {
                        return;
                    }
                    ResultReceiver reply = intent.getParcelableExtra(ModuleStatusReader.REPLY);
                    if (reply == null) return;
                    reply.send(0, snapshot(context.getPackageName()));
                }
            };
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, ModuleStatusReader.PERMISSION, handler,
                        Context.RECEIVER_EXPORTED);
            } else {
                context.registerReceiver(receiver, filter, ModuleStatusReader.PERMISSION, handler);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            Log.w(TAG, "Cannot register hook status reporter", error);
        }
    }

    private static Bundle snapshot(String packageName) {
        Bundle snapshot = new Bundle();
        snapshot.putBinder(ModuleStatusReader.PROCESS, PROCESS_TOKEN);
        snapshot.putString(ModuleStatusReader.OWNER, processName);
        snapshot.putString(ModuleStatusReader.PACKAGE, packageName);
        snapshot.putBoolean(ModuleStatusReader.FRAMEWORK, systemServer);
        snapshot.putInt(ModuleStatusReader.PID, Process.myPid());

        ModuleConfig desired = ModuleConfig.readDesiredHookSettings();
        ArrayList<String> pending = new ArrayList<>();
        Bundle groups = new Bundle();
        for (Map.Entry<String, InstallGroup> entry : GROUPS.entrySet()) {
            InstallGroup group = entry.getValue();
            if (!group.installed.isEmpty()) {
                groups.putStringArrayList(entry.getKey(), new ArrayList<>(group.installed));
            }
            if (desired != null && desired.enabled && !group.enabledAtStartup && group.enabled.test(desired)) {
                pending.add(entry.getKey());
            }
        }
        if (desired != null && desired.enabled && !moduleEnabledAtStartup) pending.add("module");
        snapshot.putBundle(ModuleStatusReader.GROUPS, groups);
        snapshot.putStringArrayList(ModuleStatusReader.POINTS, new ArrayList<>(INSTALLED));
        if (desired != null) snapshot.putStringArrayList(ModuleStatusReader.PENDING, pending);
        return snapshot;
    }

    private static Context resolveContext(boolean systemServer) throws ReflectiveOperationException {
        Class<?> thread = Class.forName("android.app.ActivityThread");
        Method current = thread.getDeclaredMethod(systemServer ? "currentActivityThread" : "currentApplication");
        current.setAccessible(true);
        Object owner = current.invoke(null);
        return (Context) (systemServer ? ReflectUtils.invokeNoArg(owner, "getSystemContext") : owner);
    }
}
