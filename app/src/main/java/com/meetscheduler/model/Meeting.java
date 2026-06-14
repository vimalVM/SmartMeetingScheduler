package com.meetscheduler.model;

import java.io.Serializable;

/**
 * Represents a scheduled meeting.
 * Stored in Firestore at /meetings/{meetingId}.
 * Implements Serializable so it can be passed via Intent extras.
 */
public class Meeting implements Serializable {
    private String meetingId;
    private String groupId;
    private String groupName;
    private String title;
    private long startTime;
    private long endTime;
    private String meetLink;
    private String createdBy;
    private String status;
    private long createdAt;

    // Required empty constructor for Firestore deserialization
    public Meeting() {}

    public Meeting(String meetingId, String groupId, String groupName, String title,
                   long startTime, long endTime, String meetLink, String createdBy,
                   String status, long createdAt) {
        this.meetingId = meetingId;
        this.groupId = groupId;
        this.groupName = groupName;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.meetLink = meetLink;
        this.createdBy = createdBy;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getMeetingId() { return meetingId; }
    public void setMeetingId(String meetingId) { this.meetingId = meetingId; }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public String getMeetLink() { return meetLink; }
    public void setMeetLink(String meetLink) { this.meetLink = meetLink; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
