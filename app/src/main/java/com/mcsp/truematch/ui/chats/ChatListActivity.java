package com.mcsp.truematch.ui.chats;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.ui.ProfileActivity;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChatListActivity extends AppCompatActivity {

    private ChatListAdapter adapter;
    private ChatRepository chatRepository;
    private String currentUserId;

    private RecyclerView rvLikeList;
    private LikeListAdapter likeAdapter;
    private ListenerRegistration likeReg;

    private FirebaseFirestore db;
    private FirebaseUser me;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_chat_list);

        db = FirebaseFirestore.getInstance();
        me = FirebaseAuth.getInstance().getCurrentUser();

        rvLikeList = findViewById(R.id.rvLikeList);
        rvLikeList.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        likeAdapter = new LikeListAdapter(user -> {
            // 这里按需处理点击“被我点赞的人”的头像
        });
        rvLikeList.setAdapter(likeAdapter);

        listenMyLikes();
        attachBottomNavIfAny();

        currentUserId = SessionManager.getLoggedInUser().getUid();

        RecyclerView recycler = findViewById(R.id.rvThreads);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChatListAdapter(new ArrayList<>(), thread -> {
            String otherUserId = getOtherUserId(thread.getParticipants());
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra("receiverId", otherUserId);
            startActivity(intent);
        });
        recycler.setAdapter(adapter);

        chatRepository = new ChatRepository();
        chatRepository.listenForChatThreads(currentUserId, (threads, e) -> {
            adapter.setThreads(threads);
        });
    }

    private String getOtherUserId(List<String> participants) {
        for (String id : participants) if (!id.equals(currentUserId)) return id;
        return "";
    }

    private void listenMyLikes() {
        if (me == null) return;

        if (likeReg != null) {
            likeReg.remove();
            likeReg = null;
        }

        likeReg = db.collection("likes")
                .whereEqualTo("likerId", me.getUid())
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;

                    List<String> likedIds = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String id = d.getString("likedUserId");
                        if (id != null && !likedIds.contains(id)) likedIds.add(id);
                    }

                    if (likedIds.isEmpty()) {
                        likeAdapter.submit(Collections.emptyList());
                        return;
                    }

                    List<String> batch = likedIds.size() > 10 ? likedIds.subList(0, 10) : likedIds;
                    db.collection("users")
                            .whereIn("userID", batch)
                            .get()
                            .addOnSuccessListener(q -> {
                                List<UserDto> users = new ArrayList<>();
                                for (DocumentSnapshot u : q) {
                                    UserDto dto = u.toObject(UserDto.class);
                                    if (dto != null) users.add(dto);
                                }
                                likeAdapter.submit(users);
                            });
                });
    }

    private void attachBottomNavIfAny() {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        if (nav == null) return;

        nav.setSelectedItemId(R.id.nav_chats);

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_discovery) {
                startActivity(new Intent(this, DiscoveryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_chats) {
                return true; // 当前页
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_dates || id == R.id.nav_likes) {
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        // 防止重复点击重新启动当前页
        nav.setOnItemReselectedListener(item -> { /* no-op */ });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (likeReg != null) likeReg.remove();
    }
}