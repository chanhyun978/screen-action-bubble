package com.assistanttranslatebubble.app;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings tile that turns the bubble on and off without opening the app. */
public class BubbleTileService extends TileService {

    /** Asks the system to rebind the tile so it reflects the current bubble state. */
    static void requestUpdate(Context context) {
        try {
            requestListeningState(
                    context.getApplicationContext(),
                    new ComponentName(context, BubbleTileService.class)
            );
        } catch (RuntimeException ignored) {
            // The tile may not have been added to the panel; nothing to refresh.
        }
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (BubbleService.isRunning()) {
            stopService(new Intent(this, BubbleService.class));
            updateTile();
            return;
        }
        if (!PermissionUtils.canDrawOverlays(this)) {
            openApp();
            return;
        }
        try {
            BubbleService.start(this);
        } catch (RuntimeException error) {
            openApp();
        }
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }
        boolean running = BubbleService.isRunning();
        tile.setState(running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(getString(R.string.app_name));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.setSubtitle(running
                    ? PermissionUtils.bubbleActionLabel(PermissionUtils.bubbleAction(this)) + " 모드"
                    : "꺼짐");
        }
        tile.updateTile();
    }

    // The Intent overload is only reached below Android 14, where it is the only one available.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @SuppressWarnings("deprecation")
    private void openApp() {
        Intent intent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            ));
        } else {
            startActivityAndCollapse(intent);
        }
    }
}
