package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class PhotoActivity extends AppCompatActivity {

    private static final int STEP = 3;   // 第 3 页
    private static final int TOTAL = 6;  // 总页数

    private ImageView imgPreview, iconUpload;
    private Uri selectedUri = null;

    private RegistrationData reg; // ← 接收并传递的注册数据

    // 选图
    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedUri = uri;
                    if (iconUpload != null) iconUpload.setVisibility(View.GONE);
                    if (imgPreview != null) {
                        imgPreview.setVisibility(View.VISIBLE);
                        imgPreview.setImageURI(uri);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo);

        // 1) 接收上页数据
        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        FrameLayout card = findViewById(R.id.cardPick);
        imgPreview = findViewById(R.id.imgPreview);
        iconUpload = findViewById(R.id.iconUpload);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // 如果之前已经选过图，自动恢复预览
        if (reg.photoUri != null && !reg.photoUri.isEmpty()) {
            selectedUri = Uri.parse(reg.photoUri);
            iconUpload.setVisibility(View.GONE);
            imgPreview.setVisibility(View.VISIBLE);
            imgPreview.setImageURI(selectedUri);
        }

        // 2) 顶部进度条动画
        final View dot  = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                    float endFraction = (float) (STEP - 1) / (TOTAL - 1);
                    float startX = line.getX();
                    float endX   = line.getX() + endFraction * line.getWidth();

                    dot.setX(startX - dot.getWidth() * 0.5f);
                    ObjectAnimator anim = ObjectAnimator.ofFloat(
                            dot, "x", dot.getX(), endX - dot.getWidth() * 0.5f
                    );
                    anim.setDuration(700);
                    anim.setInterpolator(new AccelerateDecelerateInterpolator());
                    anim.start();
                }
            });
        }

        // 3) 选图
        card.setOnClickListener(v -> pickImage.launch("image/*"));

        // 4) 下一步：要求必须选图；把 URI 写回 reg，并传给下一页
        fab.setOnClickListener(v -> {
            if (selectedUri == null) {
                Toast.makeText(this, "Please upload a profile photo", Toast.LENGTH_SHORT).show();
                return;
            }
            reg.photoUri = selectedUri.toString();

            Intent i = new Intent(this, LanguageActivity.class);
            i.putExtra("reg", reg);
            startActivity(i);
        });
    }
}
