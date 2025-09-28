package com.mcsp.truematch.ui.discovery;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.chats.ChatListActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class DiscoveryActivity extends AppCompatActivity {

    private static final String TAG = "DiscoveryActivity";

    private CircleImageView profileImage;
    private TextView textName;
    private TextView textDescription;
    private RecyclerView tagsRecyclerView;
    private ImageButton btnPrevious, btnNext;
    private FloatingActionButton fabLike;
    private BottomNavigationView bottomNavigation;

    private UserRepository userRepository;
    private FirebaseAuth auth;
    private final List<UserDto> userList = new ArrayList<>();
    private int currentUserIndex = 0;
    private TagsAdapter tagsAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discovery);

        initViews();
        setupRepositories();
        setupBottomNavigation();
        setupClickListeners();
        loadUsers();
    }

    private void initViews() {
        profileImage = findViewById(R.id.profileImage);
        textName = findViewById(R.id.textName);
        textDescription = findViewById(R.id.textDescription);
        tagsRecyclerView = findViewById(R.id.tagsRecyclerView);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnNext = findViewById(R.id.btnNext);
        fabLike = findViewById(R.id.fabLike);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        tagsAdapter = new TagsAdapter();
        tagsRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        tagsRecyclerView.setAdapter(tagsAdapter);
    }

    private void setupRepositories() {
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());
        auth = FirebaseAuth.getInstance();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dates) {
                Toast.makeText(this, "Dates feature coming soon", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.nav_likes) {
                Toast.makeText(this, "Likes feature coming soon", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.nav_discovery) {
                return true;
            } else if (id == R.id.nav_chats) {
                startActivity(new Intent(this, ChatListActivity.class));
                return true;
            } else if (id == R.id.nav_profile) {
                FirebaseUser currentUser = auth.getCurrentUser();
                if (currentUser != null) {
                    startActivity(new Intent(this, UserDetailsActivity.class)
                            .putExtra(UserDetailsActivity.EXTRA_USER_ID, currentUser.getUid()));
                }
                return true;
            }
            return false;
        });
        bottomNavigation.setSelectedItemId(R.id.nav_discovery);
    }

    private void setupClickListeners() {
        btnPrevious.setOnClickListener(v -> {
            if (currentUserIndex > 0) {
                currentUserIndex--;
                displayCurrentUser();
            } else {
                Toast.makeText(this, "This is the first user", Toast.LENGTH_SHORT).show();
            }
        });

        btnNext.setOnClickListener(v -> {
            if (currentUserIndex < userList.size() - 1) {
                currentUserIndex++;
                displayCurrentUser();
            } else {
                Toast.makeText(this, "No more users", Toast.LENGTH_SHORT).show();
            }
        });

        profileImage.setOnClickListener(v -> {
            if (!userList.isEmpty() && currentUserIndex < userList.size()) {
                UserDto currentUser = userList.get(currentUserIndex);
                startActivity(new Intent(this, UserDetailsActivity.class)
                        .putExtra(UserDetailsActivity.EXTRA_USER_ID, currentUser.getUserID()));
            }
        });

        fabLike.setOnClickListener(v -> {
            if (!userList.isEmpty() && currentUserIndex < userList.size()) {
                likeCurrentUser();
            }
        });
    }

    private void loadUsers() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            return;
        }
        String currentUserId = currentUser.getUid();

        FirebaseFirestore.getInstance().collection("users")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    userList.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        UserDto user = document.toObject(UserDto.class);
                        if (user.getUserID() != null && !user.getUserID().equals(currentUserId)) {
                            userList.add(user);
                        }
                    }
                    if (!userList.isEmpty()) {
                        currentUserIndex = 0;
                        displayCurrentUser();
                    } else {
                        Toast.makeText(this, "No users found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading users", e);
                    Toast.makeText(this, "Error loading users: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void displayCurrentUser() {
        if (userList.isEmpty() || currentUserIndex >= userList.size()) {
            return;
        }
        UserDto user = userList.get(currentUserIndex);

        // 姓名 + 年龄
        String displayName = !TextUtils.isEmpty(user.getFirstName()) ? user.getFirstName() : "Unknown";
        if (!TextUtils.isEmpty(user.getLastName())) {
            displayName += " " + user.getLastName();
        }

        String ageText = "";
        Date bd = getBirthDate(user.getBirthDate());
        if (bd != null) {
            ageText = ", " + calculateAge(bd);
        }
        textName.setText(displayName + ageText);

        // 描述
        if (!TextUtils.isEmpty(user.getBiography())) {
            textDescription.setText(user.getBiography());
            textDescription.setVisibility(View.VISIBLE);
        } else {
            textDescription.setVisibility(View.GONE);
        }

        // 语言标签
        if (user.getLanguages() != null && !user.getLanguages().isEmpty()) {
            tagsAdapter.setTags(user.getLanguages());
            tagsRecyclerView.setVisibility(View.VISIBLE);
        } else {
            tagsRecyclerView.setVisibility(View.GONE);
        }

        // 头像：用 Glide 加载 Base64
        if (!TextUtils.isEmpty(user.getProfilePictureBase64())) {
            String base64DataUri = "data:image/jpeg;base64," + user.getProfilePictureBase64();
            Glide.with(this)
                    .load(base64DataUri)
                    .placeholder(R.drawable.ic_profile_placeholder)
                    .error(R.drawable.ic_profile_placeholder)
                    .into(profileImage);
        } else {
            profileImage.setImageResource(R.drawable.ic_profile_placeholder);
        }

        btnPrevious.setEnabled(currentUserIndex > 0);
        btnNext.setEnabled(currentUserIndex < userList.size() - 1);
    }

    private Date getBirthDate(Object raw) {
        if (raw instanceof Date) return (Date) raw;
        if (raw instanceof Timestamp) return ((Timestamp) raw).toDate();
        return null;
    }

    private int calculateAge(Date birthDate) {
        Calendar birth = Calendar.getInstance();
        birth.setTime(birthDate);
        Calendar now = Calendar.getInstance();
        int age = now.get(Calendar.YEAR) - birth.get(Calendar.YEAR);
        if (now.get(Calendar.DAY_OF_YEAR) < birth.get(Calendar.DAY_OF_YEAR)) age--;
        return age;
    }

    private void likeCurrentUser() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null || userList.isEmpty() || currentUserIndex >= userList.size()) {
            return;
        }
        UserDto likedUser = userList.get(currentUserIndex);
        String currentUserId = currentUser.getUid();
        String likedUserId = likedUser.getUserID();

        Map<String, Object> likeData = new HashMap<>();
        likeData.put("likerId", currentUserId);
        likeData.put("likedUserId", likedUserId);
        likeData.put("timestamp", new Date());

        FirebaseFirestore.getInstance().collection("likes")
                .add(likeData)
                .addOnSuccessListener(doc -> {
                    Toast.makeText(this, "Liked " + likedUser.getFirstName() + " ❤️", Toast.LENGTH_SHORT).show();
                    checkForMatch(currentUserId, likedUserId);
                    if (currentUserIndex < userList.size() - 1) {
                        currentUserIndex++;
                        displayCurrentUser();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving like", e);
                    Toast.makeText(this, "Error saving like", Toast.LENGTH_SHORT).show();
                });
    }

    private void checkForMatch(String userId1, String userId2) {
        FirebaseFirestore.getInstance().collection("likes")
                .whereEqualTo("likerId", userId2)
                .whereEqualTo("likedUserId", userId1)
                .get()
                .addOnSuccessListener(snaps -> {
                    if (!snaps.isEmpty()) {
                        createMatch(userId1, userId2);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error checking for match", e));
    }

    private void createMatch(String userId1, String userId2) {
        Map<String, Object> matchData = new HashMap<>();
        List<String> participants = new ArrayList<>();
        participants.add(userId1);
        participants.add(userId2);
        matchData.put("participants", participants);
        matchData.put("timestamp", new Date());
        matchData.put("isActive", true);

        FirebaseFirestore.getInstance().collection("matches")
                .add(matchData)
                .addOnSuccessListener(doc -> {
                    Toast.makeText(this, "🎉 It's a Match! You can now chat!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error creating match", e));
    }
}
