package com.example.flymestatusbarsizer.feature.notification;

import android.app.Notification;
import android.os.Handler;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class NotificationRuleHooks {
    private static final String TAG = "NotificationRuleHooks";
    private static final String ENTRY = "com.android.systemui.statusbar.notification.collection.NotificationEntry";
    private static final String SERVER = "com.android.server.notification.";
    private static final Set<StatusBarNotification> withheld =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Map<Object, IconSource> sources =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static Object ruleState;
    private static Method setRuleState;
    private static Object shadeFilter;
    private static Method invalidateShade;
    private static List<NotificationRules.Rule> displayedRules = List.of();
    private static long iconRevision;
    private static volatile ServerNotifications serverNotifications;

    private record IconSource(NotificationRules.Identity identity, Notification notification) {}
    private record IconRules(List<NotificationRules.Rule> rules, long revision) {}

    private record ServerNotifications(Object manager, Field handler, Field lock, Field records,
                                       Field listeners, Method sbn, Method notifyPosted) {
        void refresh() throws ReflectiveOperationException {
            ((Handler) handler.get(manager)).post(this::restoreAllowedNotifications);
        }

        private void restoreAllowedNotifications() {
            List<NotificationRules.Rule> rules = activeRules();
            try {
                synchronized (lock.get(manager)) {
                    Map<?, ?> active = (Map<?, ?>) records.get(manager);
                    Object notificationListeners = listeners.get(manager);
                    List<StatusBarNotification> snapshot;
                    synchronized (withheld) {
                        snapshot = List.copyOf(withheld);
                    }
                    for (StatusBarNotification notification : snapshot) {
                        if (isBlocked(rules, notification)) continue;
                        withheld.remove(notification);
                        Object record = active.get(notification.getKey());
                        if (record != null && sbn.invoke(record) == notification) {
                            notifyPosted.invoke(notificationListeners, record, null);
                        }
                    }
                }
            } catch (ReflectiveOperationException error) {
                Log.w(TAG, "Failed to restore foreground notifications", error);
            }
        }
    }

    private NotificationRuleHooks() {}

    public static void installServer(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> manager = loader.loadClass(SERVER + "NotificationManagerService");
            Class<?> record = loader.loadClass(SERVER + "NotificationRecord");
            Class<?> attention = loader.loadClass(SERVER + "NotificationAttentionHelper");
            Method sbn = record.getDeclaredMethod("getSbn");
            Method serviceOrJob = Notification.class.getDeclaredMethod("isFgsOrUij");
            Method check = manager.getDeclaredMethod("checkDisqualifyingFeatures",
                    int.class, int.class, int.class, String.class, record, boolean.class, boolean.class);
            Method visible = manager.getDeclaredMethod("isVisibleToListener", StatusBarNotification.class,
                    int.class, loader.loadClass(SERVER + "ManagedServices$ManagedServiceInfo"));
            Method alert = attention.getDeclaredMethod("buzzBeepBlinkLocked", record,
                    loader.loadClass(SERVER + "NotificationAttentionHelper$Signals"));
            Field handler = manager.getDeclaredField("mHandler");
            Field lock = manager.getDeclaredField("mNotificationLock");
            Field records = manager.getDeclaredField("mNotificationsByKey");
            Field listeners = manager.getDeclaredField("mListeners");
            for (Field field : new Field[]{handler, lock, records, listeners}) field.setAccessible(true);
            Method notifyPosted = listeners.getType().getDeclaredMethod("notifyPostedLocked", record, record);
            notifyPosted.setAccessible(true);

            module.intercept(visible, chain -> serverNotifications != null
                    && withheld.contains(chain.getArg(0)) ? false : chain.proceed());
            module.intercept(alert, chain -> serverNotifications != null && !withheld.isEmpty()
                    && withheld.contains(sbn.invoke(chain.getArg(0))) ? 0 : chain.proceed());
            module.intercept(check, chain -> {
                List<NotificationRules.Rule> rules = activeRules();
                if (rules.isEmpty()) return chain.proceed();
                StatusBarNotification notification = (StatusBarNotification) sbn.invoke(chain.getArg(4));
                if (!isBlocked(rules, notification)) return chain.proceed();
                Object permitted = chain.proceed();
                if (!Boolean.TRUE.equals(permitted)) return permitted;
                if (!Boolean.TRUE.equals(serviceOrJob.invoke(notification.getNotification()))) return false;
                // Keep the record for ActivityManager, and suppress both delivery and alerts.
                if (serverNotifications == null) {
                    serverNotifications = new ServerNotifications(chain.getThisObject(), handler,
                            lock, records, listeners, sbn, notifyPosted);
                }
                withheld.add(notification);
                return permitted;
            });
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w(TAG, "Notification blocking unavailable", error);
        }
    }

    public static void refreshServer() {
        ServerNotifications server = serverNotifications;
        if (server == null || withheld.isEmpty()) return;
        try {
            server.refresh();
        } catch (ReflectiveOperationException error) {
            Log.w(TAG, "Failed to refresh foreground notifications", error);
        }
    }

    public static void installSystemUi(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            installShadeFilter(module, loader);
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w(TAG, "Notification shade filtering unavailable", error);
        }
        try {
            installIconFilter(module, loader);
        } catch (ReflectiveOperationException | RuntimeException error) {
            Log.w(TAG, "Notification icon filtering unavailable", error);
        }
    }

    private static void installShadeFilter(FlymeStatusBarSizer module, ClassLoader loader)
            throws ReflectiveOperationException {
        String coordinatorName = "com.flyme.notification.coordinator.NotiFilterCoordinator";
        Class<?> coordinator = loader.loadClass(coordinatorName);
        Class<?> filter = loader.loadClass(coordinatorName + "$1");
        Class<?> entry = loader.loadClass(ENTRY);
        Method getSbn = entry.getDeclaredMethod("getSbn");
        Method shouldFilter = filter.getDeclaredMethod("shouldFilterOut", entry, long.class);
        Field filterField = coordinator.getDeclaredField("mFilter");
        filterField.setAccessible(true);
        Method attach = coordinator.getDeclaredMethod("attach", loader.loadClass(
                "com.android.systemui.statusbar.notification.collection.NotifPipeline"));
        invalidateShade = filter.getMethod("invalidateList", String.class);
        shouldFilter.setAccessible(true);
        module.intercept(shouldFilter, chain -> {
            List<NotificationRules.Rule> rules = activeRules();
            if (!rules.isEmpty() && isBlocked(rules,
                    (StatusBarNotification) getSbn.invoke(chain.getArg(0)))) return true;
            return chain.proceed();
        });
        module.intercept(attach, chain -> {
            Object result = chain.proceed();
            shadeFilter = filterField.get(chain.getThisObject());
            return result;
        });
    }

    private static void installIconFilter(FlymeStatusBarSizer module, ClassLoader loader)
            throws ReflectiveOperationException {
        Class<?> entry = loader.loadClass(ENTRY);
        Method getSbn = entry.getDeclaredMethod("getSbn");
        Class<?> builder = loader.loadClass(
                "com.android.systemui.statusbar.notification.domain.interactor.ActiveNotificationsStoreBuilder");
        Method toModel = builder.getDeclaredMethod("toModel", entry);
        Class<?> interactor = loader.loadClass(
                "com.android.systemui.statusbar.notification.icon.domain.interactor.StatusBarNotificationIconsInteractor");
        Method getStatusBarNotifs = interactor.getDeclaredMethod("getStatusBarNotifs");
        Class<?> flow = loader.loadClass("kotlinx.coroutines.flow.Flow");
        Class<?> function1 = loader.loadClass("kotlin.jvm.functions.Function1");
        Class<?> function3 = loader.loadClass("kotlin.jvm.functions.Function3");
        Class<?> flowKt = loader.loadClass("kotlinx.coroutines.flow.FlowKt");
        Method combine = flowKt.getDeclaredMethod("combine", flow, flow, function3);
        Method distinctUntilChangedBy = flowKt.getDeclaredMethod("distinctUntilChangedBy", flow, function1);
        Method transformLatest = flowKt.getDeclaredMethod("transformLatest", flow, function3);
        Method emitAll = flowKt.getDeclaredMethod("emitAll",
                loader.loadClass("kotlinx.coroutines.flow.FlowCollector"), flow,
                loader.loadClass("kotlin.coroutines.Continuation"));
        displayedRules = activeRules();
        Object state = loader.loadClass("kotlinx.coroutines.flow.StateFlowKt")
                .getDeclaredMethod("MutableStateFlow", Object.class)
                .invoke(null, new IconRules(displayedRules, iconRevision));
        setRuleState = loader.loadClass("kotlinx.coroutines.flow.MutableStateFlow")
                .getDeclaredMethod("setValue", Object.class);
        ruleState = state;
        Object filter = Proxy.newProxyInstance(loader, new Class<?>[]{function3},
                (proxy, method, args) -> filterIcons((Set<?>) args[0], ((IconRules) args[1]).rules()));
        Object isEmpty = Proxy.newProxyInstance(loader, new Class<?>[]{function1},
                (proxy, method, args) -> ((IconRules) args[0]).rules().isEmpty());
        Object rulePresence = distinctUntilChangedBy.invoke(null, state, isEmpty);
        module.intercept(toModel, chain -> {
            Object model = chain.proceed();
            List<NotificationRules.Rule> rules = displayedRules;
            if (rules.isEmpty()) return model;
            StatusBarNotification sbn = (StatusBarNotification) getSbn.invoke(chain.getArg(0));
            IconSource source = new IconSource(NotificationRules.Identity.of(sbn), sbn.getNotification());
            IconSource previous = sources.put(model, source);
            // A rebuild can reuse already displayed models when rules become active.
            if (matchesIcon(rules, previous) != matchesIcon(rules, source)) {
                updateIconRules();
            }
            return model;
        });
        module.intercept(getStatusBarNotifs, chain -> {
            Object original = chain.proceed();
            Object selectFlow = Proxy.newProxyInstance(loader, new Class<?>[]{function3},
                    (proxy, method, args) -> {
                        try {
                            IconRules current = (IconRules) args[1];
                            Object selected = current.rules().isEmpty()
                                    ? original : combine.invoke(null, original, state, filter);
                            return emitAll.invoke(null, args[0], selected, args[2]);
                        } catch (InvocationTargetException error) {
                            throw error.getCause();
                        }
                    });
            return transformLatest.invoke(null, rulePresence, selectFlow);
        });
    }

    private static Set<?> filterIcons(Set<?> models, List<NotificationRules.Rule> rules) {
        if (rules.isEmpty()) return models;
        Set<Object> visible = new LinkedHashSet<>(models);
        visible.removeIf(model -> matchesIcon(rules, sources.get(model)));
        return visible;
    }

    private static boolean matchesIcon(List<NotificationRules.Rule> rules, IconSource source) {
        return source != null && NotificationRules.match(rules, source.identity(), source.notification()) != null;
    }

    private static void updateIconRules() throws ReflectiveOperationException {
        if (ruleState != null) {
            setRuleState.invoke(ruleState, new IconRules(displayedRules, ++iconRevision));
        }
    }

    public static void refreshSystemUi() {
        List<NotificationRules.Rule> rules = activeRules();
        if (displayedRules.equals(rules)) return;
        displayedRules = rules;
        if (rules.isEmpty()) sources.clear();
        try {
            updateIconRules();
            if (shadeFilter != null) invalidateShade.invoke(shadeFilter, "Notification rules changed");
        } catch (ReflectiveOperationException error) {
            Log.w(TAG, "Failed to refresh notification rules", error);
        }
    }

    private static List<NotificationRules.Rule> activeRules() {
        return ModuleConfig.load(null).notificationRules;
    }

    private static boolean isBlocked(List<NotificationRules.Rule> rules, StatusBarNotification sbn) {
        return sbn != null
                && NotificationRules.match(rules, NotificationRules.Identity.of(sbn), sbn.getNotification())
                    == NotificationRules.Action.BLOCK;
    }
}
