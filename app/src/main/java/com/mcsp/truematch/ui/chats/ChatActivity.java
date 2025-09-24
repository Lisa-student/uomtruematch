package com.mcsp.truematch.ui.chats;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.MessageDto;
import com.mcsp.truematch.data.repository.ChatRepository;
import com.mcsp.truematch.data.repository.SessionManager;

import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ChatAdapter adapter;
    private EditText inputMessage;
    private Button btnSend;

    private ChatRepository chatRepository;
    private String currentUserId;
    private String otherUserId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        recyclerView = findViewById(R.id.recyclerChat);
        inputMessage = findViewById(R.id.inputMessage);
        btnSend = findViewById(R.id.btnSend);
        chatRepository = new ChatRepository();

        currentUserId = SessionManager.getLoggedInUser().getUid();
        otherUserId = getIntent().getStringExtra("receiverId");
        if (otherUserId == null) {
            finish(); // no user passed
            return;
        }

        // Setup RecyclerView
        adapter = new ChatAdapter(currentUserId);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Listen for messages in real-time
        chatRepository.listenForMessages(currentUserId, otherUserId, (snapshots, e) -> {
            if (e != null || snapshots == null) return;

            List<MessageDto> msgs = new ArrayList<>();
            for (DocumentSnapshot doc : snapshots) {
                MessageDto m = doc.toObject(MessageDto.class);
                if (m != null) msgs.add(m);
            }
            adapter.setMessages(msgs);
            recyclerView.scrollToPosition(msgs.size() - 1);
        });

        String chatId = chatRepository.getChatId(currentUserId, otherUserId);
        chatRepository.markChatAsRead(chatId);

        // Handle sending
        btnSend.setOnClickListener(v -> {
            String text = inputMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                chatRepository.checkAndSendMessage(currentUserId, otherUserId, text);
                inputMessage.setText("");
            }
        });
    }

}
