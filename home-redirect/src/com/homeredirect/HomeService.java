package com.homeredirect;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;

/** Dès que l'accueil Amazon passe au premier plan, relance FLauncher. */
public class HomeService extends AccessibilityService {
    private static final String AMAZON_HOME = "com.amazon.tv.launcher";
    private static final String TARGET = "me.efesser.flauncher";
    private long lastLaunch = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (e.getPackageName() == null || !AMAZON_HOME.contentEquals(e.getPackageName())) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastLaunch < 800) return; // anti-rebond
        Intent i = getPackageManager().getLeanbackLaunchIntentForPackage(TARGET);
        if (i == null) i = getPackageManager().getLaunchIntentForPackage(TARGET);
        if (i == null) return; // FLauncher absent : on laisse l'accueil Amazon
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        lastLaunch = now;
        startActivity(i);
    }

    @Override
    public void onInterrupt() { }
}
