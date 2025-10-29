package com.mcsp.truematch.service;

import android.content.Context;
import android.os.PowerManager;
import android.util.Log;

public class SharedWakeLockManager {

    private static final String WAKELOCK_TAG = "TrueMatch::SharedWakeLock";
    private static PowerManager.WakeLock wakeLock;

    public static synchronized void acquire(Context context) {
        try {
            if (wakeLock == null) {
                PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG);
                wakeLock.setReferenceCounted(true); // counts acquire/release pairs
            }

            if (!wakeLock.isHeld()) {
                wakeLock.acquire();
                log(">> WakeLock acquired (shared)");
            }
        } catch (Exception e) {
            loge("X Failed to acquire shared WakeLock", e);
        }
    }

    public static synchronized void release() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
                log("🔋 WakeLock released (shared)");
            }
        } catch (Exception e) {
            loge("X Failed to release shared WakeLock", e);
        }
    }

    public static synchronized boolean isHeld() {
        return wakeLock != null && wakeLock.isHeld();
    }
    
    public static void log(String message) {
        Log.d(SharedWakeLockManager.class.getName(), message);
    }

    public static void loge(String message, Exception exception) {
        Log.e(SharedWakeLockManager.class.getName(), message, exception);
    }

}
