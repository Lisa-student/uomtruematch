package com.mcsp.truematch;

import android.Manifest;
import android.app.AlertDialog;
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
import androidx.core.view.WindowCompat;

import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.mcsp.truematch.service.CustomServiceManager;
import com.mcsp.truematch.ui.auth.LoginActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    // ── Existing request codes ───────────────────────────────────────────────────
    private static final int PERMISSION_REQUEST_CODE = 1;      // (legacy batch req)
    private static final int USAGE_STATS_REQUEST_CODE = 2;     // opens usage settings
    private static final int ACTIVITY_RECOGNITION_REQ = 3;
    private static final int POST_NOTIF_REQ = 4;

    // ── New granular request codes ───────────────────────────────────────────────
    private static final int REQ_FOREGROUND_LOCATION = 100;    // FINE/COARSE
    private static final int REQ_BACKGROUND_LOCATION_Q = 101;  // Android 10 only
    private static final int CAMERA_REQ = 102;
    private static final int PHOTOS_REQ = 103;

    private boolean permissionsChecked = false;
    private Handler handler;

    // track returns from settings & avoid dialog spam
    private boolean pendingSettingsReturn = false;
    private boolean hasShownBlockingDialog = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        initializeApp();
        handlePermissionsAndServices();
    }

    private void initializeApp() {
        handler = new Handler();
        initializeFirebase();
        log("App initialized");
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
            // Pre-Android 10: background location not required
            proceedToLogin();
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void checkPermissionsAndStartServices() {
        logPermissionStates("checkPermissionsAndStartServices");
        if (hasAllRequiredPermissions()) {
            proceedToLogin();
        } else {
            requestMissingPermissions();
        }
    }

    private boolean hasAllRequiredPermissions() {
        boolean all = hasLocationPermissions()
                && hasUsageStatsPermission()
                && hasActivityRecognitionPermission()
                && hasPostNotificationsPermission()
                && hasCameraPermission()
                && hasPhotosPermission();
        log("hasAllRequiredPermissions=" + all);
        return all;
    }

    private boolean hasActivityRecognitionPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true;
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasPostNotificationsPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true;
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasCameraPermission() {
        // Camera is a runtime permission since M
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasPhotosPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+: request images (add VIDEO too if your app needs videos)
            return ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            // Pre-13: legacy external storage read
            return ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }

    // ★ Require BG location on Q+; allow FINE/COARSE only on pre-Q
    private boolean hasLocationPermissions() {
        boolean fine = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return fine || coarse;
        }

        boolean bg = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
        return (fine || coarse) && bg;
    }

    // ★ Robust usage-stats check (some OEMs return MODE_DEFAULT)
    private boolean hasUsageStatsPermission() {
        try {
            AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
            int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            if (mode == AppOpsManager.MODE_ALLOWED) return true;

            long now = System.currentTimeMillis();
            android.app.usage.UsageStatsManager usm =
                    (android.app.usage.UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            List<android.app.usage.UsageStats> stats =
                    usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, now - 60_000, now);
            return (stats != null && !stats.isEmpty());
        } catch (Throwable t) {
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────────
    // Permission request flow (granular & compliant with R+ background location)
    // ─────────────────────────────────────────────────────────────────────────────

    @RequiresApi(api = Build.VERSION_CODES.Q)
    private void requestMissingPermissions() {
        // 1) Foreground location first (FINE/COARSE)
        boolean fine = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            if (shouldShowPermissionRationale()) {
                showPermissionRationaleDialog();
            } else {
                ActivityCompat.requestPermissions(this,
                        new String[]{ Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION },
                        REQ_FOREGROUND_LOCATION);
            }
            return;
        }

        // 2) Background location
        boolean bg = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!bg) {
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                // Android 10: request via runtime dialog (must be a separate call)
                ActivityCompat.requestPermissions(this,
                        new String[]{ Manifest.permission.ACCESS_BACKGROUND_LOCATION },
                        REQ_BACKGROUND_LOCATION_Q);
                return;
            } else {
                // Android 11+: must go to app settings for "Allow all the time"
                openAppSettings(); // sets pendingSettingsReturn = true
                // We'll re-check in onStart()
                return;
            }
        }

        // 3) Usage stats (Settings screen)
        if (!hasUsageStatsPermission()) {
            openUsageAccessSettings(); // sets pendingSettingsReturn = true
            return;
        }

        // 4) Activity recognition
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasActivityRecognitionPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{ Manifest.permission.ACTIVITY_RECOGNITION },
                    ACTIVITY_RECOGNITION_REQ);
            return;
        }

        // 5) Notifications 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationsPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{ Manifest.permission.POST_NOTIFICATIONS },
                    POST_NOTIF_REQ);
            return;
        }

        // 6) Camera
        if (!hasCameraPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{ Manifest.permission.CAMERA },
                    CAMERA_REQ);
            return;
        }

        // 7) Photos (images)
        if (!hasPhotosPermission()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(this,
                        new String[]{ Manifest.permission.READ_MEDIA_IMAGES },
                        PHOTOS_REQ);
            } else {
                ActivityCompat.requestPermissions(this,
                        new String[]{ Manifest.permission.READ_EXTERNAL_STORAGE },
                        PHOTOS_REQ);
            }
            return;
        }

        // 8) All good
        proceedIfReady();
    }

    private boolean shouldShowPermissionRationale() {
        return ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)
                || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION));
    }

    private void showPermissionRationaleDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Permissions Required")
                .setMessage("This app needs location and usage access permissions to function properly:\n\n• Location access for tracking\n• Usage access for monitoring app usage")
                .setPositiveButton("Continue", (dialog, which) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ActivityCompat.requestPermissions(this,
                                new String[]{ Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION },
                                REQ_FOREGROUND_LOCATION);
                    } else {
                        ActivityCompat.requestPermissions(this,
                                new String[]{ Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION },
                                REQ_FOREGROUND_LOCATION);
                    }
                })
                .setNegativeButton("Exit", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }

    // ── Lifecycle callbacks ──────────────────────────────────────────────────────

    @Override
    protected void onStart() {
        super.onStart();
        // If we just returned from a Settings screen, re-evaluate here (some OEMs won't call onResume)
        if (pendingSettingsReturn) {
            pendingSettingsReturn = false;
            logPermissionStates("onStart-fromSettings");
            proceedIfReady();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        logPermissionStates("onResume");
        // Normal resume path (do not auto-launch Settings here)
        proceedIfReady();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        logPermissionStates("onRequestPermissionsResult:" + requestCode);

        if (requestCode == REQ_FOREGROUND_LOCATION
                || requestCode == REQ_BACKGROUND_LOCATION_Q
                || requestCode == ACTIVITY_RECOGNITION_REQ
                || requestCode == POST_NOTIF_REQ
                || requestCode == CAMERA_REQ
                || requestCode == PHOTOS_REQ
                || requestCode == PERMISSION_REQUEST_CODE) {

            if (hasAllRequiredPermissions()) {
                proceedIfReady();
            } else {
                // Continue requesting what's missing (but don't loop from lifecycle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    requestMissingPermissions();
                } else {
                    showPermissionDeniedDialog();
                }
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        logPermissionStates("onActivityResult:" + requestCode);
        // Some devices won’t call onResume reliably; onStart handles the re-check via the flag.
    }

    // ── Final gate (handles “only usage missing” with targeted flow) ────────────
    private void proceedIfReady() {
        logPermissionStates("proceedIfReady");

        if (hasAllRequiredPermissions()) {
            hasShownBlockingDialog = false;   // reset guard
            proceedToLogin();
            return;
        }

        // If only Usage Access is missing, show a targeted dialog that opens the right screen
        boolean hasLoc = hasLocationPermissions();
        boolean hasAR  = hasActivityRecognitionPermission();
        boolean hasNotif = hasPostNotificationsPermission();
        boolean hasUsage = hasUsageStatsPermission();
        boolean hasCam = hasCameraPermission();
        boolean hasPhotos = hasPhotosPermission();

        if (hasLoc && hasAR && hasNotif && hasCam && hasPhotos && !hasUsage) {
            if (!hasShownBlockingDialog) {
                hasShownBlockingDialog = true;
                showUsageAccessDialog();
            }
            return;
        }

        // Otherwise show the general blocking dialog once
        if (!hasShownBlockingDialog) {
            hasShownBlockingDialog = true;
            showPermissionDeniedDialog();
        }
    }

    // ── Dialogs & Settings launchers ─────────────────────────────────────────────

    private void showPermissionDeniedDialog() {
        boolean needsBg = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED;
        boolean needsUsage = !hasUsageStatsPermission();
        boolean needsAR = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasActivityRecognitionPermission();
        boolean needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationsPermission();
        boolean needsCam = !hasCameraPermission();
        boolean needsPhotos;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            needsPhotos = ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED;
        } else {
            needsPhotos = ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED;
        }

        StringBuilder msg = new StringBuilder("Essential permissions are missing. The app cannot function without:\n\n");
        if (needsNotif) msg.append("• Notifications\n");
        if (needsBg) msg.append("• Background location\n");
        if (needsUsage) msg.append("• Usage access\n");
        if (needsCam) msg.append("• Camera\n");
        if (needsPhotos) msg.append("• Photos & media\n");
        if (needsAR) msg.append("• Physical activity\n");

        new AlertDialog.Builder(this)
                .setTitle("Permissions Required")
                .setMessage(msg.toString())
                .setPositiveButton(needsUsage ? "Open Usage Settings" : "Open App Settings", (dialog, which) -> {
                    hasShownBlockingDialog = false;
                    if (needsUsage) {
                        openUsageAccessSettings();
                    } else {
                        openAppSettings();
                    }
                })
                .setNegativeButton("Exit", (dialog, which) -> {
                    hasShownBlockingDialog = false;
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void showUsageAccessDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Allow Usage Access")
                .setMessage("To continue, enable Usage Access for TrueMatch:\n\n" +
                        "1) Tap \"Open Usage Settings\"\n" +
                        "2) Find and tap \"TrueMatch\"\n" +
                        "3) Turn on \"Allow usage access\"\n\n" +
                        "Note: Some devices label it \"Allow access to usage data\".")
                .setPositiveButton("Open Usage Settings", (dialog, which) -> {
                    hasShownBlockingDialog = false;   // allow dialog again after return
                    openUsageAccessSettings();        // correct destination for usage
                })
                .setNegativeButton("Exit", (dialog, which) -> {
                    hasShownBlockingDialog = false;
                    finish();
                })
                .setCancelable(false)
                .show();
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + getPackageName()));
        pendingSettingsReturn = true;
        startActivity(intent);
    }

    private void openUsageAccessSettings() {
        Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
        // No per-app deep link exists; user must pick your app in the list.
        pendingSettingsReturn = true;
        startActivityForResult(intent, USAGE_STATS_REQUEST_CODE);
    }

    private void proceedToLogin() {
        if (permissionsChecked) return;
        permissionsChecked = true;

        log("Proceeding to LoginActivity");
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
        CustomServiceManager.stopAllTrackingServices(this);
    }

    // ── Debug helper: see exactly what's missing ────────────────────────────────
    private void logPermissionStates(String where) {
        boolean fine = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean bg = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean usage = hasUsageStatsPermission();
        boolean ar = hasActivityRecognitionPermission();
        boolean postNotif = hasPostNotificationsPermission();
        boolean cam = hasCameraPermission();
        boolean photos = hasPhotosPermission();

        log("[" + where + "]"
                + " fine=" + fine
                + " coarse=" + coarse
                + " bg=" + bg
                + " usage=" + usage
                + " activityRecog=" + ar
                + " postNotif=" + postNotif
                + " camera=" + cam
                + " photos=" + photos
                + " sdk=" + Build.VERSION.SDK_INT);
    }

    private void log(String message) {
        Log.d(getLocalClassName(), message);
    }

}
