package com.example.flymestatusbarsizer.feature.statusbar;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.MonetColorResolver;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Customizes the translucent background mask layer behind Flyme's Control Center
 * (both split mode CenterController.mBehindView and classic mode
 * NotificationPanelViewController.mDimColor / notification_panel_dim_layer).
 */
public final class ControlCenterMaskHooks {
    private static final String TAG = "ControlCenterMask";
    private static final String CENTER_CONTROLLER =
            "com.flyme.systemui.controlcenter.phone.CenterController";
    private static final String NOTIFICATION_PANEL_VIEW_CONTROLLER =
            "com.android.systemui.shade.NotificationPanelViewController";
    private static final long NIGHT_CHANGE_ANIM_DURATION_MS = 350L;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<Object, Boolean> CENTER_CONTROLLERS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Boolean> PANEL_CONTROLLERS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, ValueAnimator> NIGHT_ANIMATORS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private ControlCenterMaskHooks() {
    }

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        installSplitMode(module, loader);
        installClassicMode(module, loader);
    }

    private static void installSplitMode(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> centerClass = Class.forName(CENTER_CONTROLLER, false, loader);

            Method setBehindViewColor = centerClass.getDeclaredMethod("setBehindViewColor");
            setBehindViewColor.setAccessible(true);
            module.intercept(setBehindViewColor, chain -> {
                Object result = chain.proceed();
                Object controller = chain.getThisObject();
                if (controller != null) {
                    CENTER_CONTROLLERS.put(controller, Boolean.TRUE);
                    applyToCenterController(controller, false);
                }
                return result;
            });

            try {
                Method setBehindViewColorInt =
                        centerClass.getDeclaredMethod("setBehindViewColor", Integer.class);
                setBehindViewColorInt.setAccessible(true);
                module.intercept(setBehindViewColorInt, chain -> {
                    Object controller = chain.getThisObject();
                    if (controller != null) {
                        CENTER_CONTROLLERS.put(controller, Boolean.TRUE);
                        Context context = getCenterContext(controller);
                        if (context != null && isMaskActive(context)) {
                            // Ignore native night-transition tint updates; we manage the color directly.
                            return null;
                        }
                    }
                    return chain.proceed();
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }

            try {
                Method nightAnim = centerClass.getDeclaredMethod("setNightModelChangeAnimator");
                nightAnim.setAccessible(true);
                module.intercept(nightAnim, chain -> {
                    Object controller = chain.getThisObject();
                    if (controller != null) {
                        CENTER_CONTROLLERS.put(controller, Boolean.TRUE);
                        Context context = getCenterContext(controller);
                        if (context != null && isMaskActive(context)) {
                            applyToCenterController(controller, true);
                            return null;
                        }
                    }
                    return chain.proceed();
                });
            } catch (NoSuchMethodException ignored) {
                // Optional on some SystemUI builds.
            }
        } catch (Throwable error) {
            Log.w(TAG, "CenterController mask hook unavailable", error);
        }
    }

    private static void installClassicMode(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> npvcClass = Class.forName(NOTIFICATION_PANEL_VIEW_CONTROLLER, false, loader);

            Method updateDimColor = npvcClass.getDeclaredMethod("updateDimColor");
            updateDimColor.setAccessible(true);
            module.intercept(updateDimColor, chain -> {
                Object result = chain.proceed();
                Object panel = chain.getThisObject();
                if (panel != null) {
                    PANEL_CONTROLLERS.put(panel, Boolean.TRUE);
                    applyDimColorToPanel(panel);
                }
                return result;
            });

            Method showDimLayer = npvcClass.getDeclaredMethod("showBackgroundBlurDimLayer", float.class);
            showDimLayer.setAccessible(true);
            module.intercept(showDimLayer, chain -> {
                Object panel = chain.getThisObject();
                if (panel != null) {
                    PANEL_CONTROLLERS.put(panel, Boolean.TRUE);
                    Integer customColor = applyDimColorToPanel(panel);
                    if (customColor != null && Color.alpha(customColor) == 0) {
                        Object arg0 = chain.getArg(0);
                        if (arg0 instanceof Float && (Float) arg0 > 0f) {
                            return chain.proceed(new Object[]{0.0f});
                        }
                    }
                }
                return chain.proceed();
            });
        } catch (Throwable error) {
            Log.w(TAG, "NotificationPanelViewController dim mask hook unavailable", error);
        }
    }

    public static void refresh() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(ControlCenterMaskHooks::refreshOnMainThread);
            return;
        }
        refreshOnMainThread();
    }

    private static void refreshOnMainThread() {
        ArrayList<Object> centers;
        synchronized (CENTER_CONTROLLERS) {
            centers = new ArrayList<>(CENTER_CONTROLLERS.keySet());
        }
        for (Object controller : centers) {
            if (controller != null) {
                applyToCenterController(controller, false);
            }
        }

        ArrayList<Object> panels;
        synchronized (PANEL_CONTROLLERS) {
            panels = new ArrayList<>(PANEL_CONTROLLERS.keySet());
        }
        for (Object panel : panels) {
            if (panel != null) {
                refreshPanelDimLayer(panel);
            }
        }
    }

    private static boolean isMaskActive(Context context) {
        ModuleConfig config = ModuleConfig.load(context);
        return config.enabled && config.controlCenterMaskEnabled;
    }

    private static int resolveMaskColor(Context context, ModuleConfig config) {
        boolean night = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int raw = night ? config.controlCenterMaskDarkColor : config.controlCenterMaskLightColor;
        int fallback = night
                ? SettingsStore.DEFAULT_CONTROL_CENTER_MASK_DARK_COLOR
                : SettingsStore.DEFAULT_CONTROL_CENTER_MASK_LIGHT_COLOR;
        int rgb = MonetColorResolver.resolveRgb(context, raw, fallback);
        int opacityPercent = night
                ? config.controlCenterMaskDarkOpacityPercent
                : config.controlCenterMaskLightOpacityPercent;
        int alpha = Math.round(Math.max(0, Math.min(100, opacityPercent)) * 255f / 100f);
        return (alpha << 24) | rgb;
    }

    private static Context getCenterContext(Object controller) {
        Object ctx = ReflectUtils.getField(controller, "mContext");
        return ctx instanceof Context ? (Context) ctx : null;
    }

    private static Context getPanelContext(Object panel) {
        Object view = ReflectUtils.getField(panel, "mView");
        return view instanceof View ? ((View) view).getContext() : null;
    }

    private static void applyToCenterController(Object controller, boolean animate) {
        try {
            Context context = getCenterContext(controller);
            Object behindView = ReflectUtils.getField(controller, "mBehindView");
            if (context == null || behindView == null) {
                return;
            }
            FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
            ModuleConfig config = ModuleConfig.load(context);
            if (!config.enabled || !config.controlCenterMaskEnabled) {
                return;
            }
            int targetColor = resolveMaskColor(context, config);
            Object existingDrawable = ReflectUtils.invokeNoArg(behindView, "getDrawableMZ");
            if (existingDrawable instanceof ScaledAlphaColorDrawable) {
                ScaledAlphaColorDrawable drawable = (ScaledAlphaColorDrawable) existingDrawable;
                cancelNightAnimator(controller);
                if (animate) {
                    int startColor = drawable.getBaseColor();
                    if (startColor != targetColor) {
                        ValueAnimator animator = ValueAnimator.ofObject(
                                new ArgbEvaluator(), startColor, targetColor);
                        animator.setDuration(NIGHT_CHANGE_ANIM_DURATION_MS);
                        animator.addUpdateListener(anim -> {
                            Object value = anim.getAnimatedValue();
                            if (value instanceof Integer) {
                                drawable.setBaseColor((Integer) value);
                            }
                        });
                        NIGHT_ANIMATORS.put(controller, animator);
                        animator.start();
                        return;
                    }
                }
                drawable.setBaseColor(targetColor);
                return;
            }
            cancelNightAnimator(controller);
            ScaledAlphaColorDrawable drawable = new ScaledAlphaColorDrawable(targetColor);
            Method setDrawableMz = behindView.getClass().getMethod("setDrawableMz", Drawable.class);
            setDrawableMz.invoke(behindView, drawable);
        } catch (Throwable error) {
            Log.w(TAG, "Failed to apply control center mask", error);
        }
    }

    private static void cancelNightAnimator(Object controller) {
        ValueAnimator previous = NIGHT_ANIMATORS.remove(controller);
        if (previous != null) {
            previous.cancel();
        }
    }

    private static Integer applyDimColorToPanel(Object panel) {
        try {
            Context context = getPanelContext(panel);
            if (context == null) {
                return null;
            }
            FlymeStatusBarSizer.ensureConfigRefreshObserver(context);
            ModuleConfig config = ModuleConfig.load(context);
            if (!config.enabled || !config.controlCenterMaskEnabled) {
                return null;
            }
            int color = resolveMaskColor(context, config);
            ReflectUtils.setIntField(panel, "mDimColor", color);
            return color;
        } catch (Throwable error) {
            Log.w(TAG, "Failed to apply classic panel dim color", error);
            return null;
        }
    }

    private static void refreshPanelDimLayer(Object panel) {
        try {
            Integer color = applyDimColorToPanel(panel);
            if (color == null) {
                return;
            }
            Object surface = ReflectUtils.getField(panel, "mBackgroundSurface");
            if (surface == null) {
                return;
            }
            float fraction = readPanelBlurFraction(panel);
            Method showDimLayer = panel.getClass().getDeclaredMethod("showBackgroundBlurDimLayer", float.class);
            showDimLayer.setAccessible(true);
            showDimLayer.invoke(panel, Color.alpha(color) == 0 ? 0.0f : fraction);
        } catch (Throwable error) {
            Log.w(TAG, "Failed to refresh classic panel dim layer", error);
        }
    }

    private static float readPanelBlurFraction(Object panel) {
        try {
            Object interactor = ReflectUtils.getField(panel, "mControlCenterInteractor");
            if (interactor == null) {
                return 1.0f;
            }
            Object flow = ReflectUtils.invokeNoArg(interactor, "getBlurFraction");
            if (flow == null) {
                return 1.0f;
            }
            Object pair = ReflectUtils.invokeNoArg(flow, "getValue");
            if (pair == null) {
                return 1.0f;
            }
            Object first = ReflectUtils.invokeNoArg(pair, "getFirst");
            return first instanceof Number ? ((Number) first).floatValue() : 1.0f;
        } catch (Throwable ignored) {
            return 1.0f;
        }
    }

    /**
     * Color drawable whose alpha scales proportionally with ScrimView.setViewAlpha()
     * instead of being overwritten by Drawable.setAlpha().
     */
    private static final class ScaledAlphaColorDrawable extends Drawable {
        private final Paint paint = new Paint();
        private int baseColor;
        private int viewAlpha = 255;

        ScaledAlphaColorDrawable(int color) {
            this.baseColor = color;
            updatePaint();
        }

        int getBaseColor() {
            return baseColor;
        }

        void setBaseColor(int color) {
            if (this.baseColor == color) {
                return;
            }
            this.baseColor = color;
            updatePaint();
            invalidateSelf();
        }

        private void updatePaint() {
            int baseAlpha = Color.alpha(baseColor);
            int effectiveAlpha = Math.round(baseAlpha * (viewAlpha / 255f));
            paint.setColor((baseColor & 0x00FFFFFF) | (effectiveAlpha << 24));
        }

        @Override
        public void draw(Canvas canvas) {
            if (paint.getAlpha() <= 0) {
                return;
            }
            canvas.drawRect(getBounds(), paint);
        }

        @Override
        public void setAlpha(int alpha) {
            int clamped = Math.max(0, Math.min(255, alpha));
            if (this.viewAlpha == clamped) {
                return;
            }
            this.viewAlpha = clamped;
            updatePaint();
            invalidateSelf();
        }

        @Override
        public int getAlpha() {
            return viewAlpha;
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
