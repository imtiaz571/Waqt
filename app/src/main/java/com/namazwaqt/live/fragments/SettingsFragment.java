package com.namazwaqt.live.fragments;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.preference.ListPreference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.namazwaqt.live.R;

/**
 * SettingsFragment — Preference screen for user settings.
 * 
 * Settings include:
 * - Calculation method (Karachi, MWL, ISNA, etc.)
 * - Madhab (Hanafi / Shafi)
 * - Notification preferences per prayer
 * - Azan audio selection
 * - Language
 * - Default radius
 * - Dark mode toggle
 */
public class SettingsFragment extends PreferenceFragmentCompat {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences, rootKey);
    }
}
