package com.example.flymestatusbarsizer.feature.openwith;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.webkit.MimeTypeMap;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import java.util.Locale;

public enum OpenWithContentType {
    DEFAULT("Default / Other", R.string.nsl_common_default_other, "*/*"),
    WEB("Web", R.string.nsl_content_web, "text/html"),
    IMAGE("Image", R.string.nsl_content_image, "image/jpeg"),
    VIDEO("Video", R.string.nsl_content_video, "video/mp4"),
    TEXT("Text", R.string.nsl_content_text, "text/plain"),
    PDF("PDF", R.string.nsl_content_pdf, "application/pdf"),
    AUDIO("Audio", R.string.nsl_content_audio, "audio/mpeg"),
    APK("APK", R.string.nsl_content_apk, "application/vnd.android.package-archive"),
    ARCHIVE("Archive", R.string.nsl_content_archive, "application/zip"),
    OTHER("Other Files", R.string.nsl_content_other_files, "application/octet-stream");

    public final String label;
    @StringRes
    public final int labelRes;
    public final String mime;

    OpenWithContentType(String label, @StringRes int labelRes, String mime) {
        this.label = label;
        this.labelRes = labelRes;
        this.mime = mime;
    }

    public String getLabel() {
        return I18n.get(labelRes);
    }

    @Override
    public String toString() {
        return getLabel();
    }

    public static OpenWithContentType resolve(Context context, Intent intent) {
        if (intent == null) return DEFAULT;
        Uri data = intent.getData();
        if (data != null && ("http".equals(data.getScheme()) || "https".equals(data.getScheme()))) {
            return WEB;
        }
        String mime = intent.getType();
        if (isGenericMime(mime) && data != null && "content".equals(data.getScheme())) {
            try {
                mime = context.getContentResolver().getType(data);
            } catch (RuntimeException ignored) {
                mime = null;
            }
        }
        OpenWithContentType type = fromMime(mime);
        if (type != DEFAULT) return type;
        if (data != null) {
            String path = data.getLastPathSegment();
            if (path != null) {
                int dot = path.lastIndexOf('.');
                if (dot >= 0 && dot < path.length() - 1) {
                    return fromMime(MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                            path.substring(dot + 1).toLowerCase(Locale.ROOT)));
                }
            }
        }
        return DEFAULT;
    }

    public static OpenWithContentType fromMime(String mime) {
        if (isGenericMime(mime)) return DEFAULT;
        String value = mime.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        if (value.equals("text/html") || value.equals("application/xhtml+xml")) return WEB;
        if (value.startsWith("image/")) return IMAGE;
        if (value.startsWith("video/")) return VIDEO;
        if (value.startsWith("text/")) return TEXT;
        if (value.equals("application/pdf")) return PDF;
        if (value.startsWith("audio/")) return AUDIO;
        if (value.equals("application/vnd.android.package-archive")) return APK;
        if (value.equals("application/zip") || value.equals("application/x-7z-compressed")
                || value.equals("application/x-rar-compressed")) return ARCHIVE;
        return OTHER;
    }

    private static boolean isGenericMime(String mime) {
        if (mime == null) return true;
        String value = mime.split(";", 2)[0].trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() || value.equals("*/*") || value.equals("application/*")
                || value.equals("application/octet-stream");
    }
}
