package com.example.flymestatusbarsizer.feature.onehanded;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Process;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public final class WorkspaceTileService extends TileService {
    private boolean listening;
    private final BroadcastReceiver stateChanges = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            queryState();
        }
    };
    private final BroadcastReceiver stateResult = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            Tile tile = getQsTile();
            if (listening && tile != null) {
                tile.setState(getResultCode());
                tile.updateTile();
            }
        }
    };

    @Override public void onStartListening() {
        if (Build.VERSION.SDK_INT < 33 || listening) return;
        listening = true;
        registerReceiver(stateChanges, new IntentFilter(OneStepWorkspaceProtocol.ACTION_TILE_CHANGED),
                OneStepWorkspaceProtocol.SYSTEMUI_PERMISSION, null, Context.RECEIVER_EXPORTED);
        queryState();
    }

    @Override public void onStopListening() {
        if (!listening) return;
        listening = false;
        unregisterReceiver(stateChanges);
    }

    @Override public void onDestroy() {
        onStopListening();
        super.onDestroy();
    }

    @Override public void onClick() {
        if (isLocked()) unlockAndRun(this::toggleWorkspace);
        else toggleWorkspace();
    }

    private void toggleWorkspace() {
        sendBroadcast(request(OneStepWorkspaceProtocol.ACTION_TILE_TOGGLE),
                OneStepWorkspaceProtocol.SYSTEMUI_PERMISSION);
    }

    private void queryState() {
        sendOrderedBroadcast(request(OneStepWorkspaceProtocol.ACTION_TILE_QUERY),
                OneStepWorkspaceProtocol.SYSTEMUI_PERMISSION, stateResult, null,
                Tile.STATE_UNAVAILABLE, null, null);
    }

    private Intent request(String action) {
        return new Intent(action).setPackage("com.android.systemui")
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY)
                .putExtra(OneStepWorkspaceProtocol.EXTRA_TILE_USER, Process.myUserHandle());
    }
}
