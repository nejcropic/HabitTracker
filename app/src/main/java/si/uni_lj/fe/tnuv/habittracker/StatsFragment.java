package si.uni_lj.fe.tnuv.habittracker;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class StatsFragment extends Fragment {

    private static final String ARG_HABIT_ID = "habit_id";

    private long habitId;

    private LineChart chart;

    private List<HabitEntry> allEntries = new ArrayList<>();

    private Spinner rangeSpinner;
    private Spinner periodSpinner;

    private TextView titleView;

    public StatsFragment() {
        // Required empty constructor
    }

    public static StatsFragment newInstance(long habitId) {

        StatsFragment fragment = new StatsFragment();

        Bundle args = new Bundle();
        args.putLong(ARG_HABIT_ID, habitId);

        fragment.setArguments(args);

        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            habitId = getArguments().getLong(ARG_HABIT_ID);
        }
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_stats,
                container,
                false
        );



        // ===== VIEWS =====

        titleView =
                view.findViewById(R.id.title);

        ImageButton optionsBtn =
                view.findViewById(R.id.btn_habit_options);

        optionsBtn.setOnClickListener(v -> showOptionsMenu(v));

        TextView streakView =
                view.findViewById(R.id.streak);

        TextView bestView =
                view.findViewById(R.id.best_streak);

        TextView rateView =
                view.findViewById(R.id.completion_rate);

        rangeSpinner =
                view.findViewById(R.id.spinner_range);

        periodSpinner =
                view.findViewById(R.id.spinner_period);

        chart =
                view.findViewById(R.id.chart);



        // ===== DATABASE =====

        HabitEntryDao entryDao =
                DatabaseClient
                        .getInstance(requireContext())
                        .habitEntryDao();

        HabitDao habitDao =
                DatabaseClient
                        .getInstance(requireContext())
                        .habitDao();

        Habit habit =
                habitDao.getHabitById((int) habitId);

        if (habit != null) {
            titleView.setText(habit.name);
        }



        // ===== LOAD ENTRIES =====

        allEntries =
                entryDao.getEntriesForHabit((int) habitId);

        allEntries.sort((a, b) ->
                a.date.compareTo(b.date)
        );



        if (allEntries.isEmpty()) {

            streakView.setText("0");
            bestView.setText("0");
            rateView.setText("0%");

            return view;
        }



        // ===== STATS =====

        int currentStreak =
                calculateCurrentStreak(allEntries);

        int bestStreak =
                calculateBestStreak(allEntries);

        float rate =
                calculateCompletionRate(allEntries);

        streakView.setText(
                String.valueOf(currentStreak)
        );

        bestView.setText(
                String.valueOf(bestStreak)
        );

        rateView.setText(
                String.format("%.1f%%", rate)
        );



        // ===== RANGE SPINNER =====

        String[] ranges = {
                "Week",
                "Month",
                "Year"
        };

        ArrayAdapter<String> rangeAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_dropdown_item,
                        ranges
                );

        rangeSpinner.setAdapter(rangeAdapter);



        rangeSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        updatePeriodSpinner(position);
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent
                    ) {

                    }
                });



        // ===== PERIOD SPINNER =====

        periodSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        updateChart();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent
                    ) {

                    }
                });



        // ===== INITIAL CHART =====

        setupChart(allEntries);

        return view;
    }



    private void updatePeriodSpinner(int rangePosition) {

        String[] periods;

        if (rangePosition == 0) {

            // WEEK

            periods = new String[] {
                    "All Weeks",
                    "This Week",
                    "Last Week"
            };

        } else if (rangePosition == 1) {

            // MONTH

            periods = new String[] {
                    "January",
                    "February",
                    "March",
                    "April",
                    "May",
                    "June",
                    "July",
                    "August",
                    "September",
                    "October",
                    "November",
                    "December"
            };

        } else {

            // YEAR

            periods = new String[] {
                    "2024",
                    "2025",
                    "2026"
            };
        }



        ArrayAdapter<String> periodAdapter =
                new ArrayAdapter<>(
                        requireContext(),
                        android.R.layout.simple_spinner_dropdown_item,
                        periods
                );

        periodSpinner.setAdapter(periodAdapter);
    }



    private void updateChart() {

        String range =
                rangeSpinner.getSelectedItem().toString();

        String period =
                periodSpinner.getSelectedItem().toString();

        List<HabitEntry> filtered =
                filterEntries(
                        allEntries,
                        range,
                        period
                );

        setupChart(filtered);
    }



    private List<HabitEntry> filterEntries(
            List<HabitEntry> entries,
            String range,
            String period
    ) {

        List<HabitEntry> filtered =
                new ArrayList<>();



        for (HabitEntry e : entries) {

            if (range.equals("Month")) {

                String month = "";

                switch (period) {

                    case "January":
                        month = "-01-";
                        break;

                    case "February":
                        month = "-02-";
                        break;

                    case "March":
                        month = "-03-";
                        break;

                    case "April":
                        month = "-04-";
                        break;

                    case "May":
                        month = "-05-";
                        break;

                    case "June":
                        month = "-06-";
                        break;

                    case "July":
                        month = "-07-";
                        break;

                    case "August":
                        month = "-08-";
                        break;

                    case "September":
                        month = "-09-";
                        break;

                    case "October":
                        month = "-10-";
                        break;

                    case "November":
                        month = "-11-";
                        break;

                    case "December":
                        month = "-12-";
                        break;
                }

                if (e.date.contains(month)) {
                    filtered.add(e);
                }

            } else if (range.equals("Year")) {

                if (e.date.startsWith(period)) {
                    filtered.add(e);
                }

            } else {

                // WEEK
                // temporary
                filtered = entries;
                break;
            }
        }

        return filtered;
    }



    private void setupChart(List<HabitEntry> entries) {

        List<Entry> chartEntries =
                new ArrayList<>();

        List<String> dates =
                new ArrayList<>();



        for (int i = 0; i < entries.size(); i++) {

            HabitEntry e = entries.get(i);

            chartEntries.add(
                    new Entry(i, e.value)
            );

            dates.add(
                    e.date.substring(5)
            );
        }



        LineDataSet dataSet =
                new LineDataSet(
                        chartEntries,
                        "Progress"
                );

        dataSet.setLineWidth(3f);

        dataSet.setDrawCircles(true);

        dataSet.setCircleRadius(4f);

        dataSet.setMode(
                LineDataSet.Mode.CUBIC_BEZIER
        );

        dataSet.setDrawFilled(true);



        LineData lineData =
                new LineData(dataSet);

        chart.setData(lineData);



        // ===== CHART STYLE =====

        chart.getDescription().setEnabled(false);

        chart.getLegend().setEnabled(false);

        chart.animateX(500);

        chart.setDrawGridBackground(false);

        chart.setExtraBottomOffset(8f);



        // ===== X AXIS =====

        XAxis xAxis = chart.getXAxis();

        xAxis.setPosition(
                XAxis.XAxisPosition.BOTTOM
        );

        xAxis.setGranularity(1f);

        xAxis.setLabelRotationAngle(-45f);

        xAxis.setDrawGridLines(false);

        xAxis.setValueFormatter(
                new ValueFormatter() {

                    @Override
                    public String getFormattedValue(
                            float value
                    ) {

                        int index = (int) value;

                        if (
                                index >= 0 &&
                                        index < dates.size()
                        ) {

                            return dates.get(index);
                        }

                        return "";
                    }
                });



        // ===== Y AXIS =====

        YAxis leftAxis =
                chart.getAxisLeft();

        leftAxis.setGranularity(1f);



        // ===== RIGHT AXIS =====

        chart.getAxisRight().setEnabled(false);



        // ===== REFRESH =====

        chart.invalidate();
    }



    @Override
    public void onResume() {
        super.onResume();

        // Refresh the title in case the habit name was changed in settings
        if (titleView != null && habitId != 0) {
            HabitDao habitDao =
                    DatabaseClient.getInstance(requireContext()).habitDao();
            Habit habit = habitDao.getHabitById((int) habitId);
            if (habit != null) {
                titleView.setText(habit.name);
            }
        }
    }

    private void showOptionsMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.habit_options_menu, popup.getMenu());

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_edit) {
                ((MainActivity) requireActivity()).openHabitSettings(habitId);
                return true;
            } else if (id == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            return false;
        });

        popup.show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete habit")
                .setMessage("This will permanently delete the habit and all of its entries.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    HabitDao habitDao =
                            DatabaseClient.getInstance(requireContext()).habitDao();
                    HabitEntryDao entryDao =
                            DatabaseClient.getInstance(requireContext()).habitEntryDao();

                    Habit habit = habitDao.getHabitById((int) habitId);
                    if (habit != null) {
                        entryDao.deleteForHabit((int) habitId);
                        habitDao.delete(habit);
                    }

                    // Clears the back stack and shows the habits list with Home highlighted
                    ((MainActivity) requireActivity()).goToHabitsList();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean isDone(HabitEntry e) {

        return e != null && e.value > 0;
    }



    private int calculateBestStreak(
            List<HabitEntry> entries
    ) {

        int best = 0;
        int current = 0;

        for (HabitEntry e : entries) {

            if (isDone(e)) {

                current++;

                best = Math.max(best, current);

            } else {

                current = 0;
            }
        }

        return best;
    }



    private int calculateCurrentStreak(
            List<HabitEntry> entries
    ) {

        int streak = 0;

        for (
                int i = entries.size() - 1;
                i >= 0;
                i--
        ) {

            if (isDone(entries.get(i))) {

                streak++;

            } else {

                break;
            }
        }

        return streak;
    }



    private float calculateCompletionRate(
            List<HabitEntry> entries
    ) {

        if (entries.isEmpty()) {
            return 0f;
        }

        int done = 0;

        for (HabitEntry e : entries) {

            if (isDone(e)) {
                done++;
            }
        }

        return (done * 100f) / entries.size();
    }
}