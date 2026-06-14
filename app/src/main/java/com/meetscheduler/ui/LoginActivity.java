package com.meetscheduler.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.messaging.FirebaseMessaging;
import com.meetscheduler.R;
import com.meetscheduler.firebase.FirestoreHelper;
import com.meetscheduler.model.User;
import com.meetscheduler.util.LanguageHelper;

/**
 * Login screen with Google Sign-In.
 * Requests OAuth scopes for calendar and calendar.events.
 * Saves user info and FCM token to Firestore.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private FirebaseAuth firebaseAuth;
    private GoogleSignInClient googleSignInClient;
    private FirestoreHelper firestoreHelper;
    private ActivityResultLauncher<Intent> signInLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        firebaseAuth = FirebaseAuth.getInstance();
        firestoreHelper = new FirestoreHelper();

        // Configure Google Sign-In with calendar scopes
        String webClientId = getString(R.string.default_web_client_id);
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestServerAuthCode(webClientId)
                .requestEmail()
                .requestScopes(
                        new Scope("https://www.googleapis.com/auth/calendar"),
                        new Scope("https://www.googleapis.com/auth/calendar.events"))
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);

        // Check if already signed in
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser != null) {
            navigateToDashboard();
            return;
        }

        // Set up UI
        Button btnGoogleLogin = findViewById(R.id.btn_google_login);
        btnGoogleLogin.setOnClickListener(v -> signIn());

        // Initialize launcher
        signInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                        try {
                            GoogleSignInAccount account = task.getResult(ApiException.class);
                            if (account != null) {
                                Log.d(TAG, "Google Sign-In success: " + account.getEmail());
                                firebaseAuthWithGoogle(account);
                            }
                        } catch (ApiException e) {
                            Log.e(TAG, "Google Sign-In failed. Status code: " + e.getStatusCode(), e);
                            Toast.makeText(this, "Sign-in failed. Try again.", Toast.LENGTH_LONG).show();
                        }
                    }
                }
        );
    }

    private void signIn() {
        // Sign out any stale Google session first, then start fresh sign-in
        googleSignInClient.signOut().addOnCompleteListener(this, task -> {
            Intent signInIntent = googleSignInClient.getSignInIntent();
            signInLauncher.launch(signInIntent);
        });
    }

    private void firebaseAuthWithGoogle(GoogleSignInAccount account) {
        Log.d(TAG, "Authenticating with Firebase using Google token...");
        AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
        firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Firebase auth successful");
                        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            // Save user to Firestore in background (don't block navigation)
                            saveUserToFirestoreInBackground(firebaseUser);
                        }
                        // Navigate IMMEDIATELY — don't wait for Firestore
                        navigateToDashboard();
                    } else {
                        Log.e(TAG, "Firebase auth failed", task.getException());
                        Toast.makeText(this, "Authentication failed: "
                                + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveUserToFirestoreInBackground(FirebaseUser firebaseUser) {
        // Get FCM token and save user — runs in background, doesn't block UI
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    String fcmToken = task.isSuccessful() ? task.getResult() : null;

                    User user = new User(
                            firebaseUser.getUid(),
                            firebaseUser.getDisplayName(),
                            firebaseUser.getEmail(),
                            firebaseUser.getPhotoUrl() != null ? firebaseUser.getPhotoUrl().toString() : "",
                            fcmToken);

                    firestoreHelper.saveUser(user,
                            aVoid -> Log.d(TAG, "User saved to Firestore"),
                            e -> Log.e(TAG, "Failed to save user (will retry next launch)", e));

                    // Sync calendar availability in background
                    new Thread(() -> {
                        try {
                            com.meetscheduler.calendar.CalendarApiHelper calendarApi = new com.meetscheduler.calendar.CalendarApiHelper(getApplicationContext());
                            long now = System.currentTimeMillis();
                            long nextWeek = now + 7 * 24 * 60 * 60 * 1000L;
                            java.util.List<com.meetscheduler.model.CalendarEvent> events = calendarApi.fetchEvents(now, nextWeek);
                            firestoreHelper.syncUserAvailability(firebaseUser.getUid(), events,
                                    aVoid -> Log.d(TAG, "Calendar availability synced"),
                                    e -> Log.e(TAG, "Failed to sync calendar", e));
                        } catch (Exception e) {
                            Log.e(TAG, "Error fetching calendar for sync", e);
                        }
                    }).start();
                });
    }

    private void navigateToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
