package com.example.flymestatusbarsizer.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.LocaleList;
import android.util.Log;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.BuildConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;

import java.util.Locale;

/**
 * Unified localization helper usable from both the module settings app and hooked host processes.
 */
public final class I18n {
    private static final String TAG = "FlymeStatusBarSizer";
    private static final Object LOCK = new Object();

    private static volatile Context moduleBaseContext;
    private static volatile String languageOverride = SettingsStore.DEFAULT_APP_LANGUAGE;
    private static volatile Context cachedLocalizedContext;
    private static volatile String cachedKey;

    private I18n() {
    }

    public static Context wrapContext(Context base) {
        if (base == null) {
            return null;
        }
        String language = SettingsStore.DEFAULT_APP_LANGUAGE;
        try {
            SharedPreferences prefs = base.getSharedPreferences(SettingsStore.PREFS, Context.MODE_PRIVATE);
            language = SettingsStore.normalizeAppLanguage(
                    SettingsStore.readString(prefs, SettingsStore.KEY_APP_LANGUAGE, SettingsStore.DEFAULT_APP_LANGUAGE));
        } catch (Throwable ignored) {
        }
        setLanguageOverride(language);
        Locale targetLocale = resolveTargetLocale(base, language);
        if (targetLocale == null) {
            return base;
        }
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocales(new LocaleList(targetLocale));
        return base.createConfigurationContext(config);
    }

    public static void initApp(Context context, String language) {
        if (context != null) {
            Context app = context.getApplicationContext();
            moduleBaseContext = app != null ? app : context;
        }
        if (language != null) {
            setLanguageOverride(language);
        }
        invalidateCache();
    }

    public static void initHost(Context hostContext) {
        if (hostContext == null) {
            return;
        }
        ensureModuleBaseContext(hostContext);
    }

    public static void setLanguageOverride(String language) {
        String normalized = SettingsStore.normalizeAppLanguage(language);
        if (!normalized.equals(languageOverride)) {
            languageOverride = normalized;
            invalidateCache();
        }
    }

    public static String getLanguageOverride() {
        return languageOverride;
    }

    public static boolean isChinese() {
        return isChinese(null);
    }

    public static boolean isChinese(Context context) {
        String override = languageOverride;
        if (SettingsStore.APP_LANGUAGE_ZH_CN.equals(override)) {
            return true;
        }
        if (SettingsStore.APP_LANGUAGE_EN.equals(override)) {
            return false;
        }
        Locale locale = getSystemLocale(context);
        return locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
    }

    public static Locale getEffectiveLocale(Context context) {
        String override = languageOverride;
        if (SettingsStore.APP_LANGUAGE_ZH_CN.equals(override)) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        if (SettingsStore.APP_LANGUAGE_EN.equals(override)) {
            return Locale.ENGLISH;
        }
        Locale sys = getSystemLocale(context);
        if (sys != null && "zh".equalsIgnoreCase(sys.getLanguage())) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        return sys != null ? sys : Locale.ENGLISH;
    }

    public static String get(@StringRes int resId) {
        return get((Context) null, resId);
    }

    public static String get(@StringRes int resId, Object... args) {
        return get((Context) null, resId, args);
    }

    public static String get(Context context, @StringRes int resId) {
        Context localized = resolveLocalizedContext(context);
        if (localized == null) {
            return "";
        }
        try {
            return localized.getString(resId);
        } catch (Throwable t) {
            Log.w(TAG, "Failed to resolve string resId=" + resId, t);
            return "";
        }
    }

    public static String get(Context context, @StringRes int resId, Object... args) {
        Context localized = resolveLocalizedContext(context);
        if (localized == null) {
            return "";
        }
        try {
            return localized.getString(resId, args);
        } catch (Throwable t) {
            Log.w(TAG, "Failed to format string resId=" + resId, t);
            try {
                return localized.getString(resId);
            } catch (Throwable ignored) {
                return "";
            }
        }
    }

    private static Context resolveLocalizedContext(Context hintContext) {
        Context base = ensureModuleBaseContext(hintContext);
        if (base == null) {
            return null;
        }
        String override = languageOverride;
        Locale sysLocale = getSystemLocale(hintContext != null ? hintContext : base);
        String key = override + "|" + (sysLocale != null ? sysLocale.toLanguageTag() : "");
        Context cached = cachedLocalizedContext;
        if (cached != null && key.equals(cachedKey)) {
            return cached;
        }
        synchronized (LOCK) {
            if (cachedLocalizedContext != null && key.equals(cachedKey)) {
                return cachedLocalizedContext;
            }
            Locale target = resolveTargetLocale(hintContext != null ? hintContext : base, override);
            Context result;
            if (target != null) {
                Configuration config = new Configuration(base.getResources().getConfiguration());
                config.setLocales(new LocaleList(target));
                result = base.createConfigurationContext(config);
            } else {
                result = base;
            }
            cachedLocalizedContext = result;
            cachedKey = key;
            return result;
        }
    }

    private static Context ensureModuleBaseContext(Context hintContext) {
        Context base = moduleBaseContext;
        if (base != null) {
            return base;
        }
        if (hintContext == null) {
            return null;
        }
        synchronized (LOCK) {
            if (moduleBaseContext != null) {
                return moduleBaseContext;
            }
            try {
                if (BuildConfig.APPLICATION_ID.equals(hintContext.getPackageName())) {
                    Context app = hintContext.getApplicationContext();
                    moduleBaseContext = app != null ? app : hintContext;
                } else {
                    Context app = hintContext.getApplicationContext();
                    Context source = app != null ? app : hintContext;
                    moduleBaseContext = source.createPackageContext(
                            BuildConfig.APPLICATION_ID, Context.CONTEXT_IGNORE_SECURITY);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Failed to create module package context for I18n", t);
            }
            return moduleBaseContext;
        }
    }

    private static Locale resolveTargetLocale(Context context, String override) {
        if (SettingsStore.APP_LANGUAGE_ZH_CN.equals(override)) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        if (SettingsStore.APP_LANGUAGE_EN.equals(override)) {
            return Locale.ENGLISH;
        }
        // System mode: map any Chinese locale (e.g. zh-Hans, zh-SG) to zh-CN so values-zh-rCN is matched cleanly.
        Locale sys = getSystemLocale(context);
        if (sys != null && "zh".equalsIgnoreCase(sys.getLanguage())) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        return Locale.ENGLISH;
    }

    private static Locale getSystemLocale(Context context) {
        try {
            Resources sysRes = Resources.getSystem();
            if (sysRes != null) {
                LocaleList locales = sysRes.getConfiguration().getLocales();
                if (!locales.isEmpty()) {
                    return locales.get(0);
                }
            }
        } catch (Throwable ignored) {
        }
        if (context != null) {
            try {
                LocaleList locales = context.getResources().getConfiguration().getLocales();
                if (!locales.isEmpty()) {
                    return locales.get(0);
                }
            } catch (Throwable ignored) {
            }
        }
        return Locale.getDefault();
    }

    private static void invalidateCache() {
        cachedLocalizedContext = null;
        cachedKey = null;
    }
}
