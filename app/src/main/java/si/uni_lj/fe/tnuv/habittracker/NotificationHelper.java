package si.uni_lj.fe.tnuv.habittracker;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/**
 * Small helper for pomodoro notifications. Keeps notification logic out of the engine.
 */
public class NotificationHelper {

    public static final String CHANNEL_ID = "pomodoro_channel";

    // Each notification gets a fresh id so multiple completed phases stack instead of replacing.
    private static int notificationCounter = 1;

    /** Idempotent — safe to call repeatedly. Required on Android 8+ before posting any notification. */
    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Pomodoro",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications when a work or rest interval ends.");
            nm.createNotificationChannel(channel);
        }
    }

    /**
     * Posts a notification announcing that {@code endedPhase} just finished and {@code nextPhase}
     * has started. Silently no-ops if the user has revoked POST_NOTIFICATIONS on Android 13+.
     */
    public static void notifyPhaseEnded(Context ctx, String endedPhase, String nextPhase) {
        ensureChannel(ctx);

        // On Android 13+, posting requires runtime POST_NOTIFICATIONS permission.
        // If it's not granted, just skip — the engine still cycles on its own.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        String title = PomodoroEngine.PHASE_WORK.equals(endedPhase)
                ? "Work session done!" : "Break over!";
        String text = PomodoroEngine.PHASE_WORK.equals(nextPhase)
                ? "Time to focus." : "Time for a break.";

        // Tap-to-open: launches MainActivity and signals it should land on the Pomodoro tab.
        Intent openApp = new Intent(ctx, MainActivity.class);
        openApp.putExtra(MainActivity.EXTRA_OPEN_POMODORO, true);
        openApp.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                ctx, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification n = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.hourglass_top_24px)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build();

        try {
            NotificationManagerCompat.from(ctx).notify(notificationCounter++, n);
        } catch (SecurityException ignored) {
            // Permission was revoked between our check and notify(). Just drop it.
        }
    }
}
