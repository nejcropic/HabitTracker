package si.uni_lj.fe.tnuv.habittracker;


import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.AppDatabase;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;
import si.uni_lj.fe.tnuv.habittracker.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private BottomNavigationView bottomNav;
    private long currentHabitId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Apply saved dark mode preference before inflating layout
        SharedPreferences prefs = getSharedPreferences(AppPrefs.FILE, 0);
        String mode = prefs.getString(AppPrefs.DARK_MODE, AppPrefs.MODE_SYSTEM);
        if (AppPrefs.MODE_LIGHT.equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (AppPrefs.MODE_DARK.equals(mode)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }

        // Only seed test data on first launch, not on config-change recreation
        if (savedInstanceState == null) {
            AppDatabase db = DatabaseClient.getInstance(this);
            db.clearAllTables();

            HabitDao habitDao = db.habitDao();
            Habit h = new Habit("Testing Habit", true, false, 0, 7, 0xFF66BB6A);
            long habitId = habitDao.insert(h);

            seedTestData((int) habitId);

            Habit measurableHabit =
                    new Habit("Water Intake", true, true, 3000, 7, 0xFF42A5F5);

            long measurableHabitId = habitDao.insert(measurableHabit);

            seedMeasurableTestData((int) measurableHabitId);
        }

        // ViewBinding setup
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        bottomNav = findViewById(R.id.bottom_nav);

        // Default screen — only on first create; recreation restores the previous fragment
        if (savedInstanceState == null) {
            loadFragment(new HabitsFragment());
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment;

            int id = item.getItemId();

            if (id == R.id.nav_home) {
                selectedFragment = new HabitsFragment();
            } else if (id == R.id.nav_settings) {
                selectedFragment = new SettingsFragment();
            } else if (id == R.id.nav_pomodoro) {
                selectedFragment = new PomodoroFragment();
            }else {
                return false;
            }

            return loadFragment(selectedFragment);
        });

        // Optional: FAB action
        binding.fab.setOnClickListener(view -> {
            // TODO: add new habit
        });
    }


    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.container, fragment)
                    .commit();
            // Only the habits list owns the FAB. HabitsFragment.onResume() turns it back on.
            if (!(fragment instanceof HabitsFragment)) {
                binding.fab.setVisibility(android.view.View.GONE);
            }
            return true;
        }
        return false;
    }

    public void goToHabitsList() {
        currentHabitId = -1;

        // Pop everything off the back stack (e.g., StatsFragment) so Back won't
        // return to a deleted habit's stats screen.
        getSupportFragmentManager().popBackStack(
                null,
                androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE
        );

        // Selecting Home triggers the bottom-nav listener which loads HabitsFragment.
        bottomNav.setSelectedItemId(R.id.nav_home);
    }

    public void openHabitSettings(long habitId) {
        HabitSettingsFragment fragment = HabitSettingsFragment.newInstance(habitId);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();

        // Habit settings screen has no FAB
        binding.fab.setVisibility(android.view.View.GONE);
    }

    public void openStatsFragment(long habitId) {
        currentHabitId = habitId;

        StatsFragment fragment = StatsFragment.newInstance(habitId);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();

        // Stats screen has no FAB
        binding.fab.setVisibility(android.view.View.GONE);
    }

    private void seedTestData(int habitId) {
        HabitEntryDao dao = DatabaseClient.getInstance(this).habitEntryDao();
        int[] values = {
                1,
                1,
                1,
                0,
                1,
                1,
                1,
                1
        };
        String[] dates = {
                "2026-05-01",
                "2026-05-02",
                "2026-05-03",
                "2026-05-04",
                "2026-05-05",
                "2026-05-06",
                "2026-05-07",
                "2026-05-08"
        };

        for (int i = 0; i < values.length; i++) {

            HabitEntry entry = new HabitEntry();

            entry.habitId = habitId;
            entry.date = dates[i];
            entry.value = values[i];

            dao.insert(entry);
        }


    }

    private void seedMeasurableTestData(int habitId) {

        HabitEntryDao dao =
                DatabaseClient.getInstance(this).habitEntryDao();

        int[] values = {
                1200,
                1800,
                2500,
                3000,
                2200,
                3500,
                2800,
                3200
        };

        String[] dates = {
                "2026-05-01",
                "2026-05-02",
                "2026-05-03",
                "2026-05-04",
                "2026-05-05",
                "2026-05-06",
                "2026-05-07",
                "2026-05-08"
        };

        for (int i = 0; i < values.length; i++) {

            HabitEntry entry = new HabitEntry();

            entry.habitId = habitId;
            entry.date = dates[i];
            entry.value = values[i];

            dao.insert(entry);
        }
    }
}
