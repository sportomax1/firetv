package com.k2.firetvoverlay;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))return;
        OverlayConfig config=new OverlayConfig(context);
        if(config.enabled()&&config.boot()&&Settings.canDrawOverlays(context))try{
            OverlayService.send(context,OverlayService.RELOAD,null);
        }catch(RuntimeException e){Log.w("K2Overlay","Auto-start blocked; open K2 Overlay to resume",e);}
    }
}
