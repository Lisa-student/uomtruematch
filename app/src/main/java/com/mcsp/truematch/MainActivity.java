package com.mcsp.truematch;

import android.Manifest;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.mcsp.truematch.ui.auth.LoginActivity;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1;
    private static final int USAGE_STATS_REQUEST_CODE = 2;
    private boolean permissionsChecked = false;
    private Handler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeApp();
        handlePermissionsAndServices();
    }

    private void initializeApp() {
        handler = new Handler();
        initializeFirebase();
        Log.d("MainActivity", "App initialized");
    }

    private void initializeFirebase() {
        FirebaseApp.initializeApp(this);
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build();
        firestore.setFirestoreSettings(settings);
    }

    private void handlePermissionsAndServices() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkPermissionsAndStartServices();
        } else {
            // For older Android versions, start services directly
//            startBackgroundServices();
            proceedToLogin();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void checkPermissionsAndStartServices() {
        if (hasAllRequiredPermissions()) {
//            startBackgroundServices();
            proceedToLogin();
        } else {
            requestMissingPermissions();
        }
    }

    private boolean hasAllRequiredPermissions() {
        return hasLocationPermissions() && hasUsageStatsPermission();
    }

    private boolean hasLocationPermissions() {
        boolean hasFineLocation = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean hasBackgroundLocation = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;

        Log.d("MainActivity", "Location Permissions - Fine: " + hasFineLocation + ", Background: " + hasBackgroundLocation);
        return hasFineLocation && hasBackgroundLocation;
    }

    private boolean hasUsageStatsPermission() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        boolean granted = (mode == AppOpsManager.MODE_ALLOWED);
        Log.d("MainActivity", "Usage Stats Permission: " + granted);
        return granted;
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void requestMissingPermissions() {
        if (shouldShowPermissionRationale()) {
            showPermissionRationaleDialog();
        } else {
            requestPermissionsDirectly();
        }
    }

    private boolean shouldShowPermissionRationale() {
        return ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION) ||
                ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION);
    }

    private void showPermissionRationaleDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Permissions Required")
                .setMessage("This app needs location and usage access permissions to function properly:\n\n• Location access for tracking\n• Usage access for monitoring app usage")
                .setPositiveButton("Continue", (dialog, which) -> requestPermissionsDirectly())
                .setNegativeButton("Exit", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private void requestPermissionsDirectly() {
        // Request location permissions
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_BACKGROUND_LOCATION
                }, PERMISSION_REQUEST_CODE);

        // Request usage stats permission (opens settings)
        if (!hasUsageStatsPermission()) {
            Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            startActivityForResult(intent, USAGE_STATS_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            handleLocationPermissionResult(grantResults);
        }
    }

    private void handleLocationPermissionResult(@NonNull int[] grantResults) {
        boolean allGranted = true;
        for (int result : grantResults) {
            if (result != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }

        Log.d("MainActivity", "Location permissions granted: " + allGranted);

        if (allGranted && hasUsageStatsPermission()) {
//            startBackgroundServices();
            proceedToLogin();
        } else {
            showPermissionDeniedDialog();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == USAGE_STATS_REQUEST_CODE) {
            handleUsageStatsPermissionResult();
        }
    }

    private void handleUsageStatsPermissionResult() {
        if (hasAllRequiredPermissions()) {
//            CustomServiceManager.startAllTrackingServices(this);
            proceedToLogin();
        } else {
            showPermissionDeniedDialog();
        }
    }

    private void showPermissionDeniedDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Permissions Required")
                .setMessage("Essential permissions are missing. The app cannot function without:\n\n• Location permissions\n• Usage access permission")
                .setPositiveButton("Open Settings", (dialog, which) -> openAppSettings())
                .setNegativeButton("Exit", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void proceedToLogin() {
        if (permissionsChecked) return;
        permissionsChecked = true;

        Log.d("MainActivity", "Proceeding to LoginActivity");
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up handler to prevent memory leaks
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
    }
}