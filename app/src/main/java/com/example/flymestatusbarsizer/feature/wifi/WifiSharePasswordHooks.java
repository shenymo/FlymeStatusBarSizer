package com.example.flymestatusbarsizer.feature.wifi;

import android.app.KeyguardManager;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiConfiguration.KeyMgmt;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.os.UserHandle;
import android.os.UserManager;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.text.Layout;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.BitSet;

import io.github.libxposed.api.XposedInterface;

public final class WifiSharePasswordHooks {
    private static final String PACKAGE = "com.meizu.connectivitysettings";
    private static final String TAG = "WifiSharePasswordHooks";
    private static final String PASSWORD_KEY = "flyme_sizer_wifi_password";

    private final Field wifiConfig;
    private final Field wifiManager;
    private final Method getNetworkConfig;
    private final Field security;
    private final Field preSharedKey;
    private final SharingPolicy sharingPolicy;
    private final Constructor<? extends Preference> rowConstructor;
    private final Method setRowBackground;
    private final int rowBackgroundId;
    private final int passwordLabelId;

    private WifiSharePasswordHooks(ClassLoader loader, Class<?> settings,
            Class<? extends Preference> singleLine) throws ReflectiveOperationException {
        Class<?> config = Class.forName(PACKAGE + ".WifiNetworkConfig", false, loader);
        wifiConfig = field(settings, "mWifiConfig");
        wifiManager = field(settings, "mWifiManager");
        getNetworkConfig = config.getMethod("getWifiNetworkConfig", WifiManager.class,
                WifiConfiguration.class);
        security = field(config, "mSecurity");
        preSharedKey = field(config, "mPreSharedKey");
        sharingPolicy = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                ? null : new SharingPolicy(loader);
        rowConstructor = singleLine.getConstructor(Context.class);
        setRowBackground = singleLine.getMethod("setBackground", int.class);
        rowBackgroundId = Class.forName("com.meizu.colorthemes.R$drawable", false, loader)
                .getField("immersive_item_bkg_middle").getInt(null);
        passwordLabelId = Class.forName(PACKAGE + ".R$string", false, loader)
                .getField("wifi_password").getInt(null);
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> settings = Class.forName(PACKAGE + ".wifi.WifiInfoSettings", false, loader);
            Class<? extends Preference> singleLine = Class.forName(
                    PACKAGE + ".widget.SingleLinePreference", false, loader).asSubclass(Preference.class);
            Method onCreate = settings.getDeclaredMethod("onCreate", Bundle.class);
            Method updateConfig = settings.getDeclaredMethod("updateWifiConfiguration");
            Method onStop = settings.getSuperclass().getDeclaredMethod("onStop");
            Method onDestroyView = settings.getDeclaredMethod("onDestroyView");
            Method onBindView = singleLine.getDeclaredMethod("onBindView", View.class);
            WifiSharePasswordHooks binding = new WifiSharePasswordHooks(loader, settings, singleLine);

            module.intercept(onCreate, chain -> {
                Object result = chain.proceed();
                PreferenceScreen screen = ((PreferenceFragment) chain.getThisObject()).getPreferenceScreen();
                // Keep a slot between adjacent rows even when Flyme removes and re-adds them.
                for (int i = screen.getPreferenceCount() - 1; i >= 0; i--) {
                    screen.getPreference(i).setOrder(i * 2);
                }
                return result;
            });
            module.intercept(updateConfig, chain -> {
                Object result = chain.proceed();
                PreferenceFragment fragment = (PreferenceFragment) chain.getThisObject();
                if (fragment.isResumed()) {
                    try {
                        binding.updateRow(fragment);
                    } catch (ReflectiveOperationException | RuntimeException error) {
                        removeRow(fragment.getPreferenceScreen());
                        module.log(Log.WARN, TAG, "Unable to update the Wi-Fi password row", error);
                    }
                }
                return result;
            });
            XposedInterface.Hooker clearRow = chain -> {
                if (settings.isInstance(chain.getThisObject())) {
                    removeRow(((PreferenceFragment) chain.getThisObject()).getPreferenceScreen());
                }
                return chain.proceed();
            };
            module.intercept(onStop, clearRow);
            module.intercept(onDestroyView, clearRow);
            module.intercept(onBindView, chain -> {
                Object result = chain.proceed();
                Preference preference = (Preference) chain.getThisObject();
                if (PASSWORD_KEY.equals(preference.getKey())) {
                    wrapPassword((View) chain.getArgs().get(0));
                }
                return result;
            });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            module.log(Log.WARN, TAG, "Unable to install Wi-Fi password hooks", error);
        }
    }

    private void updateRow(PreferenceFragment fragment) throws ReflectiveOperationException {
        PreferenceScreen screen = fragment.getPreferenceScreen();
        Preference securityRow = screen.findPreference("wifi_security");
        if (securityRow == null) return;
        String password = findPassword(fragment);
        if (password == null) {
            removeRow(screen);
            return;
        }

        Preference row = screen.findPreference(PASSWORD_KEY);
        if (row != null) {
            row.setSummary(password);
            return;
        }
        row = rowConstructor.newInstance(screen.getContext());
        row.setKey(PASSWORD_KEY);
        row.setPersistent(false);
        row.setRecycleEnabled(false);
        row.setOrder(securityRow.getOrder() - 1);
        row.setTitle(passwordLabelId);
        row.setSummary(password);
        setRowBackground.invoke(row, rowBackgroundId);
        row.setOnPreferenceClickListener(clicked -> {
            copyPassword(clicked.getContext(), clicked.getTitle(), clicked.getSummary());
            return true;
        });
        screen.addPreference(row);
    }

    private String findPassword(PreferenceFragment fragment) throws ReflectiveOperationException {
        Context context = fragment.getContext();
        KeyguardManager keyguard = context.getSystemService(KeyguardManager.class);
        if (keyguard.isKeyguardLocked()
                || fragment.getActivity().getIntent().getBooleanExtra("from_key_guard", false)) {
            return null;
        }
        WifiConfiguration selected = (WifiConfiguration) wifiConfig.get(fragment);
        if (selected == null || selected.networkId < 0) return null;

        WifiManager manager = (WifiManager) wifiManager.get(fragment);
        for (WifiConfiguration saved : manager.getConfiguredNetworks()) {
            if (saved.networkId != selected.networkId || !TextUtils.equals(saved.SSID, selected.SSID)) {
                continue;
            }
            if (!hasPersonalPassword(saved) || (sharingPolicy != null && sharingPolicy.blocks(context, saved))) {
                return null;
            }
            Object config = getNetworkConfig.invoke(null, manager, saved);
            String password = (String) preSharedKey.get(config);
            return "nopass".equals(security.get(config)) || TextUtils.isEmpty(password)
                    || "*".equals(password) ? null : password;
        }
        return null;
    }

    private static boolean hasPersonalPassword(WifiConfiguration config) {
        BitSet keys = config.allowedKeyManagement;
        return keys.get(KeyMgmt.WPA_PSK) || keys.get(KeyMgmt.WPA2_PSK) || keys.get(KeyMgmt.SAE)
                || (keys.get(KeyMgmt.NONE) && config.wepKeys[0] != null);
    }

    private static void removeRow(PreferenceScreen screen) {
        Preference row = screen != null ? screen.findPreference(PASSWORD_KEY) : null;
        if (row != null) {
            row.setSummary(null);
            screen.removePreference(row);
        }
    }

    private static void wrapPassword(View view) {
        TextView title = view.findViewById(android.R.id.title);
        TextView summary = view.findViewById(android.R.id.summary);
        LinearLayout.LayoutParams titleParams = (LinearLayout.LayoutParams) title.getLayoutParams();
        titleParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
        titleParams.weight = 0f;
        title.setLayoutParams(titleParams);
        LinearLayout.LayoutParams summaryParams = (LinearLayout.LayoutParams) summary.getLayoutParams();
        summaryParams.width = 0;
        summaryParams.weight = 1f;
        summary.setLayoutParams(summaryParams);
        summary.setSingleLine(false);
        summary.setEllipsize(null);
        summary.setGravity(Gravity.END);
        summary.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        summary.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
    }

    private static void copyPassword(Context context, CharSequence label, CharSequence password) {
        ClipData clip = ClipData.newPlainText(label, password);
        PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
        clip.getDescription().setExtras(extras);
        context.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private record SharingPolicy(Field creatorUid, Field creatorName, Method hasRestriction,
            Method isAdmin) {
        SharingPolicy(ClassLoader loader) throws ReflectiveOperationException {
            this(field(WifiConfiguration.class, "creatorUid"),
                    field(WifiConfiguration.class, "creatorName"),
                    UserManager.class.getMethod("hasUserRestrictionForUser", String.class, UserHandle.class),
                    Class.forName(PACKAGE + ".utils.MzUtils", false, loader).getMethod(
                            "isDeviceOrProfileOwner", int.class, String.class, Context.class));
        }

        boolean blocks(Context context, WifiConfiguration config) throws ReflectiveOperationException {
            int uid = creatorUid.getInt(config);
            UserManager users = context.getSystemService(UserManager.class);
            return (boolean) hasRestriction.invoke(users, UserManager.DISALLOW_SHARING_ADMIN_CONFIGURED_WIFI,
                    UserHandle.getUserHandleForUid(uid))
                    && (boolean) isAdmin.invoke(null, uid, creatorName.get(config), context);
        }
    }
}
