package com.mcsp.truematch.ui.likes;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.ui.ProfileActivity;
import com.mcsp.truematch.ui.chats.ChatListActivity;
import com.mcsp.truematch.ui.dates.DateScheduleListActivity;
import com.mcsp.truematch.ui.discovery.DiscoveryActivity;
import com.mcsp.truematch.ui.discovery.UserDetailsActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Like List：
 * - 展示我点赞的人
 * - 互相喜欢显示紫色描边
 * - 左滑只露出“删除”按钮；点击后才删除 Firestore 记录并移除行
 * - 点击进入用户详情
 */
public class LikeListActivity extends AppCompatActivity {

    private static final String TAG = "LikeListActivity";

    private RecyclerView rv;
    private LikedUsersAdapter adapter;

    private BottomNavigationView nav;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String myUid;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_like_list);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        myUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        rv = findViewById(R.id.rvLikeList);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new LikedUsersAdapter(item -> {
            if (item == null || item.user == null || TextUtils.isEmpty(item.user.getUserID())) return;
            Intent it = new Intent(this, UserDetailsActivity.class);
            it.putExtra(UserDetailsActivity.EXTRA_USER_ID, item.user.getUserID());
            startActivity(it);
        }, userId -> {
            // 点击红色删除按钮后才删除
            db.collection("likes")
                    .whereEqualTo("likerId", myUid)
                    .whereEqualTo("likedUserId", userId)
                    .get()
                    .addOnSuccessListener(s -> {
                        for (DocumentSnapshot d : s.getDocuments()) d.getReference().delete();
                        adapter.removeByUserId(userId);
                        Toast.makeText(this, "Removed", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });
        rv.setAdapter(adapter);

        attachSwipeReveal();
        attachBottomNav();
        loadData();
    }

    private void loadData() {
        // 先拿“我喜欢的”
        db.collection("likes")
                .whereEqualTo("likerId", myUid)
                .get()
                .addOnSuccessListener(snap -> {
                    List<String> likedIds = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        String id = d.getString("likedUserId");
                        if (!TextUtils.isEmpty(id) && !id.equals(myUid) && !likedIds.contains(id)) {
                            likedIds.add(id);
                        }
                    }
                    if (likedIds.isEmpty()) {
                        adapter.submit(new ArrayList<>());
                        return;
                    }

                    Collections.shuffle(likedIds, new Random());

                    // 再拿“谁喜欢我”，用于标记互相喜欢
                    db.collection("likes")
                            .whereEqualTo("likedUserId", myUid)
                            .get()
                            .addOnSuccessListener(snap2 -> {
                                Set<String> whoLikesMe = new HashSet<>();
                                for (DocumentSnapshot d2 : snap2) {
                                    String liker = d2.getString("likerId");
                                    if (!TextUtils.isEmpty(liker)) whoLikesMe.add(liker);
                                }
                                fetchUsersInBatches(likedIds, whoLikesMe);
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "load whoLikesMe failed", e);
                                fetchUsersInBatches(likedIds, new HashSet<>());
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "load likedIds failed", e);
                    Toast.makeText(this, "Failed to load like list", Toast.LENGTH_SHORT).show();
                });
    }

    /** Firestore whereIn 一次最多 10 个，做个分页 */
    private void fetchUsersInBatches(List<String> ids, Set<String> whoLikesMe) {
        List<LikedUsersAdapter.Item> result = new ArrayList<>();
        final int PAGE = 10;
        List<String> batch = new ArrayList<>();

        List<List<String>> batches = new ArrayList<>();
        for (int i = 0; i < ids.size(); i += PAGE) {
            int end = Math.min(i + PAGE, ids.size());
            batches.add(new ArrayList<>(ids.subList(i, end)));
        }
        AtomicInteger remaining = new AtomicInteger(batches.size());

        for (int i = 0; i < ids.size(); i++) {
            batch.add(ids.get(i));
            boolean last = (i == ids.size() - 1);
            if (batch.size() == PAGE || last) {
                List<String> commit = new ArrayList<>(batch);
                batch.clear();

                db.collection("users")
                        .whereIn(FieldPath.documentId(), commit)
                        .get()
                        .addOnSuccessListener(q -> {
                            for (DocumentSnapshot u : q.getDocuments()) {
                                UserDto dto = u.toObject(UserDto.class);
                                if (dto == null) dto = new UserDto();
                                dto.setUserID(u.getId());
                                boolean mutual = whoLikesMe.contains(dto.getUserID());
                                result.add(new LikedUsersAdapter.Item(dto, mutual));
                            }
                            adapter.submit(result);
                            if (remaining.decrementAndGet() == 0) {
                                // All batches done → randomise the final list and submit once
                                Collections.shuffle(result, new Random());
                                adapter.submit(new ArrayList<>(result));
                            }
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "fetch users failed", e);
                            if (remaining.decrementAndGet() == 0) {
                                // Even with failures, submit whatever we have (still shuffled)
                                Collections.shuffle(result, new Random());
                                adapter.submit(new ArrayList<>(result));
                            }
                        });
            }
        }
    }

    /** 左滑仅露出删除按钮；不自动删除 */
    private void attachSwipeReveal() {
        final int revealWidthDp = 96; // 与 item_like_row.xml 中删除按钮宽一致

        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) { return false; }

            @Override public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                // 不删除，立即复位
                int pos = viewHolder.getBindingAdapterPosition();
                adapter.notifyItemChanged(pos);
            }

            @Override
            public void onChildDraw(android.graphics.Canvas c, RecyclerView recyclerView,
                                    RecyclerView.ViewHolder viewHolder, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                LikedUsersAdapter.VH vh = (LikedUsersAdapter.VH) viewHolder;
                float clamp = -dp(vh.itemView, revealWidthDp);
                float newX = Math.max(clamp, Math.min(0f, dX)); // 限制最大左滑距离
                vh.contentForeground.setTranslationX(newX);
            }

            @Override
            public void clearView(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);
                LikedUsersAdapter.VH vh = (LikedUsersAdapter.VH) viewHolder;
                float tx = vh.contentForeground.getTranslationX();
                float clamp = -dp(vh.itemView, revealWidthDp);
                // 吸附到展开/收起
                if (tx < clamp / 2f) {
                    vh.contentForeground.animate().translationX(clamp).setDuration(120).start();
                } else {
                    vh.contentForeground.animate().translationX(0f).setDuration(120).start();
                }
            }

            private int dp(View v, int d) {
                float den = v.getResources().getDisplayMetrics().density;
                return (int) (d * den + 0.5f);
            }
        });
        helper.attachToRecyclerView(rv);

        // 轻触空白处收起（可选）
        rv.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                for (int i = 0; i < rv.getChildCount(); i++) {
                    RecyclerView.ViewHolder h = rv.getChildViewHolder(rv.getChildAt(i));
                    if (h instanceof LikedUsersAdapter.VH) {
                        View fg = ((LikedUsersAdapter.VH) h).contentForeground;
                        if (fg.getTranslationX() != 0f) fg.animate().translationX(0f).setDuration(120).start();
                    }
                }
            }
            return false;
        });
    }

    /** 底部导航跳转 */
    private void attachBottomNav() {
        nav = findViewById(R.id.bottomNav);
        if (nav == null) return;

        nav.setSelectedItemId(R.id.nav_likes);

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_discovery) {
                startActivity(new Intent(this, DiscoveryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_chats) {
                startActivity(new Intent(this, ChatListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_likes) {
                return true; // 当前页
            } else if (id == R.id.nav_dates) {
                startActivity(new Intent(this, DateScheduleListActivity.class));
                overridePendingTransition(0,0);
                return true;
            }
            return false;
        });
        nav.setOnItemReselectedListener(i -> { /* no-op */ });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Ensure the correct navigation item is selected when returning to this activity
        if (nav != null) {
            nav.setSelectedItemId(R.id.nav_likes);
        }
    }


}
