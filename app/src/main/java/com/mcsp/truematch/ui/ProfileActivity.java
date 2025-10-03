package com.mcsp.truematch.ui;

import android.content.Intent;
import android.os.Bundle;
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

import de.hdodenhof.circleimageview.CircleImageView;
import androidx.activity.OnBackPressedCallback;

public class ProfileActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "extra_user_id";
    private AuthRepository authRepository;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        // （可选）系统返回手势同样 finish
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { finish(); }
        });
        CircleImageView profileImage = findViewById(R.id.profileImage);
        ImageView uploadButton = findViewById(R.id.uploadButton);
        TextView textName = findViewById(R.id.textName);
        TextView textGender = findViewById(R.id.textGender);
        TextView textLanguages = findViewById(R.id.textLanguages);
        TextView textEthnicity = findViewById(R.id.textEthnicity);
        TextView textPhone = findViewById(R.id.textPhone);
        TextView textBirthDate = findViewById(R.id.textBirthDate);
        EditText editDescription = findViewById(R.id.editDescription);
        EditText editInterest = findViewById(R.id.editInterest);
        EditText editLookingFor = findViewById(R.id.editLookingFor);
        Button btnLogout = findViewById(R.id.btnLogout);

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

                    // Set placeholder text for fields not in UserDto yet
                    textEthnicity.setText("add Ethnicity");
                    textEthnicity.setTextColor(getResources().getColor(android.R.color.darker_gray));

                    textPhone.setText("add Phone Number");
                    textPhone.setTextColor(getResources().getColor(android.R.color.darker_gray));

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

                    // Set interests and looking for fields if available
                    // These might be new fields, so handle gracefully
                    // editInterest.setText(user.getInterests());
                    // editLookingFor.setText(user.getLookingFor());

                } else {
                    // Handle error case
                    textName.setText("Error loading");
                    textGender.setText("Error loading");
                    textLanguages.setText("Error loading");
                    textEthnicity.setText("Error loading");
                    textPhone.setText("Error loading");
                    textBirthDate.setText("Error loading");
                }
            });
        } else {
            // Handle no user case
            textName.setText("Not available");
            textGender.setText("Not available");
            textLanguages.setText("Not available");
            textEthnicity.setText("Not available");
            textPhone.setText("Not available");
            textBirthDate.setText("Not available");
        }

        // Set up click listeners
        btnBack.setOnClickListener(v -> finish());

        uploadButton.setOnClickListener(v -> {
            // TODO: Implement photo upload functionality
            // This could open gallery/camera picker
        });

        btnLogout.setOnClickListener(v -> {
            authRepository.logout();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

    }

}
// sample user
// k.cleres@icloud.com
// poppers1234