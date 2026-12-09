package com.example.flymestatusbarsizer.ui;

import static com.example.flymestatusbarsizer.config.SettingsStore.SIDE_GESTURE_FAR;
import static com.example.flymestatusbarsizer.config.SettingsStore.SIDE_GESTURE_INHERIT_LONG;
import static com.example.flymestatusbarsizer.config.SettingsStore.SIDE_GESTURE_LONG;
import static com.example.flymestatusbarsizer.config.SettingsStore.SIDE_GESTURE_SHORT;

import android.content.Context;
import android.content.SharedPreferences;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.CheckedTextView;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.feature.assistant.AssistantGestureGeometry;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.config.SideGestureTargetStore;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Interactive trigger-zone editor drawn above the settings screen. */
public final class SideGestureZoneOverlay {
    private static final int[] TIER_NAME_RES = {
            R.string.ed_sg_tier_near, R.string.ed_sg_tier_mid, R.string.ed_sg_tier_far
    };
    private static final int[] TIER_SHORT_RES = {
            R.string.ed_sg_tier_near_short, R.string.ed_sg_tier_mid_short, R.string.ed_sg_tier_far_short
    };
    private static final int[] ACTION_VALUES = {
            SettingsStore.SIDE_GESTURE_ACTION_NONE,
            SettingsStore.SIDE_GESTURE_ACTION_BACK,
            SettingsStore.SIDE_GESTURE_ACTION_HOME,
            SettingsStore.SIDE_GESTURE_ACTION_RECENTS,
            SettingsStore.SIDE_GESTURE_ACTION_LOCK_SCREEN,
            SettingsStore.SIDE_GESTURE_ACTION_END_CURRENT_TASK,
            SettingsStore.SIDE_GESTURE_ACTION_WINDOWMODE_PANEL,
            SettingsStore.SIDE_GESTURE_ACTION_WELT_WINDOW,
            SettingsStore.SIDE_GESTURE_ACTION_TASK_SWITCHER,
            SettingsStore.SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT,
            SettingsStore.SIDE_GESTURE_ACTION_TASK_SCALE,
            SettingsStore.SIDE_GESTURE_ACTION_QUICK_TOOLS,
            SettingsStore.SIDE_GESTURE_ACTION_APP_LAUNCHER,
            Integer.MIN_VALUE
    };
    private static final int[] ACTION_ICONS = {
            R.drawable.gesture_action_none,
            R.drawable.gesture_action_back,
            R.drawable.gesture_action_home,
            R.drawable.gesture_action_recents,
            R.drawable.gesture_action_lock,
            R.drawable.gesture_action_end_task,
            R.drawable.gesture_action_window_panel,
            R.drawable.gesture_action_welt_window,
            R.drawable.gesture_action_task_switcher,
            R.drawable.gesture_action_global_assistant,
            R.drawable.gesture_action_task_scale,
            R.drawable.gesture_action_quick_tools,
            R.drawable.gesture_action_app_launcher,
            R.drawable.gesture_action_open_app
    };
    private static final int[] ACTION_LABEL_RES = {
            R.string.ed_sg_act_none, R.string.ed_back, R.string.ed_sg_act_home,
            R.string.ed_sg_act_recents, R.string.ed_sg_act_lock_screen, R.string.ed_sg_act_end_task,
            R.string.ed_sg_act_window_panel, R.string.ed_sg_act_welt_window, R.string.ed_sg_act_task_switcher,
            R.string.ed_sg_act_global_assistant, R.string.ed_sg_act_task_scale,
            R.string.ed_sg_act_quick_tools, R.string.ed_sg_act_app_launcher, R.string.ed_sg_act_custom_open
    };
    private static final int[] ACTION_CATEGORY_RES = {
            R.string.ed_sg_cat_basic, R.string.ed_sg_cat_multitask,
            R.string.ed_sg_cat_apps, R.string.ed_sg_act_custom_open
    };
    private static final int[] ACTION_CATEGORY_STARTS = {0, 6, 11, 13};
    private static final int[] ACTION_CATEGORY_ENDS = {6, 11, 13, 14};
    private static final class ActionChoice {
        final int value;
        final String label;

        ActionChoice(int value, String label) {
            this.value = value;
            this.label = label;
        }
    }
    private static final int DRAG_NONE = 0;
    private static final int DRAG_SHORT = 1;
    private static final int DRAG_LONG = 2;
    private static final int DRAG_UP_ANGLE = 3;
    private static final int DRAG_DOWN_ANGLE = 4;
    private static final int DRAG_MIN_VERTICAL = 5;
    private static final int DRAG_FAR = 6;
    private static final int DRAG_FAN_SHORT_1 = 7;
    private static final int DRAG_FAN_SHORT_2 = 8;
    private static final int DRAG_FAN_LONG_1 = 9;
    private static final int DRAG_FAN_LONG_2 = 10;
    private static final int DRAG_FAN_LONG_3 = 11;
    private static final int DRAG_FAN_LONG_4 = 12;

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private final int accentColor;
    private final boolean cornerMode;
    private final boolean fanMode;
    private final Runnable onActionChanged;
    private final Runnable onClosed;
    private final OverlayView view;
    private int[][] actions;
    private int shortDistanceDp;
    private int longDistanceDp;
    private int farDistanceDp;
    private int upAngle;
    private int downAngle;
    private int minVerticalDp;
    private int fanCornerDistanceDp;
    private int[][] fanActions;
    private int[] fanShortBoundaries;
    private int[] fanLongBoundaries;
    private int[][] fanShortBoundariesBySide;
    private int[][] fanLongBoundariesBySide;
    private boolean leftSide = true;
    private boolean splitEnabled;
    private boolean farEnabled;
    private boolean attached;

    public SideGestureZoneOverlay(MainActivity activity, SharedPreferences prefs, int accentColor,
            boolean cornerMode,
            Runnable onActionChanged, Runnable onClosed) {
        this(activity, prefs, accentColor, cornerMode, false, onActionChanged, onClosed);
    }

    public SideGestureZoneOverlay(MainActivity activity, SharedPreferences prefs, int accentColor,
            boolean cornerMode, boolean fanMode, Runnable onActionChanged, Runnable onClosed) {
        this.activity = activity;
        this.prefs = prefs;
        this.accentColor = accentColor;
        this.cornerMode = cornerMode;
        this.fanMode = fanMode;
        this.onActionChanged = onActionChanged;
        this.onClosed = onClosed;
        this.view = new OverlayView(activity);
        loadFromPreferences();
    }

    public boolean show() {
        if (attached) return true;
        View decor = activity.getWindow().getDecorView();
        if (!(decor instanceof ViewGroup)) return false;
        ((ViewGroup) decor).addView(view, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        attached = true;
        return true;
    }

    public void close(boolean save) {
        if (!attached) return;
        if (save) saveToPreferences();
        attached = false;
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        if (onClosed != null) onClosed.run();
    }

    private void loadFromPreferences() {
        if (fanMode) {
            fanActions = SettingsStore.readSideGestureFanActions(prefs);
            actions = fanActions;
            shortDistanceDp = readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_DP,
                    SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_DP,
                    SettingsStore.MIN_ASSISTANT_GESTURE_DISTANCE_DP,
                    SettingsStore.MAX_ASSISTANT_GESTURE_DISTANCE_DP);
            longDistanceDp = Math.max(shortDistanceDp + 1,
                    readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                            SettingsStore.DEFAULT_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                            SettingsStore.MIN_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                            SettingsStore.MAX_ASSISTANT_GESTURE_LONG_DISTANCE_DP));
            fanCornerDistanceDp = readBounded(SettingsStore.KEY_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP, 0, 240);
            int[] shortDefaults = {SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_1,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_SHORT_BOUNDARY_2};
            int[] longDefaults = {SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_1,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_2,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_3,
                    SettingsStore.DEFAULT_SIDE_GESTURE_FAN_LONG_BOUNDARY_4};
            fanShortBoundariesBySide = new int[2][];
            fanLongBoundariesBySide = new int[2][];
            for (int side = 0; side < 2; side++) {
                fanShortBoundariesBySide[side] = SettingsStore.readSideGestureFanBoundaries(prefs,
                        SettingsStore.SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[side], shortDefaults);
                fanLongBoundariesBySide[side] = SettingsStore.readSideGestureFanBoundaries(prefs,
                        SettingsStore.SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[side], longDefaults);
            }
            fanShortBoundaries = fanShortBoundariesBySide[0];
            fanLongBoundaries = fanLongBoundariesBySide[0];
            splitEnabled = true;
            farEnabled = true;
            return;
        }
        if (cornerMode) {
            actions = SettingsStore.readCornerGestureActions(prefs, false);
            shortDistanceDp = readBounded(SettingsStore.KEY_CORNER_GESTURE_DISTANCE_DP,
                    SettingsStore.DEFAULT_CORNER_GESTURE_DISTANCE_DP, 0, 240);
            longDistanceDp = readBounded(SettingsStore.KEY_CORNER_GESTURE_LONG_DISTANCE_DP,
                    SettingsStore.DEFAULT_CORNER_GESTURE_LONG_DISTANCE_DP, shortDistanceDp + 1, 480);
            farDistanceDp = readBounded(SettingsStore.KEY_CORNER_GESTURE_FAR_DISTANCE_DP,
                    SettingsStore.DEFAULT_CORNER_GESTURE_FAR_DISTANCE_DP, longDistanceDp + 1, 720);
            splitEnabled = SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CORNER_GESTURE_SPLIT_ENABLED, false);
            farEnabled = splitEnabled && SettingsStore.readBoolean(prefs,
                    SettingsStore.KEY_CORNER_GESTURE_FAR_ENABLED, false);
            return;
        }
        actions = SettingsStore.readSideGestureActions(prefs, false);
        shortDistanceDp = readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_DP,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_DP,
                SettingsStore.MIN_ASSISTANT_GESTURE_DISTANCE_DP,
                SettingsStore.MAX_ASSISTANT_GESTURE_DISTANCE_DP);
        longDistanceDp = readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                SettingsStore.MIN_ASSISTANT_GESTURE_LONG_DISTANCE_DP,
                SettingsStore.MAX_ASSISTANT_GESTURE_LONG_DISTANCE_DP);
        splitEnabled = SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_DISTANCE_SPLIT_ENABLED);
        farEnabled = splitEnabled && SettingsStore.readBoolean(prefs,
                SettingsStore.KEY_ASSISTANT_GESTURE_FAR_ENABLED, false);
        if (farEnabled) {
            longDistanceDp = Math.max(shortDistanceDp + 1, longDistanceDp);
            farDistanceDp = SettingsStore.readSideGestureFarDistance(prefs, longDistanceDp);
        }
        upAngle = readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_UP_ANGLE,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_UP_ANGLE,
                SettingsStore.MIN_ASSISTANT_GESTURE_ANGLE, SettingsStore.MAX_ASSISTANT_GESTURE_ANGLE);
        downAngle = readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_DOWN_ANGLE,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_DOWN_ANGLE,
                SettingsStore.MIN_ASSISTANT_GESTURE_ANGLE, SettingsStore.MAX_ASSISTANT_GESTURE_ANGLE);
        minVerticalDp = readBounded(SettingsStore.KEY_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                SettingsStore.DEFAULT_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                SettingsStore.MIN_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                SettingsStore.MAX_ASSISTANT_GESTURE_MIN_VERTICAL_DP);
    }

    private int readBounded(String key, int defaultValue, int min, int max) {
        int value = SettingsStore.readInt(prefs, key, defaultValue);
        return Math.max(min, Math.min(max, value));
    }

    private void saveToPreferences() {
        SharedPreferences.Editor editor = prefs.edit();
        if (fanMode) {
            editor.putInt(SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_DP, shortDistanceDp)
                    .putInt(SettingsStore.KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP, longDistanceDp)
                    .putInt(SettingsStore.KEY_SIDE_GESTURE_FAN_CORNER_DISTANCE_DP,
                            fanCornerDistanceDp);
            fanShortBoundariesBySide[leftSide ? 0 : 1] = fanShortBoundaries;
            fanLongBoundariesBySide[leftSide ? 0 : 1] = fanLongBoundaries;
            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < fanShortBoundariesBySide[side].length; i++) {
                    editor.putInt(SettingsStore.SIDE_GESTURE_FAN_SHORT_BOUNDARY_KEYS[side][i],
                            fanShortBoundariesBySide[side][i]);
                }
                for (int i = 0; i < fanLongBoundariesBySide[side].length; i++) {
                    editor.putInt(SettingsStore.SIDE_GESTURE_FAN_LONG_BOUNDARY_KEYS[side][i],
                            fanLongBoundariesBySide[side][i]);
                }
            }
            for (int band = 0; band < fanActions.length; band++) {
                for (int slot = 0; slot < fanActions[band].length; slot++) {
                    editor.putInt(SettingsStore.SIDE_GESTURE_FAN_ACTION_KEYS[band][slot],
                            fanActions[band][slot]);
                }
            }
            saveFanTargets(editor);
            editor.apply();
            SettingsStore.notifyChanged(activity);
            if (onActionChanged != null) onActionChanged.run();
            return;
        }
        if (cornerMode) {
            editor.putInt(SettingsStore.KEY_CORNER_GESTURE_DISTANCE_DP, shortDistanceDp)
                    .putInt(SettingsStore.KEY_CORNER_GESTURE_LONG_DISTANCE_DP, longDistanceDp);
        } else {
            editor.putInt(SettingsStore.KEY_ASSISTANT_GESTURE_DISTANCE_DP, shortDistanceDp)
                    .putInt(SettingsStore.KEY_ASSISTANT_GESTURE_LONG_DISTANCE_DP, longDistanceDp)
                    .putInt(SettingsStore.KEY_ASSISTANT_GESTURE_UP_ANGLE, upAngle)
                    .putInt(SettingsStore.KEY_ASSISTANT_GESTURE_DOWN_ANGLE, downAngle)
                    .putInt(SettingsStore.KEY_ASSISTANT_GESTURE_MIN_VERTICAL_DP, minVerticalDp);
        }
        if (farEnabled) {
            editor.putInt(cornerMode ? SettingsStore.KEY_CORNER_GESTURE_FAR_DISTANCE_DP
                    : SettingsStore.KEY_ASSISTANT_GESTURE_FAR_DISTANCE_DP, farDistanceDp);
        }
        for (int tier = 0; tier < actions.length; tier++) {
            for (int slot = 0; slot < actions[tier].length; slot++) {
                String key = cornerMode ? SettingsStore.cornerGestureActionKey(tier, slot)
                        : SettingsStore.sideGestureActionKey(tier, slot);
                int action = actions[tier][slot];
                if (action == SIDE_GESTURE_INHERIT_LONG) editor.remove(key);
                else editor.putInt(key, action);
            }
        }
        List<SideGestureTargetStore.Target> storedTargets = SideGestureTargetStore.parse(
                SideGestureTargetStore.readRaw(prefs));
        List<SideGestureTargetStore.Target> assignedTargets = new ArrayList<>();
        int[][] otherActions = cornerMode ? SettingsStore.readSideGestureActions(prefs, false)
                : SettingsStore.readCornerGestureActions(prefs, false);
        for (SideGestureTargetStore.Target target : storedTargets) {
            boolean assigned = false;
            for (int[] tierActions : actions) {
                for (int action : tierActions) assigned |= action == target.id;
            }
            for (int[] tierActions : otherActions) {
                for (int action : tierActions) assigned |= action == target.id;
            }
            if (assigned) assignedTargets.add(target);
        }
        if (assignedTargets.size() != storedTargets.size()) {
            editor.putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                    SideGestureTargetStore.encode(assignedTargets));
        }
        editor.apply();
        SettingsStore.notifyChanged(activity);
        if (onActionChanged != null) onActionChanged.run();
    }

    private void saveFanTargets(SharedPreferences.Editor editor) {
        List<SideGestureTargetStore.Target> storedTargets = SideGestureTargetStore.parse(
                SideGestureTargetStore.readRaw(prefs));
        List<SideGestureTargetStore.Target> assignedTargets = new ArrayList<>();
        int[][] directionActions = SettingsStore.readSideGestureActions(prefs, false);
        int[][] cornerActions = SettingsStore.readCornerGestureActions(prefs, false);
        for (SideGestureTargetStore.Target target : storedTargets) {
            boolean assigned = false;
            for (int[] band : fanActions) for (int action : band) assigned |= action == target.id;
            for (int[] tier : directionActions) for (int action : tier) assigned |= action == target.id;
            for (int[] tier : cornerActions) for (int action : tier) assigned |= action == target.id;
            if (assigned) assignedTargets.add(target);
        }
        if (assignedTargets.size() != storedTargets.size()) {
            editor.putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                    SideGestureTargetStore.encode(assignedTargets));
        }
    }

    private final class OverlayView extends View {
        private final Paint thresholdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint longThresholdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint farThresholdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint farRegionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shortRegionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint longRegionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint longHandlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint farHandlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint controlPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint selectedControlPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF sideTrackControl = new RectF();
        private final RectF leftControl = new RectF();
        private final RectF rightControl = new RectF();
        private final RectF exitControl = new RectF();
        private final RectF saveControl = new RectF();
        private final RectF[][] actionLabelBounds = new RectF[3][10];
        private final RectF[] tierControls = {new RectF(), new RectF(), new RectF()};
        private final List<RectF> placedLabelRects = new ArrayList<>();
        private final List<RectF> handleExclusionRects = new ArrayList<>();
        private float density;
        private float scaledDensity;
        private float centerY;
        private float edge;
        private float direction;
        private float originX;
        private float scale;
        private float canvasSafeTop;
        private float canvasSafeBottom;
        private float hintBaselineY;
        private int dragging;
        private boolean sideControlTouchActive;
        private RectF pressedButtonControl;
        private int pressedTierControl = -1;
        private float dragOffsetX;
        private float dragOffsetY;
        private final int overlayBackgroundColor;
        private final int overlaySurfaceColor;
        private final int overlaySurfaceSoftColor;
        private final int overlayStrokeColor;
        private final int overlayTextColor;
        private final int overlayMutedColor;
        private final boolean isDarkTheme;
        private final Typeface regularTypeface;
        private final Typeface mediumTypeface;

        OverlayView(Context context) {
            super(context);
            density = getResources().getDisplayMetrics().density;
            scaledDensity = getResources().getDisplayMetrics().scaledDensity;
            overlayBackgroundColor = activity.backgroundColor();
            overlaySurfaceColor = activity.surfaceColor();
            overlaySurfaceSoftColor = activity.surfaceSoftColor();
            overlayStrokeColor = activity.strokeColor();
            overlayTextColor = activity.textColor();
            overlayMutedColor = activity.subtextColor();
            float luminance = (0.299f * Color.red(overlayBackgroundColor)
                    + 0.587f * Color.green(overlayBackgroundColor)
                    + 0.114f * Color.blue(overlayBackgroundColor)) / 255f;
            isDarkTheme = luminance < 0.5f;
            regularTypeface = Typeface.create("sans-serif", Typeface.NORMAL);
            mediumTypeface = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            setFocusable(false);
            thresholdPaint.setColor(0xFF3B82F6);
            thresholdPaint.setStyle(Paint.Style.STROKE);
            thresholdPaint.setStrokeWidth(dp(1.75f));
            thresholdPaint.setStrokeCap(Paint.Cap.ROUND);
            thresholdPaint.setStrokeJoin(Paint.Join.ROUND);
            longThresholdPaint.setColor(0xFFF59E0B);
            longThresholdPaint.setStyle(Paint.Style.STROKE);
            longThresholdPaint.setStrokeWidth(dp(1.75f));
            longThresholdPaint.setStrokeCap(Paint.Cap.ROUND);
            longThresholdPaint.setStrokeJoin(Paint.Join.ROUND);
            farThresholdPaint.set(longThresholdPaint);
            farThresholdPaint.setColor(0xFF10B981);
            shortRegionPaint.setColor(isDarkTheme ? 0x263B82F6 : 0x1A3B82F6);
            longRegionPaint.setColor(isDarkTheme ? 0x26F59E0B : 0x1AF59E0B);
            farRegionPaint.setColor(isDarkTheme ? 0x2610B981 : 0x1A10B981);
            handlePaint.setColor(0xFF2563EB);
            longHandlePaint.setColor(0xFFD97706);
            farHandlePaint.setColor(0xFF059669);
            controlPaint.setColor(overlaySurfaceColor);
            selectedControlPaint.setColor(accentColor);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(dp(1));
            strokePaint.setColor(overlayStrokeColor);
            guidePaint.setStyle(Paint.Style.STROKE);
            guidePaint.setStrokeWidth(dp(1));
            guidePaint.setColor(Color.argb(isDarkTheme ? 0x45 : 0x35,
                    Color.red(overlayMutedColor), Color.green(overlayMutedColor),
                    Color.blue(overlayMutedColor)));
            guidePaint.setPathEffect(new DashPathEffect(new float[]{dp(5), dp(5)}, 0));
            shadowPaint.setStyle(Paint.Style.FILL);
            shadowPaint.setColor(isDarkTheme ? 0x40000000 : 0x18000000);
            textPaint.setColor(overlayTextColor);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(mediumTypeface);
            labelBackgroundPaint.setColor(0xEB2563EB);
            for (int mode = 0; mode < actionLabelBounds.length; mode++) {
                for (int action = 0; action < actionLabelBounds[mode].length; action++) {
                    actionLabelBounds[mode][action] = new RectF();
                }
            }
            setBackgroundColor(Color.TRANSPARENT);
        }

        private void layoutControls(float width, float height, float top, float bottom) {
            float margin = dp(16);
            float controlTop = top + dp(10);
            float trackHeight = dp(42);
            float trackPad = dp(3);
            sideTrackControl.set(margin, controlTop, width - margin, controlTop + trackHeight);
            float halfTrack = (sideTrackControl.width() - trackPad * 2f) / 2f;
            leftControl.set(sideTrackControl.left + trackPad, sideTrackControl.top + trackPad,
                    sideTrackControl.left + trackPad + halfTrack, sideTrackControl.bottom - trackPad);
            rightControl.set(sideTrackControl.right - trackPad - halfTrack,
                    sideTrackControl.top + trackPad, sideTrackControl.right - trackPad,
                    sideTrackControl.bottom - trackPad);

            float tierTop = sideTrackControl.bottom + dp(8);
            float tierHeight = dp(52);
            float gap = dp(8);
            int count = farEnabled ? 3 : splitEnabled ? 2 : 1;
            float tierWidth = (width - margin * 2f - gap * (count - 1)) / count;
            for (int tier = 0; tier < tierControls.length; tier++) {
                RectF rect = tierControls[tier];
                if (tier >= count) {
                    rect.setEmpty();
                    continue;
                }
                float left = margin + tier * (tierWidth + gap);
                rect.set(left, tierTop, left + tierWidth, tierTop + tierHeight);
            }

            float buttonHeight = dp(46);
            float buttonBottom = bottom - dp(12);
            float buttonTop = buttonBottom - buttonHeight;
            float buttonGap = dp(10);
            float buttonWidth = (width - margin * 2f - buttonGap) / 2f;
            exitControl.set(margin, buttonTop, margin + buttonWidth, buttonBottom);
            saveControl.set(width - margin - buttonWidth, buttonTop, width - margin, buttonBottom);
            hintBaselineY = buttonTop - dp(12);

            canvasSafeTop = tierTop + tierHeight + dp(14);
            canvasSafeBottom = buttonTop - dp(32);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            float top = statusBarHeight();
            float bottom = height - navigationBarHeight();
            layoutControls(width, height, top, bottom);
            centerY = (canvasSafeTop + canvasSafeBottom) * 0.5f;
            edge = leftSide ? 0f : width;
            direction = leftSide ? 1f : -1f;
            originX = edge;
            scale = density;
            if (fanMode) {
                float maxRadius = Math.max(720f, longDistanceDp + fanCornerDistanceDp + 40f);
                scale = Math.min(density, (width - dp(32)) / maxRadius);
            }
            if (cornerMode) {
                centerY = canvasSafeBottom - dp(22);
                int maxDistance = farEnabled ? 720 : splitEnabled ? 480 : 240;
                scale = Math.min(density, Math.min((width - dp(28)) / maxDistance,
                        (centerY - canvasSafeTop - dp(16)) / maxDistance));
            }

            placedLabelRects.clear();
            handleExclusionRects.clear();
            canvas.drawColor(Color.argb(0xFA, Color.red(overlayBackgroundColor),
                    Color.green(overlayBackgroundColor), Color.blue(overlayBackgroundColor)));
            int save = canvas.save();
            canvas.clipRect(0, top, width, bottom);
            drawZones(canvas);
            canvas.restoreToCount(save);
            drawChromeScrims(canvas, width, top, bottom);
            drawControls(canvas, width);
        }

        private void drawChromeScrims(Canvas canvas, float width, float top, float bottom) {
            int solid = Color.argb(0xF5, Color.red(overlayBackgroundColor),
                    Color.green(overlayBackgroundColor), Color.blue(overlayBackgroundColor));
            int transparent = Color.argb(0x00, Color.red(overlayBackgroundColor),
                    Color.green(overlayBackgroundColor), Color.blue(overlayBackgroundColor));
            float topEnd = canvasSafeTop + dp(4);
            scrimPaint.setShader(new LinearGradient(0, top, 0, topEnd,
                    new int[]{solid, solid, transparent}, new float[]{0f, 0.78f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, top, width, topEnd, scrimPaint);

            float bottomStart = canvasSafeBottom - dp(6);
            scrimPaint.setShader(new LinearGradient(0, bottomStart, 0, bottom,
                    new int[]{transparent, solid, solid}, new float[]{0f, 0.32f, 1f},
                    Shader.TileMode.CLAMP));
            canvas.drawRect(0, bottomStart, width, bottom, scrimPaint);
            scrimPaint.setShader(null);
        }

        private void drawFanZones(Canvas canvas) {
            int side = leftSide ? 0 : 1;
            fanShortBoundaries = fanShortBoundariesBySide[side];
            fanLongBoundaries = fanLongBoundariesBySide[side];
            float shortRadius = shortDistanceDp * scale;
            float longRadius = longDistanceDp * scale;
            float cornerRadius = (longDistanceDp + fanCornerDistanceDp) * scale;
            drawFanBand(canvas, shortRadius, longRadius, fanShortBoundaries,
                    shortRegionPaint, thresholdPaint, 0);
            drawFanBand(canvas, longRadius, cornerRadius, fanLongBoundaries,
                    longRegionPaint, longThresholdPaint, 1);
            drawFanBand(canvas, cornerRadius, Float.POSITIVE_INFINITY, new int[]{0},
                    farRegionPaint, farThresholdPaint, 2);
            drawFanThreshold(canvas, shortRadius, thresholdPaint, handlePaint, DRAG_SHORT);
            drawFanThreshold(canvas, longRadius, longThresholdPaint, longHandlePaint, DRAG_LONG);
            drawFanThreshold(canvas, cornerRadius, farThresholdPaint, farHandlePaint, DRAG_FAR);
            drawFanBoundaryLines(canvas, shortRadius, longRadius, fanShortBoundaries, thresholdPaint);
            drawFanBoundaryLines(canvas, longRadius, cornerRadius, fanLongBoundaries, longThresholdPaint);
            drawFanBoundaryHandles(canvas, shortRadius, fanShortBoundaries, 0);
            drawFanBoundaryHandles(canvas, longRadius, fanLongBoundaries, 1);
            if (dragging == DRAG_SHORT || dragging == DRAG_LONG || dragging == DRAG_FAR) {
                int dragDist = dragging == DRAG_SHORT ? shortDistanceDp
                        : dragging == DRAG_LONG ? longDistanceDp : longDistanceDp + fanCornerDistanceDp;
                Paint dragPaint = dragging == DRAG_SHORT ? handlePaint
                        : dragging == DRAG_LONG ? longHandlePaint : farHandlePaint;
                drawLiveDistanceBadge(canvas, originX + direction * dragDist * scale, centerY,
                        dragging == DRAG_FAR ? "+" + fanCornerDistanceDp + " dp" : dragDist + " dp",
                        dragPaint);
            }
        }

        private void drawFanBand(Canvas canvas, float inner, float outer, int[] boundaries,
                Paint fill, Paint stroke, int mode) {
            int side = leftSide ? 0 : 1;
            float radius = Float.isFinite(outer) ? outer : Math.max(getWidth(), getHeight());
            int zones = boundaries.length + 1;
            for (int zone = 0; zone < zones; zone++) {
                float start = zone == 0 ? -90f : boundaries[zone - 1] / 10f;
                float end = zone == boundaries.length ? 90f : boundaries[zone] / 10f;
                Path path = new Path();
                float sx = (float) Math.cos(Math.toRadians(start));
                float sy = (float) Math.sin(Math.toRadians(start));
                path.moveTo(sx * inner, sy * inner);
                path.lineTo(sx * radius, sy * radius);
                RectF oval = new RectF(-radius, -radius, radius, radius);
                path.arcTo(oval, start, end - start);
                float ex = (float) Math.cos(Math.toRadians(end));
                float ey = (float) Math.sin(Math.toRadians(end));
                path.lineTo(ex * inner, ey * inner);
                if (inner > 0f) {
                    path.arcTo(new RectF(-inner, -inner, inner, inner), end, start - end);
                } else path.lineTo(0f, 0f);
                path.close();
                Matrix transform = new Matrix();
                transform.setScale(direction, 1f);
                transform.postTranslate(originX, centerY);
                path.transform(transform);
                canvas.drawPath(path, fill);
                canvas.drawPath(path, stroke);
                float labelRadius = (inner + Math.min(radius, inner + dp(180))) * 0.5f;
                float labelAngle = (start + end) * 0.5f;
                float labelX = originX + direction * (float) Math.cos(Math.toRadians(labelAngle)) * labelRadius;
                float labelY = centerY + (float) Math.sin(Math.toRadians(labelAngle)) * labelRadius;
                int slot = fanSlot(mode, zone, side);
                Paint badgePaint = mode == 0 ? handlePaint : mode == 1 ? longHandlePaint : farHandlePaint;
                drawArcActionLabel(canvas, actionLabelForFan(mode, zone, side), labelX, labelY,
                        badgePaint, mode, slot);
            }
        }

        private void drawFanThreshold(Canvas canvas, float radius, Paint paint, Paint handle, int dragId) {
            RectF oval = new RectF(originX - radius, centerY - radius,
                    originX + radius, centerY + radius);
            canvas.drawArc(oval, leftSide ? -90f : 90f, 180f, false, paint);
            float x = originX + direction * radius;
            drawHandle(canvas, x, centerY, dp(12.5f), dp(7), handle, dragging == dragId);
        }

        private void drawFanBoundaryHandles(Canvas canvas, float radius, int[] boundaries, int mode) {
            float outer = mode == 0 ? longDistanceDp * scale
                    : (longDistanceDp + fanCornerDistanceDp) * scale;
            float handleRadius = (radius + outer) * 0.5f;
            for (int i = 0; i < boundaries.length; i++) {
                float angle = boundaries[i] / 10f;
                float x = originX + direction * (float) Math.cos(Math.toRadians(angle)) * handleRadius;
                float y = centerY + (float) Math.sin(Math.toRadians(angle)) * handleRadius;
                int dragId = mode == 0 ? DRAG_FAN_SHORT_1 + i : DRAG_FAN_LONG_1 + i;
                drawHandle(canvas, x, y, dp(11.5f), dp(6.5f),
                        mode == 0 ? handlePaint : longHandlePaint, dragging == dragId);
                drawGeometryLabel(canvas, x, y - (y < centerY ? dp(22) : -dp(22)),
                        angleText(boundaries[i]) + "°", dragging == dragId);
            }
        }

        private void drawFanBoundaryLines(Canvas canvas, float inner, float outer,
                int[] boundaries, Paint paint) {
            for (int boundary : boundaries) {
                float angle = boundary / 10f;
                float cos = (float) Math.cos(Math.toRadians(angle));
                float sin = (float) Math.sin(Math.toRadians(angle));
                canvas.drawLine(originX + direction * cos * inner, centerY + sin * inner,
                        originX + direction * cos * outer, centerY + sin * outer, paint);
            }
        }

        private void drawHandle(Canvas canvas, float x, float y, float outerRadius,
                float innerRadius, Paint corePaint, boolean active) {
            float pad = dp(4);
            handleExclusionRects.add(new RectF(x - outerRadius - pad, y - outerRadius - pad,
                    x + outerRadius + pad, y + outerRadius + pad));
            if (active) {
                int c = corePaint.getColor();
                labelBackgroundPaint.setColor(Color.argb(0x36, Color.red(c), Color.green(c), Color.blue(c)));
                canvas.drawCircle(x, y, outerRadius + dp(7), labelBackgroundPaint);
            }
            canvas.drawCircle(x, y + dp(1.5f), outerRadius + dp(0.5f), shadowPaint);
            controlPaint.setColor(overlaySurfaceColor);
            canvas.drawCircle(x, y, outerRadius, controlPaint);
            strokePaint.setColor(active ? corePaint.getColor() : overlayStrokeColor);
            strokePaint.setStrokeWidth(active ? dp(1.5f) : dp(1));
            canvas.drawCircle(x, y, outerRadius, strokePaint);
            canvas.drawCircle(x, y, active ? innerRadius + dp(1) : innerRadius, corePaint);
        }

        private void drawLiveDistanceBadge(Canvas canvas, float x, float y, String text, Paint accent) {
            textPaint.setTypeface(mediumTypeface);
            textPaint.setTextSize(12f * scaledDensity);
            float halfWidth = textPaint.measureText(text) / 2f + dp(9);
            Paint.FontMetrics metrics = textPaint.getFontMetrics();
            float textHeight = metrics.descent - metrics.ascent;
            float pillHeight = textHeight + dp(8);
            float labelX = Math.max(halfWidth + dp(10),
                    Math.min(getWidth() - halfWidth - dp(10), x));
            float labelY = Math.max(canvasSafeTop + pillHeight / 2f, y - dp(30));
            float top = labelY - pillHeight / 2f;
            float bottom = labelY + pillHeight / 2f;
            float radius = pillHeight / 2f;
            canvas.drawRoundRect(labelX - halfWidth, top + dp(1.5f),
                    labelX + halfWidth, bottom + dp(1.5f), radius, radius, shadowPaint);
            int c = accent.getColor();
            labelBackgroundPaint.setColor(Color.argb(0xF5, Color.red(c), Color.green(c), Color.blue(c)));
            canvas.drawRoundRect(labelX - halfWidth, top, labelX + halfWidth, bottom,
                    radius, radius, labelBackgroundPaint);
            textPaint.setColor(Color.WHITE);
            float baseline = labelY - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(text, labelX, baseline, textPaint);
        }

        private void drawZones(Canvas canvas) {
            for (int mode = 0; mode < actionLabelBounds.length; mode++) {
                for (int action = 0; action < actionLabelBounds[mode].length; action++) {
                    actionLabelBounds[mode][action].setEmpty();
                }
            }
            if (fanMode) {
                canvas.drawLine(originX, centerY, originX + direction * getWidth(), centerY, guidePaint);
                drawFanZones(canvas);
                return;
            }
            if (cornerMode) {
                drawCornerZones(canvas);
                return;
            }
            canvas.drawLine(originX, centerY, originX + direction * getWidth(), centerY, guidePaint);
            AssistantGestureGeometry geometry = new AssistantGestureGeometry(shortDistanceDp,
                    angleDegrees(upAngle), angleDegrees(downAngle), minVerticalDp);
            int[] distances = {shortDistanceDp, longDistanceDp, farDistanceDp};
            Paint[] fills = {shortRegionPaint, longRegionPaint, farRegionPaint};
            Paint[] strokes = {thresholdPaint, longThresholdPaint, farThresholdPaint};
            Paint[] handles = {handlePaint, longHandlePaint, farHandlePaint};
            int[] dragIds = {DRAG_SHORT, DRAG_LONG, DRAG_FAR};
            int count = farEnabled ? 3 : splitEnabled ? 2 : 1;
            Matrix transform = new Matrix();
            transform.setScale(direction * scale, scale);
            transform.postTranslate(originX, centerY);
            for (int tier = 0; tier < count; tier++) {
                float outer = tier + 1 < count ? distances[tier + 1] : Float.POSITIVE_INFINITY;
                strokes[tier].setStrokeWidth(dragging == dragIds[tier] ? dp(2.3f) : dp(1.75f));
                for (int zone = 0; zone < 3; zone++) {
                    Path path = geometry.region(zone, distances[tier], outer, getWidth() / scale,
                            (centerY - statusBarHeight()) / scale,
                            (getHeight() - navigationBarHeight() - centerY) / scale);
                    path.transform(transform);
                    canvas.drawPath(path, fills[tier]);
                    canvas.drawPath(path, strokes[tier]);
                }
            }
            // Draw origin anchor on screen edge
            int originColor = handlePaint.getColor();
            labelBackgroundPaint.setColor(Color.argb(0x38, Color.red(originColor),
                    Color.green(originColor), Color.blue(originColor)));
            canvas.drawCircle(originX, centerY, dp(10), labelBackgroundPaint);
            canvas.drawCircle(originX, centerY, dp(4.5f), handlePaint);
            handleExclusionRects.add(new RectF(originX - dp(12), centerY - dp(12),
                    originX + dp(12), centerY + dp(12)));

            // Draw all draggable handles first so action labels avoid them
            for (int tier = 0; tier < count; tier++) {
                drawThreshold(canvas, distances[tier], strokes[tier], handles[tier], dragIds[tier]);
            }
            drawGeometryHandles(canvas);

            // Draw action labels cleanly inside each tier's zone
            int offset = leftSide ? 0 : 3;
            float widthDp = getWidth() / scale;
            if (!splitEnabled || longDistanceDp > shortDistanceDp) {
                float outerDp = splitEnabled ? longDistanceDp : widthDp;
                drawActionLabels(canvas, shortDistanceDp, outerDp, handlePaint, offset, SIDE_GESTURE_SHORT);
            }
            if (splitEnabled) {
                float innerDp = Math.max(shortDistanceDp, longDistanceDp);
                float outerDp = farEnabled ? farDistanceDp : widthDp;
                drawActionLabels(canvas, innerDp, outerDp, longHandlePaint, offset, SIDE_GESTURE_LONG);
            }
            if (farEnabled) {
                drawActionLabels(canvas, farDistanceDp, widthDp, farHandlePaint, offset, SIDE_GESTURE_FAR);
            }

            // Show live floating distance badge while dragging a distance handle
            if (dragging == DRAG_SHORT || dragging == DRAG_LONG || dragging == DRAG_FAR) {
                int tier = dragging == DRAG_SHORT ? 0 : dragging == DRAG_LONG ? 1 : 2;
                drawLiveDistanceBadge(canvas, handleX(distances[tier]), centerY,
                        distances[tier] + " dp", handles[tier]);
            }
        }

        private void drawCornerZones(Canvas canvas) {
            int slot = leftSide ? 0 : 1;
            int count = farEnabled ? 3 : splitEnabled ? 2 : 1;
            int[] distances = fanMode
                    ? new int[]{shortDistanceDp, longDistanceDp, longDistanceDp + fanCornerDistanceDp}
                    : new int[]{shortDistanceDp, longDistanceDp, farDistanceDp};
            Paint[] fills = {shortRegionPaint, longRegionPaint, farRegionPaint};
            Paint[] strokes = {thresholdPaint, longThresholdPaint, farThresholdPaint};
            Paint[] handles = {handlePaint, longHandlePaint, farHandlePaint};
            int[] dragIds = {DRAG_SHORT, DRAG_LONG, DRAG_FAR};
            float outerLimit = (float) Math.hypot(getWidth(), centerY - statusBarHeight()) / scale;
            float startAngle = leftSide ? 270f : 180f;
            for (int tier = 0; tier < count; tier++) {
                float inner = distances[tier] * scale;
                float outer = (tier + 1 < count ? distances[tier + 1] : outerLimit) * scale;
                Path region = new Path();
                region.arcTo(originX - outer, centerY - outer, originX + outer,
                        centerY + outer, startAngle, 90f, true);
                if (inner > 0f) {
                    region.arcTo(originX - inner, centerY - inner, originX + inner,
                            centerY + inner, startAngle + 90f, -90f, false);
                } else {
                    region.lineTo(originX, centerY);
                }
                region.close();
                canvas.drawPath(region, fills[tier]);
                drawThreshold(canvas, distances[tier], strokes[tier], handles[tier], dragIds[tier]);
            }
            for (int tier = 0; tier < count; tier++) {
                float inner = distances[tier] * scale;
                float labelRadius = tier + 1 < count
                        ? (distances[tier] + distances[tier + 1]) * 0.5f * scale
                        : inner + dp(56);
                drawArcActionLabel(canvas, (splitEnabled ? I18n.get(TIER_NAME_RES[tier]) + " · " : "")
                                + actionLabel(slot, tier),
                        originX + direction * labelRadius * 0.86f,
                        centerY - labelRadius * 0.36f, handles[tier], tier, slot);
            }
            int originColor = handlePaint.getColor();
            labelBackgroundPaint.setColor(Color.argb(0x38, Color.red(originColor),
                    Color.green(originColor), Color.blue(originColor)));
            canvas.drawCircle(originX, centerY, dp(10), labelBackgroundPaint);
            canvas.drawCircle(originX, centerY, dp(4.5f), handlePaint);
            textPaint.setTypeface(regularTypeface);
            textPaint.setTextSize(11f * scaledDensity);
            textPaint.setColor(overlayMutedColor);
            textPaint.setTextAlign(leftSide ? Paint.Align.LEFT : Paint.Align.RIGHT);
            canvas.drawText(I18n.get(R.string.ed_sg_corner_origin_demo), originX + direction * dp(14),
                    centerY + dp(18), textPaint);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(mediumTypeface);
            if (dragging == DRAG_SHORT || dragging == DRAG_LONG || dragging == DRAG_FAR) {
                int tier = dragging == DRAG_SHORT ? 0 : dragging == DRAG_LONG ? 1 : 2;
                float hx = handleX(distances[tier]);
                float hy = centerY - distances[tier] * scale * 0.7071f;
                drawLiveDistanceBadge(canvas, hx, hy, distances[tier] + " dp", handles[tier]);
            }
        }

        private float directionBandY(float x, boolean upper) {
            float angle = (float) Math.tan(Math.toRadians(angleDegrees(upper ? upAngle : downAngle)));
            return Math.max(minVerticalDp, x * angle);
        }

        private float screenX(float distanceDp) {
            return originX + direction * distanceDp * scale;
        }

        private void drawThreshold(Canvas canvas, int distanceDp, Paint paint, Paint handle, int dragId) {
            if (cornerMode) {
                float radius = distanceDp * scale;
                paint.setStrokeWidth(dragging == dragId ? dp(2.3f) : dp(1.75f));
                canvas.drawArc(originX - radius, centerY - radius, originX + radius,
                        centerY + radius, leftSide ? 270f : 180f, 90f, false, paint);
            }
            float x = handleX(distanceDp);
            float y = cornerMode ? centerY - distanceDp * scale * 0.7071f : centerY;
            drawHandle(canvas, x, y, dp(12.5f), dp(7), handle, dragging == dragId);
        }

        private void drawGeometryHandles(Canvas canvas) {
            float angleDistance = angleHandleDistanceDp();
            float angleX = screenX(angleDistance);
            float upY = centerY - angleDistance
                    * (float) Math.tan(Math.toRadians(angleDegrees(upAngle))) * scale;
            float downY = centerY + angleDistance
                    * (float) Math.tan(Math.toRadians(angleDegrees(downAngle))) * scale;
            drawHandle(canvas, angleX, upY, dp(12f), dp(6.5f), handlePaint, dragging == DRAG_UP_ANGLE);
            drawHandle(canvas, angleX, downY, dp(12f), dp(6.5f), handlePaint, dragging == DRAG_DOWN_ANGLE);
            float verticalDistance = Math.max(32f, Math.min(shortDistanceDp,
                    getWidth() / scale * 0.18f));
            float verticalX = screenX(verticalDistance);
            float upperMinY = centerY - minVerticalDp * scale;
            float lowerMinY = centerY + minVerticalDp * scale;
            drawHandle(canvas, verticalX, upperMinY, dp(10.5f), dp(5.5f),
                    longHandlePaint, dragging == DRAG_MIN_VERTICAL);
            drawHandle(canvas, verticalX, lowerMinY, dp(10.5f), dp(5.5f),
                    longHandlePaint, dragging == DRAG_MIN_VERTICAL);
            drawGeometryLabel(canvas, angleX, upY - dp(22), I18n.get(R.string.ed_sg_geo_up, angleText(upAngle)),
                    dragging == DRAG_UP_ANGLE);
            drawGeometryLabel(canvas, angleX, downY + dp(22), I18n.get(R.string.ed_sg_geo_down, angleText(downAngle)),
                    dragging == DRAG_DOWN_ANGLE);
            drawGeometryLabel(canvas, verticalX, upperMinY - dp(20), I18n.get(R.string.ed_sg_geo_vert, minVerticalDp),
                    dragging == DRAG_MIN_VERTICAL);
        }

        private void drawGeometryLabel(Canvas canvas, float x, float y, String text, boolean active) {
            textPaint.setTypeface(mediumTypeface);
            textPaint.setTextSize(10.5f * scaledDensity);
            float halfWidth = textPaint.measureText(text) / 2f + dp(7);
            Paint.FontMetrics metrics = textPaint.getFontMetrics();
            float pillHeight = (metrics.descent - metrics.ascent) + dp(6);
            float cx = Math.max(halfWidth + dp(8), Math.min(getWidth() - halfWidth - dp(8), x));
            float cy = Math.max(canvasSafeTop + pillHeight / 2f,
                    Math.min(canvasSafeBottom - pillHeight / 2f, y));
            RectF rect = new RectF(cx - halfWidth, cy - pillHeight / 2f,
                    cx + halfWidth, cy + pillHeight / 2f);
            placedLabelRects.add(rect);
            float radius = pillHeight / 2f;
            canvas.drawRoundRect(rect.left, rect.top + dp(1), rect.right, rect.bottom + dp(1),
                    radius, radius, shadowPaint);
            labelBackgroundPaint.setColor(active ? accentColor
                    : (isDarkTheme ? 0xE6333B48 : 0xE6222A36));
            canvas.drawRoundRect(rect, radius, radius, labelBackgroundPaint);
            textPaint.setColor(Color.WHITE);
            float baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(text, rect.centerX(), baseline, textPaint);
        }

        private float angleHandleDistanceDp() {
            float widthDp = getWidth() / scale;
            float upNeed = minVerticalDp
                    / (float) Math.tan(Math.toRadians(Math.max(1f, angleDegrees(upAngle))));
            float downNeed = minVerticalDp
                    / (float) Math.tan(Math.toRadians(Math.max(1f, angleDegrees(downAngle))));
            float verticalLimit = Math.min((centerY - canvasSafeTop - dp(24)) / scale,
                    (canvasSafeBottom - centerY - dp(24)) / scale);
            verticalLimit = Math.max(40f, verticalLimit);
            float upLimit = verticalLimit
                    / (float) Math.tan(Math.toRadians(angleDegrees(upAngle)));
            float downLimit = verticalLimit
                    / (float) Math.tan(Math.toRadians(angleDegrees(downAngle)));
            float availableDistance = Math.min(widthDp * 0.68f, Math.min(upLimit, downLimit));
            float desiredDistance = Math.max(shortDistanceDp + 56f,
                    Math.max(120f, Math.max(upNeed, downNeed) + 16f));
            return Math.max(1f, Math.min(availableDistance, desiredDistance));
        }

        private float angleDegrees(int angleTenths) {
            return angleTenths / 10f;
        }

        private String angleText(int angleTenths) {
            return angleTenths % 10 == 0
                    ? Integer.toString(angleTenths / 10)
                    : (angleTenths / 10) + "." + (angleTenths % 10);
        }

        private void drawActionLabels(Canvas canvas, float innerDp, float outerDp, Paint badgePaint,
                int actionOffset, int tier) {
            float widthDp = getWidth() / scale;
            float clampedOuter = Math.min(widthDp, outerDp);
            float horizontalX = clampedOuter > innerDp + 16f
                    ? (innerDp + clampedOuter) * 0.5f
                    : Math.min(widthDp - 36f, innerDp + 44f);
            float effectiveOuter = outerDp < widthDp ? outerDp : Math.min(widthDp, innerDp + 130f);
            float midRadius = (innerDp + Math.max(innerDp + 32f, effectiveOuter)) * 0.5f;

            float upDeg = Math.min(72f, Math.max(angleDegrees(upAngle) + 18f, 48f));
            float upX = Math.max(shortDistanceDp * 0.35f + 22f,
                    Math.min(widthDp - 36f, midRadius * (float) Math.cos(Math.toRadians(upDeg))));
            float upMinY = Math.max(directionBandY(upX, true) + 22f,
                    (float) Math.sqrt(Math.max(0f, innerDp * innerDp - upX * upX)) + 18f);
            float upYDp = Math.max(upMinY, midRadius * (float) Math.sin(Math.toRadians(upDeg)));

            float downDeg = Math.min(72f, Math.max(angleDegrees(downAngle) + 18f, 48f));
            float downX = Math.max(shortDistanceDp * 0.35f + 22f,
                    Math.min(widthDp - 36f, midRadius * (float) Math.cos(Math.toRadians(downDeg))));
            float downMinY = Math.max(directionBandY(downX, false) + 22f,
                    (float) Math.sqrt(Math.max(0f, innerDp * innerDp - downX * downX)) + 18f);
            float downYDp = Math.max(downMinY, midRadius * (float) Math.sin(Math.toRadians(downDeg)));

            String prefix = splitEnabled ? I18n.get(TIER_SHORT_RES[tier]) + " · " : "";
            drawArcActionLabel(canvas, prefix + actionLabel(actionOffset, tier),
                    screenX(horizontalX), centerY, badgePaint, tier, actionOffset);
            drawArcActionLabel(canvas, prefix + actionLabel(actionOffset + 1, tier),
                    screenX(upX), centerY - upYDp * scale, badgePaint, tier, actionOffset + 1);
            drawArcActionLabel(canvas, prefix + actionLabel(actionOffset + 2, tier),
                    screenX(downX), centerY + downYDp * scale, badgePaint, tier, actionOffset + 2);
        }

        private void drawArcActionLabel(Canvas canvas, String text, float x, float y,
                Paint badgePaint, int mode, int actionIndex) {
            textPaint.setTypeface(mediumTypeface);
            textPaint.setTextSize(12.5f * scaledDensity);
            float halfWidth = textPaint.measureText(text) / 2f + dp(10);
            Paint.FontMetrics metrics = textPaint.getFontMetrics();
            float pillHeight = (metrics.descent - metrics.ascent) + dp(10);
            RectF rect = placeLabelRect(x, y, halfWidth * 2f, pillHeight,
                    canvasSafeTop, canvasSafeBottom);
            placedLabelRects.add(rect);

            float radius = pillHeight / 2f;
            canvas.drawRoundRect(rect.left, rect.top + dp(1.5f), rect.right, rect.bottom + dp(1.5f),
                    radius, radius, shadowPaint);
            int c = badgePaint.getColor();
            labelBackgroundPaint.setColor(Color.argb(0xEB, Color.red(c), Color.green(c), Color.blue(c)));
            canvas.drawRoundRect(rect, radius, radius, labelBackgroundPaint);
            strokePaint.setColor(0x40FFFFFF);
            strokePaint.setStrokeWidth(dp(0.8f));
            canvas.drawRoundRect(rect, radius, radius, strokePaint);

            actionLabelBounds[mode][actionIndex].set(rect);
            textPaint.setColor(Color.WHITE);
            float baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(text, rect.centerX(), baseline, textPaint);
        }

        private RectF placeLabelRect(float cx, float cy, float width, float height,
                float minY, float maxY) {
            float marginX = dp(10);
            float halfW = width / 2f;
            float halfH = height / 2f;
            float baseX = Math.max(marginX + halfW, Math.min(getWidth() - marginX - halfW, cx));
            float baseY = Math.max(minY + halfH, Math.min(maxY - halfH, cy));
            float[] dySteps = {0f, -dp(24), dp(24), -dp(46), dp(46), -dp(68), dp(68)};
            float[] dxSteps = {0f, direction * dp(26), -direction * dp(26)};
            RectF best = new RectF(baseX - halfW, baseY - halfH, baseX + halfW, baseY + halfH);
            float bestOverlap = Float.MAX_VALUE;
            for (float dy : dySteps) {
                for (float dx : dxSteps) {
                    float tx = Math.max(marginX + halfW,
                            Math.min(getWidth() - marginX - halfW, baseX + dx));
                    float ty = Math.max(minY + halfH, Math.min(maxY - halfH, baseY + dy));
                    RectF candidate = new RectF(tx - halfW, ty - halfH, tx + halfW, ty + halfH);
                    float overlap = computeOverlapArea(candidate);
                    if (overlap <= 0f) return candidate;
                    if (overlap < bestOverlap) {
                        bestOverlap = overlap;
                        best = candidate;
                    }
                }
            }
            return best;
        }

        private float computeOverlapArea(RectF candidate) {
            float pad = dp(4);
            float area = 0f;
            for (RectF r : handleExclusionRects) {
                area += intersectionArea(candidate, r, pad);
            }
            for (RectF r : placedLabelRects) {
                area += intersectionArea(candidate, r, pad);
            }
            return area;
        }

        private float intersectionArea(RectF a, RectF b, float pad) {
            float left = Math.max(a.left - pad, b.left);
            float right = Math.min(a.right + pad, b.right);
            float top = Math.max(a.top - pad, b.top);
            float bottom = Math.min(a.bottom + pad, b.bottom);
            if (right <= left || bottom <= top) return 0f;
            return (right - left) * (bottom - top);
        }

        private void drawControls(Canvas canvas, float width) {
            // Top segmented control (Left / Right)
            float trackRadius = sideTrackControl.height() / 2f;
            controlPaint.setColor(overlaySurfaceSoftColor);
            canvas.drawRoundRect(sideTrackControl, trackRadius, trackRadius, controlPaint);
            strokePaint.setColor(overlayStrokeColor);
            strokePaint.setStrokeWidth(dp(1));
            canvas.drawRoundRect(sideTrackControl, trackRadius, trackRadius, strokePaint);

            RectF activeSide = leftSide ? leftControl : rightControl;
            float pillRadius = activeSide.height() / 2f;
            canvas.drawRoundRect(activeSide.left, activeSide.top + dp(1),
                    activeSide.right, activeSide.bottom + dp(1), pillRadius, pillRadius, shadowPaint);
            controlPaint.setColor(accentColor);
            canvas.drawRoundRect(activeSide, pillRadius, pillRadius, controlPaint);

            drawSegmentLabel(canvas, leftControl,
                    cornerMode ? I18n.get(R.string.ed_sg_corner_left) : I18n.get(R.string.ed_sg_side_left), leftSide);
            drawSegmentLabel(canvas, rightControl,
                    cornerMode ? I18n.get(R.string.ed_sg_corner_right) : I18n.get(R.string.ed_sg_side_right), !leftSide);

            // Tier distance cards
            int count = farEnabled ? 3 : splitEnabled ? 2 : 1;
            int[] distances = {shortDistanceDp, longDistanceDp, farDistanceDp};
            Paint[] tierDots = {handlePaint, longHandlePaint, farHandlePaint};
            int[] tierDragIds = {DRAG_SHORT, DRAG_LONG, DRAG_FAR};
            float cardRadius = dp(14);
            for (int tier = 0; tier < count; tier++) {
                RectF rect = tierControls[tier];
                boolean activeDrag = dragging == tierDragIds[tier];
                boolean pressed = pressedTierControl == tier;
                canvas.drawRoundRect(rect.left, rect.top + dp(1), rect.right, rect.bottom + dp(1),
                        cardRadius, cardRadius, shadowPaint);
                controlPaint.setColor(pressed ? overlaySurfaceSoftColor : overlaySurfaceColor);
                canvas.drawRoundRect(rect, cardRadius, cardRadius, controlPaint);
                strokePaint.setColor(activeDrag ? tierDots[tier].getColor() : overlayStrokeColor);
                strokePaint.setStrokeWidth(activeDrag ? dp(1.5f) : dp(1));
                canvas.drawRoundRect(rect, cardRadius, cardRadius, strokePaint);

                String tierName = fanMode
                        ? (tier == 0 ? I18n.get(R.string.ed_sg_fan_short_zone)
                                : tier == 1 ? I18n.get(R.string.ed_sg_fan_long_zone)
                                : I18n.get(R.string.ed_sg_fan_corner_zone))
                        : (splitEnabled ? I18n.get(TIER_NAME_RES[tier]) : I18n.get(R.string.ed_sg_trigger_settings));
                textPaint.setTypeface(regularTypeface);
                textPaint.setTextSize(11.5f * scaledDensity);
                textPaint.setColor(overlayMutedColor);
                float nameWidth = textPaint.measureText(tierName);
                float dotRadius = dp(3.5f);
                float dotGap = dp(5);
                float headerStart = rect.centerX() - (dotRadius * 2f + dotGap + nameWidth) / 2f;
                float headerY = rect.top + dp(17);
                canvas.drawCircle(headerStart + dotRadius, headerY - dp(3.5f), dotRadius, tierDots[tier]);
                textPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(tierName, headerStart + dotRadius * 2f + dotGap, headerY, textPaint);
                textPaint.setTextAlign(Paint.Align.CENTER);

                textPaint.setTypeface(mediumTypeface);
                textPaint.setTextSize(14f * scaledDensity);
                textPaint.setColor(activeDrag ? tierDots[tier].getColor() : overlayTextColor);
                String valueText = fanMode && tier == 2
                        ? "+" + fanCornerDistanceDp + " dp"
                        : distances[tier] + " dp";
                canvas.drawText(valueText, rect.centerX(), rect.bottom - dp(12), textPaint);
            }

            // Bottom hint text
            textPaint.setTypeface(regularTypeface);
            textPaint.setTextSize(11.5f * scaledDensity);
            textPaint.setColor(overlayMutedColor);
            canvas.drawText(cornerMode ? I18n.get(R.string.ed_sg_hint_corner)
                            : I18n.get(R.string.ed_sg_hint_side),
                    width / 2f, hintBaselineY, textPaint);

            // Bottom Exit / Save pill buttons
            drawActionButton(canvas, exitControl, I18n.get(R.string.ed_exit), false, pressedButtonControl == exitControl);
            drawActionButton(canvas, saveControl, I18n.get(R.string.ed_save), true, pressedButtonControl == saveControl);
            textPaint.setTypeface(mediumTypeface);
            textPaint.setColor(overlayTextColor);
        }

        private void drawSegmentLabel(Canvas canvas, RectF rect, String text, boolean selected) {
            textPaint.setTypeface(selected ? mediumTypeface : regularTypeface);
            textPaint.setColor(selected ? Color.WHITE : overlayMutedColor);
            textPaint.setTextSize(14f * scaledDensity);
            Paint.FontMetrics metrics = textPaint.getFontMetrics();
            float baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(text, rect.centerX(), baseline, textPaint);
        }

        private void drawActionButton(Canvas canvas, RectF rect, String text,
                boolean primary, boolean pressed) {
            float radius = rect.height() / 2f;
            canvas.drawRoundRect(rect.left, rect.top + dp(1.5f), rect.right, rect.bottom + dp(1.5f),
                    radius, radius, shadowPaint);
            if (primary) {
                int c = accentColor;
                controlPaint.setColor(pressed
                        ? Color.argb(0xCC, Color.red(c), Color.green(c), Color.blue(c)) : c);
                canvas.drawRoundRect(rect, radius, radius, controlPaint);
            } else {
                controlPaint.setColor(pressed ? overlaySurfaceSoftColor : overlaySurfaceColor);
                canvas.drawRoundRect(rect, radius, radius, controlPaint);
                strokePaint.setColor(overlayStrokeColor);
                strokePaint.setStrokeWidth(dp(1));
                canvas.drawRoundRect(rect, radius, radius, strokePaint);
            }
            textPaint.setTypeface(mediumTypeface);
            textPaint.setColor(primary ? Color.WHITE : overlayTextColor);
            textPaint.setTextSize(15f * scaledDensity);
            Paint.FontMetrics metrics = textPaint.getFontMetrics();
            float baseline = rect.centerY() - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(text, rect.centerX(), baseline, textPaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            float x = event.getX();
            float y = event.getY();
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if (exitControl.contains(x, y)) {
                    pressedButtonControl = exitControl;
                    invalidate();
                    return true;
                }
                if (saveControl.contains(x, y)) {
                    pressedButtonControl = saveControl;
                    invalidate();
                    return true;
                }
                if (leftControl.contains(x, y)) {
                    leftSide = true;
                    sideControlTouchActive = true;
                    invalidate();
                    return true;
                }
                if (rightControl.contains(x, y)) {
                    leftSide = false;
                    sideControlTouchActive = true;
                    invalidate();
                    return true;
                }
                for (int tier = 0; tier < tierControls.length; tier++) {
                    if (tierControls[tier].contains(x, y)) {
                        pressedTierControl = tier;
                        invalidate();
                        return true;
                    }
                }
                dragging = hitHandle(x, y);
                if (dragging != DRAG_NONE) invalidate();
                if (fanMode && dragging != DRAG_NONE) {
                    dragOffsetX = x;
                    dragOffsetY = y;
                    return true;
                }
                if (cornerMode && dragging != DRAG_NONE) {
                    int distance = dragging == DRAG_SHORT ? shortDistanceDp
                            : dragging == DRAG_LONG ? longDistanceDp : farDistanceDp;
                    dragOffsetX = x - handleX(distance);
                    dragOffsetY = y - (centerY - distance * scale * 0.7071f);
                    return true;
                }
                if (dragging == DRAG_SHORT) {
                    dragOffsetX = x - handleX(shortDistanceDp);
                    return true;
                }
                if (dragging == DRAG_LONG) {
                    dragOffsetX = x - handleX(longDistanceDp);
                    return true;
                }
                if (dragging == DRAG_FAR) {
                    dragOffsetX = x - handleX(farDistanceDp);
                    return true;
                }
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (dragging != DRAG_NONE) {
                    if (fanMode) {
                        float inward = Math.max(1f, (x - originX) * direction);
                        if (dragging <= DRAG_FAR) {
                            int distance = Math.round(inward / scale);
                            if (dragging == DRAG_SHORT) shortDistanceDp = clamp(distance,
                                    SettingsStore.MIN_ASSISTANT_GESTURE_DISTANCE_DP, longDistanceDp - 1);
                            else if (dragging == DRAG_LONG) longDistanceDp = clamp(distance,
                                    shortDistanceDp + 1, SettingsStore.MAX_ASSISTANT_GESTURE_LONG_DISTANCE_DP);
                            else fanCornerDistanceDp = clamp(distance - longDistanceDp, 0, 240);
                        } else {
                            int[] boundaries = dragging <= DRAG_FAN_SHORT_2
                                    ? fanShortBoundaries : fanLongBoundaries;
                            int index = dragging <= DRAG_FAN_SHORT_2
                                    ? dragging - DRAG_FAN_SHORT_1 : dragging - DRAG_FAN_LONG_1;
                            int angle = Math.round((float) Math.toDegrees(Math.atan2(y - centerY, inward)) * 10f);
                            int lower = index == 0 ? -850 : boundaries[index - 1] + 10;
                            int upper = index + 1 == boundaries.length ? 850 : boundaries[index + 1] - 10;
                            angle = clamp(angle, lower, upper);
                            int[] other = dragging <= DRAG_FAN_SHORT_2
                                    ? fanLongBoundaries : fanShortBoundaries;
                            for (int candidate : other) {
                                if (Math.abs(candidate - angle) <= 20) {
                                    angle = candidate;
                                    break;
                                }
                            }
                            boundaries[index] = clamp(angle, lower, upper);
                        }
                        invalidate();
                        return true;
                    }
                    if (dragging == DRAG_SHORT || dragging == DRAG_LONG || dragging == DRAG_FAR) {
                        float handleX = x - dragOffsetX;
                        float inward = Math.max(0f, (handleX - originX) * direction);
                        int distance = Math.round(inward / scale);
                        if (cornerMode) {
                            float upward = Math.max(0f, centerY - (y - dragOffsetY));
                            distance = Math.round((float) Math.hypot(inward, upward) / scale);
                        }
                        int tier = dragging == DRAG_SHORT ? SIDE_GESTURE_SHORT
                                : dragging == DRAG_LONG ? SIDE_GESTURE_LONG : SIDE_GESTURE_FAR;
                        int[] bounds = distanceBounds(tier);
                        distance = clamp(distance, bounds[0], bounds[1]);
                        if (tier == SIDE_GESTURE_SHORT) shortDistanceDp = distance;
                        else if (tier == SIDE_GESTURE_LONG) longDistanceDp = distance;
                        else farDistanceDp = distance;
                    } else if (dragging == DRAG_UP_ANGLE || dragging == DRAG_DOWN_ANGLE) {
                        float inward = Math.max(1f, (x - originX) * direction);
                        float vertical = Math.abs(y - centerY);
                        int angle = Math.round((float) Math.toDegrees(Math.atan2(vertical, inward))
                                * 10f);
                        angle = clamp(angle, SettingsStore.MIN_ASSISTANT_GESTURE_ANGLE,
                                SettingsStore.MAX_ASSISTANT_GESTURE_ANGLE);
                        if (dragging == DRAG_UP_ANGLE) upAngle = angle;
                        else downAngle = angle;
                    } else if (dragging == DRAG_MIN_VERTICAL) {
                        minVerticalDp = clamp(Math.round(Math.abs(y - centerY) / scale),
                                SettingsStore.MIN_ASSISTANT_GESTURE_MIN_VERTICAL_DP,
                                SettingsStore.MAX_ASSISTANT_GESTURE_MIN_VERTICAL_DP);
                    }
                    invalidate();
                    return true;
                }
            } else if (action == MotionEvent.ACTION_UP) {
                if (pressedButtonControl != null) {
                    RectF control = pressedButtonControl;
                    pressedButtonControl = null;
                    invalidate();
                    if (control.contains(x, y)) {
                        activity.performTapHaptic(this);
                        close(control == saveControl);
                    }
                    return true;
                }
                if (sideControlTouchActive) {
                    sideControlTouchActive = false;
                    activity.performTapHaptic(this);
                    return true;
                }
                if (dragging != DRAG_NONE) {
                    dragging = DRAG_NONE;
                    invalidate();
                    activity.performTapHaptic(this);
                    return true;
                }
                if (pressedTierControl >= 0) {
                    int tier = pressedTierControl;
                    pressedTierControl = -1;
                    invalidate();
                    if (tier < tierControls.length && tierControls[tier].contains(x, y)) {
                        activity.performTapHaptic(this);
                        showTierSettings(tier);
                    }
                    return true;
                }
                for (int tier = 0; tier < tierControls.length; tier++) {
                    if (tierControls[tier].contains(x, y)) {
                        activity.performTapHaptic(this);
                        showTierSettings(tier);
                        return true;
                    }
                }
                int actionLabel = hitActionLabel(x, y);
                if (actionLabel >= 0) {
                    if (fanMode) openFanActionForSlot(actionLabel % 10, actionLabel / 10);
                    else openActionForSlot(actionLabel % 3, actionLabel / 3);
                    return true;
                }
                float inward = (x - originX) * direction;
                if (fanMode) {
                    float distance = (float) Math.hypot(inward, y - centerY) / scale;
                    if (inward > 0 && distance >= shortDistanceDp) {
                        float angle = (float) Math.toDegrees(Math.atan2(y - centerY, inward));
                        int band = distance >= longDistanceDp + fanCornerDistanceDp ? 2
                                : distance >= longDistanceDp ? 1 : 0;
                        int[] boundaries = band == 0 ? fanShortBoundaries : fanLongBoundaries;
                        int zone = band == 2 ? (angle < 0 ? 0 : 1)
                                : SettingsStore.sideGestureFanZone(angle, boundaries);
                        openFanActionForSlot(zone, band);
                    }
                    return true;
                }
                if (cornerMode) {
                    float distance = (float) Math.hypot(inward, y - centerY) / scale;
                    if (inward > 0f && y < centerY && y > topInset()
                            && distance >= shortDistanceDp) {
                        openActionForSlot(0, SettingsStore.sideGestureTier(distance,
                                splitEnabled ? longDistanceDp : Float.POSITIVE_INFINITY,
                                farEnabled ? farDistanceDp : Float.POSITIVE_INFINITY));
                    }
                    return true;
                }
                if (inward > 0 && y > topInset() && y < getHeight() - navigationBarHeight()) {
                    float dy = y - centerY;
                    float distanceDp = (float) Math.hypot(inward, dy) / scale;
                    AssistantGestureGeometry geometry = new AssistantGestureGeometry(shortDistanceDp,
                            angleDegrees(upAngle), angleDegrees(downAngle), minVerticalDp);
                    int directionIndex = geometry.direction(inward / scale, dy / scale);
                    if (geometry.ready(inward / scale, dy / scale)) {
                        openActionForSlot(directionIndex, SettingsStore.sideGestureTier(distanceDp,
                                splitEnabled ? longDistanceDp : Float.POSITIVE_INFINITY,
                                farEnabled ? farDistanceDp : Float.POSITIVE_INFINITY));
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                pressedButtonControl = null;
                pressedTierControl = -1;
                sideControlTouchActive = false;
                dragging = DRAG_NONE;
                invalidate();
            }
            return true;
        }

        private int[] distanceBounds(int tier) {
            if (tier == SIDE_GESTURE_SHORT) {
                int max = SettingsStore.MAX_ASSISTANT_GESTURE_DISTANCE_DP;
                if ((cornerMode && splitEnabled) || farEnabled) max = Math.min(max, longDistanceDp - 1);
                return new int[]{SettingsStore.MIN_ASSISTANT_GESTURE_DISTANCE_DP, max};
            }
            if (tier == SIDE_GESTURE_LONG) {
                int min = cornerMode || farEnabled ? shortDistanceDp + 1
                        : SettingsStore.MIN_ASSISTANT_GESTURE_LONG_DISTANCE_DP;
                int max = SettingsStore.MAX_ASSISTANT_GESTURE_LONG_DISTANCE_DP;
                if (farEnabled) max = Math.min(max, farDistanceDp - 1);
                return new int[]{min, max};
            }
            return new int[]{longDistanceDp + 1, SettingsStore.MAX_ASSISTANT_GESTURE_FAR_DISTANCE_DP};
        }

        private void showDistanceInput(int tier) {
            int[] distances = {shortDistanceDp, longDistanceDp, farDistanceDp};
            int[] bounds = distanceBounds(tier);
            activity.showIntInputDialog(tier == SIDE_GESTURE_SHORT ? I18n.get(R.string.ed_sg_min_trigger_dist)
                            : I18n.get(R.string.ed_sg_tier_threshold, I18n.get(TIER_NAME_RES[tier])), distances[tier],
                    bounds[0], bounds[1], "dp", value -> {
                        if (tier == SIDE_GESTURE_SHORT) shortDistanceDp = value;
                        else if (tier == SIDE_GESTURE_LONG) longDistanceDp = value;
                        else farDistanceDp = value;
                        invalidate();
                    });
        }

        private void showTierSettings(int tier) {
            if (fanMode) {
                int count = tier == 0 ? 3 : tier == 1 ? 5 : 2;
                String[] items = new String[count + 1];
                String distTitle = tier == 0 ? I18n.get(R.string.ed_sg_min_trigger_dist)
                        : tier == 1 ? I18n.get(R.string.ed_sg_fan_long_divider)
                        : I18n.get(R.string.ed_sg_fan_corner_start);
                items[0] = tier == 0 ? distTitle + " · " + shortDistanceDp + " dp"
                        : tier == 1 ? distTitle + " · " + longDistanceDp + " dp"
                        : distTitle + " · +" + fanCornerDistanceDp + " dp";
                int side = leftSide ? 0 : 1;
                for (int i = 0; i < count; i++) {
                    items[i + 1] = fanDirectionName(tier, i) + " · "
                            + actionLabelForFan(tier, i, side);
                }
                new AlertDialog.Builder(activity)
                        .setTitle((leftSide ? I18n.get(R.string.ed_sg_side_left) : I18n.get(R.string.ed_sg_side_right)) + " · " + distTitle)
                        .setItems(items, (dialog, which) -> {
                            if (which == 0) {
                                if (tier == 2) activity.showIntInputDialog(I18n.get(R.string.ed_sg_fan_corner_extend),
                                        fanCornerDistanceDp, 0, 240, "dp", value -> {
                                            fanCornerDistanceDp = value;
                                            invalidate();
                                        });
                                else showDistanceInput(tier);
                            } else openFanActionForSlot(which - 1, tier);
                        }).setNegativeButton(I18n.get(R.string.ed_done), null).show();
                return;
            }
            int[] distances = {shortDistanceDp, longDistanceDp, farDistanceDp};
            int offset = cornerMode ? (leftSide ? 0 : 1) : (leftSide ? 0 : 3);
            String[] items = new String[cornerMode ? 2 : 4];
            items[0] = (tier == SIDE_GESTURE_SHORT ? I18n.get(R.string.ed_sg_min_trigger_dist) : I18n.get(R.string.ed_sg_tier_switch_threshold))
                    + " · " + distances[tier] + " dp";
            for (int i = 1; i < items.length; i++) {
                items[i] = (cornerMode ? I18n.get(R.string.ed_sg_swipe_action) : directionName(i - 1))
                        + " · " + actionLabel(offset + i - 1, tier);
            }
            AlertDialog dialog = new AlertDialog.Builder(activity)
                    .setTitle((cornerMode ? (leftSide ? I18n.get(R.string.ed_sg_corner_left) : I18n.get(R.string.ed_sg_corner_right))
                                    : (leftSide ? I18n.get(R.string.ed_sg_side_left) : I18n.get(R.string.ed_sg_side_right)))
                            + " · " + (splitEnabled ? I18n.get(TIER_NAME_RES[tier]) : I18n.get(R.string.ed_sg_trigger_settings)))
                    .setItems(items, (d, which) -> {
                        if (which == 0) showDistanceInput(tier);
                        else openActionForSlot(which - 1, tier);
                    })
                    .setNegativeButton(I18n.get(R.string.ed_done), null)
                    .show();
            activity.attachDialogButtonHaptics(dialog);
        }

        private void openActionForSlot(int directionIndex, int tier) {
            showActionPicker(directionIndex, tier);
        }

        private void openFanActionForSlot(int zone, int band) {
            showFanActionPicker(zone, band, fanSlot(band, zone, leftSide ? 0 : 1));
        }

        private void showFanActionPicker(int zone, int band, int slot) {
            showActionPicker(zone, band, slot, null);
        }

        private void showActionPicker(int directionIndex, int tier) {
            showActionPicker(directionIndex, tier, null);
        }

        private void showActionPicker(int directionIndex, int tier, IntConsumer onSelected) {
            showActionPicker(directionIndex, tier, cornerMode ? (leftSide ? 0 : 1)
                    : (leftSide ? 0 : 3) + directionIndex, onSelected);
        }

        private void showActionPicker(int directionIndex, int tier, int slot, IntConsumer onSelected) {
            int currentAction = actions[tier][slot];
            boolean inheritAvailable = tier == SIDE_GESTURE_FAR
                    || (cornerMode && tier > SIDE_GESTURE_SHORT);
            SideGestureTargetStore.Target currentTarget = SideGestureTargetStore.isDynamicAction(currentAction)
                    ? SideGestureTargetStore.find(SideGestureTargetStore.readRaw(prefs), currentAction)
                    : null;
            int initialCategory = 0;
            if (currentTarget != null) {
                initialCategory = 3;
            } else if (currentAction != SIDE_GESTURE_INHERIT_LONG) {
                for (int category = 0; category < ACTION_CATEGORY_RES.length; category++) {
                    for (int i = ACTION_CATEGORY_STARTS[category]; i < ACTION_CATEGORY_ENDS[category]; i++) {
                        if (ACTION_VALUES[i] == currentAction) initialCategory = category;
                    }
                }
            }
            List<ActionChoice> choices = new ArrayList<>();
            final int[] categoryState = {initialCategory};
            final Runnable[] refreshCategoryRef = {null};
            ListView list = new ListView(activity);
            list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
            list.setDivider(null);
            BaseAdapter adapter = new BaseAdapter() {
                @Override public int getCount() { return choices.size(); }
                @Override public Object getItem(int position) { return choices.get(position); }
                @Override public long getItemId(int position) { return position; }
                @Override public View getView(int position, View convertView, ViewGroup parent) {
                    ActionChoice choice = choices.get(position);
                    if (categoryState[0] == 3) {
                        SideGestureTargetStore.Target target = SideGestureTargetStore.find(
                                SideGestureTargetStore.readRaw(prefs), choice.value);
                        boolean selected = choice.value == currentAction;
                        LinearLayout row = new LinearLayout(activity);
                        row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(Math.round(dp(12)), Math.round(dp(4)),
                                Math.round(dp(6)), Math.round(dp(4)));
                        row.setMinimumHeight(Math.round(dp(56)));
                        RadioButton selectedMark = new RadioButton(activity);
                        selectedMark.setChecked(selected);
                        selectedMark.setClickable(false);
                        selectedMark.setFocusable(false);
                        selectedMark.setFocusableInTouchMode(false);
                        selectedMark.setPadding(0, 0, 0, 0);
                        selectedMark.setButtonTintList(new ColorStateList(
                                new int[][]{{android.R.attr.state_checked}, {}},
                                new int[]{activity.primaryColor(), activity.subtextColor()}));
                        row.addView(selectedMark, new LinearLayout.LayoutParams(
                                Math.round(dp(32)), Math.round(dp(48))));
                        int iconResource = target == null ? 0 : switch (target.type) {
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP -> R.drawable.gesture_action_open_app;
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY -> R.drawable.gesture_action_open_activity;
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI -> R.drawable.gesture_action_open_intent_uri;
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL -> R.drawable.gesture_action_open_scheme_url;
                            default -> 0;
                        };
                        ImageView icon = new ImageView(activity);
                        Drawable iconDrawable = iconResource == 0 ? null : activity.getDrawable(iconResource);
                        if (iconDrawable != null) {
                            iconDrawable = iconDrawable.mutate();
                            iconDrawable.setTint(selected ? activity.primaryColor() : activity.textColor());
                            icon.setImageDrawable(iconDrawable);
                        }
                        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                                Math.round(dp(24)), Math.round(dp(24)));
                        iconParams.rightMargin = Math.round(dp(8));
                        row.addView(icon, iconParams);
                        LinearLayout labels = new LinearLayout(activity);
                        labels.setOrientation(LinearLayout.VERTICAL);
                        labels.setGravity(Gravity.CENTER_VERTICAL);
                        String titleText = target == null || target.customName.isEmpty()
                                ? target == null ? choice.label : SideGestureTargetStore.shortLabel(target)
                                : target.customName;
                        TextView title = new TextView(activity);
                        title.setText(titleText);
                        title.setTextSize(14f);
                        title.setTextColor(selected ? activity.primaryColor() : activity.textColor());
                        title.setMaxLines(1);
                        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        labels.addView(title);
                        if (target != null && !target.label.isEmpty()
                                && !target.label.equals(titleText)) {
                            TextView subtitle = new TextView(activity);
                            subtitle.setText(target.label);
                            subtitle.setTextSize(12f);
                            subtitle.setTextColor(activity.subtextColor());
                            subtitle.setMaxLines(1);
                            subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
                            labels.addView(subtitle);
                        }
                        row.addView(labels, new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.MATCH_PARENT, 1f));
                        TextView edit = customTargetActionButton(I18n.get(R.string.ed_edit));
                        LinearLayout.LayoutParams editParams = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        editParams.rightMargin = Math.round(dp(6));
                        row.addView(edit, editParams);
                        edit.setOnClickListener(v -> {
                            SideGestureTargetStore.Target targetForEdit = SideGestureTargetStore.find(
                                    SideGestureTargetStore.readRaw(prefs), choice.value);
                            if (targetForEdit != null) showCustomTargetEditor(targetForEdit,
                                    () -> refreshCategoryRef[0].run());
                        });
                        TextView delete = customTargetActionButton(I18n.get(R.string.ed_delete));
                        row.addView(delete, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                        delete.setOnClickListener(v -> confirmDeleteCustomTarget(choice.value,
                                () -> {
                                    if (refreshCategoryRef[0] != null) refreshCategoryRef[0].run();
                                }));
                        row.setBackground(activity.roundRect(choice.value == currentAction
                                ? activity.surfaceSoftColor() : Color.TRANSPARENT, 8));
                        return row;
                    }
                    CheckedTextView row = convertView instanceof CheckedTextView
                            ? (CheckedTextView) convertView
                            : (CheckedTextView) activity.getLayoutInflater().inflate(
                                    android.R.layout.simple_list_item_single_choice, parent, false);
                    row.setText(choice.value == currentAction
                            ? I18n.get(R.string.ed_sg_choice_current, choice.label) : choice.label);
                    row.setTextColor(choice.value == currentAction
                            ? activity.primaryColor() : activity.textColor());
                    row.setMinHeight(Math.round(dp(48)));
                    row.setPadding(Math.round(dp(14)), 0, Math.round(dp(14)), 0);
                    int actionIndex = Math.min(ACTION_CATEGORY_STARTS[categoryState[0]] + position,
                            ACTION_ICONS.length - 1);
                    int iconResource = ACTION_ICONS[actionIndex];
                    Drawable icon = iconResource == 0 ? null : activity.getDrawable(iconResource);
                    if (icon != null) {
                        icon = icon.mutate();
                        icon.setTint(choice.value == currentAction
                                ? activity.primaryColor() : activity.textColor());
                    }
                    row.setCompoundDrawablePadding(Math.round(dp(12)));
                    row.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
                    row.setBackground(activity.roundRect(choice.value == currentAction
                            ? activity.surfaceSoftColor() : Color.TRANSPARENT, 8));
                    return row;
                }
            };
            list.setAdapter(adapter);

            LinearLayout content = new LinearLayout(activity);
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(Math.round(dp(8)), 0, Math.round(dp(8)), Math.round(dp(6)));

            View inheritContainer = null;
            if (inheritAvailable) {
                inheritContainer = activity.getLayoutInflater().inflate(
                        android.R.layout.simple_list_item_single_choice, content, false);
                CheckedTextView inheritRow = (CheckedTextView) inheritContainer
                        .findViewById(android.R.id.text1);
                inheritRow.setText(tier == SIDE_GESTURE_FAR
                        ? I18n.get(R.string.ed_sg_inherit_mid) : I18n.get(R.string.ed_sg_inherit_near));
                inheritRow.setChecked(currentAction == SIDE_GESTURE_INHERIT_LONG);
                inheritRow.setTextColor(currentAction == SIDE_GESTURE_INHERIT_LONG
                        ? activity.primaryColor() : activity.textColor());
                inheritRow.setMinHeight(Math.round(dp(48)));
                inheritRow.setPadding(Math.round(dp(14)), 0, Math.round(dp(14)), 0);
                inheritRow.setBackground(activity.roundRect(currentAction == SIDE_GESTURE_INHERIT_LONG
                        ? activity.surfaceSoftColor() : Color.TRANSPARENT, 8));
                content.addView(inheritContainer, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(48))));
            }

            HorizontalScrollView tabScroll = new HorizontalScrollView(activity);
            tabScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout tabs = new LinearLayout(activity);
            tabs.setOrientation(LinearLayout.HORIZONTAL);
            tabScroll.addView(tabs, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            List<TextView> tabLabels = new ArrayList<>();
            List<View> tabViews = new ArrayList<>();
            for (int category = 0; category < ACTION_CATEGORY_RES.length; category++) {
                TextView label = new TextView(activity);
                label.setText(I18n.get(ACTION_CATEGORY_RES[category]));
                label.setTextSize(13f);
                label.setGravity(Gravity.CENTER);
                label.setPadding(Math.round(dp(14)), 0, Math.round(dp(14)), 0);
                label.setMinHeight(Math.round(dp(36)));
                LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(dp(36)));
                tabParams.rightMargin = Math.round(dp(8));
                tabs.addView(label, tabParams);
                tabLabels.add(label);
                tabViews.add(label);
            }
            tabs.setPadding(Math.round(dp(4)), Math.round(dp(4)), Math.round(dp(4)),
                    Math.round(dp(4)));
            content.addView(tabScroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(44))));

            int visibleRows = 5;
            TextView addCustomTarget = activity.filledButton(I18n.get(R.string.ed_sg_add_custom_action),
                    activity.primaryColor(), Color.WHITE);
            addCustomTarget.setVisibility(View.GONE);
            content.addView(addCustomTarget, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(44))));
            content.addView(list, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(56 * visibleRows))));
            TextView emptyCustomTargets = new TextView(activity);
            emptyCustomTargets.setText(I18n.get(R.string.ed_sg_no_custom_actions));
            emptyCustomTargets.setGravity(Gravity.CENTER);
            emptyCustomTargets.setTextColor(activity.subtextColor());
            emptyCustomTargets.setTextSize(14f);
            emptyCustomTargets.setVisibility(View.GONE);
            content.addView(emptyCustomTargets, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(48 * visibleRows))));
            AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                    .setTitle(I18n.get(R.string.ed_sg_action_picker_title,
                            fanMode ? I18n.get(R.string.ed_sg_fan_area) : directionName(directionIndex),
                            I18n.get(TIER_NAME_RES[tier])))
                    .setView(content)
                    .setNegativeButton(I18n.get(R.string.ed_cancel), null);
            if (SideGestureTargetStore.isDynamicAction(currentAction)) {
                if (currentTarget != null) {
                    builder.setNeutralButton(I18n.get(R.string.ed_sg_edit_current_target), null);
                }
            }
            AlertDialog dialog = builder.create();
            addCustomTarget.setOnClickListener(v -> {
                String[] types = {I18n.get(R.string.ed_sg_type_app), "Activity", "Intent URI", "Scheme URL"};
                int[] values = {SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP,
                        SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY,
                        SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI,
                        SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL};
                new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_sg_new_custom_action))
                        .setItems(types, (typeDialog, which) ->
                                activity.configureSideGestureTarget(values[which], targetId -> {
                                    dialog.dismiss();
                                    if (onSelected != null) onSelected.accept(targetId);
                                    else { actions[tier][slot] = targetId; invalidate(); }
                                })).setNegativeButton(I18n.get(R.string.ed_cancel), null).show();
            });
            list.setOnItemClickListener((parent, row, position, id) -> {
                ActionChoice choice = choices.get(position);
                int selected = choice.value;
                if (categoryState[0] == 3) {
                    dialog.dismiss();
                    if (onSelected != null) onSelected.accept(selected);
                    else { actions[tier][slot] = selected; invalidate(); }
                    activity.performTapHaptic(this);
                    return;
                }
                dialog.dismiss();
                if (SideGestureTargetStore.isTargetType(selected)) {
                    activity.configureSideGestureTarget(selected, targetId -> {
                        if (onSelected != null) {
                            onSelected.accept(targetId);
                        } else {
                            actions[tier][slot] = targetId;
                            invalidate();
                        }
                    });
                } else {
                    if (onSelected != null) {
                        onSelected.accept(selected);
                    } else {
                        actions[tier][slot] = selected;
                        invalidate();
                    }
                }
                activity.performTapHaptic(this);
            });
            if (inheritContainer != null) {
                inheritContainer.setOnClickListener(v -> {
                    dialog.dismiss();
                    if (onSelected != null) {
                        onSelected.accept(SIDE_GESTURE_INHERIT_LONG);
                    } else {
                        actions[tier][slot] = SIDE_GESTURE_INHERIT_LONG;
                        invalidate();
                    }
                    activity.performTapHaptic(this);
                });
            }
            final Runnable[] refreshCategory = new Runnable[1];
            refreshCategory[0] = () -> {
                int category = categoryState[0];
                choices.clear();
                if (category == 3) {
                    for (SideGestureTargetStore.Target target : SideGestureTargetStore.parse(
                            SideGestureTargetStore.readRaw(prefs))) {
                        String label = (target.customName.isEmpty()
                                ? SideGestureTargetStore.shortLabel(target) : target.customName)
                                + "\n" + target.label;
                        choices.add(new ActionChoice(target.id, label));
                    }
                    addCustomTarget.setVisibility(View.VISIBLE);
                    list.setEmptyView(emptyCustomTargets);
                }
                else for (int i = ACTION_CATEGORY_STARTS[category]; i < ACTION_CATEGORY_ENDS[category]; i++) {
                    choices.add(new ActionChoice(ACTION_VALUES[i], I18n.get(ACTION_LABEL_RES[i])));
                }
                if (category != 3) addCustomTarget.setVisibility(View.GONE);
                adapter.notifyDataSetChanged();
                list.clearChoices();
                for (int i = 0; i < choices.size(); i++) {
                    if (choices.get(i).value == currentAction) list.setItemChecked(i, true);
                }
                for (int i = 0; i < tabLabels.size(); i++) {
                    boolean selected = i == category;
                    tabLabels.get(i).setTextColor(selected
                            ? Color.WHITE : activity.subtextColor());
                    tabLabels.get(i).setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                    tabLabels.get(i).setBackground(activity.roundRect(selected
                            ? activity.primaryColor() : activity.surfaceColor(), 18));
                }
                tabScroll.post(() -> tabScroll.smoothScrollTo(
                        Math.max(0, tabViews.get(category).getLeft() - Math.round(dp(12))), 0));
            };
            refreshCategoryRef[0] = refreshCategory[0];
            for (int category = 0; category < tabViews.size(); category++) {
                final int categoryIndex = category;
                tabViews.get(category).setOnClickListener(v -> {
                    categoryState[0] = categoryIndex;
                    refreshCategory[0].run();
                });
            }
            refreshCategory[0].run();
            dialog.show();
            styleBottomDialog(dialog);
            if (currentTarget != null) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                        showCustomTargetEditor(currentTarget,
                                () -> refreshCategoryRef[0].run()));
            }
            list.post(() -> {
                for (int i = 0; i < choices.size(); i++) {
                    if (choices.get(i).value == currentAction) list.setSelection(i);
                }
            });
            activity.attachDialogButtonHaptics(dialog);
        }

        /** Builds a compact single-line button for custom action list rows without clipping. */
        private TextView customTargetActionButton(String label) {
            TextView button = activity.filledButton(label,
                    activity.surfaceStrongColor(), activity.textColor());
            button.setFocusable(false);
            button.setFocusableInTouchMode(false);
            button.setSingleLine(true);
            button.setMaxLines(1);
            button.setTextSize(13f);
            button.setMinWidth(0);
            button.setMinimumWidth(0);
            button.setMinHeight(Math.round(dp(36)));
            button.setMinimumHeight(Math.round(dp(36)));
            button.setPadding(Math.round(dp(12)), Math.round(dp(6)),
                    Math.round(dp(12)), Math.round(dp(6)));
            return button;
        }

        private void confirmDeleteCustomTarget(int targetId, Runnable onDeleted) {
            SideGestureTargetStore.Target target = SideGestureTargetStore.find(
                    SideGestureTargetStore.readRaw(prefs), targetId);
            if (target == null) return;
            int references = 0;
            for (String[] tierKeys : SettingsStore.SIDE_GESTURE_ACTION_KEYS)
                for (String key : tierKeys)
                    if (SettingsStore.readInt(prefs, key, -1) == targetId) references++;
            for (String[] tierKeys : SettingsStore.CORNER_GESTURE_ACTION_KEYS)
                for (String key : tierKeys)
                    if (SettingsStore.readInt(prefs, key, -1) == targetId) references++;
            for (String[] bandKeys : SettingsStore.SIDE_GESTURE_FAN_ACTION_KEYS)
                for (String key : bandKeys)
                    if (SettingsStore.readInt(prefs, key, -1) == targetId) references++;
            new AlertDialog.Builder(activity).setTitle(I18n.get(R.string.ed_sg_delete_custom_title))
                    .setMessage(I18n.get(R.string.ed_sg_delete_custom_msg,
                            target.customName.isEmpty() ? SideGestureTargetStore.shortLabel(target) : target.customName,
                            references))
                    .setNegativeButton(I18n.get(R.string.ed_cancel), null)
                    .setPositiveButton(I18n.get(R.string.ed_delete), (d, which) -> {
                        SharedPreferences.Editor editor = prefs.edit();
                        for (String[] tierKeys : SettingsStore.SIDE_GESTURE_ACTION_KEYS)
                            for (String key : tierKeys)
                                if (SettingsStore.readInt(prefs, key, -1) == targetId)
                                    editor.putInt(key, SettingsStore.SIDE_GESTURE_ACTION_NONE);
                        for (String[] tierKeys : SettingsStore.CORNER_GESTURE_ACTION_KEYS)
                            for (String key : tierKeys)
                                if (SettingsStore.readInt(prefs, key, -1) == targetId)
                                    editor.putInt(key, SettingsStore.SIDE_GESTURE_ACTION_NONE);
                        for (String[] bandKeys : SettingsStore.SIDE_GESTURE_FAN_ACTION_KEYS)
                            for (String key : bandKeys)
                                if (SettingsStore.readInt(prefs, key, -1) == targetId)
                                    editor.putInt(key, SettingsStore.SIDE_GESTURE_ACTION_NONE);
                        List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                                SideGestureTargetStore.readRaw(prefs));
                        targets.removeIf(item -> item.id == targetId);
                        editor.putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                                SideGestureTargetStore.encode(targets)).apply();
                        if (onActionChanged != null) onActionChanged.run();
                        if (onDeleted != null) onDeleted.run();
                    }).show();
        }

        private void showCustomTargetEditor(SideGestureTargetStore.Target target,
                Runnable onSaved) {
            final SideGestureTargetStore.Target[] draftTarget = {target};
            LinearLayout form = new LinearLayout(activity);
            form.setOrientation(LinearLayout.VERTICAL);
            form.setPadding(Math.round(dp(16)), Math.round(dp(4)),
                    Math.round(dp(16)), Math.round(dp(8)));

            TextView summary = new TextView(activity);
            summary.setText(targetSummary(target));
            summary.setTextColor(activity.subtextColor());
            summary.setTextSize(13f);
            summary.setPadding(Math.round(dp(12)), Math.round(dp(10)),
                    Math.round(dp(12)), Math.round(dp(10)));
            summary.setBackground(activity.roundRect(activity.surfaceSoftColor(), 8));
            form.addView(summary, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView nameLabel = new TextView(activity);
            nameLabel.setText(I18n.get(R.string.ed_sg_action_name));
            nameLabel.setTextColor(activity.subtextColor());
            nameLabel.setTextSize(13f);
            nameLabel.setPadding(Math.round(dp(2)), Math.round(dp(12)),
                    Math.round(dp(2)), Math.round(dp(4)));
            form.addView(nameLabel);
            EditText nameInput = editorInput(I18n.get(R.string.ed_sg_action_name), target.customName, false);
            form.addView(nameInput);
            EditText valueInput = null;
            EditText dataInput = null;
            EditText extrasInput = null;
            EditText customActionInput = null;
            RadioGroup actionGroup = null;
            CheckBox newTaskInput = null;
            CheckBox rootInput = null;
            final EditText[] editorData = {null};
            final EditText[] editorExtras = {null};
            final EditText[] editorCustomAction = {null};
            final CheckBox[] editorNewTask = {null};
            final CheckBox[] editorRoot = {null};
            final RadioButton[] editorViewAction = {null};
            final RadioButton[] editorMainAction = {null};
            final RadioButton[] editorCustomActionChoice = {null};

            if (target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP) {
                TextView replace = activity.filledButton(I18n.get(R.string.ed_sg_replace_app),
                        activity.surfaceStrongColor(), activity.textColor());
                form.addView(replace, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(44))));
                replace.setOnClickListener(v -> activity.configureSideGestureTarget(
                        SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP, id -> {
                            SideGestureTargetStore.Target replacement = SideGestureTargetStore.find(
                                    SideGestureTargetStore.readRaw(prefs), id);
                            if (replacement == null) return;
                            replaceDraftTarget(target, replacement, draftTarget, summary);
                        }));
            } else if (target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY) {
                TextView replace = activity.filledButton(I18n.get(R.string.ed_sg_replace_activity),
                        activity.surfaceStrongColor(), activity.textColor());
                form.addView(replace, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(44))));
                replace.setOnClickListener(v -> activity.configureSideGestureTarget(
                        SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY, id -> {
                            SideGestureTargetStore.Target replacement = SideGestureTargetStore.find(
                                    SideGestureTargetStore.readRaw(prefs), id);
                            if (replacement == null) return;
                            SideGestureTargetStore.Target edited = replaceDraftTarget(
                                    target, replacement, draftTarget, summary);
                            nameInput.setText(target.customName);
                            editorData[0].setText(edited.dataUri);
                            editorExtras[0].setText(edited.extras);
                            editorCustomAction[0].setText(edited.action);
                            editorNewTask[0].setChecked(edited.newTask);
                            editorRoot[0].setChecked(edited.root);
                            if ("android.intent.action.MAIN".equals(edited.action)) {
                                editorMainAction[0].setChecked(true);
                            } else if ("android.intent.action.VIEW".equals(edited.action)
                                    || edited.action.isEmpty()) {
                                editorViewAction[0].setChecked(true);
                            } else {
                                editorCustomActionChoice[0].setChecked(true);
                            }
                        }));
                dataInput = editorInput(I18n.get(R.string.ed_sg_extra_data_hint), target.dataUri, false);
                extrasInput = editorInput(I18n.get(R.string.ed_sg_extra_extras_hint), target.extras, true);
                editorData[0] = dataInput;
                editorExtras[0] = extrasInput;
                form.addView(dataInput);
                form.addView(extrasInput);
                TextView actionTitle = new TextView(activity);
                actionTitle.setText(I18n.get(R.string.ed_sg_launch_action));
                actionTitle.setTextColor(activity.subtextColor());
                actionTitle.setTextSize(13f);
                actionTitle.setPadding(0, Math.round(dp(6)), 0, 0);
                form.addView(actionTitle);
                actionGroup = new RadioGroup(activity);
                actionGroup.setOrientation(RadioGroup.VERTICAL);
                RadioButton viewAction = new RadioButton(activity);
                viewAction.setText("android.intent.action.VIEW");
                RadioButton mainAction = new RadioButton(activity);
                mainAction.setText("android.intent.action.MAIN");
                RadioButton customAction = new RadioButton(activity);
                customAction.setId(View.generateViewId());
                customAction.setText(I18n.get(R.string.ed_sg_custom_action));
                editorViewAction[0] = viewAction;
                editorMainAction[0] = mainAction;
                editorCustomActionChoice[0] = customAction;
                actionGroup.addView(viewAction);
                actionGroup.addView(mainAction);
                actionGroup.addView(customAction);
                if ("android.intent.action.MAIN".equals(target.action)) mainAction.setChecked(true);
                else if ("android.intent.action.VIEW".equals(target.action) || target.action.isEmpty()) {
                    viewAction.setChecked(true);
                } else customAction.setChecked(true);
                form.addView(actionGroup);
                customActionInput = editorInput(I18n.get(R.string.ed_sg_custom_action_hint), target.action, false);
                editorCustomAction[0] = customActionInput;
                customActionInput.setVisibility(customAction.isChecked() ? View.VISIBLE : View.GONE);
                form.addView(customActionInput);
                EditText finalCustomActionInput = customActionInput;
                actionGroup.setOnCheckedChangeListener((group, checkedId) ->
                        finalCustomActionInput.setVisibility(checkedId == customAction.getId()
                                ? View.VISIBLE : View.GONE));
                newTaskInput = new CheckBox(activity);
                newTaskInput.setText(I18n.get(R.string.ed_sg_use_new_task));
                newTaskInput.setChecked(target.newTask);
                editorNewTask[0] = newTaskInput;
                form.addView(newTaskInput);
                rootInput = new CheckBox(activity);
                rootInput.setText(I18n.get(R.string.ed_sg_use_root));
                rootInput.setChecked(target.root);
                editorRoot[0] = rootInput;
                form.addView(rootInput);
            } else {
                valueInput = editorInput(target.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI
                        ? "Intent URI" : "Scheme URL", target.value, true);
                form.addView(valueInput);
            }

            ScrollView scroll = new ScrollView(activity);
            scroll.addView(form);
            AlertDialog dialog = new AlertDialog.Builder(activity)
                    .setTitle(I18n.get(R.string.ed_sg_edit_custom_title))
                    .setView(scroll)
                    .setNegativeButton(I18n.get(R.string.ed_cancel), null)
                    .setPositiveButton(I18n.get(R.string.ed_save), null)
                    .create();
            dialog.show();
            styleBottomDialog(dialog);
            EditText finalValueInput = valueInput;
            EditText finalDataInput = dataInput;
            EditText finalExtrasInput = extrasInput;
            EditText finalCustomActionInput2 = customActionInput;
            RadioGroup finalActionGroup = actionGroup;
            CheckBox finalNewTaskInput = newTaskInput;
            CheckBox finalRootInput = rootInput;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String customName = nameInput.getText().toString().trim();
                if (customName.isEmpty()) {
                    nameInput.setError(I18n.get(R.string.ed_sg_enter_action_name));
                    return;
                }
                SideGestureTargetStore.Target old = draftTarget[0];
                SideGestureTargetStore.Target saved;
                if (old.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY) {
                    String selectedAction = finalActionGroup.getCheckedRadioButtonId() ==
                            finalActionGroup.getChildAt(1).getId()
                            ? "android.intent.action.MAIN"
                            : finalActionGroup.getCheckedRadioButtonId() ==
                            finalActionGroup.getChildAt(0).getId()
                            ? "android.intent.action.VIEW"
                            : finalCustomActionInput2.getText().toString().trim();
                    saved = new SideGestureTargetStore.Target(old.id, old.type, old.label, old.value,
                            finalDataInput.getText().toString().trim(), finalExtrasInput.getText().toString(),
                            selectedAction, finalNewTaskInput.isChecked(), finalRootInput.isChecked(), customName);
                } else if (old.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP) {
                    saved = new SideGestureTargetStore.Target(old.id, old.type, old.label, old.value,
                            customName);
                } else {
                    String value = finalValueInput.getText().toString().trim();
                    if (value.isEmpty()) {
                        finalValueInput.setError(I18n.get(R.string.ed_sg_enter_target_content));
                        return;
                    }
                    saved = new SideGestureTargetStore.Target(old.id, old.type, value, value,
                            customName);
                }
                List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                        SideGestureTargetStore.readRaw(prefs));
                for (int i = 0; i < targets.size(); i++) {
                    if (targets.get(i).id == saved.id) {
                        targets.set(i, saved);
                        break;
                    }
                }
                prefs.edit().putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                        SideGestureTargetStore.encode(targets)).apply();
                SettingsStore.notifyChanged(activity);
                activity.notifySideGestureActionsChanged();
                invalidate();
                dialog.dismiss();
                if (onSaved != null) onSaved.run();
            });
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                if (editorHasChanges(target, draftTarget[0], nameInput,
                        finalValueInput, finalDataInput, finalExtrasInput, finalCustomActionInput2,
                        finalActionGroup, finalNewTaskInput, finalRootInput)) {
                    confirmDiscard(dialog::dismiss, null);
                } else dialog.dismiss();
            });
            dialog.setCanceledOnTouchOutside(true);
            dialog.setOnCancelListener(d -> activity.getWindow().getDecorView().post(() -> {
                if (editorHasChanges(target, draftTarget[0], nameInput,
                        finalValueInput, finalDataInput, finalExtrasInput, finalCustomActionInput2,
                        finalActionGroup, finalNewTaskInput, finalRootInput)) {
                    confirmDiscard(dialog::dismiss, dialog::show);
                }
            }));
            dialog.setOnKeyListener((d, keyCode, event) -> {
                if (keyCode != KeyEvent.KEYCODE_BACK || event.getAction() != KeyEvent.ACTION_UP) {
                    return false;
                }
                if (editorHasChanges(target, draftTarget[0], nameInput,
                        finalValueInput, finalDataInput, finalExtrasInput, finalCustomActionInput2,
                        finalActionGroup, finalNewTaskInput, finalRootInput)) {
                    confirmDiscard(dialog::dismiss, null);
                } else {
                    dialog.dismiss();
                }
                return true;
            });
            activity.attachDialogButtonHaptics(dialog);
        }

        private void showPendingActionEditor(int directionIndex, int tier, int slot, int action) {
            TextView summary = new TextView(activity);
            String label = action == SIDE_GESTURE_INHERIT_LONG
                    ? (tier == SIDE_GESTURE_FAR ? I18n.get(R.string.ed_sg_inherit_mid) : I18n.get(R.string.ed_sg_inherit_near))
                    : actionLabelForAction(action);
            summary.setText(I18n.get(R.string.ed_sg_switch_action_msg, label));
            summary.setTextColor(activity.textColor());
            summary.setTextSize(16f);
            summary.setPadding(Math.round(dp(24)), Math.round(dp(12)),
                    Math.round(dp(24)), Math.round(dp(18)));
            AlertDialog dialog = new AlertDialog.Builder(activity)
                    .setTitle(I18n.get(R.string.ed_sg_switch_action_title))
                    .setView(summary)
                    .setNegativeButton(I18n.get(R.string.ed_cancel), null)
                    .setPositiveButton(I18n.get(R.string.ed_save), null)
                    .create();
            dialog.show();
            styleBottomDialog(dialog);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                if (fanMode) {
                    prefs.edit().putInt(SettingsStore.SIDE_GESTURE_FAN_ACTION_KEYS[tier][slot], action).apply();
                    fanActions[tier][slot] = action;
                } else {
                    activity.commitSideGestureAction(cornerMode, tier, slot, action);
                    actions[tier][slot] = action;
                }
                invalidate();
                dialog.dismiss();
            });
            activity.attachDialogButtonHaptics(dialog);
        }

        private EditText editorInput(String hint, String value, boolean multiline) {
            EditText input = new EditText(activity);
            input.setHint(hint);
            input.setText(value == null ? "" : value);
            input.setTextColor(activity.textColor());
            input.setHintTextColor(activity.subtextColor());
            input.setTextSize(15f);
            input.setPadding(Math.round(dp(12)), Math.round(dp(6)),
                    Math.round(dp(12)), Math.round(dp(6)));
            input.setBackground(activity.outlinedRect(activity.surfaceColor(),
                    activity.strokeColor(), 1, 8));
            if (multiline) {
                input.setGravity(Gravity.TOP | Gravity.START);
                input.setMinHeight(Math.round(dp(88)));
                input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                        | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            } else {
                input.setSingleLine(true);
                input.setMinHeight(Math.round(dp(48)));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = Math.round(dp(8));
            input.setLayoutParams(params);
            return input;
        }

        private String targetSummary(SideGestureTargetStore.Target target) {
            switch (target.type) {
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP:
                    return I18n.get(R.string.ed_sg_target_summary_app, target.label, target.value);
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY:
                    return I18n.get(R.string.ed_sg_target_summary_activity, target.label, target.value);
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI:
                    return I18n.get(R.string.ed_sg_target_summary_intent, target.value);
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL:
                    return I18n.get(R.string.ed_sg_target_summary_scheme, target.value);
                default:
                    return target.label;
            }
        }

        private boolean editorHasChanges(SideGestureTargetStore.Target original,
                SideGestureTargetStore.Target draft, EditText name, EditText value,
                EditText data, EditText extras, EditText customAction,
                RadioGroup actionGroup, CheckBox newTask, CheckBox root) {
            if (draft.type != original.type || !draft.label.equals(original.label)
                    || !draft.value.equals(original.value)
                    || !name.getText().toString().trim().equals(draft.customName)) return true;
            if (draft.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI
                    || draft.type == SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL) {
                return value != null && !value.getText().toString().trim().equals(draft.value);
            }
            if (draft.type != SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY) return false;
            String selectedAction = actionGroup.getCheckedRadioButtonId() ==
                    actionGroup.getChildAt(1).getId()
                    ? "android.intent.action.MAIN"
                    : actionGroup.getCheckedRadioButtonId() == actionGroup.getChildAt(0).getId()
                    ? "android.intent.action.VIEW" : customAction.getText().toString().trim();
            return !selectedAction.equals(draft.action)
                    || !data.getText().toString().trim().equals(draft.dataUri)
                    || !extras.getText().toString().equals(draft.extras)
                    || newTask.isChecked() != draft.newTask || root.isChecked() != draft.root;
        }

        private SideGestureTargetStore.Target replaceDraftTarget(
                SideGestureTargetStore.Target original,
                SideGestureTargetStore.Target replacement,
                SideGestureTargetStore.Target[] draftTarget, TextView summary) {
            SideGestureTargetStore.Target edited = new SideGestureTargetStore.Target(
                    original.id, replacement.type, replacement.label, replacement.value,
                    replacement.dataUri, replacement.extras, replacement.action,
                    replacement.newTask, replacement.root, original.customName);
            List<SideGestureTargetStore.Target> targets = SideGestureTargetStore.parse(
                    SideGestureTargetStore.readRaw(prefs));
            targets.removeIf(item -> item.id == replacement.id);
            prefs.edit().putString(SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON,
                    SideGestureTargetStore.encode(targets)).apply();
            draftTarget[0] = edited;
            summary.setText(targetSummary(edited));
            return edited;
        }

        private void confirmDiscard(Runnable onDiscard, Runnable onKeepEditing) {
            new AlertDialog.Builder(activity)
                    .setMessage(I18n.get(R.string.ed_sg_discard_msg))
                    .setNegativeButton(I18n.get(R.string.ed_sg_keep_editing), (d, which) -> {
                        if (onKeepEditing != null) onKeepEditing.run();
                    })
                    .setPositiveButton(I18n.get(R.string.ed_sg_discard), (d, which) -> onDiscard.run())
                    .show();
        }

        private void styleBottomDialog(AlertDialog dialog) {
            activity.styleDialog(dialog);
            if (dialog.getWindow() != null) {
                dialog.getWindow().setGravity(Gravity.BOTTOM);
                dialog.getWindow().setBackgroundDrawable(activity.roundRect(
                        activity.surfaceSoftColor(), 20));
                dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }

        private int hitHandle(float x, float y) {
            float hit = dp(28);
            if (fanMode) {
                float inward = (x - originX) * direction;
                float radius = (float) Math.hypot(inward, y - centerY);
                float[] radii = {shortDistanceDp * scale, longDistanceDp * scale,
                        (longDistanceDp + fanCornerDistanceDp) * scale};
                int side = leftSide ? 0 : 1;
                int[][] bounds = {fanShortBoundariesBySide[side], fanLongBoundariesBySide[side]};
                int[] boundaryRadii = {
                        Math.round((radii[0] + radii[1]) * 0.5f),
                        Math.round((radii[1] + radii[2]) * 0.5f)
                };
                int target = DRAG_NONE;
                for (int band = 0; band < bounds.length; band++) {
                    for (int i = 0; i < bounds[band].length; i++) {
                        float angle = bounds[band][i] / 10f;
                        float bx = originX + direction * (float) Math.cos(Math.toRadians(angle)) * boundaryRadii[band];
                        float by = centerY + (float) Math.sin(Math.toRadians(angle)) * boundaryRadii[band];
                        float distance = (float) Math.hypot(x - bx, y - by);
                        if (distance < hit) {
                            hit = distance;
                            target = band == 0 ? DRAG_FAN_SHORT_1 + i : DRAG_FAN_LONG_1 + i;
                        }
                    }
                }
                if (target != DRAG_NONE) return target;
                int[] distanceTargets = {DRAG_SHORT, DRAG_LONG, DRAG_FAR};
                for (int i = 0; i < radii.length; i++) {
                    float distance = Math.abs(radius - radii[i]);
                    if (distance < hit && inward > 0f) {
                        hit = distance;
                        target = distanceTargets[i];
                    }
                }
                return target;
            }
            if (cornerMode) {
                int[] distances = {shortDistanceDp, longDistanceDp, farDistanceDp};
                int[] targets = {DRAG_SHORT, DRAG_LONG, DRAG_FAR};
                int count = farEnabled ? 3 : splitEnabled ? 2 : 1;
                int target = DRAG_NONE;
                for (int tier = 0; tier < count; tier++) {
                    float distance = (float) Math.hypot(x - handleX(distances[tier]),
                            y - (centerY - distances[tier] * scale * 0.7071f));
                    if (distance <= hit) {
                        hit = distance;
                        target = targets[tier];
                    }
                }
                return target;
            }
            float angleDistance = angleHandleDistanceDp();
            float angleX = screenX(angleDistance);
            float upY = centerY - angleDistance
                    * (float) Math.tan(Math.toRadians(angleDegrees(upAngle))) * scale;
            float downY = centerY + angleDistance
                    * (float) Math.tan(Math.toRadians(angleDegrees(downAngle))) * scale;
            if (Math.hypot(x - angleX, y - upY) <= hit) return DRAG_UP_ANGLE;
            if (Math.hypot(x - angleX, y - downY) <= hit) return DRAG_DOWN_ANGLE;
            float verticalDistance = Math.max(32f, Math.min(shortDistanceDp,
                    getWidth() / scale * 0.18f));
            float verticalX = screenX(verticalDistance);
            float minY = centerY - minVerticalDp * scale;
            float maxY = centerY + minVerticalDp * scale;
            if (Math.hypot(x - verticalX, y - minY) <= hit
                    || Math.hypot(x - verticalX, y - maxY) <= hit) return DRAG_MIN_VERTICAL;
            float nearest = (float) Math.hypot(x - handleX(shortDistanceDp), y - centerY);
            int target = nearest <= hit ? DRAG_SHORT : DRAG_NONE;
            if (splitEnabled) {
                float distance = (float) Math.hypot(x - handleX(longDistanceDp), y - centerY);
                if (distance <= hit && distance < nearest) {
                    nearest = distance;
                    target = DRAG_LONG;
                }
            }
            if (farEnabled) {
                float distance = (float) Math.hypot(x - handleX(farDistanceDp), y - centerY);
                if (distance <= hit && distance < nearest) target = DRAG_FAR;
            }
            return target;
        }

        private float handleX(int distanceDp) {
            return screenX(cornerMode ? distanceDp * 0.7071f : distanceDp);
        }

        private int hitActionLabel(float x, float y) {
            for (int mode = farEnabled ? SIDE_GESTURE_FAR : splitEnabled ? SIDE_GESTURE_LONG : SIDE_GESTURE_SHORT; mode >= 0; mode--) {
                for (int index = 0; index < 6; index++) {
                    if (actionLabelBounds[mode][index].contains(x, y)) {
                        return fanMode ? mode * 10 + index : mode * 3 + (cornerMode ? 0 : index % 3);
                    }
                }
            }
            return -1;
        }

        private String actionLabel(int index, int tier) {
            int action = actions[tier][index];
            if (cornerMode) {
                while (action == SIDE_GESTURE_INHERIT_LONG && tier > 0) {
                    action = actions[--tier][index];
                }
            } else if (action == SIDE_GESTURE_INHERIT_LONG) {
                action = actions[SIDE_GESTURE_LONG][index];
            }
            return actionLabelForAction(action);
        }

        private int fanSlot(int band, int zone, int side) {
            return band == 0 ? side * 3 + zone
                    : band == 1 ? side * 5 + zone : side * 2 + zone;
        }

        private String actionLabelForFan(int band, int zone, int side) {
            int slot = fanSlot(band, zone, side);
            return actionLabelForAction(fanActions[band][slot]);
        }

        private String actionLabelForAction(int action) {
            switch (action) {
                case SettingsStore.SIDE_GESTURE_ACTION_BACK: return I18n.get(R.string.ed_back);
                case SettingsStore.SIDE_GESTURE_ACTION_HOME: return I18n.get(R.string.ed_sg_act_home);
                case SettingsStore.SIDE_GESTURE_ACTION_RECENTS: return I18n.get(R.string.ed_sg_act_recents);
                case SettingsStore.SIDE_GESTURE_ACTION_LOCK_SCREEN: return I18n.get(R.string.ed_sg_act_lock_screen);
                case SettingsStore.SIDE_GESTURE_ACTION_END_CURRENT_TASK: return I18n.get(R.string.ed_sg_act_end_task);
                case SettingsStore.SIDE_GESTURE_ACTION_GLOBAL_ASSISTANT: return I18n.get(R.string.ed_sg_act_global_assistant);
                case SettingsStore.SIDE_GESTURE_ACTION_TASK_SCALE: return I18n.get(R.string.ed_sg_act_task_scale);
                case SettingsStore.SIDE_GESTURE_ACTION_TASK_SWITCHER: return I18n.get(R.string.ed_sg_act_task_switcher);
                case SettingsStore.SIDE_GESTURE_ACTION_QUICK_TOOLS: return I18n.get(R.string.ed_sg_act_quick_tools);
                case SettingsStore.SIDE_GESTURE_ACTION_APP_LAUNCHER: return I18n.get(R.string.ed_sg_act_app_launcher);
                case SettingsStore.SIDE_GESTURE_ACTION_WINDOWMODE_PANEL: return I18n.get(R.string.ed_sg_act_window_panel);
                case SettingsStore.SIDE_GESTURE_ACTION_WELT_WINDOW: return I18n.get(R.string.ed_sg_act_welt_window);
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP: return I18n.get(R.string.ed_sg_act_specific_app);
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY: return I18n.get(R.string.ed_sg_act_specific_activity);
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI: return "Intent URI";
                case SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL: return "Scheme URL";
                default:
                    SideGestureTargetStore.Target target = SideGestureTargetStore.find(
                            SettingsStore.readString(prefs,
                                    SettingsStore.KEY_SIDE_GESTURE_TARGETS_JSON, "[]"), action);
                    if (target != null) {
                        if (!target.customName.isEmpty()) return target.customName;
                        switch (target.type) {
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_APP: return I18n.get(R.string.ed_sg_act_open_app);
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_ACTIVITY: return I18n.get(R.string.ed_sg_act_open_activity);
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_INTENT_URI: return I18n.get(R.string.ed_sg_act_open_intent);
                            case SettingsStore.SIDE_GESTURE_ACTION_OPEN_SCHEME_URL:
                                return I18n.get(R.string.ed_sg_act_open_scheme);
                        }
                    }
                    return I18n.get(R.string.ed_sg_act_none);
            }
        }

        private String directionName(int direction) {
            if (cornerMode) return leftSide ? I18n.get(R.string.ed_sg_corner_left) : I18n.get(R.string.ed_sg_corner_right);
            return direction == 0 ? I18n.get(R.string.ed_sg_dir_horizontal)
                    : direction == 1 ? I18n.get(R.string.ed_sg_dir_up_diag)
                    : I18n.get(R.string.ed_sg_dir_down_diag);
        }

        private String fanDirectionName(int band, int zone) {
            if (band == 0) return new String[]{
                    I18n.get(R.string.ed_sg_fan_upper),
                    I18n.get(R.string.ed_sg_fan_middle),
                    I18n.get(R.string.ed_sg_fan_lower)
            }[zone];
            if (band == 1) return new String[]{
                    I18n.get(R.string.ed_sg_fan_upper_outer),
                    I18n.get(R.string.ed_sg_fan_upper_mid),
                    I18n.get(R.string.ed_sg_fan_middle),
                    I18n.get(R.string.ed_sg_fan_lower_mid),
                    I18n.get(R.string.ed_sg_fan_lower_outer)
            }[zone];
            return zone == 0 ? I18n.get(R.string.ed_sg_fan_top_corner) : I18n.get(R.string.ed_sg_fan_bottom_corner);
        }

        private int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }

        private float topInset() {
            return statusBarHeight();
        }

        private int statusBarHeight() {
            int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
            return id == 0 ? Math.round(dp(24)) : getResources().getDimensionPixelSize(id);
        }

        private int navigationBarHeight() {
            int id = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            return id == 0 ? Math.round(dp(24)) : getResources().getDimensionPixelSize(id);
        }

        private float dp(float value) {
            return value * density;
        }
    }
}
