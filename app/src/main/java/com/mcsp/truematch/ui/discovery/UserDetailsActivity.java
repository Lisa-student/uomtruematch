package com.mcsp.truematch.ui.discovery;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class UserDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "user_id";
    private static final String TAG = "UserDetailsActivity";

    private CircleImageView profileImage;
    private TextView textName;
    private TextView textDescription;
    private RecyclerView tagsRecyclerView;
    private TagsAdapter tagsAdapter;

    private TextView textDistance;
    private LinearLayout socialsContainer;

    private TextView textSleep;
    private TextView textGalleryTitle;
    private RecyclerView galleryRecycler;
    private SimpleGalleryAdapter galleryAdapter;

    private String otherUserId;
    private String myUid;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        profileImage     = findViewById(R.id.profileImage);
        textName         = findViewById(R.id.textName);
        textDescription  = findViewById(R.id.textDescription);
        tagsRecyclerView = findViewById(R.id.tagsRecyclerView);
        textDistance     = findViewById(R.id.textDistance);
        socialsContainer = findViewById(R.id.socialsContainer);
        textSleep        = findViewById(R.id.textSleep);
        textGalleryTitle = findViewById(R.id.textGalleryTitle);
        galleryRecycler  = findViewById(R.id.galleryRecycler);

        tagsAdapter = new TagsAdapter();
        tagsRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        tagsRecyclerView.setAdapter(tagsAdapter);

        galleryAdapter = new SimpleGalleryAdapter();
        galleryRecycler.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        galleryRecycler.setAdapter(galleryAdapter);

        otherUserId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (TextUtils.isEmpty(otherUserId)) {
            Toast.makeText(this, "No user id provided", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        myUid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;

        loadUser(otherUserId);
        loadDistanceIfPossible();
        loadTodaySocials();
        loadTodaySleep();
        loadGalleryIfAny();
    }

    // ----------------- 基本信息 -----------------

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
                    .dontAnimate()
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

    // ----------------- 距离（基于最新定位） -----------------

    private void loadDistanceIfPossible() {
        if (myUid == null) {
            textDistance.setText("Distance: --");
            return;
        }
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // 我方 & 对方：各取最新一条定位（假设路径 users/{uid}/locations，字段 latitude/longitude/timestamp）
        Task<QuerySnapshot> myTask = db.collection("users").document(myUid)
                .collection("locations")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .get();

        Task<QuerySnapshot> otherTask = db.collection("users").document(otherUserId)
                .collection("locations")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .get();

        Tasks.whenAllSuccess(myTask, otherTask)
                .addOnSuccessListener(results -> {
                    QuerySnapshot mySnap = (QuerySnapshot) results.get(0);
                    QuerySnapshot otherSnap = (QuerySnapshot) results.get(1);

                    Double myLat = null, myLng = null, otherLat = null, otherLng = null;

                    if (mySnap != null && !mySnap.isEmpty()) {
                        DocumentSnapshot d = mySnap.getDocuments().get(0);
                        myLat = getDouble(d.get("latitude"));
                        myLng = getDouble(d.get("longitude"));
                    }
                    if (otherSnap != null && !otherSnap.isEmpty()) {
                        DocumentSnapshot d2 = otherSnap.getDocuments().get(0);
                        otherLat = getDouble(d2.get("latitude"));
                        otherLng = getDouble(d2.get("longitude"));
                    }

                    if (myLat != null && myLng != null && otherLat != null && otherLng != null) {
                        double km = haversineKm(myLat, myLng, otherLat, otherLng);
                        textDistance.setText(String.format(Locale.getDefault(), "Distance: %.1f km", km));
                    } else {
                        textDistance.setText("Distance: --");
                    }
                })
                .addOnFailureListener(e -> textDistance.setText("Distance: --"));
    }

    private Double getDouble(Object o) {
        if (o instanceof Double) return (Double) o;
        if (o instanceof Float) return ((Float) o).doubleValue();
        if (o instanceof Long) return ((Long) o).doubleValue();
        if (o instanceof Integer) return ((Integer) o).doubleValue();
        return null;
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0088; // Mean Earth radius (km)
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLon / 2), 2);
        double c = 2 * Math.asin(Math.sqrt(a));
        return R * c;
    }

    // ----------------- 今日社交时长（迷你柱图） -----------------

    private void loadTodaySocials() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        FirebaseFirestore.getInstance()
                .document("users/" + otherUserId + "/socials_usage/" + today)
                .get()
                .addOnSuccessListener(doc -> {
                    socialsContainer.removeAllViews();
                    if (!doc.exists()) {
                        addInfoRow("No social usage today");
                        return;
                    }
                    Map<String, Object> map = doc.getData();
                    if (map == null || map.isEmpty()) {
                        addInfoRow("No social usage today");
                        return;
                    }

                    // 常见社交 app 顺序（与后端映射一致的小写key）
                    String[] keys = new String[]{
                            "instagram","tiktok","wechat","facebook","youtube",
                            "snapchat","whatsapp","twitter","linkedin","pinterest","reddit"
                    };

                    long max = 0;
                    long total = 0;
                    long[] vals = new long[keys.length];
                    for (int i = 0; i < keys.length; i++) {
                        long v = getLong(map.get(keys[i]));
                        vals[i] = v;
                        total += v;
                        if (v > max) max = v;
                    }
                    if (total == 0) {
                        addInfoRow("No social usage today");
                        return;
                    }

                    for (int i = 0; i < keys.length; i++) {
                        if (vals[i] <= 0) continue;
                        addSocialRow(capitalize(keys[i]), vals[i], max);
                    }
                })
                .addOnFailureListener(e -> {
                    socialsContainer.removeAllViews();
                    addInfoRow("Failed to load socials");
                });
    }

    private void addInfoRow(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        socialsContainer.addView(tv);
    }

    private void addSocialRow(String label, long seconds, long maxSeconds) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView top = new TextView(this);
        top.setText(label + "  •  " + formatSeconds(seconds));
        row.addView(top);

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax((int) Math.max(1, maxSeconds));
        bar.setProgress((int) seconds);
        bar.setMinimumHeight(dp(8));
        row.addView(bar,
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)));

        socialsContainer.addView(row);
    }

    private int dp(int v) {
        float d = getResources().getDisplayMetrics().density;
        return (int) (v * d + 0.5f);
    }

    private String capitalize(String s) {
        if (TextUtils.isEmpty(s)) return s;
        return s.substring(0,1).toUpperCase(Locale.getDefault()) + s.substring(1);
    }

    private String formatSeconds(long sec) {
        long h = sec / 3600;
        long m = (sec % 3600) / 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m";
        return sec + "s";
    }

    private long getLong(Object o) {
        if (o instanceof Long) return (Long) o;
        if (o instanceof Integer) return ((Integer) o).longValue();
        if (o instanceof Double) return ((Double) o).longValue();
        return 0L;
    }

    // ----------------- 睡眠（入睡时间） -----------------

    private void loadTodaySleep() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        FirebaseFirestore.getInstance()
                .document("users/" + otherUserId + "/sleep_time/" + today)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        textSleep.setText("No sleep data today");
                        return;
                    }
                    Object ts = doc.get("sleep_time");
                    if (ts instanceof com.google.firebase.Timestamp) {
                        Date d = ((Timestamp) ts).toDate();
                        String t = new SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(d);
                        textSleep.setText("Sleep start: " + t);
                    } else if (ts instanceof Long) {
                        Date d = new Date((Long) ts);
                        String t = new SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(d);
                        textSleep.setText("Sleep start: " + t);
                    } else {
                        textSleep.setText("Sleep: --");
                    }
                })
                .addOnFailureListener(e -> textSleep.setText("Sleep: --"));
    }

    // ----------------- 相册（可选） -----------------

    private void loadGalleryIfAny() {
        FirebaseFirestore.getInstance().collection("users")
                .document(otherUserId)
                .get()
                .addOnSuccessListener(doc -> {
                    List<String> gallery = null;
                    Object raw = doc.get("galleryBase64"); // 期望是 List<String>
                    if (raw instanceof List) {
                        //noinspection unchecked
                        gallery = (List<String>) raw;
                    }
                    if (gallery != null && !gallery.isEmpty()) {
                        textGalleryTitle.setVisibility(TextView.VISIBLE);
                        galleryRecycler.setVisibility(RecyclerView.VISIBLE);
                        galleryAdapter.submit(gallery);
                    } else {
                        textGalleryTitle.setVisibility(TextView.GONE);
                        galleryRecycler.setVisibility(RecyclerView.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    textGalleryTitle.setVisibility(TextView.GONE);
                    galleryRecycler.setVisibility(RecyclerView.GONE);
                });
    }

    // 简易相册适配器（Base64）
    private static class SimpleGalleryAdapter extends RecyclerView.Adapter<SimpleImageVH> {
        private final List<String> items = new ArrayList<>();

        void submit(List<String> data) {
            items.clear();
            items.addAll(data);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public SimpleImageVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView iv = new ImageView(parent.getContext());
            int size = (int) (parent.getResources().getDisplayMetrics().density * 120);
            int gap  = (int) (parent.getResources().getDisplayMetrics().density * 8);
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(size, size);
            lp.rightMargin = gap;
            iv.setLayoutParams(lp);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            return new SimpleImageVH(iv);
        }

        @Override
        public void onBindViewHolder(@NonNull SimpleImageVH holder, int position) {
            String base64 = items.get(position);
            String uri = "data:image/jpeg;base64," + base64;
            Glide.with(holder.imageView.getContext())
                    .load(uri)
                    .placeholder(R.drawable.ic_profile_placeholder)
                    .error(R.drawable.ic_profile_placeholder)
                    .into(holder.imageView);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static class SimpleImageVH extends RecyclerView.ViewHolder {
        ImageView imageView;
        SimpleImageVH(@NonNull android.view.View itemView) {
            super(itemView);
            imageView = (ImageView) itemView;
        }
    }
}
