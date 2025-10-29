package com.mcsp.truematch.ui.dates;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.ui.profile.ProfileActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DateScheduleListActivity extends AppCompatActivity {

    // 把两路数据合并、过滤并渲染
    private final List<DocumentSnapshot> cacheInviter = new ArrayList<>();
    private final List<DocumentSnapshot> cacheInvitee = new ArrayList<>();
    private FirebaseFirestore db;
    private String me;
    private RecyclerView rv;
    private Adapter adapter;
    private ListenerRegistration regInviter;
    private ListenerRegistration regInvitee;

    private static String safeLower(String s) {
        return s == null ? null : s.toLowerCase(Locale.ROOT);
    }

    private void attachBottomNav() {
        com.google.android.material.bottomnavigation.BottomNavigationView nav = findViewById(R.id.bottomNav);
        if (nav == null) return;

        nav.setSelectedItemId(R.id.nav_dates); // 当前页高亮

        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dates) {
                return true; // 已在当前页
            } else if (id == R.id.nav_discovery) {
                startActivity(new android.content.Intent(this, com.mcsp.truematch.ui.discovery.DiscoveryActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_chats) {
                startActivity(new android.content.Intent(this, com.mcsp.truematch.ui.chats.ChatListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_profile) {
                startActivity(new android.content.Intent(this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_likes) {
                startActivity(new android.content.Intent(this, com.mcsp.truematch.ui.likes.LikeListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });

        nav.setOnItemReselectedListener(item -> { /* no-op */ });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_date_schedule_list);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        db = FirebaseFirestore.getInstance();
        me = SessionManager.getLoggedInUser().getUid();

        rv = findViewById(R.id.rvDates);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new Adapter();
        rv.setAdapter(adapter);

        listenDates();
        attachBottomNav();
    }

    private void listenDates() {
        // 我是发送方：取我发给任何人的
        regInviter = db.collection("dates").whereEqualTo("inviterId", me).addSnapshotListener((snap, e) -> {
            if (e != null || snap == null) return;
            List<DocumentSnapshot> list = new ArrayList<>(snap.getDocuments());
            mergeAndRender(list, /*fromInviter=*/true);
        });

        // 我是接收方：取别人发给我的
        regInvitee = db.collection("dates").whereEqualTo("inviteeId", me).addSnapshotListener((snap, e) -> {
            if (e != null || snap == null) return;
            List<DocumentSnapshot> list = new ArrayList<>(snap.getDocuments());
            mergeAndRender(list, /*fromInviter=*/false);
        });
    }

    private void mergeAndRender(List<DocumentSnapshot> latest, boolean fromInviter) {
        if (fromInviter) {
            cacheInviter.clear();
            cacheInviter.addAll(latest);
        } else {
            cacheInvitee.clear();
            cacheInvitee.addAll(latest);
        }

        List<DocumentSnapshot> merged = new ArrayList<>();
        merged.addAll(cacheInviter);
        merged.addAll(cacheInvitee);

        // 统一过滤规则（更严格）：
        // - status 只允许：accepted
        // - 另外：我作为发送方，可以额外看到 pending（等待对方回应）
        // - 任何 declined / expired / null / 其他状态 —— 都完全不显示
        List<DocumentSnapshot> filtered = new ArrayList<>();
        for (DocumentSnapshot d : merged) {
            String inviterId = d.getString("inviterId");
            String inviteeId = d.getString("inviteeId");
            String status = safeLower(d.getString("status"));

            if (inviterId == null || inviteeId == null) continue;

            boolean isMeInviter = me.equals(inviterId);
            boolean isMeInvitee = me.equals(inviteeId);

            if (!isMeInviter && !isMeInvitee) continue; // 防守式

            // 显式排除：null / declined / expired / 其他未知
            if (status == null) continue;
            if ("declined".equals(status) || "expired".equals(status)) continue;

            if ("accepted".equals(status) || "checkedin".equals(status)) {
                filtered.add(d); // 双方都显示
            } else if ("pending".equals(status)) {
                if (isMeInviter) {
                    filtered.add(d); // 仅发送方看到 pending
                }
                // 接收方 pending 不显示（他在聊天里操作即可）
            }
            // 其他状态一律忽略
        }

        // 按 updatedAt 倒序
        Collections.sort(filtered, new Comparator<DocumentSnapshot>() {
            @Override
            public int compare(DocumentSnapshot a, DocumentSnapshot b) {
                long ta = 0L, tb = 0L;
                Object oa = a.get("updatedAt");
                Object ob = b.get("updatedAt");
                if (oa instanceof Timestamp) ta = ((Timestamp) oa).toDate().getTime();
                if (ob instanceof Timestamp) tb = ((Timestamp) ob).toDate().getTime();
                return Long.compare(tb, ta);
            }
        });

        adapter.submit(filtered);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (regInviter != null) regInviter.remove();
        if (regInvitee != null) regInvitee.remove();
    }

    // -------- RecyclerView Adapter --------
    static class Adapter extends RecyclerView.Adapter<VH> {
        private final List<DocumentSnapshot> data = new ArrayList<>();

        void submit(List<DocumentSnapshot> d) {
            data.clear();
            if (d != null) data.addAll(d);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull android.view.ViewGroup parent, int vt) {
            return new VH(android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_date_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            h.bind(data.get(pos));
        }

        @Override
        public int getItemCount() {
            return data.size();
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        de.hdodenhof.circleimageview.CircleImageView img;
        TextView tvName, tvTime, tvPlace, tvStatus;

        VH(@NonNull View itemView) {
            super(itemView);
            img = itemView.findViewById(R.id.imgAvatar);
            tvName = itemView.findViewById(R.id.tvName);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvPlace = itemView.findViewById(R.id.tvPlace);
            tvStatus = itemView.findViewById(R.id.tvStatusChip);
        }

        /**
         * 只保留三种样式：pending/accepted，其他不会传到这里
         */
        private static void applyStatusChip(@NonNull TextView chip, String raw, @NonNull Context ctx) {
            String s = safeLower(raw);
            if ("checkedin".equals(s)) {                                         
                chip.setText("Checked in");
                chip.setBackgroundResource(R.drawable.bg_chip_checked_in);       
                chip.setTextColor(ContextCompat.getColor(ctx, android.R.color.black));
            } else if ("accepted".equals(s)) {
                chip.setText("Accepted");
                chip.setBackgroundResource(R.drawable.bg_chip_accepted);
                chip.setTextColor(ContextCompat.getColor(ctx, android.R.color.white));
            } else {
                // 默认 pending
                chip.setText("Pending");
                chip.setBackgroundResource(R.drawable.bg_chip_pending);
                chip.setTextColor(ContextCompat.getColor(ctx, android.R.color.black));
            }
        }

        void bind(DocumentSnapshot d) {
            String inviterId = d.getString("inviterId");
            String inviteeId = d.getString("inviteeId");
            String status = safeLower(d.getString("status"));
            String time = d.getString("timeIso");
            String place = d.getString("location");

            tvTime.setText(time == null ? "-" : time);
            tvPlace.setText(place == null ? "-" : place);

            // 这里只会出现 pending/accepted（已过滤掉 declined/expired）
            applyStatusChip(tvStatus, status, itemView.getContext());

            String me = SessionManager.getLoggedInUser().getUid();
            String otherId = me.equals(inviterId) ? inviteeId : inviterId;
            if (otherId == null || otherId.isEmpty()) {
                tvName.setText("Unknown");
                img.setImageResource(R.drawable.ic_avatar_placeholder);
                return;
            }

            boolean isCheckedIn = "checkedin".equals(safeLower(status));

            // Disable row if checked in
            itemView.setEnabled(!isCheckedIn);                                        
            itemView.setClickable(!isCheckedIn);                                      
            itemView.setAlpha(isCheckedIn ? 0.55f : 1f);                              

            if (!isCheckedIn) {                                                       
                itemView.setOnClickListener(v -> {
                    Intent i = new Intent(v.getContext(), QRCheckInActivity.class);
                    i.putExtra(QRCheckInActivity.EXTRA_INVITE_ID, d.getId());
                    i.putExtra(QRCheckInActivity.EXTRA_OTHER_NAME, tvName.getText() == null ? "Unknown" : tvName.getText().toString());
                    i.putExtra(QRCheckInActivity.EXTRA_TIME, time == null ? "" : time);
                    i.putExtra(QRCheckInActivity.EXTRA_PLACE, place == null ? "" : place);
                    v.getContext().startActivity(i);
                });
            } else {
                itemView.setOnClickListener(null);                                     
            }

            FirebaseFirestore.getInstance().collection("users").document(otherId).get().addOnSuccessListener(u -> {
                String first = u.getString("firstName");
                String last = u.getString("lastName");
                String full = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
                tvName.setText(full.isEmpty() ? "Unknown" : full);

                String b64 = u.getString("profilePictureBase64");
                if (b64 != null && !b64.trim().isEmpty()) {
                    String url = b64.startsWith("http") ? b64 : (b64.startsWith("data:image") ? b64 : "data:image/*;base64," + b64);
                    Glide.with(img.getContext()).load(url).placeholder(R.drawable.ic_avatar_placeholder).error(R.drawable.ic_avatar_placeholder).into(img);
                } else {
                    img.setImageResource(R.drawable.ic_avatar_placeholder);
                }
            }).addOnFailureListener(err -> img.setImageResource(R.drawable.ic_avatar_placeholder));
        }
    }
}
