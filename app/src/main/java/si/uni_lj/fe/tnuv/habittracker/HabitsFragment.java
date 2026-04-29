package si.uni_lj.fe.tnuv.habittracker;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.app.AlertDialog;
import android.widget.Button;
import android.widget.EditText;
import android.widget.CheckBox;

import androidx.fragment.app.Fragment;

import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.ui.habits.HabitAdapter;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


public class HabitsFragment extends Fragment {

    private static final String TAG = "HabitsFragment";

    public HabitsFragment() {}
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_habits, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_habits);

        HabitDao habitDao = DatabaseClient
                .getInstance(requireContext())
                .habitDao();

        HabitEntryDao entryDao = DatabaseClient
                .getInstance(requireContext())
                .habitEntryDao();

        List<Habit> habits = habitDao.getAllHabits();

        if (habits.isEmpty()) {
            habitDao.insert(new Habit("Test Habit", true, false, 0, 1, 0x00FF00));
            habits = habitDao.getAllHabits();
        }

        HabitAdapter adapter = new HabitAdapter(habits, entryDao);

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        return view;
    }


    private void showAddHabitDialog() {

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_habit, null);

        EditText inputName = dialogView.findViewById(R.id.input_name);
        CheckBox checkboxMeasurable = dialogView.findViewById(R.id.checkbox_measurable);

        new AlertDialog.Builder(requireContext())
                .setTitle("Add Habit")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {

                    String name = inputName.getText().toString().trim();
                    boolean isMeasurable = checkboxMeasurable.isChecked();

                    if (!name.isEmpty()) {

                        HabitDao habitDao = DatabaseClient
                                .getInstance(requireContext())
                                .habitDao();

                        Habit habit = new Habit(
                                name,
                                true,              // default good habit
                                isMeasurable,
                                0,
                                1,
                                0x00FF00
                        );

                        habitDao.insert(habit);

                        refreshHabits(); // 👈 update UI
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshHabits() {

        HabitDao habitDao = DatabaseClient
                .getInstance(requireContext())
                .habitDao();

        HabitEntryDao entryDao = DatabaseClient
                .getInstance(requireContext())
                .habitEntryDao();

        List<Habit> habits = habitDao.getAllHabits();

        HabitAdapter adapter = new HabitAdapter(habits, entryDao);

        RecyclerView recyclerView = requireView().findViewById(R.id.recycler_habits);
        recyclerView.setAdapter(adapter);
    }


    @Override
    public void onResume() {
        super.onResume();

        FloatingActionButton fab = requireActivity().findViewById(R.id.fab);

        fab.setOnClickListener(v -> showAddHabitDialog());
        fab.setVisibility(View.VISIBLE);
    }
}