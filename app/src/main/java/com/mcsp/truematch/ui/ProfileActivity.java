package com.mcsp.truematch.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.auth.LoginActivity;
import com.mcsp.truematch.ui.chats.ChatListActivity;
import com.mcsp.truematch.ui.dates.DateScheduleListActivity;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;
import com.mcsp.truematch.ui.likes.LikeListActivity;

public class ProfileActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // UI Elements
        ImageView profileImage = findViewById(R.id.profileImage);
        TextView textUserName = findViewById(R.id.textUserName);
        TextView textUserAge = findViewById(R.id.textUserAge);
        TextView textUserEmail = findViewById(R.id.textUserEmail);
        TextView textUserGender = findViewById(R.id.textUserGender);
        TextView textUserBio = findViewById(R.id.textUserBio);
        android.widget.ProgressBar progressAppUsage = findViewById(R.id.progressAppUsage);
        android.widget.ProgressBar progressDataActivity = findViewById(R.id.progressDataActivity);
        android.widget.ProgressBar progressDistanceWalk = findViewById(R.id.progressDistanceWalk);
        android.widget.ProgressBar progressMobility = findViewById(R.id.progressMobility);
        android.widget.ProgressBar progressSleep = findViewById(R.id.progressSleep);
        android.widget.ProgressBar progressSocialMedia = findViewById(R.id.progressSocialMedia);
        Button btnEditInfo = findViewById(R.id.btnEditInfo);
        Button btnLogout = findViewById(R.id.btnLogout);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Set up bottom navigation
        setupBottomNavigation();

        // Load user data
        FirebaseUser currentUser = authRepository.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();

            userRepository.getUser(userId).addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    UserDto user = task.getResult();

                    // Display user name
                    String fullName = user.getFirstName() + " " + user.getLastName();
                    textUserName.setText(fullName);

                    // Display user age
                    if (user.getBirthDate() != null) {
                        int age = calculateAge(user.getBirthDate());
                        textUserAge.setText(age + " years old");
                    } else {
                        textUserAge.setText("Age not set");
                    }

                    // Display user email
                    if (user.getEmail() != null && !user.getEmail().isEmpty()) {
                        textUserEmail.setText(user.getEmail());
                    } else {
                        textUserEmail.setText("No email");
                    }

                    // Display user gender
                    if (user.getGender() != null && !user.getGender().isEmpty()) {
                        textUserGender.setText(user.getGender());
                    } else {
                        textUserGender.setText("Gender not set");
                    }

                    // Display user biography
                    if (user.getBiography() != null && !user.getBiography().isEmpty()) {
                        textUserBio.setText(user.getBiography());
                    } else {
                        textUserBio.setText("No biography");
                    }

                    // Load profile picture from base64
                    if (user.getProfilePictureBase64() != null && !user.getProfilePictureBase64().isEmpty()) {
                        try {
                            byte[] decodedBytes = Base64.decode(user.getProfilePictureBase64(), Base64.DEFAULT);
                            Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                            if (bitmap != null) {
                                profileImage.setImageBitmap(bitmap);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    // Load activity scores from normalized_scores
                    if (user.getNormalizedScores() != null) {
                        com.mcsp.truematch.data.model.NormalizedScores scores = user.getNormalizedScores();

                        // Convert normalized scores (0-1) to percentage (0-100)
                        // —— 单项存在（含0）正常显示；为 null 则显示“斜杠条纹 N/A 占位”
                        setBarMaybeNA(progressAppUsage,     scores.getAppUsage());
                        setBarMaybeNA(progressDataActivity, scores.getDateActivity());
                        setBarMaybeNA(progressDistanceWalk, scores.getDistanceWalked());
                        setBarMaybeNA(progressMobility,     scores.getMobility());
                        setBarMaybeNA(progressSleep,        scores.getSleep());
                        setBarMaybeNA(progressSocialMedia,  scores.getSocialMediaUsage());
                    } else {
                        // 整体没有 normalized_scores：六个进度条显示“斜杠条纹 N/A 占位”
                        applyNA(progressAppUsage);
                        applyNA(progressDataActivity);
                        applyNA(progressDistanceWalk);
                        applyNA(progressMobility);
                        applyNA(progressSleep);
                        applyNA(progressSocialMedia);
                    }
                }
            });
        }

        // Edit Info button click listener
        btnEditInfo.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ProfileReviewActivity.class);
            startActivity(intent);
        });

        // Logout button click listener
        btnLogout.setOnClickListener(v -> {
            authRepository.logout();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            SessionManager.clearSession();
            startActivity(intent);
            finish();
        });
    }

    private int calculateAge(java.util.Date birthDate) {
        java.util.Calendar birthCalendar = java.util.Calendar.getInstance();
        birthCalendar.setTime(birthDate);
        java.util.Calendar today = java.util.Calendar.getInstance();

        int age = today.get(java.util.Calendar.YEAR) - birthCalendar.get(java.util.Calendar.YEAR);

        // Check if birthday hasn't occurred yet this year
        if (today.get(java.util.Calendar.DAY_OF_YEAR) < birthCalendar.get(java.util.Calendar.DAY_OF_YEAR)) {
            age--;
        }

        return age;
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_profile);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dates) {
                startActivity(new Intent(this, DateScheduleListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_likes) {
                startActivity(new Intent(this, LikeListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_discovery) {
                startActivity(new Intent(this, DiscoveryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_chats) {
                startActivity(new Intent(this, ChatListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_profile) {
                return true; // Current page
            }
            return false;
        });

        bottomNavigation.setOnItemReselectedListener(item -> { /* no-op */ });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Ensure the correct navigation item is selected when returning to this activity
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_profile);
        }
    }

    // ====================== 以下为“无数据占位（斜杠条纹）”辅助：不改变原功能与注释 ======================

    /** 字段存在（包括值=0）则正常显示；为 null 时显示斜杠条纹 N/A 占位 */
    private void setBarMaybeNA(android.widget.ProgressBar pb, Number val) {
        if (val == null) {
            applyNA(pb);
        } else {
            clearNA(pb);
            float v01 = safe01f(val);
            pb.setProgress(Math.round(v01 * 100));
        }
    }

    /** 字段缺失/为 null 时，显示“无数据”占位（斜杠条纹 + 前景半透明） */
    private void applyNA(android.widget.ProgressBar pb) {
        // 备份原样式（放在 tag 中），防止重复覆盖
        Object tag = pb.getTag();
        if (!(tag instanceof OrigStyle)) {
            OrigStyle bak = new OrigStyle();
            bak.bg = pb.getBackground();
            bak.progressDrawable = pb.getProgressDrawable();
            bak.alpha = (pb.getProgressDrawable() != null) ? pb.getProgressDrawable().getAlpha() : 255;
            pb.setTag(bak);
        }

        // 斜杠条纹背景（无红框），更易与“正常的 0%”区分
        Drawable stripeBackground = makeDiagonalStripeDrawable(
                Color.parseColor("#E6E6E6"),   // 条纹颜色（浅灰）
                Color.parseColor("#F7F7F7"),   // 底色（更浅的灰）
                4,                              // 条纹宽度（dp）
                45f,                            // 斜杠角度
                3                               // 圆角（dp）
        );

        // 前景半透明，弱化视觉（与有数据时区分）
        if (pb.getProgressDrawable() != null) {
            pb.getProgressDrawable().setAlpha(70);
        }

        if (Build.VERSION.SDK_INT >= 16) {
            pb.setBackground(stripeBackground);
        } else {
            pb.setBackgroundDrawable(stripeBackground);
        }

        pb.setProgress(0); // 占位为 0%
        pb.invalidate();
    }

    /** 字段存在（包括值=0）时，还原到正常样式 */
    private void clearNA(android.widget.ProgressBar pb) {
        Object tag = pb.getTag();
        if (tag instanceof OrigStyle) {
            OrigStyle bak = (OrigStyle) tag;
            if (bak.progressDrawable != null) {
                pb.setProgressDrawable(bak.progressDrawable);
                bak.progressDrawable.setAlpha(bak.alpha);
            }
            if (Build.VERSION.SDK_INT >= 16) {
                pb.setBackground(bak.bg);
            } else {
                pb.setBackgroundDrawable(bak.bg);
            }
            pb.setTag(null);
            pb.invalidate();
        }
    }

    // 生成“斜杠条纹”圆角背景：可平铺的 pattern
    private Drawable makeDiagonalStripeDrawable(int stripeColor, int bgColor,
                                                int stripeWidthDp, float angleDeg, int cornerRadiusDp) {
        final int tile = dp(20); // 基本瓷砖尺寸
        final int stripeW = dp(stripeWidthDp);
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(tile, tile, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);

        // 铺底色
        android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRect(0, 0, tile, tile, paint);

        // 旋转画布画“竖直条”，旋回即为斜杠
        canvas.save();
        canvas.rotate(angleDeg, tile / 2f, tile / 2f);
        paint.setColor(stripeColor);

        int step = stripeW * 2; // 条纹间隔 = 2 倍条纹宽，清晰
        for (int x = -tile; x < tile * 2; x += step) {
            canvas.drawRect(x, -tile, x + stripeW, tile * 2f, paint);
        }
        canvas.restore();

        // 用 BitmapShader 平铺
        android.graphics.BitmapShader shader = new android.graphics.BitmapShader(
                bmp, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT);

        float r = dp(cornerRadiusDp);
        float[] radii = new float[]{r, r, r, r, r, r, r, r};
        android.graphics.drawable.ShapeDrawable sd =
                new android.graphics.drawable.ShapeDrawable(new android.graphics.drawable.shapes.RoundRectShape(radii, null, null));
        sd.getPaint().setShader(shader);

        return sd;
    }

    // 记录进度条原始样式
    private static class OrigStyle {
        Drawable bg;
        Drawable progressDrawable;
        int alpha = 255;
    }

    private static float safe01f(Number n) {
        if (n == null) return 0f;
        double v = n.doubleValue();
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        return (float) v;
    }

    private int dp(int dp){
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
