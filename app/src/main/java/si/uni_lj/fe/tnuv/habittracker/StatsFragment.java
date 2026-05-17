package si.uni_lj.fe.tnuv.habittracker;

import android.app.AlertDialog;
import android.graphics.Color;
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

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class StatsFragment extends Fragment {

    private static final String ARG_HABIT_ID = "habit_id";

    // Granularity options shown in the spinner. Each picks how entries get bucketed.
    private static final String GRAN_DAY = "Day";
    private static final String GRAN_WEEK = "Week";
    private static final String GRAN_MONTH = "Month";
    private static final String GRAN_YEAR = "Year";
    private static final String[] GRANULARITIES = {GRAN_DAY, GRAN_WEEK, GRAN_MONTH, GRAN_YEAR};

    // How many bars fit on screen at once before the user needs to scroll.
    private static final float VISIBLE_BARS = 10f;

    private long habitId;
    private BarChart chart;
    private List<HabitEntry> allEntries = new ArrayList<>();
    private Spinner rangeSpinner;
    private TextView titleView;
    private int habitColor = 0xFF66BB6A; // overridden once habit loads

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
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        // ===== VIEWS =====
        titleView = view.findViewById(R.id.title);
        ImageButton optionsBtn = view.findViewById(R.id.btn_habit_options);
        optionsBtn.setOnClickListener(v -> showOptionsMenu(v));

        TextView streakView = view.findViewById(R.id.streak);
        TextView bestView = view.findViewById(R.id.best_streak);
        TextView rateView = view.findViewById(R.id.completion_rate);

        rangeSpinner = view.findViewById(R.id.spinner_range);
        chart = view.findViewById(R.id.chart);

        // ===== DATABASE =====
        HabitEntryDao entryDao = DatabaseClient.getInstance(requireContext()).habitEntryDao();
        HabitDao habitDao = DatabaseClient.getInstance(requireContext()).habitDao();
        Habit habit = habitDao.getHabitById((int) habitId);

        if (habit != null) {
            titleView.setText(habit.name);
            // OR with 0xFF000000 forces opaque alpha for legacy colors stored as 0x00FF00
            habitColor = habit.color | 0xFF000000;
        }

        // ===== LOAD ENTRIES =====
        allEntries = entryDao.getEntriesForHabit((int) habitId);
        allEntries.sort((a, b) -> a.date.compareTo(b.date));

        // ===== STATS =====
        if (allEntries.isEmpty()) {
            streakView.setText("0");
            bestView.setText("0");
            rateView.setText("0%");
        } else {
            int currentStreak = calculateCurrentStreak(habit, allEntries);
            int bestStreak = calculateBestStreak(habit, allEntries);
            float score = calculateCompletionScore(habit, allEntries);
            streakView.setText(String.valueOf(currentStreak));
            bestView.setText(String.valueOf(bestStreak));
            rateView.setText(String.format(Locale.US, "%.1f%%", score));
        }

        // ===== GRANULARITY SPINNER =====
        ArrayAdapter<String> rangeAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                GRANULARITIES
        );
        rangeSpinner.setAdapter(rangeAdapter);
        rangeSpinner.setSelection(0); // default: Day
        rangeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                setupBarChart(GRANULARITIES[position]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // First chart render. The spinner listener also fires once with position 0,
        // but doing it explicitly here keeps the order deterministic if Android skips it.
        setupBarChart(GRAN_DAY);

        return view;
    }

    /**
     * Aggregates {@link #allEntries} into buckets based on {@code granularity} and renders them
     * as a horizontally-scrollable bar chart. For boolean habits the bar height = number of
     * "done" days in that bucket; for measurable habits it = sum of values in the bucket.
     */
    private void setupBarChart(String granularity) {
        // 1. Bucket entries.
        LinkedHashMap<LocalDate, Integer> buckets = aggregate(allEntries, granularity);

        // 2. Build BarEntries + matching X-axis labels.
        List<BarEntry> bars = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int i = 0;
        for (Map.Entry<LocalDate, Integer> e : buckets.entrySet()) {
            bars.add(new BarEntry(i++, e.getValue()));
            labels.add(formatLabel(e.getKey(), granularity));
        }

        // 3. Pick a guaranteed-visible text color for current theme.
        int nightModeFlag = getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        int textColor = (nightModeFlag == android.content.res.Configuration.UI_MODE_NIGHT_YES)
                ? Color.WHITE : Color.BLACK;

        chart.setNoDataTextColor(textColor);

        // 4. Dataset.
        BarDataSet dataSet = new BarDataSet(bars, "Progress");
        dataSet.setColor(habitColor);
        dataSet.setDrawValues(true);
        dataSet.setValueTextColor(textColor);
        dataSet.setValueTextSize(10f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        // 5. Chart-wide settings (set BEFORE setData so first draw picks them up).
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setExtraBottomOffset(12f);
        chart.setExtraTopOffset(24f);
        chart.setMaxVisibleValueCount(500);

        // Horizontal scrolling, no zoom.
        chart.setDragEnabled(true);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDoubleTapToZoomEnabled(false);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.7f);                  // bars take 70% of their X-unit slot
        chart.setData(data);

        // 6. Show only VISIBLE_BARS at a time; the user scrolls to see the rest.
        chart.setVisibleXRangeMaximum(VISIBLE_BARS);
        chart.setVisibleXRangeMinimum(VISIBLE_BARS);
        // Scroll to the most recent (rightmost) bar.
        if (!bars.isEmpty()) {
            chart.moveViewToX(bars.size() - 1);
        }

        // ===== X axis =====
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);
        xAxis.setAxisLineColor(textColor);
        xAxis.setLabelRotationAngle(0f);
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int idx = (int) value;
                if (idx >= 0 && idx < labels.size()) return labels.get(idx);
                return "";
            }
        });

        // ===== Y axis =====
        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setGranularity(1f);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextColor(textColor);
        leftAxis.setAxisLineColor(textColor);
        leftAxis.setGridColor(Color.argb(40, Color.red(textColor), Color.green(textColor), Color.blue(textColor)));
        chart.getAxisRight().setEnabled(false);

        chart.invalidate();
    }

    /** Bucket every entry by the chosen granularity, summing values within each bucket. */
    private LinkedHashMap<LocalDate, Integer> aggregate(List<HabitEntry> entries, String gran) {
        LinkedHashMap<LocalDate, Integer> buckets = new LinkedHashMap<>();
        for (HabitEntry e : entries) {
            LocalDate date;
            try {
                date = LocalDate.parse(e.date);
            } catch (Exception ex) {
                continue; // skip rows with bad dates rather than crashing the screen
            }
            LocalDate key = bucketKey(date, gran);
            Integer prev = buckets.get(key);
            buckets.put(key, (prev == null ? 0 : prev) + e.value);
        }
        return buckets;
    }

    /** Maps a date to the start of its bucket (the bucket's identifying date). */
    private LocalDate bucketKey(LocalDate date, String gran) {
        switch (gran) {
            case GRAN_WEEK:  return date.with(DayOfWeek.MONDAY);
            case GRAN_MONTH: return date.withDayOfMonth(1);
            case GRAN_YEAR:  return date.withDayOfYear(1);
            case GRAN_DAY:
            default:         return date;
        }
    }

    /** Format a bucket key for the X axis. */
    private String formatLabel(LocalDate key, String gran) {
        Locale loc = Locale.getDefault();
        switch (gran) {
            case GRAN_WEEK:  return key.format(DateTimeFormatter.ofPattern("d MMM", loc));
            case GRAN_MONTH: return key.format(DateTimeFormatter.ofPattern("MMM yy", loc));
            case GRAN_YEAR:  return String.valueOf(key.getYear());
            case GRAN_DAY:
            default:         return key.format(DateTimeFormatter.ofPattern("d MMM", loc));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (titleView != null && habitId != 0) {
            HabitDao habitDao = DatabaseClient.getInstance(requireContext()).habitDao();
            Habit habit = habitDao.getHabitById((int) habitId);
            if (habit != null) {
                titleView.setText(habit.name);
                int newColor = habit.color | 0xFF000000;
                if (newColor != habitColor) {
                    habitColor = newColor;
                    // Re-render the chart with the updated color (e.g., after edit-habit save)
                    if (rangeSpinner != null && rangeSpinner.getSelectedItem() != null) {
                        setupBarChart(rangeSpinner.getSelectedItem().toString());
                    }
                }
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
                .setTitle(R.string.delete_habit_title)
                .setMessage(R.string.delete_habit_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    HabitDao habitDao = DatabaseClient.getInstance(requireContext()).habitDao();
                    HabitEntryDao entryDao = DatabaseClient.getInstance(requireContext()).habitEntryDao();
                    Habit habit = habitDao.getHabitById((int) habitId);
                    if (habit != null) {
                        entryDao.deleteForHabit((int) habitId);
                        habitDao.delete(habit);
                    }
                    ((MainActivity) requireActivity()).goToHabitsList();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private boolean isDone(Habit habit, HabitEntry e) {
        if (habit == null || e == null) return false;
        return e.value > 0;
    }

    private int calculateBestStreak(Habit habit, List<HabitEntry> entries) {
        if (entries.isEmpty()) return 0;
        int best = 0;
        int current = 0;
        LocalDate lastDate = null;

        for (HabitEntry e : entries) {
            if (isDone(habit, e)) {
                LocalDate currentDate = LocalDate.parse(e.date);
                if (lastDate == null || currentDate.equals(lastDate.plusDays(1))) {
                    current++;
                } else if (!currentDate.equals(lastDate)) {
                    current = 1;
                }
                best = Math.max(best, current);
                lastDate = currentDate;
            } else {
                current = 0;
                lastDate = null;
            }
        }
        return best;
    }

    private int calculateCurrentStreak(Habit habit, List<HabitEntry> entries) {
        if (entries.isEmpty()) return 0;
        Map<String, Integer> entryMap = new HashMap<>();
        for (HabitEntry e : entries) {
            entryMap.put(e.date, e.value);
        }

        int streak = 0;
        LocalDate dateToCheck = LocalDate.now();

        // If today is not done, check if yesterday was done to potentially continue a streak
        if (entryMap.getOrDefault(dateToCheck.toString(), 0) <= 0) {
            dateToCheck = dateToCheck.minusDays(1);
        }

        while (entryMap.getOrDefault(dateToCheck.toString(), 0) > 0) {
            streak++;
            dateToCheck = dateToCheck.minusDays(1);
        }
        return streak;
    }

    /**
     * Calculates habit score for the last 60 days (or since creation date if more recent).
     * For measurable habits, 'frequency' is the total weekly goal (e.g. 300 pages).
     * Score = (Actual Units Logged) / (Expected Units for the period).
     */
    private float calculateCompletionScore(Habit habit, List<HabitEntry> entries) {
        if (habit == null || entries == null) return 0f;

        LocalDate today = LocalDate.now();
        LocalDate sixtyDaysAgo = today.minusDays(59);
        LocalDate startDate = sixtyDaysAgo;

        if (habit.createdAt != null && !habit.createdAt.isEmpty()) {
            try {
                LocalDate creationDate = LocalDate.parse(habit.createdAt);
                if (creationDate.isAfter(sixtyDaysAgo)) {
                    startDate = creationDate;
                }
            } catch (Exception e) {}
        }

        long daysInWindow = ChronoUnit.DAYS.between(startDate, today) + 1;
        if (daysInWindow <= 0) daysInWindow = 1;

        // Ensure we always compare against at least a full week's goal
        // This prevents getting 100% score on Day 1 with only partial weekly progress.
        float effectiveDaysForTarget = Math.max(7.0f, (float) daysInWindow);

        float actualProgress = 0;
        for (HabitEntry e : entries) {
            try {
                LocalDate entryDate = LocalDate.parse(e.date);
                if (!entryDate.isBefore(startDate) && !entryDate.isAfter(today)) {
                    if (habit.isMeasurable) {
                        actualProgress += e.value;
                    } else {
                        if (e.value > 0) actualProgress += 1.0f;
                    }
                }
            } catch (Exception ex) {}
        }

        float expectedPerDay = habit.frequency / 7.0f;
        float totalTarget = expectedPerDay * effectiveDaysForTarget;

        if (totalTarget <= 0) return 0f;
        float score = (actualProgress / totalTarget) * 100f;
        return Math.min(score, 100f);
    }
}
