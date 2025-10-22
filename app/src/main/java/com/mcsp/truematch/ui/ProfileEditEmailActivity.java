package com.mcsp.truematch.ui;

import android.os.Bundle;
import android.util.Patterns;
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

public class ProfileEditEmailActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private EditText editEmail;
    private EditText editCurrentPassword;
    private EditText editNewPassword;
    private EditText editConfirmPassword;
    private Button btnSave;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit_email);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        editEmail = findViewById(R.id.editEmail);
        editCurrentPassword = findViewById(R.id.editCurrentPassword);
        editNewPassword = findViewById(R.id.editNewPassword);
        editConfirmPassword = findViewById(R.id.editConfirmPassword);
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
        btnSave.setOnClickListener(v -> saveEmailChanges());
    }

    private void loadUserData() {
        userRepository.getUser(userId).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                UserDto user = task.getResult();

                if (user.getEmail() != null) {
                    editEmail.setText(user.getEmail());
                }
            } else {
                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveEmailChanges() {
        String newEmail = editEmail.getText().toString().trim();
        String currentPassword = editCurrentPassword.getText().toString().trim();
        String newPassword = editNewPassword.getText().toString().trim();
        String confirmPassword = editConfirmPassword.getText().toString().trim();

        // Validate email
        if (newEmail.isEmpty()) {
            Toast.makeText(this, "Email cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
            return;
        }

        // Current password is now always required for security
        if (currentPassword.isEmpty()) {
            Toast.makeText(this, "Please enter your current password to save changes", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if password change is requested
        boolean isPasswordChangeRequested = !newPassword.isEmpty() || !confirmPassword.isEmpty();

        if (isPasswordChangeRequested) {
            // Validate new password fields
            if (newPassword.isEmpty()) {
                Toast.makeText(this, "Please enter a new password", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPassword.length() < 6) {
                Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                Toast.makeText(this, "New passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            if (currentPassword.equals(newPassword)) {
                Toast.makeText(this, "New password must be different from current password", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // Disable button to prevent double clicks
        btnSave.setEnabled(false);

        // Get current user
        FirebaseUser currentUser = authRepository.getCurrentUser();
        if (currentUser == null || currentUser.getEmail() == null) {
            btnSave.setEnabled(true);
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentEmail = currentUser.getEmail();
        boolean isEmailChanged = !currentEmail.equals(newEmail);

        // First, reauthenticate the user (required for email/password changes)
        authRepository.reauthenticateUser(currentEmail, currentPassword)
                .addOnCompleteListener(reauthTask -> {
                    if (reauthTask.isSuccessful()) {
                        // Now proceed with updates
                        if (isEmailChanged) {
                            updateEmailAndPassword(newEmail, isPasswordChangeRequested, newPassword);
                        } else if (isPasswordChangeRequested) {
                            updatePasswordOnly(newPassword);
                        } else {
                            btnSave.setEnabled(true);
                            Toast.makeText(this, "No changes to save", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        btnSave.setEnabled(true);
                        String errorMsg = reauthTask.getException() != null ?
                                reauthTask.getException().getMessage() : "Authentication failed";
                        Toast.makeText(this, "Current password is incorrect: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void updateEmailAndPassword(String newEmail, boolean updatePassword, String newPassword) {
        // Update email in Firebase Auth first
        authRepository.updateEmail(newEmail)
                .addOnCompleteListener(emailTask -> {
                    if (emailTask.isSuccessful()) {
                        // Update email in Firestore
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("email", newEmail);

                        userRepository.updateUser(userId, updates).addOnCompleteListener(firestoreTask -> {
                            if (firestoreTask.isSuccessful()) {
                                if (updatePassword) {
                                    // Also update password
                                    updatePasswordOnly(newPassword);
                                } else {
                                    btnSave.setEnabled(true);
                                    Toast.makeText(this, "Email updated successfully", Toast.LENGTH_SHORT).show();
                                    finish();
                                }
                            } else {
                                btnSave.setEnabled(true);
                                Toast.makeText(this, "Email updated in Firebase Auth but failed to update in database", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } else {
                        btnSave.setEnabled(true);
                        String errorMsg = emailTask.getException() != null ?
                                emailTask.getException().getMessage() : "Unknown error";
                        Toast.makeText(this, "Failed to update email: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void updatePasswordOnly(String newPassword) {
        authRepository.updatePassword(newPassword)
                .addOnCompleteListener(passwordTask -> {
                    btnSave.setEnabled(true);
                    if (passwordTask.isSuccessful()) {
                        Toast.makeText(this, "Password updated successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        String errorMsg = passwordTask.getException() != null ?
                                passwordTask.getException().getMessage() : "Unknown error";
                        Toast.makeText(this, "Failed to update password: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
