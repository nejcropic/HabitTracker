package si.uni_lj.fe.tnuv.habittracker.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "habit_entries")
public class HabitEntry {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int habitId;

    public String date = "yyyy-MM-dd"; // "2026-04-28"

    public int value; // 0/1 or numeric
}