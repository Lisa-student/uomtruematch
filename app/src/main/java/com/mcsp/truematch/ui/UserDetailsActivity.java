package com.mcsp.truematch.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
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

public class UserDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "extra_user_id";
    private AuthRepository authRepository;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        TextView userIdTextView = findViewById(R.id.textUserId);
        TextView userEmailTextView = findViewById(R.id.textUserEmail);
        TextView firstNameTextView = findViewById(R.id.textFirstName);
        TextView lastNameTextView = findViewById(R.id.textLastName);
        TextView genderTextView = findViewById(R.id.textGender);
        TextView birthDateTextView = findViewById(R.id.textBirthDate);
        TextView languagesTextView = findViewById(R.id.textLanguages);
        TextView biographyTextView = findViewById(R.id.textBiography);
        Button btnLogout = findViewById(R.id.btnLogout);

        FirebaseUser currentUser = authRepository.getCurrentUser();

        if (currentUser != null) {
            String userId = currentUser.getUid();
            userIdTextView.setText("User ID: " + userId);
            
            userRepository.getUser(userId).addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    UserDto user = task.getResult();
                    userEmailTextView.setText("Email: " + (user.getEmail() != null ? user.getEmail() : "Not available"));
                    firstNameTextView.setText("First Name: " + (user.getFirstName() != null ? user.getFirstName() : "Not set"));
                    lastNameTextView.setText("Last Name: " + (user.getLastName() != null ? user.getLastName() : "Not set"));
                    genderTextView.setText("Gender: " + (user.getGender() != null ? user.getGender() : "Not set"));
                    
                    if (user.getBirthDate() != null) {
                        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
                        birthDateTextView.setText("Birth Date: " + dateFormat.format(user.getBirthDate()));
                    } else {
                        birthDateTextView.setText("Birth Date: Not set");
                    }
                    
                    if (user.getLanguages() != null && !user.getLanguages().isEmpty()) {
                        languagesTextView.setText("Languages: " + String.join(", ", user.getLanguages()));
                    } else {
                        languagesTextView.setText("Languages: Not set");
                    }
                    
                    biographyTextView.setText("Biography: " + (user.getBiography() != null ? user.getBiography() : "Not set"));
                } else {
                    userEmailTextView.setText("Email: Error loading user data");
                    firstNameTextView.setText("First Name: Error loading");
                    lastNameTextView.setText("Last Name: Error loading");
                    genderTextView.setText("Gender: Error loading");
                    birthDateTextView.setText("Birth Date: Error loading");
                    languagesTextView.setText("Languages: Error loading");
                    biographyTextView.setText("Biography: Error loading");
                }
            });
        } else {
            userIdTextView.setText("User ID: Not available");
            userEmailTextView.setText("Email: Not available");
            firstNameTextView.setText("First Name: Not available");
            lastNameTextView.setText("Last Name: Not available");
            genderTextView.setText("Gender: Not available");
            birthDateTextView.setText("Birth Date: Not available");
            languagesTextView.setText("Languages: Not available");
            biographyTextView.setText("Biography: Not available");
        }

        btnLogout.setOnClickListener(v -> {
            authRepository.logout();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}