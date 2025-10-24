package com.mcsp.truematch.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Patterns;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.service.CustomServiceManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;

public class RegisterFinalActivity extends AppCompatActivity {

    private static final int STEP = 6;   // 最后一页
    private static final int TOTAL = 6;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private EditText etEmail, etPassword;
    private FloatingActionButton fab;
    private RegistrationData reg;            // 前面页面传下来的注册数据
    private UserRepository userRepo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register_final);

        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        userRepo = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        fab = findViewById(R.id.fabNext);

        fab.setOnClickListener(v -> onSubmit());

        final View dot = findViewById(R.id.progressDot);
        final View line = findViewById(R.id.progressLine);
        if (dot != null && line != null && TOTAL > 1) {
            line.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    line.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    float endFraction = (float) (STEP - 1) / (TOTAL - 1);
                    float startX = line.getX();
                    float endX = line.getX() + endFraction * line.getWidth();
                    dot.setX(startX - dot.getWidth() * 0.5f);
                    ObjectAnimator anim = ObjectAnimator.ofFloat(dot, "x", dot.getX(), endX - dot.getWidth() * 0.5f);
                    anim.setDuration(700);
                    anim.setInterpolator(new AccelerateDecelerateInterpolator());
                    anim.start();
                }
            });
        }
    }

    private void onSubmit() {
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Invalid email format");
            etEmail.requestFocus();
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

        reg.email = email;
        reg.password = pass;

        setLoading(true);

        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                setLoading(false);
                Toast.makeText(this, "Sign up failed: " + (task.getException() != null ? task.getException().getMessage() : ""), Toast.LENGTH_LONG).show();
                return;
            }

            FirebaseUser fbUser = auth.getCurrentUser();
            if (fbUser == null) {
                setLoading(false);
                Toast.makeText(this, "Sign up OK but no current user", Toast.LENGTH_LONG).show();
                return;
            }

            // —— 组装 UserDto ——（只通过 UserRepository 保存）
            UserDto dto = new UserDto();
            dto.setUserID(fbUser.getUid());              // ⚠️ Repository/FirestoreDataSource 需用此 UID 作为文档ID
            dto.setFirstName(reg.firstName);
            dto.setLastName(reg.lastName);
            dto.setBirthDate(reg.birthDate);
            dto.setGender(reg.gender);
            dto.setEmail(reg.email);
            dto.setLanguages(reg.languages != null ? new ArrayList<>(reg.languages) : new ArrayList<>());
            if (reg.tags != null && !reg.tags.trim().isEmpty()) {
                dto.setBiography(reg.tags.trim());
            }

            if (reg.photoUri != null && !reg.photoUri.isEmpty()) {
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), Uri.parse(reg.photoUri));
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
                    String base64Image = Base64.encodeToString(byteArrayOutputStream.toByteArray(), Base64.NO_WRAP);
                    dto.setProfilePictureBase64(base64Image);
                } catch (IOException ignored) {
                    // 图片失败不阻塞注册
                }
            }

            // —— 关键：使用 UserRepository 保存 ——
            userRepo.createUser(dto).addOnCompleteListener(saveTask -> {
                setLoading(false);
                if (!saveTask.isSuccessful()) {
                    Toast.makeText(this, "Save user failed: " + (saveTask.getException() != null ? saveTask.getException().getMessage() : ""), Toast.LENGTH_LONG).show();
                } else {
                    onAllSaved();
                }
            });
        });
    }

    private void onAllSaved() {
        setLoading(false);
        Toast.makeText(this, "Welcome!", Toast.LENGTH_SHORT).show();

        // ✅ 新增：确保已登录并启动所有跟踪服务
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current != null) {
            SessionManager.setLoggedInUser(current);
            CustomServiceManager.startAllTrackingServices(this);
        }

        // ✅ 原有逻辑不变：跳转到 Discovery 并清栈
        Intent i = new Intent(this, com.mcsp.truematch.ui.discovery.DiscoveryActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }


    private void setLoading(boolean loading) {
        fab.setEnabled(!loading);
        fab.setAlpha(loading ? 0.4f : 1f);
    }
}
