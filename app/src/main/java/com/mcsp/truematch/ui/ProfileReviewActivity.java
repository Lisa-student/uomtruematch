package com.mcsp.truematch.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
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
import com.mcsp.truematch.ui.auth.LoginActivity;

import java.text.SimpleDateFormat;
import java.util.Locale;

import androidx.activity.OnBackPressedCallback;


public class ProfileReviewActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "extra_user_id";
    private AuthRepository authRepository;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_review);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { finish(); }
        });
        ImageView profileImage = findViewById(R.id.profileImage);
        ImageView uploadButton = findViewById(R.id.uploadButton);
        TextView textName = findViewById(R.id.textName);
        TextView textGender = findViewById(R.id.textGender);
        TextView textLanguages = findViewById(R.id.textLanguages);
        TextView textEmail = findViewById(R.id.textEmail);
        TextView textBirthDate = findViewById(R.id.textBirthDate);
        EditText editDescription = findViewById(R.id.editDescription);

        FirebaseUser currentUser = authRepository.getCurrentUser();

        // Load user data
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

                    // Set email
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

                    // Set form field data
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
                            // If decoding fails, keep the default image
                            e.printStackTrace();
                        }
                    }

                    // Set interests and looking for fields if available
                    // These might be new fields, so handle gracefully
                    // editInterest.setText(user.getInterests());
                    // editLookingFor.setText(user.getLookingFor());

                } else {
                    // Handle error case
                    textName.setText("Error loading");
                    textGender.setText("Error loading");
                    textLanguages.setText("Error loading");
                    textEmail.setText("Error loading");
                    textBirthDate.setText("Error loading");
                }
            });
        } else {
            // Handle no user case
            textName.setText("Not available");
            textGender.setText("Not available");
            textLanguages.setText("Not available");
            textEmail.setText("Not available");
            textBirthDate.setText("Not available");
        }

        // Set up click listeners
        btnBack.setOnClickListener(v -> finish());

        uploadButton.setOnClickListener(v -> {
            // TODO: Implement photo upload functionality
            // This could open gallery/camera picker
        });
    }

}
// sample user
//Luke Harris (male)
//Email: luke@mail.com
//PW: luke1234

//Mia Patel (female)
//Email: mia@mail.com
//PW: mia12345

//Jack Nguyen (male)
//Email: jack@mail.com
//PW: jack1234

//Chloe Martin (female)
//Email: chloe@mail.com
//PW: chloe123

//Ethan Walker (male)
//EmAail: ethan@mail.com
//PW: ethan123

//Olivia Papadopoulos (female)
//Email: olivia@mail.com
//PW: olivia12