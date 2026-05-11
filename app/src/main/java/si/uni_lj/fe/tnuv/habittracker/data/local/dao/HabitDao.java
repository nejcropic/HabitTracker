package si.uni_lj.fe.tnuv.habittracker.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Delete;

import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;

@Dao
public interface HabitDao {

    @Insert
    long insert(Habit habit);

    @Delete
    void delete(Habit habit);

    @Query("SELECT * FROM habits ORDER BY id DESC")
    List<Habit> getAllHabits();
}