package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.ViewTreeObserver;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class GenderActivity extends AppCompatActivity {

    private static final int STEP = 2;       // 本页是第 2 步
    private static final int TOTAL = 6;      // 共 6 步

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gender);

        RadioGroup rg = findViewById(R.id.rgGender);
        RadioButton rbMale = findViewById(R.id.rbMale);
        RadioButton rbFemale = findViewById(R.id.rbFemale);
        RadioButton rbOthers = findViewById(R.id.rbOthers);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // 进度条粉点动画：从上页位置(= step1)缓动到本页位置(= step2)
        final android.view.View dot  = findViewById(R.id.progressDot);
        final android.view.View line = findViewById(R.id.progressLine);

        // 等布局完成后再拿到坐标和宽度
        line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                line.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                float startX = line.getX() + 0f * line.getWidth(); // 上页（step=1）位置
                float endFraction = (float)(STEP - 1) / (TOTAL - 1); // 0~1
                float endX = line.getX() + endFraction * line.getWidth();

                // 让 dot 初始在 startX，然后缓动到 endX
                dot.setX(startX - dot.getWidth() * 0.5f);
                ObjectAnimator anim = ObjectAnimator.ofFloat(dot, "x", dot.getX(), endX - dot.getWidth() * 0.5f);
                anim.setDuration(700); // 700ms 缓动
                anim.start();
            }
        });

        fab.setOnClickListener(v -> {
            int checkedId = rg.getCheckedRadioButtonId();
            if (checkedId == -1) {
                Toast.makeText(this, "请选择性别", Toast.LENGTH_SHORT).show();
                return;
            }
            String gender = checkedId == R.id.rbMale ? "Male"
                    : checkedId == R.id.rbFemale ? "Female" : "Others";


            // TODO: 跳转到下一页（比如 PhotoActivity）
            startActivity(new android.content.Intent(this, PhotoActivity.class));
            // startActivity(new Intent(this, PhotoActivity.class));
        });
    }
}
