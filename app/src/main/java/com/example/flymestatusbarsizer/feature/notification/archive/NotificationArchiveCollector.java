package com.example.flymestatusbarsizer.feature.notification.archive;

import android.app.Notification;
import android.content.ContentResolver;
import android.content.Context;
import android.os.TransactionTooLargeException;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import io.github.libxposed.api.XposedInterface;

public final class NotificationArchiveCollector {
    private static final String TAG = "FSS-NotificationCollector";
    private static final String SERVICE = "com.android.server.notification.NotificationManagerService";
    private static final String POST = SERVICE + "$PostNotificationRunnable";
    private static final int MAX_PENDING = 32;
    private static final int MAX_TRANSFER_BYTES = 512 * 1024;
    private static final AtomicBoolean INSTALLED = new AtomicBoolean();
    private static final AtomicLong SEQUENCE = new AtomicLong();
    private static final AtomicLong DROPPED_EVENTS = new AtomicLong();
    private static final ArrayDeque<Bundle> pending = new ArrayDeque<>();
    private static Handler handler;
    private static HandlerThread thread;
    private static volatile IBinder eventChannel;

    private NotificationArchiveCollector() {}

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        if (!isArchiveEnabled(module)) {
            Log.i(TAG, "notification archive disabled, collector hooks not installed");
            return;
        }
        if (!INSTALLED.compareAndSet(false, true)) return;
        try {
            Class<?> service = Class.forName(SERVICE, false, loader);
            Class<?> post = Class.forName(POST, false, loader);
            thread = new HandlerThread("fss-notification-collector");
            thread.start();
            handler = new Handler(thread.getLooper());
            Method postMethod = null;
            for (Method method : post.getDeclaredMethods()) {
                if ("postNotification".equals(method.getName()) && method.getParameterTypes().length == 0) {
                    method.setAccessible(true);
                    postMethod = method;
                    break;
                }
            }
            if (postMethod == null) throw new NoSuchMethodException("PostNotificationRunnable.postNotification");
            module.intercept(postMethod, chain -> {
                Object result = chain.proceed();
                if (Boolean.TRUE.equals(result)) recordPosted(chain.getThisObject(), false);
                return result;
            });
            for (Method method : service.getDeclaredMethods()) {
                if (!"cancelNotificationLocked".equals(method.getName()) || method.getParameterTypes().length != 8) continue;
                method.setAccessible(true);
                module.intercept(method, chain -> {
                    Object[] args = chain.getArgs().toArray();
                    Object record = args.length > 0 ? args[0] : null;
                    Object result = chain.proceed();
                    if (record != null && args.length > 5 && Boolean.TRUE.equals(args[5])) {
                        int reason = args.length > 2 && args[2] instanceof Integer ? (Integer) args[2] : -1;
                        recordRemoved(chain.getThisObject(), record, reason);
                    }
                    return result;
                });
            }
            Log.i(TAG, "notification archive hooks installed");
        } catch (Throwable error) {
            INSTALLED.set(false);
            Log.e(TAG, "notification archive hooks unavailable", error);
        }
    }

    private static boolean isArchiveEnabled(FlymeStatusBarSizer module) {
        try {
            android.content.SharedPreferences prefs = module.getRemotePreferences(SettingsStore.PREFS);
            return prefs != null && prefs.getBoolean(NotificationArchive.PREF_ENABLED,
                    NotificationArchive.DEFAULT_ENABLED);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void recordPosted(Object runnable, boolean ignored) {
        Object service = ReflectUtils.getField(runnable, "this$0");
        String key = String.valueOf(ReflectUtils.getField(runnable, "key"));
        Object records = ReflectUtils.getField(service, "mNotificationsByKey");
        Object lock = ReflectUtils.getField(service, "mNotificationLock");
        Object record;
        if (lock == null) return;
        synchronized (lock) {
            record = records instanceof Map ? ((Map<?, ?>) records).get(key) : null;
        }
        if (record == null) return;
        if (Boolean.TRUE.equals(ReflectUtils.invokeNoArg(record, "isHidden"))) return;
        boolean update = ReflectUtils.getBooleanField(record, "isUpdate", false);
        dispatch(service, record, update ? NotificationArchive.EVENT_UPDATE : NotificationArchive.EVENT_POST, null);
    }

    private static void recordRemoved(Object service, Object record, int reason) {
        dispatch(service, record, NotificationArchive.EVENT_REMOVE, String.valueOf(reason));
    }

    private static volatile Object currentService;

    private static void dispatch(Object service, Object record, String type, String reason) {
        if (service != null) currentService = service;
        Object actualService = service != null ? service : currentService;
        Context context = (Context) ReflectUtils.invokeNoArg(actualService, "getContext");
        Object sbnObject = ReflectUtils.invokeNoArg(record, "getSbn");
        if (!(context instanceof Context) || !(sbnObject instanceof StatusBarNotification)) return;
        StatusBarNotification sbn = (StatusBarNotification) sbnObject;
        Notification notification = sbn.getNotification();
        String packageName = sbn.getPackageName();
        String originalPackage = NotificationSnapshotCodec.originalPackageName(notification);
        if (originalPackage != null) packageName = originalPackage;
        Bundle event = new Bundle();
        long now = System.currentTimeMillis();
        event.putLong("event_time", now);
        event.putLong("utc_time", now);
        event.putLong("sequence", SEQUENCE.incrementAndGet());
        event.putString(NotificationArchive.EXTRA_EVENT_TYPE, type);
        event.putString(NotificationArchive.EXTRA_REASON, reason);
        event.putString("package_name", packageName);
        event.putInt("user_id", sbn.getUserId());
        event.putString("notification_key", sbn.getKey());
        event.putInt("notification_id", sbn.getId());
        event.putString("notification_tag", sbn.getTag());
        event.putString("op_package", sbn.getOpPkg());
        event.putInt("uid", sbn.getUid());
        event.putInt("initial_pid", ReflectUtils.invokeNoArgInt(sbn, "getInitialPid", -1));
        event.putString("group_key", sbn.getGroupKey());
        event.putString("override_group_key", sbn.getOverrideGroupKey());
        event.putString("instance_id", String.valueOf(ReflectUtils.invokeNoArg(sbn, "getInstanceId")));
        event.putInt("payload_version", 1);
        event.putParcelable("notification", notification);
        enqueue(context, event);
    }

    private static void enqueue(Context context, Bundle event) {
        synchronized (pending) {
            if (pending.size() >= MAX_PENDING) {
                Log.w(TAG, "notification archive queue full, dropping event");
                DROPPED_EVENTS.incrementAndGet();
                return;
            }
            pending.addLast(new Bundle(event));
        }
        handler.post(() -> drain(context));
    }

    private static void drain(Context context) {
        for (;;) {
            Bundle event;
            synchronized (pending) { event = pending.pollFirst(); }
            if (event == null) {
                long dropped = DROPPED_EVENTS.getAndSet(0);
                if (dropped == 0) return;
                event = new Bundle();
                event.putString(NotificationArchive.EXTRA_EVENT_TYPE, NotificationArchive.EVENT_LOST);
                event.putString(NotificationArchive.EXTRA_REASON, "system_server_queue_full");
                event.putLong("dropped_count", dropped);
                event.putLong("event_time", System.currentTimeMillis());
                event.putLong("utc_time", System.currentTimeMillis());
                event.putInt("payload_version", 1);
                event.putString(NotificationArchive.EXTRA_PAYLOAD,
                        "{\"version\":1,\"droppedCount\":" + dropped + "}");
            }
            try {
                NotificationSnapshotCodec.compactEvent(event);
                if (!fitsTransferLimit(event)) {
                    event = lossEvent(event, "transfer_limit", 1);
                }
                sendAsync(context, event);
            } catch (Throwable error) {
                if (NotificationArchive.EVENT_LOST.equals(event.getString(NotificationArchive.EXTRA_EVENT_TYPE))) {
                    DROPPED_EVENTS.addAndGet(event.getLong("dropped_count", 1));
                    handler.postDelayed(() -> drain(context), 1000L);
                    return;
                }
                int attempts = event.getInt("delivery_attempts", 0) + 1;
                if (error instanceof TransactionTooLargeException || attempts >= 3) {
                    Log.e(TAG, "notification archive event lost after delivery failure", error);
                    Bundle loss = new Bundle();
                    loss.putString(NotificationArchive.EXTRA_EVENT_TYPE, NotificationArchive.EVENT_LOST);
                    loss.putString(NotificationArchive.EXTRA_REASON,
                            error instanceof TransactionTooLargeException ? "transaction_too_large" : "module_unavailable");
                    loss.putString("package_name", event.getString("package_name"));
                    loss.putInt("user_id", event.getInt("user_id", -1));
                    loss.putString("notification_key", event.getString("notification_key"));
                    loss.putLong("event_time", System.currentTimeMillis());
                    loss.putLong("utc_time", System.currentTimeMillis());
                    loss.putInt("payload_version", 1);
                    loss.putString(NotificationArchive.EXTRA_PAYLOAD, "{\"version\":1,\"lost\":true}");
                    try {
                        sendAsync(context, loss);
                    } catch (Throwable lossError) {
                        Log.e(TAG, "notification archive loss marker could not be stored", lossError);
                    }
                    continue;
                }
                event.putInt("delivery_attempts", attempts);
                synchronized (pending) {
                    if (pending.size() < MAX_PENDING) pending.addFirst(event);
                }
                handler.postDelayed(() -> drain(context), 1000L);
                return;
            }
        }
    }

    private static boolean fitsTransferLimit(Bundle event) {
        Parcel parcel = Parcel.obtain();
        try {
            parcel.writeBundle(event);
            return parcel.dataSize() <= MAX_TRANSFER_BYTES;
        } catch (Throwable ignored) {
            return false;
        } finally {
            parcel.recycle();
        }
    }

    private static void sendAsync(Context context, Bundle event) throws RemoteException {
        ContentResolver resolver = context.getContentResolver();
        IBinder channel = eventChannel;
        if (channel == null || !channel.isBinderAlive()) {
            Bundle channelResult = resolver.call(NotificationArchive.URI,
                    NotificationArchive.METHOD_CHANNEL, null, null);
            channel = channelResult == null ? null : channelResult.getBinder("binder");
            eventChannel = channel;
        }
        if (channel == null) throw new RemoteException("archive channel unavailable");
        Parcel data = Parcel.obtain();
        try {
            data.writeInterfaceToken(NotificationArchive.BINDER_DESCRIPTOR);
            data.writeBundle(event);
            if (!channel.transact(NotificationArchive.TRANSACTION_EVENT, data, null,
                    IBinder.FLAG_ONEWAY)) {
                eventChannel = null;
                throw new RemoteException("archive event transaction rejected");
            }
        } finally {
            data.recycle();
        }
    }

    private static Bundle lossEvent(Bundle source, String reason, long droppedCount) {
        long now = System.currentTimeMillis();
        Bundle loss = new Bundle();
        loss.putString(NotificationArchive.EXTRA_EVENT_TYPE, NotificationArchive.EVENT_LOST);
        loss.putString(NotificationArchive.EXTRA_REASON, reason);
        loss.putString("package_name", source.getString("package_name"));
        loss.putInt("user_id", source.getInt("user_id", -1));
        loss.putString("notification_key", source.getString("notification_key"));
        loss.putLong("event_time", now);
        loss.putLong("utc_time", now);
        loss.putLong("dropped_count", droppedCount);
        loss.putInt("payload_version", 1);
        loss.putString(NotificationArchive.EXTRA_PAYLOAD,
                "{\"version\":1,\"droppedCount\":" + droppedCount + "}");
        return loss;
    }
}
