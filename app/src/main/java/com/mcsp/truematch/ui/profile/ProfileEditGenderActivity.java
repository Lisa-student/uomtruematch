package com.mcsp.truematch.ui.profile;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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

public class ProfileEditGenderActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private RadioGroup radioGroupGender;
    private RadioButton radioMale;
    private RadioButton radioFemale;
    private RadioButton radioOther;
    private Button btnSave;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit_gender);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        radioGroupGender = findViewById(R.id.radioGroupGender);
        radioMale = findViewById(R.id.radioMale);
        radioFemale = findViewById(R.id.radioFemale);
        radioOther = findViewById(R.id.radioOther);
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
        btnSave.setOnClickListener(v -> saveGenderChanges());
    }

    private void loadUserData() {
        userRepository.getUser(userId).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                UserDto user = task.getResult();

                if (user.getGender() != null) {
                    String gender = user.getGender().toLowerCase();
                    switch (gender) {
                        case "male":
                            radioMale.setChecked(true);
                            break;
                        case "female":
                            radioFemale.setChecked(true);
                            break;
                        case "other":
                            radioOther.setChecked(true);
                            break;
                    }
                }
            } else {
                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveGenderChanges() {
        int selectedId = radioGroupGender.getCheckedRadioButtonId();

        if (selectedId == -1) {
            Toast.makeText(this, "Please select a gender", Toast.LENGTH_SHORT).show();
            return;
        }

        String gender = "";
        if (selectedId == R.id.radioMale) {
            gender = "Male";
        } else if (selectedId == R.id.radioFemale) {
            gender = "Female";
        } else if (selectedId == R.id.radioOther) {
            gender = "Other";
        }

        // Disable button to prevent double clicks
        btnSave.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("gender", gender);

        userRepository.updateUser(userId, updates).addOnCompleteListener(task -> {
            btnSave.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(this, "Gender updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update gender", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
