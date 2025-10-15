package com.mcsp.truematch.ui.dates;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.mcsp.truematch.R;

public class DateScheduleActivity extends AppCompatActivity {

    private String receiverId, receiverName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_date_schedule);

        receiverId = getIntent().getStringExtra("receiverId");
        receiverName = getIntent().getStringExtra("receiverName");

        TextView tvTitle = findViewById(R.id.tvScheduleTitle);
        tvTitle.setText("Date with " + (receiverName == null ? "" : receiverName));

        ImageButton btnBack = findViewById(R.id.btnScheduleBack);
        btnBack.setOnClickListener(v -> finish());

        EditText etTime = findViewById(R.id.etTime);
        EditText etLocation = findViewById(R.id.etLocation);
        Button btnSend = findViewById(R.id.btnSendSchedule);

        // 先只做 UI（点击后返回或提示）
        btnSend.setOnClickListener(v -> {
            // TODO: 后续在这里保存/发送 schedule
            finish();
        });
    }
}

