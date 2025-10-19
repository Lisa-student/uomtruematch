package com.mcsp.truematch.ui.dates;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.mcsp.truematch.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;
import java.util.Locale;

public class DateScheduleListActivity extends AppCompatActivity {

    private RecyclerView rv;
    private DateAdapter adapter;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String me;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_date_schedule_list);

        me = FirebaseAuth.getInstance().getUid();

        rv = findViewById(R.id.rvDates);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DateAdapter();
        rv.setAdapter(adapter);

        // 监听我作为 inviter 的
        db.collection("dates")
                .whereEqualTo("inviterId", me)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapInviter, e1) -> refresh());

        // 监听我作为 invitee 的
        db.collection("dates")
                .whereEqualTo("inviteeId", me)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapInvitee, e2) -> refresh());
    }

    /** 合并两侧结果（再次读取一次，简单稳妥） */
    private void refresh() {
        List<DocumentSnapshot> all = new ArrayList<>();

        db.collection("dates").whereEqualTo("inviterId", me)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get().addOnSuccessListener(s1 -> {
                    if (s1 != null) all.addAll(s1.getDocuments());

                    db.collection("dates").whereEqualTo("inviteeId", me)
                            .orderBy("updatedAt", Query.Direction.DESCENDING)
                            .get().addOnSuccessListener(s2 -> {
                                if (s2 != null) all.addAll(s2.getDocuments());

                                // 去重
                                HashMap<String, DocumentSnapshot> map = new HashMap<>();
                                for (DocumentSnapshot d : all) map.put(d.getId(), d);
                                List<DocumentSnapshot> unique = new ArrayList<>(map.values());

                                // 按 updatedAt 倒序
                                Collections.sort(unique, new Comparator<DocumentSnapshot>() {
                                    @Override public int compare(DocumentSnapshot a, DocumentSnapshot b) {
                                        long ta = a.getDate("updatedAt") == null ? 0 : a.getDate("updatedAt").getTime();
                                        long tb = b.getDate("updatedAt") == null ? 0 : b.getDate("updatedAt").getTime();
                                        return Long.compare(tb, ta);
                                    }
                                });

                                adapter.submit(unique);
                            });
                });
    }

    // ---------- Adapter ----------
    static class DateAdapter extends RecyclerView.Adapter<DateAdapter.RowVH> {
        private List<DocumentSnapshot> data = new ArrayList<>();

        void submit(List<DocumentSnapshot> d) {
            data = (d != null) ? d : new ArrayList<>();
            notifyDataSetChanged();
        }

        @NonNull @Override
        public RowVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_date_row, parent, false);
            return new RowVH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull RowVH h, int pos) { h.bind(data.get(pos)); }

        @Override
        public int getItemCount() { return data.size(); }

        static class RowVH extends RecyclerView.ViewHolder {
            CircleImageView img;
            TextView tvName, tvTimePlace, tvStatus;

            RowVH(@NonNull View itemView) {
                super(itemView);
                img = itemView.findViewById(R.id.imgAvatar);
                tvName = itemView.findViewById(R.id.tvName);
                tvTimePlace = itemView.findViewById(R.id.tvTimePlace);
                tvStatus = itemView.findViewById(R.id.tvStatus);
            }

            void bind(DocumentSnapshot d) {
                String inviterId = d.getString("inviterId");
                String inviteeId = d.getString("inviteeId");
                String time = d.getString("timeIso");
                String place = d.getString("location");
                String status = d.getString("status");

                tvTimePlace.setText((time == null ? "" : time) + (place == null ? "" : "  " + place));
                tvStatus.setText(pretty(status));

                // 展示对方（如果你更想显示 invitee 也可以改）
                String me = FirebaseAuth.getInstance().getUid();
                String otherId = me != null && me.equals(inviterId) ? inviteeId : inviterId;

                FirebaseFirestore.getInstance().collection("users")
                        .document(otherId)
                        .get()
                        .addOnSuccessListener(u -> {
                            String name = (u.getString("firstName") == null ? "" : u.getString("firstName"))
                                    + " " + (u.getString("lastName") == null ? "" : u.getString("lastName"));
                            tvName.setText(name.trim().isEmpty() ? "Unknown" : name.trim());

                            String b64 = u.getString("profilePictureBase64");
                            if (b64 != null && !b64.isEmpty()) {
                                String url = b64.startsWith("http") ? b64 :
                                        (b64.startsWith("data:image") ? b64 : "data:image/*;base64," + b64);
                                Glide.with(itemView.getContext())
                                        .load(url)
                                        .placeholder(R.drawable.ic_avatar_placeholder)
                                        .error(R.drawable.ic_avatar_placeholder)
                                        .into(img);
                            } else {
                                img.setImageResource(R.drawable.ic_avatar_placeholder);
                            }
                        });
            }

            private String pretty(String s) {
                if (s == null) return "Pending";
                String t = s.toLowerCase(Locale.getDefault());
                if ("accepted".equals(t)) return "Accepted";
                if ("declined".equals(t)) return "Declined";
                return "Pending";
            }
        }
    }
}
