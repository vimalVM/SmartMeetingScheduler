package com.meetscheduler.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.appcompat.app.AlertDialog;

import java.util.Locale;

/**
 * Helper class for multi-language support.
 * Supports 6 languages: English, Hindi, Tamil, Telugu, Bengali, Marathi.
 */
public class LanguageHelper {

    private static final String PREF_NAME = "language_pref";
    private static final String KEY_LANGUAGE = "selected_language";

    /**
     * Available language codes and display names.
     */
    public static final String[] LANGUAGE_CODES = {"en", "hi", "ta", "te", "bn", "mr"};
    public static final String[] LANGUAGE_NAMES = {
            "English", "हिंदी (Hindi)", "தமிழ் (Tamil)",
            "తెలుగు (Telugu)", "বাংলা (Bengali)", "मराठी (Marathi)"
    };

    /**
     * Apply the saved locale BEFORE super.onCreate() and setContentView() in every Activity.
     */
    public static void applyLocale(Context context) {
        String langCode = getLanguage(context);
        Locale locale = new Locale(langCode);
        Locale.setDefault(locale);

        Resources resources = context.getResources();
        Configuration config = new Configuration(resources.getConfiguration());
        config.setLocale(locale);
        resources.updateConfiguration(config, resources.getDisplayMetrics());
    }

    /**
     * Save the selected language code to SharedPreferences.
     */
    public static void setLanguage(Context context, String langCode) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, langCode).apply();
    }

    /**
     * Get the currently selected language code. Defaults to "en".
     */
    public static String getLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, "en");
    }

    /**
     * Show a language picker dialog.
     * On selection, saves the language and restarts the entire app so all screens update.
     */
    public static void showLanguagePicker(Activity activity) {
        int currentIndex = 0;
        String currentLang = getLanguage(activity);
        for (int i = 0; i < LANGUAGE_CODES.length; i++) {
            if (LANGUAGE_CODES[i].equals(currentLang)) {
                currentIndex = i;
                break;
            }
        }

        new AlertDialog.Builder(activity)
                .setTitle(com.meetscheduler.R.string.select_language)
                .setSingleChoiceItems(LANGUAGE_NAMES, currentIndex, (dialog, which) -> {
                    String selectedCode = LANGUAGE_CODES[which];
                    setLanguage(activity, selectedCode);
                    dialog.dismiss();

                    // Restart the entire app so all activities get the new locale
                    restartApp(activity);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /**
     * Restart the app from the launcher activity to apply new locale everywhere.
     */
    private static void restartApp(Activity activity) {
        Intent intent = activity.getPackageManager()
                .getLaunchIntentForPackage(activity.getPackageName());
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP |
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
            activity.finishAffinity();
        }
    }
}
