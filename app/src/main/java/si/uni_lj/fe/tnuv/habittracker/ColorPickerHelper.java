package si.uni_lj.fe.tnuv.habittracker;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.widget.GridLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns an (empty) GridLayout into a 32-swatch color picker. Used by both the "Add habit"
 * dialog and the "Edit habit" settings screen so the same palette is shared in one place.
 *
 * Usage:
 * <pre>
 *   ColorPickerHelper picker = new ColorPickerHelper(gridLayout, initialColor);
 *   // later, on save:
 *   int chosen = picker.getSelectedColor();
 * </pre>
 *
 * The grid must declare its {@code columnCount} in XML (e.g. 8). Swatch size is computed at
 * runtime from the grid's measured width, so the picker scales to whatever container it's in.
 */
public class ColorPickerHelper {

    /** 32 Material-ish colors, 4 rows of 8 in the order they're displayed. */
    public static final int[] PALETTE = {
            0xFFEF5350, 0xFFEC407A, 0xFFAB47BC, 0xFF7E57C2,
            0xFF5C6BC0, 0xFF42A5F5, 0xFF29B6F6, 0xFF26C6DA,
            0xFF26A69A, 0xFF66BB6A, 0xFF9CCC65, 0xFFD4E157,
            0xFFFFEE58, 0xFFFFCA28, 0xFFFFA726, 0xFFFF7043,
            0xFF8D6E63, 0xFFBDBDBD, 0xFF78909C, 0xFF455A64,
            0xFFE57373, 0xFFF06292, 0xFFBA68C8, 0xFF9575CD,
            0xFF7986CB, 0xFF64B5F6, 0xFF4FC3F7, 0xFF4DD0E1,
            0xFF4DB6AC, 0xFF81C784, 0xFFAED581, 0xFFDCE775
    };

    private final GridLayout grid;
    private final Context ctx;
    private final List<View> swatches = new ArrayList<>();
    private int selectedColor;

    public ColorPickerHelper(GridLayout grid, int initialColor) {
        this.grid = grid;
        this.ctx = grid.getContext();
        // Force opaque alpha — legacy habits stored colors like 0x00FF00 (alpha 0 → invisible).
        this.selectedColor = initialColor | 0xFF000000;
        // grid.getWidth() is 0 until the first layout pass, so populate after that.
        grid.post(this::populate);
    }

    public int getSelectedColor() {
        return selectedColor;
    }

    private void populate() {
        swatches.clear();
        grid.removeAllViews();

        int columns = grid.getColumnCount();
        int marginPx = dp(3);
        int sizePx = (grid.getWidth() / columns) - (2 * marginPx);
        if (sizePx <= 0) sizePx = dp(32); // fallback if the grid hasn't measured yet

        for (int i = 0; i < PALETTE.length; i++) {
            final int color = PALETTE[i];

            View swatch = new View(ctx);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = sizePx;
            params.height = sizePx;
            params.setMargins(marginPx, marginPx, marginPx, marginPx);
            swatch.setLayoutParams(params);
            swatch.setTag(color);

            swatch.setBackground(makeSwatch(color, color == selectedColor));

            swatch.setOnClickListener(v -> {
                selectedColor = color;
                refreshBorders();
            });

            swatches.add(swatch);
            grid.addView(swatch);
        }
    }

    private void refreshBorders() {
        for (View s : swatches) {
            int color = (int) s.getTag();
            s.setBackground(makeSwatch(color, color == selectedColor));
        }
    }

    private GradientDrawable makeSwatch(int color, boolean selected) {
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
                ctx.getResources().getDisplayMetrics()
        );
    }
}
