package com.mcsp.truematch.ui.discovery;

import android.os.Bundle;
import android.util.Log;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseUser;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class UserDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "extra_user_id";

    private CircleImageView imgMine, imgOther;
    private ProgressBar pbMatchOverall, pbAppUsage, pbDistance, pbMobility, pbResponse, pbSleep, pbSocial;

    private UserRepository userRepo;
    private String currentUserId;
    private String otherUserId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        userRepo = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());

        FirebaseUser current = SessionManager.getLoggedInUser();
        if (current == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentUserId = current.getUid();
        otherUserId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (otherUserId == null || otherUserId.isEmpty()) {
            Toast.makeText(this, "No target user", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        bindViews();
        hookClicks();

        // 加载头像
        loadAvatars();

        // 加载匹配度
        loadMatchingScores();

        // 加载对方画像数据（Map结构版）
        loadOtherNormalizedScores();
    }

    private void bindViews() {
        imgMine = findViewById(R.id.imgMine);
        imgOther = findViewById(R.id.imgOther);

        pbMatchOverall = findViewById(R.id.pbMatchOverall);
        pbAppUsage = findViewById(R.id.pbAppUsage);
        pbDistance = findViewById(R.id.pbDistance);
        pbMobility = findViewById(R.id.pbMobility);
        pbResponse = findViewById(R.id.pbResponse);
        pbSleep = findViewById(R.id.pbSleep);
        pbSocial = findViewById(R.id.pbSocial);
    }

    private void hookClicks() {
        findViewById(R.id.fabBack).setOnClickListener(v -> finish());
    }

    // -------------------- 匹配度 --------------------
    private void loadMatchingScores() {
        Task<? extends Map<String, Object>> task = userRepo.getMatchingScores(currentUserId, otherUserId);

        task.addOnSuccessListener(map -> {
            if (map == null || map.isEmpty()) {
                Log.d("UserDetails", "No matching scores");
                pbMatchOverall.setProgress(0);
                return;
            }

            Double overall = tryGetDouble(map, "overall", "match", "matching", "score");
            if (overall == null) {
                List<Double> vals = new ArrayList<>();
                for (Object v : map.values()) {
                    Double dv = castToDouble(v);
                    if (dv != null) vals.add(dv);
                }
                overall = vals.isEmpty() ? 0.0 : clamp01(avg(vals));
            } else {
                overall = clamp01(overall);
            }

            pbMatchOverall.setProgress((int) Math.round(overall * 100));
        }).addOnFailureListener(e -> {
            Log.e("UserDetails", "loadMatchingScores error: " + e.getMessage(), e);
            pbMatchOverall.setProgress(0);
        });
    }

    // -------------------- 行为画像（Map结构版） --------------------
    @SuppressWarnings("unchecked")
    private void loadOtherNormalizedScores() {
        userRepo.getNormalizedScores(otherUserId)
                .addOnSuccessListener(obj -> {
                    Map<String, Object> map = null;
                    if (obj instanceof Map) {
                        map = (Map<String, Object>) obj;
                    }

                    if (map == null || map.isEmpty()) {
                        setBars(0, 0, 0, 0, 0, 0);
                        return;
                    }

                    float appUsage = safe01f(getNum(map, "appUsage"));
                    float distance = safe01f(getNum(map, "distanceWalked"));
                    float mobility = safe01f(getNum(map, "mobility"));

                    Number dateAct = getNum(map, "dateActivity");
                    if (dateAct == null) dateAct = getNum(map, "responseTime");
                    float response = safe01f(dateAct);

                    float sleep = safe01f(getNum(map, "sleep"));
                    float social = safe01f(getNum(map, "socialMediaUsage"));

                    setBars(appUsage, distance, mobility, response, sleep, social);
                })
                .addOnFailureListener(e -> {
                    Log.e("UserDetails", "loadOtherNormalizedScores error: " + e.getMessage(), e);
                    setBars(0, 0, 0, 0, 0, 0);
                });
    }

    private void setBars(float appUsage, float distance, float mobility,
                         float response, float sleep, float social) {
        pbAppUsage.setProgress(Math.round(appUsage * 100));
        pbDistance.setProgress(Math.round(distance * 100));
        pbMobility.setProgress(Math.round(mobility * 100));
        pbResponse.setProgress(Math.round(response * 100));
        pbSleep.setProgress(Math.round(sleep * 100));
        pbSocial.setProgress(Math.round(social * 100));
    }

    // -------------------- 头像加载 --------------------
    // -------------------- 头像加载（依赖后端仓库：UserRepository + UserDto.profilePictureBase64） --------------------
    private void loadAvatars() {
        FirebaseUser current = SessionManager.getLoggedInUser();
        if (current == null) {
            Glide.with(this).load(R.drawable.ic_profile_placeholder).into(imgMine);
            Glide.with(this).load(R.drawable.ic_profile_placeholder).into(imgOther);
            return;
        }

        // 我的头像
        loadAvatarFromRepo(current.getUid(), imgMine, "ME");

        // 对方头像
        loadAvatarFromRepo(otherUserId, imgOther, "OTHER");
    }

    /**
     * 从 UserRepository.getUser(uid) 读取 UserDto -> profilePictureBase64，解码后用 Glide 显示
     */
    private void loadAvatarFromRepo(String uid, de.hdodenhof.circleimageview.CircleImageView target, String tag) {
        userRepo.getUser(uid)
                .addOnSuccessListener(user -> {
                    if (user != null && user.getProfilePictureBase64() != null && !user.getProfilePictureBase64().trim().isEmpty()) {
                        try {
                            String base64 = stripDataUrlPrefix(user.getProfilePictureBase64());
                            byte[] bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
                            Log.d("UserDetails", "[" + tag + "] avatar bytes=" + bytes.length);
                            Glide.with(this)
                                    .asBitmap()
                                    .load(bytes)
                                    .placeholder(R.drawable.ic_profile_placeholder)
                                    .error(R.drawable.ic_profile_placeholder)
                                    .into(target);
                        } catch (Exception e) {
                            Log.e("UserDetails", "[" + tag + "] decode base64 failed", e);
                            Glide.with(this).load(R.drawable.ic_profile_placeholder).into(target);
                        }
                    } else {
                        Log.w("UserDetails", "[" + tag + "] profilePictureBase64 empty");
                        Glide.with(this).load(R.drawable.ic_profile_placeholder).into(target);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("UserDetails", "[" + tag + "] load user failed: " + e.getMessage(), e);
                    Glide.with(this).load(R.drawable.ic_profile_placeholder).into(target);
                });
    }

    /** 去掉 data:image/...;base64, 前缀（如果后端写入时带了这个前缀） */
    private static String stripDataUrlPrefix(String s) {
        if (s == null) return null;
        int idx = s.indexOf("base64,");
        if (idx >= 0) return s.substring(idx + "base64,".length());
        return s;
    }


    // -------------------- 工具方法 --------------------
    private static Double tryGetDouble(Map<String, Object> map, String... keys) {
        for (String k : keys) {
            if (map.containsKey(k)) {
                Double d = castToDouble(map.get(k));
                if (d != null) return d;
            }
        }
        return null;
    }

    private static Double castToDouble(Object v) {
        try {
            if (v instanceof Number) return ((Number) v).doubleValue();
            if (v instanceof String) return Double.parseDouble((String) v);
        } catch (Exception ignored) {}
        return null;
    }

    private static double avg(List<Double> vals) {
        double s = 0;
        for (double d : vals) s += d;
        return vals.isEmpty() ? 0 : s / vals.size();
    }

    private static double clamp01(double x) {
        if (x < 0) return 0;
        if (x > 1) return 1;
        return x;
    }

    private static Number getNum(Map<String, Object> map, String key) {
        try {
            Object v = map.get(key);
            if (v instanceof Number) return (Number) v;
            if (v instanceof String) return Double.parseDouble((String) v);
        } catch (Exception ignored) {}
        return null;
    }

    private static float safe01f(Number n) {
        if (n == null) return 0f;
        double v = n.doubleValue();
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        return (float) v;
    }
}
