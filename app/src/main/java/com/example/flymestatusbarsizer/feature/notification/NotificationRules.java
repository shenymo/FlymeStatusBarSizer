package com.example.flymestatusbarsizer.feature.notification;

import android.app.Notification;
import android.content.Context;
import android.service.notification.StatusBarNotification;

import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class NotificationRules {
    public static final String KEY = "notification_visibility_rules";

    public enum Action { HIDE_ICON, BLOCK }

    public record Rule(Action action, String packageName, String channelId,
                       String titleKeyword, Integer notificationId, String tag, boolean enabled) {
        public Rule(Action action, String packageName, String channelId,
                    String titleKeyword, Integer notificationId, String tag) {
            this(action, packageName, channelId, titleKeyword, notificationId, tag, true);
        }

        public Rule withEnabled(boolean enabled) {
            return new Rule(action, packageName, channelId, titleKeyword, notificationId, tag, enabled);
        }

        public boolean isValid() {
            return action != null
                    && (packageName != null || channelId != null || titleKeyword != null
                        || notificationId != null || tag != null)
                    && isNonBlank(packageName) && isNonBlank(channelId) && isNonBlank(titleKeyword);
        }

        private static boolean isNonBlank(String value) {
            return value == null || !value.trim().isEmpty();
        }
    }

    record Identity(String packageName, int id, String tag) {
        static Identity of(StatusBarNotification sbn) {
            Object original = ReflectUtils.invokeNoArg(sbn, "getOrigPackageName");
            String pkg = original instanceof String name && !name.isEmpty()
                    ? name : sbn.getPackageName();
            return new Identity(pkg, sbn.getId(), sbn.getTag());
        }
    }

    private NotificationRules() {}

    public static List<Rule> load(Context context) {
        return parse(SettingsStore.readString(SettingsStore.prefs(context), KEY, ""), false);
    }

    public static void save(Context context, List<Rule> rules) {
        JSONArray json = new JSONArray();
        for (Rule rule : rules) {
            if (!rule.isValid()) continue;
            JSONObject item = new JSONObject();
            try {
                item.put("action", rule.action().name());
                item.put("package", rule.packageName());
                item.put("channel", rule.channelId());
                item.put("title", rule.titleKeyword());
                item.put("id", rule.notificationId());
                item.put("tag", rule.tag());
                item.put("enabled", rule.enabled());
            } catch (JSONException error) {
                throw new IllegalStateException(error);
            }
            json.put(item);
        }
        SettingsStore.prefs(context).edit().putString(KEY, json.toString()).apply();
        SettingsStore.notifyChanged(context);
    }

    public static List<Rule> parseEnabled(String value) {
        return parse(value, true);
    }

    private static List<Rule> parse(String value, boolean enabledOnly) {
        if (value.isEmpty()) return List.of();
        ArrayList<Rule> rules = new ArrayList<>();
        try {
            JSONArray json = new JSONArray(value);
            for (int i = 0; i < json.length(); i++) {
                JSONObject item = json.optJSONObject(i);
                if (item == null) continue;
                boolean enabled = item.optBoolean("enabled", true);
                if (enabledOnly && !enabled) continue;
                Action action = switch (item.optString("action")) {
                    case "HIDE_ICON" -> Action.HIDE_ICON;
                    case "BLOCK" -> Action.BLOCK;
                    default -> null;
                };
                Object id = item.opt("id");
                if (item.has("id") && !(id instanceof Integer)) continue;
                Rule rule = new Rule(action, item.optString("package", null),
                        item.optString("channel", null), item.optString("title", null),
                        (Integer) id, item.optString("tag", null), enabled);
                if (rule.isValid()) rules.add(rule);
            }
        } catch (JSONException ignored) {
            return List.of();
        }
        return List.copyOf(rules);
    }

    static Action match(List<Rule> rules, Identity identity, Notification notification) {
        if (rules.isEmpty() || notification == null) return null;
        Action action = null;
        String title = null;
        for (Rule rule : rules) {
            if (rule.packageName() != null && !rule.packageName().equals(identity.packageName())) continue;
            if (rule.channelId() != null && !rule.channelId().equals(notification.getChannelId())) continue;
            if (rule.notificationId() != null && rule.notificationId() != identity.id()) continue;
            if (rule.tag() != null && !rule.tag().equals(identity.tag() == null ? "" : identity.tag())) continue;
            if (rule.titleKeyword() != null) {
                if (title == null) {
                    CharSequence text = notification.extras == null ? null
                            : notification.extras.getCharSequence(Notification.EXTRA_TITLE);
                    title = text == null ? "" : text.toString().toLowerCase(Locale.ROOT);
                }
                if (!title.contains(rule.titleKeyword().toLowerCase(Locale.ROOT))) continue;
            }
            if (rule.action() == Action.BLOCK) return Action.BLOCK;
            action = Action.HIDE_ICON;
        }
        return action;
    }
}
