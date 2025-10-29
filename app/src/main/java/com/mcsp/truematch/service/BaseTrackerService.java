package com.mcsp.truematch.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.mcsp.truematch.R;

public abstract class BaseTrackerService extends Service {

    protected static final String CHANNEL_ID = "tracker_service_channel";
    protected Handler handler = new Handler();
    protected Runnable periodicTask;

    // Configuration - override these in child classes
    protected abstract String getServiceName();

    protected abstract int getNotificationId();

    protected abstract long getIntervalMillis();

    protected abstract void performTask();

    protected abstract String getNotificationContent();

    @Override
    public void onCreate() {
        super.onCreate();
        log(">> " + getServiceName() + " started");

        SharedWakeLockManager.acquire(this);
        createNotificationChannel();
        startForeground(getNotificationId(), createNotification());
        startPeriodicTracking();
    }

    protected void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Background Tracking Services", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Multiple background tracking services");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    protected Notification createNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID).setContentTitle("TrueMatch - " + getServiceName()).setContentText(getNotificationContent()).setSmallIcon(R.drawable.ic_launcher_foreground).setPriority(NotificationCompat.PRIORITY_LOW).setOngoing(true);

        // For Android 14+, set the foreground service behavior
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE);
        }

        return builder.build();
    }

    protected void startPeriodicTracking() {
        periodicTask = new Runnable() {
            @Override
            public void run() {
                log("O " + getServiceName() + " performing task");
                performTask();
                handler.postDelayed(this, getIntervalMillis());
            }
        };
        handler.post(periodicTask);
    }

    protected void updateNotification(String text) {
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID).setContentTitle("TrueMatch - " + getServiceName()).setContentText(text).setSmallIcon(R.drawable.ic_launcher_foreground).setPriority(NotificationCompat.PRIORITY_LOW).setOngoing(true).build();

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(getNotificationId(), notification);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(periodicTask);
        SharedWakeLockManager.release();
        log("X " + getServiceName() + " destroyed");
        if (handler != null && periodicTask != null) {
            handler.removeCallbacks(periodicTask);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void log(String message) {
        Log.d(getClass().getName(), message);
    }
}