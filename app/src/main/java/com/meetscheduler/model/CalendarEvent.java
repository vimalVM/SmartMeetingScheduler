package com.meetscheduler.model;

/**
 * Represents a calendar event with epoch millisecond timestamps.
 * Used for the scheduling algorithm and SQLite cache.
 */
public class CalendarEvent {
    private String eventId;
    private String userId;
    private String title;
    private long startTime; // epoch ms
    private long endTime;   // epoch ms

    public CalendarEvent() {}

    public CalendarEvent(String eventId, String userId, String title, long startTime, long endTime) {
        this.eventId = eventId;
        this.userId = userId;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }
}
