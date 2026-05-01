package si.uni_lj.fe.tnuv.habittracker.ui.habits;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.R;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.AppDatabase;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class HabitDetailActivity extends AppCompatActivity {

    private HabitEntryDao entryDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_detail);

        long habitId = getIntent().getLongExtra("habit_id", -1);

        AppDatabase db = DatabaseClient.getInstance(this);
        entryDao = db.habitEntryDao();

        long now = System.currentTimeMillis();
        long from = now - (30L * 24 * 60 * 60 * 1000);

        List<HabitEntry> entries = entryDao.getEntriesSince(habitId, from);
    }
}