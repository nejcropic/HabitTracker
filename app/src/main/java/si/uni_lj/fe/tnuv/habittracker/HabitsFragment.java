package si.uni_lj.fe.tnuv.habittracker;
import si.uni_lj.fe.tnuv.habittracker.ui.habits.HabitWithEntry;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.CheckBox;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;
import si.uni_lj.fe.tnuv.habittracker.ui.habits.HabitAdapter;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.recyclerview.widget.LinearLayoutManager;


public class HabitsFragment extends Fragment {

    private static final String TAG = "HabitsFragment";
    private HabitAdapter adapter;
    private HabitDao habitDao;
    private HabitEntryDao entryDao;
    private RecyclerView recyclerView;

    public HabitsFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_habits, container, false);

        recyclerView = view.findViewById(R.id.recycler_habits);

        habitDao = DatabaseClient.getInstance(requireContext()).habitDao();
        entryDao = DatabaseClient.getInstance(requireContext()).habitEntryDao();

        List<Habit> habits = habitDao.getAllHabits();

        if (habits.isEmpty()) {
            Habit defaultHabit = new Habit("Test Habit", true, false, 0, 7, 0xFF66BB6A);
            defaultHabit.sequence = 0;
            habitDao.insert(defaultHabit);
            habits = habitDao.getAllHabits();
        }

        List<HabitWithEntry> list = buildList(habits);

        adapter = new HabitAdapter(list, entryDao, habitDao, habit ->
                ((MainActivity) requireActivity()).openStatsFragment(habit.habit.id));

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        attachDragHelper();

        return view;
    }

    private void attachDragHelper() {
        ItemTouchHelper.Callback callback = new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {

            @Override
            public boolean onMove(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder from,
                                  @NonNull RecyclerView.ViewHolder to) {
                adapter.moveItem(from.getAdapterPosition(), to.getAdapterPosition());
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {}

            @Override
            public void clearView(@NonNull RecyclerView rv,
                                  @NonNull RecyclerView.ViewHolder viewHolder) {
                super.clearView(rv, viewHolder);
                adapter.persistOrder();
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(recyclerView);
    }

    private void showAddHabitDialog() {

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_habit, null);

        EditText inputName = dialogView.findViewById(R.id.input_name);
        CheckBox checkboxMeasurable = dialogView.findViewById(R.id.checkbox_measurable);
        SeekBar seekFrequency = dialogView.findViewById(R.id.seekbar_frequency);
        TextView labelFrequency = dialogView.findViewById(R.id.label_frequency);

        // Live-update the label as the SeekBar moves (progress 0..6 => 1..7 times per 7 days)
        seekFrequency.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int times = progress + 1;
                labelFrequency.setText("Frequency: " + times + " times per 7 days");
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        new AlertDialog.Builder(requireContext())
                .setTitle("Add Habit")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {

                    String name = inputName.getText().toString().trim();
                    boolean isMeasurable = checkboxMeasurable.isChecked();
                    int frequency = seekFrequency.getProgress() + 1;

                    if (!name.isEmpty()) {
                        SharedPreferences prefs = requireContext()
                                .getSharedPreferences(AppPrefs.FILE, 0);
                        boolean addToTop = prefs.getBoolean(AppPrefs.ADD_TO_TOP, false);

                        Habit habit = new Habit(name, true, isMeasurable, 0, frequency, 0xFF66BB6A);

                        if (addToTop) {
                            Integer min = habitDao.getMinSequence();
                            habit.sequence = (min != null) ? min - 1 : 0;
                        } else {
                            Integer max = habitDao.getMaxSequence();
                            habit.sequence = (max != null) ? max + 1 : 0;
                        }

                        habitDao.insert(habit);
                        refreshHabits();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshHabits() {
        List<Habit> habits = habitDao.getAllHabits();
        List<HabitWithEntry> list = buildList(habits);
        adapter.updateItems(list);
    }

    private List<HabitWithEntry> buildList(List<Habit> habits) {
        List<HabitWithEntry> list = new ArrayList<>();
        String today = getTodayDate();
        for (Habit h : habits) {
            HabitEntry entry = entryDao.getEntryForDate(h.id, today);
            HabitWithEntry item = new HabitWithEntry();
            item.habit = h;
            item.entry = entry;
            list.add(item);
        }
        return list;
    }

    @Override
    public void onResume() {
        super.onResume();

        FloatingActionButton fab = requireActivity().findViewById(R.id.fab);
        fab.setOnClickListener(v -> showAddHabitDialog());
        fab.setVisibility(View.VISIBLE);

        // Refresh the list when coming back from settings/delete so name/color/deletion show up
        if (adapter != null) {
            refreshHabits();
        }
    }

    private String getTodayDate() {
        java.text.SimpleDateFormat sdf =
                new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        return sdf.format(new java.util.Date());
    }
}
