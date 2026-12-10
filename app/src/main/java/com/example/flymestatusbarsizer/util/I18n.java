package com.example.flymestatusbarsizer.util;

import android.app.LocaleManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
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
    private static volatile LocalizedContext cachedLocalizedContext;
    private static volatile SystemLocale cachedSystemLocale;

    private record LocalizedContext(Locale locale, Context context) { }

    private record SystemLocale(LocaleList resourceLocales, Locale locale) { }

    private I18n() {
    }

    public static Context wrapContext(Context base) {
        Context app = base.getApplicationContext();
        Context source = app != null ? app : base;
        updateLanguage(SettingsStore.prefs(source));
        moduleBaseContext = source;
        cachedSystemLocale = null;
        return withLocale(base, getEffectiveLocale(base));
    }

    public static void initHost(Context hostContext) {
        if (hostContext == null) {
            return;
        }
        ensureModuleBaseContext(hostContext);
    }

    public static void updateLanguage(SharedPreferences prefs) {
        languageOverride = SettingsStore.readAppLanguage(prefs);
    }

    public static Locale getEffectiveLocale(Context context) {
        String override = languageOverride;
        if (SettingsStore.APP_LANGUAGE_ZH_CN.equals(override)) {
            return Locale.SIMPLIFIED_CHINESE;
        }
        if (SettingsStore.APP_LANGUAGE_EN.equals(override)) {
            return Locale.ENGLISH;
        }
        return getSystemLocale(context != null ? context : moduleBaseContext);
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
        Locale locale = getEffectiveLocale(hintContext != null ? hintContext : base);
        LocalizedContext cached = cachedLocalizedContext;
        if (cached != null && locale.equals(cached.locale())) {
            return cached.context();
        }
        synchronized (LOCK) {
            cached = cachedLocalizedContext;
            if (cached == null || !locale.equals(cached.locale())) {
                cached = new LocalizedContext(locale, withLocale(base, locale));
                cachedLocalizedContext = cached;
            }
            return cached.context();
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
                Context app = hintContext.getApplicationContext();
                Context source = app != null ? app : hintContext;
                if (BuildConfig.APPLICATION_ID.equals(hintContext.getPackageName())) {
                    updateLanguage(SettingsStore.prefs(source));
                    moduleBaseContext = source;
                } else {
                    moduleBaseContext = source.createPackageContext(
                            BuildConfig.APPLICATION_ID, Context.CONTEXT_IGNORE_SECURITY);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Failed to create module package context for I18n", t);
            }
            return moduleBaseContext;
        }
    }

    private static Context withLocale(Context base, Locale locale) {
        Configuration config = new Configuration();
        config.setLocale(locale);
        return base.createConfigurationContext(config);
    }

    private static Locale getSystemLocale(Context context) {
        LocaleList resourceLocales = Resources.getSystem().getConfiguration().getLocales();
        SystemLocale cached = cachedSystemLocale;
        if (cached != null && resourceLocales.equals(cached.resourceLocales())) {
            return cached.locale();
        }
        LocaleList locales = resourceLocales;
        if (Build.VERSION.SDK_INT >= 33 && context != null) {
            LocaleManager localeManager = context.getSystemService(LocaleManager.class);
            if (localeManager != null) {
                locales = localeManager.getSystemLocales();
            }
        }
        Locale locale = firstSupportedLocale(locales);
        cachedSystemLocale = new SystemLocale(resourceLocales, locale);
        return locale;
    }

    private static Locale firstSupportedLocale(LocaleList locales) {
        for (int i = 0; i < locales.size(); i++) {
            switch (locales.get(i).getLanguage()) {
                case "zh": return Locale.SIMPLIFIED_CHINESE;
                case "en": return locales.get(i);
            }
        }
        return Locale.ENGLISH;
    }
}
