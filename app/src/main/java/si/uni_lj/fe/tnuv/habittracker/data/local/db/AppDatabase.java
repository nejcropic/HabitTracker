package si.uni_lj.fe.tnuv.habittracker.data.local.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;

@Database(entities = {Habit.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {

    public abstract HabitDao habitDao();
}