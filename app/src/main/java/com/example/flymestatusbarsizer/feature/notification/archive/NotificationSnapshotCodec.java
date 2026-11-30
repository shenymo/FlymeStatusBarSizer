package com.example.flymestatusbarsizer.feature.notification.archive;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.IInterface;
import android.os.Parcelable;
import android.util.SparseArray;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class NotificationSnapshotCodec {
    private static final int MAX_DEPTH = 12;
    private static final int MAX_ITEMS = 512;

    private NotificationSnapshotCodec() {}

    static String encode(Bundle event) {
        JSONObject root = new JSONObject();
        try {
            root.put("version", 2);
            root.put("package", event.getString("package_name"));
            root.put("user", event.getInt("user_id", -1));
            root.put("key", event.getString("notification_key"));
            root.put("eventTime", event.getLong("event_time"));
            root.put("utcTime", event.getLong("utc_time"));
            root.put("id", event.getInt("notification_id", 0));
            root.put("tag", event.getString("notification_tag"));
            root.put("opPackage", event.getString("op_package"));
            root.put("uid", event.getInt("uid", -1));
            root.put("initialPid", event.getInt("initial_pid", -1));
            root.put("groupKey", event.getString("group_key"));
            root.put("overrideGroupKey", event.getString("override_group_key"));
            root.put("instanceId", event.getString("instance_id"));
            root.put("reason", event.getString(NotificationArchive.EXTRA_REASON));
            Object value = event.getParcelable("notification");
            if (value instanceof Notification) {
                root.put("notification", compactNotification((Notification) value));
            }
        } catch (Throwable ignored) { }
        return root.toString();
    }

    static String compactPayload(String payload) {
        if (payload == null || payload.trim().isEmpty()) return payload;
        try {
            JSONObject source = new JSONObject(payload);
            JSONObject root = new JSONObject();
            String[] rootFields = {"version", "package", "user", "key", "eventTime", "utcTime",
                    "id", "tag", "opPackage", "uid", "initialPid", "groupKey", "overrideGroupKey",
                    "instanceId", "reason", "droppedCount", "dropped_count", "lost"};
            for (String field : rootFields) {
                if (source.has(field)) root.put(field, source.opt(field));
            }
            JSONObject notification = source.optJSONObject("notification");
            if (notification != null) {
                JSONObject compact = new JSONObject();
                String[] fields = {"when", "channel", "group", "category", "flags", "visibility",
                        "ticker", "title", "text", "bigText", "subText", "summaryText",
                        "conversationTitle", "textLines"};
                for (String field : fields) {
                    if (notification.has(field)) compact.put(field, textValue(notification.opt(field)));
                }
                JSONObject extras = compactExtras(unwrapObject(notification.opt("extras")));
                if (extras.length() > 0) compact.put("extras", extras);
                root.put("notification", compact);
            }
            root.put("version", 2);
            return root.toString();
        } catch (Throwable ignored) {
            return payload;
        }
    }

    static void compactEvent(Bundle event) {
        Notification notification = event.getParcelable("notification");
        if (notification == null) return;
        String packageName = originalPackageName(notification);
        if (packageName != null) event.putString("package_name", packageName);
        String payload = encode(event);
        event.putString(NotificationArchive.EXTRA_PAYLOAD, payload);
        event.putString("summary", summary(event));
        event.putString("search_text", searchText(event));
        event.remove("notification");
        event.remove("pending_intents");
    }

    static String originalPackageName(Notification notification) {
        if (notification == null) return null;
        if (notification.extras != null) {
            String packageName = notification.extras.getString("android.originalPackageName");
            if (packageName != null && !packageName.isEmpty()) return packageName;
        }
        String channel = notification.getChannelId();
        String prefix = "mzpush_oripacname_";
        if (channel != null && channel.startsWith(prefix) && channel.length() > prefix.length()) {
            return channel.substring(prefix.length());
        }
        return null;
    }

    static String summaryFromPayload(String payload) {
        try {
            JSONObject root = new JSONObject(payload);
            JSONObject notification = root.optJSONObject("notification");
            if (notification == null) return "";
            String title = textValue(notification.opt("title"));
            if (title.isEmpty()) title = textValue(notification.opt("conversationTitle"));
            String text = textValue(notification.opt("text"));
            if (text.isEmpty()) text = textValue(notification.opt("bigText"));
            if (text.isEmpty()) text = textValue(notification.opt("summaryText"));
            if (text.isEmpty()) text = textValue(notification.opt("subText"));
            if (!title.isEmpty() && !text.isEmpty()) return title + " · " + text;
            return title.isEmpty() ? text : title;
        } catch (Throwable ignored) {
            return "";
        }
    }

    static String packageNameFromPayload(String payload, String fallback) {
        try {
            JSONObject root = new JSONObject(payload);
            JSONObject notification = root.optJSONObject("notification");
            JSONObject extras = notification == null ? null
                    : unwrapObject(notification.opt("extras"));
            String packageName = extras == null ? ""
                    : textValue(extras.opt("android.originalPackageName"));
            if (!packageName.isEmpty()) return packageName;
            String channel = notification == null ? "" : textValue(notification.opt("channel"));
            String prefix = "mzpush_oripacname_";
            if (channel.startsWith(prefix) && channel.length() > prefix.length()) {
                return channel.substring(prefix.length());
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    static String searchTextFromPayload(String payload) {
        StringBuilder result = new StringBuilder(summaryFromPayload(payload));
        try {
            JSONObject root = new JSONObject(payload);
            JSONObject notification = root.optJSONObject("notification");
            JSONObject extras = notification == null ? null : notification.optJSONObject("extras");
            if (extras != null) {
                JSONArray names = extras.names();
                if (names != null) {
                    for (int i = 0; i < names.length(); i++) {
                        result.append(' ').append(textValue(extras.opt(names.getString(i))));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return result.length() > 32768 ? result.substring(0, 32768) : result.toString();
    }

    static String summary(Bundle event) {
        String storedSummary = event.getString("summary");
        if (storedSummary != null) return storedSummary;
        Notification notification = event.getParcelable("notification");
        if (notification == null) return event.getString(NotificationArchive.EXTRA_REASON, "");
        CharSequence title = notification.extras == null ? null : notification.extras.getCharSequence("android.title");
        CharSequence text = notification.extras == null ? null : notification.extras.getCharSequence("android.text");
        String result = String.valueOf(title == null ? "" : title);
        String body = String.valueOf(text == null ? "" : text);
        if (!result.isEmpty() && !body.isEmpty()) return result + " · " + body;
        return result.isEmpty() ? body : result;
    }

    static String visibleContentKey(Notification notification) {
        StringBuilder result = new StringBuilder();
        appendVisibleValue(result, notification.getChannelId());
        appendVisibleValue(result, notification.getGroup());
        appendVisibleValue(result, notification.category);
        appendVisibleValue(result, notification.tickerText);
        if (notification.extras != null) {
            String[] keys = {"android.title", "android.title.big", "android.text", "android.bigText",
                    "android.subText", "android.summaryText", "android.conversationTitle",
                    "android.textLines", "extra_special_title"};
            for (String key : keys) appendVisibleValue(result, notification.extras.get(key));
            Object messages = notification.extras.get("android.messages");
            if (messages instanceof Object[]) {
                for (Object message : (Object[]) messages) {
                    if (!(message instanceof Bundle)) continue;
                    Bundle values = (Bundle) message;
                    appendVisibleValue(result, values.get("text"));
                    appendVisibleValue(result, values.get("sender"));
                    appendVisibleValue(result, values.get("time"));
                }
            }
        }
        boolean mediaNotification = Notification.CATEGORY_TRANSPORT.equals(notification.category)
                || (notification.extras != null
                && notification.extras.containsKey("android.mediaSession"));
        if (!mediaNotification && notification.actions != null) {
            for (Notification.Action action : notification.actions) {
                if (action != null) appendVisibleValue(result, action.title);
            }
        }
        return result.toString();
    }

    private static void appendVisibleValue(StringBuilder result, Object value) {
        if (value == null) {
            result.append("-1:");
            return;
        }
        if (value instanceof CharSequence[]) {
            CharSequence[] values = (CharSequence[]) value;
            result.append(values.length).append('[');
            for (CharSequence item : values) appendVisibleValue(result, item);
            result.append(']');
            return;
        }
        String text = String.valueOf(value);
        result.append(text.length()).append(':').append(text).append('|');
    }

    static String searchText(Bundle event) {
        String storedSearchText = event.getString("search_text");
        if (storedSearchText != null) return storedSearchText;
        Notification notification = event.getParcelable("notification");
        if (notification == null) return event.getString(NotificationArchive.EXTRA_REASON, "");
        StringBuilder text = new StringBuilder();
        appendSearchValue(text, notification.tickerText);
        if (notification.extras != null) {
            String[] keys = {"android.title", "android.title.big", "android.text",
                    "android.bigText", "android.subText", "android.summaryText",
                    "android.conversationTitle", "android.textLines", "android.originalPackageName",
                    "extra_special_title"};
            for (String key : keys) {
                appendSearchValue(text, notification.extras.get(key));
            }
        }
        return text.length() > 32768 ? text.substring(0, 32768) : text.toString();
    }

    private static void appendSearchValue(StringBuilder text, Object value) {
        if (value == null) return;
        if (value instanceof CharSequence[]) {
            for (CharSequence item : (CharSequence[]) value) appendSearchValue(text, item);
            return;
        }
        String string = String.valueOf(value);
        if (!string.isEmpty()) text.append(' ').append(string);
    }

    static boolean matchesAnyKeyword(Bundle event, String keywords) {
        if (keywords == null || keywords.trim().isEmpty()) return false;
        String text = searchText(event).toLowerCase(java.util.Locale.ROOT);
        for (String keyword : keywords.split("[,\\n]")) {
            String term = keyword.trim().toLowerCase(java.util.Locale.ROOT);
            if (!term.isEmpty() && text.contains(term)) return true;
        }
        return false;
    }

    static boolean matchesAnyChannel(Bundle event, String channels) {
        if (channels == null || channels.trim().isEmpty()) return false;
        Notification notification = event.getParcelable("notification");
        if (notification == null) return false;
        String channel = notification.getChannelId();
        if (channel == null || channel.isEmpty()) return false;
        for (String value : channels.split("[,\\n]")) {
            if (channel.equals(value.trim())) return true;
        }
        return false;
    }

    private static JSONObject notification(Notification n, Bundle pendingTemplates) throws Exception {
        JSONObject out = new JSONObject();
        out.put("when", n.when);
        out.put("channel", n.getChannelId());
        out.put("group", n.getGroup());
        out.put("category", n.category);
        out.put("flags", n.flags);
        out.put("visibility", n.visibility);
        out.put("ticker", value(n.tickerText, 0, new IdentityHashMap<>()));
        out.put("title", value(n.extras == null ? null : n.extras.get("android.title"), 0, new IdentityHashMap<>()));
        out.put("text", value(n.extras == null ? null : n.extras.get("android.text"), 0, new IdentityHashMap<>()));
        out.put("textLines", value(n.extras == null ? null : n.extras.get("android.textLines"), 0, new IdentityHashMap<>()));
        out.put("extras", value(n.extras, 0, new IdentityHashMap<>()));
        out.put("contentView", value(n.contentView, 0, new IdentityHashMap<>()));
        out.put("bigContentView", value(n.bigContentView, 0, new IdentityHashMap<>()));
        out.put("headsUpContentView", value(n.headsUpContentView, 0, new IdentityHashMap<>()));
        out.put("smallIcon", icon(n.getSmallIcon()));
        out.put("largeIcon", icon(n.getLargeIcon()));
        out.put("publicVersion", n.publicVersion == null ? JSONObject.NULL : notification(n.publicVersion, null));
        out.put("bubble", value(n.getBubbleMetadata(), 0, new IdentityHashMap<>()));
        out.put("contentIntent", pendingIntentTemplate(pendingTemplates, "contentIntent", n.contentIntent));
        out.put("deleteIntent", pendingIntentTemplate(pendingTemplates, "deleteIntent", n.deleteIntent));
        out.put("fullScreenIntent", pendingIntentTemplate(pendingTemplates, "fullScreenIntent", n.fullScreenIntent));
        out.put("bubbleIntent", pendingIntentTemplate(pendingTemplates, "bubbleIntent", null));
        Object pendingIntents = field(n, "allPendingIntents");
        JSONArray pendingIntentList = new JSONArray();
        if (pendingIntents instanceof Iterable) {
            for (Object item : (Iterable<?>) pendingIntents) {
                if (item instanceof PendingIntent) pendingIntentList.put(pendingIntent((PendingIntent) item));
            }
        }
        ArrayList<Bundle> capturedAll = pendingTemplates == null ? null
                : pendingTemplates.getParcelableArrayList("allPendingIntents");
        if (capturedAll != null) {
            pendingIntentList = new JSONArray();
            for (Bundle item : capturedAll) pendingIntentList.put(pendingIntent(item));
        }
        out.put("allPendingIntents", pendingIntentList);
        JSONArray actions = new JSONArray();
        if (n.actions != null) for (int i = 0; i < n.actions.length; i++) {
            Notification.Action action = n.actions[i];
            JSONObject item = new JSONObject();
            item.put("title", value(action.title, 0, new IdentityHashMap<>()));
            item.put("semanticAction", action.getSemanticAction());
            item.put("contextual", action.isContextual());
            item.put("allowGeneratedReplies", action.getAllowGeneratedReplies());
            item.put("intent", pendingIntentTemplate(pendingTemplates, "action:" + i,
                    action.actionIntent));
            item.put("remoteInputs", value(action.getRemoteInputs(), 0, new IdentityHashMap<>()));
            item.put("dataOnlyRemoteInputs", value(action.getDataOnlyRemoteInputs(), 0, new IdentityHashMap<>()));
            actions.put(item);
        }
        out.put("actions", actions);
        out.put("style", style(n));
        return out;
    }

    private static JSONObject compactNotification(Notification n) throws Exception {
        JSONObject out = new JSONObject();
        out.put("when", n.when);
        out.put("channel", n.getChannelId());
        out.put("group", n.getGroup());
        out.put("category", n.category);
        out.put("flags", n.flags);
        out.put("visibility", n.visibility);
        out.put("ticker", textValue(n.tickerText));
        if (n.extras != null) {
            out.put("title", textValue(n.extras.get("android.title")));
            out.put("text", textValue(n.extras.get("android.text")));
            out.put("bigText", textValue(n.extras.get("android.bigText")));
            out.put("subText", textValue(n.extras.get("android.subText")));
            out.put("summaryText", textValue(n.extras.get("android.summaryText")));
            out.put("conversationTitle", textValue(n.extras.get("android.conversationTitle")));
            JSONObject extras = compactExtras(n.extras);
            if (extras.length() > 0) out.put("extras", extras);
        }
        return out;
    }

    private static JSONObject compactExtras(Bundle extras) throws Exception {
        JSONObject result = new JSONObject();
        if (extras == null) return result;
        String[] keys = {"android.title", "android.text", "android.bigText", "android.subText",
                "android.summaryText", "android.conversationTitle", "android.originalPackageName",
                "extra_special_title", "extra_app_push_task_Id", "extra_app_push_task_timestamp"};
        for (String key : keys) {
            Object value = extras.get(key);
            String text = textValue(value);
            if (!text.isEmpty()) result.put(key, text);
        }
        return result;
    }

    private static JSONObject compactExtras(JSONObject extras) throws Exception {
        JSONObject result = new JSONObject();
        if (extras == null) return result;
        String[] keys = {"android.title", "android.text", "android.bigText", "android.subText",
                "android.summaryText", "android.conversationTitle", "android.originalPackageName",
                "extra_special_title", "extra_app_push_task_Id", "extra_app_push_task_timestamp"};
        for (String key : keys) {
            String text = textValue(extras.opt(key));
            if (!text.isEmpty()) result.put(key, text);
        }
        return result;
    }

    private static JSONObject unwrapObject(Object value) {
        if (!(value instanceof JSONObject)) return null;
        JSONObject object = (JSONObject) value;
        Object inner = object.opt("value");
        return inner instanceof JSONObject ? (JSONObject) inner : object;
    }

    private static String textValue(Object value) {
        if (value == null || value == JSONObject.NULL) return "";
        if (value instanceof JSONObject) {
            JSONObject object = (JSONObject) value;
            if (object.has("value")) return textValue(object.opt("value"));
            return "";
        }
        return String.valueOf(value);
    }

    private static JSONObject style(Notification n) throws Exception {
        JSONObject style = new JSONObject();
        style.put("type", n.extras == null ? JSONObject.NULL : n.extras.getString("android.template"));
        if (n.extras != null) {
            style.put("conversationTitle", value(n.extras.get("android.conversationTitle"), 0, new IdentityHashMap<>()));
            style.put("messages", value(n.extras.get("android.messages"), 0, new IdentityHashMap<>()));
        } else {
            style.put("messages", new JSONArray());
        }
        return style;
    }

    private static JSONObject icon(Icon icon) throws Exception {
        if (icon == null) return null;
        JSONObject result = new JSONObject();
        result.put("type", icon.getType());
        if (icon.getType() == Icon.TYPE_RESOURCE) {
            result.put("package", icon.getResPackage());
            result.put("resourceId", icon.getResId());
        }
        if (icon.getType() == Icon.TYPE_URI || icon.getType() == Icon.TYPE_URI_ADAPTIVE_BITMAP) {
            result.put("uri", String.valueOf(icon.getUri()));
        }
        result.put("description", icon.toString());
        return result;
    }

    private static JSONObject pendingIntent(PendingIntent pendingIntent) throws Exception {
        if (pendingIntent == null) return null;
        JSONObject result = new JSONObject();
        Object target = invoke(pendingIntent, "getTarget");
        Object binder = target instanceof IInterface ? ((IInterface) target).asBinder() : invoke(target, "asBinder");
        Object record = invoke(binder, "queryLocalInterface", new Class<?>[]{String.class}, "android.content.IIntentSender");
        if (record == null) record = binder;
        Object key = field(record, "key");
        result.put("type", field(key, "type"));
        result.put("user", field(key, "userId"));
        result.put("package", field(key, "packageName"));
        result.put("requestCode", field(key, "requestCode"));
        result.put("flags", field(key, "flags"));
        result.put("requestIntent", intent(field(key, "requestIntent")));
        result.put("requestResolvedType", field(key, "requestResolvedType"));
        Object all = field(key, "allIntents");
        JSONArray stack = new JSONArray();
        if (all != null && all.getClass().isArray()) for (int i = 0; i < Array.getLength(all); i++) stack.put(intent(Array.get(all, i)));
        result.put("allIntents", stack);
        result.put("allResolvedTypes", value(field(key, "allResolvedTypes"), 0, new IdentityHashMap<>()));
        return result;
    }

    private static JSONObject pendingIntentTemplate(Bundle templates, String name,
            PendingIntent fallback) throws Exception {
        Bundle template = templates == null ? null : templates.getBundle(name);
        return template == null ? pendingIntent(fallback) : pendingIntent(template);
    }

    private static JSONObject pendingIntent(Bundle template) throws Exception {
        if (template == null) return null;
        JSONObject result = new JSONObject();
        result.put("type", template.getInt("type", -1));
        result.put("user", template.getInt("user", -1));
        result.put("package", template.getString("package"));
        result.put("requestCode", template.getInt("requestCode", 0));
        result.put("flags", template.getInt("flags", 0));
        result.put("requestIntent", intent(template.getParcelable("requestIntent")));
        result.put("requestResolvedType", template.getString("requestResolvedType"));
        JSONArray stack = new JSONArray();
        ArrayList<Intent> all = template.getParcelableArrayList("allIntents");
        if (all != null) for (Intent item : all) stack.put(intent(item));
        result.put("allIntents", stack);
        result.put("allResolvedTypes", value(template.getStringArrayList("allResolvedTypes"),
                0, new IdentityHashMap<>()));
        return result;
    }

    static Bundle capturePendingIntents(Notification notification) {
        if (notification == null) return null;
        Bundle result = new Bundle();
        capturePendingIntent(result, "contentIntent", notification.contentIntent);
        capturePendingIntent(result, "deleteIntent", notification.deleteIntent);
        capturePendingIntent(result, "fullScreenIntent", notification.fullScreenIntent);
        if (notification.getBubbleMetadata() != null) {
            capturePendingIntent(result, "bubbleIntent", notification.getBubbleMetadata().getIntent());
        }
        if (notification.actions != null) {
            for (int i = 0; i < notification.actions.length; i++) {
                capturePendingIntent(result, "action:" + i, notification.actions[i].actionIntent);
            }
        }
        Object all = field(notification, "allPendingIntents");
        if (all instanceof Iterable) {
            ArrayList<Bundle> captured = new ArrayList<>();
            for (Object item : (Iterable<?>) all) {
                if (item instanceof PendingIntent) {
                    Bundle template = capturePendingIntent((PendingIntent) item);
                    if (template != null) captured.add(template);
                }
            }
            result.putParcelableArrayList("allPendingIntents", captured);
        }
        return result;
    }

    private static void capturePendingIntent(Bundle target, String name, PendingIntent pendingIntent) {
        Bundle template = capturePendingIntent(pendingIntent);
        if (template != null) target.putBundle(name, template);
    }

    private static Bundle capturePendingIntent(PendingIntent pendingIntent) {
        if (pendingIntent == null) return null;
        try {
            Object target = invoke(pendingIntent, "getTarget");
            Object binder = target instanceof IInterface ? ((IInterface) target).asBinder()
                    : invoke(target, "asBinder");
            Object record = invoke(binder, "queryLocalInterface", new Class<?>[]{String.class},
                    "android.content.IIntentSender");
            if (record == null) record = binder;
            Object key = field(record, "key");
            if (key == null) return null;
            Bundle result = new Bundle();
            result.putInt("type", intValue(field(key, "type"), -1));
            result.putInt("user", intValue(field(key, "userId"), -1));
            result.putString("package", stringValue(field(key, "packageName")));
            result.putInt("requestCode", intValue(field(key, "requestCode"), 0));
            result.putInt("flags", intValue(field(key, "flags"), 0));
            Object requestIntent = field(key, "requestIntent");
            if (requestIntent instanceof Parcelable) {
                result.putParcelable("requestIntent", (Parcelable) requestIntent);
            }
            result.putString("requestResolvedType", stringValue(field(key, "requestResolvedType")));
            Object all = field(key, "allIntents");
            if (all != null && all.getClass().isArray()) {
                ArrayList<Intent> intents = new ArrayList<>();
                for (int i = 0; i < Array.getLength(all); i++) {
                    Object item = Array.get(all, i);
                    if (item instanceof Intent) intents.add((Intent) item);
                }
                result.putParcelableArrayList("allIntents", intents);
            }
            Object resolved = field(key, "allResolvedTypes");
            if (resolved != null && resolved.getClass().isArray()) {
                ArrayList<String> types = new ArrayList<>();
                for (int i = 0; i < Array.getLength(resolved); i++) {
                    types.add(stringValue(Array.get(resolved, i)));
                }
                result.putStringArrayList("allResolvedTypes", types);
            }
            return result;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int intValue(Object value, int fallback) {
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static JSONObject intent(Object value) throws Exception {
        if (!(value instanceof Intent)) return null;
        Intent intent = (Intent) value;
        JSONObject out = new JSONObject();
        out.put("action", intent.getAction());
        out.put("data", intent.getDataString());
        out.put("type", intent.getType());
        out.put("component", intent.getComponent() == null ? null : intent.getComponent().flattenToString());
        out.put("package", intent.getPackage());
        out.put("flags", intent.getFlags());
        out.put("categories", value(intent.getCategories(), 0, new IdentityHashMap<>()));
        out.put("selector", intent.getSelector() == null ? null : intent(intent.getSelector()));
        ClipData clip = intent.getClipData();
        if (clip != null) {
            JSONObject clipSnapshot = new JSONObject();
            clipSnapshot.put("description", value(clip.getDescription(), 0, new IdentityHashMap<>()));
            JSONArray items = new JSONArray();
            for (int i = 0; i < Math.min(clip.getItemCount(), 32); i++) {
                ClipData.Item clipItem = clip.getItemAt(i);
                JSONObject item = new JSONObject();
                item.put("text", value(clipItem.getText(), 0, new IdentityHashMap<>()));
                item.put("htmlText", clipItem.getHtmlText());
                item.put("uri", clipItem.getUri() == null ? JSONObject.NULL : clipItem.getUri().toString());
                item.put("intent", clipItem.getIntent() == null ? JSONObject.NULL : intent(clipItem.getIntent()));
                items.put(item);
            }
            clipSnapshot.put("items", items);
            out.put("clipData", clipSnapshot);
        }
        out.put("extras", value(intent.getExtras(), 0, new IdentityHashMap<>()));
        return out;
    }

    private static Object value(Object value, int depth, IdentityHashMap<Object, Boolean> seen) throws Exception {
        if (value == null) return JSONObject.NULL;
        JSONObject tagged = new JSONObject();
        tagged.put("type", value.getClass().getName());
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean) tagged.put("value", value.toString());
        else if (depth >= MAX_DEPTH) tagged.put("value", safeString(value));
        else if (seen.put(value, Boolean.TRUE) != null) tagged.put("value", "<cycle>");
        else if (value instanceof Bundle) tagged.put("value", bundle((Bundle) value, depth + 1, seen));
        else if (value instanceof Map) {
            JSONObject map = new JSONObject(); int count = 0;
            for (Object entryValue : ((Map<?, ?>) value).entrySet()) {
                if (count++ >= MAX_ITEMS) break;
                Map.Entry<?, ?> entry = (Map.Entry<?, ?>) entryValue;
                map.put(String.valueOf(entry.getKey()), value(entry.getValue(), depth + 1, seen));
            }
            tagged.put("value", map);
        } else if (value instanceof Iterable) {
            JSONArray array = new JSONArray(); int count = 0;
            for (Object item : (Iterable<?>) value) { if (count++ >= MAX_ITEMS) break; array.put(value(item, depth + 1, seen)); }
            tagged.put("value", array);
        } else if (value.getClass().isArray()) {
            JSONArray array = new JSONArray(); int length = Math.min(Array.getLength(value), MAX_ITEMS);
            for (int i = 0; i < length; i++) array.put(value(Array.get(value, i), depth + 1, seen));
            tagged.put("value", array);
        } else if (value instanceof Intent) tagged.put("value", intent(value));
        else if (value instanceof PendingIntent) tagged.put("value", pendingIntent((PendingIntent) value));
        else if (value instanceof Icon) tagged.put("value", icon((Icon) value));
        else if (value instanceof SparseArray) {
            JSONObject sparse = new JSONObject(); SparseArray<?> array = (SparseArray<?>) value;
            for (int i = 0; i < Math.min(array.size(), MAX_ITEMS); i++) sparse.put(String.valueOf(array.keyAt(i)), value(array.valueAt(i), depth + 1, seen));
            tagged.put("value", sparse);
        } else if (value instanceof Parcelable) tagged.put("value", objectFields(value, depth + 1, seen));
        else tagged.put("value", safeString(value));
        seen.remove(value);
        return tagged;
    }

    private static JSONObject bundle(Bundle bundle, int depth, IdentityHashMap<Object, Boolean> seen) throws Exception {
        JSONObject result = new JSONObject();
        if (bundle == null) return result;
        bundle.setClassLoader(NotificationSnapshotCodec.class.getClassLoader());
        int count = 0;
        for (String key : bundle.keySet()) {
            if (count++ >= MAX_ITEMS) break;
            try { result.put(key, value(bundle.get(key), depth + 1, seen)); }
            catch (Throwable error) { result.put(key, new JSONObject().put("type", "unreadable").put("value", error.getClass().getName())); }
        }
        return result;
    }

    private static JSONObject objectFields(Object object, int depth, IdentityHashMap<Object, Boolean> seen) throws Exception {
        JSONObject result = new JSONObject();
        result.put("description", safeString(object));
        JSONArray fields = new JSONArray();
        Class<?> type = object.getClass();
        int count = 0;
        for (Class<?> current = type; current != null && current != Object.class && depth < MAX_DEPTH; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (count++ >= 64) break;
                if ((field.getModifiers() & java.lang.reflect.Modifier.STATIC) != 0) continue;
                JSONObject entry = new JSONObject().put("name", field.getName());
                try { field.setAccessible(true); entry.put("value", value(field.get(object), depth + 1, seen)); }
                catch (Throwable error) { entry.put("unreadable", error.getClass().getName()); }
                fields.put(entry);
            }
        }
        result.put("fields", fields);
        return result;
    }

    private static Object field(Object target, String name) {
        if (target == null) return null;
        for (Class<?> current = target.getClass(); current != null; current = current.getSuperclass()) {
            try { Field field = current.getDeclaredField(name); field.setAccessible(true); return field.get(target); }
            catch (NoSuchFieldException ignored) { }
            catch (Throwable ignored) { return null; }
        }
        return null;
    }

    private static Object invoke(Object target, String name) { return invoke(target, name, new Class<?>[0]); }
    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) {
        if (target == null) return null;
        for (Class<?> current = target.getClass(); current != null; current = current.getSuperclass()) {
            try { java.lang.reflect.Method method = current.getDeclaredMethod(name, types); method.setAccessible(true); return method.invoke(target, args); }
            catch (NoSuchMethodException ignored) { }
            catch (Throwable ignored) { return null; }
        }
        return null;
    }

    private static String safeString(Object value) {
        try { return String.valueOf(value); } catch (Throwable ignored) { return "<unavailable>"; }
    }
}
