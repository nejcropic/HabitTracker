package si.uni_lj.fe.tnuv.habittracker;

import android.Manifest;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.Locale;

public class PomodoroFragment extends Fragment implements PomodoroEngine.Listener {

    private TextView timerText;
    private TextView phaseText;
    private Button btnStart;
    private Button btnReset;
    private CircularProgressIndicator progressCircle;

    private PomodoroEngine engine;

    // Modern way to request a runtime permission. Registered in onCreate.
    private ActivityResultLauncher<String> notificationPermissionLauncher;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!granted && getView() != null) {
                        Snackbar.make(getView(),
                                "Notifications off; timer still runs.",
                                Snackbar.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_pomodoro, container, false);

        timerText     = view.findViewById(R.id.timer_text);
        phaseText     = view.findViewById(R.id.phase_text);
        btnStart      = view.findViewById(R.id.btn_start);
        btnReset      = view.findViewById(R.id.btn_reset);
        progressCircle = view.findViewById(R.id.progress_circle);

        engine = PomodoroEngine.get(requireContext());

        btnStart.setOnClickListener(v -> onStartButtonClicked());
        btnReset.setOnClickListener(v -> engine.reset());

        // Tapping the clock face (timer text or the circle) opens the settings popup.
        timerText.setOnClickListener(v -> showTimerSettingsDialog());
        progressCircle.setOnClickListener(v -> showTimerSettingsDialog());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Hide the add-habit FAB — it belongs only to the Habits screen.
        // We do this here (not just in loadFragment) because HabitsFragment.onResume
        // can fire during back-stack unwinding and re-show the FAB before we get here.
        requireActivity().findViewById(R.id.fab).setVisibility(View.GONE);
    }

    @Override
    public void onStart() {
        super.onStart();
        engine.addListener(this);
        // Snapshot current state into the UI right away.
        renderState();
        if (engine.getState() == PomodoroEngine.State.RUNNING) {
            onTick(engine.getRemainingMs());
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        engine.removeListener(this);
        // Engine keeps running independently of the fragment.
    }

    private void onStartButtonClicked() {
        PomodoroEngine.State s = engine.getState();
        if (s == PomodoroEngine.State.IDLE) {
            engine.start();
            requestNotificationPermissionIfNeeded();
        } else if (s == PomodoroEngine.State.RUNNING) {
            engine.pause();
        } else { // PAUSED
            engine.resume();
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    // ---- settings popup ------------------------------------------------------

    private void showTimerSettingsDialog() {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_pomodoro_settings, null);

        EditText inputWork = dialogView.findViewById(R.id.input_work_minutes);
        EditText inputRest = dialogView.findViewById(R.id.input_rest_minutes);

        SharedPreferences prefs = requireContext().getSharedPreferences(AppPrefs.FILE, 0);
        inputWork.setText(String.valueOf(
                prefs.getInt(AppPrefs.POMODORO_WORK_MINUTES, AppPrefs.DEFAULT_WORK_MINUTES)));
        inputRest.setText(String.valueOf(
                prefs.getInt(AppPrefs.POMODORO_REST_MINUTES, AppPrefs.DEFAULT_REST_MINUTES)));

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Timer Settings")
                .setView(dialogView)
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    SharedPreferences.Editor editor = prefs.edit();

                    Integer work = parseMinutes(inputWork.getText().toString());
                    if (work != null) editor.putInt(AppPrefs.POMODORO_WORK_MINUTES, work);

                    Integer rest = parseMinutes(inputRest.getText().toString());
                    if (rest != null) editor.putInt(AppPrefs.POMODORO_REST_MINUTES, rest);

                    editor.apply();

                    // If the timer hasn't started yet, refresh the preview immediately.
                    if (engine.getState() == PomodoroEngine.State.IDLE) {
                        renderState();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // Returns null for empty/invalid input (= keep existing). Clamps to 1..180.
    private Integer parseMinutes(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            int value = Integer.parseInt(text.trim());
            if (value < 1)   value = 1;
            if (value > 180) value = 180;
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---- PomodoroEngine.Listener ------------------------------------------

    @Override
    public void onTick(long remainingMs) {
        updateTimerText(remainingMs);
        progressCircle.setProgressCompat((int) remainingMs, true);
    }

    @Override
    public void onStateChange() {
        renderState();
    }

    // ---- rendering --------------------------------------------------------

    private void renderState() {
        PomodoroEngine.State s = engine.getState();

        if (s == PomodoroEngine.State.IDLE) {
            // Show the configured work duration as a "ready" preview.
            SharedPreferences prefs = requireContext()
                    .getSharedPreferences(AppPrefs.FILE, 0);
            int workMinutes = prefs.getInt(AppPrefs.POMODORO_WORK_MINUTES,
                    AppPrefs.DEFAULT_WORK_MINUTES);
            long previewMs = workMinutes * 60_000L;

            phaseText.setText("Ready");
            updateTimerText(previewMs);
            progressCircle.setMax((int) previewMs);
            progressCircle.setProgressCompat((int) previewMs, true);
            btnStart.setText(R.string.pomodoro_start);
            return;
        }

        // RUNNING or PAUSED
        long total     = engine.getTotalMs();
        long remaining = engine.getRemainingMs();

        phaseText.setText(PomodoroEngine.PHASE_WORK.equals(engine.getCurrentPhase())
                ? "Work" : "Rest");
        progressCircle.setMax((int) total);
        progressCircle.setProgressCompat((int) remaining, true);
        updateTimerText(remaining);

        if (s == PomodoroEngine.State.RUNNING) {
            btnStart.setText(R.string.pomodoro_pause);
        } else {
            btnStart.setText(R.string.pomodoro_resume);
        }
    }

    private void updateTimerText(long ms) {
        int totalSec = (int) (ms / 1000);
        int minutes  = totalSec / 60;
        int seconds  = totalSec % 60;
        timerText.setText(String.format(Locale.US, "%02d:%02d", minutes, seconds));
    }
}
