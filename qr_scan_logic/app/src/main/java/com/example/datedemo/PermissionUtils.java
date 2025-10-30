package com.example.datedemo;

import android.content.pm.PackageManager;
import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;

public class PermissionUtils {
    public static boolean hasCamera(android.app.Activity a) {
        return ContextCompat.checkSelfPermission(a, android.Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }
    public static void requestCamera(ActivityResultLauncher<String> launcher) {
        launcher.launch(android.Manifest.permission.CAMERA);
    }
}
