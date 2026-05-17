package si.uni_lj.fe.tnuv.habittracker.ui.habits;
import si.uni_lj.fe.tnuv.habittracker.ui.habits.HabitWithEntry;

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
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.ViewHolder> {
    private List<HabitWithEntry> items;
    private HabitEntryDao entryDao;
    private HabitDao habitDao;

    public interface OnHabitClickListener {
        void onHabitClick(HabitWithEntry habit);
    }

    private OnHabitClickListener listener;

    public HabitAdapter(List<HabitWithEntry> items, HabitEntryDao entryDao, HabitDao habitDao, OnHabitClickListener listener) {
        this.items = items;
        this.entryDao = entryDao;
        this.habitDao = habitDao;
        this.listener = listener;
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

        HabitWithEntry item = items.get(position);
        Habit habit = item.habit;
        HabitEntry entry = item.entry;

        holder.name.setText(habit.name);
        // OR with 0xFF000000 forces opaque alpha so the bar is visible
        holder.colorBar.setBackgroundColor(habit.color | 0xFF000000);

        String today = getTodayDate();

        if (!habit.isMeasurable) {

            holder.checkbox.setVisibility(View.VISIBLE);
            holder.editText.setVisibility(View.GONE);

            boolean isDone = entry != null && entry.value == 1;

            holder.checkbox.setOnCheckedChangeListener(null);
            holder.checkbox.setChecked(isDone);

            holder.checkbox.setOnCheckedChangeListener((buttonView, isChecked) -> {

                HabitEntry currentEntry = entryDao.getEntryForDate(habit.id, today);

                if (currentEntry == null) {
                    currentEntry = new HabitEntry();
                    currentEntry.habitId = habit.id;
                    currentEntry.date = today;
                    currentEntry.value = isChecked ? 1 : 0;
                    entryDao.insert(currentEntry);
                } else {
                    currentEntry.value = isChecked ? 1 : 0;
                    entryDao.update(currentEntry);
                }
            });

        } else {

            holder.checkbox.setVisibility(View.GONE);
            holder.editText.setVisibility(View.VISIBLE);

            holder.editText.setOnFocusChangeListener(null);

            if (entry != null) {
                holder.editText.setText(String.valueOf(entry.value));
            } else {
                holder.editText.setText("");
            }

            holder.editText.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    String text = holder.editText.getText().toString();

                    if (!text.isEmpty()) {
                        // Pasting non-numeric text or numbers > Integer.MAX_VALUE both
                        // throw NumberFormatException — guard so the app doesn't crash.
                        int value;
                        try {
                            value = Integer.parseInt(text);
                        } catch (NumberFormatException e) {
                            return;
                        }

                        HabitEntry currentEntry = entryDao.getEntryForDate(habit.id, today);

                        if (currentEntry == null) {
                            currentEntry = new HabitEntry();
                            currentEntry.habitId = habit.id;
                            currentEntry.date = today;
                            currentEntry.value = value;
                            entryDao.insert(currentEntry);
                        } else {
                            currentEntry.value = value;
                            entryDao.update(currentEntry);
                        }
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateItems(List<HabitWithEntry> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    public void moveItem(int from, int to) {
        HabitWithEntry item = items.remove(from);
        items.add(to, item);
        notifyItemMoved(from, to);
    }

    public void persistOrder() {
        for (int i = 0; i < items.size(); i++) {
            Habit habit = items.get(i).habit;
            habit.sequence = i;
            habitDao.update(habit);
        }
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        TextView name;
        CheckBox checkbox;
        EditText editText;
        View colorBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            name = itemView.findViewById(R.id.text_habit_name);
            checkbox = itemView.findViewById(R.id.checkbox_done);
            editText = itemView.findViewById(R.id.edit_value);
            colorBar = itemView.findViewById(R.id.color_bar);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onHabitClick(items.get(position));
                }
            });
        }
    }

    private String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }
}
