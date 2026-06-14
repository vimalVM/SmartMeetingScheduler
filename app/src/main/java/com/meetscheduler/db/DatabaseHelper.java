package com.meetscheduler.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLiteOpenHelper singleton that creates the cached_events and user_prefs tables.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "meetscheduler.db";
    private static final int DB_VERSION = 1;

    private static DatabaseHelper instance;

    // Table: cached_events
    public static final String TABLE_EVENTS = "cached_events";
    public static final String COL_EVENT_ID = "event_id";
    public static final String COL_USER_ID = "user_id";
    public static final String COL_START_TIME = "start_time";
    public static final String COL_END_TIME = "end_time";
    public static final String COL_TITLE = "title";
    public static final String COL_SYNCED_AT = "synced_at";

    // Table: user_prefs
    public static final String TABLE_PREFS = "user_prefs";
    public static final String COL_KEY = "key";
    public static final String COL_VALUE = "value";

    private static final String CREATE_EVENTS_TABLE =
            "CREATE TABLE " + TABLE_EVENTS + " (" +
                    COL_EVENT_ID + " TEXT PRIMARY KEY, " +
                    COL_USER_ID + " TEXT, " +
                    COL_START_TIME + " INTEGER, " +
                    COL_END_TIME + " INTEGER, " +
                    COL_TITLE + " TEXT, " +
                    COL_SYNCED_AT + " INTEGER)";

    private static final String CREATE_PREFS_TABLE =
            "CREATE TABLE " + TABLE_PREFS + " (" +
                    COL_KEY + " TEXT PRIMARY KEY, " +
                    COL_VALUE + " TEXT)";

    private DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    /**
     * Get singleton instance of DatabaseHelper.
     */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context);
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_EVENTS_TABLE);
        db.execSQL(CREATE_PREFS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PREFS);
        onCreate(db);
    }
}
