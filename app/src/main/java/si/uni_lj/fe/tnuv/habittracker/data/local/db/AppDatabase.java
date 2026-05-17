package si.uni_lj.fe.tnuv.habittracker.data.local.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

@Database(entities = {Habit.class, HabitEntry.class}, version = 18)
public abstract class AppDatabase extends RoomDatabase {

    public abstract HabitDao habitDao();
    public abstract HabitEntryDao habitEntryDao();
}