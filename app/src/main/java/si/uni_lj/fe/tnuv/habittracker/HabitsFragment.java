package si.uni_lj.fe.tnuv.habittracker;
import si.uni_lj.fe.tnuv.habittracker.ui.habits.HabitWithEntry;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.widget.EditText;
import android.widget.CheckBox;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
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

        // Top-right ⋮ menu — currently just opens the standalone Settings screen.
        view.findViewById(R.id.btn_overflow).setOnClickListener(this::showOverflowMenu);

        habitDao = DatabaseClient.getInstance(requireContext()).habitDao();
        entryDao = DatabaseClient.getInstance(requireContext()).habitEntryDao();

        adapter = new HabitAdapter(new ArrayList<>(), entryDao, habitDao, habit ->
                ((MainActivity) requireActivity()).openStatsFragment(habit.habit.id));

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        attachDragHelper();

        // Load habits off the main thread; the adapter starts empty and is filled
        // in once the query returns.
        refreshHabits();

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

    private void showOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.habits_overflow_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(requireContext(), SettingsActivity.class));
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void showAddHabitDialog() {

        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_add_habit, null);

        EditText inputName = dialogView.findViewById(R.id.input_name);
        CheckBox checkboxMeasurable = dialogView.findViewById(R.id.checkbox_measurable);
        EditText inputFrequency = dialogView.findViewById(R.id.input_frequency);
        View unitLayout = dialogView.findViewById(R.id.layout_unit);
        EditText inputUnit = dialogView.findViewById(R.id.input_unit);
        android.widget.GridLayout colorGrid = dialogView.findViewById(R.id.color_grid);

        // Show/hide the unit field based on the measurable checkbox.
        checkboxMeasurable.setOnCheckedChangeListener((buttonView, isChecked) ->
                unitLayout.setVisibility(isChecked ? View.VISIBLE : View.GONE));

        // Default to the same green that habits used to be hard-coded to.
        ColorPickerHelper colorPicker = new ColorPickerHelper(colorGrid, 0xFF66BB6A);

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.add_habit_title)
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, null) // overridden below to block dismiss on error
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {

                String name = inputName.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(requireContext(),
                            R.string.enter_habit_name, Toast.LENGTH_SHORT).show();
                    return; // keep dialog open
                }

                boolean isMeasurable = checkboxMeasurable.isChecked();

                int frequency = 7;
                try {
                    frequency = Integer.parseInt(inputFrequency.getText().toString());
                } catch (NumberFormatException e) {
                    // Keep default 7
                }
                // Frequency must be at least 1 — zero/negative breaks score math
                if (frequency < 1) frequency = 1;
                // Boolean habits can be done at most once per day, so cap at 7 / 7 days
                if (!isMeasurable && frequency > 7) {
                    frequency = 7;
                    Toast.makeText(requireContext(),
                            R.string.boolean_habit_max_frequency,
                            Toast.LENGTH_SHORT).show();
                }

                SharedPreferences prefs = requireContext()
                        .getSharedPreferences(AppPrefs.FILE, 0);
                boolean addToTop = prefs.getBoolean(AppPrefs.ADD_TO_TOP, false);

                Habit habit = new Habit(name, true, isMeasurable, 0, frequency, colorPicker.getSelectedColor());

                // Only set the unit for measurable habits — meaningless otherwise.
                if (isMeasurable) {
                    String unit = inputUnit.getText().toString().trim();
                    habit.unit = unit.isEmpty() ? null : unit;
                }

                // Compute the new habit's sequence and insert it off the main thread,
                // then reload the list.
                DatabaseClient.databaseExecutor.execute(() -> {
                    if (addToTop) {
                        Integer min = habitDao.getMinSequence();
                        habit.sequence = (min != null) ? min - 1 : 0;
                    } else {
                        Integer max = habitDao.getMaxSequence();
                        habit.sequence = (max != null) ? max + 1 : 0;
                    }
                    habitDao.insert(habit);
                    refreshHabits();
                });

                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private void refreshHabits() {
        DatabaseClient.databaseExecutor.execute(() -> {
            List<Habit> habits = habitDao.getAllHabits();
            List<HabitWithEntry> list = buildList(habits);

            FragmentActivity act = getActivity();
            if (act == null) return;
            act.runOnUiThread(() -> {
                if (!isAdded() || adapter == null) return;
                adapter.updateItems(list);
            });
        });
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
