package com.homeredirect;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Démarre la surveillance au démarrage du Fire TV. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        c.startService(new Intent(c, WatchService.class));
    }
}
