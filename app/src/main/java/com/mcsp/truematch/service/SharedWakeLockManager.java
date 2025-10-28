package com.mcsp.truematch.service;

import android.content.Context;
import android.os.PowerManager;
import android.util.Log;

public class SharedWakeLockManager {

    private static final String TAG = "SharedWakeLockManager";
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
                Log.d(TAG, "🔋 WakeLock acquired (shared)");
            }
        } catch (Exception e) {
            Log.e(TAG, "❌ Failed to acquire shared WakeLock", e);
        }
    }

    public static synchronized void release() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
                Log.d(TAG, "🔋 WakeLock released (shared)");
            }
        } catch (Exception e) {
            Log.e(TAG, "❌ Failed to release shared WakeLock", e);
        }
    }

    public static synchronized boolean isHeld() {
        return wakeLock != null && wakeLock.isHeld();
    }
}
