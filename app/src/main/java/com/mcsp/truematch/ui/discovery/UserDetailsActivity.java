package com.mcsp.truematch.ui.discovery;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.ui.discovery.TagsAdapter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;

import de.hdodenhof.circleimageview.CircleImageView;

public class UserDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "user_id";
    private static final String TAG = "UserDetailsActivity";

    private CircleImageView profileImage;
    private TextView textName;
    private TextView textDescription;
    private RecyclerView tagsRecyclerView;
    private TagsAdapter tagsAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        profileImage = findViewById(R.id.profileImage);
        textName = findViewById(R.id.textName);
        textDescription = findViewById(R.id.textDescription);
        tagsRecyclerView = findViewById(R.id.tagsRecyclerView);

        tagsAdapter = new TagsAdapter();
        tagsRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        tagsRecyclerView.setAdapter(tagsAdapter);

        String userId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (TextUtils.isEmpty(userId)) {
            Toast.makeText(this, "No user id provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadUser(userId);
    }

    private void loadUser(String userId) {
        FirebaseFirestore.getInstance().collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(this::bindUser)
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading user", e);
                    Toast.makeText(this, "Error loading user", Toast.LENGTH_SHORT).show();
                });
    }

    private void bindUser(DocumentSnapshot doc) {
        if (!doc.exists()) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        UserDto user = doc.toObject(UserDto.class);
        if (user == null) return;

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
        } else {
            textDescription.setText("No description available.");
        }

        // 标签
        if (user.getLanguages() != null && !user.getLanguages().isEmpty()) {
            tagsAdapter.setTags(user.getLanguages());
            tagsRecyclerView.setVisibility(RecyclerView.VISIBLE);
        } else {
            tagsAdapter.setTags(new ArrayList<>());
            tagsRecyclerView.setVisibility(RecyclerView.GONE);
        }

        // 头像（Glide + Base64）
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
}
