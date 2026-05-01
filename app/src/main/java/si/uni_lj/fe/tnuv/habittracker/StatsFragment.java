package si.uni_lj.fe.tnuv.habittracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.util.List;
import com.github.mikephil.charting.data.Entry;
import java.util.ArrayList;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class StatsFragment extends Fragment {

    private static final String ARG_HABIT_ID = "habit_id";
    private long habitId;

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
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_stats, container, false);

        TextView streakView = view.findViewById(R.id.streak);
        TextView bestView = view.findViewById(R.id.best_streak);
        TextView rateView = view.findViewById(R.id.completion_rate);
        LineChart chart = view.findViewById(R.id.chart);

        HabitEntryDao entryDao = DatabaseClient
                .getInstance(requireContext())
                .habitEntryDao();

        List<HabitEntry> entries = entryDao.getEntriesForHabit((int) habitId);
        entries.sort((a, b) -> a.date.compareTo(b.date));
        if (entries.isEmpty()) {
            streakView.setText("0");
            bestView.setText("0");
            rateView.setText("0%");

            return view;
        }

        // TODO: compute stats here

        int currentStreak = calculateCurrentStreak(entries);
        int bestStreak = calculateBestStreak(entries);
        float rate = calculateCompletionRate(entries);

        rateView.setText(String.format("%.1f%%", rate));
        streakView.setText(String.valueOf(currentStreak));
        bestView.setText(String.valueOf(bestStreak));


        List<Entry> chartEntries = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            chartEntries.add(new Entry(i, entries.get(i).value));
        }

        LineDataSet dataSet = new LineDataSet(chartEntries, "Progress");
        dataSet.setDrawCircles(true);
        dataSet.setLineWidth(2f);

        LineData lineData = new LineData(dataSet);
        chart.setData(lineData);
        chart.invalidate();

        return view;
    }
    private boolean isDone(HabitEntry e) {
        return e != null && e.value > 0;
    }

    private int calculateBestStreak(List<HabitEntry> entries) {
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

    private int calculateCurrentStreak(List<HabitEntry> entries) {
        int streak = 0;

        for (int i = entries.size() - 1; i >= 0; i--) {
            if (isDone(entries.get(i))) {
                streak++;
            } else {
                break;
            }
        }

        return streak;
    }

    private float calculateCompletionRate(List<HabitEntry> entries) {
        if (entries.isEmpty()) return 0f;

        int done = 0;

        for (HabitEntry e : entries) {
            if (isDone(e)) done++;
        }

        return (done * 100f) / entries.size();
    }
}