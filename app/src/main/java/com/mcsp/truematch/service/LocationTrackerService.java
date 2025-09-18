package com.mcsp.truematch.service;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.LocationRepository;
import com.mcsp.truematch.data.repository.SessionManager;

public class LocationTrackerService extends Service {

    private Handler handler = new Handler();
    private Runnable locationTask;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationRepository locationRepository;

    private static final String CHANNEL_ID = "location_channel";

    @Override
    public void onCreate() {
        super.onCreate();

        android.util.Log.d("LocationTrackerService", "🚀 Service started");


        // Create notification channel for foreground service
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Location Tracking",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("TrueMatch")
                .setContentText("Tracking your location…")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .build();

        startForeground(1, notification);

        // Init
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationRepository = new LocationRepository(new FirestoreDataSource());

        // Task every 30 seconds
        locationTask = new Runnable() {
            @Override
            public void run() {
                if (ActivityCompat.checkSelfPermission(LocationTrackerService.this,
                        Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }

                fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                    if (location != null) {
                        saveLocation(location);

                        // ✅ Debug print so you see it in Logcat
                        System.out.println("\uD83D\uDCCD Location logged: Lat="
                                + location.getLatitude()
                                + " Lng=" + location.getLongitude()
                                + " @ " + new java.util.Date());
                    }
                });

                handler.postDelayed(this, 30_000); // 30s
            }
        };
        handler.post(locationTask);
    }

    private void saveLocation(Location location) {
        if (SessionManager.isUserLoggedIn()) {
            String userId = SessionManager.getLoggedInUser().getUid();
            locationRepository.saveLocation(userId,
                    location.getLatitude(),
                    location.getLongitude());

        } else {
            System.out.print("User not logged in! Skipping location write to firebase!");
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(locationTask);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
