package com.k2.firetvoverlay;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;

/** ADB test/control entry point; protected by DUMP permission in the manifest. */
public final class OverlayReceiver extends BroadcastReceiver {
    public static final String PREFIX="com.k2.firetvoverlay.";
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if((PREFIX+"STOP").equals(action)){OverlayService.send(c,OverlayService.STOP,null);return;}
        if(!Settings.canDrawOverlays(c)){Log.w("K2Overlay","Overlay permission missing");return;}
        if((PREFIX+"SHOW").equals(action))OverlayService.send(c,OverlayService.PREVIEW,intent.getStringExtra("id"));
        else if((PREFIX+"SHOW_SCORES").equals(action))OverlayService.send(c,OverlayService.PREVIEW_SCORES,null);
        else if((PREFIX+"START").equals(action))OverlayService.send(c,OverlayService.START,null);
        else if((PREFIX+"HIDE").equals(action)&&OverlayService.running)OverlayService.send(c,OverlayService.HIDE,null);
    }
}
