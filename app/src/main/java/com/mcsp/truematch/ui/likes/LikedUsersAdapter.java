package com.mcsp.truematch.ui.likes;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;

import java.util.ArrayList;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

class LikedUsersAdapter extends RecyclerView.Adapter<LikedUsersAdapter.VH> {

    private final List<Item> data = new ArrayList<>();
    private final OnItemClick click;
    private final OnDeleteClick deleteClick;

    LikedUsersAdapter(OnItemClick c, OnDeleteClick d) {
        this.click = c;
        this.deleteClick = d;
    }

    private static int dp(View v, int d) {
        float den = v.getResources().getDisplayMetrics().density;
        return (int) (d * den + 0.5f);
    }

    void submit(List<Item> items) {
        data.clear();
        if (items != null) data.addAll(items);
        notifyDataSetChanged();
    }

    Item getItem(int pos) {
        if (pos < 0 || pos >= data.size()) return null;
        return data.get(pos);
    }

    /**
     * 更稳：通过 userId 删除
     */
    boolean removeByUserId(String uid) {
        int idx = indexOfUser(uid);
        if (idx == -1) return false;
        return removeAt(idx);
    }

    int indexOfUser(String uid) {
        if (uid == null) return -1;
        for (int i = 0; i < data.size(); i++) {
            UserDto u = data.get(i).user;
            if (u != null && uid.equals(u.getUserID())) return i;
        }
        return -1;
    }

    /**
     * 仍保留按位置删，但补充 range 通知，避免 position 错乱
     */
    boolean removeAt(int pos) {
        if (pos < 0 || pos >= data.size()) return false;
        data.remove(pos);
        notifyItemRemoved(pos);
        notifyItemRangeChanged(pos, Math.max(0, data.size() - pos));
        return true;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_like_row, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Item item = data.get(position);
        UserDto u = item.user;

        // 名称 + 简介
        String name = !TextUtils.isEmpty(u.getFirstName()) ? u.getFirstName() : "Unknown";
        if (!TextUtils.isEmpty(u.getLastName())) name += " " + u.getLastName();
        h.tvName.setText(name);

        String bio = !TextUtils.isEmpty(u.getBiography()) ? u.getBiography() : "";
        h.tvSub.setText(bio);

        // 头像（Base64）
        if (!TextUtils.isEmpty(u.getProfilePictureBase64())) {
            String uri = "data:image/jpeg;base64," + u.getProfilePictureBase64();
            Glide.with(h.avatar.getContext()).load(uri).placeholder(R.drawable.ic_profile_placeholder).error(R.drawable.ic_profile_placeholder).into(h.avatar);
        } else {
            h.avatar.setImageResource(R.drawable.ic_profile_placeholder);
        }

        // 互相喜欢：紫色描边
        if (item.mutual) {
            h.avatar.setBorderWidth(dp(h.avatar, 3));
            h.avatar.setBorderColor(0xFF6750A4);
        } else {
            h.avatar.setBorderWidth(0);
        }

        // 复用时重置滑动位移
        h.contentForeground.setTranslationX(0f);

        // 点击进入详情
        h.itemView.setOnClickListener(v -> {
            if (click != null) click.onClick(item);
        });

        // 点击红色删除按钮
        h.btnDelete.setOnClickListener(v -> {
            if (deleteClick == null) return;
            int posNow = h.getBindingAdapterPosition();
            if (posNow == RecyclerView.NO_POSITION) return;
            Item cur = data.get(posNow);
            if (cur != null && cur.user != null && !TextUtils.isEmpty(cur.user.getUserID())) {
                deleteClick.onDelete(cur.user.getUserID());
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    /**
     * 行点击（进入详情）
     */
    interface OnItemClick {
        void onClick(Item item);
    }

    /**
     * 删除按钮点击：仅传 userId，避免 position 失效
     */
    interface OnDeleteClick {
        void onDelete(String userId);
    }

    /**
     * 列表元素（包含是否互相喜欢）
     */
    static class Item {
        final UserDto user;
        final boolean mutual;

        Item(UserDto u, boolean m) {
            user = u;
            mutual = m;
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        View contentForeground, btnDelete;
        CircleImageView avatar;
        TextView tvName, tvSub;

        VH(@NonNull View itemView) {
            super(itemView);
            contentForeground = itemView.findViewById(R.id.contentForeground);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            avatar = itemView.findViewById(R.id.ivAvatar);
            tvName = itemView.findViewById(R.id.tvName);
            tvSub = itemView.findViewById(R.id.tvSub);
        }
    }
}
