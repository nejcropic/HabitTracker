package si.uni_lj.fe.tnuv.habittracker;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Standalone screen for app settings (dark mode, new-habit position).
 *
 * Settings is self-contained — it only reads/writes SharedPreferences and never touches
 * the database — so it lives in its own Activity, launched from the overflow (⋮) menu on
 * the Habits screen. It simply hosts the existing {@link SettingsFragment}.
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new SettingsFragment())
                    .commit();
        }
    }
}
