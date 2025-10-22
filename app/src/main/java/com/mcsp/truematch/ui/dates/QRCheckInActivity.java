// com/mcsp/truematch/ui/dates/QRCheckInActivity.java
package com.mcsp.truematch.ui.dates;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.mcsp.truematch.R;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;

import java.util.HashMap;
import java.util.Map;

public class QRCheckInActivity extends AppCompatActivity {

    public static final String EXTRA_INVITE_ID   = "inviteId";
    public static final String EXTRA_OTHER_NAME  = "otherName";
    public static final String EXTRA_TIME        = "timeIso";
    public static final String EXTRA_PLACE       = "place";

    private static final int QR_SIZE = 900; // px（正方形）

    private final ActivityResultLauncher<String> requestCameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) openCamera();
                else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        // 这里不需要任何处理，能打开相机即可
                        Toast.makeText(this, "Camera closed", Toast.LENGTH_SHORT).show();
                    });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_checkin);

        // 1) 读取参数
        String inviteId  = getIntent().getStringExtra(EXTRA_INVITE_ID);
        String otherName = getIntent().getStringExtra(EXTRA_OTHER_NAME);
        String timeIso   = getIntent().getStringExtra(EXTRA_TIME);
        String place     = getIntent().getStringExtra(EXTRA_PLACE);

        // 2) 标题 & 文案
        TextView tvTitle = findViewById(R.id.tvQrTitle);
        if (tvTitle != null) {
            String title = "QR code";
            if (otherName != null && !otherName.isEmpty()) {
                title += " · " + otherName;
            }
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

        // 3) 生成二维码（内容两人一致：基于 inviteId）
        String payload = "checkin:" + (inviteId == null ? "unknown" : inviteId);
        ImageView ivQr = findViewById(R.id.ivQr);
        ivQr.setImageBitmap(createQrBitmap(payload, QR_SIZE, QR_SIZE));

        // 返回按钮
        ImageButton btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        // 4) 相机按钮
        ImageButton btnCamera = findViewById(R.id.btnCamera);
        if (btnCamera != null) {
            btnCamera.setOnClickListener(v -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                        == PackageManager.PERMISSION_GRANTED) {
                    openCamera();
                } else {
                    requestCameraPermission.launch(Manifest.permission.CAMERA);
                }
            });
        }
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        // 不保存返回值，演示即可；大部分相机 App 会返回一个缩略图
        try {
            cameraLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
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
                    bmp.setPixel(x, y, matrix.get(x, y) ? 0xFF1F2742 : 0xFFFFFFFF); // 深蓝/白
                }
            }
            return bmp;
        } catch (WriterException e) {
            return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        }
    }
}
