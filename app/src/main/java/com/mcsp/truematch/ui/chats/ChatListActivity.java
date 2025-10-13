package com.mcsp.truematch.ui.chats;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.Timestamp;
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
import com.mcsp.truematch.ui.likes.LikeListActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

        // 顶部 Like 横向列表
        rvLikeList = findViewById(R.id.rvLikeList);
        rvLikeList.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        // ✅ 点击头像：若已存在聊天线程则直进；否则先创建再进
        likeAdapter = new LikeListAdapter(user -> openOrCreateThreadAndChat(user.getUserID()));
        rvLikeList.setAdapter(likeAdapter);

        listenMyLikes();
        attachBottomNavIfAny();

        currentUserId = SessionManager.getLoggedInUser().getUid();

        // 下方聊天线程列表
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

    // —— 关键方法：打开或创建线程后进入聊天 ——
    private void openOrCreateThreadAndChat(String otherUid) {
        if (me == null || otherUid == null || otherUid.isEmpty()) {
            Toast.makeText(this, "Invalid user", Toast.LENGTH_SHORT).show();
            return;
        }
        String myUid = me.getUid();

        // 先找是否已有线程（包含我）
        db.collection("chats")
                .whereArrayContains("participants", myUid)
                .get()
                .addOnSuccessListener(snaps -> {
                    String existingId = null;
                    for (DocumentSnapshot d : snaps) {
                        List<String> ps = (List<String>) d.get("participants");
                        if (ps != null && ps.contains(otherUid)) {
                            existingId = d.getId();
                            break;
                        }
                    }

                    if (existingId != null) {
                        // 已有线程，直接进入聊天页
                        goChat(otherUid);
                    } else {
                        // 没有则创建一个简单线程（后端不能改时，最小可用模型）
                        Map<String, Object> thread = new HashMap<>();
                        thread.put("participants", Arrays.asList(myUid, otherUid));
                        thread.put("lastMessage", "");
                        thread.put("lastTimestamp", Timestamp.now());
                        thread.put("unreadBy", otherUid); // 默认对方未读

                        db.collection("chats")
                                .add(thread)
                                .addOnSuccessListener(doc -> goChat(otherUid))
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Create chat failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Open chat failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void goChat(String otherUid) {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra("receiverId", otherUid);
        startActivity(i);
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
            } else if (id == R.id.nav_likes) {
                // ✅ 跳转到你刚实现的 LikeListActivity
                startActivity(new Intent(this, LikeListActivity.class));
                overridePendingTransition(0, 0);
                return true;

            } else if (id == R.id.nav_dates ) {
                Toast.makeText(this, "Coming soon", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        nav.setOnItemReselectedListener(item -> { /* no-op */ });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (likeReg != null) likeReg.remove();
    }
}