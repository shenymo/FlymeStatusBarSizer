package com.example.flymestatusbarsizer.feature.wifi;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.os.PersistableBundle;
import android.text.Layout;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.flymestatusbarsizer.FlymeStatusBarSizer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class WifiSharePasswordHooks {
    private static final String PACKAGE = "com.meizu.connectivitysettings";
    private static final String TAG = "WifiSharePasswordHooks";
    private static final ThreadLocal<ShareSession> ACTIVE_SHARE = new ThreadLocal<>();

    private WifiSharePasswordHooks() {}

    public static void install(FlymeStatusBarSizer module, ClassLoader loader) {
        try {
            Class<?> settings = Class.forName(PACKAGE + ".wifi.WifiInfoSettings", false, loader);
            Class<?> config = Class.forName(PACKAGE + ".WifiNetworkConfig", false, loader);
            Class<?> ids = Class.forName(PACKAGE + ".R$id", false, loader);
            Class<?> strings = Class.forName(PACKAGE + ".R$string", false, loader);
            int qrImageId = ids.getField("qr_code_iv").getInt(null);
            int passwordLabelId = strings.getField("wifi_password").getInt(null);

            Field dialogField = settings.getDeclaredField("mQrCodeShareDialog");
            Field passwordField = config.getDeclaredField("mPreSharedKey");
            Field securityField = config.getDeclaredField("mSecurity");
            dialogField.setAccessible(true);
            passwordField.setAccessible(true);
            securityField.setAccessible(true);
            Method showDialog = settings.getDeclaredMethod("showQrCodeDialog");
            Method getQrCode = config.getDeclaredMethod("getQrCode");

            module.intercept(getQrCode, chain -> {
                ShareSession session = ACTIVE_SHARE.get();
                if (session != null) {
                    Object network = chain.getThisObject();
                    try {
                        if (!"nopass".equals(securityField.get(network))) {
                            session.password = (String) passwordField.get(network);
                        }
                    } catch (IllegalAccessException error) {
                        module.log(Log.WARN, TAG, "Unable to read the Wi-Fi share configuration", error);
                    }
                }
                return chain.proceed();
            });

            module.intercept(showDialog, chain -> {
                ShareSession previous = ACTIVE_SHARE.get();
                ShareSession session = new ShareSession();
                ACTIVE_SHARE.set(session);
                Object result;
                try {
                    result = chain.proceed();
                } finally {
                    if (previous == null) {
                        ACTIVE_SHARE.remove();
                    } else {
                        ACTIVE_SHARE.set(previous);
                    }
                }

                String password = session.password;
                if (!TextUtils.isEmpty(password) && !"*".equals(password)) {
                    try {
                        if (dialogField.get(chain.getThisObject()) instanceof Dialog dialog
                                && dialog.isShowing()) {
                            addPasswordRow(dialog, qrImageId, passwordLabelId, password);
                        }
                    } catch (IllegalAccessException | RuntimeException error) {
                        module.log(Log.WARN, TAG, "Unable to add the Wi-Fi password row", error);
                    }
                }
                return result;
            });
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            module.log(Log.WARN, TAG, "Unable to install Wi-Fi share password hooks", error);
        }
    }

    private static void addPasswordRow(Dialog dialog, int qrImageId, int passwordLabelId,
            String password) {
        View qrImage = dialog.findViewById(qrImageId);
        if (qrImage == null || !(qrImage.getParent() instanceof LinearLayout content)) {
            return;
        }

        Context context = content.getContext();
        Resources resources = context.getResources();
        int rowLayoutId = resources.getIdentifier("mz_wifi_info_row", "layout", PACKAGE);
        int nameId = resources.getIdentifier("name", "id", PACKAGE);
        int valueId = resources.getIdentifier("value", "id", PACKAGE);
        int copyIconId = resources.getIdentifier("mz_titlebar_ic_copy", "drawable", PACKAGE);

        ColorStateList primaryColor = resolveThemeColor(context, "colorOnSurface",
                android.R.attr.textColorPrimary);
        ColorStateList secondaryColor = resolveThemeColor(context, "colorOnSurfaceVariant",
                android.R.attr.textColorSecondary);

        LinearLayout row = (LinearLayout) LayoutInflater.from(context)
                .inflate(rowLayoutId, content, false);
        LinearLayout.LayoutParams rowParams = (LinearLayout.LayoutParams) row.getLayoutParams();
        rowParams.setMarginStart(0);
        rowParams.setMarginEnd(0);
        row.setMinimumHeight(dp(context, 48));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBaselineAligned(false);
        int verticalPadding = dp(context, 8);
        row.setPadding(0, verticalPadding, 0, verticalPadding);
        row.setFocusable(true);

        TypedValue background = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,
                background, true) && background.resourceId != 0) {
            row.setBackgroundResource(background.resourceId);
        }
        row.setOnClickListener(view -> copyPassword(context, passwordLabelId, password));

        TextView nameView = row.findViewById(nameId);
        LinearLayout.LayoutParams nameParams =
                (LinearLayout.LayoutParams) nameView.getLayoutParams();
        nameParams.weight = 0f;
        nameParams.setMarginEnd(dp(context, 16));
        nameView.setGravity(Gravity.START);
        nameView.setTextColor(secondaryColor);
        nameView.setText(passwordLabelId);

        TextView valueView = row.findViewById(valueId);
        LinearLayout.LayoutParams valueParams =
                (LinearLayout.LayoutParams) valueView.getLayoutParams();
        valueParams.width = 0;
        valueParams.weight = 1f;
        valueParams.setMarginEnd(dp(context, 8));
        valueView.setSingleLine(false);
        valueView.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        valueView.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        valueView.setGravity(Gravity.END);
        valueView.setTextColor(primaryColor);
        valueView.setText(password);

        ImageView copyIcon = new ImageView(context);
        copyIcon.setImageResource(copyIconId);
        copyIcon.setImageTintList(secondaryColor);
        copyIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        copyIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        int iconSize = dp(context, 16);
        row.addView(copyIcon, new LinearLayout.LayoutParams(iconSize, iconSize));

        content.addView(row);
    }

    private static ColorStateList resolveThemeColor(Context context, String attrName, int fallbackAttr) {
        int attrId = context.getResources().getIdentifier(attrName, "attr", PACKAGE);
        TypedValue typedValue = new TypedValue();
        Resources.Theme theme = context.getTheme();
        if (!theme.resolveAttribute(attrId, typedValue, true)) {
            theme.resolveAttribute(fallbackAttr, typedValue, true);
        }
        if (typedValue.resourceId != 0) {
            return context.getColorStateList(typedValue.resourceId);
        }
        return ColorStateList.valueOf(typedValue.data);
    }

    private static void copyPassword(Context context, int passwordLabelId, String password) {
        ClipData clip = ClipData.newPlainText(context.getString(passwordLabelId), password);
        PersistableBundle extras = new PersistableBundle();
        extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
        clip.getDescription().setExtras(extras);
        context.getSystemService(ClipboardManager.class).setPrimaryClip(clip);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static final class ShareSession {
        String password;
    }
}
