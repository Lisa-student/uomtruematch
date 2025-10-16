package com.mcsp.truematch.service;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class CustomServiceManager {

    public static void startAllTrackingServices(Context context) {
        Log.d("ServiceManager", "🚀 Starting all tracking services...");

        startService(context, LocationTrackerService.class);
        startService(context, SocialsTrackerService.class);
        startService(context, SleepTrackerService.class);
        startService(context, PedometerTrackerService.class);
        startService(context, AppUsageTrackerService.class);


        // Add any other services you have

        Log.d("ServiceManager", "✅ All services started");
    }

    public static void stopAllTrackingServices(Context context) {
        Log.d("ServiceManager", "🛑 Stopping all tracking services...");

        stopService(context, LocationTrackerService.class);
        stopService(context, SocialsTrackerService.class);
        stopService(context, SleepTrackerService.class);
        stopService(context, PedometerTrackerService.class);
        stopService(context, AppUsageTrackerService.class);
        // Add any other services you have

        Log.d("ServiceManager", "✅ All services stopped");
    }

    private static void startService(Context context, Class<?> serviceClass) {
        try {
            Log.d("ServiceManager", "🔧 Starting service: " + serviceClass.getSimpleName());
            Intent intent = new Intent(context, serviceClass);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
            Log.d("ServiceManager", "✅ Service started: " + serviceClass.getSimpleName());
        } catch (Exception e) {
            Log.e("ServiceManager", "❌ Failed to start service: " + serviceClass.getSimpleName(), e);
        }
    }

    private static void stopService(Context context, Class<?> serviceClass) {
        try {
            Log.d("ServiceManager", "🔧 Stopping service: " + serviceClass.getSimpleName());
            Intent intent = new Intent(context, serviceClass);
            context.stopService(intent);
            Log.d("ServiceManager", "✅ Service stopped: " + serviceClass.getSimpleName());
        } catch (Exception e) {
            Log.e("ServiceManager", "❌ Failed to stop service: " + serviceClass.getSimpleName(), e);
        }
    }
}