// com/mcsp/truematch/ui/dates/QRCheckInActivity.java
package com.mcsp.truematch.ui.dates;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

public class QRCheckInActivity extends AppCompatActivity {

    public static final String EXTRA_INVITE_ID = "inviteId";
    public static final String EXTRA_OTHER_NAME = "otherName";
    public static final String EXTRA_TIME = "timeIso";
    public static final String EXTRA_PLACE = "place";
    private static final int QR_SIZE = 900;
    private final FirestoreDataSource firestoreDataSource = new FirestoreDataSource();
    private ListenerRegistration statusListener;
    private String dateId;
    private ImageButton btnCamera;
    private View checkInOverlay;
    private PreviewView previewView;
    private View scanOverlay;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ProcessCameraProvider cameraProvider;
    private ImageAnalysis imageAnalysis;
    private boolean scanning = false;
    private boolean handledResult = false;
    private ImageView ivQr;
    private final ActivityResultLauncher<String> requestCameraPermission = registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
        if (granted) startScanner();
        else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
    });

    private static Bitmap createQrBitmap(String text, int width, int height) {
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new MultiFormatWriter().encode(text, BarcodeFormat.QR_CODE, width, height, hints);

            Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? 0xFF1F2742 : 0xFFFFFFFF);
                }
            }
            return bmp;
        } catch (WriterException e) {
            return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        }
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_checkin);

        dateId = getIntent().getStringExtra(EXTRA_INVITE_ID);
        String inviteIdForQr = dateId;                          // use the same id for your QR payload
        String payload = "checkin:" + (inviteIdForQr == null ? "unknown" : inviteIdForQr);

        String otherName = getIntent().getStringExtra(EXTRA_OTHER_NAME);
        String timeIso = getIntent().getStringExtra(EXTRA_TIME);
        String place = getIntent().getStringExtra(EXTRA_PLACE);
        if (btnCamera != null) btnCamera.setVisibility(View.VISIBLE);

        TextView tvTitle = findViewById(R.id.tvQrTitle);
        if (tvTitle != null) {
            String title = "QR code";
            if (otherName != null && !otherName.isEmpty()) title += " · " + otherName;
            tvTitle.setText(title);
        }
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        if (tvSubtitle != null) {
            String sub = "";
            if (place != null && !place.isEmpty()) sub += place;
            if (timeIso != null && !timeIso.isEmpty()) {
                if (!sub.isEmpty()) sub += " · ";
                sub += timeIso;
            }
            tvSubtitle.setText(sub);
        }

//        String payload = "checkin:" + (inviteId == null ? "unknown" : inviteId);
        ivQr = findViewById(R.id.ivQr);
        ivQr.setImageBitmap(createQrBitmap(payload, QR_SIZE, QR_SIZE));

        ImageButton btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) btnBack.setOnClickListener(v -> stopScanner());

        previewView = findViewById(R.id.previewView);
        scanOverlay = findViewById(R.id.scanOverlay);
        checkInOverlay = findViewById(R.id.checkInOverlay);

        btnCamera = findViewById(R.id.btnCamera);
        if (btnCamera != null) {
            btnCamera.setOnClickListener(v -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    startScanner();
                } else {
                    requestCameraPermission.launch(Manifest.permission.CAMERA);
                }
            });
        }
        startStatusListenerIfNeeded();
    }

    // ⬅️ NEW
    private void startStatusListenerIfNeeded() {
        if (dateId == null || scanning) return;  // don't listen while scanning
        if (statusListener != null) return;

        statusListener = FirebaseFirestore.getInstance().collection("dates").document(dateId).addSnapshotListener((snap, e) -> {
            if (e != null || snap == null || !snap.exists()) return;
            Object st = snap.get("status");
            String status = (st == null) ? null : String.valueOf(st).toLowerCase(java.util.Locale.ROOT);
            if ("checkedin".equals(status)) {
                // ensure camera released, then close (or show overlay if you prefer)
                stopScanner();
                showCheckInOverlay(); // call showCheckInOverlay() if you want the 5s fade
            }
        });
    }

    private void stopStatusListener() {
        if (statusListener != null) {
            statusListener.remove();
            statusListener = null;
        }
    }

    private void startScanner() {
        if (scanning) return;
        scanning = true;
        handledResult = false;

        stopStatusListener();

        if (ivQr != null) ivQr.setVisibility(View.GONE);
        if (btnCamera != null) btnCamera.setVisibility(View.GONE);

        // show preview + overlay
        if (previewView != null) previewView.setVisibility(View.VISIBLE);
        if (scanOverlay != null) scanOverlay.setVisibility(View.VISIBLE);

        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                bindAnalysisUseCase();
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, "Camera error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                scanning = false;
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindAnalysisUseCase() {
        if (cameraProvider == null) return;

        // Unbind anything before re-binding
        cameraProvider.unbindAll();

        Preview preview = new Preview.Builder().build();
        if (previewView != null) {
            preview.setSurfaceProvider(previewView.getSurfaceProvider());
        }

        imageAnalysis = new ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();

        // ML Kit: scan only QR codes for performance
        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build();
        BarcodeScanner scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient(options);

        imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), image -> analyzeFrame(scanner, image));

        cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis);
    }

    private void analyzeFrame(BarcodeScanner scanner, ImageProxy image) {
        if (handledResult) {
            image.close();
            return;
        }

        @SuppressWarnings("UnsafeOptInUsageError") android.media.Image mediaImage = image.getImage();
        if (mediaImage == null) {
            image.close();
            return;
        }

        InputImage input = InputImage.fromMediaImage(mediaImage, image.getImageInfo().getRotationDegrees());

        scanner.process(input).addOnSuccessListener(barcodes -> {
            if (barcodes == null || barcodes.isEmpty()) {
                image.close();
                return;
            }

            for (Barcode b : barcodes) {
                String raw = b.getRawValue();
                if (raw != null && raw.startsWith("checkin:")) {
                    handledResult = true;
                    stopScanner();

                    String inviteId = raw.substring("checkin:".length());
                    firestoreDataSource.markDateCheckedIn(inviteId).addOnSuccessListener(ignored -> {
                        Toast.makeText(this, "Scanned date: " + inviteId, Toast.LENGTH_SHORT).show();
                        showCheckInOverlay(); // fades 5s, then finish()
                    }).addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        showCheckInOverlay(); // still show feedback
                    });

                    Intent data = new Intent();
                    data.putExtra("scannedInviteId", inviteId);
                    setResult(RESULT_OK, data);

                    break;
                }
            }
            image.close();
        }).addOnFailureListener(e -> {
            image.close();
        });
    }

    private void stopScanner() {
        if (!scanning) return;
        scanning = false;

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        if (previewView != null) previewView.setVisibility(View.GONE);
        if (scanOverlay != null) scanOverlay.setVisibility(View.GONE);
        if (btnCamera != null) btnCamera.setVisibility(View.VISIBLE);

        if (ivQr != null) ivQr.setVisibility(View.VISIBLE);

        startStatusListenerIfNeeded();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopScanner(); // release camera when leaving
        stopStatusListener();
    }

    @Override
    protected void onResume() {
        super.onResume();
        startStatusListenerIfNeeded();
    }

    private void showCheckInOverlay() {
        if (checkInOverlay == null) return;

        checkInOverlay.animate().cancel();        // cancel any prior animation
        checkInOverlay.setAlpha(1f);
        checkInOverlay.setVisibility(View.VISIBLE);

        // Fade from 1 -> 0 over 3 seconds, then hide
        checkInOverlay.animate().alpha(0f).setDuration(3000L).withEndAction(() -> {
            checkInOverlay.setVisibility(View.GONE);
            checkInOverlay.setAlpha(1f);  // reset for next time
            finish(); // finish the activity
        }).start();
    }

    private void hideCheckInOverlayImmediately() {
        if (checkInOverlay != null) {
            checkInOverlay.animate().cancel();
            checkInOverlay.setVisibility(View.GONE);
            checkInOverlay.setAlpha(1f);
        }
    }

}
