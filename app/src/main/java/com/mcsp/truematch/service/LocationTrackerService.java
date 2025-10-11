package com.mcsp.truematch.service;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.LocationRepository;
import com.mcsp.truematch.data.repository.SessionManager;

public class LocationTrackerService extends BaseTrackerService {

    private FusedLocationProviderClient fusedLocationClient;
    private LocationRepository locationRepository;
    private int updateCount = 0;

    @Override
    protected String getServiceName() {
        return "Location Tracker";
    }

    @Override
    protected int getNotificationId() {
        return 1001; // Unique ID for location service
    }

    @Override
    protected long getIntervalMillis() {
        return 30000; // 30 seconds
    }

    @Override
    protected String getNotificationContent() {
        return "Tracking your location periodically";
    }

    @Override
    public void onCreate() {
        // Initialize service-specific dependencies
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationRepository = new LocationRepository(new FirestoreDataSource());
        super.onCreate();
    }

    @Override
    protected void performTask() {
        updateCount++;

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    saveLocation(location);
                    Log.d("LocationService", "📍 Location logged: " +
                            location.getLatitude() + ", " + location.getLongitude());
                    updateNotification("Location updated #" + updateCount);
                } else {
                    Log.d("LocationService", "📍 No location available");
                }
            }).addOnFailureListener(e -> {
                Log.e("LocationService", "❌ Location error: " + e.getMessage());
            });
        } else {
            Log.d("LocationService", "📍 No location permission");
        }
    }

    private void saveLocation(Location location) {
        if (SessionManager.isUserLoggedIn()) {
            String userId = SessionManager.getLoggedInUser().getUid();
            locationRepository.saveLocation(userId,
                    location.getLatitude(),
                    location.getLongitude());
        } else {
            Log.d("LocationService", "⚠️ User not logged in - skipping location save");
        }
    }
}