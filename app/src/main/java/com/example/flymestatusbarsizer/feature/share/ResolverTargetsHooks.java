package com.example.flymestatusbarsizer.feature.share;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.util.Log;
import android.widget.ImageView;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.feature.openwith.OpenWithContentType;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ResolverTargetsHooks {
    public static final String PACKAGE = "com.android.intentresolver";
    public static final String SYSTEM_PACKAGE = "android";
    private static final Set<Class<?>> INSTALLED = new HashSet<>();
    private static final ShareContentType.Cache CONTENT_TYPES = new ShareContentType.Cache();
    private static final String TAG = "FlymeStatusBarSizer";
    private static final String RESOLVER = "com.android.internal.app.ResolverActivity";
    private static final String MZ_RESOLVER = "com.android.internal.chooser.MzResolverActivity";
    private static final String CHOOSER = "com.android.intentresolver.ChooserActivity";

    private ResolverTargetsHooks() {}

    public static synchronized void install(FlymeStatusBarSizer module, ClassLoader loader,
            boolean sharing) {
        try {
            Class<?> base = Class.forName("com.android.internal.chooser.BaseResolverHooker", false, loader);
            if (INSTALLED.contains(base)) return;
            Class<?> item = Class.forName("com.android.internal.chooser.bean.DisplayResolveInfo", false, loader);
            Field activityField = base.getDeclaredField("mActivity");
            Field resolveInfoField = item.getDeclaredField("resolveInfo");
            activityField.setAccessible(true);
            resolveInfoField.setAccessible(true);
            Method filter = base.getDeclaredMethod("filterResolve", List.class);
            filter.setAccessible(true);
            module.intercept(filter, chain -> {
                Object original = chain.proceed();
                if (!(original instanceof List<?>)) return original;
                try {
                    Object activity = activityField.get(chain.getThisObject());
                    if (!(activity instanceof Activity) || !isResolverActivity((Activity) activity)) {
                        return original;
                    }
                    // Runs before the system's zero/one-target checks and before adapter grouping.
                    ShareTargetRules rules = rulesFor(ModuleConfig.load(null), (Activity) activity);
                    if (rules.hidden().isEmpty()) return original;
                    return rules.filterHidden((List<?>) original,
                            value -> componentOf(value, resolveInfoField));
                } catch (Throwable error) {
                    Log.w(TAG, "Resolver rules failed; using system targets", error);
                    return original;
                }
            });
            INSTALLED.add(base);
            deoptimize(module, base, "showNormalTargets");
            installAdapter(module, loader, resolveInfoField, sharing);
        } catch (Throwable error) {
            Log.w(TAG, "Resolver hooks unavailable on this system", error);
        }
    }

    private static void installAdapter(FlymeStatusBarSizer module, ClassLoader loader,
            Field resolveInfoField, boolean sharing) {
        try {
            Class<?> adapter = Class.forName("com.android.internal.chooser.adapter.BaseResolverAdapter", false, loader);
            Field activityField = adapter.getDeclaredField("mActivity");
            activityField.setAccessible(true);
            Method rebuild = adapter.getDeclaredMethod("rebuildData", List.class);
            rebuild.setAccessible(true);
            ShareIconPrefetch prefetch = sharing ? bindShareIconPrefetch(loader, adapter, resolveInfoField) : null;
            module.intercept(rebuild, chain -> {
                Object original = chain.getArg(0);
                if (!(original instanceof List<?> list)) return chain.proceed();
                List<?> targets = list;
                try {
                    Activity activity = (Activity) activityField.get(chain.getThisObject());
                    if (isResolverActivity(activity)) {
                        ModuleConfig config = ModuleConfig.load(null);
                        ShareTargetRules share = shareRulesFor(config, activity);
                        ShareTargetRules rules = share.isEmpty() ? openWithRulesFor(config, activity) : share;
                        if (!rules.isEmpty()) {
                            targets = rules.apply(list, value -> componentOf(value, resolveInfoField));
                            if (prefetch != null && rules == share) {
                                prefetchOrderedIcons(activity, chain.getThisObject(), targets, rules,
                                        resolveInfoField, prefetch.displayIcon, prefetch.iconDpi,
                                        prefetch.resources, prefetch.loader, prefetch.loadIcon);
                            }
                        }
                    }
                } catch (Throwable error) {
                    Log.w(TAG, "Cannot apply resolver adapter rules", error);
                }
                return targets == list ? chain.proceed() : chain.proceed(new Object[]{targets});
            });
            deoptimize(module, adapter, "setData", "refresh", "-$$Nest$mrebuildData");
            if (sharing) {
                // The native long-press actions re-sort before rebuilding the list.
                Class<?> menu = Class.forName("com.android.internal.chooser.adapter.BaseResolverAdapter$ResolveInfoViewHolder$2$1",
                        false, loader);
                deoptimize(module, menu, "onMenuItemClick");
                Class<?> more = Class.forName("com.android.internal.chooser.adapter.BaseResolverAdapter$MoreButtonViewHolder$1",
                        false, loader);
                deoptimize(module, more, "onClick");
            }
        } catch (Throwable error) {
            Log.w(TAG, "Resolver adapter hook unavailable", error);
        }
    }

    private record ShareIconPrefetch(Field displayIcon, Field iconDpi, Field resources,
                                    Object loader, Method loadIcon) {}

    private static ShareIconPrefetch bindShareIconPrefetch(
            ClassLoader loader, Class<?> adapter, Field resolveInfoField) {
        try {
            Field iconDpi = adapter.getDeclaredField("mIconDpi");
            Field resources = adapter.getDeclaredField("mResources");
            Class<?> imageLoaderClass = Class.forName("com.android.internal.chooser.utils.ImageLoader", false, loader);
            Method getImageLoader = imageLoaderClass.getDeclaredMethod("getInstance");
            Method loadIcon = imageLoaderClass.getDeclaredMethod("load", ImageView.class,
                    resolveInfoField.getDeclaringClass(), int.class, PackageManager.class, Resources.class);
            Field displayIcon = resolveInfoField.getDeclaringClass().getDeclaredField("displayIcon");
            iconDpi.setAccessible(true);
            resources.setAccessible(true);
            getImageLoader.setAccessible(true);
            loadIcon.setAccessible(true);
            displayIcon.setAccessible(true);
            return new ShareIconPrefetch(displayIcon, iconDpi, resources, getImageLoader.invoke(null), loadIcon);
        } catch (ReflectiveOperationException error) {
            Log.w(TAG, "Share icon prefetch unavailable", error);
            return null;
        }
    }

    private static void prefetchOrderedIcons(Activity activity, Object adapter, List<?> targets, ShareTargetRules rules,
            Field resolveInfoField, Field displayIconField, Field iconDpiField, Field resourcesField,
            Object imageLoader, Method loadIcon) throws ReflectiveOperationException {
        if (activity == null || rules.order().isEmpty()) return;
        Map<String, Object> targetsByComponent = new HashMap<>();
        for (Object target : targets) {
            targetsByComponent.put(componentOf(target, resolveInfoField), target);
        }
        int prefetched = 0;
        for (String component : rules.order()) {
            Object target = targetsByComponent.get(component);
            if (target == null || displayIconField.get(target) != null) continue;
            loadIcon.invoke(imageLoader, new ImageView(activity), target, iconDpiField.getInt(adapter),
                    activity.getPackageManager(), (Resources) resourcesField.get(adapter));
            if (++prefetched == 4) return;
        }
    }

    private static ShareTargetRules rulesFor(ModuleConfig config, Activity activity) {
        ShareTargetRules share = shareRulesFor(config, activity);
        return share.isEmpty() ? openWithRulesFor(config, activity) : share;
    }

    private static ShareTargetRules shareRulesFor(ModuleConfig config, Activity activity) {
        if (!config.shareTargetsEnabled) return ShareTargetRules.EMPTY;
        Intent intent = targetIntent(activity, 1);
        if (intent == null || (!Intent.ACTION_SEND.equals(intent.getAction())
                && !Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction()))) {
            return ShareTargetRules.EMPTY;
        }
        ShareContentType type = ShareContentType.resolve(activity, activity.getIntent(), CONTENT_TYPES);
        return config.shareTargetProfiles.rulesFor(type, config.shareTargetRules);
    }

    private static ShareTargetRules openWithRulesFor(ModuleConfig config, Activity activity) {
        if (!config.openWithTargetsEnabled) return ShareTargetRules.EMPTY;
        Intent intent = targetIntent(activity, 3);
        if (intent == null || (!Intent.ACTION_VIEW.equals(intent.getAction())
                && !Intent.ACTION_EDIT.equals(intent.getAction()))) {
            return ShareTargetRules.EMPTY;
        }
        OpenWithContentType type = OpenWithContentType.resolve(activity, intent);
        return config.openWithTargetProfiles.rulesFor(type, config.openWithTargetRules);
    }

    private static boolean isResolverActivity(Activity activity) {
        if (activity == null) return false;
        String name = activity.getClass().getName();
        return RESOLVER.equals(name) || MZ_RESOLVER.equals(name) || CHOOSER.equals(name);
    }

    private static Intent targetIntent(Activity activity, int maxDepth) {
        Intent intent = activity.getIntent();
        for (int depth = 0; depth < maxDepth && intent != null && Intent.ACTION_CHOOSER.equals(intent.getAction()); depth++) {
            Object nested = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (!(nested instanceof Intent target)) break;
            intent = target;
        }
        return intent;
    }

    private static void deoptimize(FlymeStatusBarSizer module, Class<?> type, String... names) {
        try {
            for (Method method : type.getDeclaredMethods()) {
                for (String name : names) {
                    if (name.equals(method.getName())) module.deoptimize(method);
                }
            }
        } catch (Throwable error) {
            Log.w(TAG, "Cannot deoptimize resolver callers", error);
        }
    }

    private static String componentOf(Object target, Field field) {
        if (target == null) return "";
        try {
            Object info = field.get(target);
            if (!(info instanceof ResolveInfo)) return "";
            ActivityInfo activity = ((ResolveInfo) info).activityInfo;
            return activity == null ? "" : activity.packageName + "/" + activity.name;
        } catch (IllegalAccessException error) {
            throw new IllegalStateException(error);
        }
    }
}
