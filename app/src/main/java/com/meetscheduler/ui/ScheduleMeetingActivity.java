package com.meetscheduler.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.meetscheduler.R;
import com.meetscheduler.firebase.FirestoreHelper;
import com.meetscheduler.model.Meeting;
import com.meetscheduler.ui.adapter.MeetingAdapter;
import com.meetscheduler.calendar.CalendarApiHelper;
import com.meetscheduler.calendar.SchedulingEngine;
import com.meetscheduler.db.EventDao;
import com.meetscheduler.model.CalendarEvent;
import com.meetscheduler.model.Group;
import com.meetscheduler.util.LanguageHelper;
import com.meetscheduler.util.TimeUtils;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointForward;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Schedule a meeting for a selected group.
 * Uses DatePicker + TimePicker to select desired date and time.
 * Fetches calendar events, runs scheduling algorithm on background thread.
 */
public class ScheduleMeetingActivity extends AppCompatActivity implements MeetingAdapter.OnMeetingClickListener {

    private static final String TAG = "ScheduleMeeting";

    private Group group;
    private TimePicker timePicker;
    private Button btnCheck;
    private Button btnPickDate;
    private TextView tvSelectedDate;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private ChipGroup chipGroupMembers;
    private EventDao eventDao;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    // Meeting list
    private RecyclerView rvMeetings;
    private TextView tvNoMeetings;
    private MeetingAdapter meetingAdapter;
    private FirestoreHelper firestoreHelper;

    // Selected date (defaults to today)
    private int selectedYear, selectedMonth, selectedDay;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_schedule_meeting);

        group = (Group) getIntent().getSerializableExtra("group");
        if (group == null) {
            Toast.makeText(this, "Error: No group data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(group.getGroupName());
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        eventDao = new EventDao(this);
        firestoreHelper = new FirestoreHelper();
        timePicker = findViewById(R.id.time_picker);
        btnCheck = findViewById(R.id.btn_check_availability);
        btnPickDate = findViewById(R.id.btn_pick_date);
        tvSelectedDate = findViewById(R.id.tv_selected_date);
        progressBar = findViewById(R.id.progress_bar);
        tvStatus = findViewById(R.id.tv_status);
        chipGroupMembers = findViewById(R.id.chip_group_members);

        // Setup meetings RecyclerView
        rvMeetings = findViewById(R.id.rv_meetings);
        tvNoMeetings = findViewById(R.id.tv_no_meetings);
        rvMeetings.setLayoutManager(new LinearLayoutManager(this));
        meetingAdapter = new MeetingAdapter(this);
        rvMeetings.setAdapter(meetingAdapter);

        displayMembers();

        timePicker.setIs24HourView(false);

        // Default to today
        Calendar today = Calendar.getInstance();
        selectedYear = today.get(Calendar.YEAR);
        selectedMonth = today.get(Calendar.MONTH);
        selectedDay = today.get(Calendar.DAY_OF_MONTH);
        updateDateDisplay();

        // Date picker button
        btnPickDate.setOnClickListener(v -> showDatePicker());

        // Check availability
        btnCheck.setOnClickListener(v -> checkAvailability());
    }

    private void showDatePicker() {
        Calendar selectedCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        selectedCal.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0);
        selectedCal.set(Calendar.MILLISECOND, 0);

        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.now())
                .build();

        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Meeting Date")
                .setSelection(selectedCal.getTimeInMillis())
                .setCalendarConstraints(constraints)
                .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {
            Calendar calendar = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            calendar.setTimeInMillis(selection);
            selectedYear = calendar.get(Calendar.YEAR);
            selectedMonth = calendar.get(Calendar.MONTH);
            selectedDay = calendar.get(Calendar.DAY_OF_MONTH);
            updateDateDisplay();
        });

        datePicker.show(getSupportFragmentManager(), "DATE_PICKER");
    }

    private void updateDateDisplay() {
        Calendar cal = Calendar.getInstance();
        cal.set(selectedYear, selectedMonth, selectedDay);

        Calendar today = Calendar.getInstance();
        Calendar tomorrow = Calendar.getInstance();
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);

        String todayStr = getString(R.string.today);
        String tomorrowStr = getString(R.string.tomorrow);

        if (selectedYear == today.get(Calendar.YEAR) &&
                selectedMonth == today.get(Calendar.MONTH) &&
                selectedDay == today.get(Calendar.DAY_OF_MONTH)) {
            tvSelectedDate.setText("📅 " + todayStr + " — " + new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(cal.getTime()));
        } else if (selectedYear == tomorrow.get(Calendar.YEAR) &&
                selectedMonth == tomorrow.get(Calendar.MONTH) &&
                selectedDay == tomorrow.get(Calendar.DAY_OF_MONTH)) {
            tvSelectedDate.setText("📅 " + tomorrowStr + " — " + new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(cal.getTime()));
        } else {
            tvSelectedDate.setText("📅 " + new SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault()).format(cal.getTime()));
        }
    }

    private void checkAvailability() {
        int hour = timePicker.getHour();
        int minute = timePicker.getMinute();

        // Build desired start time with selected date + time
        Calendar cal = Calendar.getInstance();
        cal.set(selectedYear, selectedMonth, selectedDay, hour, minute, 0);
        cal.set(Calendar.MILLISECOND, 0);

        long desiredStart = cal.getTimeInMillis();

        // Validate not in the past
        if (desiredStart < System.currentTimeMillis()) {
            Toast.makeText(this, "Cannot schedule a meeting in the past", Toast.LENGTH_SHORT).show();
            return;
        }

        long windowEnd = desiredStart + TimeUtils.FOUR_HOURS_MS;

        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.checking);
        btnCheck.setEnabled(false);

        // Run calendar fetch + algorithm on background thread
        executorService.execute(() -> {
            try {
                CalendarApiHelper calendarApi = new CalendarApiHelper(this);

                // Fetch events for current user (we can only fetch our own calendar)
                String currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
                List<CalendarEvent> myEvents = calendarApi.fetchEvents(desiredStart, windowEnd);

                // Set userId on fetched events
                for (CalendarEvent ev : myEvents) {
                    ev.setUserId(currentUid);
                }

                // Cache events in SQLite
                eventDao.upsertEvents(myEvents);

                // Build member events map from Firestore
                Map<String, List<CalendarEvent>> memberEvents = new HashMap<>();
                List<String> memberNames = new ArrayList<>();
                FirebaseFirestore db = FirebaseFirestore.getInstance();

                for (int i = 0; i < group.getMemberEmails().size(); i++) {
                    String email = group.getMemberEmails().get(i);
                    String memberUid = group.getMemberUids().get(i);
                    memberNames.add(email);

                    if (memberUid.equals(currentUid)) {
                        memberEvents.put(email, myEvents);
                    } else {
                        try {
                            // Fetch from Firestore synchronously since we are in a background thread
                            DocumentSnapshot doc = Tasks.await(db.collection("user_availability").document(memberUid).get());
                            List<CalendarEvent> cached = new ArrayList<>();
                            if (doc.exists() && doc.contains("busySlots")) {
                                List<Map<String, Object>> slots = (List<Map<String, Object>>) doc.get("busySlots");
                                if (slots != null) {
                                    for (Map<String, Object> slot : slots) {
                                        long start = (long) slot.get("startTime");
                                        long end = (long) slot.get("endTime");
                                        if (start < windowEnd && end > desiredStart) {
                                            CalendarEvent ce = new CalendarEvent();
                                            ce.setStartTime(start);
                                            ce.setEndTime(end);
                                            cached.add(ce);
                                        }
                                    }
                                }
                            }
                            memberEvents.put(email, cached);
                        } catch (Exception e) {
                            Log.e(TAG, "Failed to fetch availability for " + email, e);
                            memberEvents.put(email, new ArrayList<>()); // Assume free if error
                        }
                    }
                }

                // Run scheduling algorithm
                SchedulingEngine.AvailabilityResult result = SchedulingEngine.checkAndSuggest(
                        memberEvents, memberNames, desiredStart,
                        TimeUtils.ONE_HOUR_MS, windowEnd);

                // Update UI on main thread
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnCheck.setEnabled(true);

                    if (result.allFree) {
                        tvStatus.setText(R.string.all_free);
                        // Go directly to suggested slot
                        navigateToSuggestedSlot(desiredStart, desiredStart + TimeUtils.ONE_HOUR_MS, result);
                    } else {
                        // Navigate to conflict activity
                        navigateToConflict(result, desiredStart);
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error checking availability", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnCheck.setEnabled(true);
                    tvStatus.setText(R.string.conflict_found);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void navigateToConflict(SchedulingEngine.AvailabilityResult result, long desiredStart) {
        Intent intent = new Intent(this, ConflictActivity.class);
        intent.putExtra("group", group);
        intent.putExtra("desiredStart", desiredStart);
        intent.putExtra("suggestedStart", result.suggestedStart);

        // Pass member status as arrays
        ArrayList<String> statusNames = new ArrayList<>();
        ArrayList<String> statusValues = new ArrayList<>();
        ArrayList<Long> busyUntilValues = new ArrayList<>();

        for (String member : group.getMemberEmails()) {
            statusNames.add(member);
            statusValues.add(result.memberStatus.getOrDefault(member, "Free"));
            busyUntilValues.add(result.busyUntil.getOrDefault(member, 0L));
        }

        intent.putStringArrayListExtra("statusNames", statusNames);
        intent.putStringArrayListExtra("statusValues", statusValues);
        intent.putExtra("busyUntilValues", busyUntilValues.stream().mapToLong(Long::longValue).toArray());

        startActivity(intent);
    }

    private void navigateToSuggestedSlot(long startTime, long endTime,
                                          SchedulingEngine.AvailabilityResult result) {
        Intent intent = new Intent(this, SuggestedSlotActivity.class);
        intent.putExtra("group", group);
        intent.putExtra("startTime", startTime);
        intent.putExtra("endTime", endTime);
        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    private void displayMembers() {
        if (group.getMemberEmails() == null) return;

        String currentEmail = FirebaseAuth.getInstance().getCurrentUser().getEmail();
        for (String email : group.getMemberEmails()) {
            Chip chip = new Chip(this);
            String label = email;
            if (email.equals(currentEmail)) {
                label += " " + getString(R.string.you);
            }
            chip.setText(label);
            chip.setChipBackgroundColorResource(R.color.surface2);
            chip.setTextColor(getResources().getColor(R.color.text_primary, getTheme()));
            chipGroupMembers.addView(chip);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMeetings();
    }

    private void loadMeetings() {
        if (group == null || group.getGroupId() == null) return;

        firestoreHelper.getMeetings(group.getGroupId(),
                querySnapshot -> {
                    List<Meeting> meetings = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        Meeting m = doc.toObject(Meeting.class);
                        if (m != null) {
                            m.setMeetingId(doc.getId());
                            meetings.add(m);
                        }
                    }
                    Collections.sort(meetings, new Comparator<Meeting>() {
                        @Override
                        public int compare(Meeting m1, Meeting m2) {
                            return Long.compare(m1.getStartTime(), m2.getStartTime());
                        }
                    });
                    meetingAdapter.submitList(meetings);
                    tvNoMeetings.setVisibility(meetings.isEmpty() ? View.VISIBLE : View.GONE);
                    rvMeetings.setVisibility(meetings.isEmpty() ? View.GONE : View.VISIBLE);
                },
                e -> {
                    Log.e(TAG, "Failed to load meetings", e);
                    tvNoMeetings.setVisibility(View.VISIBLE);
                    rvMeetings.setVisibility(View.GONE);
                });
    }

    @Override
    public void onMeetingClick(Meeting meeting) {
        Intent intent = new Intent(this, MeetingDetailActivity.class);
        intent.putExtra("meeting", meeting);
        intent.putExtra("group", group);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
