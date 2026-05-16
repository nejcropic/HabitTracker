package si.uni_lj.fe.tnuv.habittracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.CountDownTimer;

import java.util.ArrayList;
import java.util.List;

/**
 * App-wide singleton that owns the pomodoro timer. Lives for the lifetime of the app process.
 * Fragments observe it via {@link Listener}.
 * <p>
 * When the OS kills the process (swipe-away from recents, low memory), this singleton goes with
 * it and state resets to IDLE on next launch. That trade-off is intentional: it lets us avoid
 * AlarmManager / foreground services entirely.
 */
public class PomodoroEngine {

    public enum State { IDLE, RUNNING, PAUSED }

    public static final String PHASE_WORK = "work";
    public static final String PHASE_REST = "rest";

    public interface Listener {
        /** Called every ~1s while the timer is RUNNING. */
        void onTick(long remainingMs);
        /** Called when state, phase, or total duration changes. */
        void onStateChange();
    }

    // --- singleton ----------------------------------------------------------

    private static PomodoroEngine instance;

    public static synchronized PomodoroEngine get(Context ctx) {
        if (instance == null) {
            instance = new PomodoroEngine(ctx.getApplicationContext());
        }
        return instance;
    }

    // --- state --------------------------------------------------------------

    private final Context appContext;
    private final List<Listener> listeners = new ArrayList<>();

    private CountDownTimer timer;
    private State state = State.IDLE;
    private String phase = PHASE_WORK;
    private long timeLeftMs = 0;
    private long totalMsForPhase = 0;

    private PomodoroEngine(Context appContext) {
        this.appContext = appContext;
    }

    // --- public API ---------------------------------------------------------

    public void addListener(Listener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    public State getState() {
        return state;
    }

    public String getCurrentPhase() {
        return phase;
    }

    public long getRemainingMs() {
        return Math.max(0, timeLeftMs);
    }

    public long getTotalMs() {
        return totalMsForPhase;
    }

    /** IDLE -> RUNNING (work phase, full duration from prefs). */
    public void start() {
        startPhase(PHASE_WORK);
    }

    /** RUNNING -> PAUSED. Saves remaining time so resume() can continue from there. */
    public void pause() {
        if (state != State.RUNNING) return;
        if (timer != null) timer.cancel();
        state = State.PAUSED;
        notifyStateChange();
    }

    /** PAUSED -> RUNNING. Re-schedules the timer with the saved remaining time. */
    public void resume() {
        if (state != State.PAUSED) return;
        startCountdown(timeLeftMs);
        state = State.RUNNING;
        notifyStateChange();
    }

    /** Any state -> IDLE. Cancels alarm and clears everything. */
    public void reset() {
        if (timer != null) timer.cancel();
        state = State.IDLE;
        phase = PHASE_WORK;
        timeLeftMs = 0;
        totalMsForPhase = 0;
        notifyStateChange();
    }

    // --- internal -----------------------------------------------------------

    private void startPhase(String newPhase) {
        if (timer != null) timer.cancel();

        phase = newPhase;
        int minutes = readMinutesForPhase(newPhase);
        totalMsForPhase = minutes * 60_000L;
        timeLeftMs = totalMsForPhase;

        startCountdown(totalMsForPhase);
        state = State.RUNNING;
        notifyStateChange();
    }

    private void startCountdown(long durationMs) {
        timer = new CountDownTimer(durationMs, 1000) {
            @Override
            public void onTick(long ms) {
                timeLeftMs = ms;
                for (Listener l : new ArrayList<>(listeners)) {
                    l.onTick(ms);
                }
            }

            @Override
            public void onFinish() {
                timeLeftMs = 0;
                String ended = phase;
                String next = ended.equals(PHASE_WORK) ? PHASE_REST : PHASE_WORK;
                NotificationHelper.notifyPhaseEnded(appContext, ended, next);
                // Auto-cycle: start the next phase immediately.
                startPhase(next);
            }
        }.start();
    }

    private int readMinutesForPhase(String p) {
        SharedPreferences prefs = appContext.getSharedPreferences(AppPrefs.FILE, 0);
        if (PHASE_REST.equals(p)) {
            return prefs.getInt(AppPrefs.POMODORO_REST_MINUTES, AppPrefs.DEFAULT_REST_MINUTES);
        }
        return prefs.getInt(AppPrefs.POMODORO_WORK_MINUTES, AppPrefs.DEFAULT_WORK_MINUTES);
    }

    private void notifyStateChange() {
        // Copy to avoid ConcurrentModification if a listener removes itself during the callback.
        for (Listener l : new ArrayList<>(listeners)) {
            l.onStateChange();
        }
    }
}
