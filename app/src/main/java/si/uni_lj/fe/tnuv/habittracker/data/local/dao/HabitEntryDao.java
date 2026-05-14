package si.uni_lj.fe.tnuv.habittracker.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

@Dao
public interface HabitEntryDao {

    // Insert new entry
    @Insert
    void insert(HabitEntry entry);

    // Update existing entry
    @Update
    void update(HabitEntry entry);

    // Get ALL entries for a habit
    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId")
    List<HabitEntry> getEntriesForHabit(int habitId);

    // Get entry for specific day (IMPORTANT)
    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND date = :date LIMIT 1")
    HabitEntry getEntryForDate(int habitId, String date);

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND date >= :fromDate ORDER BY date ASC")
    List<HabitEntry> getEntriesSince(long habitId, long fromDate);

    // Delete every entry that belongs to a habit (used when the habit is deleted)
    @Query("DELETE FROM habit_entries WHERE habitId = :habitId")
    void deleteForHabit(int habitId);
}
