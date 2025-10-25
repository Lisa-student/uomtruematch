package com.mcsp.truematch.ui.discovery;

import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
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
                        // 无任何字段：六个条都显示“无数据”占位样式
                        applyNA(pbAppUsage);
                        applyNA(pbDistance);
                        applyNA(pbMobility);
                        applyNA(pbResponse);
                        applyNA(pbSleep);
                        applyNA(pbSocial);
                        return;
                    }

                    // 逐项区分：存在(含0) -> 正常；不存在(null) -> 浅灰条纹占位
                    setBarMaybeNA(pbAppUsage,      getNum(map, "appUsage"));
                    setBarMaybeNA(pbDistance,      getNum(map, "distanceWalked"));
                    setBarMaybeNA(pbMobility,      getNum(map, "mobility"));

                    Number dateAct = getNum(map, "dateActivity");
                    if (dateAct == null) dateAct = getNum(map, "responseTime");
                    setBarMaybeNA(pbResponse,      dateAct);

                    setBarMaybeNA(pbSleep,         getNum(map, "sleep"));
                    setBarMaybeNA(pbSocial,        getNum(map, "socialMediaUsage"));
                })
                .addOnFailureListener(e -> {
                    Log.e("UserDetails", "loadOtherNormalizedScores error: " + e.getMessage(), e);
                    // 异常视为“未知”，采用占位样式
                    applyNA(pbAppUsage);
                    applyNA(pbDistance);
                    applyNA(pbMobility);
                    applyNA(pbResponse);
                    applyNA(pbSleep);
                    applyNA(pbSocial);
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

    // ===== 下面为“无数据占位（浅灰条纹）”的辅助方法；不改变原有功能和注释，仅用于视觉区分 =====

    /** 字段缺失/为 null 时，显示“无数据”占位 */
    private void applyNA(ProgressBar pb) {
        // 备份原样式（放在 tag 中），防止重复覆盖
        Object tag = pb.getTag();
        if (!(tag instanceof OrigStyle)) {
            OrigStyle bak = new OrigStyle();
            bak.bg = pb.getBackground();
            bak.progressDrawable = pb.getProgressDrawable();
            bak.alpha = (pb.getProgressDrawable() != null) ? pb.getProgressDrawable().getAlpha() : 255;
            pb.setTag(bak);
        }

        // 浅灰斜向渐变作为“占位背景”，不使用红色描边
        int light = Color.parseColor("#F2F2F2");
        int dark  = Color.parseColor("#E0E0E0");
        GradientDrawable stripe = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{light, dark});
        stripe.setShape(GradientDrawable.RECTANGLE);
        stripe.setCornerRadius(dp(3));

        // 前景半透明，视觉弱化
        if (pb.getProgressDrawable() != null) {
            pb.getProgressDrawable().setAlpha(70);
        }

        if (Build.VERSION.SDK_INT >= 16) {
            pb.setBackground(stripe);
        } else {
            pb.setBackgroundDrawable(stripe);
        }

        pb.setProgress(0); // 占位为 0%
        pb.invalidate();
    }

    /** 字段存在（包括值=0）时，还原到正常样式 */
    private void clearNA(ProgressBar pb) {
        Object tag = pb.getTag();
        if (tag instanceof OrigStyle) {
            OrigStyle bak = (OrigStyle) tag;
            if (bak.progressDrawable != null) {
                pb.setProgressDrawable(bak.progressDrawable);
                bak.progressDrawable.setAlpha(bak.alpha);
            }
            if (Build.VERSION.SDK_INT >= 16) {
                pb.setBackground(bak.bg);
            } else {
                pb.setBackgroundDrawable(bak.bg);
            }
            pb.setTag(null);
            pb.invalidate();
        }
    }

    /** 根据 Number 是否为 null 自动选择：NA 占位或正常显示（保持原有 setProgress 逻辑） */
    private void setBarMaybeNA(ProgressBar pb, Number val) {
        if (val == null) {
            applyNA(pb);
        } else {
            clearNA(pb);
            float v01 = safe01f(val);
            pb.setProgress(Math.round(v01 * 100));
        }
    }

    // 记录进度条原始样式
    private static class OrigStyle {
        Drawable bg;
        Drawable progressDrawable;
        int alpha = 255;
    }

    private int dp(int dp){
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }
}
