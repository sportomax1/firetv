package com.k2.firetvoverlay;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

/**
 * Launch target for the K2 Scores tile or a system app-name launch (including
 * Alexa if the device resolves the installed app). It never opens the mic.
 */
public final class ScoresLaunchActivity extends Activity {
    private static final String TAG = "K2Overlay";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Log.i(TAG, "Scores launcher invoked");
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Grant display-over-apps permission in K2 Overlay Settings",
                    Toast.LENGTH_LONG).show();
                startActivity(new Intent(this, SettingsActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
            OverlayService.send(this, OverlayService.PREVIEW_SCORES, null);
            Log.i(TAG, "Scores overlay requested from launcher");
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not launch scores overlay", e);
            Toast.makeText(this, "Could not show K2 Scores. Check overlay settings.",
                Toast.LENGTH_LONG).show();
        } finally {
            // NoDisplay activities targeting API 23+ must finish before onResume.
            finish();
            overridePendingTransition(0, 0);
        }
    }
}
