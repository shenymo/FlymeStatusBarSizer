package com.example.flymestatusbarsizer.feature.onehanded;

import android.net.Uri;

import com.example.flymestatusbarsizer.BuildConfig;

public final class OneStepWorkspaceProtocol {
    public static final String URI = "flymestatusbarsizer://workspace/open";
    public static final String ACTION_OPEN = BuildConfig.APPLICATION_ID + ".action.OPEN_WORKSPACE";
    static final String ACTION_TILE_TOGGLE = BuildConfig.APPLICATION_ID + ".action.TOGGLE_WORKSPACE_TILE";
    static final String ACTION_TILE_QUERY = BuildConfig.APPLICATION_ID + ".action.QUERY_WORKSPACE_TILE";
    static final String ACTION_TILE_CHANGED = BuildConfig.APPLICATION_ID + ".action.WORKSPACE_TILE_CHANGED";
    static final String TILE_PERMISSION = BuildConfig.APPLICATION_ID + ".permission.CONTROL_WORKSPACE_TILE";
    static final String SYSTEMUI_PERMISSION = "android.permission.STATUS_BAR_SERVICE";
    static final String EXTRA_TILE_USER = "user";

    private OneStepWorkspaceProtocol() { }

    public static boolean matches(Uri uri) {
        return uri != null && "flymestatusbarsizer".equals(uri.getScheme())
                && "workspace".equals(uri.getHost()) && "/open".equals(uri.getPath());
    }
}
