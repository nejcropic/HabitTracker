package si.uni_lj.fe.tnuv.habittracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;

public class HabitSettingsFragment extends Fragment {

    private static final String ARG_HABIT_ID = "habit_id";

    private long habitId;
    private HabitDao habitDao;
    private Habit habit;

    public HabitSettingsFragment() {}

    public static HabitSettingsFragment newInstance(long habitId) {
        HabitSettingsFragment f = new HabitSettingsFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_HABIT_ID, habitId);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            habitId = getArguments().getLong(ARG_HABIT_ID);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_habit_settings, container, false);

        EditText inputName = view.findViewById(R.id.input_name);
        GridLayout colorGrid = view.findViewById(R.id.color_grid);
        EditText inputFrequency = view.findViewById(R.id.input_frequency);
        View labelUnit = view.findViewById(R.id.label_unit);   // TextInputLayout wrapper
        EditText inputUnit = view.findViewById(R.id.input_unit);
        Button saveBtn = view.findViewById(R.id.btn_save);

        habitDao = DatabaseClient.getInstance(requireContext()).habitDao();

        // Load the habit off the main thread, then populate the form once it returns.
        DatabaseClient.databaseExecutor.execute(() -> {
            Habit loaded = habitDao.getHabitById((int) habitId);
            FragmentActivity act = getActivity();
            if (act == null) return;
            act.runOnUiThread(() -> {
                if (!isAdded()) return;
                if (loaded == null) {
                    getParentFragmentManager().popBackStack();
                    return;
                }
                habit = loaded;

                // ===== Name =====
                inputName.setText(habit.name);

                // ===== Color =====
                ColorPickerHelper colorPicker = new ColorPickerHelper(colorGrid, habit.color);

                // ===== Frequency (Goal per 7 days) =====
                inputFrequency.setText(String.valueOf(habit.frequency));

                // ===== Unit (measurable habits only) =====
                if (habit.isMeasurable) {
                    labelUnit.setVisibility(View.VISIBLE);
                    inputUnit.setText(habit.unit == null ? "" : habit.unit);
                } else {
                    labelUnit.setVisibility(View.GONE);
                }

                // ===== Save =====
                saveBtn.setOnClickListener(v -> {
                    String newName = inputName.getText().toString().trim();
                    if (newName.isEmpty()) {
                        inputName.setError(getString(R.string.name_cannot_be_empty));
                        return;
                    }

                    int newFrequency = 7;
                    try {
                        newFrequency = Integer.parseInt(inputFrequency.getText().toString());
                        if (newFrequency < 1) newFrequency = 1;
                    } catch (NumberFormatException e) {
                        // Keep default or show error
                    }
                    // Boolean habits can be done at most once per day, so cap at 7 / 7 days
                    if (!habit.isMeasurable && newFrequency > 7) {
                        newFrequency = 7;
                        Toast.makeText(requireContext(),
                                R.string.boolean_habit_max_frequency,
                                Toast.LENGTH_SHORT).show();
                    }

                    habit.name = newName;
                    habit.color = colorPicker.getSelectedColor();
                    habit.frequency = newFrequency;
                    if (habit.isMeasurable) {
                        String unit = inputUnit.getText().toString().trim();
                        habit.unit = unit.isEmpty() ? null : unit;
                    }

                    final Habit toSave = habit;
                    DatabaseClient.databaseExecutor.execute(() -> habitDao.update(toSave));

                    getParentFragmentManager().popBackStack();
                });
            });
        });

        return view;
    }
}
