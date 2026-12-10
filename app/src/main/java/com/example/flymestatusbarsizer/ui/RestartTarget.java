package com.example.flymestatusbarsizer.ui;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.Set;

/** Restart entries for the packages declared in META-INF/xposed/scope.list. */
public enum RestartTarget {
    SYSTEM_UI("com.android.systemui", R.string.core_restart_target_system_ui,
            R.string.core_restart_target_system_ui_summary),
    SHARE_RESOLVER("com.android.intentresolver", R.string.core_restart_target_share_resolver,
            R.string.core_restart_target_share_resolver_summary),
    GALLERY("com.meizu.media.gallery", R.string.core_restart_target_gallery,
            R.string.core_restart_target_gallery_summary),
    LAUNCHER("com.meizu.flyme.launcher", R.string.core_restart_target_launcher,
            R.string.core_restart_target_launcher_summary),
    ASSISTANT("com.meizu.assistant", R.string.core_restart_target_assistant,
            R.string.core_restart_target_assistant_summary),
    SYSTEM_UI_TOOLS("com.flyme.systemuitools", R.string.core_restart_target_system_ui_tools,
            R.string.core_restart_target_system_ui_tools_summary),
    PPS("com.meizu.pps", R.string.core_restart_target_pps,
            R.string.core_restart_target_pps_summary),
    PHONE_MANAGER("com.meizu.safe", R.string.core_restart_target_phone_manager,
            R.string.core_restart_target_phone_manager_summary),
    PACKAGE_INSTALLER("com.android.packageinstaller", R.string.core_restart_target_package_installer,
            R.string.core_restart_target_package_installer_summary),
    PHONE_SERVICE("com.android.phone", R.string.core_restart_target_phone_service,
            R.string.core_restart_target_phone_service_summary),
    CONNECTIVITY_SETTINGS("com.meizu.connectivitysettings", R.string.core_restart_target_connectivity_settings,
            R.string.core_restart_target_connectivity_settings_summary),
    CARLINK("com.upuphone.carlink", R.string.core_restart_target_carlink,
            R.string.core_restart_target_carlink_summary),
    AOSP_IME("com.android.inputmethod.latin", R.string.core_restart_target_aosp_ime,
            R.string.core_restart_target_ime_summary),
    GBOARD("com.google.android.inputmethod.latin", R.string.core_restart_target_gboard,
            R.string.core_restart_target_ime_summary),
    WECHAT_IME("com.tencent.wetype", R.string.core_restart_target_wechat_ime,
            R.string.core_restart_target_ime_summary),
    FLYME_IME("flyme.inputmethod", R.string.core_restart_target_flyme_ime,
            R.string.core_restart_target_ime_summary),
    FRAMEWORK("android", R.string.core_restart_target_framework,
            R.string.core_restart_target_framework_summary);

    public final String packageName;
    @StringRes
    private final int labelRes;
    @StringRes
    private final int summaryRes;

    RestartTarget(String packageName, @StringRes int labelRes, @StringRes int summaryRes) {
        this.packageName = packageName;
        this.labelRes = labelRes;
        this.summaryRes = summaryRes;
    }

    public String label() {
        return I18n.get(labelRes);
    }

    public String summary() {
        return I18n.get(summaryRes);
    }

    public boolean isInScope(Set<String> enabledScope) {
        if (enabledScope == null) {
            return false;
        }
        if (this == FRAMEWORK) {
            return enabledScope.contains("android") || enabledScope.contains("system");
        }
        return enabledScope.contains(packageName);
    }

    public String[] restartCommands() {
        return switch (this) {
            case SYSTEM_UI -> new String[]{
                    "killall " + packageName, "pkill -f " + packageName, "am crash " + packageName};
            case SHARE_RESOLVER, GALLERY, LAUNCHER, PACKAGE_INSTALLER, CONNECTIVITY_SETTINGS -> new String[]{
                    "am force-stop " + packageName, "pkill -f " + packageName, "killall " + packageName};
            // Keep bound services eligible for reconnection; force-stop removes their bindings.
            case ASSISTANT -> new String[]{"killall " + packageName, "pkill -f " + packageName};
            case SYSTEM_UI_TOOLS -> new String[]{
                    "pkill -f " + packageName, "killall " + packageName, "am crash " + packageName};
            case PPS -> new String[]{
                    "cmd package set-stopped-state " + packageName + " false",
                    "pkill -f " + packageName, "killall " + packageName};
            case PHONE_MANAGER, PHONE_SERVICE, CARLINK, AOSP_IME, GBOARD, WECHAT_IME, FLYME_IME -> new String[]{
                    "pkill -f '^" + packageName.replace(".", "[.]") + "(:[^[:space:]]+)?$'",
                    "killall " + packageName};
            case FRAMEWORK -> throw new IllegalStateException("Framework requires a separate device restart");
        };
    }

    public boolean stopOnFirstSuccess() {
        return this != PPS;
    }
}
