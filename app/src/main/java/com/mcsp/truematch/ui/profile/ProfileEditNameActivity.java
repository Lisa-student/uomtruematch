package com.mcsp.truematch.ui.profile;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.UserRepository;

import java.util.HashMap;
import java.util.Map;

public class ProfileEditNameActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private EditText editFirstName;
    private EditText editLastName;
    private Button btnSave;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit_name);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        editFirstName = findViewById(R.id.editFirstName);
        editLastName = findViewById(R.id.editLastName);
        btnSave = findViewById(R.id.btnSave);

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Load current user data
        FirebaseUser currentUser = authRepository.getCurrentUser();
        if (currentUser != null) {
            userId = currentUser.getUid();
            loadUserData();
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
        }

        // Save button
        btnSave.setOnClickListener(v -> saveNameChanges());
    }

    private void loadUserData() {
        userRepository.getUser(userId).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                UserDto user = task.getResult();

                if (user.getFirstName() != null) {
                    editFirstName.setText(user.getFirstName());
                }

                if (user.getLastName() != null) {
                    editLastName.setText(user.getLastName());
                }
            } else {
                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveNameChanges() {
        String firstName = editFirstName.getText().toString().trim();
        String lastName = editLastName.getText().toString().trim();

        if (firstName.isEmpty()) {
            Toast.makeText(this, "First name cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        // Disable button to prevent double clicks
        btnSave.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("firstName", firstName);
        updates.put("lastName", lastName);

        userRepository.updateUser(userId, updates).addOnCompleteListener(task -> {
            btnSave.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(this, "Name updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update name", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
