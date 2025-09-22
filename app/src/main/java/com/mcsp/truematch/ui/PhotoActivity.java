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

    private static final int STEP = 3;   // 第 3 页（Gender 是第 2 页）
    private static final int TOTAL = 6;  // 总页数，需与其它页保持一致

    private ImageView imgPreview, iconUpload;
    private Uri selectedUri = null;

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

        FrameLayout card = findViewById(R.id.cardPick);
        imgPreview = findViewById(R.id.imgPreview);
        iconUpload = findViewById(R.id.iconUpload);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // ====== 进度条动画：把粉点移动到第 STEP 步 ======
        final View dot  = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);

        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                    float endFraction = (float) (STEP - 1) / (TOTAL - 1); // 映射到 [0,1]
                    float startX = line.getX();
                    float endX   = line.getX() + endFraction * line.getWidth();

                    // 初始把点摆到横线起点（点的中心对齐线的起点）
                    dot.setX(startX - dot.getWidth() * 0.5f);

                    ObjectAnimator anim = ObjectAnimator.ofFloat(
                            dot, "x",
                            dot.getX(),
                            endX - dot.getWidth() * 0.5f
                    );
                    anim.setDuration(700);
                    anim.setInterpolator(new AccelerateDecelerateInterpolator());
                    anim.start();
                }
            });
        }
        // ====== /进度条动画 ======

        card.setOnClickListener(v -> pickImage.launch("image/*"));

        fab.setOnClickListener(v -> {
            if (selectedUri == null) {
                Toast.makeText(this, "Please upload a profile photo", Toast.LENGTH_SHORT).show();
                return;
            }
            // TODO: 在这里把 selectedUri 存到全局/仓库

            // 跳下一页（若下一页还没建先注释掉）
             startActivity(new Intent(this, LanguageActivity.class));
        });
    }
}
