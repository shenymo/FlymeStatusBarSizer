package com.example.flymestatusbarsizer.feature.notification.archive;

import android.content.ContentValues;
import android.content.ComponentName;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import com.example.flymestatusbarsizer.config.SettingsStore;

import java.util.ArrayList;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Calendar;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public final class NotificationArchive {
    public static final String EXTRA_EVENT_TYPE = "event_type";
    public static final String EXTRA_REASON = "reason";
    public static final String EXTRA_PAYLOAD = "payload";
    public static final String EVENT_POST = "post";
    public static final String EVENT_UPDATE = "update";
    public static final String EVENT_REMOVE = "remove";
    public static final String EVENT_LOST = "lost";
    public static final String PREF_ENABLED = "notification_archive_enabled";
    public static final String PREF_WHITELIST = "notification_archive_whitelist";
    public static final String PREF_BLACKLIST = "notification_archive_blacklist";
    public static final String PREF_KEYWORDS = "notification_archive_keywords";
    public static final String PREF_KEYWORD_MODE = "notification_archive_keyword_mode";
    public static final String PREF_APP_FILTER_ENABLED = "notification_archive_app_filter_enabled";
    public static final String PREF_APP_FILTER_MODE = "notification_archive_app_filter_mode";
    public static final String PREF_APP_FILTER_PACKAGES = "notification_archive_app_filter_packages";
    public static final String PREF_KEYWORD_FILTER_ENABLED = "notification_archive_keyword_filter_enabled";
    public static final String PREF_KEYWORD_FILTER_MODE = "notification_archive_keyword_filter_mode";
    public static final String PREF_CHANNEL_FILTER_ENABLED = "notification_archive_channel_filter_enabled";
    public static final String PREF_CHANNEL_FILTER_MODE = "notification_archive_channel_filter_mode";
    public static final String PREF_CHANNEL_FILTER_CHANNELS = "notification_archive_channel_filter_channels";
    public static final String PREF_EVENT_TYPES = "notification_archive_event_types";
    public static final String PREF_RETENTION_DAYS = "notification_archive_retention_days";
    public static final int FILTER_MODE_BLACKLIST = 0;
    public static final int FILTER_MODE_WHITELIST = 1;
    public static final int KEYWORD_MODE_QUERY = 0;
    public static final int KEYWORD_MODE_RECORD = 1;
    public static final boolean DEFAULT_ENABLED = false;
    public static final int DEFAULT_RETENTION_DAYS = 7;
    private static final Set<String> DEFAULT_EVENT_TYPES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(EVENT_POST, EVENT_UPDATE, EVENT_REMOVE)));
    private static final int MAX_RETENTION_DAYS = 3650;
    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;
    private static final String TAG = "FSS-NotificationArchive";
    private static final int DB_VERSION = 4;
    private static final int QUEUE_LIMIT = 64;
    private static final long UPDATE_MERGE_WINDOW_MILLIS = 5_000L;
    private static final long PRUNE_INTERVAL_MILLIS = 60L * 60L * 1000L;
    private static final Bundle PRUNE_SIGNAL = new Bundle();
    private static volatile Store store;

    private NotificationArchive() {}

    static void initialize(Context context) {
        if (store != null) return;
        synchronized (NotificationArchive.class) {
            if (store == null) store = new Store(context.getApplicationContext());
        }
    }

    static void offer(Context context, Bundle event) {
        if (!SettingsStore.prefs(context)
                .getBoolean(PREF_ENABLED, DEFAULT_ENABLED)) return;
        String eventType = event.getString(EXTRA_EVENT_TYPE);
        if (!EVENT_LOST.equals(eventType)
                && !acceptPackage(context, event.getString("package_name", ""))) return;
        if (!isEventTypeEnabled(context, eventType)) return;
        initialize(context);
        store.offerEvent(event);
    }

    static boolean acceptPackage(Context context, String packageName) {
        if (packageName == null) packageName = "";
        android.content.SharedPreferences prefs = SettingsStore.prefs(context);
        if (prefs.getBoolean(PREF_APP_FILTER_ENABLED, false)) {
            Set<String> packages;
            try {
                packages = prefs.getStringSet(PREF_APP_FILTER_PACKAGES,
                        Collections.emptySet());
            } catch (ClassCastException ignored) {
                packages = parsePackages(prefs.getString(PREF_APP_FILTER_PACKAGES, ""));
            }
            boolean selected = packages.contains(packageName);
            return prefs.getInt(PREF_APP_FILTER_MODE, FILTER_MODE_BLACKLIST)
                    == FILTER_MODE_WHITELIST ? selected : !selected;
        }
        if (prefs.contains(PREF_APP_FILTER_ENABLED)) return true;
        Set<String> whitelist = parsePackages(prefs.getString(PREF_WHITELIST, ""));
        if (!whitelist.isEmpty()) return whitelist.contains(packageName);
        return !parsePackages(prefs.getString(PREF_BLACKLIST, "")).contains(packageName);
    }

    public static Set<String> recordEventTypes(Context context) {
        android.content.SharedPreferences prefs = SettingsStore.prefs(context);
        try {
            Set<String> stored = prefs.getStringSet(PREF_EVENT_TYPES, null);
            if (stored != null) {
                Set<String> result = new HashSet<>();
                for (String eventType : stored) {
                    if (EVENT_POST.equals(eventType) || EVENT_UPDATE.equals(eventType)
                            || EVENT_REMOVE.equals(eventType)) result.add(eventType);
                }
                return result;
            }
        } catch (ClassCastException ignored) {
        }
        return new HashSet<>(DEFAULT_EVENT_TYPES);
    }

    static boolean isEventTypeEnabled(Context context, String eventType) {
        return EVENT_LOST.equals(eventType) || recordEventTypes(context).contains(eventType);
    }

    private static Set<String> parsePackages(String value) {
        Set<String> result = new HashSet<>();
        if (value == null) return result;
        for (String item : value.split("[,\\n]")) {
            String packageName = item.trim();
            if (!packageName.isEmpty()) result.add(packageName);
        }
        return result;
    }

    public static List<Row> query(Context context, String packageName, String day,
                                  String keyword, int limit) {
        return query(context, packageName, day, keyword, limit, 0);
    }

    public static List<Row> query(Context context, String packageName, String day,
                                  String keyword, int limit, int offset) {
        initialize(context);
        if (packageName == null || packageName.isEmpty()) {
            return query(context, (Collection<String>) null, day, keyword, limit, offset);
        }
        HashSet<String> packages = new HashSet<>();
        packages.add(packageName);
        return query(context, packages, day, keyword, limit, offset);
    }

    public static List<Row> query(Context context, Collection<String> packageNames, String day,
                                  String keyword, int limit, int offset) {
        return query(context, packageNames, day, keyword, limit, offset, null);
    }

    public static List<Row> query(Context context, Collection<String> packageNames, String day,
                                  String keyword, int limit, int offset, Set<String> eventTypes) {
        initialize(context);
        return store.query(store.filteredPackages(context, packageNames), day, keyword,
                limit, offset, eventTypes);
    }

    public static Page queryPage(Context context, Collection<String> packageNames, String day,
                                 String keyword, int limit, Set<String> eventTypes) {
        initialize(context);
        List<String> allPackages = store.packages();
        Set<String> filteredPackages = store.filteredPackages(
                context, packageNames, new HashSet<>(allPackages));
        long total = store.count(filteredPackages, day, keyword, eventTypes);
        List<Row> rows = store.query(filteredPackages, day, keyword, limit, 0, eventTypes);
        return new Page(total, rows, allPackages);
    }

    public static List<String> packages(Context context) {
        initialize(context);
        return store.packages();
    }

    public static String detail(Context context, long eventId) {
        initialize(context);
        return store.detail(eventId);
    }

    public static long count(Context context) {
        initialize(context);
        Cursor cursor = store.db().rawQuery("SELECT COUNT(*) FROM events", null);
        try { return cursor.moveToFirst() ? cursor.getLong(0) : 0; } finally { cursor.close(); }
    }

    public static long count(Context context, Collection<String> packageNames, String day,
                             String keyword) {
        return count(context, packageNames, day, keyword, null);
    }

    public static long count(Context context, Collection<String> packageNames, String day,
                             String keyword, Set<String> eventTypes) {
        initialize(context);
        return store.count(store.filteredPackages(context, packageNames), day, keyword, eventTypes);
    }

    public static long getStorageBytes(Context context) {
        java.io.File database = context.getDatabasePath("notification_archive.db");
        String path = database.getPath();
        return fileSize(database) + fileSize(new java.io.File(path + "-wal"))
                + fileSize(new java.io.File(path + "-shm"));
    }

    public static boolean isListenerAccessGranted(Context context) {
        String enabled = android.provider.Settings.Secure.getString(
                context.getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        String expected = new android.content.ComponentName(
                context, NotificationArchiveListenerService.class).flattenToString();
        for (String component : enabled.split(":")) {
            if (expected.equals(component)) return true;
        }
        return false;
    }

    public static boolean revokeListenerAccess(Context context) {
        if (context == null) return false;
        Process process = null;
        try {
            ComponentName component = new ComponentName(context,
                    NotificationArchiveListenerService.class);
            process = new ProcessBuilder("su", "-c",
                    "cmd notification disallow_listener " + component.flattenToString())
                    .redirectErrorStream(true)
                    .start();
            process.getOutputStream().close();
            if (!process.waitFor(5, TimeUnit.SECONDS)) return false;
            byte[] buffer = new byte[1024];
            while (process.getInputStream().read(buffer) != -1) { }
            return process.exitValue() == 0;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (process != null) process.destroyForcibly();
        }
    }

    static boolean isEnabled(Context context) {
        return SettingsStore.prefs(context).getBoolean(PREF_ENABLED, DEFAULT_ENABLED);
    }

    public static void pruneExpired(Context context) {
        initialize(context);
        store.pruneExpired();
    }

    private static long fileSize(java.io.File file) {
        return file.isFile() ? file.length() : 0L;
    }

    public static final class Row {
        public final long id;
        public final String eventType;
        public final long time;
        public final String packageName;
        public final String key;
        public final String reason;
        public final String payload;

        Row(long id, String eventType, long time, String packageName, String key,
            String reason, String payload) {
            this.id = id;
            this.eventType = eventType;
            this.time = time;
            this.packageName = packageName;
            this.key = key;
            this.reason = reason;
            this.payload = payload;
        }
    }

    public static final class Page {
        public final long total;
        public final List<Row> rows;
        public final List<String> packages;

        Page(long total, List<Row> rows, List<String> packages) {
            this.total = total;
            this.rows = rows;
            this.packages = packages;
        }
    }

    private static final class Store {
        final Context context;
        final ArrayBlockingQueue<Bundle> queue = new ArrayBlockingQueue<>(QUEUE_LIMIT);
        final Object pendingUpdateLock = new Object();
        final java.util.HashMap<String, Bundle> pendingUpdates = new java.util.HashMap<>();
        final java.util.HashMap<String, Runnable> pendingUpdateFlushes = new java.util.HashMap<>();
        final AtomicLong lostEvents = new AtomicLong();
        final AtomicBoolean pruneRequested = new AtomicBoolean();
        final Handler pruneHandler = new Handler(Looper.getMainLooper());
        final Handler updateHandler = new Handler(Looper.getMainLooper());
        final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "notification-archive-db");
            thread.setPriority(Thread.NORM_PRIORITY - 1);
            return thread;
        });
        final DbHelper helper;
        final Runnable pruneRunnable = new Runnable() {
            @Override public void run() {
                pruneRequested.set(true);
                queue.offer(PRUNE_SIGNAL);
                pruneHandler.postDelayed(this, PRUNE_INTERVAL_MILLIS);
            }
        };

        Store(Context context) {
            this.context = context;
            helper = new DbHelper(context);
            pruneRunnable.run();
            executor.execute(() -> {
                for (;;) {
                    try {
                        Bundle event = queue.take();
                        long lost = lostEvents.getAndSet(0);
                        if (lost > 0) insertLoss(lost);
                        if (event == PRUNE_SIGNAL) {
                            if (pruneRequested.getAndSet(false)) pruneExpired();
                            continue;
                        }
                        ArrayList<Bundle> batch = new ArrayList<>(32);
                        batch.add(event);
                        queue.drainTo(batch, 31);
                        ArrayList<Bundle> accepted = new ArrayList<>(batch.size());
                        boolean pruneAfterBatch = false;
                        for (Bundle item : batch) {
                            if (item == PRUNE_SIGNAL) {
                                pruneAfterBatch = true;
                                continue;
                            }
                            if (!shouldRecord(item)) continue;
                            if (item.containsKey("notification")) {
                                item.putString(EXTRA_PAYLOAD, NotificationSnapshotCodec.encode(item));
                                item.putString("summary", NotificationSnapshotCodec.summary(item));
                                item.putString("search_text", NotificationSnapshotCodec.searchText(item));
                            } else {
                                if (!item.containsKey("summary")) {
                                    item.putString("summary", item.getString(EXTRA_PAYLOAD,
                                            item.getString(EXTRA_REASON, "")));
                                }
                                if (!item.containsKey("search_text")) {
                                    item.putString("search_text", item.getString("summary", ""));
                                }
                            }
                            accepted.add(item);
                        }
                        if (!accepted.isEmpty()) insertBatch(accepted);
                        if (pruneAfterBatch && pruneRequested.getAndSet(false)) pruneExpired();
                    }
                    catch (InterruptedException ignored) { Thread.currentThread().interrupt(); return; }
                    catch (Throwable error) { Log.e(TAG, "archive insert failed", error); }
                }
            });
        }

        SQLiteDatabase db() { return helper.getWritableDatabase(); }

        void offerEvent(Bundle event) {
            String eventType = event.getString(EXTRA_EVENT_TYPE);
            String key = event.getString("notification_key", "");
            synchronized (pendingUpdateLock) {
                if (EVENT_UPDATE.equals(eventType)) {
                    pendingUpdates.put(key, event);
                    if (!pendingUpdateFlushes.containsKey(key)) {
                        Runnable flush = () -> flushPendingUpdate(key);
                        pendingUpdateFlushes.put(key, flush);
                        updateHandler.postDelayed(flush, UPDATE_MERGE_WINDOW_MILLIS);
                    }
                    return;
                }
                flushPendingUpdateLocked(key);
                enqueue(event);
            }
        }

        void flushPendingUpdate(String key) {
            synchronized (pendingUpdateLock) {
                flushPendingUpdateLocked(key);
            }
        }

        private void flushPendingUpdateLocked(String key) {
            Bundle pending = pendingUpdates.remove(key);
            Runnable flush = pendingUpdateFlushes.remove(key);
            if (flush != null) updateHandler.removeCallbacks(flush);
            if (pending != null) enqueue(pending);
        }

        private void enqueue(Bundle event) {
            if (!queue.offer(event)) {
                recordLoss(event.getString("package_name"),
                        event.getString("notification_key"));
            }
        }

        void pruneExpired() {
            int days = SettingsStore.prefs(context).getInt(PREF_RETENTION_DAYS,
                    DEFAULT_RETENTION_DAYS);
            days = Math.max(1, Math.min(days, MAX_RETENTION_DAYS));
            long cutoff = System.currentTimeMillis() - days * DAY_MILLIS;
            SQLiteDatabase database = db();
            String[] args = {String.valueOf(cutoff)};
            database.beginTransaction();
            try {
                database.execSQL("DELETE FROM events_fts WHERE docid IN "
                        + "(SELECT _id FROM events WHERE event_time<?)", args);
                database.delete("events", "event_time<?", args);
                database.setTransactionSuccessful();
            } finally {
                database.endTransaction();
            }
        }

        boolean shouldRecord(Bundle event) {
            if (EVENT_LOST.equals(event.getString(EXTRA_EVENT_TYPE))) return true;
            android.content.SharedPreferences prefs = SettingsStore.prefs(context);
            if (!prefs.getBoolean(PREF_ENABLED, DEFAULT_ENABLED)) return false;
            if (!isEventTypeEnabled(context, event.getString(EXTRA_EVENT_TYPE))) return false;
            if (prefs.getBoolean(PREF_CHANNEL_FILTER_ENABLED, false)) {
                String channels = prefs.getString(PREF_CHANNEL_FILTER_CHANNELS, "");
                boolean matched = NotificationSnapshotCodec.matchesAnyChannel(event, channels);
                int mode = prefs.getInt(PREF_CHANNEL_FILTER_MODE, FILTER_MODE_BLACKLIST);
                if (mode == FILTER_MODE_WHITELIST ? !matched : matched) return false;
            }
            boolean filterEnabled = prefs.getBoolean(PREF_KEYWORD_FILTER_ENABLED, false);
            if (!filterEnabled && !prefs.contains(PREF_KEYWORD_FILTER_ENABLED)) {
                if (prefs.getInt(PREF_KEYWORD_MODE, KEYWORD_MODE_QUERY) != KEYWORD_MODE_RECORD) {
                    return true;
                }
            }
            if (!filterEnabled && prefs.contains(PREF_KEYWORD_FILTER_ENABLED)) return true;
            String keywords = prefs.getString(PREF_KEYWORDS, "");
            boolean matched = NotificationSnapshotCodec.matchesAnyKeyword(event, keywords);
            int mode = filterEnabled
                    ? prefs.getInt(PREF_KEYWORD_FILTER_MODE, FILTER_MODE_BLACKLIST)
                    : FILTER_MODE_BLACKLIST;
            return mode == FILTER_MODE_WHITELIST ? matched : !matched;
        }

        void insert(Bundle event) {
            ArrayList<Bundle> batch = new ArrayList<>(1);
            batch.add(event);
            insertBatch(batch);
        }

        void insertBatch(List<Bundle> events) {
            SQLiteDatabase database = db();
            database.beginTransaction();
            try {
                for (Bundle event : events) {
                    ContentValues values = new ContentValues();
                    long now = System.currentTimeMillis();
                    values.put("event_type", event.getString(EXTRA_EVENT_TYPE));
                    values.put("event_time", event.getLong("event_time", now));
                    values.put("utc_time", event.getLong("utc_time", now));
                    values.put("package_name", event.getString("package_name"));
                    values.put("user_id", event.getInt("user_id", -1));
                    values.put("notification_key", event.getString("notification_key"));
                    values.put("reason", event.getString(EXTRA_REASON));
                    values.put("payload_version", event.getInt("payload_version", 1));
                    values.put("payload", event.getString(EXTRA_PAYLOAD));
                    values.put("summary", event.getString("summary"));
                    values.put("search_text", event.getString("search_text"));
                    long rowId = database.insert("events", null, values);
                    if (rowId > 0) {
                        ContentValues fts = new ContentValues();
                        fts.put("docid", rowId);
                        fts.put("search_text", event.getString("search_text", ""));
                        database.insert("events_fts", null, fts);
                    }
                }
                database.setTransactionSuccessful();
            } finally { database.endTransaction(); }
        }

        void recordLoss(String packageName, String key) {
            lostEvents.incrementAndGet();
            Log.w(TAG, "notification archive queue full for " + packageName + " " + key);
        }

        void insertLoss(long count) {
            Bundle loss = new Bundle();
            loss.putString(EXTRA_EVENT_TYPE, EVENT_LOST);
            loss.putLong("dropped_count", count);
            loss.putString(EXTRA_REASON, "queue_full");
            loss.putString(EXTRA_PAYLOAD, "{\"version\":1,\"droppedCount\":" + count + "}");
            insert(loss);
        }

        List<Row> query(Collection<String> packageNames, String day, String keyword,
                        int limit, int offset, Set<String> eventTypes) {
            StringBuilder sql = new StringBuilder("SELECT _id,event_type,event_time,package_name,notification_key,reason,summary FROM events WHERE 1=1");
            ArrayList<String> args = new ArrayList<>();
            if (packageNames != null) {
                if (packageNames.isEmpty()) return new ArrayList<>();
                sql.append(" AND package_name IN (");
                int index = 0;
                for (String packageName : packageNames) {
                    if (packageName == null || packageName.isEmpty()) continue;
                    if (index++ > 0) sql.append(',');
                    sql.append('?');
                    args.add(packageName);
                }
                if (index == 0) return new ArrayList<>();
                sql.append(')');
            }
            if (day != null && !day.isEmpty()) {
                long[] bounds = dayBounds(day);
                if (bounds == null) return new ArrayList<>();
                sql.append(" AND event_time>=? AND event_time<?");
                args.add(String.valueOf(bounds[0]));
                args.add(String.valueOf(bounds[1]));
            }
            if (keyword != null && !keyword.isEmpty()) {
                sql.append(" AND _id IN (SELECT docid FROM events_fts WHERE events_fts MATCH ?)");
                args.add("\"" + keyword.replace("\"", "\"\"") + "\"");
            }
            appendEventTypeFilter(sql, args, eventTypes);
            sql.append(" ORDER BY event_time DESC LIMIT ").append(Math.max(1, Math.min(limit, 200)))
                    .append(" OFFSET ").append(Math.max(0, offset));
            Cursor cursor = db().rawQuery(sql.toString(), args.toArray(new String[0]));
            ArrayList<Row> rows = new ArrayList<>();
            try {
                while (cursor.moveToNext()) rows.add(new Row(cursor.getLong(0), cursor.getString(1),
                        cursor.getLong(2), cursor.getString(3), cursor.getString(4), cursor.getString(5), cursor.getString(6)));
            } finally { cursor.close(); }
            return rows;
        }

        long count(Collection<String> packageNames, String day, String keyword,
                   Set<String> eventTypes) {
            StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM events WHERE 1=1");
            ArrayList<String> args = new ArrayList<>();
            if (packageNames != null) {
                if (packageNames.isEmpty()) return 0;
                sql.append(" AND package_name IN (");
                int index = 0;
                for (String packageName : packageNames) {
                    if (packageName == null || packageName.isEmpty()) continue;
                    if (index++ > 0) sql.append(',');
                    sql.append('?');
                    args.add(packageName);
                }
                if (index == 0) return 0;
                sql.append(')');
            }
            if (day != null && !day.isEmpty()) {
                long[] bounds = dayBounds(day);
                if (bounds == null) return 0;
                sql.append(" AND event_time>=? AND event_time<?");
                args.add(String.valueOf(bounds[0]));
                args.add(String.valueOf(bounds[1]));
            }
            if (keyword != null && !keyword.isEmpty()) {
                sql.append(" AND _id IN (SELECT docid FROM events_fts WHERE events_fts MATCH ?)");
                args.add("\"" + keyword.replace("\"", "\"\"") + "\"");
            }
            appendEventTypeFilter(sql, args, eventTypes);
            Cursor cursor = db().rawQuery(sql.toString(), args.toArray(new String[0]));
            try { return cursor.moveToFirst() ? cursor.getLong(0) : 0; }
            finally { cursor.close(); }
        }

        private void appendEventTypeFilter(
                StringBuilder sql, List<String> args, Set<String> eventTypes) {
            if (eventTypes == null || (eventTypes.contains(EVENT_POST)
                    && eventTypes.contains(EVENT_UPDATE) && eventTypes.contains(EVENT_REMOVE))) {
                return;
            }
            sql.append(" AND (event_type=?");
            args.add(EVENT_LOST);
            for (String eventType : eventTypes) {
                if (EVENT_POST.equals(eventType) || EVENT_UPDATE.equals(eventType)
                        || EVENT_REMOVE.equals(eventType)) {
                    sql.append(" OR event_type=?");
                    args.add(eventType);
                }
            }
            sql.append(')');
        }

        List<String> packages() {
            Cursor cursor = db().rawQuery("SELECT DISTINCT package_name FROM events WHERE package_name IS NOT NULL ORDER BY package_name", null);
            ArrayList<String> result = new ArrayList<>();
            try { while (cursor.moveToNext()) result.add(cursor.getString(0)); }
            finally { cursor.close(); }
            return result;
        }

        Set<String> filteredPackages(Context context, Collection<String> requestedPackages) {
            return filteredPackages(context, requestedPackages, new HashSet<>(packages()));
        }

        Set<String> filteredPackages(Context context, Collection<String> requestedPackages,
                                     Set<String> availablePackages) {
            android.content.SharedPreferences prefs = SettingsStore.prefs(context);
            boolean enabled = prefs.getBoolean(PREF_APP_FILTER_ENABLED, false);
            Set<String> selected = new HashSet<>();
            if (enabled) {
                try {
                    selected.addAll(prefs.getStringSet(PREF_APP_FILTER_PACKAGES,
                            java.util.Collections.emptySet()));
                } catch (ClassCastException ignored) {
                    selected.addAll(parsePackages(prefs.getString(PREF_APP_FILTER_PACKAGES, "")));
                }
            } else if (!prefs.contains(PREF_APP_FILTER_ENABLED)) {
                Set<String> whitelist = parsePackages(prefs.getString(PREF_WHITELIST, ""));
                Set<String> allowed = new HashSet<>(availablePackages);
                if (!whitelist.isEmpty()) allowed.retainAll(whitelist);
                else allowed.removeAll(parsePackages(prefs.getString(PREF_BLACKLIST, "")));
                return intersectPackages(allowed, requestedPackages);
            } else {
                return intersectPackages(new HashSet<>(availablePackages), requestedPackages);
            }

            Set<String> allowed = new HashSet<>(availablePackages);
            if (prefs.getInt(PREF_APP_FILTER_MODE, FILTER_MODE_BLACKLIST)
                    == FILTER_MODE_WHITELIST) {
                allowed.retainAll(selected);
            } else {
                allowed.removeAll(selected);
            }
            return intersectPackages(allowed, requestedPackages);
        }

        private Set<String> intersectPackages(Set<String> allowed, Collection<String> requested) {
            if (requested != null) allowed.retainAll(requested);
            return allowed;
        }

        private long[] dayBounds(String day) {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            format.setLenient(false);
            ParsePosition position = new ParsePosition(0);
            Date date = format.parse(day, position);
            if (date == null || position.getIndex() != day.length()) return null;
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            long start = calendar.getTimeInMillis();
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            return new long[]{start, calendar.getTimeInMillis()};
        }

        private Set<String> parsePackages(String value) {
            Set<String> result = new HashSet<>();
            if (value == null) return result;
            for (String item : value.split("[,\\n]")) {
                String packageName = item.trim();
                if (!packageName.isEmpty()) result.add(packageName);
            }
            return result;
        }

        String detail(long eventId) {
            Cursor cursor = db().rawQuery("SELECT payload FROM events WHERE _id=?", new String[]{String.valueOf(eventId)});
            try { return cursor.moveToFirst() ? cursor.getString(0) : null; }
            finally { cursor.close(); }
        }
    }

    private static final class DbHelper extends SQLiteOpenHelper {
        DbHelper(Context context) { super(context, "notification_archive.db", null, DB_VERSION); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE events (_id INTEGER PRIMARY KEY AUTOINCREMENT,event_type TEXT NOT NULL,event_time INTEGER NOT NULL,utc_time INTEGER NOT NULL,package_name TEXT,user_id INTEGER,notification_key TEXT,reason TEXT,payload_version INTEGER NOT NULL,payload TEXT,summary TEXT,search_text TEXT)");
            db.execSQL("CREATE VIRTUAL TABLE events_fts USING fts4(search_text)");
            db.execSQL("CREATE INDEX events_time ON events(event_time)");
            db.execSQL("CREATE INDEX events_package ON events(package_name,event_time)");
            db.execSQL("CREATE INDEX events_key ON events(notification_key,event_time)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            if (oldVersion < 2) {
                db.execSQL("ALTER TABLE events ADD COLUMN summary TEXT");
                db.execSQL("ALTER TABLE events ADD COLUMN search_text TEXT");
                db.execSQL("UPDATE events SET summary=payload,search_text=COALESCE(payload,reason,'')");
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS events_fts USING fts4(search_text)");
                db.execSQL("INSERT INTO events_fts(docid,search_text) SELECT _id,COALESCE(search_text,reason,'') FROM events");
            }
            if (oldVersion < 3) {
                ArrayList<Long> eventIds = new ArrayList<>();
                ArrayList<String> packageNames = new ArrayList<>();
                Cursor cursor = db.rawQuery("SELECT _id,payload FROM events WHERE payload IS NOT NULL", null);
                try {
                    while (cursor.moveToNext()) {
                        try {
                            JSONObject extras = new JSONObject(cursor.getString(1))
                                    .getJSONObject("notification")
                                    .getJSONObject("extras")
                                    .getJSONObject("value");
                            String packageName = extras.getJSONObject("android.originalPackageName")
                                    .getString("value");
                            if (!packageName.isEmpty()) {
                                eventIds.add(cursor.getLong(0));
                                packageNames.add(packageName);
                            }
                        } catch (Exception ignored) {
                        }
                    }
                } finally {
                    cursor.close();
                }
                for (int i = 0; i < eventIds.size(); i++) {
                    ContentValues values = new ContentValues();
                    values.put("package_name", packageNames.get(i));
                    db.update("events", values, "_id=?",
                            new String[]{String.valueOf(eventIds.get(i))});
                }
            }
            if (oldVersion < 4) {
                long lastId = 0L;
                for (;;) {
                    ArrayList<Long> eventIds = new ArrayList<>(100);
                    ArrayList<String> payloads = new ArrayList<>(100);
                    ArrayList<String> summaries = new ArrayList<>(100);
                    ArrayList<String> searchTexts = new ArrayList<>(100);
                    ArrayList<String> packageNames = new ArrayList<>(100);
                    Cursor cursor = db.rawQuery(
                            "SELECT _id,payload,reason,package_name FROM events WHERE _id>? ORDER BY _id LIMIT 100",
                            new String[]{String.valueOf(lastId)});
                    try {
                        while (cursor.moveToNext()) {
                            String compact = NotificationSnapshotCodec.compactPayload(cursor.getString(1));
                            String summary = NotificationSnapshotCodec.summaryFromPayload(compact);
                            if (summary.isEmpty()) summary = cursor.getString(2);
                            eventIds.add(cursor.getLong(0));
                            payloads.add(compact);
                            summaries.add(summary);
                            searchTexts.add(NotificationSnapshotCodec.searchTextFromPayload(compact));
                            packageNames.add(NotificationSnapshotCodec.packageNameFromPayload(
                                    compact, cursor.getString(3)));
                        }
                    } finally {
                        cursor.close();
                    }
                    if (eventIds.isEmpty()) break;
                    lastId = eventIds.get(eventIds.size() - 1);
                    for (int i = 0; i < eventIds.size(); i++) {
                        ContentValues values = new ContentValues();
                        values.put("payload", payloads.get(i));
                        values.put("summary", summaries.get(i));
                        values.put("search_text", searchTexts.get(i));
                        values.put("package_name", packageNames.get(i));
                        db.update("events", values, "_id=?",
                                new String[]{String.valueOf(eventIds.get(i))});
                        db.delete("events_fts", "docid=?",
                                new String[]{String.valueOf(eventIds.get(i))});
                        ContentValues fts = new ContentValues();
                        fts.put("docid", eventIds.get(i));
                        fts.put("search_text", searchTexts.get(i));
                        db.insert("events_fts", null, fts);
                    }
                }
            }
        }
    }
}
