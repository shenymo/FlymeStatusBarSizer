package com.example.flymestatusbarsizer.feature.statusbar;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Slot names verified against Flyme's framework resources, not JADX's android.R names. */
public final class StatusBarIconVisibility {
    public enum Icon {
        BLUETOOTH(R.string.ed_vis_group_network, R.string.ed_vis_bluetooth_title, R.string.ed_vis_bluetooth_desc, "bluetooth"),
        VPN(R.string.ed_vis_group_network, R.string.ed_vis_vpn_title, R.string.ed_vis_vpn_desc, "vpn"),
        HD(R.string.ed_vis_group_network, R.string.ed_vis_hd_title, R.string.ed_vis_hd_desc, "volte_or_vowifi"),
        WIFI(R.string.ed_vis_group_network, R.string.ed_vis_wifi_title, R.string.ed_vis_wifi_desc, "wifi"),
        DUAL_WIFI(R.string.ed_vis_group_network, R.string.ed_vis_dual_wifi_title, R.string.ed_vis_dual_wifi_desc, "dual_wifi"),
        MOBILE(R.string.ed_vis_group_network, R.string.ed_vis_mobile_title, R.string.ed_vis_mobile_desc, "mobile"),
        NO_SIM(R.string.ed_vis_group_network, R.string.ed_vis_no_sim_title, R.string.ed_vis_no_sim_desc, "no_sims"),
        AIRPLANE(R.string.ed_vis_group_network, R.string.ed_vis_airplane_title, R.string.ed_vis_airplane_desc, "airplane"),
        HOTSPOT(R.string.ed_vis_group_network, R.string.ed_vis_hotspot_title, R.string.ed_vis_hotspot_desc, "hotspot"),
        ETHERNET(R.string.ed_vis_group_network, R.string.ed_vis_ethernet_title, R.string.ed_vis_ethernet_desc, "ethernet"),
        NFC(R.string.ed_vis_group_network, R.string.ed_vis_nfc_title, R.string.ed_vis_nfc_desc, "nfc"),
        ALARM(R.string.ed_vis_group_sound, R.string.ed_vis_alarm_title, R.string.ed_vis_alarm_desc, "alarm_clock"),
        MUTE(R.string.ed_vis_group_sound, R.string.ed_vis_mute_title, R.string.ed_vis_mute_desc, "mute"),
        VIBRATE(R.string.ed_vis_group_sound, R.string.ed_vis_vibrate_title, R.string.ed_vis_vibrate_desc, "volume"),
        ZEN(R.string.ed_vis_group_sound, R.string.ed_vis_zen_title, R.string.ed_vis_zen_desc, "zen"),
        HEADSET(R.string.ed_vis_group_sound, R.string.ed_vis_headset_title, R.string.ed_vis_headset_desc, "headset"),
        LOCATION(R.string.ed_vis_group_other, R.string.ed_vis_location_title, R.string.ed_vis_location_desc, "location"),
        MANAGED_PROFILE(R.string.ed_vis_group_other, R.string.ed_vis_managed_profile_title, R.string.ed_vis_managed_profile_desc, "managed_profile"),
        SENSORS_OFF(R.string.ed_vis_group_other, R.string.ed_vis_sensors_off_title, R.string.ed_vis_sensors_off_desc, "sensors_off"),
        CONNECTED_DISPLAY(R.string.ed_vis_group_other, R.string.ed_vis_connected_display_title, R.string.ed_vis_connected_display_desc, "connected_display"),
        ROTATE(R.string.ed_vis_group_other, R.string.ed_vis_rotate_title, R.string.ed_vis_rotate_desc, "rotate"),
        DATA_SAVER(R.string.ed_vis_group_other, R.string.ed_vis_data_saver_title, R.string.ed_vis_data_saver_desc, "data_saver"),
        CAST(R.string.ed_vis_group_other, R.string.ed_vis_cast_title, R.string.ed_vis_cast_desc, "cast"),
        TTY(R.string.ed_vis_group_other, R.string.ed_vis_tty_title, R.string.ed_vis_tty_desc, "tty");

        @StringRes
        public final int groupRes;
        @StringRes
        public final int titleRes;
        @StringRes
        public final int descriptionRes;
        public final String slot;
        public final String key;

        Icon(@StringRes int groupRes, @StringRes int titleRes, @StringRes int descriptionRes, String slot) {
            this.groupRes = groupRes;
            this.titleRes = titleRes;
            this.descriptionRes = descriptionRes;
            this.slot = slot;
            this.key = "status_bar_hide_" + slot;
        }

        public String group() {
            return I18n.get(groupRes);
        }

        public String title() {
            return I18n.get(titleRes);
        }

        public String description() {
            return I18n.get(descriptionRes);
        }
    }

    public static final List<Icon> ICONS = List.of(Icon.values());

    private StatusBarIconVisibility() {}

    public static String[] appendPreferenceKeys(String[] keys) {
        String[] result = Arrays.copyOf(keys, keys.length + ICONS.size());
        for (int i = 0; i < ICONS.size(); i++) result[keys.length + i] = ICONS.get(i).key;
        return result;
    }

    public static Set<String> readHiddenSlots(Predicate<String> selected) {
        Set<String> slots = new LinkedHashSet<>();
        for (Icon icon : ICONS) {
            if (selected.test(icon.key)) slots.add(icon.slot);
        }
        return Collections.unmodifiableSet(slots);
    }
}
