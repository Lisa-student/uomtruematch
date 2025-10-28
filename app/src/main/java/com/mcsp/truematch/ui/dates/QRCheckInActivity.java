// com/mcsp/truematch/ui/dates/QRCheckInActivity.java
package com.mcsp.truematch.ui.dates;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;               // ⬅️ NEW
import androidx.camera.core.ImageAnalysis;               // ⬅️ NEW
import androidx.camera.core.ImageProxy;                  // ⬅️ NEW
import androidx.camera.core.Preview;                     // ⬅️ NEW
import androidx.camera.lifecycle.ProcessCameraProvider;  // ⬅️ NEW
import androidx.camera.view.PreviewView;                 // ⬅️ NEW
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;                // ⬅️ NEW

import com.google.common.util.concurrent.ListenableFuture; // ⬅️ NEW
//import com.google.mlkit.vision.barcode.Barcode;            // ⬅️ NEW
import com.google.mlkit.vision.barcode.BarcodeScanner;     // ⬅️ NEW
import com.google.mlkit.vision.barcode.BarcodeScannerOptions; // ⬅️ NEW
//import com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE; // ⬅️ NEW
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;         // ⬅️ NEW
import com.mcsp.truematch.R;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;           // ⬅️ NEW

public class QRCheckInActivity extends AppCompatActivity {

    public static final String EXTRA_INVITE_ID   = "inviteId";
    public static final String EXTRA_OTHER_NAME  = "otherName";
    public static final String EXTRA_TIME        = "timeIso";
    public static final String EXTRA_PLACE       = "place";

    private static final int QR_SIZE = 900;

    private final ActivityResultLauncher<String> requestCameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startScanner(); // ⬅️ CHANGED: start scanner, not just camera app
                else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> Toast.makeText(this, "Camera closed", Toast.LENGTH_SHORT).show());

    // ⬅️ NEW: CameraX/ML Kit members
    private PreviewView previewView;
    private View scanOverlay;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private ProcessCameraProvider cameraProvider;
    private ImageAnalysis imageAnalysis;
    private boolean scanning = false;
    private boolean handledResult = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_checkin);

        String inviteId  = getIntent().getStringExtra(EXTRA_INVITE_ID);
        String otherName = getIntent().getStringExtra(EXTRA_OTHER_NAME);
        String timeIso   = getIntent().getStringExtra(EXTRA_TIME);
        String place     = getIntent().getStringExtra(EXTRA_PLACE);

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

        String payload = "checkin:" + (inviteId == null ? "unknown" : inviteId);
        ImageView ivQr = findViewById(R.id.ivQr);
        ivQr.setImageBitmap(createQrBitmap(payload, QR_SIZE, QR_SIZE));

        ImageButton btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        // ⬅️ NEW: scanner views
        previewView  = findViewById(R.id.previewView);
        scanOverlay  = findViewById(R.id.scanOverlay);

        ImageButton btnCamera = findViewById(R.id.btnCamera);
        if (btnCamera != null) {
            btnCamera.setOnClickListener(v -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED) {
                    startScanner(); // ⬅️ start embedded scanner
                } else {
                    requestCameraPermission.launch(Manifest.permission.CAMERA);
                }
            });
        }
    }

    // ⬅️ NEW: Start CameraX + ML Kit scanner
    private void startScanner() {
        if (scanning) return;
        scanning = true;
        handledResult = false;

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

        imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        // ML Kit: scan only QR codes for performance
        BarcodeScannerOptions options = new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build();
        BarcodeScanner scanner = com.google.mlkit.vision.barcode.BarcodeScanning.getClient(options);

        imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), image -> analyzeFrame(scanner, image));

        cameraProvider.bindToLifecycle((LifecycleOwner) this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis);
    }

    private void analyzeFrame(BarcodeScanner scanner, ImageProxy image) {
        if (handledResult) { image.close(); return; }

        @SuppressWarnings("UnsafeOptInUsageError")
        android.media.Image mediaImage = image.getImage();
        if (mediaImage == null) { image.close(); return; }

        InputImage input = InputImage.fromMediaImage(mediaImage, image.getImageInfo().getRotationDegrees());

        scanner.process(input)
                .addOnSuccessListener(barcodes -> {
                    if (barcodes == null || barcodes.isEmpty()) { image.close(); return; }

                    for (Barcode b : barcodes) {
                        String raw = b.getRawValue();
                        if (raw != null && raw.startsWith("checkin:")) {
                            handledResult = true;
                            stopScanner();

                            String inviteId = raw.substring("checkin:".length());

                            // TODO: Do your check-in flow here:
                            //  - call repository to mark attendance
                            //  - or return result to the previous screen
                            Toast.makeText(this, "Scanned invite: " + inviteId, Toast.LENGTH_SHORT).show();

                            // Example: return the scanned inviteId back
                            Intent data = new Intent();
                            data.putExtra("scannedInviteId", inviteId);
                            setResult(RESULT_OK, data);
                            // finish(); // optionally close after success

                            break;
                        }
                    }
                    image.close();
                })
                .addOnFailureListener(e -> {
                    image.close();
                });
    }

    // ⬅️ NEW: Stop scanner and hide preview
    private void stopScanner() {
        if (!scanning) return;
        scanning = false;

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
        if (previewView != null) previewView.setVisibility(View.GONE);
        if (scanOverlay != null) scanOverlay.setVisibility(View.GONE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopScanner(); // release camera when leaving
    }

    private static Bitmap createQrBitmap(String text, int width, int height) {
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new MultiFormatWriter()
                    .encode(text, BarcodeFormat.QR_CODE, width, height, hints);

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

    // (optional) keep your openCamera() if you still want the fallback camera app
    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            cameraLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
