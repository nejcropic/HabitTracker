package si.uni_lj.fe.tnuv.habittracker;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

        timerText = view.findViewById(R.id.timer_text);
        phaseText = view.findViewById(R.id.phase_text);
        btnStart = view.findViewById(R.id.btn_start);
        btnReset = view.findViewById(R.id.btn_reset);
        progressCircle = view.findViewById(R.id.progress_circle);

        engine = PomodoroEngine.get(requireContext());

        btnStart.setOnClickListener(v -> onStartButtonClicked());
        btnReset.setOnClickListener(v -> engine.reset());

        return view;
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
        long total = engine.getTotalMs();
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
        int minutes = totalSec / 60;
        int seconds = totalSec % 60;
        timerText.setText(String.format(Locale.US, "%02d:%02d", minutes, seconds));
    }
}
