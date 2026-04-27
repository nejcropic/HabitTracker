package si.uni_lj.fe.tnuv.habittracker;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

public class PomodoroFragment extends Fragment {

    private TextView timerText;
    private Button btnStart, btnReset;

    private CountDownTimer timer;
    private long timeLeft = 25 * 60 * 1000;
    private CircularProgressIndicator progressCircle;
    private long totalTime = 25 * 60 * 1000;

    private boolean isRunning = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        System.out.println("PomodoroFragment CREATED");
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_pomodoro, container, false);

        timerText = view.findViewById(R.id.timer_text);
        btnStart = view.findViewById(R.id.btn_start);
        btnReset = view.findViewById(R.id.btn_reset);

        updateTimerText();

        btnStart.setOnClickListener(v -> {
            if (!isRunning) startTimer();
            else pauseTimer();
        });

        btnReset.setOnClickListener(v -> resetTimer());

        progressCircle = view.findViewById(R.id.progress_circle);
        progressCircle.setMax((int) totalTime);
        progressCircle.setProgressCompat((int) timeLeft, true);

        return view;
    }

    private void startTimer() {
        timer = new CountDownTimer(timeLeft, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeft = millisUntilFinished;
                progressCircle.setProgressCompat((int) timeLeft, true);
                updateTimerText();
            }

            @Override
            public void onFinish() {
                isRunning = false;
            }
        }.start();

        isRunning = true;
        btnStart.setText(R.string.pomodoro_pause);
    }

    private void pauseTimer() {
        if (timer != null) timer.cancel();
        isRunning = false;
        btnStart.setText(R.string.pomodoro_start);
    }

    private void resetTimer() {
        if (timer != null) timer.cancel();

        timeLeft = totalTime;
        isRunning = false;
        progressCircle.setProgressCompat((int) timeLeft, true);
        updateTimerText();
        btnStart.setText(R.string.pomodoro_reset);
    }

    private void updateTimerText() {
        int minutes = (int) (timeLeft / 1000) / 60;
        int seconds = (int) (timeLeft / 1000) % 60;

        timerText.setText(String.format("%02d:%02d", minutes, seconds));
    }
}