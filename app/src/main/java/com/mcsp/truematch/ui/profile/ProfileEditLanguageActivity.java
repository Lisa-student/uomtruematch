package com.mcsp.truematch.ui.profile;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.Language;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseAuthDataSource;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.AuthRepository;
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.auth.LanguageAdapter;
import com.mcsp.truematch.util.LanguagesHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProfileEditLanguageActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private UserRepository userRepository;
    private RecyclerView recyclerView;
    private LanguageAdapter adapter;
    private SearchView searchView;
    private Button btnSave;
    private String userId;
    private List<Language> allLanguages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_edit_language);

        authRepository = new AuthRepository(new FirebaseAuthDataSource());
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        // Initialize languages list
        allLanguages = LanguagesHelper.getAllLanguages();

        // UI Elements
        ImageButton btnBack = findViewById(R.id.btnBack);
        recyclerView = findViewById(R.id.recyclerViewLanguages);
        searchView = findViewById(R.id.searchView);
        btnSave = findViewById(R.id.btnSave);

        // Set up RecyclerView
        adapter = new LanguageAdapter(allLanguages);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Set up SearchView
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                adapter.filter(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                adapter.filter(newText);
                return true;
            }
        });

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
        btnSave.setOnClickListener(v -> saveLanguageChanges());
    }

    private void loadUserData() {
        userRepository.getUser(userId).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                UserDto user = task.getResult();

                if (user.getLanguages() != null && !user.getLanguages().isEmpty()) {
                    List<String> savedLanguages = user.getLanguages();

                    // Mark languages as selected
                    for (Language language : allLanguages) {
                        for (String savedLang : savedLanguages) {
                            if (language.getName().equalsIgnoreCase(savedLang)) {
                                language.setSelected(true);
                                break;
                            }
                        }
                    }

                    // Notify adapter to refresh
                    adapter.notifyDataSetChanged();
                }
            } else {
                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveLanguageChanges() {
        List<Language> selectedLanguageObjects = adapter.getSelectedLanguages();

        if (selectedLanguageObjects.isEmpty()) {
            Toast.makeText(this, "Please select at least one language", Toast.LENGTH_SHORT).show();
            return;
        }

        // Convert Language objects to language names
        List<String> selectedLanguages = new ArrayList<>();
        for (Language language : selectedLanguageObjects) {
            selectedLanguages.add(language.getName());
        }

        // Disable button to prevent double clicks
        btnSave.setEnabled(false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("languages", selectedLanguages);

        userRepository.updateUser(userId, updates).addOnCompleteListener(task -> {
            btnSave.setEnabled(true);

            if (task.isSuccessful()) {
                Toast.makeText(this, "Languages updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update languages", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
