package com.example.flymestatusbarsizer.feature.notification.archive;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.os.Bundle;

import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.util.HashSet;
import java.util.Set;

public final class NotificationArchiveListenerService extends NotificationListenerService {
    private final Set<String> activeKeys = new HashSet<>();

    @Override public void onListenerConnected() {
        activeKeys.clear();
        if (!NotificationArchive.isEnabled(this)) return;
        StatusBarNotification[] active = getActiveNotifications();
        if (active == null) return;
        for (StatusBarNotification item : active) {
            if (item != null) activeKeys.add(item.getKey());
        }
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (!NotificationArchive.isEnabled(this)) {
            activeKeys.clear();
            return;
        }
        if (sbn == null) return;
        record(sbn, activeKeys.add(sbn.getKey())
                ? NotificationArchive.EVENT_POST : NotificationArchive.EVENT_UPDATE, null);
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn,
            NotificationListenerService.RankingMap rankingMap, int reason) {
        if (sbn != null) activeKeys.remove(sbn.getKey());
        if (!NotificationArchive.isEnabled(this)) return;
        record(sbn, NotificationArchive.EVENT_REMOVE, String.valueOf(reason));
    }

    @Override public void onListenerDisconnected() {
        activeKeys.clear();
        super.onListenerDisconnected();
    }

    @Override public void onDestroy() {
        activeKeys.clear();
        super.onDestroy();
    }

    private void record(StatusBarNotification sbn, String eventType, String reason) {
        if (sbn == null) return;
        Notification notification = sbn.getNotification();
        if (notification == null) return;
        Bundle event = new Bundle();
        long now = System.currentTimeMillis();
        String packageName = sbn.getPackageName();
        String originalPackage = NotificationSnapshotCodec.originalPackageName(notification);
        if (originalPackage != null) packageName = originalPackage;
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
}
