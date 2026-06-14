package com.meetscheduler.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.meetscheduler.R;
import com.meetscheduler.adapter.UserSuggestionAdapter;
import com.meetscheduler.firebase.FirestoreHelper;
import com.meetscheduler.model.Group;
import com.meetscheduler.util.LanguageHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Activity to create a new group.
 * Allows adding up to 6 members by searching their registered email.
 * Features Gmail-style autocomplete with name + email suggestions from Firestore.
 */
public class CreateGroupActivity extends AppCompatActivity {

    private static final String TAG = "CreateGroupActivity";
    private static final int MAX_MEMBERS = 6;

    private TextInputEditText etGroupName;
    private AutoCompleteTextView etMemberEmail;
    private ChipGroup chipGroup;
    private Button btnCreateGroup;
    private ProgressBar progressBar;
    private FirestoreHelper firestoreHelper;

    private List<String> memberUids = new ArrayList<>();
    private List<String> memberEmails = new ArrayList<>();
    private UserSuggestionAdapter suggestionAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_group);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.create_group);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        firestoreHelper = new FirestoreHelper();

        etGroupName = findViewById(R.id.et_group_name);
        etMemberEmail = findViewById(R.id.et_member_email);
        chipGroup = findViewById(R.id.chip_group_members);
        btnCreateGroup = findViewById(R.id.btn_create_group);
        progressBar = findViewById(R.id.progress_bar);

        // Setup AutoCompleteTextView
        // Remove inputType that blocks autocomplete, use TEXT type instead
        etMemberEmail.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etMemberEmail.setThreshold(1); // Start suggesting after 1 character

        // Initialize adapter with empty list
        suggestionAdapter = new UserSuggestionAdapter(this, new ArrayList<>());
        etMemberEmail.setAdapter(suggestionAdapter);

        // When user taps a suggestion from the dropdown, auto-add that member
        etMemberEmail.setOnItemClickListener((parent, view, position, id) -> {
            UserSuggestionAdapter.UserSuggestion selected = suggestionAdapter.getItem(position);
            if (selected != null) {
                addMemberDirectly(selected.uid, selected.name, selected.email);
            }
        });

        // Force show dropdown when text changes (needed for some devices)
        etMemberEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() >= 1) {
                    etMemberEmail.showDropDown();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Add current user as first member
        String currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String currentEmail = FirebaseAuth.getInstance().getCurrentUser().getEmail();
        memberUids.add(currentUid);
        memberEmails.add(currentEmail);
        addChip(currentEmail + " " + getString(R.string.you));

        com.google.android.material.textfield.TextInputLayout tilMemberEmail = findViewById(R.id.til_member_email);
        tilMemberEmail.setEndIconOnClickListener(v -> searchAndAddMember());
        btnCreateGroup.setOnClickListener(v -> createGroup());

        // Fetch all registered users for autocomplete
        fetchAllUsersForAutocomplete();
    }

    /**
     * Fetch all users from Firestore and populate the autocomplete adapter.
     */
    private void fetchAllUsersForAutocomplete() {
        String currentEmail = FirebaseAuth.getInstance().getCurrentUser().getEmail();

        firestoreHelper.getAllUsers(
                querySnapshot -> {
                    List<UserSuggestionAdapter.UserSuggestion> suggestions = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        String email = doc.getString("email");
                        String name = doc.getString("name");
                        String uid = doc.getId();

                        // Don't suggest the current user
                        if (email != null && !email.equals(currentEmail)) {
                            suggestions.add(new UserSuggestionAdapter.UserSuggestion(uid, name, email));
                        }
                    }

                    Log.d(TAG, "Loaded " + suggestions.size() + " users for autocomplete");
                    suggestionAdapter.updateSuggestions(suggestions);
                },
                e -> Log.e(TAG, "Failed to load users for autocomplete", e)
        );
    }

    /**
     * Directly add a member from the autocomplete selection (no Firestore lookup needed).
     */
    private void addMemberDirectly(String uid, String name, String email) {
        if (memberEmails.contains(email)) {
            etMemberEmail.setText("");
            Toast.makeText(this, R.string.member_already_added, Toast.LENGTH_SHORT).show();
            return;
        }

        if (memberEmails.size() >= MAX_MEMBERS) {
            Toast.makeText(this, getString(R.string.max_members_allowed, MAX_MEMBERS), Toast.LENGTH_SHORT).show();
            return;
        }

        memberUids.add(uid);
        memberEmails.add(email);
        addChip(name != null && !name.isEmpty() ? name : email);

        etMemberEmail.setText("");
        Toast.makeText(this, R.string.member_added, Toast.LENGTH_SHORT).show();
    }

    /**
     * Fallback: search by email manually (when user presses + button).
     */
    private void searchAndAddMember() {
        String email = etMemberEmail.getText().toString().trim().toLowerCase();

        if (TextUtils.isEmpty(email)) {
            etMemberEmail.setError(getString(R.string.enter_email));
            return;
        }

        if (memberEmails.contains(email)) {
            etMemberEmail.setError(getString(R.string.member_already_added));
            return;
        }

        if (memberEmails.size() >= MAX_MEMBERS) {
            Toast.makeText(this, getString(R.string.max_members_allowed, MAX_MEMBERS), Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        com.google.android.material.textfield.TextInputLayout tilMemberEmail = findViewById(R.id.til_member_email);
        tilMemberEmail.setEndIconVisible(false);

        firestoreHelper.searchUserByEmail(email,
                querySnapshot -> {
                    progressBar.setVisibility(View.GONE);
                    tilMemberEmail.setEndIconVisible(true);

                    if (querySnapshot.isEmpty()) {
                        etMemberEmail.setError(getString(R.string.user_not_found));
                        return;
                    }

                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    String uid = doc.getId();
                    String name = doc.getString("name");
                    String userEmail = doc.getString("email");

                    memberUids.add(uid);
                    memberEmails.add(userEmail);
                    addChip(name != null ? name : userEmail);

                    etMemberEmail.setText("");
                    Toast.makeText(this, R.string.member_added, Toast.LENGTH_SHORT).show();
                },
                e -> {
                    progressBar.setVisibility(View.GONE);
                    tilMemberEmail.setEndIconVisible(true);
                    Log.e(TAG, "Search failed", e);
                    Toast.makeText(this, "Search failed", Toast.LENGTH_SHORT).show();
                });
    }

    private void addChip(String label) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setCloseIconVisible(true);
        chip.setChipBackgroundColorResource(R.color.surface2);
        chip.setTextColor(getResources().getColor(R.color.text_primary, getTheme()));

        chip.setOnCloseIconClickListener(v -> {
            int index = chipGroup.indexOfChild(chip);
            if (index > 0) { // Don't remove the creator (index 0)
                chipGroup.removeView(chip);
                memberUids.remove(index);
                memberEmails.remove(index);
            } else {
                Toast.makeText(this, R.string.cannot_remove_self, Toast.LENGTH_SHORT).show();
            }
        });

        chipGroup.addView(chip);
    }

    private void createGroup() {
        String groupName = etGroupName.getText().toString().trim();

        if (TextUtils.isEmpty(groupName)) {
            etGroupName.setError(getString(R.string.enter_group_name));
            return;
        }

        if (memberUids.size() < 2) {
            Toast.makeText(this, R.string.add_more_members, Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnCreateGroup.setEnabled(false);

        String currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Group group = new Group();
        group.setGroupName(groupName);
        group.setCreatedBy(currentUid);
        group.setMemberUids(new ArrayList<>(memberUids));
        group.setMemberEmails(new ArrayList<>(memberEmails));

        firestoreHelper.createGroup(group,
                docRef -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, R.string.group_created, Toast.LENGTH_SHORT).show();
                    finish();
                },
                e -> {
                    progressBar.setVisibility(View.GONE);
                    btnCreateGroup.setEnabled(true);
                    Log.e(TAG, "Failed to create group", e);
                    Toast.makeText(this, R.string.failed_create_group, Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
