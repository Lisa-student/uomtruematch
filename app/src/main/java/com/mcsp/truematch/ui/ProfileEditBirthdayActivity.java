package com.mcsp.truematch.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ProfileEditBirthdayActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private TextView textSelectedDate;
    private Button btnSelectDate;
    private Button btnSave;
    private String userId;
    private Date selectedDate;
    private SimpleDateFormat dateFormat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit_birthday);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());
        dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        textSelectedDate = findViewById(R.id.textSelectedDate);
        btnSelectDate = findViewById(R.id.btnSelectDate);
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

        // Select date button
        btnSelectDate.setOnClickListener(v -> showDatePicker());

        // Save button
        btnSave.setOnClickListener(v -> saveBirthdayChanges());
    }

    private void loadUserData() {
        userRepository.getUser(userId).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                UserDto user = task.getResult();

                if (user.getBirthDate() != null) {
                    selectedDate = user.getBirthDate();
                    textSelectedDate.setText(dateFormat.format(selectedDate));
                } else {
                    textSelectedDate.setText("No date selected");
                }
            } else {
                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();

        // If there's already a selected date, use it
        if (selectedDate != null) {
            calendar.setTime(selectedDate);
        } else {
            // Default to 18 years ago
            calendar.add(Calendar.YEAR, -18);
        }

        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    Calendar selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0);
                    selectedCalendar.set(Calendar.MILLISECOND, 0);

                    selectedDate = selectedCalendar.getTime();
                    textSelectedDate.setText(dateFormat.format(selectedDate));
                },
                year,
                month,
                day
        );

        // Set max date to today (can't be born in the future)
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());

        // Set min date to 120 years ago
        Calendar minDate = Calendar.getInstance();
        minDate.add(Calendar.YEAR, -120);
        datePickerDialog.getDatePicker().setMinDate(minDate.getTimeInMillis());

        datePickerDialog.show();
    }

    private void saveBirthdayChanges() {
        if (selectedDate == null) {
            Toast.makeText(this, "Please select a date", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate age (must be at least 18)
        Calendar birthCalendar = Calendar.getInstance();
        birthCalendar.setTime(selectedDate);

        Calendar today = Calendar.getInstance();
        int age = today.get(Calendar.YEAR) - birthCalendar.get(Calendar.YEAR);

        if (today.get(Calendar.DAY_OF_YEAR) < birthCalendar.get(Calendar.DAY_OF_YEAR)) {
            age--;
        }

        if (age < 18) {
            Toast.makeText(this, "You must be at least 18 years old", Toast.LENGTH_SHORT).show();
            return;
        }

        // Disable button to prevent double clicks
        btnSave.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("birthDate", selectedDate);

        userRepository.updateUser(userId, updates).addOnCompleteListener(task -> {
            btnSave.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(this, "Birthday updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update birthday", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
