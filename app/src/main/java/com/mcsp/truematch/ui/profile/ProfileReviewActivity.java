package com.mcsp.truematch.ui.profile;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.UserRepository;

import java.text.SimpleDateFormat;
import java.util.Locale;

import androidx.activity.OnBackPressedCallback;


public class ProfileReviewActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private View logoLoadingOverlay;
    private TextView textName;
    private TextView textGender;
    private TextView textLanguages;
    private TextView textEmail;
    private TextView textBirthDate;
    private ImageView profileImage;
    private EditText editDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_review);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        logoLoadingOverlay = findViewById(R.id.logoLoadingOverlay);

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { finish(); }
        });
        profileImage = findViewById(R.id.profileImage);
        ImageView uploadButton = findViewById(R.id.uploadButton);
        LinearLayout nameRow = findViewById(R.id.nameRow);
        LinearLayout genderRow = findViewById(R.id.genderRow);
        LinearLayout emailRow = findViewById(R.id.emailRow);
        LinearLayout languageRow = findViewById(R.id.languageRow);
        LinearLayout birthdayRow = findViewById(R.id.birthdayRow);
        textName = findViewById(R.id.textName);
        textGender = findViewById(R.id.textGender);
        textLanguages = findViewById(R.id.textLanguages);
        textEmail = findViewById(R.id.textEmail);
        textBirthDate = findViewById(R.id.textBirthDate);
        editDescription = findViewById(R.id.editDescription);

        // Set up click listeners
        btnBack.setOnClickListener(v -> finish());

        // Upload button click listener to open ProfileEditPhotoActivity
        uploadButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditPhotoActivity.class);
            startActivity(intent);
        });

        // Profile image click listener to open ProfileEditPhotoActivity
        profileImage.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditPhotoActivity.class);
            startActivity(intent);
        });

        // Name row click listener to open ProfileEditNameActivity
        nameRow.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditNameActivity.class);
            startActivity(intent);
        });

        // Gender row click listener to open ProfileEditGenderActivity
        genderRow.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditGenderActivity.class);
            startActivity(intent);
        });

        // Email row click listener to open ProfileEditEmailActivity
        emailRow.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditEmailActivity.class);
            startActivity(intent);
        });

        // Language row click listener to open ProfileEditLanguageActivity
        languageRow.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditLanguageActivity.class);
            startActivity(intent);
        });

        // Birthday row click listener to open ProfileEditBirthdayActivity
        birthdayRow.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditBirthdayActivity.class);
            startActivity(intent);
        });

        // Description field click listener to open ProfileEditDescriptionActivity
        editDescription.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileReviewActivity.this, ProfileEditDescriptionActivity.class);
            startActivity(intent);
        });

        loadUserData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload user data when returning from edit screen
        loadUserData();
    }

    private void loadUserData() {
        showLogoLoading(true);
        FirebaseUser currentUser = authRepository.getCurrentUser();
        if (currentUser != null) {
            String userId = currentUser.getUid();

            userRepository.getUser(userId).addOnCompleteListener(task -> {
                showLogoLoading(false);

                if (task.isSuccessful() && task.getResult() != null) {
                    UserDto user = task.getResult();

                    // Update profile info
                    String fullName;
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

                    // Set biography/description
                    if (user.getBiography() != null) {
                        editDescription.setText(user.getBiography());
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
                    showLogoLoading(false);
                    textName.setText("Error loading");
                    textGender.setText("Error loading");
                    textLanguages.setText("Error loading");
                    textEmail.setText("Error loading");
                    textBirthDate.setText("Error loading");
                }
            });
        } else {
            textName.setText("Not available");
            textGender.setText("Not available");
            textLanguages.setText("Not available");
            textEmail.setText("Not available");
            textBirthDate.setText("Not available");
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

}