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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_TEXT_ME = 1;
    private static final int TYPE_TEXT_OTHER = 2;
    private static final int TYPE_DATE_SENT_COMPACT = 3; // 我发出-收起
    private static final int TYPE_DATE_SENT_DETAILS = 4; // 我发出-展开
    private static final int TYPE_DATE_RECEIVED = 5; // 我收到

    private final String myUid;
    private final Set<String> expandedInviteIds = new HashSet<>();
    private List<MessageDto> data = new ArrayList<>();
    private String activeMyInviteId = null;
    private String activeOtherInviteId = null;
    private OnInviteActionListener inviteListener;

    public ChatAdapter(String myUid) {
        this.myUid = myUid;
        setHasStableIds(true);
    }

    private static String formatTime(Timestamp ts) {
        if (ts == null) return "";
        try {
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(ts.toDate());
        } catch (Exception e) {
            return "";
        }
    }

    public void setActiveOtherInviteId(String id) {
        this.activeOtherInviteId = id;
        notifyDataSetChanged();
    }

    public void setMessages(List<MessageDto> msgs) {
        this.data = (msgs != null) ? msgs : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setActiveMyInviteId(String inviteId) {
        this.activeMyInviteId = inviteId;
        if (inviteId != null) {
            expandedInviteIds.clear();
            expandedInviteIds.add(inviteId);
        }
        notifyDataSetChanged();
    }

    public void setInviteExpanded(@NonNull String inviteId, boolean expanded) {
        if (expanded) expandedInviteIds.add(inviteId);
        else expandedInviteIds.remove(inviteId);
        notifyDataSetChanged();
    }

    public void setInviteActionListener(OnInviteActionListener l) {
        this.inviteListener = l;
    }

    @Override
    public int getItemViewType(int position) {
        MessageDto m = data.get(position);
        if ("date_invite".equals(m.getType())) {
            boolean mine = m.getSenderId() != null && m.getSenderId().equals(myUid);
            if (mine) {
                String id = m.getInviteId();
                boolean expanded = id != null && expandedInviteIds.contains(id);
                return expanded ? TYPE_DATE_SENT_DETAILS : TYPE_DATE_SENT_COMPACT;
            } else {
                return TYPE_DATE_RECEIVED;
            }
        }
        boolean mine = m.getSenderId() != null && m.getSenderId().equals(myUid);
        return mine ? TYPE_TEXT_ME : TYPE_TEXT_OTHER;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_DATE_SENT_COMPACT) {
            return new SentCompactVH(inf.inflate(R.layout.item_message_date_sent, parent, false));
        } else if (viewType == TYPE_DATE_SENT_DETAILS) {
            return new SentDetailsVH(inf.inflate(R.layout.item_message_date_sent_details, parent, false));
        } else if (viewType == TYPE_DATE_RECEIVED) {
            return new ReceivedVH(inf.inflate(R.layout.item_message_date_invite, parent, false));
        } else if (viewType == TYPE_TEXT_ME) {
            return new TextVH(inf.inflate(R.layout.item_message_sent, parent, false));
        } else {
            return new TextVH(inf.inflate(R.layout.item_message_received, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
        MessageDto m = data.get(position);

        if (h instanceof SentCompactVH) {
            boolean enabled = isMyInviteActive(m);
            ((SentCompactVH) h).bind(m, inviteListener, enabled);
        } else if (h instanceof SentDetailsVH) {
            boolean enabled = isMyInviteActive(m);
            ((SentDetailsVH) h).bind(m, inviteListener, enabled);
        } else if (h instanceof ReceivedVH) {
            ((ReceivedVH) h).bind(m, inviteListener, activeOtherInviteId);
        } else if (h instanceof TextVH) {
            ((TextVH) h).bind(m);
        }
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    private boolean isMyInviteActive(MessageDto m) {
        return "date_invite".equals(m.getType()) && m.getSenderId() != null && m.getSenderId().equals(myUid) && m.getInviteId() != null && m.getInviteId().equals(activeMyInviteId);
    }

    // ================== 各种 ViewHolder ==================

    public interface OnInviteActionListener {
        void onViewDetails(@NonNull MessageDto inviteMsg);

        void onEditDate(@NonNull MessageDto inviteMsg);

        void onAccept(@NonNull MessageDto inviteMsg);

        void onDecline(@NonNull MessageDto inviteMsg);

        void onCheckIn(@NonNull MessageDto inviteMsg);
    }

    static class TextVH extends RecyclerView.ViewHolder {
        TextView tvMessage, tvTime;

        TextVH(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
        }

        void bind(MessageDto m) {
            if (tvMessage != null) tvMessage.setText(m.getText() == null ? "" : m.getText());
            if (tvTime != null) tvTime.setText(formatTime(m.getTimestamp()));
        }
    }

    /**
     * 我发出 - 收起
     */
    static class SentCompactVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation, tvWaiting;
        View btnMore;

        SentCompactVH(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvInviteTime);
            tvLocation = itemView.findViewById(R.id.tvInviteLocation);
            tvWaiting = itemView.findViewById(R.id.tvWaiting);
            btnMore = itemView.findViewById(R.id.btnMore);
        }

        void bind(MessageDto m, OnInviteActionListener l, boolean enabled) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso") != null ? String.valueOf(date.get("timeIso")) : "-";
            String loc = date != null && date.get("location") != null ? String.valueOf(date.get("location")) : "-";

            if (tvTime != null) tvTime.setText("Time: " + time);
            if (tvLocation != null) tvLocation.setText("Location: " + loc);

            // 根据消息 status 显示“waiting/accepted/declined”
            String status = m.getStatus() == null ? "pending" : m.getStatus().toLowerCase(Locale.ROOT);
            if (tvWaiting != null) {
                tvWaiting.setVisibility(View.VISIBLE);
                if ("accepted".equals(status)) {
                    tvWaiting.setText("Accepted");
                } else if ("declined".equals(status)) {
                    tvWaiting.setText("Declined");
                } else {
                    tvWaiting.setText("waiting for response...");
                }
            }

            // 置灰与禁用（只有当前有效邀请可交互）
            itemView.setAlpha(enabled ? 1f : 0.45f);
            if (btnMore != null) {
                btnMore.setEnabled(enabled);
                if (enabled) {
                    btnMore.setOnClickListener(v -> new AlertDialog.Builder(itemView.getContext()).setTitle("Date details").setMessage("Time: " + time + "\nLocation: " + loc).setPositiveButton("OK", (d, w) -> {
                        if (l != null) l.onViewDetails(m);
                    }).show());
                } else {
                    btnMore.setOnClickListener(null);
                }
            }
        }
    }

    /**
     * 我发出 - 展开
     */
    static class SentDetailsVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation;
        View btnCheckIn;
        View clickableCard;

        SentDetailsVH(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvInviteTime);
            tvLocation = itemView.findViewById(R.id.tvInviteLocation);
            btnCheckIn = itemView.findViewById(R.id.btnCheckIn);
            clickableCard = itemView.findViewById(R.id.cardClickableArea);
            if (clickableCard == null) clickableCard = itemView;
        }

        void bind(MessageDto m, OnInviteActionListener l, boolean enabled) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso") != null ? String.valueOf(date.get("timeIso")) : "-";
            String loc = date != null && date.get("location") != null ? String.valueOf(date.get("location")) : "-";

            if (tvTime != null) tvTime.setText(time);
            if (tvLocation != null) tvLocation.setText(loc);

            itemView.setAlpha(enabled ? 1f : 0.45f);

            if (btnCheckIn != null) {
                btnCheckIn.setEnabled(enabled);
                btnCheckIn.setOnClickListener(enabled ? v -> {
                    if (l != null) l.onCheckIn(m);
                } : null);
            }
            if (clickableCard != null) {
                clickableCard.setEnabled(enabled);
                clickableCard.setOnClickListener(enabled ? v -> {
                    if (l != null) l.onEditDate(m);
                } : null);
            }
        }
    }

    /**
     * 我收到（Time/Place + Accept/Decline）
     */
    static class ReceivedVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation;
        Button btnAccept, btnDecline;

        ReceivedVH(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvInviteTime);
            tvLocation = itemView.findViewById(R.id.tvInviteLocation);
            btnAccept = itemView.findViewById(R.id.btnAccept);
            btnDecline = itemView.findViewById(R.id.btnDecline);
        }

        void bind(MessageDto m, OnInviteActionListener l, String activeOtherInviteId) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso") != null ? String.valueOf(date.get("timeIso")) : "-";
            String loc = date != null && date.get("location") != null ? String.valueOf(date.get("location")) : "-";
            if (tvTime != null) tvTime.setText(time);
            if (tvLocation != null) tvLocation.setText(loc);

            String status = m.getStatus() == null ? "pending" : m.getStatus().toLowerCase(Locale.ROOT);

            // 如果这条邀请已经被处理（accepted/declined），按钮禁用
            if (!"pending".equals(status)) {
                itemView.setAlpha(0.5f);
                if (btnAccept != null) {
                    btnAccept.setEnabled(false);
                    btnAccept.setOnClickListener(null);
                }
                if (btnDecline != null) {
                    btnDecline.setEnabled(false);
                    btnDecline.setOnClickListener(null);
                }
                return;
            }

            boolean isLatest = m.getInviteId() != null && m.getInviteId().equals(activeOtherInviteId);

            // 只有“最新收到”的 pending 可操作
            itemView.setAlpha(isLatest ? 1.0f : 0.5f);
            if (btnAccept != null) {
                btnAccept.setEnabled(isLatest);
                btnAccept.setOnClickListener(isLatest && l != null ? v -> l.onAccept(m) : null);
            }
            if (btnDecline != null) {
                btnDecline.setEnabled(isLatest);
                btnDecline.setOnClickListener(isLatest && l != null ? v -> l.onDecline(m) : null);
            }
        }
    }
}
