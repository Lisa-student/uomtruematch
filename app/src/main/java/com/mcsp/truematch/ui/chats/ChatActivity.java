package com.mcsp.truematch.ui.chats;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.MessageDto;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.SessionManager;
import com.mcsp.truematch.ui.dates.DateScheduleActivity;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;
import androidx.annotation.NonNull;

public class ChatActivity extends AppCompatActivity {

    // Header
    private ImageButton btnBack;
    private ImageButton btnSchedule;
    private TextView tvTitleName;
    private CircleImageView imgAvatar;

    // Chat body
    private RecyclerView recyclerView;
    private ChatAdapter adapter;
    private EditText inputMessage;
    private Button btnSend;

    private ChatRepository chatRepository;
    private String currentUserId;
    private String otherUserId;
    private String otherUserName; // 可能从 intent 传入；若为空则再查库

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        chatRepository = new ChatRepository();
        currentUserId = SessionManager.getLoggedInUser().getUid();

        // ===== 获取参数 =====
        otherUserId = getIntent().getStringExtra("receiverId");
        otherUserName = getIntent().getStringExtra("receiverName");
        if (otherUserId == null || otherUserId.isEmpty()) {
            finish();
            return;
        }

        // ===== 绑定 Header 视图 =====
        btnBack     = findViewById(R.id.btnBack);
        btnSchedule = findViewById(R.id.btnSchedule);
        tvTitleName = findViewById(R.id.tvTitleName);
        imgAvatar   = findViewById(R.id.imgAvatar);

        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        if (tvTitleName != null) {
            if (otherUserName != null && !otherUserName.isEmpty()) {
                tvTitleName.setText(otherUserName);
            } else {
                FirebaseFirestore.getInstance()
                        .collection("users").document(otherUserId)
                        .get()
                        .addOnSuccessListener(d -> {
                            String first = d.getString("firstName");
                            String last  = d.getString("lastName");
                            otherUserName = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
                            tvTitleName.setText(otherUserName.isEmpty() ? "Unknown" : otherUserName);
                        });
            }
        }

        if (imgAvatar != null) {
            FirebaseFirestore.getInstance()
                    .collection("users").document(otherUserId)
                    .get()
                    .addOnSuccessListener(d -> {
                        String b64 = d.getString("profilePictureBase64");
                        if (b64 != null && !b64.isEmpty()) {
                            String url = b64.startsWith("http") ? b64 :
                                    (b64.startsWith("data:image") ? b64 : "data:image/*;base64," + b64);
                            Glide.with(this)
                                    .load(url)
                                    .placeholder(R.drawable.ic_avatar_placeholder)
                                    .error(R.drawable.ic_avatar_placeholder)
                                    .into(imgAvatar);
                        } else {
                            imgAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
                        }
                    });
        }

        if (btnSchedule != null) {
            btnSchedule.setOnClickListener(v -> {
                Intent i = new Intent(this, DateScheduleActivity.class);
                i.putExtra("receiverId", otherUserId);
                i.putExtra("receiverName",
                        otherUserName != null ? otherUserName :
                                (tvTitleName != null ? tvTitleName.getText().toString() : ""));
                startActivity(i);
            });
        }

        // ===== 绑定聊天主体视图（只初始化一次） =====
        recyclerView = findViewById(R.id.recyclerChat);
        inputMessage = findViewById(R.id.inputMessage);
        btnSend      = findViewById(R.id.btnSend);

        adapter = new ChatAdapter(currentUserId);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true); // 打开页面时默认滚到底
        recyclerView.setLayoutManager(lm);
        recyclerView.setAdapter(adapter);
        adapter.setInviteActionListener(new ChatAdapter.OnInviteActionListener() {
            @Override public void onViewDetails(@NonNull MessageDto msg) {
                // 展开为图三
                if (msg.getInviteId() != null) {
                    adapter.setInviteExpanded(msg.getInviteId(), true);
                }
            }

            @Override public void onEditDate(@NonNull MessageDto msg) {
                // 跳回“发送/编辑”页，预填时间地点
                Intent i = new Intent(ChatActivity.this, DateScheduleActivity.class);
                i.putExtra("receiverId", otherUserId);
                i.putExtra("receiverName", otherUserName);
                if (msg.getInviteId() != null) i.putExtra("inviteId", msg.getInviteId());
                if (msg.getDate() != null) {
                    Object t = msg.getDate().get("timeIso");
                    Object p = msg.getDate().get("location");
                    i.putExtra("prefill_time", t == null ? "" : String.valueOf(t));
                    i.putExtra("prefill_place", p == null ? "" : String.valueOf(p));
                }
                startActivity(i);
            }

            @Override public void onAccept(@NonNull MessageDto msg) {
                // TODO: chatRepository.respondToDateInvite(msg.getInviteId(), "accepted", currentUserId, otherUserId, cb)
            }

            @Override public void onDecline(@NonNull MessageDto msg) {
                // TODO: chatRepository.respondToDateInvite(msg.getInviteId(), "declined", currentUserId, otherUserId, cb)
            }

            @Override public void onCheckIn(@NonNull MessageDto msg) {
                // 先占位：你可以弹 Toast 即可
                // Toast.makeText(ChatActivity.this, "Check-in (coming soon)", Toast.LENGTH_SHORT).show();
            }
        });



        // ===== WindowInsets：自动避开状态栏/挖孔/手势条 =====
        final View root       = findViewById(R.id.chatRoot);     // ConstraintLayout 根
        final View headerCard = findViewById(R.id.chatHeader);   // 顶部卡片
        final View messageBar = findViewById(R.id.messageBar);   // 底部输入栏

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.navigationBars());

            // 顶部：把 header 下移出状态栏/挖孔，并多留 8dp
            if (headerCard != null) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) headerCard.getLayoutParams();
                int extraTop = dp(8);
                lp.topMargin = Math.max(lp.topMargin, bars.top + extraTop);
                headerCard.setLayoutParams(lp);
            }

            // 底部：输入栏避开手势条，并多留 8dp
            if (messageBar != null) {
                ViewGroup.MarginLayoutParams lp =
                        (ViewGroup.MarginLayoutParams) messageBar.getLayoutParams();
                int extraBottom = dp(8);
                lp.bottomMargin = Math.max(lp.bottomMargin, bars.bottom + extraBottom);
                messageBar.setLayoutParams(lp);
            }

            return insets; // 不消费，继续传递给子视图
        });

        // ===== 实时监听消息 =====
        chatRepository.listenForMessages(currentUserId, otherUserId, (snapshots, e) -> {
            if (e != null || snapshots == null) return;

            List<MessageDto> msgs = new ArrayList<>();
            for (DocumentSnapshot doc : snapshots) {
                MessageDto m = doc.toObject(MessageDto.class);
                if (m != null) msgs.add(m);
            }
            adapter.setMessages(msgs);
            String latestMyInviteId = null;
            for (int i = msgs.size() - 1; i >= 0; i--) {
                MessageDto m = msgs.get(i);
                if ("date_invite".equals(m.getType())
                        && currentUserId.equals(m.getSenderId())) {
                    latestMyInviteId = m.getInviteId(); // createDateInvite 时写进去的 id
                    break;
                }
            }
            adapter.setActiveMyInviteId(latestMyInviteId);

            String latestOtherInviteId = null;
            for (int i = msgs.size() - 1; i >= 0; i--) {
                MessageDto m = msgs.get(i);
                if ("date_invite".equals(m.getType()) && otherUserId.equals(m.getSenderId())) {
                    latestOtherInviteId = m.getInviteId();
                    break;
                }
            }
            adapter.setActiveOtherInviteId(latestOtherInviteId);

            if (!msgs.isEmpty()) recyclerView.scrollToPosition(msgs.size() - 1);
        });

        // 标记已读
        chatRepository.markChatAsRead(chatRepository.getChatId(currentUserId, otherUserId));

        // 发送消息
        btnSend.setOnClickListener(v -> {
            String text = inputMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                chatRepository.checkAndSendMessage(currentUserId, otherUserId, text);
                inputMessage.setText("");
            }
        });
    }

    private int dp(int d) {
        return Math.round(getResources().getDisplayMetrics().density * d);
    }
}
