package com.meetscheduler.calendar;

import com.meetscheduler.model.CalendarEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Core scheduling algorithm engine.
 * Performs interval merging to find free time slots across all members.
 */
public class SchedulingEngine {

    /**
     * Result object from the scheduling algorithm.
     */
    public static class AvailabilityResult {
        /** Map of member name/email → "Free" or "Busy until HH:MM" */
        public Map<String, String> memberStatus = new HashMap<>();

        /** Map of member name/email → busyUntil epoch ms (0 if free) */
        public Map<String, Long> busyUntil = new HashMap<>();

        /** Suggested free slot start time in epoch ms, or -1 if none found */
        public long suggestedStart = -1;

        /** Whether all members are free at the desired time */
        public boolean allFree = true;
    }

    /**
     * Check availability and suggest a free time slot.
     *
     * Algorithm:
     * 1. For each member, check if any event overlaps [desiredStart, desiredStart+durationMs]
     * 2. Collect ALL busy intervals from all members
     * 3. Sort by start time
     * 4. Merge overlapping intervals
     * 5. Find first gap where all members are free for at least durationMs
     *
     * @param memberEvents  Map of member name/email → list of their events
     * @param memberNames   List of member names/emails (for status display)
     * @param desiredStart  Desired meeting start time in epoch ms
     * @param durationMs    Meeting duration in ms (e.g., ONE_HOUR_MS)
     * @param windowEnd     End of the search window in epoch ms
     * @return AvailabilityResult with member statuses and suggested slot
     */
    public static AvailabilityResult checkAndSuggest(
            Map<String, List<CalendarEvent>> memberEvents,
            List<String> memberNames,
            long desiredStart,
            long durationMs,
            long windowEnd) {

        AvailabilityResult result = new AvailabilityResult();
        long desiredEnd = desiredStart + durationMs;

        // Step 1: Check each member's availability at desired time
        List<long[]> allBusyIntervals = new ArrayList<>();

        for (String member : memberNames) {
            List<CalendarEvent> events = memberEvents.get(member);
            boolean isBusy = false;
            long maxBusyEnd = 0;

            if (events != null) {
                for (CalendarEvent event : events) {
                    // Add to all busy intervals collection
                    allBusyIntervals.add(new long[]{event.getStartTime(), event.getEndTime()});

                    // Check overlap with desired time: event.start < desiredEnd AND event.end > desiredStart
                    if (event.getStartTime() < desiredEnd && event.getEndTime() > desiredStart) {
                        isBusy = true;
                        maxBusyEnd = Math.max(maxBusyEnd, event.getEndTime());
                    }
                }
            }

            if (isBusy) {
                result.allFree = false;
                result.memberStatus.put(member, "Busy");
                result.busyUntil.put(member, maxBusyEnd);
            } else {
                result.memberStatus.put(member, "Free");
                result.busyUntil.put(member, 0L);
            }
        }

        // If all members are free at the desired time, use it
        if (result.allFree) {
            result.suggestedStart = desiredStart;
            return result;
        }

        // Step 2-5: Find earliest free slot using interval merging
        result.suggestedStart = findEarliestFreeSlot(allBusyIntervals, desiredStart, durationMs, windowEnd);

        return result;
    }

    /**
     * Find the earliest free slot of at least durationMs using interval merge algorithm.
     *
     * @param busyIntervals List of [start, end] busy intervals
     * @param desiredStart  Earliest time to start looking
     * @param durationMs    Required free duration in ms
     * @param windowEnd     Latest possible end time
     * @return Start of the free slot in epoch ms, or -1 if none found
     */
    public static long findEarliestFreeSlot(List<long[]> busyIntervals, long desiredStart,
                                            long durationMs, long windowEnd) {
        if (busyIntervals.isEmpty()) {
            return desiredStart;
        }

        // Step 3: Sort by start time
        Collections.sort(busyIntervals, (a, b) -> Long.compare(a[0], b[0]));

        // Step 4: Merge overlapping intervals
        List<long[]> merged = new ArrayList<>();
        long[] current = busyIntervals.get(0);

        for (int i = 1; i < busyIntervals.size(); i++) {
            long[] next = busyIntervals.get(i);
            if (next[0] <= current[1]) {
                // Overlapping — extend current interval
                current[1] = Math.max(current[1], next[1]);
            } else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);

        // Step 5: Scan for first gap
        long probe = desiredStart;

        for (long[] slot : merged) {
            // If probe + duration fits before this busy slot starts
            if (probe + durationMs <= slot[0]) {
                return probe;
            }
            // Move probe past this busy slot
            probe = Math.max(probe, slot[1]);
        }

        // After all slots: check if remaining time is enough
        if (probe + durationMs <= windowEnd) {
            return probe;
        }

        return -1; // No slot found
    }
}
