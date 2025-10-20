// com/mcsp/truematch/ui/dates/DateScheduleActivity.java
package com.mcsp.truematch.ui.dates;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.DateRepository;
import com.mcsp.truematch.data.repository.SessionManager;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * 发送 Date 邀请页：
 * 1) DateRepository：过期旧 pending + 新建 pending（返回 inviteId）
 * 2) 往 chats/{chatId}/messages 写 type="date_invite" 的消息（携带 inviteId/time/location）
 * 3) 更新 chats 根文档（lastMessage / unreadBy / lastTimestamp）
 */
public class DateScheduleActivity extends AppCompatActivity {

    private String receiverId, receiverName;
    private ChatRepository chatRepository;
    private DateRepository dateRepository;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_date_schedule);

        chatRepository = new ChatRepository();
        dateRepository = new DateRepository();

        receiverId   = getIntent().getStringExtra("receiverId");
        receiverName = getIntent().getStringExtra("receiverName");

        TextView tvTitle = findViewById(R.id.tvScheduleTitle);
        tvTitle.setText("Date with " + (receiverName == null ? "" : receiverName));

        ImageButton btnBack = findViewById(R.id.btnScheduleBack);
        btnBack.setOnClickListener(v -> finish());

        EditText etTime = findViewById(R.id.etTime);
        EditText etLocation = findViewById(R.id.etLocation);
        Button btnSend = findViewById(R.id.btnSendSchedule);

        // 从详情卡“编辑”回填（可选）
        etTime.setText(getIntent().getStringExtra("prefill_time"));
        etLocation.setText(getIntent().getStringExtra("prefill_place"));

        btnSend.setOnClickListener(v -> {
            String timeText = etTime.getText().toString().trim();
            String location = etLocation.getText().toString().trim();
            if (timeText.isEmpty() || location.isEmpty()) {
                toast("Please enter time and location");
                return;
            }
            String inviterId = SessionManager.getLoggedInUser().getUid();
            if (receiverId == null || receiverId.isEmpty()) {
                toast("Invalid receiver");
                return;
            }

            // 1) 过期旧 + 新建 pending，并拿到新 inviteId
            dateRepository.sendInviteAndExpireOldReturnId(
                    inviterId, receiverId, timeText, location,
                    new DateRepository.InviteIdCallback() {
                        @Override
                        public void onSuccess(@NonNull String inviteDocId) {
                            // 2) 写聊天消息
                            sendDateInviteChatMessage(inviterId, receiverId, inviteDocId, timeText, location);
                        }
                        @Override
                        public void onError(@NonNull Exception e) {
                            toast("Send failed: " + e.getMessage());
                        }
                    }
            );
        });
    }

    /** 往 chats/{chatId}/messages 写入 date_invite 消息，并更新 chats 根文档 */
    private void sendDateInviteChatMessage(@NonNull String senderId,
                                           @NonNull String receiverId,
                                           @NonNull String inviteDocId,
                                           @NonNull String timeIso,
                                           @NonNull String location) {

        String chatId = chatRepository.getChatId(senderId, receiverId);
        DocumentReference chatRef = db.collection("chats").document(chatId);

        Map<String, Object> msg = new HashMap<>();
        msg.put("senderId",  senderId);
        msg.put("type",      "date_invite");
        msg.put("text",      "");
        msg.put("timestamp", Timestamp.now());

        Map<String, Object> date = new HashMap<>();
        date.put("timeIso",  timeIso);
        date.put("location", location);
        msg.put("date", date);
        msg.put("inviteId", inviteDocId);

        chatRef.collection("messages").add(msg)
                .addOnSuccessListener(doc -> {
                    Map<String, Object> chatData = new HashMap<>();
                    chatData.put("lastMessage", "[Date invitation]");
                    chatData.put("lastTimestamp", Timestamp.now());
                    chatData.put("participants", Arrays.asList(senderId, receiverId));
                    chatData.put("unreadBy", receiverId);
                    chatRef.set(chatData, SetOptions.merge())
                            .addOnSuccessListener(unused -> {
                                toast("Invitation sent");
                                finish(); // 回到聊天页
                            })
                            .addOnFailureListener(e -> toast("Chat update failed: " + e.getMessage()));
                })
                .addOnFailureListener(e -> toast("Message send failed: " + e.getMessage()));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
