package com.mcsp.truematch.ui.profile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.util.TypedValue;
import android.view.View;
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
import com.mcsp.truematch.data.local.UserCacheManager;

public class ProfileActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private BottomNavigationView bottomNavigation;
    private View logoLoadingOverlay;
    private UserCacheManager cacheManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        logoLoadingOverlay = findViewById(R.id.logoLoadingOverlay);
        cacheManager = new UserCacheManager(this);
        showLogoLoading(true);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());
        setupBottomNavigation();

        FirebaseUser currentUser = authRepository.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();

            // Show cached user (if exists)
            UserDto cached = cacheManager.getCachedUser();
            if (cached != null) {
                populateUserUI(cached);
                showLogoLoading(false);
            }

            // Refresh from Firestore if cache is old (1h)
            if (!cacheManager.isCacheFresh(1 * 60 * 60 * 1000)) {
                userRepository.getUser(userId)
                        .addOnSuccessListener(user -> {
                            if (user != null) {
                                cacheManager.saveUser(user);
                                populateUserUI(user);
                            }
                            showLogoLoading(false);
                        })
                        .addOnFailureListener(e -> showLogoLoading(false));
            }
        } else {
            showLogoLoading(false);
        }

        // Edit Info
        Button btnEditInfo = findViewById(R.id.btnEditInfo);
        btnEditInfo.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, ProfileReviewActivity.class);
            startActivity(intent);
        });

        // Logout
        Button btnLogout = findViewById(R.id.btnLogout);
        btnLogout.setOnClickListener(v -> {
            authRepository.logout();
            SessionManager.clearSession();
            cacheManager.clearCache();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void populateUserUI(UserDto user) {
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

        // Name
        String fullName = (user.getFirstName() != null ? user.getFirstName() : "") + " " +
                (user.getLastName() != null ? user.getLastName() : "");
        textUserName.setText(fullName.trim().isEmpty() ? "Name not set" : fullName);

        // Age
        if (user.getBirthDate() != null) {
            int age = calculateAge(user.getBirthDate());
            textUserAge.setText(age + " years old");
        } else {
            textUserAge.setText("Age not set");
        }

        // Email
        textUserEmail.setText((user.getEmail() != null && !user.getEmail().isEmpty())
                ? user.getEmail() : "No email");

        // Gender
        textUserGender.setText((user.getGender() != null && !user.getGender().isEmpty())
                ? user.getGender() : "Gender not set");

        // Biography
        textUserBio.setText((user.getBiography() != null && !user.getBiography().isEmpty())
                ? user.getBiography() : "No biography");

        // Picture
        if (user.getProfilePictureBase64() != null && !user.getProfilePictureBase64().isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(user.getProfilePictureBase64(), Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                if (bitmap != null) profileImage.setImageBitmap(bitmap);
            } catch (Exception e) { e.printStackTrace(); }
        }

        // Scores
        if (user.getNormalizedScores() != null) {
            com.mcsp.truematch.data.model.NormalizedScores scores = user.getNormalizedScores();
            setBarMaybeNA(progressAppUsage, scores.getAppUsage());
            setBarMaybeNA(progressDataActivity, scores.getDateActivity());
            setBarMaybeNA(progressDistanceWalk, scores.getDistanceWalked());
            setBarMaybeNA(progressMobility, scores.getMobility());
            setBarMaybeNA(progressSleep, scores.getSleep());
            setBarMaybeNA(progressSocialMedia, scores.getSocialMediaUsage());
        } else {
            applyNA(progressAppUsage);
            applyNA(progressDataActivity);
            applyNA(progressDistanceWalk);
            applyNA(progressMobility);
            applyNA(progressSleep);
            applyNA(progressSocialMedia);
        }
    }

    private void showLogoLoading(boolean show) {
        if (logoLoadingOverlay == null) return;
        if (show) {
            logoLoadingOverlay.setAlpha(1f);
            logoLoadingOverlay.setVisibility(View.VISIBLE);
        } else {
            logoLoadingOverlay.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> logoLoadingOverlay.setVisibility(View.GONE))
                    .start();
        }
    }

    private int calculateAge(java.util.Date birthDate) {
        java.util.Calendar birthCalendar = java.util.Calendar.getInstance();
        birthCalendar.setTime(birthDate);
        java.util.Calendar today = java.util.Calendar.getInstance();

        int age = today.get(java.util.Calendar.YEAR) - birthCalendar.get(java.util.Calendar.YEAR);
        if (today.get(java.util.Calendar.DAY_OF_YEAR) < birthCalendar.get(java.util.Calendar.DAY_OF_YEAR)) {
            age--;
        }
        return age;
    }

    private void setupBottomNavigation() {
        bottomNavigation = findViewById(R.id.bottomNavigation);
        bottomNavigation.setSelectedItemId(R.id.nav_profile);
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dates) {
                startActivity(new Intent(this, DateScheduleListActivity.class)); overridePendingTransition(0,0);
                return true;
            } else if (id == R.id.nav_likes) {
                startActivity(new Intent(this, LikeListActivity.class)); overridePendingTransition(0,0);
                return true;
            } else if (id == R.id.nav_discovery) {
                startActivity(new Intent(this, DiscoveryActivity.class)); overridePendingTransition(0,0);
                return true;
            } else if (id == R.id.nav_chats) {
                startActivity(new Intent(this, ChatListActivity.class)); overridePendingTransition(0,0);
                return true;
            } else return id == R.id.nav_profile;
        });
    }

    // Progress bar helpers (unchanged)
    private static float safe01f(Number n) {
        if (n == null) return 0f;
        double v = n.doubleValue();
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        return (float) v;
    }

    private void setBarMaybeNA(android.widget.ProgressBar pb, Number val) {
        if (val == null) { applyNA(pb); }
        else {
            clearNA(pb);
            float v01 = safe01f(val);
            pb.setProgress(Math.round(v01 * 100));
        }
    }

    private void applyNA(android.widget.ProgressBar pb) {
        Object tag = pb.getTag();
        if (!(tag instanceof OrigStyle)) {
            OrigStyle bak = new OrigStyle();
            bak.bg = pb.getBackground();
            bak.progressDrawable = pb.getProgressDrawable();
            bak.alpha = (pb.getProgressDrawable() != null) ? pb.getProgressDrawable().getAlpha() : 255;
            pb.setTag(bak);
        }

        Drawable stripeBackground = makeDiagonalStripeDrawable(Color.parseColor("#E6E6E6"),
                Color.parseColor("#F7F7F7"), 4, 45f, 3);

        if (pb.getProgressDrawable() != null) pb.getProgressDrawable().setAlpha(70);
        if (Build.VERSION.SDK_INT >= 16) pb.setBackground(stripeBackground);
        else pb.setBackgroundDrawable(stripeBackground);
        pb.setProgress(0);
        pb.invalidate();
    }

    private void clearNA(android.widget.ProgressBar pb) {
        Object tag = pb.getTag();
        if (tag instanceof OrigStyle) {
            OrigStyle bak = (OrigStyle) tag;
            if (bak.progressDrawable != null) {
                pb.setProgressDrawable(bak.progressDrawable);
                bak.progressDrawable.setAlpha(bak.alpha);
            }
            if (Build.VERSION.SDK_INT >= 16) pb.setBackground(bak.bg);
            else pb.setBackgroundDrawable(bak.bg);
            pb.setTag(null);
            pb.invalidate();
        }
    }

    private Drawable makeDiagonalStripeDrawable(int stripeColor, int bgColor,
                                                int stripeWidthDp, float angleDeg, int cornerRadiusDp) {
        final int tile = dp(20);
        final int stripeW = dp(stripeWidthDp);
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(tile, tile, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);

        android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRect(0, 0, tile, tile, paint);

        canvas.save();
        canvas.rotate(angleDeg, tile / 2f, tile / 2f);
        paint.setColor(stripeColor);
        int step = stripeW * 2;
        for (int x = -tile; x < tile * 2; x += step)
            canvas.drawRect(x, -tile, x + stripeW, tile * 2f, paint);
        canvas.restore();

        android.graphics.BitmapShader shader = new android.graphics.BitmapShader(
                bmp, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT);

        float r = dp(cornerRadiusDp);
        float[] radii = new float[]{r,r,r,r,r,r,r,r};
        android.graphics.drawable.ShapeDrawable sd = new android.graphics.drawable.ShapeDrawable(
                new android.graphics.drawable.shapes.RoundRectShape(radii,null,null));
        sd.getPaint().setShader(shader);
        return sd;
    }

    private int dp(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    private static class OrigStyle {
        Drawable bg;
        Drawable progressDrawable;
        int alpha = 255;
    }


}
