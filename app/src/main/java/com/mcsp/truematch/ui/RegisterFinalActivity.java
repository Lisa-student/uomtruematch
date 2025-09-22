package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.mcsp.truematch.R;

public class RegisterFinalActivity extends AppCompatActivity {

    // 按你的总页数来：如果这是最后一页，就把 STEP=TOTAL
    private static final int STEP = 8;   // 第 8 步（举例）
    private static final int TOTAL = 8;  // 总 8 步（举例；和项目保持一致即可）

    private EditText etPhone, etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register_final);

        etPhone    = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        FloatingActionButton fab = findViewById(R.id.fabNext);

        fab.setOnClickListener(v -> onSubmit());

        // 顶部进度点移动到最后一步
        final View dot  = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    float endFraction = (float) (STEP - 1) / (TOTAL - 1); // 0~1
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

    private void onSubmit() {
        String phone = etPhone.getText().toString().trim();
        String pass  = etPassword.getText().toString().trim();

        // —— 必填校验 ——
        if (TextUtils.isEmpty(phone)) {
            etPhone.setError("Phone is required");
            etPhone.requestFocus();
            return;
        }
        if (!Patterns.PHONE.matcher(phone).matches()) {
            etPhone.setError("Invalid phone format");
            etPhone.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(pass)) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }
        if (pass.length() < 8) {
            etPassword.setError("At least 8 characters");
            etPassword.requestFocus();
            return;
        }

        // TODO: 这里把 phone、password 保存/注册（例如：Firebase Auth 或你自己的后端）
        Toast.makeText(this, "Registering...", Toast.LENGTH_SHORT).show();

        // TODO: 注册成功后跳到主页或登录页
        // startActivity(new Intent(this, HomeActivity.class));
        // finish();
    }
}
