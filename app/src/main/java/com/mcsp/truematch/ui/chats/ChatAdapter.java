// com/mcsp/truematch/ui/chats/ChatAdapter.java
package com.mcsp.truematch.ui.chats;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.Timestamp;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.MessageDto;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_TEXT_ME         = 1;
    private static final int TYPE_TEXT_OTHER      = 2;
    private static final int TYPE_DATE_SENT       = 3; // 我发出的 invitation
    private static final int TYPE_DATE_RECEIVED   = 4; // 别人发给我的 invitation

    private final String myUid;
    private List<MessageDto> data = new ArrayList<>();

    /** 接受/拒绝 的回调（可选） */
    public interface OnInviteActionListener {
        void onAccept(@NonNull MessageDto inviteMsg);
        void onDecline(@NonNull MessageDto inviteMsg);
    }
    private OnInviteActionListener inviteActionListener;
    public void setInviteActionListener(OnInviteActionListener l) { this.inviteActionListener = l; }

    public ChatAdapter(String myUid) { this.myUid = myUid; }

    public void setMessages(List<MessageDto> msgs) {
        this.data = (msgs != null) ? msgs : new ArrayList<>();
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        MessageDto m = data.get(position);
        if ("date_invite".equals(m.getType())) {
            boolean mine = m.getSenderId() != null && m.getSenderId().equals(myUid);
            return mine ? TYPE_DATE_SENT : TYPE_DATE_RECEIVED;
        }
        boolean mine = m.getSenderId() != null && m.getSenderId().equals(myUid);
        return mine ? TYPE_TEXT_ME : TYPE_TEXT_OTHER;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_DATE_SENT) {
            return new InviteSentVH(inf.inflate(R.layout.item_message_date_sent, parent, false));
        } else if (viewType == TYPE_DATE_RECEIVED) {
            return new InviteReceivedVH(inf.inflate(R.layout.item_message_date_invite, parent, false));
        } else if (viewType == TYPE_TEXT_ME) {
            return new TextVH(inf.inflate(R.layout.item_message_sent, parent, false));
        } else {
            return new TextVH(inf.inflate(R.layout.item_message_received, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
        MessageDto m = data.get(position);
        if (h instanceof InviteSentVH) {
            ((InviteSentVH) h).bind(m);
        } else if (h instanceof InviteReceivedVH) {
            ((InviteReceivedVH) h).bind(m, inviteActionListener);
        } else if (h instanceof TextVH) {
            ((TextVH) h).bind(m);
        }
    }

    @Override
    public int getItemCount() { return data.size(); }

    // ====== 文本消息（通用） ======
    static class TextVH extends RecyclerView.ViewHolder {
        TextView tvMessage, tvTime;
        TextVH(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime    = itemView.findViewById(R.id.tvTime);
        }
        void bind(MessageDto m) {
            if (tvMessage != null) tvMessage.setText(m.getText() == null ? "" : m.getText());
            if (tvTime != null)    tvTime.setText(formatTime(m.getTimestamp()));
        }
    }

    // ====== 发送方卡片（Invitation sent ! + 省略号） ======
    static class InviteSentVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation, tvWaiting;  // tvWaiting 可为空（如果布局里没有）
        View btnMore;

        InviteSentVH(@NonNull View itemView) {
            super(itemView);
            tvTime      = itemView.findViewById(R.id.tvInviteTime);
            tvLocation  = itemView.findViewById(R.id.tvInviteLocation);
            tvWaiting   = itemView.findViewById(R.id.tvWaiting);
            btnMore     = itemView.findViewById(R.id.btnMore);
        }

        void bind(MessageDto m) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso")   != null ? String.valueOf(date.get("timeIso"))   : "-";
            String loc  = date != null && date.get("location")  != null ? String.valueOf(date.get("location"))  : "-";
            if (tvTime != null)     tvTime.setText("Time: " + time);
            if (tvLocation != null) tvLocation.setText("Location: " + loc);
            if (tvWaiting != null)  tvWaiting.setVisibility(View.VISIBLE);

            if (btnMore != null) {
                btnMore.setOnClickListener(v ->
                        new AlertDialog.Builder(itemView.getContext())
                                .setTitle("Date details")
                                .setMessage("Time: " + time + "\nLocation: " + loc)
                                .setPositiveButton("OK", null)
                                .show()
                );
            }
        }
    }

    // ====== 接收方卡片（Time/Place + Accept/Decline） ======
    static class InviteReceivedVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation;
        Button btnAccept, btnDecline;

        InviteReceivedVH(@NonNull View itemView) {
            super(itemView);
            tvTime     = itemView.findViewById(R.id.tvInviteTime);
            tvLocation = itemView.findViewById(R.id.tvInviteLocation);
            btnAccept  = itemView.findViewById(R.id.btnAccept);
            btnDecline = itemView.findViewById(R.id.btnDecline);
        }

        void bind(MessageDto m, OnInviteActionListener listener) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso")   != null ? String.valueOf(date.get("timeIso"))   : "-";
            String loc  = date != null && date.get("location")  != null ? String.valueOf(date.get("location"))  : "-";
            if (tvTime != null)     tvTime.setText(time);
            if (tvLocation != null) tvLocation.setText(loc);

            if (btnAccept != null)  btnAccept.setOnClickListener(v -> {
                if (listener != null) listener.onAccept(m);
            });
            if (btnDecline != null) btnDecline.setOnClickListener(v -> {
                if (listener != null) listener.onDecline(m);
            });
        }
    }

    // ====== 工具：时间格式化 ======
    private static String formatTime(Timestamp ts) {
        if (ts == null) return "";
        try {
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(ts.toDate());
        } catch (Exception e) {
            return "";
        }
    }
}
