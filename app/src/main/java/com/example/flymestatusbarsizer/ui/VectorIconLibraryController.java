package com.example.flymestatusbarsizer.ui;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconLibrary;
import com.example.flymestatusbarsizer.feature.battery.BatteryIconPack;
import com.example.flymestatusbarsizer.feature.signal.SignalIconLibrary;
import com.example.flymestatusbarsizer.feature.signal.SignalIconPack;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconLibrary;
import com.example.flymestatusbarsizer.feature.wifi.WifiIconPack;
import com.example.flymestatusbarsizer.feature.statusbar.BluetoothIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.BluetoothIconState;
import com.example.flymestatusbarsizer.feature.statusbar.RingerIconLibrary;
import com.example.flymestatusbarsizer.feature.statusbar.RingerVectorXml;
import com.example.flymestatusbarsizer.util.I18n;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class VectorIconLibraryController {
    private final MainActivity activity;
    private final String xml;
    private final RingerVectorXml vector;
    private final Runnable onSaved;

    private VectorIconLibraryController(MainActivity activity, String xml, RingerVectorXml vector,
            Runnable onSaved) {
        this.activity = activity;
        this.xml = xml;
        this.vector = vector;
        this.onSaved = onSaved;
    }

    public static void addSettingsRow(MainActivity activity, LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(activity.dp(60));
        LinearLayout labels = new LinearLayout(activity);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(activity, I18n.get(R.string.ed_vec_editor_title), 15);
        labels.addView(title);
        TextView subtitle = text(activity, I18n.get(R.string.ed_vec_editor_subtitle), 12);
        subtitle.setTextColor(activity.subtextColor());
        labels.addView(subtitle);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = text(activity, "›", 25);
        arrow.setTextColor(activity.subtextColor());
        row.addView(arrow, new LinearLayout.LayoutParams(activity.dp(32), -2));
        activity.setTapClickListener(row, v -> new VectorDrawableEditor(activity).showImport(
                (xml, vector, onSaved) -> new VectorIconLibraryController(activity, xml, vector, onSaved)
                        .showSaveDialog()));
        parent.addView(row);
    }

    private void showSaveDialog() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(activity.dp(20), activity.dp(8), activity.dp(20), 0);
        RadioGroup target = new RadioGroup(activity);
        RadioButton vibrate = radio(I18n.get(R.string.ed_vec_lib_vibrate), 1);
        RadioButton silent = radio(I18n.get(R.string.ed_vec_lib_silent), 2);
        RadioButton battery = radio(I18n.get(R.string.ed_vec_lib_battery), 3);
        RadioButton bluetooth = radio(I18n.get(R.string.ed_bt_pack_title), 4);
        RadioButton alarm = radio(I18n.get(R.string.ed_vec_lib_alarm), 5);
        RadioButton signal = radio(I18n.get(R.string.ed_vec_lib_signal), 6);
        RadioButton wifi = radio(I18n.get(R.string.ed_vec_lib_wifi), 7);
        target.addView(vibrate); target.addView(silent); target.addView(battery);
        target.addView(bluetooth); target.addView(alarm); target.addView(signal);
        target.addView(wifi); target.check(1);
        content.addView(target);
        RadioGroup mode = new RadioGroup(activity);
        RadioButton create = radio(I18n.get(R.string.ed_new_icon_title), 10);
        RadioButton replace = radio(I18n.get(R.string.ed_vec_overwrite_existing), 11);
        mode.addView(create); mode.addView(replace); mode.check(10);
        content.addView(mode);
        EditText name = new EditText(activity);
        name.setHint(I18n.get(R.string.ed_icon_name_hint));
        name.setContentDescription(I18n.get(R.string.ed_icon_name_hint));
        name.setTextColor(activity.textColor());
        name.setHintTextColor(activity.subtextColor());
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        name.setText(I18n.get(R.string.ed_custom_vector_icon));
        content.addView(name);
        Spinner entrySpinner = spinner(new String[]{I18n.get(R.string.ed_vec_new_entry)});
        Spinner layerSpinner = spinner(new String[]{
                I18n.get(R.string.ed_bat_layer_shell),
                I18n.get(R.string.ed_bat_layer_fill),
                I18n.get(R.string.ed_bat_layer_background),
                I18n.get(R.string.ed_bat_layer_charging),
                I18n.get(R.string.ed_bat_layer_quick_charging)
        });
        content.addView(entrySpinner);
        content.addView(layerSpinner);
        layerSpinner.setVisibility(View.GONE);
        List<RingerIconLibrary.Entry> ringerEntries = new ArrayList<>();
        List<BatteryIconLibrary.Entry> batteryEntries = new ArrayList<>();
        List<BluetoothIconLibrary.Pack> bluetoothPacks = new ArrayList<>();
        List<SignalIconLibrary.Entry> signalPacks = new ArrayList<>();
        List<SignalIconPack.Slot> signalSlots = new ArrayList<>();
        List<WifiIconLibrary.Entry> wifiPacks = new ArrayList<>();
        List<WifiIconPack.Slot> wifiSlots = new ArrayList<>();
        String[] states = new String[BluetoothIconState.values().length];
        for (BluetoothIconState state : BluetoothIconState.values()) states[state.ordinal()] = state.title();
        Spinner bluetoothState = spinner(states);
        content.addView(bluetoothState);
        Spinner signalSlotSpinner = spinner(new String[]{});
        content.addView(signalSlotSpinner);
        Spinner wifiSlotSpinner = spinner(new String[]{});
        content.addView(wifiSlotSpinner);
        TextView addBluetoothPack = text(activity, I18n.get(R.string.ed_add_icon_pack), 14);
        addBluetoothPack.setGravity(Gravity.CENTER);
        addBluetoothPack.setMinHeight(activity.dp(48));
        addBluetoothPack.setTextColor(activity.primaryColor());
        content.addView(addBluetoothPack);
        Runnable refreshSignalSlots = () -> {
            signalSlots.clear();
            ArrayList<String> slotLabels = new ArrayList<>();
            if (!signalPacks.isEmpty()) {
                int pos = Math.max(0, Math.min(entrySpinner.getSelectedItemPosition(), signalPacks.size() - 1));
                SignalIconPack pack = signalPacks.get(pos).pack();
                if (pack != null) {
                    for (SignalIconPack.Slot slot : SignalIconPack.Slot.forMode(pack.mode)) {
                        signalSlots.add(slot);
                        slotLabels.add(slot.title());
                    }
                }
            }
            if (slotLabels.isEmpty()) slotLabels.add(I18n.get(R.string.ed_add_pack_first));
            setSpinnerItems(signalSlotSpinner, slotLabels);
        };
        Runnable refreshWifiSlots = () -> {
            wifiSlots.clear();
            ArrayList<String> slotLabels = new ArrayList<>();
            if (!wifiPacks.isEmpty()) {
                int pos = Math.max(0, Math.min(entrySpinner.getSelectedItemPosition(), wifiPacks.size() - 1));
                WifiIconPack pack = wifiPacks.get(pos).pack();
                if (pack != null) {
                    for (WifiIconPack.Slot slot : WifiIconPack.Slot.forMode(pack.mode)) {
                        wifiSlots.add(slot);
                        slotLabels.add(slot.title());
                    }
                }
            }
            if (slotLabels.isEmpty()) slotLabels.add(I18n.get(R.string.ed_add_pack_first));
            setSpinnerItems(wifiSlotSpinner, slotLabels);
        };
        Runnable refreshOptions = () -> {
            boolean isBattery = target.getCheckedRadioButtonId() == 3;
            boolean isBluetooth = target.getCheckedRadioButtonId() == 4;
            boolean isAlarm = target.getCheckedRadioButtonId() == 5;
            boolean isSignal = target.getCheckedRadioButtonId() == 6;
            boolean isWifi = target.getCheckedRadioButtonId() == 7;
            boolean isPackOnly = isBluetooth || isSignal || isWifi;
            layerSpinner.setVisibility(isBattery ? View.VISIBLE : View.GONE);
            bluetoothState.setVisibility(isBluetooth ? View.VISIBLE : View.GONE);
            signalSlotSpinner.setVisibility(isSignal ? View.VISIBLE : View.GONE);
            wifiSlotSpinner.setVisibility(isWifi ? View.VISIBLE : View.GONE);
            mode.setVisibility(isPackOnly ? View.GONE : View.VISIBLE);
            name.setVisibility(isPackOnly ? View.GONE : View.VISIBLE);
            entrySpinner.setVisibility(isBattery || isPackOnly || mode.getCheckedRadioButtonId() == 11
                    ? View.VISIBLE : View.GONE);
            ArrayList<String> labels = new ArrayList<>();
            if (isBattery) {
                batteryEntries.clear();
                for (BatteryIconLibrary.Entry item : BatteryIconLibrary.load(activity.prefs()).entries) {
                    batteryEntries.add(item); labels.add(item.displayName());
                }
            } else if (isBluetooth) {
                bluetoothPacks.clear();
                for (BluetoothIconLibrary.Pack pack : BluetoothIconLibrary.load(activity.prefs(), activity).packs()) {
                    if (!pack.builtIn()) {
                        bluetoothPacks.add(pack); labels.add(pack.displayName());
                    }
                }
            } else if (isSignal) {
                signalPacks.clear();
                for (SignalIconLibrary.Entry item : SignalIconLibrary.load(activity.prefs()).entries) {
                    if (!item.builtIn() && item.pack() != null) {
                        signalPacks.add(item); labels.add(item.displayName());
                    }
                }
            } else if (isWifi) {
                wifiPacks.clear();
                for (WifiIconLibrary.Entry item : WifiIconLibrary.load(activity.prefs()).entries) {
                    if (!item.builtIn() && item.pack() != null) {
                        wifiPacks.add(item); labels.add(item.displayName());
                    }
                }
            } else {
                ringerEntries.clear();
                RingerIconLibrary.Target ringerTarget = target.getCheckedRadioButtonId() == 2
                        ? RingerIconLibrary.Target.SILENT
                        : isAlarm ? RingerIconLibrary.Target.ALARM : RingerIconLibrary.Target.VIBRATE;
                for (RingerIconLibrary.Entry item : RingerIconLibrary.load(activity.prefs(), ringerTarget).entries) {
                    if (!item.id().startsWith("builtin:") && item.vector() != null) {
                        ringerEntries.add(item); labels.add(item.name());
                    }
                }
            }
            addBluetoothPack.setVisibility((isBluetooth && bluetoothPacks.isEmpty())
                    || (isSignal && signalPacks.isEmpty())
                    || (isWifi && wifiPacks.isEmpty()) ? View.VISIBLE : View.GONE);
            boolean hasEntries = !labels.isEmpty();
            if (!hasEntries) labels.add(isPackOnly ? I18n.get(R.string.ed_add_pack_first)
                    : isBattery ? I18n.get(R.string.ed_select_bat_pack) : I18n.get(R.string.ed_no_overwrite_icon));
            setSpinnerItems(entrySpinner, labels);
            if (isSignal) refreshSignalSlots.run();
            if (isWifi) refreshWifiSlots.run();
            replace.setEnabled(isBluetooth ? !bluetoothPacks.isEmpty()
                    : isSignal ? !signalPacks.isEmpty()
                    : isWifi ? !wifiPacks.isEmpty() : hasEntries);
            if (!replace.isEnabled() && mode.getCheckedRadioButtonId() == 11) mode.check(10);
        };
        entrySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (target.getCheckedRadioButtonId() == 6) refreshSignalSlots.run();
                else if (target.getCheckedRadioButtonId() == 7) refreshWifiSlots.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        activity.setTapClickListener(addBluetoothPack, v -> {
            if (target.getCheckedRadioButtonId() == 6) {
                SignalIconLibraryEditor.createPack(activity, created -> {
                    refreshOptions.run();
                    for (int i = 0; i < signalPacks.size(); i++) {
                        if (signalPacks.get(i).id().equals(created.id())) entrySpinner.setSelection(i);
                    }
                });
            } else if (target.getCheckedRadioButtonId() == 7) {
                WifiIconLibraryEditor.createPack(activity, created -> {
                    refreshOptions.run();
                    for (int i = 0; i < wifiPacks.size(); i++) {
                        if (wifiPacks.get(i).id().equals(created.id())) entrySpinner.setSelection(i);
                    }
                });
            } else {
                BluetoothIconLibraryEditor.createPack(activity, pack -> {
                    refreshOptions.run();
                    for (int i = 0; i < bluetoothPacks.size(); i++) {
                        if (bluetoothPacks.get(i).id().equals(pack.id())) entrySpinner.setSelection(i);
                    }
                });
            }
        });
        target.setOnCheckedChangeListener((group, checkedId) -> refreshOptions.run());
        mode.setOnCheckedChangeListener((group, checkedId) -> refreshOptions.run());
        refreshOptions.run();
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_save_to_icon_library))
                .setView(content).setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                .setPositiveButton(I18n.get(R.string.core_action_save), null).create();
        showAlert(dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> saveDocument(
                dialog, target, mode, name, entrySpinner, layerSpinner, ringerEntries,
                batteryEntries, bluetoothPacks, bluetoothState, signalPacks, signalSlots,
                signalSlotSpinner, wifiPacks, wifiSlots, wifiSlotSpinner, false));
    }

    private void saveDocument(AlertDialog dialog, RadioGroup target, RadioGroup mode, EditText name,
            Spinner entrySpinner, Spinner layerSpinner, List<RingerIconLibrary.Entry> ringerEntries,
            List<BatteryIconLibrary.Entry> batteryEntries,
            List<BluetoothIconLibrary.Pack> bluetoothPacks, Spinner bluetoothState,
            List<SignalIconLibrary.Entry> signalPacks, List<SignalIconPack.Slot> signalSlots,
            Spinner signalSlotSpinner,
            List<WifiIconLibrary.Entry> wifiPacks, List<WifiIconPack.Slot> wifiSlots,
            Spinner wifiSlotSpinner, boolean confirmed) {
        String title = name.getText().toString().trim();
        boolean isBluetooth = target.getCheckedRadioButtonId() == 4;
        boolean isSignal = target.getCheckedRadioButtonId() == 6;
        boolean isWifi = target.getCheckedRadioButtonId() == 7;
        boolean isPackOnly = isBluetooth || isSignal || isWifi;
        if (!isPackOnly && title.isEmpty()) { name.setError(I18n.get(R.string.ed_enter_icon_name)); return; }
        if (isBluetooth && bluetoothPacks.isEmpty()) { activity.showToast(I18n.get(R.string.ed_add_pack_first)); return; }
        if (isSignal && (signalPacks.isEmpty() || signalSlots.isEmpty())) {
            activity.showToast(I18n.get(R.string.ed_add_pack_first));
            return;
        }
        if (isWifi && (wifiPacks.isEmpty() || wifiSlots.isEmpty())) {
            activity.showToast(I18n.get(R.string.ed_add_pack_first));
            return;
        }
        boolean replacing = isPackOnly || mode.getCheckedRadioButtonId() == 11;
        if (replacing && !confirmed) {
            String message;
            if (isBluetooth) {
                message = I18n.get(R.string.ed_bt_overwrite_msg,
                        bluetoothPacks.get(entrySpinner.getSelectedItemPosition()).displayName(),
                        BluetoothIconState.values()[bluetoothState.getSelectedItemPosition()].title());
            } else if (isSignal) {
                int packPos = Math.max(0, Math.min(entrySpinner.getSelectedItemPosition(), signalPacks.size() - 1));
                int slotPos = Math.max(0, Math.min(signalSlotSpinner.getSelectedItemPosition(), signalSlots.size() - 1));
                message = I18n.get(R.string.ed_sig_overwrite_msg,
                        signalPacks.get(packPos).displayName(),
                        signalSlots.get(slotPos).title());
            } else if (isWifi) {
                int packPos = Math.max(0, Math.min(entrySpinner.getSelectedItemPosition(), wifiPacks.size() - 1));
                int slotPos = Math.max(0, Math.min(wifiSlotSpinner.getSelectedItemPosition(), wifiSlots.size() - 1));
                message = I18n.get(R.string.ed_wifi_overwrite_msg,
                        wifiPacks.get(packPos).displayName(),
                        wifiSlots.get(slotPos).title());
            } else {
                message = I18n.get(R.string.ed_overwrite_icon_msg);
            }
            AlertDialog confirm = new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_confirm_overwrite_title))
                    .setMessage(message)
                    .setNegativeButton(I18n.get(R.string.core_action_cancel), null)
                    .setPositiveButton(I18n.get(R.string.ed_overwrite), (d, which) -> saveDocument(dialog, target, mode, name,
                            entrySpinner, layerSpinner, ringerEntries, batteryEntries,
                            bluetoothPacks, bluetoothState, signalPacks, signalSlots,
                            signalSlotSpinner, wifiPacks, wifiSlots, wifiSlotSpinner, true)).create();
            showAlert(confirm);
            return;
        }
        try {
            if (target.getCheckedRadioButtonId() == 3) {
                BatteryIconLibrary library = BatteryIconLibrary.load(activity.prefs());
                int position = Math.max(0, entrySpinner.getSelectedItemPosition());
                BatteryIconLibrary.Entry base = batteryEntries.isEmpty()
                        ? library.selectedEntry() : batteryEntries.get(Math.min(position, batteryEntries.size() - 1));
                String[] keys = {"shellXml", "fillXml", "backgroundXml", "chargingXml", "quickChargingXml"};
                JSONObject object = new JSONObject(base.pack().json).put("name", title)
                        .put(keys[Math.max(0, layerSpinner.getSelectedItemPosition())], xml);
                BatteryIconPack pack = BatteryIconPack.parse(object.toString());
                ensureBatteryName(library, title, replacing ? base.id() : "");
                ArrayList<BatteryIconLibrary.Entry> entries = new ArrayList<>(library.entries);
                String id = replacing ? base.id() : UUID.randomUUID().toString();
                entries.removeIf(item -> item.id().equals(id));
                entries.add(new BatteryIconLibrary.Entry(id, pack));
                persistBattery(new BatteryIconLibrary(entries, library.selected));
            } else if (isBluetooth) {
                BluetoothIconLibrary library = BluetoothIconLibrary.load(activity.prefs(), activity);
                BluetoothIconLibrary.Pack pack = library.pack(bluetoothPacks.get(entrySpinner.getSelectedItemPosition()).id());
                BluetoothIconState state = BluetoothIconState.values()[bluetoothState.getSelectedItemPosition()];
                activity.prefs().edit().putString(SettingsStore.KEY_STATUS_BAR_BLUETOOTH_ICON_PACKS,
                        library.withPack(pack.withIcon(state, new BluetoothIconLibrary.Icon(xml, vector))).encode()).apply();
                SettingsStore.notifyChanged(activity);
            } else if (isSignal) {
                SignalIconLibrary library = SignalIconLibrary.load(activity.prefs());
                int packPos = Math.max(0, Math.min(entrySpinner.getSelectedItemPosition(), signalPacks.size() - 1));
                int slotPos = Math.max(0, Math.min(signalSlotSpinner.getSelectedItemPosition(), signalSlots.size() - 1));
                String packId = signalPacks.get(packPos).id();
                activity.prefs().edit().putString(SettingsStore.KEY_SIGNAL_ICON_LIBRARY,
                        library.withUpdatedSlot(packId, signalSlots.get(slotPos), xml).encode()).apply();
                SettingsStore.notifyChanged(activity);
            } else if (isWifi) {
                WifiIconLibrary library = WifiIconLibrary.load(activity.prefs());
                int packPos = Math.max(0, Math.min(entrySpinner.getSelectedItemPosition(), wifiPacks.size() - 1));
                int slotPos = Math.max(0, Math.min(wifiSlotSpinner.getSelectedItemPosition(), wifiSlots.size() - 1));
                String packId = wifiPacks.get(packPos).id();
                activity.prefs().edit().putString(SettingsStore.KEY_WIFI_ICON_LIBRARY,
                        library.withUpdatedSlot(packId, wifiSlots.get(slotPos), xml).encode()).apply();
                SettingsStore.notifyChanged(activity);
            } else {
                RingerIconLibrary.Target ringerTarget = target.getCheckedRadioButtonId() == 2
                        ? RingerIconLibrary.Target.SILENT
                        : target.getCheckedRadioButtonId() == 5
                        ? RingerIconLibrary.Target.ALARM : RingerIconLibrary.Target.VIBRATE;
                RingerIconLibrary library = RingerIconLibrary.load(activity.prefs(), ringerTarget);
                RingerIconLibrary.Entry base = null;
                if (replacing && !ringerEntries.isEmpty()) {
                    base = ringerEntries.get(Math.min(entrySpinner.getSelectedItemPosition(), ringerEntries.size() - 1));
                }
                ensureRingerName(library, title, base == null ? "" : base.id());
                String id = base == null ? UUID.randomUUID().toString() : base.id();
                RingerIconLibrary.Entry saved = new RingerIconLibrary.Entry(id, title, xml, vector, null);
                ArrayList<RingerIconLibrary.Entry> entries = new ArrayList<>(library.entries);
                if (base != null) entries.set(entries.indexOf(base), saved); else entries.add(1, saved);
                activity.prefs().edit().putString(RingerIconLibrary.key(ringerTarget),
                        new RingerIconLibrary(entries, library.selected).encode()).apply();
                SettingsStore.notifyChanged(activity);
            }
            dialog.dismiss();
            onSaved.run();
            activity.showToast(isPackOnly ? I18n.get(R.string.ed_saved_to_pack) : I18n.get(R.string.ed_saved_to_library));
        } catch (IllegalArgumentException | JSONException error) {
            if (isPackOnly) activity.showToast(error.getMessage());
            else name.setError(error.getMessage());
        }
    }

    private void persistBattery(BatteryIconLibrary library) {
        activity.prefs().edit().putString(SettingsStore.KEY_BATTERY_ICON_LIBRARY, library.encode()).apply();
        SettingsStore.notifyChanged(activity);
    }

    private void ensureRingerName(RingerIconLibrary library, String name, String ownId) {
        if (library.hasCustomName(name, ownId)) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_icon_name_exists));
        }
    }

    private void ensureBatteryName(BatteryIconLibrary library, String name, String ownId) {
        if (library.hasCustomName(name, ownId)) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_pack_name_exists_choose_another));
        }
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(activity);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    private void setSpinnerItems(Spinner spinner, List<String> values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private RadioButton radio(String label, int id) {
        RadioButton button = new RadioButton(activity);
        button.setId(id);
        button.setText(label);
        button.setTextColor(activity.textColor());
        return button;
    }

    private static TextView text(MainActivity activity, String value, int size) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(activity.textColor());
        return view;
    }

    private void showAlert(AlertDialog dialog) {
        dialog.show();
        activity.styleDialog(dialog);
        activity.attachDialogButtonHaptics(dialog);
    }
}
