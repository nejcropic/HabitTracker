package si.uni_lj.fe.tnuv.habittracker;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

import java.util.List;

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

        HabitEntryDao entryDao = DatabaseClient
                .getInstance(requireContext())
                .habitEntryDao();

        List<HabitEntry> entries = entryDao.getEntriesForHabit((int) habitId);

        // TODO: compute stats here

        return view;
    }
}