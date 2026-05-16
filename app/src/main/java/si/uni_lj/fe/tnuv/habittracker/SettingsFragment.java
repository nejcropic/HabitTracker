package si.uni_lj.fe.tnuv.habittracker;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButtonToggleGroup;

public class SettingsFragment extends Fragment {

    private EditText inputWorkMinutes;
    private EditText inputRestMinutes;

    public SettingsFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        SharedPreferences prefs = requireContext().getSharedPreferences(AppPrefs.FILE, 0);

        MaterialButtonToggleGroup toggleDarkMode = view.findViewById(R.id.toggle_dark_mode);
        MaterialButtonToggleGroup toggleAddPosition = view.findViewById(R.id.toggle_add_position);

        String currentMode = prefs.getString(AppPrefs.DARK_MODE, AppPrefs.MODE_SYSTEM);
        if (AppPrefs.MODE_LIGHT.equals(currentMode)) {
            toggleDarkMode.check(R.id.btn_mode_light);
        } else if (AppPrefs.MODE_DARK.equals(currentMode)) {
            toggleDarkMode.check(R.id.btn_mode_dark);
        } else {
            toggleDarkMode.check(R.id.btn_mode_system);
        }

        boolean addToTop = prefs.getBoolean(AppPrefs.ADD_TO_TOP, false);
        toggleAddPosition.check(addToTop ? R.id.btn_add_top : R.id.btn_add_bottom);

        toggleDarkMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            String mode;
            int nightMode;
            if (checkedId == R.id.btn_mode_light) {
                mode = AppPrefs.MODE_LIGHT;
                nightMode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == R.id.btn_mode_dark) {
                mode = AppPrefs.MODE_DARK;
                nightMode = AppCompatDelegate.MODE_NIGHT_YES;
            } else {
                mode = AppPrefs.MODE_SYSTEM;
                nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            }
            prefs.edit().putString(AppPrefs.DARK_MODE, mode).apply();
            AppCompatDelegate.setDefaultNightMode(nightMode);
        });

        toggleAddPosition.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            prefs.edit().putBoolean(AppPrefs.ADD_TO_TOP, checkedId == R.id.btn_add_top).apply();
        });

        // Pomodoro work/rest durations — pre-fill from prefs, save in onPause()
        inputWorkMinutes = view.findViewById(R.id.input_work_minutes);
        inputRestMinutes = view.findViewById(R.id.input_rest_minutes);

        int workMinutes = prefs.getInt(AppPrefs.POMODORO_WORK_MINUTES, AppPrefs.DEFAULT_WORK_MINUTES);
        int restMinutes = prefs.getInt(AppPrefs.POMODORO_REST_MINUTES, AppPrefs.DEFAULT_REST_MINUTES);
        inputWorkMinutes.setText(String.valueOf(workMinutes));
        inputRestMinutes.setText(String.valueOf(restMinutes));

        return view;
    }

    @Override
    public void onPause() {
        super.onPause();
        savePomodoroDurations();
    }

    private void savePomodoroDurations() {
        SharedPreferences prefs = requireContext().getSharedPreferences(AppPrefs.FILE, 0);
        SharedPreferences.Editor editor = prefs.edit();

        Integer work = parseMinutes(inputWorkMinutes.getText().toString());
        if (work != null) {
            editor.putInt(AppPrefs.POMODORO_WORK_MINUTES, work);
        }

        Integer rest = parseMinutes(inputRestMinutes.getText().toString());
        if (rest != null) {
            editor.putInt(AppPrefs.POMODORO_REST_MINUTES, rest);
        }

        editor.apply();
    }

    // Returns null for empty/invalid input (= keep existing). Clamps valid values to 1..180.
    private Integer parseMinutes(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            int value = Integer.parseInt(text.trim());
            if (value < 1) value = 1;
            if (value > 180) value = 180;
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
