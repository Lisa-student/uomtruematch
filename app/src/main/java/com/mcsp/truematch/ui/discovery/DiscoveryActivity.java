package com.mcsp.truematch.ui.discovery;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ProgressBar;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.NormalizedScores;
import com.mcsp.truematch.data.model.UserDto;
import com.mcsp.truematch.data.remote.firebase.FirebaseStorageDataSource;
import com.mcsp.truematch.data.remote.firebase.FirestoreDataSource;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.data.repository.UserRepository;
import com.mcsp.truematch.ui.ProfileActivity;
import com.mcsp.truematch.ui.chats.ChatListActivity;
import com.mcsp.truematch.ui.dates.DateScheduleListActivity;
import com.mcsp.truematch.ui.likes.LikeListActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class DiscoveryActivity extends AppCompatActivity {

    private static final String TAG = "DiscoveryActivity";
    private static final String PREFS_NAME = "DiscoveryPrefs";
    private static final String KEY_FILTER_OPTION = "filterOption";

    private CircleImageView profileImage;
    private TextView textName;
    private TextView textDescription;
    private RecyclerView tagsRecyclerView;
    private ImageButton btnPrevious, btnNext;

    private MaterialButton btnFilter;
    private FloatingActionButton fabLike;
    private BottomNavigationView bottomNavigation;

    // Scores UI
    private View scoresContainer;
    private TextView scoresContainerTitle;
    private ProgressBar progressAppUsage, progressDataActivity,
            progressDistanceWalk, progressMobility, progressSleep, progressSocialMedia;

    private UserRepository userRepository;
    private FirebaseAuth auth;
    private final List<UserDto> userList = new ArrayList<>();
    private int currentUserIndex = 0;
    private TagsAdapter tagsAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discovery);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        initViews();
        setupRepositories();
        setupBottomNavigation();
        setupClickListeners();
        int lastFilter = getSavedFilterOption();
        loadUsers();
        applyFilter(lastFilter);
    }

    private void initViews() {
        profileImage = findViewById(R.id.profileImage);
        textName = findViewById(R.id.textName);
        textDescription = findViewById(R.id.textDescription);
        tagsRecyclerView = findViewById(R.id.tagsRecyclerView);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnNext = findViewById(R.id.btnNext);
        btnFilter = findViewById(R.id.btnFilter);
        fabLike = findViewById(R.id.fabLike);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // ① 如果 <include> 写了 android:id="@+id/includeScores"，
        //    就改成这一行；否则用 R.id.scoresContainer（方案A/B二选一）
        // scoresContainer = findViewById(R.id.scoresContainer);
        scoresContainer = findViewById(R.id.scoresContainer);
        scoresContainerTitle = findViewById(R.id.scoresOtherTitle);

        progressAppUsage = findViewById(R.id.progressAppUsage);
        progressDataActivity = findViewById(R.id.progressDataActivity);
        progressDistanceWalk = findViewById(R.id.progressDistanceWalk);
        progressMobility = findViewById(R.id.progressMobility);
        progressSleep = findViewById(R.id.progressSleep);
        progressSocialMedia = findViewById(R.id.progressSocialMedia);

        tagsAdapter = new TagsAdapter();
        tagsRecyclerView.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        tagsRecyclerView.setAdapter(tagsAdapter);
    }

    private void setupRepositories() {
        userRepository = new UserRepository(new FirestoreDataSource(), new FirebaseStorageDataSource());
        auth = FirebaseAuth.getInstance();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setSelectedItemId(R.id.nav_discovery);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_dates) {
                startActivity(new Intent(this, DateScheduleListActivity.class));
                overridePendingTransition(0,0);
                return true;
            } else if (id == R.id.nav_likes) {
                startActivity(new Intent(this, LikeListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_discovery) {
                return true; // 当前页
            } else if (id == R.id.nav_chats) {
                startActivity(new Intent(this, ChatListActivity.class));
                overridePendingTransition(0, 0);
                return true;
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                return true;
            }
            return false;
        });

        bottomNavigation.setOnItemReselectedListener(item -> { /* no-op */ });
    }

    private void setupClickListeners() {
        btnPrevious.setOnClickListener(v -> {
            if (userList.isEmpty()) return;
            currentUserIndex = (currentUserIndex - 1 + userList.size()) % userList.size();
            displayCurrentUser();
        });

        btnNext.setOnClickListener(v -> {
            if (userList.isEmpty()) return;
            currentUserIndex = (currentUserIndex + 1) % userList.size();
            displayCurrentUser();
        });

        profileImage.setOnClickListener(v -> {
            if (!userList.isEmpty() && currentUserIndex < userList.size()) {
                UserDto currentUser = userList.get(currentUserIndex);
                startActivity(new Intent(this, UserDetailsActivity.class)
                        .putExtra(UserDetailsActivity.EXTRA_USER_ID, currentUser.getUserID()));
            }
        });

        fabLike.setOnClickListener(v -> {
            if (!userList.isEmpty() && currentUserIndex < userList.size()) {
                likeCurrentUser();
            }
        });
        btnFilter.setOnClickListener(v -> showFilterDialog());
    }

    private void showFilterDialog() {
        String[] options = {"Random", "Highest", "Lowest"};
        int savedOption = getSavedFilterOption();
        final int[] selectedOption = {savedOption}; // default: Random

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Order by MatchingScore")
                .setSingleChoiceItems(options, savedOption, (dialog, which) -> {
                    selectedOption[0] = which;
                })
                .setPositiveButton("OK", (dialog, which) -> {
                    saveFilterOption(selectedOption[0]);
                    applyFilter(selectedOption[0]);
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void saveFilterOption(int option) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putInt(KEY_FILTER_OPTION, option)
                .apply();
    }

    private int getSavedFilterOption() {
        return getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getInt(KEY_FILTER_OPTION, 0); // default = Random
    }

    private void applyFilter(int filterOption) {
        if (userList.isEmpty()) return;

        switch (filterOption) {
            case 0: // Random
                Collections.shuffle(userList);
                break;

            case 1: // Descending (high match → low match)
                Collections.sort(userList, (u1, u2) -> {
                    double s1 = (u1.getMatchingScore() != null ? u1.getMatchingScore() : 0.0);
                    double s2 = (u2.getMatchingScore() != null ? u2.getMatchingScore() : 0.0);
                    return Double.compare(s2, s1);
                });
                break;

            case 2: // Ascending (low match → high match)
                Collections.sort(userList, (u1, u2) -> {
                    double s1 = (u1.getMatchingScore() != null ? u1.getMatchingScore() : 0.0);
                    double s2 = (u2.getMatchingScore() != null ? u2.getMatchingScore() : 0.0);
                    return Double.compare(s1, s2);
                });
                break;

        }

        currentUserIndex = 0;
        displayCurrentUser();
    }




    private void loadUsers() {
        FirebaseUser me = auth.getCurrentUser();
        if (me == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            return;
        }

        // 示例：如何取匹配分数（保留给你参考）
        userRepository.getUser(SessionManager.getLoggedInUser().getUid()).addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                UserDto user = task.getResult();
                Log.d("User Individual Scores - App usage",
                        user.getNormalizedScores() != null ? String.valueOf(user.getNormalizedScores().getMobility()) : "Value is null");

                user.getMatchingScores("Yim2UUgMhPV2cIEfa6sgdNaCFhp1").addOnCompleteListener(scoreTask -> {
                    if (scoreTask.isSuccessful() && scoreTask.getResult() != null) {
                        HashMap<String, Object> scores = scoreTask.getResult();
                        Log.d("MatchingScores", scores.toString());
                    }
                });
            }
        });

        String myUid = me.getUid();

        FirebaseFirestore.getInstance().collection("users")
                .get()
                .addOnSuccessListener(snaps -> {
                    userList.clear();

                    for (QueryDocumentSnapshot doc : snaps) {
                        String uid = doc.getId();
                        if (TextUtils.equals(uid, myUid)) continue;

                        UserDto user = doc.toObject(UserDto.class);
                        if (user == null) user = new UserDto();
                        user.setUserID(uid);

                        userList.add(user);
                    }

                    Collections.shuffle(userList);

                    Log.d(TAG, "Loaded users (excl. me): " + userList.size());
                    if (!userList.isEmpty()) {
                        fetchAllMatchingScores(myUid);
                    } else {
                        Toast.makeText(this, "No users found", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error loading users", e);
                    Toast.makeText(this, "Error loading users: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }



    private void fetchAllMatchingScores(String myUid) {
        for (UserDto other : userList) {
            other.getMatchingScores(myUid)
                    .addOnSuccessListener(map -> {
                        if (map != null) {
                            Object raw = map.get("Total score"); // or "score", depending on your schema
                            if (raw instanceof Number) {
                                other.setMatchingScore(((Number) raw).doubleValue());
                            } else {
                                try {
                                    other.setMatchingScore(Double.parseDouble(String.valueOf(raw)));
                                } catch (Exception e) {
                                    other.setMatchingScore(0.0);
                                }
                            }
                        } else {
                            other.setMatchingScore(0.0);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to fetch match score for " + other.getUserID(), e);
                        other.setMatchingScore(0.0);
                    });
        }

        // Show the first user while scores load
        if (!userList.isEmpty()) {
            currentUserIndex = 0;
            displayCurrentUser();
        }
    }


    private void displayCurrentUser() {
        if (userList.isEmpty() || currentUserIndex >= userList.size()) return;

        UserDto user = userList.get(currentUserIndex);

        String displayName = !TextUtils.isEmpty(user.getFirstName()) ? user.getFirstName() : "Unknown";
        if (!TextUtils.isEmpty(user.getLastName())) displayName += " " + user.getLastName();

        String ageText = "";
        Date bd = getBirthDate(user.getBirthDate());
        if (bd != null) ageText = ", " + calculateAge(bd);
        textName.setText(displayName + ageText);

        if (!TextUtils.isEmpty(user.getBiography())) {
            textDescription.setText(user.getBiography());
            textDescription.setVisibility(View.VISIBLE);
        } else {
            textDescription.setVisibility(View.GONE);
        }

        if (user.getLanguages() != null && !user.getLanguages().isEmpty()) {
            tagsAdapter.setTags(user.getLanguages());
            tagsRecyclerView.setVisibility(View.VISIBLE);
        } else {
            tagsRecyclerView.setVisibility(View.GONE);
        }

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

        // 绑定分数（优先使用列表里反序列化出的 normalized_scores）
        bindActivityScores(user.getNormalizedScores());

        // 如果该用户文档里没有 normalized_scores，可按需补拉一次（避免空UI）
        if (user.getNormalizedScores() == null && user.getUserID() != null) {
            userRepository.getUser(user.getUserID()).addOnCompleteListener(t -> {
                if (t.isSuccessful() && t.getResult() != null) {
                    bindActivityScores(t.getResult().getNormalizedScores());
                } else {
                    bindActivityScores(null);
                }
            });
        }
    }

    private void bindActivityScores(@Nullable NormalizedScores scores) {
        if (scoresContainer == null) return;

        if (scores == null) {
            scoresContainer.setVisibility(View.GONE);
            return;
        }
        scoresContainer.setVisibility(View.VISIBLE);
        scoresContainerTitle.setText(userList.get(currentUserIndex).getFirstName() + "'s Activity Scores");

        // 注意：NormalizedScores 里 dateActivity 字段名就是 DateActivity
        setBarMaybeNA(progressAppUsage,     scores.getAppUsage());
        setBarMaybeNA(progressDataActivity, scores.getDateActivity());
        setBarMaybeNA(progressDistanceWalk, scores.getDistanceWalked());
        setBarMaybeNA(progressMobility,     scores.getMobility());
        setBarMaybeNA(progressSleep,        scores.getSleep());
        setBarMaybeNA(progressSocialMedia,  scores.getSocialMediaUsage());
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

    private void likeCurrentUser() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null || userList.isEmpty() || currentUserIndex >= userList.size()) return;

        UserDto likedUser = userList.get(currentUserIndex);
        String currentUserId = currentUser.getUid();
        String likedUserId = likedUser.getUserID();

        Map<String, Object> likeData = new HashMap<>();
        likeData.put("likerId", currentUserId);
        likeData.put("likedUserId", likedUserId);
        likeData.put("timestamp", new Date());

        FirebaseFirestore.getInstance().collection("likes")
                .add(likeData)
                .addOnSuccessListener(doc -> {
                    Toast.makeText(this, "Liked " + likedUser.getFirstName() + " ❤️", Toast.LENGTH_SHORT).show();
                    checkForMatch(currentUserId, likedUserId);
                    if (currentUserIndex < userList.size() - 1) {
                        currentUserIndex++;
                        displayCurrentUser();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving like", e);
                    Toast.makeText(this, "Error saving like", Toast.LENGTH_SHORT).show();
                });
    }

    private void checkForMatch(String userId1, String userId2) {
        FirebaseFirestore.getInstance().collection("likes")
                .whereEqualTo("likerId", userId2)
                .whereEqualTo("likedUserId", userId1)
                .get()
                .addOnSuccessListener(snaps -> {
                    if (!snaps.isEmpty()) {
                        createMatch(userId1, userId2);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error checking for match", e));
    }

    private void createMatch(String userId1, String userId2) {
        Map<String, Object> matchData = new HashMap<>();
        List<String> participants = new ArrayList<>();
        participants.add(userId1);
        participants.add(userId2);
        matchData.put("participants", participants);
        matchData.put("timestamp", new Date());
        matchData.put("isActive", true);

        FirebaseFirestore.getInstance().collection("matches")
                .add(matchData)
                .addOnSuccessListener(doc -> {
                    Toast.makeText(this, "🎉 It's a Match! You can now chat!", Toast.LENGTH_LONG).show();
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error creating match", e));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNavigation != null) {
            bottomNavigation.setSelectedItemId(R.id.nav_discovery);
        }
    }

    // ====================== 以下为“无数据占位（斜杠条纹）”辅助：不改变原功能与注释 ======================

    /** 字段存在（包括值=0）则正常显示；为 null 时显示斜杠条纹 N/A 占位 */
    private void setBarMaybeNA(ProgressBar pb, @Nullable Number val) {
        if (val == null) {
            applyNA(pb);
        } else {
            clearNA(pb);
            float v01 = safe01f(val);
            pb.setProgress(Math.round(v01 * 100));
        }
    }

    /** 字段缺失/为 null 时，显示“无数据”占位（斜杠条纹 + 前景半透明） */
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

        // 斜杠条纹背景（无红框），更易与“正常的 0%”区分
        Drawable stripeBackground = makeDiagonalStripeDrawable(
                Color.parseColor("#E6E6E6"),   // 条纹颜色（浅灰）
                Color.parseColor("#F7F7F7"),   // 底色（更浅的灰）
                4,                              // 条纹宽度（dp）
                45f,                            // 斜杠角度
                3                               // 圆角（dp）
        );

        // 前景半透明，弱化视觉（与有数据时区分）
        if (pb.getProgressDrawable() != null) {
            pb.getProgressDrawable().setAlpha(70);
        }

        if (Build.VERSION.SDK_INT >= 16) {
            pb.setBackground(stripeBackground);
        } else {
            pb.setBackgroundDrawable(stripeBackground);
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

    // 生成“斜杠条纹”圆角背景：可平铺的 pattern
    private Drawable makeDiagonalStripeDrawable(int stripeColor, int bgColor,
                                                int stripeWidthDp, float angleDeg, int cornerRadiusDp) {
        final int tile = dp(20); // 基本瓷砖尺寸
        final int stripeW = dp(stripeWidthDp);
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(tile, tile, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);

        // 铺底色
        android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRect(0, 0, tile, tile, paint);

        // 旋转画布画“竖直条”，旋回即为斜杠
        canvas.save();
        canvas.rotate(angleDeg, tile / 2f, tile / 2f);
        paint.setColor(stripeColor);

        int step = stripeW * 2; // 条纹间隔 = 2 倍条纹宽，清晰
        for (int x = -tile; x < tile * 2; x += step) {
            canvas.drawRect(x, -tile, x + stripeW, tile * 2f, paint);
        }
        canvas.restore();

        // 用 BitmapShader 平铺
        android.graphics.BitmapShader shader = new android.graphics.BitmapShader(
                bmp, android.graphics.Shader.TileMode.REPEAT, android.graphics.Shader.TileMode.REPEAT);

        float r = dp(cornerRadiusDp);
        float[] radii = new float[]{r, r, r, r, r, r, r, r};
        android.graphics.drawable.ShapeDrawable sd =
                new android.graphics.drawable.ShapeDrawable(new android.graphics.drawable.shapes.RoundRectShape(radii, null, null));
        sd.getPaint().setShader(shader);

        return sd;
    }

    // 记录进度条原始样式
    private static class OrigStyle {
        Drawable bg;
        Drawable progressDrawable;
        int alpha = 255;
    }

    private static float safe01f(Number n) {
        if (n == null) return 0f;
        double v = n.doubleValue();
        if (v < 0) v = 0;
        if (v > 1) v = 1;
        return (float) v;
    }

    private int dp(int dp){
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }



}
