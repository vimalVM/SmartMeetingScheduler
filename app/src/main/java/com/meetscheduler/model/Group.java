package com.meetscheduler.model;

import java.io.Serializable;
import java.util.List;

/**
 * Represents a meeting group.
 * Stored in Firestore at /groups/{groupId}.
 * Implements Serializable so it can be passed via Intent extras.
 */
public class Group implements Serializable {
    private String groupId;
    private String groupName;
    private String createdBy;
    private List<String> memberUids;
    private List<String> memberEmails;
    private long createdAt;

    // Required empty constructor for Firestore deserialization
    public Group() {}

    public Group(String groupId, String groupName, String createdBy,
                 List<String> memberUids, List<String> memberEmails, long createdAt) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.createdBy = createdBy;
        this.memberUids = memberUids;
        this.memberEmails = memberEmails;
        this.createdAt = createdAt;
    }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getGroupName() { return groupName; }
    public void setGroupName(String groupName) { this.groupName = groupName; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public List<String> getMemberUids() { return memberUids; }
    public void setMemberUids(List<String> memberUids) { this.memberUids = memberUids; }

    public List<String> getMemberEmails() { return memberEmails; }
    public void setMemberEmails(List<String> memberEmails) { this.memberEmails = memberEmails; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
