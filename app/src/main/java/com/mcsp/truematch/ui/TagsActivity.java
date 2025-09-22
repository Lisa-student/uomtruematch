package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;
import android.content.Intent;

public class TagsActivity extends AppCompatActivity {

    private static final int STEP = 7;   // 第 7 步
    private static final int TOTAL = 7;  // 总共 7 页（根据你项目情况修改）

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tags);

        EditText etTags = findViewById(R.id.etTags);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        fab.setOnClickListener(v -> {
            String tags = etTags.getText().toString().trim();
            if (tags.isEmpty()) {
                // 可选，不填也能继续
                Toast.makeText(this, "No tags entered, continuing...", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Tags: " + tags, Toast.LENGTH_SHORT).show();
            }

            // TODO: 存储 tags 到仓库/全局对象
            // TODO: 跳转到下一页
            startActivity(new Intent(this, RegisterFinalActivity.class));
        });

        // 进度条动画
        final View dot  = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    float endFraction = (float)(STEP - 1) / (TOTAL - 1);
                    float startX = line.getX();
                    float endX   = line.getX() + endFraction * line.getWidth();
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
    }
}
