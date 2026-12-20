package com.example.flymestatusbarsizer.feature.launcher;

import android.content.Context;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Expands Flyme Launcher's app-close target lookup so apps opened from outside the home screen
 * (notifications, in-app jumps, global search, recents, etc.) still animate back into their
 * desktop icon or folder icon across pages, while preserving widget and assistant-overlay flows.
 */
final class LauncherAppCloseIconHooks {
    private static final String LAUNCHER_CLASS = "com.meizu.flyme.launcher.MzLauncher";
    private static final String SWIPE_HANDLER_CLASS = "com.android.quickstep.LauncherSwipeHandlerV2";
    private static final String SWIPE_LOGIC_CLASS = "com.android.quickstep.SwipeUpAnimationLogic";
    private static final String TRANSITION_MANAGER_CLASS =
            "com.meizu.flyme.launcher.quickstep.FlymeQuickstepTransitionManager";
    private static final String WORKSPACE_CLASS = "com.android.launcher3.Workspace";
    private static final String PAGED_VIEW_CLASS = "com.android.launcher3.PagedView";
    private static final String CELL_LAYOUT_CLASS = "com.android.launcher3.CellLayout";
    private static final String FOLDER_CLASS = "com.android.launcher3.folder.Folder";
    private static final String FOLDER_ICON_CLASS = "com.android.launcher3.folder.FolderIcon";
    private static final String BIG_FOLDER_PREVIEW_CLASS =
            "com.meizu.flyme.launcher.folder.FlymeBigFolderIconPreview";
    private static final String PREVIEW_MANAGER_CLASS =
            "com.android.launcher3.folder.PreviewItemManager";
    private static final String PREVIEW_PARAMS_CLASS =
            "com.android.launcher3.folder.PreviewItemDrawingParams";
    private static final String FOLDER_INFO_CLASS = "com.android.launcher3.model.data.FolderInfo";
    private static final String ITEM_INFO_CLASS = "com.android.launcher3.model.data.ItemInfo";
    private static final String STABLE_VIEW_INFO_CLASS =
            "com.android.launcher3.util.StableViewInfo";
    private static final String ACTIVITY_CONTEXT_CLASS =
            "com.android.launcher3.views.ActivityContext";
    private static final String ABSTRACT_FLOATING_VIEW_CLASS =
            "com.android.launcher3.AbstractFloatingView";
    private static final String WIDGET_HOST_VIEW_CLASS =
            "com.android.launcher3.widget.LauncherAppWidgetHostView";
    private static final String WIDGET_STACK_ICON_CLASS =
            "com.meizu.flyme.launcher.widgetstack.view.WidgetStackIcon";
    private static final String LIVE_CAPSULE_DATA_MANAGER_CLASS =
            "com.meizu.flyme.launcher.capsule.LiveCapsuleDataManager";
    private static final String LIVE_CAPSULE_VIEW_CONTROLLER_CLASS =
            "com.meizu.flyme.launcher.capsule.LiveCapsuleViewController";

    private static final int ITEM_TYPE_APPLICATION = 0;
    private static final int ITEM_TYPE_APPWIDGET = 4;
    private static final int ITEM_TYPE_CUSTOM_APPWIDGET = 5;
    private static final int ITEM_TYPE_WIDGET_STACK = 101;
    private static final int PRIVACY_SCREEN_ID = 100000000;

    private final Binding binding;
    private final ThreadLocal<Integer> returnToHomeDepth = ThreadLocal.withInitial(() -> 0);

    private LauncherAppCloseIconHooks(ClassLoader loader) throws ReflectiveOperationException {
        this.binding = new Binding(loader);
    }

    static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            LauncherAppCloseIconHooks hooks = new LauncherAppCloseIconHooks(loader);
            module.intercept(hooks.binding.createHomeAnimationFactory, chain -> {
                if (!hooks.shouldArmForSwipeHome(chain.getThisObject(), chain.getArg(3))) {
                    return chain.proceed();
                }
                return hooks.runArmed(chain::proceed);
            });
            module.intercept(hooks.binding.createWallpaperOpenAnimations,
                    chain -> hooks.runArmed(chain::proceed));
            module.intercept(hooks.binding.getFirstHomeElementForAppClose, chain -> {
                Object original = chain.proceed();
                if (original instanceof View) {
                    return original;
                }
                if (!hooks.isArmed()) {
                    return null;
                }
                Object launcher = chain.getThisObject();
                Context context = launcher instanceof Context ? (Context) launcher : null;
                if (!FlymeStatusBarSizer.loadLauncherAppearanceConfig(context)
                        .launcherAppCloseAnyIconEnabled) {
                    return null;
                }
                Object stableViewInfo = chain.getArg(0);
                Object pkgArg = chain.getArg(1);
                Object userArg = chain.getArg(2);
                if (!(pkgArg instanceof String) || !(userArg instanceof UserHandle)) {
                    return null;
                }
                String packageName = (String) pkgArg;
                if (TextUtils.isEmpty(packageName)) {
                    return null;
                }
                return hooks.findFallbackTarget(launcher, stableViewInfo, packageName,
                        (UserHandle) userArg);
            });
        } catch (Throwable t) {
            FlymeStatusBarSizer.logLauncherWarning(
                    "Failed to hook launcher app close icon return", t);
        }
    }

    private Object runArmed(ProceedCall proceed) throws Throwable {
        Integer current = returnToHomeDepth.get();
        int next = (current == null ? 0 : current) + 1;
        returnToHomeDepth.set(next);
        try {
            return proceed.run();
        } finally {
            if (next <= 1) {
                returnToHomeDepth.remove();
            } else {
                returnToHomeDepth.set(next - 1);
            }
        }
    }

    private boolean isArmed() {
        Integer depth = returnToHomeDepth.get();
        return depth != null && depth > 0;
    }

    private boolean shouldArmForSwipeHome(Object handler, Object isPipArg) {
        if (Boolean.TRUE.equals(isPipArg)) {
            return false;
        }
        if (handler != null && binding.goToWindowModeField != null) {
            try {
                if (binding.goToWindowModeField.getBoolean(handler)) {
                    return false;
                }
            } catch (Throwable ignored) {
            }
        }
        return true;
    }

    private View findFallbackTarget(Object launcher, Object stableViewInfo, String packageName,
            UserHandle userHandle) {
        try {
            Object workspace = binding.getWorkspace.invoke(launcher);
            if (!(workspace instanceof ViewGroup)) {
                return null;
            }
            // Keep assistant / overlay home logic intact (including overlay widgets).
            if (Boolean.TRUE.equals(binding.isOverlayVisible.invoke(workspace))
                    || Boolean.TRUE.equals(binding.isInAssistantPage.invoke(launcher))) {
                return null;
            }
            // Keep widget-initiated app return logic intact (both overlay and workspace widgets).
            if (stableViewInfo != null && isWidgetLaunchCookie(workspace, stableViewInfo)) {
                return null;
            }
            // Do not switch workspace pages when live capsule return animation will take over.
            if (launcher instanceof Context
                    && isLiveCapsuleAnimActive((Context) launcher, packageName)) {
                return null;
            }

            boolean hasAssistantPage = Boolean.TRUE.equals(binding.hasAssistantPage.invoke(launcher));
            int currentPage = ((Number) binding.getCurrentPage.invoke(workspace)).intValue();
            int pageCount = ((Number) binding.getPageCount.invoke(workspace)).intValue();
            View hotseat = (View) binding.getHotseat.invoke(workspace);

            // Priority 1: Direct icon or big-folder exposed icon on Hotseat / current page.
            MatchCandidate candidate = searchDirectOrBigFolder(hotseat, -1, packageName, userHandle);
            if (candidate == null && isSearchablePage(workspace, currentPage, hasAssistantPage)) {
                candidate = searchDirectOrBigFolder(
                        (View) binding.getPageAt.invoke(workspace, currentPage),
                        currentPage, packageName, userHandle);
            }
            // Priority 2: Collapsed folder icon on Hotseat / current page (no page switch).
            if (candidate == null) {
                candidate = searchFolderIcon(hotseat, -1, packageName, userHandle);
            }
            if (candidate == null && isSearchablePage(workspace, currentPage, hasAssistantPage)) {
                candidate = searchFolderIcon(
                        (View) binding.getPageAt.invoke(workspace, currentPage),
                        currentPage, packageName, userHandle);
            }
            // Priority 3: Direct icon or big-folder exposed icon on other desktop pages.
            if (candidate == null) {
                for (int i = 0; i < pageCount; i++) {
                    if (i == currentPage || !isSearchablePage(workspace, i, hasAssistantPage)) {
                        continue;
                    }
                    candidate = searchDirectOrBigFolder(
                            (View) binding.getPageAt.invoke(workspace, i),
                            i, packageName, userHandle);
                    if (candidate != null) {
                        break;
                    }
                }
            }
            // Priority 4: Collapsed folder icon on other desktop pages.
            if (candidate == null) {
                for (int i = 0; i < pageCount; i++) {
                    if (i == currentPage || !isSearchablePage(workspace, i, hasAssistantPage)) {
                        continue;
                    }
                    candidate = searchFolderIcon(
                            (View) binding.getPageAt.invoke(workspace, i),
                            i, packageName, userHandle);
                    if (candidate != null) {
                        break;
                    }
                }
            }
            if (candidate == null) {
                return null;
            }

            // Close an unrelated open folder only after we confirmed a valid desktop target.
            Object openFolder = binding.folderGetOpen.invoke(null, launcher);
            if (openFolder != null) {
                binding.floatingViewClose.invoke(openFolder, false);
            }
            // Switch page synchronously so Workspace scrollX updates before bounds calculation.
            if (candidate.pageIndex >= 0 && candidate.pageIndex != currentPage) {
                binding.setCurrentPage.invoke(workspace, candidate.pageIndex);
            }
            View targetView = resolveCandidateView(candidate);
            if (targetView != null && targetView.isAttachedToWindow() && targetView.getHeight() > 0) {
                return targetView;
            }
        } catch (Throwable t) {
            FlymeStatusBarSizer.logLauncherWarning(
                    "Failed to resolve fallback app close icon", t);
        }
        return null;
    }

    private boolean isWidgetLaunchCookie(Object workspace, Object stableViewInfo) {
        try {
            if (binding.stableGetFlymeInfo != null
                    && binding.stableGetFlymeInfo.invoke(stableViewInfo) != null) {
                return true;
            }
            int itemId = ((Number) binding.stableGetItemId.invoke(stableViewInfo)).intValue();
            int containerId = ((Number) binding.stableGetContainerId.invoke(stableViewInfo))
                    .intValue();
            if (itemId == -1 && containerId <= 0) {
                return false;
            }
            View hotseat = (View) binding.getHotseat.invoke(workspace);
            if (containsWidgetWithId(hotseat, itemId, containerId)) {
                return true;
            }
            int pageCount = ((Number) binding.getPageCount.invoke(workspace)).intValue();
            for (int i = 0; i < pageCount; i++) {
                View page = (View) binding.getPageAt.invoke(workspace, i);
                if (containsWidgetWithId(page, itemId, containerId)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private boolean containsWidgetWithId(View cellLayout, int itemId, int containerId)
            throws Exception {
        ViewGroup container = getShortcutsAndWidgets(cellLayout);
        if (container == null) {
            return false;
        }
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (child == null) {
                continue;
            }
            Object tag = child.getTag();
            if (binding.itemInfoClass.isInstance(tag)) {
                int id = binding.itemIdField.getInt(tag);
                int itemType = binding.itemTypeField.getInt(tag);
                boolean isWidgetStack = itemType == ITEM_TYPE_WIDGET_STACK
                        || (binding.widgetStackIconClass != null
                                && binding.widgetStackIconClass.isInstance(child));
                if (id == itemId) {
                    if (itemType == ITEM_TYPE_APPWIDGET
                            || itemType == ITEM_TYPE_CUSTOM_APPWIDGET
                            || isWidgetStack
                            || binding.widgetHostViewClass.isInstance(child)) {
                        return true;
                    }
                } else if (containerId > 0 && id == containerId && isWidgetStack) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isLiveCapsuleAnimActive(Context context, String packageName) {
        if (binding.liveCapsuleInstanceField == null || binding.liveCapsuleGet == null
                || binding.isSupportCapsuleAnim == null) {
            return false;
        }
        try {
            if (binding.liveCapsuleControllerGetInstance != null
                    && binding.liveCapsuleControllerIsInitialized != null) {
                Object controller = binding.liveCapsuleControllerGetInstance.invoke(null);
                if (controller == null
                        || !Boolean.TRUE.equals(
                                binding.liveCapsuleControllerIsInitialized.invoke(controller))) {
                    return false;
                }
            }
            Object companion = binding.liveCapsuleInstanceField.get(null);
            if (companion == null) {
                return false;
            }
            Object manager = binding.liveCapsuleGet.invoke(companion, context);
            return manager != null
                    && Boolean.TRUE.equals(binding.isSupportCapsuleAnim.invoke(manager, packageName));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isSearchablePage(Object workspace, int pageIndex, boolean hasAssistantPage)
            throws Exception {
        if (pageIndex < 0) {
            return false;
        }
        if (hasAssistantPage && pageIndex == 0) {
            return false;
        }
        int screenId = ((Number) binding.getScreenIdForPageIndex.invoke(workspace, pageIndex))
                .intValue();
        return screenId >= 0 && screenId != PRIVACY_SCREEN_ID;
    }

    private ViewGroup getShortcutsAndWidgets(View cellLayout) throws Exception {
        if (cellLayout == null || !binding.cellLayoutClass.isInstance(cellLayout)) {
            return null;
        }
        Object container = binding.getShortcutsAndWidgets.invoke(cellLayout);
        return container instanceof ViewGroup ? (ViewGroup) container : null;
    }

    private MatchCandidate searchDirectOrBigFolder(View cellLayout, int pageIndex,
            String packageName, UserHandle userHandle) throws Exception {
        ViewGroup container = getShortcutsAndWidgets(cellLayout);
        if (container == null) {
            return null;
        }
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (child == null) {
                continue;
            }
            Object tag = child.getTag();
            if (!binding.itemInfoClass.isInstance(tag)) {
                continue;
            }
            if (matchesAppItem(tag, packageName, userHandle)) {
                return MatchCandidate.direct(pageIndex, child);
            }
            if (binding.folderInfoClass.isInstance(tag)
                    && binding.folderIconClass.isInstance(child)
                    && Boolean.TRUE.equals(binding.isBigFolderIcon.invoke(child))) {
                int bigAppSize = ((Number) binding.getBigAppSize.invoke(child)).intValue();
                Object previewManager = binding.getPreviewItemManager.invoke(child);
                if (previewManager != null) {
                    Object paramsList = binding.getFirstPageParams.invoke(previewManager);
                    if (paramsList instanceof List<?>) {
                        List<?> list = (List<?>) paramsList;
                        int limit = Math.min(bigAppSize, list.size());
                        for (int idx = 0; idx < limit; idx++) {
                            Object params = list.get(idx);
                            if (params == null) {
                                continue;
                            }
                            Object item = binding.previewParamsItemField.get(params);
                            if (matchesAppItem(item, packageName, userHandle)) {
                                return MatchCandidate.bigFolderPreview(pageIndex, child, idx, params);
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private MatchCandidate searchFolderIcon(View cellLayout, int pageIndex, String packageName,
            UserHandle userHandle) throws Exception {
        ViewGroup container = getShortcutsAndWidgets(cellLayout);
        if (container == null) {
            return null;
        }
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (child == null || !binding.folderIconClass.isInstance(child)) {
                continue;
            }
            Object tag = child.getTag();
            if (!binding.folderInfoClass.isInstance(tag)) {
                continue;
            }
            Object contents = binding.folderGetContents.invoke(tag);
            if (!(contents instanceof List<?>)) {
                continue;
            }
            for (Object item : (List<?>) contents) {
                if (matchesAppItem(item, packageName, userHandle)) {
                    return MatchCandidate.direct(pageIndex, child);
                }
            }
        }
        return null;
    }

    private View resolveCandidateView(MatchCandidate candidate) throws Exception {
        if (candidate.bigFolderPreviewIndex < 0) {
            return candidate.view;
        }
        Object openPreview = binding.getOpenPreviewIcon.invoke(
                candidate.view, candidate.bigFolderPreviewIndex, candidate.bigFolderPreviewParams);
        if (openPreview != null && binding.bigFolderPreviewClass.isInstance(openPreview)) {
            Object showingIcon = binding.getShowingIcon.invoke(openPreview);
            if (showingIcon instanceof View) {
                return (View) showingIcon;
            }
        }
        // Fallback to the FolderIcon itself if preview icon could not be materialized.
        return candidate.view;
    }

    private boolean matchesAppItem(Object itemInfo, String packageName, UserHandle userHandle)
            throws Exception {
        if (itemInfo == null || !binding.itemInfoClass.isInstance(itemInfo)) {
            return false;
        }
        if (binding.itemTypeField.getInt(itemInfo) != ITEM_TYPE_APPLICATION) {
            return false;
        }
        Object itemUser = binding.itemUserField.get(itemInfo);
        if (!userHandle.equals(itemUser)) {
            return false;
        }
        Object targetPkg = binding.itemGetTargetPackage.invoke(itemInfo);
        return targetPkg instanceof String && TextUtils.equals((String) targetPkg, packageName);
    }

    private interface ProceedCall {
        Object run() throws Throwable;
    }

    private static final class MatchCandidate {
        final int pageIndex;
        final View view;
        final int bigFolderPreviewIndex;
        final Object bigFolderPreviewParams;

        private MatchCandidate(int pageIndex, View view, int bigFolderPreviewIndex,
                Object bigFolderPreviewParams) {
            this.pageIndex = pageIndex;
            this.view = view;
            this.bigFolderPreviewIndex = bigFolderPreviewIndex;
            this.bigFolderPreviewParams = bigFolderPreviewParams;
        }

        static MatchCandidate direct(int pageIndex, View view) {
            return new MatchCandidate(pageIndex, view, -1, null);
        }

        static MatchCandidate bigFolderPreview(int pageIndex, View folderIcon, int previewIndex,
                Object previewParams) {
            return new MatchCandidate(pageIndex, folderIcon, previewIndex, previewParams);
        }
    }

    private static final class Binding {
        final Class<?> cellLayoutClass;
        final Class<?> folderIconClass;
        final Class<?> bigFolderPreviewClass;
        final Class<?> folderInfoClass;
        final Class<?> itemInfoClass;
        final Class<?> widgetHostViewClass;
        final Class<?> widgetStackIconClass;

        final Method createHomeAnimationFactory;
        final Method createWallpaperOpenAnimations;
        final Method getFirstHomeElementForAppClose;
        final Method getWorkspace;
        final Method isInAssistantPage;
        final Method hasAssistantPage;
        final Method isOverlayVisible;
        final Method getHotseat;
        final Method getCurrentPage;
        final Method getPageCount;
        final Method getPageAt;
        final Method getScreenIdForPageIndex;
        final Method setCurrentPage;
        final Method getShortcutsAndWidgets;
        final Method folderGetOpen;
        final Method floatingViewClose;
        final Method isBigFolderIcon;
        final Method getBigAppSize;
        final Method getPreviewItemManager;
        final Method getFirstPageParams;
        final Method getOpenPreviewIcon;
        final Method getShowingIcon;
        final Method folderGetContents;
        final Method itemGetTargetPackage;
        final Method stableGetItemId;
        final Method stableGetContainerId;
        final Method stableGetFlymeInfo;

        final Field itemIdField;
        final Field itemTypeField;
        final Field itemUserField;
        final Field previewParamsItemField;
        final Field goToWindowModeField;

        final Field liveCapsuleInstanceField;
        final Method liveCapsuleGet;
        final Method isSupportCapsuleAnim;
        final Method liveCapsuleControllerGetInstance;
        final Method liveCapsuleControllerIsInitialized;

        Binding(ClassLoader loader) throws ReflectiveOperationException {
            Class<?> launcherClass = Class.forName(LAUNCHER_CLASS, false, loader);
            Class<?> swipeHandlerClass = Class.forName(SWIPE_HANDLER_CLASS, false, loader);
            Class<?> transitionManagerClass = Class.forName(TRANSITION_MANAGER_CLASS, false, loader);
            Class<?> workspaceClass = Class.forName(WORKSPACE_CLASS, false, loader);
            Class<?> pagedViewClass = Class.forName(PAGED_VIEW_CLASS, false, loader);
            Class<?> folderClass = Class.forName(FOLDER_CLASS, false, loader);
            Class<?> previewManagerClass = Class.forName(PREVIEW_MANAGER_CLASS, false, loader);
            Class<?> previewParamsClass = Class.forName(PREVIEW_PARAMS_CLASS, false, loader);
            Class<?> stableViewInfoClass = Class.forName(STABLE_VIEW_INFO_CLASS, false, loader);
            Class<?> activityContextClass = Class.forName(ACTIVITY_CONTEXT_CLASS, false, loader);
            Class<?> abstractFloatingViewClass =
                    Class.forName(ABSTRACT_FLOATING_VIEW_CLASS, false, loader);

            cellLayoutClass = Class.forName(CELL_LAYOUT_CLASS, false, loader);
            folderIconClass = Class.forName(FOLDER_ICON_CLASS, false, loader);
            bigFolderPreviewClass = Class.forName(BIG_FOLDER_PREVIEW_CLASS, false, loader);
            folderInfoClass = Class.forName(FOLDER_INFO_CLASS, false, loader);
            itemInfoClass = Class.forName(ITEM_INFO_CLASS, false, loader);
            widgetHostViewClass = Class.forName(WIDGET_HOST_VIEW_CLASS, false, loader);
            widgetStackIconClass = loadOptionalClass(WIDGET_STACK_ICON_CLASS, loader);

            createHomeAnimationFactory = findDeclaredMethod(
                    swipeHandlerClass, "createHomeAnimationFactory", 6);
            createWallpaperOpenAnimations = findDeclaredMethod(
                    transitionManagerClass, "createWallpaperOpenAnimations", 6);
            getFirstHomeElementForAppClose = launcherClass.getDeclaredMethod(
                    "getFirstHomeElementForAppClose",
                    stableViewInfoClass, String.class, UserHandle.class);
            getFirstHomeElementForAppClose.setAccessible(true);

            getWorkspace = launcherClass.getMethod("getWorkspace");
            isInAssistantPage = launcherClass.getMethod("isInAssistantPage");
            hasAssistantPage = launcherClass.getMethod("hasAssistantPage");
            isOverlayVisible = workspaceClass.getMethod("isOverlayVisible");
            getHotseat = workspaceClass.getMethod("getHotseat");
            getCurrentPage = pagedViewClass.getMethod("getCurrentPage");
            getPageCount = pagedViewClass.getMethod("getPageCount");
            getPageAt = pagedViewClass.getMethod("getPageAt", int.class);
            getScreenIdForPageIndex = workspaceClass.getMethod("getScreenIdForPageIndex", int.class);
            setCurrentPage = pagedViewClass.getMethod("setCurrentPage", int.class);
            getShortcutsAndWidgets = cellLayoutClass.getMethod("getShortcutsAndWidgets");
            folderGetOpen = folderClass.getMethod("getOpen", activityContextClass);
            floatingViewClose = abstractFloatingViewClass.getMethod("close", boolean.class);
            isBigFolderIcon = folderIconClass.getMethod("isBigFolderIcon");
            getBigAppSize = folderIconClass.getMethod("getBigAppSize");
            getPreviewItemManager = folderIconClass.getMethod("getPreviewItemManager");
            getFirstPageParams = previewManagerClass.getMethod("getFirstPageParams");
            getOpenPreviewIcon = folderIconClass.getMethod(
                    "getOpenPreviewIcon", int.class, previewParamsClass);
            getShowingIcon = bigFolderPreviewClass.getMethod("getShowingIcon");
            folderGetContents = folderInfoClass.getMethod("getContents");
            itemGetTargetPackage = itemInfoClass.getMethod("getTargetPackage");
            stableGetItemId = stableViewInfoClass.getMethod("getItemId");
            stableGetContainerId = stableViewInfoClass.getMethod("getContainerId");
            stableGetFlymeInfo = findOptionalMethod(stableViewInfoClass, "getFlymeInfo");

            itemIdField = itemInfoClass.getField("id");
            itemTypeField = itemInfoClass.getField("itemType");
            itemUserField = itemInfoClass.getField("user");
            previewParamsItemField = previewParamsClass.getField("item");
            goToWindowModeField = findOptionalField(
                    loadOptionalClass(SWIPE_LOGIC_CLASS, loader), "mGoToWindowMode");

            Class<?> liveCapsuleClass = loadOptionalClass(LIVE_CAPSULE_DATA_MANAGER_CLASS, loader);
            Field instanceField = findOptionalField(liveCapsuleClass, "INSTANCE");
            Method getMethod = null;
            if (instanceField != null) {
                getMethod = findOptionalMethod(
                        instanceField.getType(), "get", Context.class);
            }
            liveCapsuleInstanceField = instanceField;
            liveCapsuleGet = getMethod;
            isSupportCapsuleAnim = findOptionalMethod(
                    liveCapsuleClass, "isSupportCapsuleAnim", String.class);

            Class<?> liveCapsuleControllerClass =
                    loadOptionalClass(LIVE_CAPSULE_VIEW_CONTROLLER_CLASS, loader);
            liveCapsuleControllerGetInstance =
                    findOptionalMethod(liveCapsuleControllerClass, "getInstance");
            liveCapsuleControllerIsInitialized =
                    findOptionalMethod(liveCapsuleControllerClass, "isInitialized");
        }

        private static Method findDeclaredMethod(Class<?> clazz, String name, int paramCount)
                throws NoSuchMethodException {
            for (Method method : clazz.getDeclaredMethods()) {
                if (name.equals(method.getName())
                        && method.getParameterTypes().length == paramCount) {
                    method.setAccessible(true);
                    return method;
                }
            }
            throw new NoSuchMethodException(clazz.getName() + "#" + name + "/" + paramCount);
        }

        private static Class<?> loadOptionalClass(String name, ClassLoader loader) {
            try {
                return Class.forName(name, false, loader);
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static Method findOptionalMethod(Class<?> clazz, String name,
                Class<?>... parameterTypes) {
            if (clazz == null) {
                return null;
            }
            try {
                Method method = clazz.getMethod(name, parameterTypes);
                method.setAccessible(true);
                return method;
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static Field findOptionalField(Class<?> clazz, String name) {
            if (clazz == null) {
                return null;
            }
            try {
                Field field = clazz.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (Throwable ignored) {
                return null;
            }
        }
    }
}
