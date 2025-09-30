package com.mcsp.truematch.ui.chats;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.SessionManager;

import java.util.ArrayList;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;

import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;
// import com.mcsp.truematch.ui.profile.ProfileActivity; // 若存在再解开

import java.util.Collections;
import java.util.List;


public class ChatListActivity extends AppCompatActivity {

    private ChatListAdapter adapter;
    private ChatRepository chatRepository;
    private String currentUserId;
    // 顶部 Like list 相关
    private RecyclerView rvLikeList;
    private LikeListAdapter likeAdapter;
    private ListenerRegistration likeReg; // 记得 onDestroy 里 remove()

    private FirebaseFirestore db;
    private FirebaseUser me;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_chat_list);
        Toast.makeText(this, "ChatList onCreate()", Toast.LENGTH_SHORT).show();

        setContentView(R.layout.activity_chat_list);

        db = FirebaseFirestore.getInstance();
        me = FirebaseAuth.getInstance().getCurrentUser();

        rvLikeList = findViewById(R.id.rvLikeList);
        rvLikeList.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        likeAdapter = new LikeListAdapter(user -> {
            // 点击头像要做什么由你决定：
            // 1) 打开聊天
            // Intent it = new Intent(this, ChatActivity.class);
            // it.putExtra("peerId", user.getUid());
            // startActivity(it);

            // 2) 或者打开资料页
            // Intent it = new Intent(this, UserDetailsActivity.class);
            // it.putExtra(UserDetailsActivity.EXTRA_USER_ID, user.getUid());
            // startActivity(it);
        });
        rvLikeList.setAdapter(likeAdapter);

        // 监听 Like list 数据
        listenMyLikes();

        // 如果你想在聊天列表页也放底栏（推荐一致性）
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

    private String getOtherUserId(java.util.List<String> participants) {
        for (String id : participants) {
            if (!id.equals(currentUserId)) return id;
        }
        return "";
    }

    // 顶部 Like list 监听（展示“我喜欢的人”）
    private void listenMyLikes() {
        if (me == null) return;

        // 避免重复注册监听
        if (likeReg != null) {
            likeReg.remove();
            likeReg = null;
        }

        likeReg = db.collection("likes")
                .whereEqualTo("likerId", me.getUid())
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) {
                        // 这里可选加个日志/Toast
                        return;
                    }

                    // 收集我点赞过的用户 ID（去重）
                    List<String> likedIds = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        String id = d.getString("likedUserId");
                        if (id != null && !likedIds.contains(id)) {
                            likedIds.add(id);
                        }
                    }

                    if (likedIds.isEmpty()) {
                        likeAdapter.submit(Collections.emptyList());
                        return;
                    }

                    // Firestore whereIn 最多 10 个，demo 先取前 10 个
                    List<String> batch = likedIds.size() > 10 ? likedIds.subList(0, 10) : likedIds;

                    // 用 userID 字段查（不是文档 id），匹配你的 UserDto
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


    // 底部导航（本页高亮 Chats；Discovery 能跳转；Profile 可选）
    private void attachBottomNavIfAny() {
        BottomNavigationView nav = findViewById(R.id.bottomNav);
        if (nav == null) return; // 如果布局里没有 bottomNav，直接返回

        nav.setSelectedItemId(R.id.nav_chats); // 当前页高亮

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_discovery) {
                startActivity(new Intent(this, com.mcsp.truematch.ui.discovery.DiscoveryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_chats) {
                // 当前页，什么都不做
                return true;
                // 如果你已有 ProfileActivity，再解开下面代码即可
                // } else if (id == R.id.nav_profile) {
                //     startActivity(new Intent(this, com.mcsp.truematch.ui.profile.ProfileActivity.class));
                //     overridePendingTransition(0, 0);
                //     return true;
            }
            return false;
        });
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (likeReg != null) likeReg.remove();
    }



}
