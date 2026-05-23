package si.uni_lj.fe.tnuv.habittracker.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.time.LocalDate;

@Entity(tableName = "habits") // Table definition - SQL table
public class Habit {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;

    public boolean isGoodHabit;   // good / bad
    public boolean isMeasurable;  // yes/no habit

    public int targetValue;       // e.g. 10 reps
    public int frequency;         // times per 7 days (1..7)

    public int color;             // store as int (Color)

    public int sequence;          // display order

    public String createdAt;      // "yyyy-MM-dd"

    public String unit;           // measurable habits only, e.g. "ml" or "pages". Null otherwise.

    public Habit(String name, boolean isGoodHabit, boolean isMeasurable,
                 int targetValue, int frequency, int color) {
        this.name = name;
        this.isGoodHabit = isGoodHabit;
        this.isMeasurable = isMeasurable;
        this.targetValue = targetValue;
        this.frequency = frequency;
        this.color = color;
        this.sequence = 0;
        this.createdAt = LocalDate.now().toString();
        this.unit = null;
    }
}
