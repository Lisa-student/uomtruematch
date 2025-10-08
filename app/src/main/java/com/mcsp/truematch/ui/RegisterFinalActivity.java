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
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class RegisterFinalActivity extends AppCompatActivity {

    private static final int STEP = 6;   // 最后一页
    private static final int TOTAL = 6;

    private EditText etEmail, etPassword;
    private FloatingActionButton fab;

    private RegistrationData reg;            // 前面页面传下来的注册数据
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private UserRepository userRepo;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register_final);

        // 接收聚合数据
        reg = (RegistrationData) getIntent().getSerializableExtra("reg");
        if (reg == null) reg = new RegistrationData();

        userRepo = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        etEmail    = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        fab        = findViewById(R.id.fabNext);

        fab.setOnClickListener(v -> onSubmit());

        // 顶部进度点动画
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
    }

    private void onSubmit() {
        String email = etEmail.getText().toString().trim();
        String pass  = etPassword.getText().toString().trim();

        // —— 校验 ——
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

        // 把本页数据写进 reg
        reg.email = email;
        reg.password = pass;

        setLoading(true);

        // Firebase 注册
        auth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                setLoading(false);
                Toast.makeText(this, "Sign up failed: " +
                        (task.getException() != null ? task.getException().getMessage() : ""), Toast.LENGTH_LONG).show();
                return;
            }

            FirebaseUser fbUser = auth.getCurrentUser();
            if (fbUser == null) {
                setLoading(false);
                Toast.makeText(this, "Sign up OK but no current user", Toast.LENGTH_LONG).show();
                return;
            }

            // 组装 UserDto
            UserDto dto = new UserDto();
            dto.setUserID(fbUser.getUid());              // Firebase UID
            dto.setFirstName(reg.firstName);
            dto.setLastName(reg.lastName);
            dto.setBirthDate(reg.birthDate);
            dto.setGender(reg.gender);
            dto.setLanguages(new java.util.ArrayList<>(reg.languages));// ✅ 用 ArrayList<>
            dto.setEmail(reg.email);
            if (reg.tags != null && !reg.tags.trim().isEmpty()) {
                dto.setBiography(reg.tags.trim());
            }

            // TODO Implement where needed - This is how you get the picture from the firebase
//            byte[] decoded = Base64.decode(user.getProfilePictureBase64(), Base64.DEFAULT);
//            Bitmap bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
//            imageView.setImageBitmap(bmp);

            if (reg.photoUri != null && !reg.photoUri.isEmpty()) {
                try {
                    // Convert the URI to a Bitmap
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), Uri.parse(reg.photoUri));

                    // Compress and encode as Base64
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, baos);
                    byte[] imageBytes = baos.toByteArray();
                    String base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT);

                    // Save into user dto
                    dto.setProfilePictureBase64(base64Image);

                } catch (IOException e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to process image", Toast.LENGTH_LONG).show();
                }
            }

            // Save user (with or without image)
            /*
            userRepo.createUser(dto).addOnCompleteListener(t -> {
                if (!t.isSuccessful()) {
                    setLoading(false);
                    Toast.makeText(this, "Save user failed", Toast.LENGTH_LONG).show();
                } else {
                    onAllSaved();
                }
            });
            */
            // Save user (with or without image)  —— 用 UID 作为文档ID
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(fbUser.getUid()) // ✅ 关键：强制 users/{uid}
                    .set(dto, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener(unused -> onAllSaved())
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Toast.makeText(this, "Save user failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });


        });
    }

    private void onAllSaved() {
        setLoading(false);
        Toast.makeText(this, "Welcome!", Toast.LENGTH_SHORT).show();
        Intent i = new Intent(this, ThisIsMeActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void setLoading(boolean loading) {
        fab.setEnabled(!loading);
        fab.setAlpha(loading ? 0.4f : 1f);
    }
}
