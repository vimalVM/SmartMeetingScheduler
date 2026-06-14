package com.meetscheduler.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.meetscheduler.model.CalendarEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for cached calendar events and user preferences.
 * Uses CONFLICT_REPLACE for upsert operations.
 */
public class EventDao {

    private final DatabaseHelper dbHelper;

    public EventDao(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Upsert a single event into the cached_events table.
     */
    public void upsertEvent(CalendarEvent event) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_EVENT_ID, event.getEventId());
        cv.put(DatabaseHelper.COL_USER_ID, event.getUserId());
        cv.put(DatabaseHelper.COL_START_TIME, event.getStartTime());
        cv.put(DatabaseHelper.COL_END_TIME, event.getEndTime());
        cv.put(DatabaseHelper.COL_TITLE, event.getTitle());
        cv.put(DatabaseHelper.COL_SYNCED_AT, System.currentTimeMillis());
        db.insertWithOnConflict(DatabaseHelper.TABLE_EVENTS, null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /**
     * Upsert multiple events at once.
     */
    public void upsertEvents(List<CalendarEvent> events) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            for (CalendarEvent event : events) {
                ContentValues cv = new ContentValues();
                cv.put(DatabaseHelper.COL_EVENT_ID, event.getEventId());
                cv.put(DatabaseHelper.COL_USER_ID, event.getUserId());
                cv.put(DatabaseHelper.COL_START_TIME, event.getStartTime());
                cv.put(DatabaseHelper.COL_END_TIME, event.getEndTime());
                cv.put(DatabaseHelper.COL_TITLE, event.getTitle());
                cv.put(DatabaseHelper.COL_SYNCED_AT, System.currentTimeMillis());
                db.insertWithOnConflict(DatabaseHelper.TABLE_EVENTS, null, cv,
                        SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Get events for a user that overlap with the given time window.
     * Overlap condition: event.start < windowEnd AND event.end > windowStart
     */
    public List<CalendarEvent> getEvents(String userId, long windowStart, long windowEnd) {
        List<CalendarEvent> events = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String selection = DatabaseHelper.COL_USER_ID + " = ? AND " +
                DatabaseHelper.COL_START_TIME + " < ? AND " +
                DatabaseHelper.COL_END_TIME + " > ?";
        String[] selectionArgs = {
                userId,
                String.valueOf(windowEnd),
                String.valueOf(windowStart)
        };

        Cursor cursor = db.query(DatabaseHelper.TABLE_EVENTS, null, selection, selectionArgs,
                null, null, DatabaseHelper.COL_START_TIME + " ASC");

        while (cursor.moveToNext()) {
            CalendarEvent event = new CalendarEvent();
            event.setEventId(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_EVENT_ID)));
            event.setUserId(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_ID)));
            event.setStartTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_START_TIME)));
            event.setEndTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_END_TIME)));
            event.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TITLE)));
            events.add(event);
        }
        cursor.close();
        return events;
    }

    /**
     * Clear all cached events for a specific user.
     */
    public void clearUserEvents(String userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DatabaseHelper.TABLE_EVENTS,
                DatabaseHelper.COL_USER_ID + " = ?", new String[]{userId});
    }

    /**
     * Set a user preference key-value pair.
     */
    public void setPref(String key, String value) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_KEY, key);
        cv.put(DatabaseHelper.COL_VALUE, value);
        db.insertWithOnConflict(DatabaseHelper.TABLE_PREFS, null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    /**
     * Get a user preference value by key. Returns null if not found.
     */
    public String getPref(String key) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(DatabaseHelper.TABLE_PREFS, new String[]{DatabaseHelper.COL_VALUE},
                DatabaseHelper.COL_KEY + " = ?", new String[]{key},
                null, null, null);

        String value = null;
        if (cursor.moveToFirst()) {
            value = cursor.getString(0);
        }
        cursor.close();
        return value;
    }
}
