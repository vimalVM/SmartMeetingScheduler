package com.meetscheduler.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.meetscheduler.R;
import com.meetscheduler.firebase.FirestoreHelper;
import com.meetscheduler.model.Group;
import com.meetscheduler.ui.adapter.GroupAdapter;
import com.meetscheduler.util.LanguageHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Dashboard showing all groups the current user belongs to.
 * FAB to create new group. Menu for Settings and Sign Out.
 */
public class DashboardActivity extends AppCompatActivity implements GroupAdapter.OnGroupClickListener {

    private static final String TAG = "DashboardActivity";

    private RecyclerView recyclerView;
    private GroupAdapter adapter;
    private List<Group> groups;
    private FirestoreHelper firestoreHelper;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }

        TextView tvUserEmail = findViewById(R.id.tv_user_email);
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();
            if (email != null && !email.isEmpty()) {
                tvUserEmail.setText(email);
            }
        }

        firestoreHelper = new FirestoreHelper();
        groups = new ArrayList<>();

        // Setup RecyclerView
        recyclerView = findViewById(R.id.rv_groups);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GroupAdapter(this);
        recyclerView.setAdapter(adapter);

        progressBar = findViewById(R.id.progress_bar);
        tvEmpty = findViewById(R.id.tv_empty);

        // FAB to create group
        FloatingActionButton fab = findViewById(R.id.fab_create_group);
        fab.setOnClickListener(v -> {
            startActivity(new Intent(this, CreateGroupActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadGroups();
    }

    private void loadGroups() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            signOut();
            return;
        }
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        firestoreHelper.getMyGroups(uid,
                querySnapshot -> {
                    List<Group> newGroups = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        Group group = doc.toObject(Group.class);
                        if (group != null) {
                            group.setGroupId(doc.getId());
                            newGroups.add(group);
                        }
                    }
                    // Sort client-side by createdAt descending (newest first)
                    java.util.Collections.sort(newGroups, (g1, g2) -> Long.compare(g2.getCreatedAt(), g1.getCreatedAt()));
                    adapter.submitList(newGroups);
                    progressBar.setVisibility(View.GONE);

                    if (newGroups.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                    }
                },
                e -> {
                    Log.e(TAG, "Failed to load groups", e);
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                    Toast.makeText(this, "Failed to load groups", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onGroupClick(Group group) {
        Intent intent = new Intent(this, ScheduleMeetingActivity.class);
        intent.putExtra("group", group);
        startActivity(intent);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_sign_out) {
            signOut();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void signOut() {
        // Sign out from Firebase
        FirebaseAuth.getInstance().signOut();

        // Sign out from Google
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(this, gso);
        client.signOut().addOnCompleteListener(task -> {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
