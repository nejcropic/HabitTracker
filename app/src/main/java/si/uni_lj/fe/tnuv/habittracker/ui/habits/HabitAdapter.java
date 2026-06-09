package si.uni_lj.fe.tnuv.habittracker.ui.habits;
import si.uni_lj.fe.tnuv.habittracker.ui.habits.HabitWithEntry;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import si.uni_lj.fe.tnuv.habittracker.R;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitEntryDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.HabitEntry;

public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.ViewHolder> {
    private List<HabitWithEntry> items;
    private HabitEntryDao entryDao;
    private HabitDao habitDao;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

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
            holder.valueText.setVisibility(View.GONE);

            boolean isDone = entry != null && entry.value == 1;

            holder.checkbox.setOnCheckedChangeListener(null);
            holder.checkbox.setChecked(isDone);

            holder.checkbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                final int valueToSave = isChecked ? 1 : 0;

                // Update the in-memory entry right away so a rebind shows the correct
                // state; persist to the database on the background thread.
                HabitWithEntry boundItem = items.get(pos);
                if (boundItem.entry == null) {
                    boundItem.entry = new HabitEntry();
                    boundItem.entry.habitId = habit.id;
                    boundItem.entry.date = today;
                }
                boundItem.entry.value = valueToSave;

                DatabaseClient.databaseExecutor.execute(() -> {
                    HabitEntry stored = entryDao.getEntryForDate(habit.id, today);
                    if (stored == null) {
                        HabitEntry fresh = new HabitEntry();
                        fresh.habitId = habit.id;
                        fresh.date = today;
                        fresh.value = valueToSave;
                        entryDao.insert(fresh);
                    } else {
                        stored.value = valueToSave;
                        entryDao.update(stored);
                    }
                });
            });

        } else {

            holder.checkbox.setVisibility(View.GONE);
            holder.valueText.setVisibility(View.VISIBLE);

            // Display "1299 ml" (or "— ml" when nothing logged today)
            String unit = habit.unit != null ? habit.unit : "";
            if (entry != null) {
                holder.valueText.setText(unit.isEmpty()
                        ? String.valueOf(entry.value)
                        : entry.value + " " + unit);
            } else {
                holder.valueText.setText(unit.isEmpty() ? "—" : "— " + unit);
            }

            // Tap on the value chip → open the entry dialog.
            // Clicking elsewhere on the row still triggers the itemView listener (stats).
            holder.valueText.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                showMeasurableEntryDialog(habit, items.get(pos).entry, today, pos, v);
            });
        }
    }

    // -------------------------------------------------------------------------
    // Measurable entry dialog
    // -------------------------------------------------------------------------

    private void showMeasurableEntryDialog(Habit habit, HabitEntry existingEntry,
                                           String today, int adapterPosition, View anchor) {
        Context ctx = anchor.getContext();
        View dialogView = LayoutInflater.from(ctx)
                .inflate(R.layout.dialog_measurable_entry, null);

        EditText editCurrent  = dialogView.findViewById(R.id.edit_current_value);
        EditText editDelta    = dialogView.findViewById(R.id.edit_delta);
        TextView textTotal    = dialogView.findViewById(R.id.text_total);
        TextView textUnit     = dialogView.findViewById(R.id.text_unit);
        TextView textUnitDelta = dialogView.findViewById(R.id.text_unit_delta);

        String unit = habit.unit != null ? habit.unit : "";
        textUnit.setText(unit);
        textUnitDelta.setText(unit);

        // Pre-fill the current stored value (empty = 0 implied by hint)
        if (existingEntry != null) {
            editCurrent.setText(String.valueOf(existingEntry.value));
            editCurrent.selectAll();
        }

        // Live "= total unit" label — appears only when delta is non-zero
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                int base  = parseOrZero(editCurrent.getText().toString());
                int delta = parseOrZero(editDelta.getText().toString());
                String deltaStr = editDelta.getText().toString().trim();
                if (!deltaStr.isEmpty() && !deltaStr.equals("-") && delta != 0) {
                    int total = base + delta;
                    String label = "= " + total + (unit.isEmpty() ? "" : "  " + unit);
                    textTotal.setText(label);
                    textTotal.setVisibility(View.VISIBLE);
                } else {
                    textTotal.setVisibility(View.GONE);
                }
            }
        };
        editCurrent.addTextChangedListener(watcher);
        editDelta.addTextChangedListener(watcher);

        new MaterialAlertDialogBuilder(ctx)
                .setTitle(habit.name)
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    int base  = parseOrZero(editCurrent.getText().toString());
                    int delta = parseOrZero(editDelta.getText().toString());
                    int total = base + delta;

                    DatabaseClient.databaseExecutor.execute(() -> {
                        HabitEntry entry = entryDao.getEntryForDate(habit.id, today);
                        if (entry == null) {
                            entry = new HabitEntry();
                            entry.habitId = habit.id;
                            entry.date = today;
                            entry.value = total;
                            entryDao.insert(entry);
                        } else {
                            entry.value = total;
                            entryDao.update(entry);
                        }
                        final HabitEntry saved = entry;
                        // Reflect the new value on the UI thread without a full reload.
                        mainHandler.post(() -> {
                            if (adapterPosition < 0 || adapterPosition >= items.size()) return;
                            items.get(adapterPosition).entry = saved;
                            notifyItemChanged(adapterPosition);
                        });
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // Returns 0 for empty / unparseable / out-of-range strings
    private static int parseOrZero(String s) {
        if (s == null || s.isEmpty() || s.equals("-")) return 0;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // -------------------------------------------------------------------------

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
        // Snapshot the new order on the main thread, then write it on the background thread.
        final List<Habit> ordered = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            Habit habit = items.get(i).habit;
            habit.sequence = i;
            ordered.add(habit);
        }
        DatabaseClient.databaseExecutor.execute(() -> {
            for (Habit h : ordered) {
                habitDao.update(h);
            }
        });
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        TextView name;
        CheckBox checkbox;
        TextView valueText;   // measurable habits — tapping opens entry dialog
        View colorBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            name      = itemView.findViewById(R.id.text_habit_name);
            checkbox  = itemView.findViewById(R.id.checkbox_done);
            valueText = itemView.findViewById(R.id.text_value);
            colorBar  = itemView.findViewById(R.id.color_bar);

            // Whole-row tap → stats screen (works for both habit types;
            // for measurable habits the valueText has its own listener
            // that consumes the tap before it reaches itemView).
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
