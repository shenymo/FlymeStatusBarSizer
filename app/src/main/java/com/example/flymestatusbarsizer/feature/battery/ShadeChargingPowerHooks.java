package com.example.flymestatusbarsizer.feature.battery;

import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;
import com.example.flymestatusbarsizer.config.ModuleConfig;
import com.example.flymestatusbarsizer.util.ReflectUtils;

import java.lang.reflect.Method;
import java.util.WeakHashMap;

public final class ShadeChargingPowerHooks {
    private static final WeakHashMap<View, BatteryIcon> ICONS = new WeakHashMap<>();

    private ShadeChargingPowerHooks() {}

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> meter = Class.forName("com.android.systemui.battery.BatteryMeterView", false, loader);
            for (Method method : new Method[]{
                    meter.getDeclaredMethod("onBatteryLevelChanged", int.class, boolean.class),
                    meter.getDeclaredMethod("onBatteryUnknownStateChanged", boolean.class),
                    meter.getDeclaredMethod("onIsBatteryDefenderChanged", boolean.class),
                    meter.getDeclaredMethod("onIsIncompatibleChargingChanged", boolean.class),
                    meter.getDeclaredMethod("onConfigurationChanged", Configuration.class),
                    meter.getDeclaredMethod("updateColors", int.class, int.class, int.class),
                    meter.getDeclaredMethod("scaleBatteryMeterViews")}) {
                module.intercept(method, chain -> {
                    Object result = chain.proceed();
                    View view = (View) chain.getThisObject();
                    if ("batteryRemainingIcon".equals(FlymeStatusBarSizer.getSystemUiIdNameCompat(view))) {
                        BatteryIcon icon = ICONS.get(view);
                        if (icon == null && ReflectUtils.getField(view, "mBatteryIconView") instanceof ImageView image) {
                            icon = new BatteryIcon(image);
                            ICONS.put(view, icon);
                        }
                        if (icon != null) icon.update(view, ModuleConfig.load(view.getContext()));
                    }
                    return result;
                });
            }
        } catch (ReflectiveOperationException e) {
            Log.w("FlymeStatusBarSizer", "Unable to hook the shade header battery", e);
        }
    }

    public static void refresh() {
        ICONS.forEach((view, icon) -> icon.update(view, ModuleConfig.load(view.getContext())));
    }

    private static final class BatteryIcon {
        private final ChargingPowerDisplay display;
        private final Drawable powerDrawable = new Drawable() {
            private int alpha = 255;

            @Override public void draw(Canvas canvas) {
                display.draw(canvas, getBounds(), level, textTint, alpha);
            }
            @Override public int getAlpha() { return alpha; }
            @Override public void setAlpha(int alpha) {
                if (this.alpha == alpha) return;
                this.alpha = alpha;
                invalidateSelf();
            }
            @Override public void setColorFilter(ColorFilter colorFilter) {}
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        };

        private Drawable originalDrawable;
        private ViewGroup.LayoutParams originalLayout;
        private ViewGroup.LayoutParams powerLayout;
        private int level;
        private int textTint = Color.BLACK;

        BatteryIcon(ImageView image) {
            display = new ChargingPowerDisplay(image, view -> apply((ImageView) view));
        }

        void update(View meter, ModuleConfig config) {
            level = ReflectUtils.getIntField(meter, "mLevel", -1);
            textTint = ReflectUtils.getIntField(meter, "mTextColor", Color.BLACK);
            display.update(config.enabled && config.batteryChargingPowerEnabled && level >= 0
                    && !ReflectUtils.getBooleanField(meter, "mBatteryStateUnknown", false)
                    && !ReflectUtils.getBooleanField(meter, "mIsIncompatibleCharging", false)
                    && (config.batteryPowerAlwaysEnabled || (level < 100
                            && ReflectUtils.getBooleanField(meter, "mPluggedIn", false)
                            && !ReflectUtils.getBooleanField(meter, "mIsBatteryDefender", false))), config);
            if (display.isShowing() && ReflectUtils.getField(meter, "mBatteryIconView") instanceof ImageView image) {
                apply(image);
                image.invalidate();
            }
        }

        private void apply(ImageView image) {
            if (!display.isShowing()) {
                if (image.getDrawable() == powerDrawable) image.setImageDrawable(originalDrawable);
                if (powerLayout != null && image.getLayoutParams() == powerLayout) {
                    image.setLayoutParams(originalLayout);
                }
                originalDrawable = null;
                originalLayout = null;
                powerLayout = null;
                return;
            }
            if (image.getLayoutParams() != powerLayout
                    && image.getLayoutParams() instanceof LinearLayout.LayoutParams currentLayout) {
                originalLayout = currentLayout;
                powerLayout = new LinearLayout.LayoutParams(currentLayout);
            }
            if (powerLayout != null && (image.getLayoutParams() != powerLayout
                    || powerLayout.width != display.width() || powerLayout.height != display.height())) {
                powerLayout.width = display.width();
                powerLayout.height = display.height();
                image.setLayoutParams(powerLayout);
            }
            if (image.getDrawable() != powerDrawable) {
                originalDrawable = image.getDrawable();
                image.setImageDrawable(powerDrawable);
            }
        }
    }
}
