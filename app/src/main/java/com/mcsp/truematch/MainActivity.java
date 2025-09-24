package com.mcsp.truematch;

import android.Manifest;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.mcsp.truematch.service.SocialMediaUsageService;
import com.mcsp.truematch.service.LocationTrackerService;
import com.mcsp.truematch.ui.auth.LoginActivity;

import java.util.concurrent.TimeUnit;


/**
 * 壳 Activity：只负责初始化（如 Firebase）并跳转到真正的首屏。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false) // 🔥 disables offline cache
                .build();
        firestore.setFirestoreSettings(settings);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkAndAskForPermissions();
        }

        startLocationTrackerService();

        //startAppUsageService();

        // Immediately open the Login screen
        startActivity(new Intent(this, LoginActivity.class));
        // Close MainActivity so back button won’t return here
        finish();
    }

    private void startLocationTrackerService() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(new Intent(this, LocationTrackerService.class));
            }
        }
    }

    private void startAppUsageService() {
        // runs every 1 min
        PeriodicWorkRequest usageWork = new PeriodicWorkRequest.Builder(SocialMediaUsageService.class, 1, TimeUnit.MINUTES).build();
        WorkManager.getInstance(this).enqueue(usageWork);
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void checkAndAskForPermissions() {
        // Location
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_BACKGROUND_LOCATION
                    }, 1);
        }
        // AppUsageService
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        if (mode != AppOpsManager.MODE_ALLOWED) {
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        }

    }

}