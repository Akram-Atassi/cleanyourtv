package com.gathin.tvlist;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.WindowManager;

/**
 * "Show it now": starts the TV's screensaver, which setup.sh makes the TV list (TvListDream), and closes at once.
 * It is what a remote button mapped to "launch TV list" (Google TV's star shortcut, Button Mapper, the launcher's
 * app_keys) opens, and the module card on cleanyourtv's Home, so the button and waiting idle show the same screen.
 * Android 14 on Google TV dropped SystemUI's Somnambulator, and apps cannot start a dream any other way, so there it
 * shows the same Scene itself, with the screensaver's keys: arrows flip pages, any other key closes it.
 */
public class TvListActivity extends Activity {

    private static final ComponentName SOMNAMBULATOR =
            new ComponentName("com.android.systemui", "com.android.systemui.Somnambulator");

    private Scene scene;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        show();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (scene == null) show();
    }

    private void show() {
        Intent dream = new Intent(Intent.ACTION_MAIN).setComponent(SOMNAMBULATOR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (dream.resolveActivity(getPackageManager()) != null) {
            try {
                startActivity(dream);
                finish();
                overridePendingTransition(0, 0);
                return;
            } catch (RuntimeException e) {
                Log.w("TvList", "screensaver: " + e);
            }
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        scene = new Scene(this);
        setContentView(scene.root);
        scene.start();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (scene == null) return super.dispatchKeyEvent(event);
        int key = event.getKeyCode();
        boolean forward = key == KeyEvent.KEYCODE_DPAD_RIGHT || key == KeyEvent.KEYCODE_DPAD_DOWN;
        boolean back = key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_UP;
        if (forward || back) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) scene.page(forward ? 1 : -1);
            return true;
        }
        // Home and the like are the system's; everything else closes the list, as it ends the screensaver.
        if (key == KeyEvent.KEYCODE_HOME || key == KeyEvent.KEYCODE_POWER) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_UP) finish();
        return true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Left by Home or another app: close, so the next press starts it fresh.
        if (scene != null) finish();
    }

    @Override
    protected void onDestroy() {
        if (scene != null) scene.stop();
        super.onDestroy();
    }
}
