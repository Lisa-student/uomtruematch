package com.mcsp.truematch.ui.discovery;


import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.mcsp.truematch.R;
import com.mcsp.truematch.ui.chats.ChatActivity;

public class DiscoveryActivity extends AppCompatActivity {

    private static final String TEST_RECEIVER_ID = "u24CKoFUqDalxNYqvWppoSLT3JS2";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_discovery);

        TextView tv = findViewById(R.id.tvDiscovery);
        tv.setText("🎉 Welcome to Discovery Page!");

        Button btnStartChat = findViewById(R.id.btnStartChat);
        btnStartChat.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra("receiverId", TEST_RECEIVER_ID);
            startActivity(intent);
        });
    }

}

