package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class TagsActivity extends AppCompatActivity {

    private static final int STEP = 5;   // 第 5 步
    private static final int TOTAL = 6;  // 总 6 页（与你流程保持一致）

    private RegistrationData reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tags);

        // 1) 接住从 LanguageActivity 传下来的注册数据
        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        EditText etTags = findViewById(R.id.etTags);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // 2) 如果之前填过，自动回填
        // 这里我假设 RegistrationData 里有一个 String 字段：public String tags;
        if (reg.tags != null && !reg.tags.isEmpty()) {
            etTags.setText(reg.tags);
            etTags.setSelection(reg.tags.length());
        }

        // 3) 下一步：写回 reg 并跳到 RegisterFinalActivity
        fab.setOnClickListener(v -> {
            String tags = etTags.getText().toString().trim();

            // 可选项，不填也继续
            if (tags.isEmpty()) {
                Toast.makeText(this, "No tags entered, continuing...", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Tags: " + tags, Toast.LENGTH_SHORT).show();
            }

            reg.tags = tags;  // 写回容器（允许为空）

            Intent i = new Intent(this, RegisterFinalActivity.class);
            i.putExtra("reg", reg);
            startActivity(i);
        });

        // 4) 顶部进度点动画（保持不变）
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
