package com.mcsp.truematch.service;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class CustomServiceManager {

    public static void startAllTrackingServices(Context context) {
        log("-> Starting all tracking services...");
        startService(context, LocationTrackerService.class);
        startService(context, SocialsTrackerService.class);
        startService(context, SleepTrackerService.class);
        startService(context, PedometerTrackerService.class);
        startService(context, AppUsageTrackerService.class);
        log(">> All services started");
    }

    public static void stopAllTrackingServices(Context context) {
        log("<- Stopping all tracking services...");
        stopService(context, LocationTrackerService.class);
        stopService(context, SocialsTrackerService.class);
        stopService(context, SleepTrackerService.class);
        stopService(context, PedometerTrackerService.class);
        stopService(context, AppUsageTrackerService.class);
        log("X All services stopped");
    }

    private static void startService(Context context, Class<?> serviceClass) {
        try {
            log("-> Starting service: " + serviceClass.getSimpleName());
            Intent intent = new Intent(context, serviceClass);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            log(">> Service started: " + serviceClass.getSimpleName());
        } catch (Exception e) {
            loge("X Failed to start service: " + serviceClass.getSimpleName(), e);
        }
    }

    private static void stopService(Context context, Class<?> serviceClass) {
        try {
            log("<- Stopping service: " + serviceClass.getSimpleName());
            Intent intent = new Intent(context, serviceClass);
            context.stopService(intent);
            log("<< Service stopped: " + serviceClass.getSimpleName());
        } catch (Exception e) {
            loge("X Failed to stop service: " + serviceClass.getSimpleName(), e);
        }
    }

    private static void log(String message) {
        Log.d(CustomServiceManager.class.getName(), message);
    }

    private static void loge(String message, Exception exception) {
        Log.e(CustomServiceManager.class.getName(), message, exception);
    }

}