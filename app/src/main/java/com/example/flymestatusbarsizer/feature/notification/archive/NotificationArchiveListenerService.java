package com.example.flymestatusbarsizer.feature.notification.archive;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.os.Bundle;

import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class NotificationArchiveListenerService extends NotificationListenerService {
    private final Set<String> activeKeys = new HashSet<>();
    private final Map<String, String> visibleContentByKey = new HashMap<>();

    @Override public void onListenerConnected() {
        activeKeys.clear();
        visibleContentByKey.clear();
        if (!NotificationArchive.isEnabled(this)) return;
        StatusBarNotification[] active = getActiveNotifications();
        if (active == null) return;
        for (StatusBarNotification item : active) {
            if (item == null) continue;
            String key = item.getKey();
            activeKeys.add(key);
            String packageName = packageName(item);
            if (!NotificationArchive.acceptPackage(this, packageName)) continue;
            Notification notification = item.getNotification();
            if (notification != null) {
                visibleContentByKey.put(key,
                        NotificationSnapshotCodec.visibleContentKey(notification));
            }
        }
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (!NotificationArchive.isEnabled(this)) {
            activeKeys.clear();
            visibleContentByKey.clear();
            return;
        }
        if (sbn == null) return;
        String key = sbn.getKey();
        String eventType = activeKeys.add(key)
                ? NotificationArchive.EVENT_POST : NotificationArchive.EVENT_UPDATE;
        String packageName = packageName(sbn);
        if (!NotificationArchive.acceptPackage(this, packageName)) {
            visibleContentByKey.remove(key);
            return;
        }
        record(sbn, packageName, eventType, null);
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn,
            NotificationListenerService.RankingMap rankingMap, int reason) {
        if (sbn != null) {
            activeKeys.remove(sbn.getKey());
            visibleContentByKey.remove(sbn.getKey());
        }
        if (!NotificationArchive.isEnabled(this)) return;
        if (sbn == null) return;
        String packageName = packageName(sbn);
        if (!NotificationArchive.acceptPackage(this, packageName)) return;
        record(sbn, packageName, NotificationArchive.EVENT_REMOVE, String.valueOf(reason));
    }

    @Override public void onListenerDisconnected() {
        activeKeys.clear();
        visibleContentByKey.clear();
        super.onListenerDisconnected();
    }

    @Override public void onDestroy() {
        activeKeys.clear();
        visibleContentByKey.clear();
        super.onDestroy();
    }

    private void record(StatusBarNotification sbn, String packageName,
            String eventType, String reason) {
        if (sbn == null) return;
        if (!NotificationArchive.isEventTypeEnabled(this, eventType)) return;
        Notification notification = sbn.getNotification();
        if (notification == null) return;
        String key = sbn.getKey();
        if (NotificationArchive.EVENT_UPDATE.equals(eventType)) {
            String visibleContent = NotificationSnapshotCodec.visibleContentKey(notification);
            String previous = visibleContentByKey.put(key, visibleContent);
            if (visibleContent.equals(previous)) return;
        } else if (NotificationArchive.EVENT_POST.equals(eventType)) {
            visibleContentByKey.put(key,
                    NotificationSnapshotCodec.visibleContentKey(notification));
        }
        Bundle event = new Bundle();
        long now = System.currentTimeMillis();
        event.putLong("event_time", now);
        event.putLong("utc_time", now);
        event.putString(NotificationArchive.EXTRA_EVENT_TYPE, eventType);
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
        event.putString("instance_id",
                String.valueOf(ReflectUtils.invokeNoArg(sbn, "getInstanceId")));
        event.putInt("payload_version", 1);
        event.putParcelable("notification", notification);
        NotificationArchive.offer(getApplicationContext(), event);
    }

    private String packageName(StatusBarNotification sbn) {
        String key = sbn.getKey();
        int userSeparator = key == null ? -1 : key.indexOf('|');
        int packageSeparator = userSeparator < 0 ? -1 : key.indexOf('|', userSeparator + 1);
        if (packageSeparator > userSeparator + 1) {
            return key.substring(userSeparator + 1, packageSeparator);
        }
        return sbn.getPackageName();
    }
}
