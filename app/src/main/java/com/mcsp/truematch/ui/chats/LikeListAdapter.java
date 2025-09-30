package com.mcsp.truematch.ui.chats;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.mcsp.truematch.R;
import com.mcsp.truematch.data.model.UserDto;

import java.util.ArrayList;
import java.util.List;

public class LikeListAdapter extends RecyclerView.Adapter<LikeListAdapter.VH> {

    public interface OnUserClickListener {
        void onUserClick(@NonNull UserDto user);
    }

    private final List<UserDto> data = new ArrayList<>();
    private final OnUserClickListener clickListener;

    public LikeListAdapter(OnUserClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void submit(List<UserDto> users) {
        data.clear();
        if (users != null) data.addAll(users);
        notifyDataSetChanged();
    }

    @NonNull
    @Override public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_like_user, parent, false);
        return new VH(v);
    }

    @Override public void onBindViewHolder(@NonNull VH h, int pos) {
        UserDto u = data.get(pos);

        // 兼容 Base64：补 data URI 前缀，这样 Glide 能直接 load
        String avatar = safeDataUrl(u.getProfilePictureBase64()); // 按你的 UserDto 字段名改：getAvatar()/getPhotoBase64()
        Glide.with(h.img.getContext())
                .load(avatar == null ? R.drawable.ic_avatar_placeholder : avatar)
                .placeholder(R.drawable.ic_avatar_placeholder)
                .error(R.drawable.ic_avatar_placeholder)
                .into(h.img);

        h.itemView.setOnClickListener(v -> {
            if (clickListener != null) clickListener.onUserClick(u);
        });
    }

    @Override public int getItemCount() { return data.size(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView img;
        VH(@NonNull View itemView) {
            super(itemView);
            img = itemView.findViewById(R.id.imgAvatar);
        }
    }

    private static String safeDataUrl(String base64) {
        if (base64 == null || base64.trim().isEmpty()) return null;
        if (base64.startsWith("http")) return base64; // 也支持网络 URL
        if (base64.startsWith("data:image")) return base64;
        return "data:image/*;base64," + base64.trim();
    }
}
