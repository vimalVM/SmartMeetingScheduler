package com.meetscheduler.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.widget.AutoCompleteTextView;
import com.meetscheduler.adapter.UserSuggestionAdapter;
import android.text.Editable;
import android.text.TextWatcher;
import java.util.ArrayList;
import java.util.List;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.meetscheduler.R;
import com.meetscheduler.firebase.FirestoreHelper;
import com.meetscheduler.model.Group;
import com.meetscheduler.model.Meeting;
import com.meetscheduler.util.LanguageHelper;
import com.meetscheduler.util.TimeUtils;

import java.util.Calendar;

/**
 * Displays meeting details and allows the creator to:
 * - Reschedule the meeting (update start/end time)
 * - Cancel the meeting
 * - Add a new member to the group
 */
public class MeetingDetailActivity extends AppCompatActivity {

    private static final String TAG = "MeetingDetail";

    private Meeting meeting;
    private Group group;
    private FirestoreHelper firestoreHelper;

    private TextView tvTitle, tvTime, tvDate, tvStatusBadge, tvMeetLink, tvCreatorOnly;
    private MaterialCardView cardMeetLink;
    private ChipGroup chipGroupMembers;
    private MaterialButton btnReschedule, btnCancelMeeting, btnAddMember;
    private LinearLayout llActions;
    private ProgressBar progressBar;

    private boolean isCreator = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_meeting_detail);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.meeting_details);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        firestoreHelper = new FirestoreHelper();

        meeting = (Meeting) getIntent().getSerializableExtra("meeting");
        group = (Group) getIntent().getSerializableExtra("group");

        if (meeting == null || group == null) {
            Toast.makeText(this, "Error: Missing data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check if current user is the meeting creator
        String currentUid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";
        isCreator = currentUid.equals(meeting.getCreatedBy());

        initViews();
        displayMeetingDetails();
        displayMembers();
        setupActions();
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tv_meeting_title);
        tvTime = findViewById(R.id.tv_meeting_time);
        tvDate = findViewById(R.id.tv_meeting_date);
        tvStatusBadge = findViewById(R.id.tv_status_badge);
        tvMeetLink = findViewById(R.id.tv_meet_link);
        cardMeetLink = findViewById(R.id.card_meet_link);
        chipGroupMembers = findViewById(R.id.chip_group_members);
        btnReschedule = findViewById(R.id.btn_reschedule);
        btnCancelMeeting = findViewById(R.id.btn_cancel_meeting);
        btnAddMember = findViewById(R.id.btn_add_member);
        llActions = findViewById(R.id.ll_actions);
        progressBar = findViewById(R.id.progress_bar);
        tvCreatorOnly = findViewById(R.id.tv_creator_only);
    }

    private void displayMeetingDetails() {
        String title = meeting.getTitle() != null ? meeting.getTitle() : "Meeting";
        tvTitle.setText(title);

        tvTime.setText(TimeUtils.formatTime(meeting.getStartTime()) + " — " +
                TimeUtils.formatTime(meeting.getEndTime()));
        tvDate.setText(TimeUtils.formatDate(meeting.getStartTime()));

        // Meet link
        String meetLink = meeting.getMeetLink();
        if (meetLink != null && !meetLink.isEmpty()) {
            cardMeetLink.setVisibility(View.VISIBLE);
            tvMeetLink.setText(meetLink);
            cardMeetLink.setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Meet Link", meetLink);
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, R.string.copy_link, Toast.LENGTH_SHORT).show();
            });
        }

        updateStatusBadge();
    }

    private void updateStatusBadge() {
        boolean isCancelled = "cancelled".equals(meeting.getStatus());

        if (isCancelled) {
            tvStatusBadge.setText(getString(R.string.status_cancelled));
            tvStatusBadge.setTextColor(getResources().getColor(R.color.accent_warm, getTheme()));
            tvStatusBadge.setBackgroundColor(0x33ffa94d); // ~20% orange
        } else {
            tvStatusBadge.setText(getString(R.string.status_scheduled));
            tvStatusBadge.setTextColor(getResources().getColor(R.color.secondary, getTheme()));
            tvStatusBadge.setBackgroundColor(0x3338d9a9); // ~20% teal
        }
    }

    private void displayMembers() {
        chipGroupMembers.removeAllViews();
        if (group.getMemberEmails() == null) return;

        String currentEmail = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getEmail() : "";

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

    private void setupActions() {
        boolean isCancelled = "cancelled".equals(meeting.getStatus());

        if (!isCreator) {
            // Non-creators can only view and add members
            llActions.setVisibility(View.GONE);
            tvCreatorOnly.setVisibility(View.VISIBLE);
        }

        if (isCancelled) {
            // Disable all action buttons for cancelled meetings
            btnReschedule.setEnabled(false);
            btnReschedule.setAlpha(0.4f);
            btnCancelMeeting.setEnabled(false);
            btnCancelMeeting.setAlpha(0.4f);
        }

        btnReschedule.setOnClickListener(v -> showReschedulePicker());
        btnCancelMeeting.setOnClickListener(v -> showCancelConfirmation());
        btnAddMember.setOnClickListener(v -> showAddMemberDialog());
    }

    // ==================== RESCHEDULE ====================

    private void showReschedulePicker() {
        Calendar now = Calendar.getInstance();

        DatePickerDialog datePicker = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    TimePickerDialog timePicker = new TimePickerDialog(this,
                            (view2, hourOfDay, minute) -> {
                                Calendar chosen = Calendar.getInstance();
                                chosen.set(year, month, dayOfMonth, hourOfDay, minute, 0);
                                chosen.set(Calendar.MILLISECOND, 0);

                                long newStart = chosen.getTimeInMillis();
                                if (newStart < System.currentTimeMillis()) {
                                    Toast.makeText(this, "Cannot pick a time in the past",
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                long duration = meeting.getEndTime() - meeting.getStartTime();
                                if (duration <= 0) duration = TimeUtils.ONE_HOUR_MS;
                                long newEnd = newStart + duration;

                                reschedule(newStart, newEnd);
                            },
                            now.get(Calendar.HOUR_OF_DAY),
                            now.get(Calendar.MINUTE),
                            false);
                    timePicker.show();
                },
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH));
        datePicker.getDatePicker().setMinDate(System.currentTimeMillis());
        datePicker.show();
    }

    private void reschedule(long newStart, long newEnd) {
        progressBar.setVisibility(View.VISIBLE);
        btnReschedule.setEnabled(false);

        firestoreHelper.updateMeetingTime(meeting.getMeetingId(), newStart, newEnd,
                unused -> {
                    // Update local model
                    meeting.setStartTime(newStart);
                    meeting.setEndTime(newEnd);

                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnReschedule.setEnabled(true);
                        tvTime.setText(TimeUtils.formatTime(newStart) + " — " +
                                TimeUtils.formatTime(newEnd));
                        tvDate.setText(TimeUtils.formatDate(newStart));
                        Toast.makeText(this, R.string.meeting_updated, Toast.LENGTH_SHORT).show();
                    });
                },
                e -> {
                    Log.e(TAG, "Failed to reschedule", e);
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnReschedule.setEnabled(true);
                        Toast.makeText(this, "Failed to update: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
                });
    }

    // ==================== CANCEL MEETING ====================

    private void showCancelConfirmation() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cancel_confirm_title)
                .setMessage(R.string.cancel_confirm_msg)
                .setPositiveButton(R.string.cancel_meeting, (dialog, which) -> cancelMeeting())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void cancelMeeting() {
        progressBar.setVisibility(View.VISIBLE);
        btnCancelMeeting.setEnabled(false);

        firestoreHelper.cancelMeeting(meeting.getMeetingId(),
                unused -> {
                    meeting.setStatus("cancelled");
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        updateStatusBadge();
                        // Disable action buttons
                        btnReschedule.setEnabled(false);
                        btnReschedule.setAlpha(0.4f);
                        btnCancelMeeting.setEnabled(false);
                        btnCancelMeeting.setAlpha(0.4f);
                        Toast.makeText(this, R.string.meeting_cancelled, Toast.LENGTH_SHORT).show();
                    });
                },
                e -> {
                    Log.e(TAG, "Failed to cancel meeting", e);
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        btnCancelMeeting.setEnabled(true);
                        Toast.makeText(this, "Failed to cancel: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
                });
    }

    // ==================== ADD MEMBER ====================

    private void showAddMemberDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_member, null);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.color.surface);
        }

        AutoCompleteTextView etEmail = dialogView.findViewById(R.id.et_email);
        Button btnCancel = dialogView.findViewById(R.id.btn_cancel);
        Button btnSearchAdd = dialogView.findViewById(R.id.btn_search_add);
        ProgressBar dialogProgress = dialogView.findViewById(R.id.progress_bar);

        UserSuggestionAdapter suggestionAdapter = new UserSuggestionAdapter(this, new ArrayList<>());
        etEmail.setAdapter(suggestionAdapter);

        String currentEmail = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getEmail() : "";
        firestoreHelper.getAllUsers(
                querySnapshot -> {
                    List<UserSuggestionAdapter.UserSuggestion> suggestions = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String email = doc.getString("email");
                        String name = doc.getString("name");
                        String uid = doc.getId();

                        if (email != null && !email.equals(currentEmail) &&
                            (group.getMemberEmails() == null || !group.getMemberEmails().contains(email))) {
                            suggestions.add(new UserSuggestionAdapter.UserSuggestion(uid, name, email));
                        }
                    }
                    suggestionAdapter.updateSuggestions(suggestions);
                },
                e -> Log.e(TAG, "Failed to load users for autocomplete", e)
        );

        etEmail.setOnItemClickListener((parent, view, position, id) -> {
            UserSuggestionAdapter.UserSuggestion selected = suggestionAdapter.getItem(position);
            if (selected != null) {
                etEmail.setText(selected.email);
            }
        });

        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() >= 1 && etEmail.hasFocus()) {
                    etEmail.showDropDown();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSearchAdd.setOnClickListener(v -> {
            String email = etEmail.getText() != null ? etEmail.getText().toString().trim().toLowerCase() : "";

            if (TextUtils.isEmpty(email)) {
                etEmail.setError(getString(R.string.enter_email));
                return;
            }

            // Check if already a member
            if (group.getMemberEmails() != null && group.getMemberEmails().contains(email)) {
                etEmail.setError(getString(R.string.member_already_added));
                return;
            }

            dialogProgress.setVisibility(View.VISIBLE);
            btnSearchAdd.setEnabled(false);

            firestoreHelper.searchUserByEmail(email,
                    querySnapshot -> {
                        if (querySnapshot.isEmpty()) {
                            dialogProgress.setVisibility(View.GONE);
                            btnSearchAdd.setEnabled(true);
                            etEmail.setError(getString(R.string.user_not_found));
                            return;
                        }

                        DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                        String uid = doc.getId();
                        String userEmail = doc.getString("email");

                        // Add to group in Firestore
                        firestoreHelper.addMemberToGroup(group.getGroupId(), uid, userEmail,
                                unused -> {
                                    // Update local model
                                    if (group.getMemberUids() != null) {
                                        group.getMemberUids().add(uid);
                                    }
                                    if (group.getMemberEmails() != null) {
                                        group.getMemberEmails().add(userEmail);
                                    }

                                    runOnUiThread(() -> {
                                        dialogProgress.setVisibility(View.GONE);
                                        displayMembers();
                                        dialog.dismiss();
                                        Toast.makeText(this, R.string.member_added,
                                                Toast.LENGTH_SHORT).show();
                                    });
                                },
                                e -> {
                                    Log.e(TAG, "Failed to add member", e);
                                    runOnUiThread(() -> {
                                        dialogProgress.setVisibility(View.GONE);
                                        btnSearchAdd.setEnabled(true);
                                        Toast.makeText(this, "Failed: " + e.getMessage(),
                                                Toast.LENGTH_SHORT).show();
                                    });
                                });
                    },
                    e -> {
                        Log.e(TAG, "Search failed", e);
                        dialogProgress.setVisibility(View.GONE);
                        btnSearchAdd.setEnabled(true);
                        Toast.makeText(this, "Search failed", Toast.LENGTH_SHORT).show();
                    });
        });

        dialog.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
