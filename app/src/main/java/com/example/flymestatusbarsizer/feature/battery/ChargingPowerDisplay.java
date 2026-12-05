package com.example.flymestatusbarsizer.feature.battery;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Display;
import android.view.View;
import android.view.ViewTreeObserver;

import com.example.flymestatusbarsizer.config.ModuleConfig;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class ChargingPowerDisplay implements View.OnAttachStateChangeListener {
    private static final long SAMPLE_INTERVAL_MS = 1_500;
    private static final File BATTERY_VOLTAGE = new File("/sys/class/power_supply/battery/voltage_now");
    private static final IntentFilter BATTERY_CHANGED = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
    private static final Executor SAMPLER = Executors.newSingleThreadExecutor();
    private static long lastSampleTime = -1;
    private static boolean voltageFileReadable = true;
    private static double lastReading = Double.NaN;

    private final WeakReference<View> target;
    private final Context context;
    private final BatteryManager battery;
    private final PowerManager power;
    private final Consumer<View> onSizeChanged;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ChargingPowerIconPainter painter = new ChargingPowerIconPainter();
    private final Rect bounds = new Rect();
    private final Rect preferredSize = new Rect();
    private final Runnable sample = this::sample;
    private final ViewTreeObserver.OnGlobalLayoutListener layoutListener = this::reconcile;
    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reconcile();
        }
    };

    private ViewTreeObserver observer;
    private boolean statusBarVisible = true;
    private boolean sampling;
    private int generation;
    private double watts = Double.NaN;
    private String label;
    private int fontWeight;
    private float textSizePx;

    public ChargingPowerDisplay(View view, Consumer<View> onSizeChanged) {
        target = new WeakReference<>(view);
        context = view.getContext();
        battery = context.getSystemService(BatteryManager.class);
        power = context.getSystemService(PowerManager.class);
        this.onSizeChanged = onSizeChanged;
        view.addOnAttachStateChangeListener(this);
    }

    public void update(boolean charging, ModuleConfig config) {
        View view = target.get();
        if (!charging || view == null || !view.isAttachedToWindow()) {
            stopObserving();
            return;
        }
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
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            context.registerReceiver(screenReceiver, filter);
        }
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
        if (label != null) {
            painter.draw(canvas, bounds, label, level, textSizePx, fontWeight, tint, drawableAlpha);
        }
    }

    @Override
    public void onViewAttachedToWindow(View view) {}

    @Override
    public void onViewDetachedFromWindow(View view) {
        stopObserving();
    }

    private void stopObserving() {
        if (observer != null) {
            if (observer.isAlive()) observer.removeOnGlobalLayoutListener(layoutListener);
            observer = null;
            context.unregisterReceiver(screenReceiver);
        }
        stopSampling();
        watts = Double.NaN;
        setLabel(null);
    }

    private boolean isVisible() {
        View view = target.get();
        if (observer == null || !statusBarVisible || view == null
                || !view.isShown() || view.getWindowVisibility() != View.VISIBLE) return false;
        Display display = view.getDisplay();
        return display != null && display.getState() == Display.STATE_ON && power.isInteractive();
    }

    private void reconcile() {
        if (!isVisible()) {
            stopSampling();
        } else if (!sampling) {
            sampling = true;
            main.post(sample);
        }
    }

    private void stopSampling() {
        if (!sampling) return;
        sampling = false;
        generation++;
        main.removeCallbacks(sample);
    }

    private void sample() {
        if (!isVisible()) {
            stopSampling();
            return;
        }
        int requestGeneration = generation;
        SAMPLER.execute(() -> {
            double reading = readSharedWatts();
            main.post(() -> acceptSample(requestGeneration, reading));
        });
    }

    private void acceptSample(int requestGeneration, double reading) {
        if (requestGeneration != generation) return;
        if (!isVisible()) {
            stopSampling();
            return;
        }
        watts = Double.isNaN(reading) || Double.isNaN(watts) ? reading : (watts + reading) / 2;
        String next = null;
        if (!Double.isNaN(watts)) {
            double displayWatts = Math.round(watts * 10) / 10.0;
            next = String.format(Locale.ROOT, Math.abs(displayWatts) < 100 ? "%.1fW" : "%.0fW",
                    displayWatts);
        }
        setLabel(next);
        main.postDelayed(sample, SAMPLE_INTERVAL_MS);
    }

    private void setLabel(String next) {
        if (java.util.Objects.equals(label, next)) return;
        label = next;
        View view = target.get();
        if (view != null) updateSizeAndInvalidate(view);
    }

    private void updateSizeAndInvalidate(View view) {
        int previousWidth = width();
        int previousHeight = height();
        if (label == null) {
            preferredSize.setEmpty();
        } else {
            painter.measure(label, textSizePx, fontWeight, preferredSize);
        }
        if (previousWidth != width() || previousHeight != height()) onSizeChanged.accept(view);
        view.invalidate();
    }

    private double readSharedWatts() {
        long now = SystemClock.elapsedRealtime();
        if (lastSampleTime < 0 || now - lastSampleTime >= 750) {
            lastReading = readWatts();
            lastSampleTime = now;
        }
        return lastReading;
    }

    private double readWatts() {
        try {
            Intent batteryChanged = context.registerReceiver(null, BATTERY_CHANGED);
            if (batteryChanged == null
                    || batteryChanged.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                            != BatteryManager.BATTERY_STATUS_CHARGING
                    || Settings.System.getInt(context.getContentResolver(), "mz_charger_bypass_status", 0) == 1) {
                return Double.NaN;
            }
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
