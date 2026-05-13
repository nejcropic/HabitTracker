package si.uni_lj.fe.tnuv.habittracker.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Delete;
import androidx.room.Update;

import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;

@Dao
public interface HabitDao {

    @Insert
    long insert(Habit habit);

    @Update
    void update(Habit habit);

    @Delete
    void delete(Habit habit);

    @Query("SELECT * FROM habits ORDER BY sequence ASC")
    List<Habit> getAllHabits();

    @Query("SELECT MAX(sequence) FROM habits")
    Integer getMaxSequence();

    @Query("SELECT MIN(sequence) FROM habits")
    Integer getMinSequence();

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    Habit getHabitById(int id);
}
