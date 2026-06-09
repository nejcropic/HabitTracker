package si.uni_lj.fe.tnuv.habittracker;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;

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

    private static final String GRAN_DAY   = "Day";
    private static final String GRAN_WEEK  = "Week";
    private static final String GRAN_MONTH = "Month";
    private static final String GRAN_YEAR  = "Year";
    private static final String[] GRANULARITIES = {GRAN_DAY, GRAN_WEEK, GRAN_MONTH, GRAN_YEAR};

    private static final float VISIBLE_BARS = 10f;

    private long habitId;
    private Habit habit;                              // kept as field for edit dialogs + onResume
    private BarChart chart;
    private List<HabitEntry> allEntries  = new ArrayList<>();
    private List<LocalDate>  bucketDates = new ArrayList<>(); // index → date for Day-tap edits
    private Spinner  rangeSpinner;
    private TextView titleView;
    private TextView goalView;
    private TextView streakView;
    private TextView bestView;
    private TextView rateView;
    private TextView chartHintView;
    private HabitEntryDao entryDao;
    private HabitDao habitDao;
    private int habitColor = 0xFF66BB6A;

    public StatsFragment() {}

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
        titleView     = view.findViewById(R.id.title);
        goalView      = view.findViewById(R.id.text_weekly_goal);
        chartHintView = view.findViewById(R.id.text_chart_hint);
        streakView    = view.findViewById(R.id.streak);
        bestView      = view.findViewById(R.id.best_streak);
        rateView      = view.findViewById(R.id.completion_rate);
        rangeSpinner  = view.findViewById(R.id.spinner_range);
        chart         = view.findViewById(R.id.chart);

        ImageButton optionsBtn = view.findViewById(R.id.btn_habit_options);
        optionsBtn.setOnClickListener(v -> showOptionsMenu(v));

        // ===== DATABASE =====
        entryDao = DatabaseClient.getInstance(requireContext()).habitEntryDao();
        habitDao = DatabaseClient.getInstance(requireContext()).habitDao();

        // ===== CHART TAP — edit a day's entry by tapping its bar (Day view only) =====
        chart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                if (rangeSpinner == null || rangeSpinner.getSelectedItem() == null) return;
                if (!GRAN_DAY.equals(rangeSpinner.getSelectedItem().toString())) return;
                int idx = (int) e.getX();
                if (idx < 0 || idx >= bucketDates.size()) return;
                showEditEntryDialog(bucketDates.get(idx));
            }
            @Override public void onNothingSelected() {}
        });

        // ===== GRANULARITY SPINNER =====
        ArrayAdapter<String> rangeAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                GRANULARITIES
        );
        rangeSpinner.setAdapter(rangeAdapter);
        rangeSpinner.setSelection(1); // default: Week
        rangeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                setupBarChart(GRANULARITIES[position]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Load habit + entries off the main thread; the views above fill in once ready.
        loadHabitData();

        return view;
    }

    // =========================================================================
    // Data loading
    // =========================================================================

    /** Loads the habit and its entries on the background thread, then refreshes the UI. */
    private void loadHabitData() {
        DatabaseClient.databaseExecutor.execute(() -> {
            Habit loaded = habitDao.getHabitById((int) habitId);
            List<HabitEntry> entries = entryDao.getEntriesForHabit((int) habitId);
            entries.sort((a, b) -> a.date.compareTo(b.date));

            FragmentActivity act = getActivity();
            if (act == null) return;
            act.runOnUiThread(() -> {
                if (!isAdded()) return;
                habit = loaded;
                allEntries = entries;
                if (habit != null) {
                    titleView.setText(habit.name);
                    habitColor = habit.color | 0xFF000000;
                    goalView.setText(buildGoalLabel(habit));
                }
                refreshStatCards();
                String gran = (rangeSpinner != null && rangeSpinner.getSelectedItem() != null)
                        ? rangeSpinner.getSelectedItem().toString() : GRAN_WEEK;
                setupBarChart(gran);
            });
        });
    }

    // =========================================================================
    // Chart rendering
    // =========================================================================

    private void setupBarChart(String granularity) {
        LinkedHashMap<LocalDate, Integer> buckets = aggregate(allEntries, granularity);

        List<BarEntry> bars   = new ArrayList<>();
        List<String>   labels = new ArrayList<>();
        bucketDates = new ArrayList<>();

        int i = 0;
        for (Map.Entry<LocalDate, Integer> e : buckets.entrySet()) {
            bars.add(new BarEntry(i++, e.getValue()));
            labels.add(formatLabel(e.getKey(), granularity));
            bucketDates.add(e.getKey());
        }

        // Show tap-to-edit hint only in Day view
        if (chartHintView != null) {
            chartHintView.setVisibility(
                    GRAN_DAY.equals(granularity) ? View.VISIBLE : View.GONE);
        }

        int nightModeFlag = getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        int textColor = (nightModeFlag == android.content.res.Configuration.UI_MODE_NIGHT_YES)
                ? Color.WHITE : Color.BLACK;

        chart.setNoDataTextColor(textColor);

        // Per-bar colouring: full habit colour if the bar meets the pro-rated goal, dimmed otherwise.
        List<Integer> barColors = new ArrayList<>();
        int dimmed = buildDimmedColor();
        for (int j = 0; j < bucketDates.size(); j++) {
            float threshold = (habit != null) ? thresholdFor(granularity, bucketDates.get(j)) : 0f;
            barColors.add(bars.get(j).getY() >= threshold ? habitColor : dimmed);
        }

        BarDataSet dataSet = new BarDataSet(bars, "Progress");
        dataSet.setColors(barColors);
        dataSet.setDrawValues(true);
        dataSet.setValueTextColor(textColor);
        dataSet.setValueTextSize(10f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setExtraBottomOffset(12f);
        chart.setExtraTopOffset(24f);
        chart.setMaxVisibleValueCount(500);

        chart.setDragEnabled(true);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDoubleTapToZoomEnabled(false);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.7f);
        chart.setData(data);

        chart.setVisibleXRangeMaximum(VISIBLE_BARS);
        chart.setVisibleXRangeMinimum(VISIBLE_BARS);
        if (!bars.isEmpty()) {
            chart.moveViewToX(bars.size() - 1);
        }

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

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setGranularity(1f);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextColor(textColor);
        leftAxis.setAxisLineColor(textColor);
        leftAxis.setGridColor(Color.argb(40,
                Color.red(textColor), Color.green(textColor), Color.blue(textColor)));
        chart.getAxisRight().setEnabled(false);

        chart.invalidate();
    }

    // =========================================================================
    // Entry editing (Day-view tap)
    // =========================================================================

    private void showEditEntryDialog(LocalDate date) {
        if (habit == null) return;
        DatabaseClient.databaseExecutor.execute(() -> {
            HabitEntry existing = entryDao.getEntryForDate((int) habitId, date.toString());
            FragmentActivity act = getActivity();
            if (act == null) return;
            act.runOnUiThread(() -> {
                if (!isAdded() || habit == null) return;
                String dateLabel = date.format(
                        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()));
                if (habit.isMeasurable) {
                    showMeasurableEditDialog(date, existing, dateLabel);
                } else {
                    showBooleanEditDialog(date, existing, dateLabel);
                }
            });
        });
    }

    private void showBooleanEditDialog(LocalDate date, HabitEntry existing, String dateLabel) {
        boolean currentlyDone = existing != null && existing.value > 0;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(dateLabel)
                .setMessage(currentlyDone ? "Currently: Done" : "Currently: Not done")
                .setPositiveButton("Done",    (d, w) -> saveEntry(date, 1))
                .setNeutralButton("Not done", (d, w) -> saveEntry(date, 0))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showMeasurableEditDialog(LocalDate date, HabitEntry existing, String dateLabel) {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_measurable_entry, null);

        EditText editCurrent   = dialogView.findViewById(R.id.edit_current_value);
        EditText editDelta     = dialogView.findViewById(R.id.edit_delta);
        TextView textTotal     = dialogView.findViewById(R.id.text_total);
        TextView textUnit      = dialogView.findViewById(R.id.text_unit);
        TextView textUnitDelta = dialogView.findViewById(R.id.text_unit_delta);

        String unit = habit.unit != null ? habit.unit : "";
        textUnit.setText(unit);
        textUnitDelta.setText(unit);

        if (existing != null) {
            editCurrent.setText(String.valueOf(existing.value));
            editCurrent.selectAll();
        }

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                int base  = parseOrZero(editCurrent.getText().toString());
                int delta = parseOrZero(editDelta.getText().toString());
                String deltaStr = editDelta.getText().toString().trim();
                if (!deltaStr.isEmpty() && !deltaStr.equals("-") && delta != 0) {
                    int total = base + delta;
                    textTotal.setText("= " + total + (unit.isEmpty() ? "" : "  " + unit));
                    textTotal.setVisibility(View.VISIBLE);
                } else {
                    textTotal.setVisibility(View.GONE);
                }
            }
        };
        editCurrent.addTextChangedListener(watcher);
        editDelta.addTextChangedListener(watcher);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(dateLabel)
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    int base  = parseOrZero(editCurrent.getText().toString());
                    int delta = parseOrZero(editDelta.getText().toString());
                    saveEntry(date, base + delta);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void saveEntry(LocalDate date, int value) {
        String dateStr = date.toString();
        DatabaseClient.databaseExecutor.execute(() -> {
            HabitEntry entry = entryDao.getEntryForDate((int) habitId, dateStr);
            if (entry == null) {
                entry = new HabitEntry();
                entry.habitId = (int) habitId;
                entry.date    = dateStr;
                entry.value   = value;
                entryDao.insert(entry);
            } else {
                entry.value = value;
                entryDao.update(entry);
            }
            // Reload so the chart and stats reflect the edit.
            List<HabitEntry> reloaded = entryDao.getEntriesForHabit((int) habitId);
            reloaded.sort((a, b) -> a.date.compareTo(b.date));

            FragmentActivity act = getActivity();
            if (act == null) return;
            act.runOnUiThread(() -> {
                if (!isAdded()) return;
                allEntries = reloaded;
                refreshStatCards();
                if (rangeSpinner != null && rangeSpinner.getSelectedItem() != null) {
                    setupBarChart(rangeSpinner.getSelectedItem().toString());
                }
            });
        });
    }

    private static int parseOrZero(String s) {
        if (s == null || s.isEmpty() || s.equals("-")) return 0;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // =========================================================================
    // Stat cards
    // =========================================================================

    private void refreshStatCards() {
        if (allEntries.isEmpty()) {
            streakView.setText("0");
            bestView.setText("0");
            rateView.setText("0%");
        } else {
            streakView.setText(String.valueOf(calculateCurrentStreak(habit, allEntries)));
            bestView.setText(String.valueOf(calculateBestStreak(habit, allEntries)));
            rateView.setText(String.format(Locale.US, "%.1f%%",
                    calculateCompletionScore(habit, allEntries)));
        }
    }

    // =========================================================================
    // Aggregation & label formatting
    // =========================================================================

    private LinkedHashMap<LocalDate, Integer> aggregate(List<HabitEntry> entries, String gran) {
        LinkedHashMap<LocalDate, Integer> buckets = new LinkedHashMap<>();

        if (GRAN_DAY.equals(gran) && !entries.isEmpty()) {
            try {
                LocalDate first = LocalDate.parse(entries.get(0).date);
                LocalDate today = LocalDate.now();
                for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) {
                    buckets.put(d, 0);
                }
            } catch (Exception ignored) {}
        }

        for (HabitEntry e : entries) {
            LocalDate date;
            try {
                date = LocalDate.parse(e.date);
            } catch (Exception ex) {
                continue;
            }
            LocalDate key = bucketKey(date, gran);
            Integer prev = buckets.get(key);
            buckets.put(key, (prev == null ? 0 : prev) + e.value);
        }
        return buckets;
    }

    private LocalDate bucketKey(LocalDate date, String gran) {
        switch (gran) {
            case GRAN_WEEK:  return date.with(DayOfWeek.MONDAY);
            case GRAN_MONTH: return date.withDayOfMonth(1);
            case GRAN_YEAR:  return date.withDayOfYear(1);
            case GRAN_DAY:
            default:         return date;
        }
    }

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

    // =========================================================================
    // Lifecycle
    // =========================================================================

    @Override
    public void onResume() {
        super.onResume();
        if (titleView == null || habitId == 0 || habitDao == null) return;
        // Re-read the habit in case it was edited (name/goal/colour) in HabitSettings.
        DatabaseClient.databaseExecutor.execute(() -> {
            Habit loaded = habitDao.getHabitById((int) habitId);
            FragmentActivity act = getActivity();
            if (act == null) return;
            act.runOnUiThread(() -> {
                if (!isAdded() || loaded == null) return;
                habit = loaded;
                titleView.setText(habit.name);
                goalView.setText(buildGoalLabel(habit));
                int newColor = habit.color | 0xFF000000;
                if (newColor != habitColor) {
                    habitColor = newColor;
                    if (rangeSpinner != null && rangeSpinner.getSelectedItem() != null) {
                        setupBarChart(rangeSpinner.getSelectedItem().toString());
                    }
                }
            });
        });
    }

    // =========================================================================
    // Options menu / delete
    // =========================================================================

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
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_habit_title)
                .setMessage(R.string.delete_habit_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    if (habit == null) {
                        ((MainActivity) requireActivity()).goToHabitsList();
                        return;
                    }
                    final Habit toDelete = habit;
                    DatabaseClient.databaseExecutor.execute(() -> {
                        entryDao.deleteForHabit((int) habitId);
                        habitDao.delete(toDelete);
                        FragmentActivity act = getActivity();
                        if (act == null) return;
                        act.runOnUiThread(() -> {
                            if (!isAdded()) return;
                            ((MainActivity) requireActivity()).goToHabitsList();
                        });
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // =========================================================================
    // Goal label
    // =========================================================================

    private String buildGoalLabel(Habit habit) {
        if (habit == null) return "";
        String unit = (habit.isMeasurable && habit.unit != null && !habit.unit.isEmpty())
                ? " " + habit.unit : "";
        return "Weekly goal: " + habit.frequency + unit;
    }

    /**
     * Pro-rated goal threshold for one bucket.
     * Day  → frequency / 7   (e.g. 5/7 ≈ 0.71 — any logged day clears it)
     * Week → frequency        (direct comparison)
     * Month/Year → daily rate × actual days in that period
     */
    private float thresholdFor(String gran, LocalDate key) {
        float dailyRate = habit.frequency / 7.0f;
        switch (gran) {
            case GRAN_WEEK:  return habit.frequency;
            case GRAN_MONTH: return dailyRate * key.lengthOfMonth();
            case GRAN_YEAR:  return dailyRate * key.lengthOfYear();
            case GRAN_DAY:
            default:         return dailyRate;
        }
    }

    /** Heavily desaturated version of the habit colour used for below-goal bars. */
    private int buildDimmedColor() {
        float[] hsv = new float[3];
        Color.colorToHSV(habitColor, hsv);
        hsv[1] *= 0.25f; // drain to ~25 % saturation
        return Color.HSVToColor(hsv);
    }

    // =========================================================================
    // Score / streak calculations
    // =========================================================================

    private boolean isDone(Habit habit, HabitEntry e) {
        if (habit == null || e == null) return false;
        return e.value > 0;
    }

    private int calculateBestStreak(Habit habit, List<HabitEntry> entries) {
        if (entries.isEmpty()) return 0;
        int best = 0, current = 0;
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
        for (HabitEntry e : entries) entryMap.put(e.date, e.value);

        int streak = 0;
        LocalDate dateToCheck = LocalDate.now();
        if (entryMap.getOrDefault(dateToCheck.toString(), 0) <= 0) {
            dateToCheck = dateToCheck.minusDays(1);
        }
        while (entryMap.getOrDefault(dateToCheck.toString(), 0) > 0) {
            streak++;
            dateToCheck = dateToCheck.minusDays(1);
        }
        return streak;
    }

    private float calculateCompletionScore(Habit habit, List<HabitEntry> entries) {
        if (habit == null || entries == null) return 0f;

        LocalDate today        = LocalDate.now();
        LocalDate sixtyDaysAgo = today.minusDays(59);
        LocalDate startDate    = sixtyDaysAgo;

        if (habit.createdAt != null && !habit.createdAt.isEmpty()) {
            try {
                LocalDate creationDate = LocalDate.parse(habit.createdAt);
                if (creationDate.isAfter(sixtyDaysAgo)) startDate = creationDate;
            } catch (Exception e) {}
        }

        long daysInWindow = ChronoUnit.DAYS.between(startDate, today) + 1;
        if (daysInWindow <= 0) daysInWindow = 1;
        float effectiveDays = Math.max(7.0f, (float) daysInWindow);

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

        float totalTarget = (habit.frequency / 7.0f) * effectiveDays;
        if (totalTarget <= 0) return 0f;
        return Math.min((actualProgress / totalTarget) * 100f, 100f);
    }
}
