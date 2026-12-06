package com.example.flymestatusbarsizer.feature.resolver;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.os.Binder;
import android.os.Process;
import android.util.Log;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.feature.openwith.OpenWithContentType;
import com.example.flymestatusbarsizer.feature.share.ShareContentType;
import com.example.flymestatusbarsizer.feature.share.ShareTargetRules;

import java.lang.reflect.Method;
import java.util.List;

public final class ResolverQueryHooks {
    private static final String TAG = "FlymeStatusBarSizer";
    private static final String MODULE_PACKAGE = "com.fiyme.statusbarsizer";
    private static volatile int moduleUid = Integer.MIN_VALUE;

    private ResolverQueryHooks() { }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> computer = Class.forName("com.android.server.pm.ComputerEngine", false, loader);
            Method query = null;
            for (Method method : computer.getDeclaredMethods()) {
                if ("queryIntentActivitiesInternal".equals(method.getName())
                        && method.getParameterTypes().length == 9
                        && List.class.isAssignableFrom(method.getReturnType())) {
                    query = method;
                    break;
                }
            }
            if (query == null) throw new NoSuchMethodException("queryIntentActivitiesInternal");
            query.setAccessible(true);
            Method target = query;
            module.intercept(target, chain -> {
                Object original = chain.proceed();
                if (!(original instanceof List<?>)) return original;
                if (Binder.getCallingUid() == Process.myUid() || isModuleCaller()) return original;
                Object[] args = chain.getArgs().toArray();
                Intent intent = args.length == 0 || !(args[0] instanceof Intent)
                        ? null : (Intent) args[0];
                ShareTargetRules rules = rulesFor(ModuleConfig.load(null), intent);
                return rules.hidden().isEmpty()
                        ? original : rules.filterHidden((List<?>) original, ResolverQueryHooks::componentOf);
            });
            module.deoptimize(target);
            Log.i(TAG, "PackageManager resolver result filter installed");
        } catch (Throwable error) {
            Log.w(TAG, "PackageManager resolver result filter unavailable", error);
        }
    }

    private static ShareTargetRules rulesFor(ModuleConfig config, Intent source) {
        Intent intent = unwrap(source);
        if (intent == null || intent.getComponent() != null || intent.getPackage() != null) {
            return ShareTargetRules.EMPTY;
        }
        String action = intent.getAction();
        if (config.openWithTargetsEnabled && (Intent.ACTION_VIEW.equals(action) || Intent.ACTION_EDIT.equals(action))) {
            return config.openWithTargetProfiles.rulesFor(openWithType(intent), config.openWithTargetRules);
        }
        if (config.shareTargetsEnabled && (Intent.ACTION_SEND.equals(action) || Intent.ACTION_SEND_MULTIPLE.equals(action))) {
            return config.shareTargetProfiles.rulesFor(
                    ShareContentType.fromMime(intent.getType()), config.shareTargetRules);
        }
        return ShareTargetRules.EMPTY;
    }

    private static Intent unwrap(Intent source) {
        Intent intent = source;
        for (int depth = 0; intent != null && depth < 4; depth++) {
            if (Intent.ACTION_CHOOSER.equals(intent.getAction())) {
                Object nested = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (!(nested instanceof Intent)) return intent;
                intent = (Intent) nested;
                continue;
            }
            Intent selector = intent.getSelector();
            if (selector != null) intent = selector;
            break;
        }
        return intent;
    }

    private static OpenWithContentType openWithType(Intent intent) {
        if (intent.getData() != null) {
            String scheme = intent.getData().getScheme();
            if ("http".equals(scheme) || "https".equals(scheme)) {
                return OpenWithContentType.WEB;
            }
        }
        String mime = intent.getType();
        if (mime == null || mime.isEmpty() || "*/*".equals(mime)
                || "application/*".equals(mime) || "application/octet-stream".equals(mime)) {
            return OpenWithContentType.DEFAULT;
        }
        return OpenWithContentType.fromMime(mime);
    }

    private static String componentOf(Object value) {
        if (!(value instanceof ResolveInfo)) return "";
        ActivityInfo info = ((ResolveInfo) value).activityInfo;
        return info == null ? "" : info.packageName + "/" + info.name;
    }

    private static boolean isModuleCaller() {
        int callerUid = Binder.getCallingUid();
        int cachedUid = moduleUid;
        if (cachedUid != Integer.MIN_VALUE) return callerUid == cachedUid;
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            Method current = activityThread.getDeclaredMethod("currentActivityThread");
            current.setAccessible(true);
            Object thread = current.invoke(null);
            Method systemContext = activityThread.getDeclaredMethod("getSystemContext");
            systemContext.setAccessible(true);
            Object context = systemContext.invoke(thread);
            if (!(context instanceof android.content.Context)) return false;
            int resolvedUid = ((android.content.Context) context).getPackageManager()
                    .getPackageUid(MODULE_PACKAGE, 0);
            moduleUid = resolvedUid;
            return callerUid == resolvedUid;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
