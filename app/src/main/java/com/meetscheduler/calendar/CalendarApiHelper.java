package com.meetscheduler.calendar;

import android.content.Context;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.CalendarScopes;
import com.google.api.services.calendar.model.ConferenceData;
import com.google.api.services.calendar.model.ConferenceSolutionKey;
import com.google.api.services.calendar.model.CreateConferenceRequest;
import com.google.api.services.calendar.model.EntryPoint;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventAttendee;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.Events;
import com.meetscheduler.model.CalendarEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Helper for Google Calendar API v3 operations.
 * Builds service using GoogleAccountCredential from signed-in account.
 * All methods must be called from a background thread.
 */
public class CalendarApiHelper {

    private final Calendar calendarService;

    public CalendarApiHelper(Context context) {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);

        GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                context, Collections.singleton(CalendarScopes.CALENDAR));

        if (account != null && account.getAccount() != null) {
            credential.setSelectedAccount(account.getAccount());
        }

        calendarService = new Calendar.Builder(
                new NetHttpTransport(),
                GsonFactory.getDefaultInstance(),
                credential)
                .setApplicationName("Smart Meeting Scheduler")
                .build();
    }

    /**
     * Fetch calendar events within a time window.
     * Skips all-day events (those without getDateTime()).
     *
     * @param fromEpoch start of window in epoch ms
     * @param toEpoch   end of window in epoch ms
     * @return list of CalendarEvent objects
     */
    public List<CalendarEvent> fetchEvents(long fromEpoch, long toEpoch) throws IOException {
        List<CalendarEvent> result = new ArrayList<>();

        Events events = calendarService.events().list("primary")
                .setTimeMin(new DateTime(fromEpoch))
                .setTimeMax(new DateTime(toEpoch))
                .setSingleEvents(true)
                .setOrderBy("startTime")
                .execute();

        List<Event> items = events.getItems();
        if (items != null) {
            for (Event ev : items) {
                // Skip all-day events (they have date but not dateTime)
                if (ev.getStart().getDateTime() == null) {
                    continue;
                }

                CalendarEvent ce = new CalendarEvent();
                ce.setEventId(ev.getId());
                ce.setTitle(ev.getSummary() != null ? ev.getSummary() : "");
                ce.setStartTime(ev.getStart().getDateTime().getValue());
                ce.setEndTime(ev.getEnd().getDateTime().getValue());
                result.add(ce);
            }
        }

        return result;
    }

    /**
     * Create a Google Calendar event with:
     * - All group members as attendees
     * - Google Meet link via conferenceData
     * - setSendUpdates("all") to auto-send email invites
     *
     * @param startEpoch meeting start in epoch ms
     * @param endEpoch   meeting end in epoch ms
     * @param title      meeting title
     * @param emails     list of attendee email addresses
     * @return the Meet link URI, or null if unavailable
     */
    public String createMeetingWithLink(long startEpoch, long endEpoch, String title,
                                        List<String> emails) throws IOException {
        Event event = new Event();
        event.setSummary(title);

        // Set start/end times
        EventDateTime start = new EventDateTime()
                .setDateTime(new DateTime(startEpoch))
                .setTimeZone(java.util.TimeZone.getDefault().getID());
        event.setStart(start);

        EventDateTime end = new EventDateTime()
                .setDateTime(new DateTime(endEpoch))
                .setTimeZone(java.util.TimeZone.getDefault().getID());
        event.setEnd(end);

        // Add attendees
        List<EventAttendee> attendees = new ArrayList<>();
        for (String email : emails) {
            EventAttendee attendee = new EventAttendee();
            attendee.setEmail(email);
            attendees.add(attendee);
        }
        event.setAttendees(attendees);

        // Set up Google Meet link
        ConferenceSolutionKey solutionKey = new ConferenceSolutionKey();
        solutionKey.setType("hangoutsMeet");

        CreateConferenceRequest conferenceRequest = new CreateConferenceRequest();
        conferenceRequest.setRequestId(UUID.randomUUID().toString());
        conferenceRequest.setConferenceSolutionKey(solutionKey);

        ConferenceData conferenceData = new ConferenceData();
        conferenceData.setCreateRequest(conferenceRequest);
        event.setConferenceData(conferenceData);

        // Insert event with conference data version and send updates
        Event created = calendarService.events().insert("primary", event)
                .setConferenceDataVersion(1)
                .setSendUpdates("all")
                .execute();

        // Extract Meet link
        String meetLink = null;
        if (created.getConferenceData() != null &&
                created.getConferenceData().getEntryPoints() != null &&
                !created.getConferenceData().getEntryPoints().isEmpty()) {
            for (EntryPoint ep : created.getConferenceData().getEntryPoints()) {
                if ("video".equals(ep.getEntryPointType())) {
                    meetLink = ep.getUri();
                    break;
                }
            }
            // Fallback to first entry point
            if (meetLink == null) {
                meetLink = created.getConferenceData().getEntryPoints().get(0).getUri();
            }
        }

        return meetLink;
    }
}
