package com.meetscheduler.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Time formatting and constants utility class.
 */
public class TimeUtils {

    public static final long ONE_HOUR_MS = 60 * 60 * 1000L;
    public static final long FOUR_HOURS_MS = 4 * 60 * 60 * 1000L;

    /**
     * Format epoch ms to time string (e.g., "10:30 AM")
     */
    public static String formatTime(long epochMs) {
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        return sdf.format(new Date(epochMs));
    }

    /**
     * Format epoch ms to date string (e.g., "Apr 25, 2026")
     */
    public static String formatDate(long epochMs) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        return sdf.format(new Date(epochMs));
    }

    /**
     * Format epoch ms to date+time string (e.g., "Apr 25, 2026 10:30 AM")
     */
    public static String formatDateTime(long epochMs) {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault());
        return sdf.format(new Date(epochMs));
    }

    /**
     * Get the start of today (midnight) in epoch ms.
     */
    public static long todayEpoch() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}
