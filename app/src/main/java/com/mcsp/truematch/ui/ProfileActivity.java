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
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.auth.LoginActivity;
import com.mcsp.truematch.ui.chats.ChatListActivity;
import com.mcsp.truematch.ui.dates.DateScheduleListActivity;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;
import com.mcsp.truematch.ui.likes.LikeListActivity;

import java.text.SimpleDateFormat;
import java.util.Locale;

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
        TextView textName = findViewById(R.id.textName);
        TextView textGender = findViewById(R.id.textGender);
        TextView textLanguages = findViewById(R.id.textLanguages);
        TextView textEmail = findViewById(R.id.textEmail);
        TextView textBirthDate = findViewById(R.id.textBirthDate);
        TextView textDescription = findViewById(R.id.textDescription);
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

                    // Update profile info
                    String fullName = "";
                    if (user.getFirstName() != null && user.getLastName() != null) {
                        fullName = user.getFirstName() + " " + user.getLastName();
                    } else if (user.getFirstName() != null) {
                        fullName = user.getFirstName();
                    } else {
                        fullName = "Name not set";
                    }
                    textName.setText(fullName);

                    textGender.setText(user.getGender() != null ? user.getGender() : "Not set");

                    if (user.getLanguages() != null && !user.getLanguages().isEmpty()) {
                        textLanguages.setText(String.join(", ", user.getLanguages()));
                    } else {
                        textLanguages.setText("Not set");
                    }

                    if (user.getEmail() != null) {
                        textEmail.setText(user.getEmail());
                    } else {
                        textEmail.setText("Not set");
                    }

                    if (user.getBirthDate() != null) {
                        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                        textBirthDate.setText(dateFormat.format(user.getBirthDate()));
                    } else {
                        textBirthDate.setText("Not set");
                    }

                    if (user.getBiography() != null && !user.getBiography().isEmpty()) {
                        textDescription.setText(user.getBiography());
                    } else {
                        textDescription.setText("No description");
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
                } else {
                    textName.setText("Error loading profile");
                    textGender.setText("Error loading");
                    textLanguages.setText("Error loading");
                    textEmail.setText("Error loading");
                    textBirthDate.setText("Error loading");
                    textDescription.setText("Error loading");
                }
            });
        } else {
            textName.setText("Not available");
            textGender.setText("Not available");
            textLanguages.setText("Not available");
            textEmail.setText("Not available");
            textBirthDate.setText("Not available");
            textDescription.setText("Not available");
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
            startActivity(intent);
            finish();
        });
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
