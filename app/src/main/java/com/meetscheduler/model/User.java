package com.meetscheduler.model;

/**
 * Represents a registered user in the Smart Meeting Scheduler app.
 * Stored in Firestore at /users/{uid}.
 */
public class User {
    private String userId;
    private String name;
    private String email;
    private String photoUrl;
    private String fcmToken;

    // Required empty constructor for Firestore deserialization
    public User() {}

    public User(String userId, String name, String email, String photoUrl, String fcmToken) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.photoUrl = photoUrl;
        this.fcmToken = fcmToken;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
}
