package com.meetscheduler.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.meetscheduler.R;
import com.meetscheduler.calendar.CalendarApiHelper;
import com.meetscheduler.firebase.FirestoreHelper;
import com.meetscheduler.model.Group;
import com.meetscheduler.model.Meeting;
import com.meetscheduler.util.LanguageHelper;
import com.meetscheduler.util.TimeUtils;

import java.util.ArrayList;

/**
 * Confirm the suggested time slot and create the meeting.
 * Creates Google Calendar event with Meet link, saves to Firestore,
 * copies Meet link to clipboard.
 */
public class SuggestedSlotActivity extends AppCompatActivity {

    private static final String TAG = "SuggestedSlot";

    private Group group;
    private long startTime, endTime;
    private TextView tvTime, tvDate, tvGroupName, tvMeetLink;
    private Button btnConfirm;
    private ProgressBar progressBar;
    private FirestoreHelper firestoreHelper;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_suggested_slot);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.confirm_meeting);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        firestoreHelper = new FirestoreHelper();

        group = (Group) getIntent().getSerializableExtra("group");
        startTime = getIntent().getLongExtra("startTime", 0);
        endTime = getIntent().getLongExtra("endTime", 0);

        tvTime = findViewById(R.id.tv_meeting_time);
        tvDate = findViewById(R.id.tv_meeting_date);
        tvGroupName = findViewById(R.id.tv_group_name);
        tvMeetLink = findViewById(R.id.tv_meet_link);
        btnConfirm = findViewById(R.id.btn_confirm);
        progressBar = findViewById(R.id.progress_bar);

        // Display meeting details
        tvTime.setText(TimeUtils.formatTime(startTime) + " — " + TimeUtils.formatTime(endTime));
        tvDate.setText(TimeUtils.formatDate(startTime));
        tvGroupName.setText(group.getGroupName());
        tvMeetLink.setVisibility(View.GONE);

        btnConfirm.setOnClickListener(v -> createMeeting());
    }

    private void createMeeting() {
        progressBar.setVisibility(View.VISIBLE);
        btnConfirm.setEnabled(false);

        new Thread(() -> {
            try {
                CalendarApiHelper calendarApi = new CalendarApiHelper(this);

                String title = "Meeting — " + group.getGroupName();
                String meetLink = calendarApi.createMeetingWithLink(
                        startTime, endTime, title,
                        new ArrayList<>(group.getMemberEmails()));

                // Save meeting to Firestore
                String currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
                Meeting meeting = new Meeting();
                meeting.setGroupId(group.getGroupId());
                meeting.setGroupName(group.getGroupName());
                meeting.setTitle(title);
                meeting.setStartTime(startTime);
                meeting.setEndTime(endTime);
                meeting.setMeetLink(meetLink != null ? meetLink : "");
                meeting.setCreatedBy(currentUid);
                meeting.setStatus("scheduled");

                firestoreHelper.saveMeeting(meeting,
                        docRef -> Log.d(TAG, "Meeting saved to Firestore: " + docRef.getId()),
                        e -> Log.e(TAG, "Failed to save meeting", e));

                // Update UI on main thread
                final String finalMeetLink = meetLink;
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    
                    // Change the confirm button to a 'Back to Home' button
                    btnConfirm.setText("Back to Home");
                    btnConfirm.setEnabled(true);
                    btnConfirm.setOnClickListener(v -> {
                        android.content.Intent intent = new android.content.Intent(SuggestedSlotActivity.this, DashboardActivity.class);
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    });

                    Toast.makeText(this, R.string.meeting_created, Toast.LENGTH_LONG).show();

                    if (finalMeetLink != null && !finalMeetLink.isEmpty()) {
                        tvMeetLink.setVisibility(View.VISIBLE);
                        tvMeetLink.setText("🔗 " + finalMeetLink);

                        // Copy to clipboard
                        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        ClipData clip = ClipData.newPlainText("Meet Link", finalMeetLink);
                        clipboard.setPrimaryClip(clip);

                        Toast.makeText(this, "Meet link copied to clipboard!", Toast.LENGTH_SHORT).show();

                        tvMeetLink.setOnClickListener(v -> {
                            ClipData clip2 = ClipData.newPlainText("Meet Link", finalMeetLink);
                            clipboard.setPrimaryClip(clip2);
                            Toast.makeText(this, "Copied!", Toast.LENGTH_SHORT).show();
                        });
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Failed to create meeting", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnConfirm.setEnabled(true);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
