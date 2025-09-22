package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class GenderActivity extends AppCompatActivity {

    private static final int STEP = 2;   // 第 2 页
    private static final int TOTAL = 6;  // 总 6 页（按你当前流程）

    private RegistrationData reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gender);

        RadioGroup rg = findViewById(R.id.rgGender);
        RadioButton rbMale = findViewById(R.id.rbMale);
        RadioButton rbFemale = findViewById(R.id.rbFemale);
        RadioButton rbOthers = findViewById(R.id.rbOthers);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        // —— 接收上页传来的注册数据容器 —— //
        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        // 如果之前选过性别，自动恢复勾选
        if (reg.gender != null) {
            switch (reg.gender) {
                case "Male":   rbMale.setChecked(true);   break;
                case "Female": rbFemale.setChecked(true); break;
                case "Others": rbOthers.setChecked(true); break;
            }
        }

        // —— 顶部进度点动画 —— //
        final View dot  = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    float endFraction = (float) (STEP - 1) / (TOTAL - 1); // [0,1]
                    float startX = line.getX();
                    float endX   = line.getX() + endFraction * line.getWidth();

                    dot.setX(startX - dot.getWidth() * 0.5f);
                    ObjectAnimator anim = ObjectAnimator.ofFloat(
                            dot, "x", dot.getX(), endX - dot.getWidth() * 0.5f
                    );
                    anim.setDuration(700);
                    anim.start();
                }
            });
        }

        // —— 下一步 —— //
        fab.setOnClickListener(v -> {
            int checkedId = rg.getCheckedRadioButtonId();
            if (checkedId == -1) {
                Toast.makeText(this, "Please select gender", Toast.LENGTH_SHORT).show();
                return;
            }
            String gender = checkedId == R.id.rbMale   ? "Male"
                    : checkedId == R.id.rbFemale ? "Female"
                    : "Others";

            // 写回容器并带去下一页
            reg.gender = gender;

            Intent i = new Intent(this, PhotoActivity.class);
            i.putExtra("reg", reg);
            startActivity(i);
        });
    }
}
