package com.meetscheduler.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.meetscheduler.R;
import com.meetscheduler.model.Group;

import java.util.List;

/**
 * RecyclerView adapter for displaying groups on the dashboard.
 */
public class GroupAdapter extends ListAdapter<Group, GroupAdapter.GroupViewHolder> {

    private final OnGroupClickListener listener;

    public interface OnGroupClickListener {
        void onGroupClick(Group group);
    }

    public GroupAdapter(OnGroupClickListener listener) {
        super(new GroupDiffCallback());
        this.listener = listener;
    }

    public static class GroupDiffCallback extends DiffUtil.ItemCallback<Group> {
        @Override
        public boolean areItemsTheSame(@NonNull Group oldItem, @NonNull Group newItem) {
            if (oldItem.getGroupId() == null || newItem.getGroupId() == null) return false;
            return oldItem.getGroupId().equals(newItem.getGroupId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Group oldItem, @NonNull Group newItem) {
            boolean sameName = oldItem.getGroupName() != null && oldItem.getGroupName().equals(newItem.getGroupName());
            boolean sameMembers = false;
            if (oldItem.getMemberUids() != null && newItem.getMemberUids() != null) {
                sameMembers = oldItem.getMemberUids().size() == newItem.getMemberUids().size();
            } else if (oldItem.getMemberUids() == null && newItem.getMemberUids() == null) {
                sameMembers = true;
            }
            return sameName && sameMembers;
        }
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_group, parent, false);
        return new GroupViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        Group group = getItem(position);
        holder.bind(group, listener);
    }

    static class GroupViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvEmoji;
        private final TextView tvGroupName;
        private final TextView tvMemberCount;
        private final ImageView ivArrow;

        GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEmoji = itemView.findViewById(R.id.tv_group_emoji);
            tvGroupName = itemView.findViewById(R.id.tv_group_name);
            tvMemberCount = itemView.findViewById(R.id.tv_member_count);
            ivArrow = itemView.findViewById(R.id.iv_arrow);
        }

        void bind(Group group, OnGroupClickListener listener) {
            // Assign emoji based on group name hash for variety
            String[] emojis = {"👥", "🏢", "💼", "📋", "🎯", "🚀", "💡", "🔥"};
            String groupName = group.getGroupName() != null ? group.getGroupName() : "Group";
            int index = Math.abs(groupName.hashCode()) % emojis.length;
            tvEmoji.setText(emojis[index]);

            tvGroupName.setText(groupName);

            int memberCount = group.getMemberUids() != null ? group.getMemberUids().size() : 0;
            tvMemberCount.setText(itemView.getContext().getString(R.string.member_count, memberCount));

            itemView.setOnClickListener(v -> listener.onGroupClick(group));
        }
    }
}
