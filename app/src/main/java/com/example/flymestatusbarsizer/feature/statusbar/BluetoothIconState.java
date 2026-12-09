package com.example.flymestatusbarsizer.feature.statusbar;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

public enum BluetoothIconState {
    CONNECTED("connected", R.string.ed_bt_state_connected),
    BATTERY_0("battery_0", R.string.ed_bt_state_battery_0),
    BATTERY_1("battery_1", R.string.ed_bt_state_battery_1),
    BATTERY_2("battery_2", R.string.ed_bt_state_battery_2),
    BATTERY_3("battery_3", R.string.ed_bt_state_battery_3),
    BATTERY_4("battery_4", R.string.ed_bt_state_battery_4),
    BATTERY_5("battery_5", R.string.ed_bt_state_battery_5),
    BATTERY_6("battery_6", R.string.ed_bt_state_battery_6),
    BATTERY_7("battery_7", R.string.ed_bt_state_battery_7),
    BATTERY_8("battery_8", R.string.ed_bt_state_battery_8),
    BATTERY_9("battery_9", R.string.ed_bt_state_battery_9),
    DOWNLOAD("download", R.string.ed_bt_state_download),
    UPLOAD("upload", R.string.ed_bt_state_upload);

    public final String id;
    @StringRes
    public final int titleRes;

    BluetoothIconState(String id, @StringRes int titleRes) {
        this.id = id;
        this.titleRes = titleRes;
    }

    public String title() {
        return I18n.get(titleRes);
    }

    public static BluetoothIconState fromResourceName(String name) {
        for (BluetoothIconState state : values()) {
            String resource = state.isTransfer() ? "bt_status_" + state.id
                    : state == CONNECTED ? "stat_sys_data_bluetooth_connected"
                    : "stat_sys_data_bluetooth_" + state.id;
            if (resource.equals(name)) return state;
        }
        return null;
    }

    public boolean isTransfer() { return this == UPLOAD || this == DOWNLOAD; }
}
