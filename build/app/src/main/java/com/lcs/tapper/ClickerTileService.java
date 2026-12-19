package com.lcs.tapper;

import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Android Quick-Settings tile (API 24+) to Start / Stop Whale Clicker directly from the shade
 * without leaving the active app or game.
 */
public class ClickerTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        syncTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        boolean running = RunState.isAnyRunning();
        if (running) {
            RunState.requestStopAll();
        } else {
            Intent cmd = new Intent("com.lcs.tapper.CMD");
            cmd.setPackage(getPackageName());
            cmd.putExtra("cmd", "start");
            sendBroadcast(cmd, "com.lcs.tapper.permission.CMD");
        }
        syncTile();
    }

    private void syncTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean running = RunState.isAnyRunning();
        tile.setState(running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(running ? "Stop Clicker" : "Whale Clicker");
        if (Build.VERSION.SDK_INT >= 29) {
            tile.setSubtitle(running ? "Running" : "Idle");
        }
        tile.updateTile();
    }
}
