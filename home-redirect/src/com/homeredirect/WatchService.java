package com.homeredirect;

import android.app.Notification;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

/**
 * Toutes les 300 ms, lit les derniers changements d'appli au premier plan.
 * Si c'est l'écran d'accueil Amazon (HomeActivity*), ouvre FLauncher.
 * Le reste du launcher Amazon (menu rapide, paramètres...) n'est pas touché.
 */
public class WatchService extends Service implements Runnable {
    private static final String TAG = "HomeRedirect";
    private static final String AMAZON_HOME = "com.amazon.tv.launcher";
    private static final String HOME_CLASS = "HomeActivity";
    private static final String TARGET = "me.efesser.flauncher";
    private static final long PERIOD = 300;
    private static final long WINDOW = 10000; // les événements arrivent avec un peu de retard

    private final Handler h = new Handler();
    private UsageStatsManager usm;
    private long lastSeenTs;
    private long lastLaunch;

    @Override
    public void onCreate() {
        super.onCreate();
        usm = (UsageStatsManager) getSystemService("usagestats");
        lastSeenTs = System.currentTimeMillis(); // ignore ce qui s'est passé avant le démarrage
        // Service au premier plan : Fire OS ne le tue pas quand la RAM manque.
        Notification n = new Notification.Builder(this)
                .setContentTitle("Home vers FLauncher")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setPriority(Notification.PRIORITY_MIN)
                .build();
        startForeground(1, n);
        Log.i(TAG, "démarré");
        h.post(this);
    }

    @Override
    public void run() {
        try { check(); } catch (Exception ex) { Log.w(TAG, "check", ex); }
        h.postDelayed(this, PERIOD);
    }

    private void check() {
        long now = System.currentTimeMillis();
        UsageEvents ev = usm.queryEvents(now - WINDOW, now + 1000);
        if (ev == null) return;
        String pkg = null, cls = null;
        long newest = lastSeenTs;
        UsageEvents.Event e = new UsageEvents.Event();
        while (ev.hasNextEvent()) {
            ev.getNextEvent(e);
            if (e.getTimeStamp() <= lastSeenTs) continue;
            if (e.getTimeStamp() > newest) newest = e.getTimeStamp();
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                pkg = e.getPackageName(); cls = e.getClassName();
            }
        }
        lastSeenTs = newest;
        if (!AMAZON_HOME.equals(pkg) || cls == null || !cls.contains(HOME_CLASS)) return;
        long t = SystemClock.elapsedRealtime();
        if (t - lastLaunch < 1500) return; // anti-rebond
        Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(TARGET);
        if (i == null) i = getPackageManager().getLaunchIntentForPackage(TARGET);
        if (i == null) return; // FLauncher absent : on laisse l'accueil Amazon
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        lastLaunch = t;
        Log.i(TAG, "accueil Amazon détecté -> FLauncher");
        startActivity(i);
    }

    @Override public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }
    @Override public void onDestroy() { h.removeCallbacks(this); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }
}
