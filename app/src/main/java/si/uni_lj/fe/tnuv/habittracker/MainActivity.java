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
            Habit h = new Habit("Testing Habit", true, false, 0, 1, 0x00FF00);
            long habitId = habitDao.insert(h);

            seedTestData((int) habitId);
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
            } else if (id == R.id.nav_stats) {
                if (currentHabitId != -1) {
                    selectedFragment = StatsFragment.newInstance(currentHabitId);
                } else {
                    // fallback (no habit selected yet)
                    selectedFragment = new StatsFragment();
                }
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
            return true;
        }
        return false;
    }

    public void openStatsFragment(long habitId) {
        currentHabitId = habitId;

        StatsFragment fragment = StatsFragment.newInstance(habitId);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();

        bottomNav.setSelectedItemId(R.id.nav_stats);
    }

    private void seedTestData(int habitId) {
        HabitEntryDao dao = DatabaseClient.getInstance(this).habitEntryDao();

        HabitEntry e1 = new HabitEntry();
        e1.habitId = habitId;
        e1.date = "2026-04-20";
        e1.value = 1;
        dao.insert(e1);

        HabitEntry e2 = new HabitEntry();
        e2.habitId = habitId;
        e2.date = "2026-04-21";
        e2.value = 1;
        dao.insert(e2);

        HabitEntry e3 = new HabitEntry();
        e3.habitId = habitId;
        e3.date = "2026-04-22";
        e3.value = 0;
        dao.insert(e3);

        HabitEntry e4 = new HabitEntry();
        e4.habitId = habitId;
        e4.date = "2026-04-23";
        e4.value = 1;
        dao.insert(e4);

        HabitEntry e5 = new HabitEntry();
        e5.habitId = habitId;
        e5.date = "2026-04-24";
        e5.value = 1;
        dao.insert(e5);
    }
}
