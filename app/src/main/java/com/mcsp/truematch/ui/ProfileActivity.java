package com.mcsp.truematch.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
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
                        if (scores.getAppUsage() != null) {
                            progressAppUsage.setProgress((int) (scores.getAppUsage() * 100));
                        }
                        if (scores.getDateActivity() != null) {
                            progressDataActivity.setProgress((int) (scores.getDateActivity() * 100));
                        }
                        if (scores.getDistanceWalked() != null) {
                            progressDistanceWalk.setProgress((int) (scores.getDistanceWalked() * 100));
                        }
                        if (scores.getMobility() != null) {
                            progressMobility.setProgress((int) (scores.getMobility() * 100));
                        }
                        if (scores.getSleep() != null) {
                            progressSleep.setProgress((int) (scores.getSleep() * 100));
                        }
                        if (scores.getSocialMediaUsage() != null) {
                            progressSocialMedia.setProgress((int) (scores.getSocialMediaUsage() * 100));
                        }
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
}
