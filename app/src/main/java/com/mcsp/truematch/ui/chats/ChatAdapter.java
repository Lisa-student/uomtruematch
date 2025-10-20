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

    private static final int TYPE_TEXT_ME           = 1;
    private static final int TYPE_TEXT_OTHER        = 2;
    private static final int TYPE_DATE_SENT_COMPACT = 3; // 我发出-收起（Invitation sent + …）
    private static final int TYPE_DATE_SENT_DETAILS = 4; // 我发出-展开（Time/Place + Check in）
    private static final int TYPE_DATE_RECEIVED     = 5; // 我收到（Time/Place + Accept/Decline）

    private final String myUid;
    private List<MessageDto> data = new ArrayList<>();

    /** 记录哪些 inviteId 处于“展开”状态（仅对发送方生效） */
    private final Set<String> expandedInviteIds = new HashSet<>();

    /** 当前唯一允许交互的“我发出的邀请”的 id（旧的将自动变灰且不可点） */
    private String activeMyInviteId = null;
    private String activeOtherInviteId = null;
    public void setActiveOtherInviteId(String id) {
        this.activeOtherInviteId = id;
        notifyDataSetChanged();
    }

    public ChatAdapter(String myUid) { this.myUid = myUid; }

    public void setMessages(List<MessageDto> msgs) {
        this.data = (msgs != null) ? msgs : new ArrayList<>();
        notifyDataSetChanged();
    }

    /** 设置唯一有效的邀请 id；可选：清理其他展开状态，仅保留这一条 */
    public void setActiveMyInviteId(String inviteId) {
        this.activeMyInviteId = inviteId;
        // 仅保留当前有效的展开（可按需注释掉）
        if (inviteId != null) {
            expandedInviteIds.clear();
            expandedInviteIds.add(inviteId);
        }
        notifyDataSetChanged();
    }

    /** 外部控制展开/收起某个邀请 */
    public void setInviteExpanded(@NonNull String inviteId, boolean expanded) {
        if (expanded) expandedInviteIds.add(inviteId);
        else expandedInviteIds.remove(inviteId);
        notifyDataSetChanged();
    }

    /** 回调：交互事件 */
    public interface OnInviteActionListener {
        void onViewDetails(@NonNull MessageDto inviteMsg); // “…” → 展开
        void onEditDate(@NonNull MessageDto inviteMsg);    // 展开卡片点击 → 去编辑
        void onAccept(@NonNull MessageDto inviteMsg);
        void onDecline(@NonNull MessageDto inviteMsg);
        void onCheckIn(@NonNull MessageDto inviteMsg);     // 先占位
    }
    private OnInviteActionListener inviteListener;
    public void setInviteActionListener(OnInviteActionListener l) { this.inviteListener = l; }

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

    @Override public int getItemCount() { return data.size(); }

    /** 当前消息是否为“我发出的且为唯一有效”的邀请 */
    private boolean isMyInviteActive(MessageDto m) {
        return "date_invite".equals(m.getType())
                && m.getSenderId() != null
                && m.getSenderId().equals(myUid)
                && m.getInviteId() != null
                && m.getInviteId().equals(activeMyInviteId);
    }

    // ================== 各种 ViewHolder ==================

    /** 文本消息（通用） */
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

    /** 我发出 - 收起（Invitation sent ! + … + waiting） */
    static class SentCompactVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation, tvWaiting;
        View btnMore;

        SentCompactVH(@NonNull View itemView) {
            super(itemView);
            tvTime     = itemView.findViewById(R.id.tvInviteTime);
            tvLocation = itemView.findViewById(R.id.tvInviteLocation);
            tvWaiting  = itemView.findViewById(R.id.tvWaiting); // 可为空
            btnMore    = itemView.findViewById(R.id.btnMore);
        }

        void bind(MessageDto m, OnInviteActionListener l, boolean enabled) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso")  != null ? String.valueOf(date.get("timeIso"))  : "-";
            String loc  = date != null && date.get("location") != null ? String.valueOf(date.get("location")) : "-";

            if (tvTime != null)     tvTime.setText("Time: " + time);
            if (tvLocation != null) tvLocation.setText("Location: " + loc);
            if (tvWaiting != null)  tvWaiting.setVisibility(View.VISIBLE);

            // 置灰与禁用
            itemView.setAlpha(enabled ? 1f : 0.45f);
            if (btnMore != null) {
                btnMore.setEnabled(enabled);
                if (enabled) {
                    btnMore.setOnClickListener(v ->
                            new AlertDialog.Builder(itemView.getContext())
                                    .setTitle("Date details")
                                    .setMessage("Time: " + time + "\nLocation: " + loc)
                                    .setPositiveButton("OK", (d, w) -> { if (l != null) l.onViewDetails(m); })
                                    .show()
                    );
                } else {
                    btnMore.setOnClickListener(null);
                }
            }
        }
    }

    /** 我发出 - 展开（Time/Place + Check in 占位；整卡可点击去编辑） */
    static class SentDetailsVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation;
        View btnCheckIn;
        View clickableCard; // 整卡点击去编辑

        SentDetailsVH(@NonNull View itemView) {
            super(itemView);
            tvTime        = itemView.findViewById(R.id.tvInviteTime);
            tvLocation    = itemView.findViewById(R.id.tvInviteLocation);
            btnCheckIn    = itemView.findViewById(R.id.btnCheckIn);
            clickableCard = itemView.findViewById(R.id.cardClickableArea);
            if (clickableCard == null) clickableCard = itemView;
        }

        void bind(MessageDto m, OnInviteActionListener l, boolean enabled) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso")  != null ? String.valueOf(date.get("timeIso"))  : "-";
            String loc  = date != null && date.get("location") != null ? String.valueOf(date.get("location")) : "-";

            if (tvTime != null)     tvTime.setText(time);
            if (tvLocation != null) tvLocation.setText(loc);

            // 置灰与禁用
            itemView.setAlpha(enabled ? 1f : 0.45f);

            if (btnCheckIn != null) {
                btnCheckIn.setEnabled(enabled);
                btnCheckIn.setOnClickListener(enabled ? v -> { if (l != null) l.onCheckIn(m); } : null);
            }
            if (clickableCard != null) {
                clickableCard.setEnabled(enabled);
                clickableCard.setOnClickListener(enabled ? v -> { if (l != null) l.onEditDate(m); } : null);
            }
        }
    }

    /** 我收到（Time/Place + Accept/Decline） */
    static class ReceivedVH extends RecyclerView.ViewHolder {
        TextView tvTime, tvLocation;
        Button btnAccept, btnDecline;
        ReceivedVH(@NonNull View itemView) {
            super(itemView);
            tvTime     = itemView.findViewById(R.id.tvInviteTime);
            tvLocation = itemView.findViewById(R.id.tvInviteLocation);
            btnAccept  = itemView.findViewById(R.id.btnAccept);
            btnDecline = itemView.findViewById(R.id.btnDecline);
        }
        void bind(MessageDto m, OnInviteActionListener l, String activeOtherInviteId) {
            Map<String, Object> date = m.getDate();
            String time = date != null && date.get("timeIso")  != null ? String.valueOf(date.get("timeIso"))  : "-";
            String loc  = date != null && date.get("location") != null ? String.valueOf(date.get("location")) : "-";
            if (tvTime != null)     tvTime.setText(time);
            if (tvLocation != null) tvLocation.setText(loc);

            boolean isLatest = m.getInviteId() != null && m.getInviteId().equals(activeOtherInviteId);

            // 只有“最新收到的”可操作；更早的置灰 & 禁用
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


    // =============== 小工具：时间格式化（文本消息用） ===============
    private static String formatTime(Timestamp ts) {
        if (ts == null) return "";
        try {
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(ts.toDate());
        } catch (Exception e) {
            return "";
        }
    }
}
