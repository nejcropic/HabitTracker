package si.uni_lj.fe.tnuv.habittracker;


import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import si.uni_lj.fe.tnuv.habittracker.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    /** Set by NotificationHelper when launching from a pomodoro notification. */
    public static final String EXTRA_OPEN_POMODORO = "open_pomodoro";

    private ActivityMainBinding binding;
    private BottomNavigationView bottomNav;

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

        // ViewBinding setup
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        bottomNav = findViewById(R.id.bottom_nav);

        // Default screen — only on first create; recreation restores the previous fragment.
        // If launched from a pomodoro notification, jump straight to the Pomodoro tab instead.
        if (savedInstanceState == null) {
            boolean openPomodoro = getIntent() != null
                    && getIntent().getBooleanExtra(EXTRA_OPEN_POMODORO, false);
            if (openPomodoro) {
                loadFragment(new PomodoroFragment());
                bottomNav.setSelectedItemId(R.id.nav_pomodoro);
            } else {
                loadFragment(new HabitsFragment());
            }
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
    }


    private boolean loadFragment(Fragment fragment) {
        if (fragment != null) {
            // Always clear any detail screens (Stats, HabitSettings) that may be on the
            // back stack before switching tabs, so the stack is never left in a dirty state.
            getSupportFragmentManager().popBackStack(
                    null,
                    androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);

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

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // Activity was already alive when the user tapped the notification — switch tabs now.
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_POMODORO, false)) {
            loadFragment(new PomodoroFragment());
            bottomNav.setSelectedItemId(R.id.nav_pomodoro);
        }
    }

    @Override
    public void onBackPressed() {
        androidx.fragment.app.FragmentManager fm = getSupportFragmentManager();
        Fragment current = fm.findFragmentById(R.id.container);

        // If a detail screen (Stats, HabitSettings) is on the back stack, or the user is
        // on Pomodoro/Settings — bring them back to the habits list.
        if (fm.getBackStackEntryCount() > 0 || !(current instanceof HabitsFragment)) {
            fm.popBackStack(null,
                    androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
            loadFragment(new HabitsFragment());
            bottomNav.setSelectedItemId(R.id.nav_home);
            return;
        }

        // Already on the habits list with an empty back stack → exit the app.
        super.onBackPressed();
    }

    public void goToHabitsList() {
        // loadFragment already clears the back stack, then replaces the container.
        // setSelectedItemId keeps the bottom nav highlight correct, but we don't rely
        // on its listener to load the fragment (it's a no-op when home is already selected).
        loadFragment(new HabitsFragment());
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
        StatsFragment fragment = StatsFragment.newInstance(habitId);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();

        // Stats screen has no FAB
        binding.fab.setVisibility(android.view.View.GONE);
    }
}
