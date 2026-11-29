package com.example.flymestatusbarsizer.feature.notification.archive;

import android.app.Notification;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.Bundle;
import android.os.RemoteException;

import com.example.flymestatusbarsizer.config.SettingsStore;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class NotificationArchiveProvider extends ContentProvider {
    private final IBinder eventBinder = new Binder() {
        @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                throws RemoteException {
            if (code != NotificationArchive.TRANSACTION_EVENT) {
                return super.onTransact(code, data, reply, flags);
            }
            if (Binder.getCallingUid() != Process.SYSTEM_UID) {
                throw new SecurityException("system_server only");
            }
            data.enforceInterface(NotificationArchive.BINDER_DESCRIPTOR);
            Bundle event = data.readBundle(NotificationArchiveProvider.class.getClassLoader());
            if (event != null && accept(getContext(), event)) {
                NotificationArchive.offer(getContext(), event);
            }
            return true;
        }
    };

    @Override public boolean onCreate() {
        if (isEnabled(getContext())) NotificationArchive.initialize(getContext());
        return true;
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (NotificationArchive.METHOD_CHANNEL.equals(method)) {
            Bundle result = new Bundle();
            result.putBinder("binder", eventBinder);
            return result;
        }
        if (NotificationArchive.METHOD_EVENT.equals(method) && extras != null) {
            if (Binder.getCallingUid() != Process.SYSTEM_UID) throw new SecurityException("system_server only");
            if (!accept(getContext(), extras)) return Bundle.EMPTY;
            NotificationArchive.offer(getContext(), extras);
            return Bundle.EMPTY;
        }
        return super.call(method, arg, extras);
    }

    private static boolean accept(android.content.Context context, Bundle event) {
        if (!isEnabled(context)) return false;
        if (NotificationArchive.EVENT_LOST.equals(
                event.getString(NotificationArchive.EXTRA_EVENT_TYPE))) return true;
        Notification notification = event.getParcelable("notification");
        String originalPackage = NotificationSnapshotCodec.originalPackageName(notification);
        if (originalPackage != null) event.putString("package_name", originalPackage);
        NotificationSnapshotCodec.compactEvent(event);
        android.content.SharedPreferences prefs = SettingsStore.prefs(context);
        String packageName = event.getString("package_name", "");
        boolean enabled = prefs.getBoolean(NotificationArchive.PREF_APP_FILTER_ENABLED, false);
        if (!enabled) {
            if (prefs.contains(NotificationArchive.PREF_APP_FILTER_ENABLED)) return true;
            Set<String> whitelist = csv(prefs.getString(NotificationArchive.PREF_WHITELIST, ""));
            Set<String> blacklist = csv(prefs.getString(NotificationArchive.PREF_BLACKLIST, ""));
            if (!whitelist.isEmpty()) return whitelist.contains(packageName);
            return !blacklist.contains(packageName);
        }
        Set<String> packages;
        try {
            packages = prefs.getStringSet(NotificationArchive.PREF_APP_FILTER_PACKAGES,
                    Collections.emptySet());
        } catch (ClassCastException ignored) {
            packages = csv(prefs.getString(NotificationArchive.PREF_APP_FILTER_PACKAGES, ""));
        }
        boolean selected = packages.contains(packageName);
        int mode = prefs.getInt(NotificationArchive.PREF_APP_FILTER_MODE,
                NotificationArchive.FILTER_MODE_BLACKLIST);
        return mode == NotificationArchive.FILTER_MODE_WHITELIST ? selected : !selected;
    }

    private static boolean isEnabled(android.content.Context context) {
        return SettingsStore.prefs(context).getBoolean(
                NotificationArchive.PREF_ENABLED, NotificationArchive.DEFAULT_ENABLED);
    }

    private static Set<String> csv(String value) {
        Set<String> result = new HashSet<>();
        if (value == null) return result;
        for (String item : value.split("[,\\n]")) {
            String packageName = item.trim();
            if (!packageName.isEmpty()) result.add(packageName);
        }
        return result;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sortOrder) { return null; }
    @Override public String getType(Uri uri) { return "vnd.android.cursor.item/vnd.fiyme.notification-event"; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
