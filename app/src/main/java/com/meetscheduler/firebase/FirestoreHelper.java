package com.meetscheduler.firebase;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.meetscheduler.model.Group;
import com.meetscheduler.model.Meeting;
import com.meetscheduler.model.User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper class for all Firestore operations.
 * Collections: /users, /groups, /meetings
 */
public class FirestoreHelper {

    private final FirebaseFirestore db;

    public FirestoreHelper() {
        this.db = FirebaseFirestore.getInstance();
    }

    // ============ USER OPERATIONS ============

    /**
     * Save or update a user document in /users/{uid}.
     */
    public void saveUser(User user, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", user.getName());
        data.put("email", user.getEmail());
        data.put("photoUrl", user.getPhotoUrl());
        if (user.getFcmToken() != null) {
            data.put("fcmToken", user.getFcmToken());
        }

        db.collection("users").document(user.getUserId())
                .set(data)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Get a user document by UID.
     */
    public void getUser(String uid, OnSuccessListener<DocumentSnapshot> onSuccess,
                        OnFailureListener onFailure) {
        db.collection("users").document(uid)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Search for a registered user by email.
     */
    public void searchUserByEmail(String email, OnSuccessListener<QuerySnapshot> onSuccess,
                                  OnFailureListener onFailure) {
        db.collection("users")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Get all registered users for autocomplete suggestions.
     */
    public void getAllUsers(OnSuccessListener<QuerySnapshot> onSuccess,
                            OnFailureListener onFailure) {
        db.collection("users")
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Update the FCM token for a user.
     */
    public void updateFcmToken(String uid, String token) {
        db.collection("users").document(uid)
                .update("fcmToken", token);
    }

    // ============ GROUP OPERATIONS ============

    /**
     * Create a new group in /groups.
     */
    public void createGroup(Group group, OnSuccessListener<DocumentReference> onSuccess,
                            OnFailureListener onFailure) {
        Map<String, Object> data = new HashMap<>();
        data.put("groupName", group.getGroupName());
        data.put("createdBy", group.getCreatedBy());
        data.put("memberUids", group.getMemberUids());
        data.put("memberEmails", group.getMemberEmails());
        data.put("createdAt", System.currentTimeMillis());

        db.collection("groups")
                .add(data)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Get all groups where the current user is a member.
     */
    public void getMyGroups(String uid, OnSuccessListener<QuerySnapshot> onSuccess,
                            OnFailureListener onFailure) {
        db.collection("groups")
                .whereArrayContains("memberUids", uid)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Add a member to an existing group.
     */
    public void addMemberToGroup(String groupId, String uid, String email,
                                 OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        db.collection("groups").document(groupId)
                .update(
                        "memberUids", FieldValue.arrayUnion(uid),
                        "memberEmails", FieldValue.arrayUnion(email)
                )
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    // ============ MEETING OPERATIONS ============

    /**
     * Save a meeting document to /meetings.
     */
    public void saveMeeting(Meeting meeting, OnSuccessListener<DocumentReference> onSuccess,
                            OnFailureListener onFailure) {
        Map<String, Object> data = new HashMap<>();
        data.put("groupId", meeting.getGroupId());
        data.put("groupName", meeting.getGroupName());
        data.put("title", meeting.getTitle());
        data.put("startTime", meeting.getStartTime());
        data.put("endTime", meeting.getEndTime());
        data.put("meetLink", meeting.getMeetLink());
        data.put("createdBy", meeting.getCreatedBy());
        data.put("status", meeting.getStatus());
        data.put("createdAt", System.currentTimeMillis());

        db.collection("meetings")
                .add(data)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Get all meetings for a group.
     */
    public void getMeetings(String groupId, OnSuccessListener<QuerySnapshot> onSuccess,
                            OnFailureListener onFailure) {
        db.collection("meetings")
                .whereEqualTo("groupId", groupId)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Listen to real-time updates for meetings in a group.
     */
    public ListenerRegistration listenToMeetings(String groupId,
                                                  com.google.firebase.firestore.EventListener<QuerySnapshot> listener) {
        return db.collection("meetings")
                .whereEqualTo("groupId", groupId)
                .addSnapshotListener(listener);
    }

    // ============ AVAILABILITY OPERATIONS ============

    /**
     * Sync a user's busy slots to Firestore.
     */
    public void syncUserAvailability(String uid, List<com.meetscheduler.model.CalendarEvent> events,
                                     OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        // Convert to list of maps to save as array
        List<Map<String, Object>> slots = new java.util.ArrayList<>();
        for (com.meetscheduler.model.CalendarEvent event : events) {
            Map<String, Object> slot = new HashMap<>();
            slot.put("startTime", event.getStartTime());
            slot.put("endTime", event.getEndTime());
            slots.add(slot);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("busySlots", slots);
        data.put("lastSynced", System.currentTimeMillis());

        db.collection("user_availability").document(uid)
                .set(data)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Get a user's busy slots from Firestore.
     */
    public void getUserAvailability(String uid, OnSuccessListener<DocumentSnapshot> onSuccess,
                                    OnFailureListener onFailure) {
        db.collection("user_availability").document(uid)
                .get()
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    // ============ MEETING UPDATE OPERATIONS ============

    /**
     * Update a meeting's start and end time (reschedule).
     */
    public void updateMeetingTime(String meetingId, long newStartTime, long newEndTime,
                                   OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("startTime", newStartTime);
        updates.put("endTime", newEndTime);

        db.collection("meetings").document(meetingId)
                .update(updates)
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }

    /**
     * Cancel a meeting by setting its status to "cancelled".
     */
    public void cancelMeeting(String meetingId, OnSuccessListener<Void> onSuccess,
                               OnFailureListener onFailure) {
        db.collection("meetings").document(meetingId)
                .update("status", "cancelled")
                .addOnSuccessListener(onSuccess)
                .addOnFailureListener(onFailure);
    }
}
