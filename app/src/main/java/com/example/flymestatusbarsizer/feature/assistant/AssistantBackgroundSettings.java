package com.example.flymestatusbarsizer.feature.assistant;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.LinearLayout;

import com.example.flymestatusbarsizer.MainActivity;
import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.config.SettingsStore;
import com.example.flymestatusbarsizer.util.I18n;

public final class AssistantBackgroundSettings {
    private static final int REQUEST_IMAGE = 4701;
    private AssistantBackgroundSettings() { }

    public static void addRows(MainActivity activity, LinearLayout page) {
        LinearLayout customOptions = new LinearLayout(activity);
        customOptions.setOrientation(LinearLayout.VERTICAL);
        customOptions.setVisibility(SettingsStore.readBoolean(activity.prefs(),
                SettingsStore.KEY_ASSISTANT_BACKGROUND_CUSTOM, false) ? View.VISIBLE : View.GONE);
        activity.addSwitchRow(page, I18n.get(activity, R.string.hk_bg_use_custom_title),
                I18n.get(activity, R.string.hk_bg_use_custom_desc),
                SettingsStore.KEY_ASSISTANT_BACKGROUND_CUSTOM, false,
                (buttonView, isChecked) -> customOptions.setVisibility(isChecked ? View.VISIBLE : View.GONE));
        String id = activity.prefs().getString(SettingsStore.KEY_ASSISTANT_BACKGROUND_IMAGE, "");
        boolean available = AssistantBackgroundImages.validId(id)
                && AssistantBackgroundImages.file(activity, id, false).isFile();
        activity.addActionButtonRow(page, I18n.get(activity, R.string.hk_bg_image_title),
                I18n.get(activity, R.string.hk_bg_image_desc),
                I18n.get(activity, available ? R.string.hk_bg_change_image : R.string.hk_bg_pick_image),
                () -> pickImage(activity));
        activity.addChoiceRow(customOptions, I18n.get(activity, R.string.hk_bg_top_color_title),
                I18n.get(activity, R.string.hk_bg_top_color_desc),
                SettingsStore.KEY_ASSISTANT_BACKGROUND_FOREGROUND_MODE,
                SettingsStore.ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR,
                new int[]{SettingsStore.ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR,
                        SettingsStore.ASSISTANT_FOREGROUND_BLACK, SettingsStore.ASSISTANT_FOREGROUND_WHITE},
                new String[]{
                        I18n.get(activity, R.string.hk_bg_color_follow_status_bar),
                        I18n.get(activity, R.string.hk_bg_color_black),
                        I18n.get(activity, R.string.hk_bg_color_white)});
        page.addView(customOptions, activity.matchWrap());
        activity.addDivider(page);
        activity.addSwitchRow(page, I18n.get(activity, R.string.hk_bg_blur_title),
                I18n.get(activity, R.string.hk_bg_blur_desc),
                SettingsStore.KEY_ASSISTANT_BACKGROUND_BLUR, SettingsStore.DEFAULT_ASSISTANT_BACKGROUND_BLUR);
        activity.addDivider(page);
        activity.addActionButtonRow(page, I18n.get(activity, R.string.hk_bg_reset_title),
                I18n.get(activity, R.string.hk_bg_reset_desc),
                I18n.get(activity, R.string.hk_bg_reset_btn), () -> {
                    Context context = activity.getApplicationContext();
                    AssistantBackgroundImages.WORKER.execute(() -> {
                        if (!saveSettings(context, "", true)) {
                            finish(activity, I18n.get(context, R.string.hk_bg_reset_failed), false);
                            return;
                        }
                        finish(activity, I18n.get(context, R.string.hk_bg_reset_done), true);
                    });
                });
    }

    private static void pickImage(MainActivity activity) {
        // Try the system photo picker directly, including devices with a backported picker.
        // Its single-selection result grants access to just the selected image.
        Intent picker = new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            activity.startActivityForResult(picker, REQUEST_IMAGE);
        } catch (ActivityNotFoundException unavailable) {
            Intent gallery = new Intent(Intent.ACTION_PICK)
                    .setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try { activity.startActivityForResult(gallery, REQUEST_IMAGE); }
            catch (ActivityNotFoundException error) { activity.showToast(I18n.get(activity, R.string.hk_bg_no_picker)); }
        }
    }

    public static boolean onResult(MainActivity activity, int requestCode, Uri uri) {
        if (requestCode != REQUEST_IMAGE) return false;
        activity.showToast(I18n.get(activity, R.string.hk_bg_processing));
        Context context = activity.getApplicationContext();
        AssistantBackgroundImages.WORKER.execute(() -> {
            try {
                String id = AssistantBackgroundImages.importImage(context, uri);
                if (!saveSettings(context, id, false))
                    throw new java.io.IOException(I18n.get(context, R.string.hk_bg_err_save_settings));
                finish(activity, I18n.get(context, R.string.hk_bg_saved), true);
            } catch (Exception | OutOfMemoryError error) {
                android.util.Log.w("FlymeAssistantGesture", "Cannot import background image", error);
                finish(activity, I18n.get(context, R.string.hk_bg_process_failed), false);
            }
        });
        return true;
    }

    private static boolean saveSettings(Context context, String imageId, boolean reset) {
        android.content.SharedPreferences.Editor editor = SettingsStore.prefs(context).edit();
        if (reset) {
            editor.remove(SettingsStore.KEY_ASSISTANT_BACKGROUND_IMAGE)
                    .putBoolean(SettingsStore.KEY_ASSISTANT_BACKGROUND_CUSTOM, false)
                    .putBoolean(SettingsStore.KEY_ASSISTANT_BACKGROUND_BLUR, true)
                    .putInt(SettingsStore.KEY_ASSISTANT_BACKGROUND_FOREGROUND_MODE,
                            SettingsStore.ASSISTANT_FOREGROUND_FOLLOW_STATUS_BAR);
        } else {
            editor.putString(SettingsStore.KEY_ASSISTANT_BACKGROUND_IMAGE, imageId)
                    .putBoolean(SettingsStore.KEY_ASSISTANT_BACKGROUND_CUSTOM, true);
        }
        if (!editor.commit()) return false;
        SettingsStore.notifyChanged(context);
        AssistantBackgroundImages.deleteUnused(context, reset ? "" : imageId);
        return true;
    }

    private static void finish(MainActivity activity, String message, boolean refresh) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            activity.showToast(message);
            if (refresh) activity.recreate();
        });
    }
}
