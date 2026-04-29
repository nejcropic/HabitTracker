package si.uni_lj.fe.tnuv.habittracker.ui.habits;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import si.uni_lj.fe.tnuv.habittracker.R;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.ViewHolder> {

    private List<Habit> habits;
    private HabitEntryDao entryDao;

    public HabitAdapter(List<Habit> habits, HabitEntryDao entryDao) {
        this.habits = habits;
        this.entryDao = entryDao;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_habit, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Habit habit = habits.get(position);
        holder.name.setText(habit.name);

        String today = getTodayDate();
        HabitEntry entry = entryDao.getEntryForDate(habit.id, today);

        // BOOLEAN habit
        if (!habit.isMeasurable) {

            holder.checkbox.setVisibility(View.VISIBLE);
            holder.editText.setVisibility(View.GONE);

            boolean isDone = entry != null && entry.value == 1;
            holder.checkbox.setChecked(isDone);

            holder.checkbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (entry == null) {
                    HabitEntry newEntry = new HabitEntry();
                    newEntry.habitId = habit.id;
                    newEntry.date = today;
                    newEntry.value = isChecked ? 1 : 0;
                    entryDao.insert(newEntry);
                } else {
                    entry.value = isChecked ? 1 : 0;
                    entryDao.update(entry);
                }
            });
        }

        // MEASURABLE habit
        else {
            holder.checkbox.setVisibility(View.GONE);
            holder.editText.setVisibility(View.VISIBLE);

            if (entry != null) {
                holder.editText.setText(String.valueOf(entry.value));
            } else {
                holder.editText.setText("");
            }

            holder.editText.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    String text = holder.editText.getText().toString();
                    if (!text.isEmpty()) {
                        int value = Integer.parseInt(text);

                        if (entry == null) {
                            HabitEntry newEntry = new HabitEntry();
                            newEntry.habitId = habit.id;
                            newEntry.date = today;
                            newEntry.value = value;
                            entryDao.insert(newEntry);
                        } else {
                            entry.value = value;
                            entryDao.update(entry);
                        }
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return habits.size();
    }

    // 🔹 ViewHolder HERE (this is what you were missing)
    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView name;
        CheckBox checkbox;
        EditText editText;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.text_habit_name);
            checkbox = itemView.findViewById(R.id.checkbox_done);
            editText = itemView.findViewById(R.id.edit_value);
        }
    }

    private String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }
}