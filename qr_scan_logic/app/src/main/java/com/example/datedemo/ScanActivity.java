package com.example.datedemo;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.example.datedemo.databinding.ActivityScanBinding;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScanActivity extends AppCompatActivity {
    private ActivityScanBinding b;
    private ExecutorService cameraExecutor;
    private volatile boolean handled = false;

    private final ActivityResultLauncher<String> reqCam =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityScanBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        cameraExecutor = Executors.newSingleThreadExecutor();

        if (PermissionUtils.hasCamera(this)) startCamera();
        else PermissionUtils.requestCamera(reqCam);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) cameraExecutor.shutdown();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                androidx.camera.core.Preview preview = new androidx.camera.core.Preview.Builder().build();
                preview.setSurfaceProvider(b.previewView.getSurfaceProvider());

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                analysis.setAnalyzer(cameraExecutor, this::analyze);

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        this,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                );
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Camera start failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void analyze(ImageProxy imageProxy) {
        if (imageProxy.getImage() == null) { imageProxy.close(); return; }
        final ImageProxy proxy = imageProxy;

        InputImage inputImage = InputImage.fromMediaImage(
                proxy.getImage(),
                proxy.getImageInfo().getRotationDegrees()
        );

        BarcodeScanning.getClient()
                .process(inputImage)
                .addOnSuccessListener(barcodes -> {
                    if (handled) { proxy.close(); return; }
                    String text = getQrText(barcodes);
                    if (text != null) {
                        handled = true;
                        runOnUiThread(() -> handleScannedPayload(text));
                    }
                })
                .addOnFailureListener(e -> { /* keep scanning */ })
                .addOnCompleteListener(t -> proxy.close());
    }

    private String getQrText(List<Barcode> barcodes) {
        for (Barcode bc : barcodes) {
            if (bc.getFormat() == Barcode.FORMAT_QR_CODE && bc.getRawValue() != null) {
                return bc.getRawValue();
            }
        }
        return null;
    }

    // Auto-confirm both users and lock the app again
    private void handleScannedPayload(String payload) {
        String inviteId = null;

        try {
            org.json.JSONObject obj = new org.json.JSONObject(payload);
            if ("dateInvite".equals(obj.optString("type"))) {
                inviteId = obj.optString("id", null);
            }
        } catch (Exception ignored) {}

        final String inviteIdFinal = inviteId;
        if (inviteIdFinal == null) {
            new AlertDialog.Builder(this)
                    .setTitle("Invalid QR")
                    .setMessage("No invite ID found.")
                    .setPositiveButton("OK", (d,w) -> finish())
                    .show();
            return;
        }

        final com.google.firebase.firestore.FirebaseFirestore db =
                com.google.firebase.firestore.FirebaseFirestore.getInstance();
        java.util.Map<String, Object> upd = new java.util.HashMap<>();
        upd.put("confirmations.User A", "CONFIRMED");
        upd.put("confirmations.User B", "CONFIRMED");
        db.collection("dates").document(inviteIdFinal)
                .set(new java.util.HashMap<String, Object>() {{
                         put("confirmations.User A", "CONFIRMED");
                         put("confirmations.User B", "CONFIRMED");
                         put("status", "CONFIRMED");                                  // <— ADDED
                         put("confirmedAt", com.google.firebase.firestore.FieldValue.serverTimestamp()); // optional
                     }},
                        com.google.firebase.firestore.SetOptions.merge()
                )
                .addOnSuccessListener(v -> {
                    // Lock THIS phone right away
                    getSharedPreferences(DateScheduler.SP, MODE_PRIVATE)
                            .edit()
                            .putBoolean(DateScheduler.KEY_UNLOCKED, false)
                            .putLong(DateScheduler.KEY_SCHEDULED_AT, 0L)
                            .apply();
                    goResult("CONFIRMED");
                })
                .addOnFailureListener(e -> {
                    handled = false; // allow retry
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Error")
                            .setMessage("Failed to confirm: " + e.getMessage())
                            .setPositiveButton("OK", null)
                            .show();
                });



    }

    private void goResult(String text) {
        Intent i = new Intent(this, ResultActivity.class);
        i.putExtra("result_text", text);
        startActivity(i);
        finish();
    }
}
