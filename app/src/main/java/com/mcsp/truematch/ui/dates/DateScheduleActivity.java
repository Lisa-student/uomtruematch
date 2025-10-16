// com/mcsp/truematch/ui/dates/DateScheduleActivity.java
package com.mcsp.truematch.ui.dates;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.mcsp.truematch.R;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.SessionManager;

public class DateScheduleActivity extends AppCompatActivity {

    private String receiverId, receiverName;
    private ChatRepository chatRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_date_schedule);

        chatRepository = new ChatRepository();

        receiverId   = getIntent().getStringExtra("receiverId");
        receiverName = getIntent().getStringExtra("receiverName");

        TextView tvTitle = findViewById(R.id.tvScheduleTitle);
        tvTitle.setText("Date with " + (receiverName == null ? "" : receiverName));

        ImageButton btnBack = findViewById(R.id.btnScheduleBack);
        btnBack.setOnClickListener(v -> finish());

        EditText etTime = findViewById(R.id.etTime);
        EditText etLocation = findViewById(R.id.etLocation);
        Button btnSend = findViewById(R.id.btnSendSchedule);
        // 预填（从聊天页详情卡回来的情况）
        etTime.setText(getIntent().getStringExtra("prefill_time"));
        etLocation.setText(getIntent().getStringExtra("prefill_place"));

        btnSend.setOnClickListener(v -> {
            String timeText = etTime.getText().toString().trim();
            String location = etLocation.getText().toString().trim();
            if (timeText.isEmpty() || location.isEmpty()) {
                Toast.makeText(this, "Please enter time and location", Toast.LENGTH_SHORT).show();
                return;
            }
            String inviterId = SessionManager.getLoggedInUser().getUid();
            if (receiverId == null || receiverId.isEmpty()) {
                Toast.makeText(this, "Invalid receiver", Toast.LENGTH_SHORT).show();
                return;
            }

            // 这里直接用用户输入当做 timeIso；后续可改为真正的 ISO8601
            chatRepository.createDateInvite(inviterId, receiverId, timeText, location, e -> {
                if (e == null) {
                    Toast.makeText(this, "Invitation sent", Toast.LENGTH_SHORT).show();
                    finish(); // 返回聊天页，实时监听会显示“Invitation sent!”卡片
                } else {
                    Toast.makeText(this, "Send failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}
