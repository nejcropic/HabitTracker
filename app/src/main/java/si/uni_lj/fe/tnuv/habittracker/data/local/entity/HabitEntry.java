package si.uni_lj.fe.tnuv.habittracker.data.local.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "habit_entries",
        foreignKeys = @ForeignKey(
                entity = Habit.class,
                parentColumns = "id",
                childColumns = "habitId",
                onDelete = ForeignKey.CASCADE
        ),
        // index on habitId speeds up per-habit queries; the (habitId, date) unique
        // index prevents two rows for the same habit on the same day.
        indices = {
                @Index(value = "habitId"),
                @Index(value = {"habitId", "date"}, unique = true)
        }
)
public class HabitEntry {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "habitId")
    public int habitId;

    public String date; // "yyyy-MM-dd" e.g. "2026-04-28"

    public int value; // 0/1 for boolean habits, numeric for measurable
}
