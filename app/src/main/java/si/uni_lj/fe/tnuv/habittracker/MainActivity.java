package si.uni_lj.fe.tnuv.habittracker;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import si.uni_lj.fe.tnuv.habittracker.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private BottomNavigationView bottomNav;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ViewBinding setup
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        bottomNav = findViewById(R.id.bottom_nav);

        // Default screen
        loadFragment(new HabitsFragment());

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment;

            int id = item.getItemId();

            if (id == R.id.nav_home) {
                selectedFragment = new HabitsFragment();
            } else if (id == R.id.nav_stats) {
                selectedFragment = new StatsFragment();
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
        StatsFragment fragment = StatsFragment.newInstance(habitId);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit();

        bottomNav.setSelectedItemId(R.id.nav_stats); // ✅ FIXED
    }
}