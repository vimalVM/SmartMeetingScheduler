package com.meetscheduler.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.meetscheduler.R;
import com.meetscheduler.util.LanguageHelper;

/**
 * Settings activity.
 * Shows current language and allows switching via language picker dialog.
 */
public class SettingsActivity extends AppCompatActivity {

    private TextView tvCurrentLanguage;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        LanguageHelper.applyLocale(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.select_language);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvCurrentLanguage = findViewById(R.id.tv_current_language);
        Button btnChangeLanguage = findViewById(R.id.btn_change_language);

        updateLanguageDisplay();

        btnChangeLanguage.setOnClickListener(v -> {
            LanguageHelper.showLanguagePicker(this);
        });
    }

    private void updateLanguageDisplay() {
        String currentCode = LanguageHelper.getLanguage(this);
        String displayName = "English";

        for (int i = 0; i < LanguageHelper.LANGUAGE_CODES.length; i++) {
            if (LanguageHelper.LANGUAGE_CODES[i].equals(currentCode)) {
                displayName = LanguageHelper.LANGUAGE_NAMES[i];
                break;
            }
        }

        tvCurrentLanguage.setText(displayName);
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
