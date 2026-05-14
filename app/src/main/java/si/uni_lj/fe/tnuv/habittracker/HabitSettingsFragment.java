package si.uni_lj.fe.tnuv.habittracker;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

import si.uni_lj.fe.tnuv.habittracker.data.local.dao.HabitDao;
import si.uni_lj.fe.tnuv.habittracker.data.local.db.DatabaseClient;
import si.uni_lj.fe.tnuv.habittracker.data.local.entity.Habit;

public class HabitSettingsFragment extends Fragment {

    private static final String ARG_HABIT_ID = "habit_id";

    // 32 preset colors (4 rows x 8 cols). Each is ARGB with full alpha.
    private static final int[] PALETTE = {
            0xFFEF5350, 0xFFEC407A, 0xFFAB47BC, 0xFF7E57C2,
            0xFF5C6BC0, 0xFF42A5F5, 0xFF29B6F6, 0xFF26C6DA,
            0xFF26A69A, 0xFF66BB6A, 0xFF9CCC65, 0xFFD4E157,
            0xFFFFEE58, 0xFFFFCA28, 0xFFFFA726, 0xFFFF7043,
            0xFF8D6E63, 0xFFBDBDBD, 0xFF78909C, 0xFF455A64,
            0xFFE57373, 0xFFF06292, 0xFFBA68C8, 0xFF9575CD,
            0xFF7986CB, 0xFF64B5F6, 0xFF4FC3F7, 0xFF4DD0E1,
            0xFF4DB6AC, 0xFF81C784, 0xFFAED581, 0xFFDCE775
    };

    private long habitId;
    private int selectedColor;
    private final List<View> swatches = new ArrayList<>();

    private HabitDao habitDao;

    public HabitSettingsFragment() {}

    public static HabitSettingsFragment newInstance(long habitId) {
        HabitSettingsFragment f = new HabitSettingsFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_HABIT_ID, habitId);
        f.setArguments(args);
        return f;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            habitId = getArguments().getLong(ARG_HABIT_ID);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_habit_settings, container, false);

        EditText inputName = view.findViewById(R.id.input_name);
        GridLayout colorGrid = view.findViewById(R.id.color_grid);
        SeekBar seekBar = view.findViewById(R.id.frequency_seekbar);
        TextView freqLabel = view.findViewById(R.id.frequency_label);
        Button saveBtn = view.findViewById(R.id.btn_save);

        habitDao = DatabaseClient.getInstance(requireContext()).habitDao();
        Habit habit = habitDao.getHabitById((int) habitId);

        if (habit == null) {
            // Habit was deleted underneath us — just bail out.
            getParentFragmentManager().popBackStack();
            return view;
        }

        // ===== Name =====
        inputName.setText(habit.name);

        // ===== Color =====
        selectedColor = habit.color | 0xFF000000;
        buildColorGrid(colorGrid);

        // ===== Frequency =====
        int freq = clampFrequency(habit.frequency);
        seekBar.setProgress(freq);
        freqLabel.setText(freq + " times per 7 days");

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int value = Math.max(1, progress); // SeekBar min handled but be safe
                freqLabel.setText(value + " times per 7 days");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        // ===== Save =====
        saveBtn.setOnClickListener(v -> {
            String newName = inputName.getText().toString().trim();
            if (newName.isEmpty()) {
                inputName.setError("Name cannot be empty");
                return;
            }
            habit.name = newName;
            habit.color = selectedColor;
            habit.frequency = Math.max(1, seekBar.getProgress());
            habitDao.update(habit);

            getParentFragmentManager().popBackStack();
        });

        return view;
    }

    private int clampFrequency(int value) {
        if (value < 1) return 1;
        if (value > 7) return 7;
        return value;
    }

    private void buildColorGrid(GridLayout grid) {
        // Wait for the grid to be measured so we know how wide it actually is,
        // then size each swatch to fit. Without this, fixed 40dp swatches overflow narrow screens.
        grid.post(() -> populateColorGrid(grid));
    }

    private void populateColorGrid(GridLayout grid) {
        swatches.clear();
        grid.removeAllViews();

        int columns = grid.getColumnCount();
        int marginPx = dp(3);
        int sizePx = (grid.getWidth() / columns) - (2 * marginPx);
        if (sizePx <= 0) sizePx = dp(32); // fallback

        for (int i = 0; i < PALETTE.length; i++) {
            final int color = PALETTE[i];

            View swatch = new View(requireContext());
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = sizePx;
            params.height = sizePx;
            params.setMargins(marginPx, marginPx, marginPx, marginPx);
            swatch.setLayoutParams(params);
            swatch.setTag(color);

            swatch.setBackground(makeSwatchDrawable(color, color == selectedColor));

            swatch.setOnClickListener(v -> {
                selectedColor = color;
                refreshSwatchBorders();
            });

            swatches.add(swatch);
            grid.addView(swatch);
        }
    }

    private void refreshSwatchBorders() {
        for (View s : swatches) {
            int color = (int) s.getTag();
            s.setBackground(makeSwatchDrawable(color, color == selectedColor));
        }
    }

    private GradientDrawable makeSwatchDrawable(int color, boolean selected) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        if (selected) {
            d.setStroke(dp(3), 0xFF000000);
        }
        return d;
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
