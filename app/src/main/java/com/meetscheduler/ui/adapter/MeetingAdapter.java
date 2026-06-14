package com.meetscheduler.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.meetscheduler.R;
import com.meetscheduler.model.Meeting;
import com.meetscheduler.util.TimeUtils;

/**
 * RecyclerView adapter for displaying meetings in a group.
 * Shows meeting title, time, and status badge (scheduled/cancelled).
 */
public class MeetingAdapter extends ListAdapter<Meeting, MeetingAdapter.MeetingViewHolder> {

    private final OnMeetingClickListener listener;

    public interface OnMeetingClickListener {
        void onMeetingClick(Meeting meeting);
    }

    public MeetingAdapter(OnMeetingClickListener listener) {
        super(new MeetingDiffCallback());
        this.listener = listener;
    }

    public static class MeetingDiffCallback extends DiffUtil.ItemCallback<Meeting> {
        @Override
        public boolean areItemsTheSame(@NonNull Meeting oldItem, @NonNull Meeting newItem) {
            if (oldItem.getMeetingId() == null || newItem.getMeetingId() == null) return false;
            return oldItem.getMeetingId().equals(newItem.getMeetingId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Meeting oldItem, @NonNull Meeting newItem) {
            boolean sameTitle = (oldItem.getTitle() != null && oldItem.getTitle().equals(newItem.getTitle()));
            boolean sameTime = oldItem.getStartTime() == newItem.getStartTime();
            boolean sameStatus = (oldItem.getStatus() != null && oldItem.getStatus().equals(newItem.getStatus()));
            return sameTitle && sameTime && sameStatus;
        }
    }

    @NonNull
    @Override
    public MeetingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_meeting, parent, false);
        return new MeetingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MeetingViewHolder holder, int position) {
        Meeting meeting = getItem(position);
        holder.bind(meeting, listener);
    }

    static class MeetingViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvEmoji;
        private final TextView tvTitle;
        private final TextView tvTime;
        private final TextView tvStatus;

        MeetingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvEmoji = itemView.findViewById(R.id.tv_meeting_emoji);
            tvTitle = itemView.findViewById(R.id.tv_meeting_title);
            tvTime = itemView.findViewById(R.id.tv_meeting_time);
            tvStatus = itemView.findViewById(R.id.tv_meeting_status);
        }

        void bind(Meeting meeting, OnMeetingClickListener listener) {
            String title = meeting.getTitle() != null ? meeting.getTitle() : "Meeting";
            tvTitle.setText(title);

            String timeStr = TimeUtils.formatTime(meeting.getStartTime()) + " — " +
                    TimeUtils.formatTime(meeting.getEndTime());
            String dateStr = TimeUtils.formatDate(meeting.getStartTime());
            tvTime.setText(dateStr + "  •  " + timeStr);

            boolean isCancelled = "cancelled".equals(meeting.getStatus());

            if (isCancelled) {
                tvEmoji.setText("❌");
                tvStatus.setText(itemView.getContext().getString(R.string.status_cancelled));
                tvStatus.setTextColor(itemView.getContext().getResources().getColor(R.color.accent_warm, itemView.getContext().getTheme()));
                tvStatus.setBackgroundColor(0x1Affa94d); // ~10% orange
                tvTitle.setAlpha(0.5f);
                tvTime.setAlpha(0.5f);
            } else {
                tvEmoji.setText("📅");
                tvStatus.setText(itemView.getContext().getString(R.string.status_scheduled));
                tvStatus.setTextColor(itemView.getContext().getResources().getColor(R.color.secondary, itemView.getContext().getTheme()));
                tvStatus.setBackgroundColor(0x1A38d9a9); // ~10% teal
                tvTitle.setAlpha(1f);
                tvTime.setAlpha(1f);
            }

            itemView.setOnClickListener(v -> listener.onMeetingClick(meeting));
        }
    }
}
