package com.example.flymestatusbarsizer.feature.ime;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import android.text.TextUtils;

import java.util.ArrayList;

public final class ImeToolbarSpec {
    static final String STOCK_CONTROL_BAR_BACK = "stock_back";
    private static final String[] ACTION_BUTTONS = {
            "paste", "undo", "delete", "select_all", "copy", "switch_ime", "welt_window"
    };
    private static final String[] ALL_BUTTONS = {
            "paste", "undo", "delete", "select_all", "copy", "switch_ime", "welt_window",
            STOCK_CONTROL_BAR_BACK
    };
    private static final String[] DEFAULT_BUTTONS = {
            "paste", "undo", "delete", "select_all", "copy", "switch_ime",
            STOCK_CONTROL_BAR_BACK
    };
    private static final int STOCK_CONTROL_BAR_SLOT_COUNT = 7;
    private static final String SLOT_EMPTY_TOKEN = "__empty__";

    private ImeToolbarSpec() {
    }

    public static int getButtonSlotCount() {
        return STOCK_CONTROL_BAR_SLOT_COUNT;
    }

    public static ArrayList<String> getAllButtons() {
        ArrayList<String> result = new ArrayList<>(ALL_BUTTONS.length);
        for (String button : ALL_BUTTONS) {
            result.add(button);
        }
        return result;
    }

    public static boolean isValidActionName(String action) {
        return isValidAction(action);
    }

    public static boolean isValidButtonName(String button) {
        return isValidAction(button) || STOCK_CONTROL_BAR_BACK.equals(button);
    }

    public static String getButtonLabel(String button) {
        if ("paste".equals(button)) {
            return I18n.get(R.string.hk_ime_btn_paste);
        }
        if ("undo".equals(button)) {
            return I18n.get(R.string.hk_ime_btn_undo);
        }
        if ("delete".equals(button)) {
            return I18n.get(R.string.hk_ime_btn_delete);
        }
        if ("select_all".equals(button)) {
            return I18n.get(R.string.hk_ime_btn_select_all);
        }
        if ("copy".equals(button)) {
            return I18n.get(R.string.hk_ime_btn_copy);
        }
        if ("switch_ime".equals(button)) {
            return I18n.get(R.string.hk_ime_btn_switch_ime);
        }
        if ("welt_window".equals(button)) {
            return I18n.get(R.string.hk_gesture_action_welt);
        }
        if (STOCK_CONTROL_BAR_BACK.equals(button)) {
            return I18n.get(R.string.hk_gesture_action_back);
        }
        return button;
    }

    public static int getButtonSpan(String button) {
        return 1;
    }

    public static boolean isTextContentAction(String action) {
        return false;
    }

    static boolean isBackButton(String button) {
        return STOCK_CONTROL_BAR_BACK.equals(button);
    }

    static ArrayList<String> resolveButtonSlots(FlymeStatusBarSizer.ImeConfigSnapshot config) {
        if (config == null) {
            return defaultButtonSlots();
        }
        return parseButtonSlots(config.imeControlBarButtonSlots);
    }

    public static ArrayList<String> resolveButtonSlots(String slotRaw) {
        if (TextUtils.isEmpty(slotRaw)) {
            return defaultButtonSlots();
        }
        return parseButtonSlots(slotRaw);
    }

    public static ArrayList<String> resolveTextSlots(String slotRaw) {
        return normalizeTextSlots(parseButtonSlots(slotRaw));
    }

    public static String removeLegacyVerificationCodeSlots(String raw) {
        if (TextUtils.isEmpty(raw)) {
            return raw;
        }
        StringBuilder filtered = new StringBuilder();
        String[] tokens = raw.split(",", -1);
        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                filtered.append(',');
            }
            String token = tokens[i];
            filtered.append("verification_code".equals(token.trim()) ? SLOT_EMPTY_TOKEN : token);
        }
        return filtered.toString();
    }

    public static String serializeButtonSlots(ArrayList<String> slots) {
        return serializeSlots(normalizeButtonSlots(slots));
    }

    public static String serializeTextSlots(ArrayList<String> slots) {
        return serializeSlots(normalizeTextSlots(slots));
    }

    private static String serializeSlots(ArrayList<String> normalized) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < normalized.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            String button = normalized.get(i);
            builder.append(TextUtils.isEmpty(button) ? SLOT_EMPTY_TOKEN : button);
        }
        return builder.toString();
    }

    private static ArrayList<String> parseButtonSlots(String raw) {
        ArrayList<String> result = emptySlotList();
        if (TextUtils.isEmpty(raw)) {
            return result;
        }
        String[] parts = raw.split(",", -1);
        int slotCount = Math.min(parts.length, result.size());
        for (int i = 0; i < slotCount; i++) {
            String token = parts[i] == null ? "" : parts[i].trim();
            if (TextUtils.isEmpty(token) || SLOT_EMPTY_TOKEN.equals(token)) {
                continue;
            }
            if (isValidButtonName(token) && !result.contains(token)) {
                result.set(i, token);
            }
        }
        return normalizeButtonSlots(result);
    }

    private static ArrayList<String> normalizeButtonSlots(ArrayList<String> slots) {
        ArrayList<String> normalized = emptySlotList();
        if (slots == null) {
            return normalized;
        }
        boolean[] occupied = new boolean[normalized.size()];
        int slotCount = Math.min(slots.size(), normalized.size());
        for (int i = 0; i < slotCount; i++) {
            String button = slots.get(i);
            int span = getButtonSpan(button);
            if (isValidButtonName(button)
                    && !normalized.contains(button)
                    && i + span <= normalized.size()
                    && canPlaceButton(occupied, i, span)) {
                normalized.set(i, button);
                for (int j = 0; j < span; j++) {
                    occupied[i + j] = true;
                }
            }
        }
        return normalized;
    }

    private static ArrayList<String> normalizeTextSlots(ArrayList<String> slots) {
        ArrayList<String> normalized = emptySlotList();
        if (slots == null) {
            return normalized;
        }
        boolean[] occupied = new boolean[normalized.size()];
        int slotCount = Math.min(slots.size(), normalized.size());
        for (int i = 0; i < slotCount; i++) {
            String action = slots.get(i);
            int span = getButtonSpan(action);
            if (isTextContentAction(action)
                    && !normalized.contains(action)
                    && i + span <= normalized.size()
                    && canPlaceButton(occupied, i, span)) {
                normalized.set(i, action);
                for (int j = 0; j < span; j++) {
                    occupied[i + j] = true;
                }
            }
        }
        return normalized;
    }

    private static ArrayList<String> defaultButtonSlots() {
        ArrayList<String> result = emptySlotList();
        for (int i = 0; i < DEFAULT_BUTTONS.length; i++) {
            result.set(i, DEFAULT_BUTTONS[i]);
        }
        return result;
    }

    private static ArrayList<String> emptySlotList() {
        ArrayList<String> result = new ArrayList<>(STOCK_CONTROL_BAR_SLOT_COUNT);
        for (int i = 0; i < STOCK_CONTROL_BAR_SLOT_COUNT; i++) {
            result.add(null);
        }
        return result;
    }

    private static boolean canPlaceButton(boolean[] occupied, int start, int span) {
        if (occupied == null || start < 0 || span <= 0 || start + span > occupied.length) {
            return false;
        }
        for (int i = 0; i < span; i++) {
            if (occupied[start + i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidAction(String action) {
        if (TextUtils.isEmpty(action)) {
            return false;
        }
        for (String candidate : ACTION_BUTTONS) {
            if (candidate.equals(action)) {
                return true;
            }
        }
        return false;
    }
}
