package com.meetscheduler.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.meetscheduler.R;
import com.meetscheduler.model.Group;
import com.meetscheduler.util.LanguageHelper;
import com.meetscheduler.util.TimeUtils;

import java.util.ArrayList;
import java.util.Calendar;

/**
 * Shows conflict details — each member's status (Free/Busy)
 * and the suggested alternative time slot.
 * Also allows manually picking a different time.
 */
public class ConflictActivity extends AppCompatActivity {

    private Group group;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conflict);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.conflict_found);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        group = (Group) getIntent().getSerializableExtra("group");
        long desiredStart = getIntent().getLongExtra("desiredStart", 0);
        long suggestedStart = getIntent().getLongExtra("suggestedStart", -1);

        ArrayList<String> statusNames = getIntent().getStringArrayListExtra("statusNames");
        ArrayList<String> statusValues = getIntent().getStringArrayListExtra("statusValues");
        long[] busyUntilValues = getIntent().getLongArrayExtra("busyUntilValues");

        // Status header
        TextView tvStatusHeader = findViewById(R.id.tv_status_header);
        tvStatusHeader.setText(getString(R.string.conflict_found) + " — " + TimeUtils.formatTime(desiredStart));

        // Member status list
        LinearLayout memberContainer = findViewById(R.id.ll_member_status);
        if (statusNames != null && statusValues != null) {
            for (int i = 0; i < statusNames.size(); i++) {
                View itemView = getLayoutInflater().inflate(R.layout.item_member_status, memberContainer, false);

                TextView tvName = itemView.findViewById(R.id.tv_member_name);
                TextView tvStatus = itemView.findViewById(R.id.tv_member_status);

                tvName.setText(statusNames.get(i));

                String status = statusValues.get(i);
                if ("Busy".equals(status) && busyUntilValues != null && busyUntilValues[i] > 0) {
                    tvStatus.setText(getString(R.string.busy_until, TimeUtils.formatTime(busyUntilValues[i])));
                    tvStatus.setTextColor(getResources().getColor(R.color.accent_warm, getTheme()));
                } else {
                    tvStatus.setText("✓ Free");
                    tvStatus.setTextColor(getResources().getColor(R.color.secondary, getTheme()));
                }

                memberContainer.addView(itemView);
            }
        }

        // Suggested slot card
        TextView tvSuggested = findViewById(R.id.tv_suggested_slot);
        Button btnSchedule = findViewById(R.id.btn_schedule_suggested);

        if (suggestedStart > 0) {
            tvSuggested.setText(getString(R.string.suggested_slot) + ": " +
                    TimeUtils.formatTime(suggestedStart) + " — " +
                    TimeUtils.formatTime(suggestedStart + TimeUtils.ONE_HOUR_MS));

            btnSchedule.setOnClickListener(v -> {
                Intent intent = new Intent(this, SuggestedSlotActivity.class);
                intent.putExtra("group", group);
                intent.putExtra("startTime", suggestedStart);
                intent.putExtra("endTime", suggestedStart + TimeUtils.ONE_HOUR_MS);
                startActivity(intent);
            });
        } else {
            tvSuggested.setText(R.string.no_slot);
            btnSchedule.setVisibility(View.GONE);
        }

        // Edit Time button — open date & time picker
        Button btnEditTime = findViewById(R.id.btn_edit_time);
        btnEditTime.setOnClickListener(v -> showDateTimePicker());
    }

    /**
     * Opens a DatePicker then a TimePicker to let the user manually choose a different time.
     */
    private void showDateTimePicker() {
        Calendar now = Calendar.getInstance();

        // First: pick date
        DatePickerDialog datePicker = new DatePickerDialog(this,
                android.R.style.Theme_Holo_Dialog_MinWidth,
                (view, year, month, dayOfMonth) -> {
                    // Then: pick time
                    TimePickerDialog timePicker = new TimePickerDialog(this,
                            android.R.style.Theme_Holo_Dialog_MinWidth,
                            (view2, hourOfDay, minute) -> {
                                Calendar chosen = Calendar.getInstance();
                                chosen.set(year, month, dayOfMonth, hourOfDay, minute, 0);
                                chosen.set(Calendar.MILLISECOND, 0);

                                long chosenStart = chosen.getTimeInMillis();
                                long chosenEnd = chosenStart + TimeUtils.ONE_HOUR_MS;

                                if (chosenStart < System.currentTimeMillis()) {
                                    Toast.makeText(this, "Cannot pick a time in the past",
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                // Navigate to SuggestedSlotActivity with the custom time
                                Intent intent = new Intent(this, SuggestedSlotActivity.class);
                                intent.putExtra("group", group);
                                intent.putExtra("startTime", chosenStart);
                                intent.putExtra("endTime", chosenEnd);
                                startActivity(intent);
                            },
                            now.get(Calendar.HOUR_OF_DAY),
                            now.get(Calendar.MINUTE),
                            false);
                    timePicker.setTitle("Pick a time");
                    timePicker.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                    timePicker.show();
                },
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH));
        datePicker.getDatePicker().setMinDate(System.currentTimeMillis());
        datePicker.setTitle("Pick a date");
        datePicker.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        datePicker.show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}

