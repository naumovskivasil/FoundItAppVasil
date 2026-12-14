package com.example.founditappvasil;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "FoundItPrefs";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USER_EMAIL = "usr_email";
    private static final String KEY_USER_FNAME = "usr_fname";
    private static final String KEY_USER_LNAME = "usr_lname";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void createLoginSession(String email, String fname, String lname) {
        String cleanEmail = email != null ? email.trim() : "";
        String cleanFname = fname != null ? fname.trim() : "";
        String cleanLname = lname != null ? lname.trim() : "";

        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, !cleanEmail.isEmpty())
                .putString(KEY_USER_EMAIL, cleanEmail)
                .putString(KEY_USER_FNAME, cleanFname)
                .putString(KEY_USER_LNAME, cleanLname)
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false) && !getUserEmail().isEmpty();
    }

    public String getUserEmail() {
        String email = prefs.getString(KEY_USER_EMAIL, "");
        return email.trim();
    }

    public String getUserFirstName() {
        String fname = prefs.getString(KEY_USER_FNAME, "");
        return fname.trim();
    }

    public String getUserLastName() {
        String lname = prefs.getString(KEY_USER_LNAME, "");
        return lname.trim();
    }

    public void logout() {
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_FNAME)
                .remove(KEY_USER_LNAME)
                .apply();
    }
}