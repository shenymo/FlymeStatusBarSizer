package com.example.flymestatusbarsizer.feature.battery;

import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Display;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

import com.example.flymestatusbarsizer.config.ModuleConfig;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class ChargingPowerDisplay implements View.OnAttachStateChangeListener {
    private static final long SAMPLE_INTERVAL_MS = 1_500;
    private static final long MORPH_DURATION_MS = 220L;
    private static final PathInterpolator MORPH_INTERPOLATOR = new PathInterpolator(0.4f, 0f, 0.2f, 1f);
    private static final File BATTERY_VOLTAGE = new File("/sys/class/power_supply/battery/voltage_now");
    private static final String BYPASS_CHARGING_SETTING = "mz_charger_bypass_status";
    private static final PowerSampler SAMPLER = new PowerSampler();
    private static boolean voltageFileReadable = true;

    private final WeakReference<View> target;
    private final Context context;
    private final PowerManager power;
    private final Consumer<View> onSizeChanged;
    private final ChargingPowerIconPainter painter = new ChargingPowerIconPainter();
    private final ValueAnimator morphAnimator = new ValueAnimator();
    private final Rect bounds = new Rect();
    private final Rect preferredSize = new Rect();
    private final ViewTreeObserver.OnGlobalLayoutListener layoutListener = this::reconcile;

    private ViewTreeObserver observer;
    private boolean statusBarVisible = true;
    private boolean alwaysEnabled;
    private boolean charging;
    private String label;
    private String fadingLabel;
    private float pillFraction;
    private int fontWeight;
    private float textSizePx;

    public ChargingPowerDisplay(View view, Consumer<View> onSizeChanged) {
        target = new WeakReference<>(view);
        context = view.getContext();
        power = context.getSystemService(PowerManager.class);
        this.onSizeChanged = onSizeChanged;
        morphAnimator.setDuration(MORPH_DURATION_MS);
        morphAnimator.setInterpolator(MORPH_INTERPOLATOR);
        morphAnimator.addUpdateListener(animation -> {
            pillFraction = (float) animation.getAnimatedValue();
            if (pillFraction == 0f) fadingLabel = null;
            View current = target.get();
            if (current != null) updateSizeAndInvalidate(current);
        });
        view.addOnAttachStateChangeListener(this);
    }

    public void update(boolean enabled, ModuleConfig config) {
        View view = target.get();
        if (!enabled || view == null || !view.isAttachedToWindow()) {
            stopObserving();
            return;
        }
        alwaysEnabled = config.batteryPowerAlwaysEnabled;
        float sizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                config.batteryChargingPowerTextSizeSp, view.getResources().getDisplayMetrics());
        if (fontWeight != config.batteryChargingPowerFontWeight || textSizePx != sizePx) {
            fontWeight = config.batteryChargingPowerFontWeight;
            textSizePx = sizePx;
            updateSizeAndInvalidate(view);
        }
        if (observer == null) {
            observer = view.getViewTreeObserver();
            observer.addOnGlobalLayoutListener(layoutListener);
            SAMPLER.add(this);
        }
        SAMPLER.applyTo(this);
        reconcile();
    }

    public void setStatusBarVisible(boolean visible) {
        statusBarVisible = visible;
        reconcile();
    }

    public boolean isShowing() {
        return label != null;
    }

    public int width() {
        return preferredSize.width();
    }

    public int height() {
        return preferredSize.height();
    }

    public void draw(View view, Canvas canvas, int level, int tint, int drawableAlpha) {
        bounds.set(0, 0, view.getWidth(), view.getHeight());
        draw(canvas, bounds, level, tint, drawableAlpha);
    }

    void draw(Canvas canvas, Rect bounds, int level, int tint, int drawableAlpha) {
        String painterLabel = activePainterLabel();
        if (painterLabel != null) {
            painter.draw(canvas, bounds, painterLabel, pillFraction, level, textSizePx, fontWeight,
                    tint, drawableAlpha, charging);
        }
    }

    @Override
    public void onViewAttachedToWindow(View view) {}

    @Override
    public void onViewDetachedFromWindow(View view) {
        stopObserving();
    }

    private void stopObserving() {
        if (observer == null) return;
        if (observer.isAlive()) observer.removeOnGlobalLayoutListener(layoutListener);
        observer = null;
        SAMPLER.remove(this);
        setLabel(null, false);
    }

    private boolean isVisible() {
        View view = target.get();
        if (observer == null || !statusBarVisible || view == null
                || !view.isShown() || view.getWindowVisibility() != View.VISIBLE) return false;
        Display display = view.getDisplay();
        return display != null && display.getState() == Display.STATE_ON && power.isInteractive();
    }

    private void reconcile() {
        if (observer == null) return;
        if (morphAnimator.isStarted() && !isVisible()) morphAnimator.end();
        SAMPLER.reconcile();
    }

    private void setPowerLabel(String powerLabel, boolean onExternalPower, boolean charging) {
        String next = powerLabel == null ? "" : powerLabel;
        setLabel(alwaysEnabled || onExternalPower ? next : null, charging);
    }

    private void setLabel(String next, boolean charging) {
        if (Objects.equals(label, next) && this.charging == charging) return;
        String previousLabel = label;
        label = next;
        this.charging = charging;
        View view = target.get();
        boolean hadPower = previousLabel != null && !previousLabel.isEmpty();
        boolean hasPower = next != null && !next.isEmpty();
        float targetFraction = hasPower ? 1f : 0f;
        if (next == null || previousLabel == null || !isVisible()) {
            morphAnimator.cancel();
            fadingLabel = null;
            pillFraction = targetFraction;
        } else if (hadPower != hasPower) {
            morphAnimator.cancel();
            fadingLabel = hasPower ? null : previousLabel;
            morphAnimator.setFloatValues(pillFraction, targetFraction);
            morphAnimator.start();
            return;
        }
        if (view != null) updateSizeAndInvalidate(view);
    }

    private String activePainterLabel() {
        return fadingLabel != null ? fadingLabel : label;
    }

    private void updateSizeAndInvalidate(View view) {
        int previousWidth = width();
        int previousHeight = height();
        String painterLabel = activePainterLabel();
        if (painterLabel == null) {
            preferredSize.setEmpty();
        } else {
            painter.measure(painterLabel, pillFraction, textSizePx, fontWeight, preferredSize);
        }
        if (previousWidth != width() || previousHeight != height()) onSizeChanged.accept(view);
        view.invalidate();
    }

    private static final class PowerSampler {
        private final Set<ChargingPowerDisplay> displays = new HashSet<>();
        private final Handler main = new Handler(Looper.getMainLooper());
        private final Executor worker = Executors.newSingleThreadExecutor();
        private final Runnable sample = this::sample;
        private final BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                    if (isInitialStickyBroadcast()) return;
                    Intent previous = batteryState;
                    batteryState = intent;
                    if (plugType(previous) != plugType(intent)) {
                        resetPower();
                    } else if (batteryStatus(previous) != batteryStatus(intent)) {
                        stopSampling();
                        publish(label);
                    }
                }
                reconcile();
            }
        };
        private final ContentObserver bypassObserver = new ContentObserver(main) {
            @Override
            public void onChange(boolean selfChange) {
                if (context == null) return;
                boolean enabled = readBypassCharging();
                if (enabled == bypassCharging) return;
                bypassCharging = enabled;
                resetPower();
                reconcile();
            }
        };

        private Context context;
        private BatteryManager battery;
        private Intent batteryState;
        private boolean bypassCharging;
        private boolean sampling;
        private int generation;
        private double watts = Double.NaN;
        private String label;
        private boolean onExternalPower;

        void add(ChargingPowerDisplay display) {
            if (displays.isEmpty()) {
                context = display.context;
                battery = context.getSystemService(BatteryManager.class);
                IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
                filter.addAction(Intent.ACTION_SCREEN_ON);
                filter.addAction(Intent.ACTION_SCREEN_OFF);
                batteryState = context.registerReceiver(receiver, filter);
                context.getContentResolver().registerContentObserver(
                        Settings.System.getUriFor(BYPASS_CHARGING_SETTING), false, bypassObserver);
                bypassCharging = readBypassCharging();
                onExternalPower = !bypassCharging && isPluggedIn(batteryState);
            }
            displays.add(display);
        }

        void remove(ChargingPowerDisplay display) {
            displays.remove(display);
            if (displays.isEmpty()) {
                context.unregisterReceiver(receiver);
                context.getContentResolver().unregisterContentObserver(bypassObserver);
                context = null;
                battery = null;
                batteryState = null;
                label = null;
                onExternalPower = false;
            }
            reconcile();
        }

        private boolean readBypassCharging() {
            return Settings.System.getInt(context.getContentResolver(), BYPASS_CHARGING_SETTING, 0) == 1;
        }

        private void resetPower() {
            stopSampling();
            onExternalPower = !bypassCharging && isPluggedIn(batteryState);
            publish(null);
        }

        void reconcile() {
            if (!hasSamplingDisplays()) {
                stopSampling();
            } else if (!sampling) {
                sampling = true;
                main.post(sample);
            }
        }

        private boolean hasSamplingDisplays() {
            if (batteryState == null || bypassCharging) return false;
            for (ChargingPowerDisplay display : displays) {
                if ((onExternalPower || display.alwaysEnabled) && display.isVisible()) return true;
            }
            return false;
        }

        private void stopSampling() {
            watts = Double.NaN;
            if (!sampling) return;
            sampling = false;
            generation++;
            main.removeCallbacks(sample);
        }

        private void sample() {
            if (!hasSamplingDisplays()) {
                stopSampling();
                return;
            }
            int requestGeneration = generation;
            BatteryManager sampleBattery = battery;
            Intent state = batteryState;
            worker.execute(() -> {
                double reading = readPower(sampleBattery, state);
                main.post(() -> acceptSample(requestGeneration, reading));
            });
        }

        private void acceptSample(int requestGeneration, double reading) {
            if (requestGeneration != generation) return;
            if (!hasSamplingDisplays()) {
                stopSampling();
                return;
            }
            watts = Double.isNaN(reading) || Double.isNaN(watts) ? reading : (watts + reading) / 2;
            String powerLabel = null;
            if (!Double.isNaN(watts)) {
                double displayWatts = Math.round(Math.abs(watts) * 10) / 10.0;
                powerLabel = String.format(Locale.ROOT, displayWatts < 100 ? "%.1fW" : "%.0fW",
                        displayWatts);
            }
            publish(powerLabel);
            main.postDelayed(sample, SAMPLE_INTERVAL_MS);
        }

        private void publish(String powerLabel) {
            label = powerLabel;
            for (ChargingPowerDisplay display : displays) {
                applyTo(display);
            }
        }

        void applyTo(ChargingPowerDisplay display) {
            display.setPowerLabel(label, onExternalPower, onExternalPower && isCharging(batteryState));
        }
    }

    private static int plugType(Intent state) {
        return state == null ? 0 : state.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
    }

    private static int batteryStatus(Intent state) {
        return state == null ? BatteryManager.BATTERY_STATUS_UNKNOWN
                : state.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN);
    }

    private static boolean isPluggedIn(Intent state) {
        return plugType(state) != 0;
    }

    private static boolean isCharging(Intent state) {
        return plugType(state) != 0 && batteryStatus(state) == BatteryManager.BATTERY_STATUS_CHARGING;
    }

    public record BatteryState(boolean pluggedIn, boolean charging) {}

    public static BatteryState readBatteryState(Context context) {
        Intent state = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return state == null ? null : new BatteryState(plugType(state) != 0, isCharging(state));
    }

    private static double readPower(BatteryManager battery, Intent batteryChanged) {
        try {
            long microamps = battery.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (microamps == Long.MIN_VALUE) return Double.NaN;
            long microvolts = readVoltage(batteryChanged);
            return microvolts > 0 ? microamps * (microvolts / 1_000_000_000_000.0) : Double.NaN;
        } catch (RuntimeException unavailable) {
            return Double.NaN;
        }
    }

    private static long readVoltage(Intent batteryChanged) {
        if (voltageFileReadable) {
            try (BufferedReader reader = new BufferedReader(new FileReader(BATTERY_VOLTAGE))) {
                long microvolts = Long.parseLong(reader.readLine());
                if (microvolts > 0) return microvolts;
            } catch (IOException | NumberFormatException unavailable) {
                voltageFileReadable = BATTERY_VOLTAGE.canRead();
            }
        }
        return batteryChanged.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) * 1000L;
    }
}
