package si.uni_lj.fe.tnuv.habittracker.data.local.db;

import android.content.Context;

import androidx.room.Room;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseClient {

    private static AppDatabase instance;

    /**
     * Single background thread used for ALL database work in the app.
     *
     * Using ONE thread (instead of a pool) serializes every read and write, which
     * matches SQLite's single-writer model and removes any chance of two operations
     * racing — e.g. two quick taps both trying to create today's entry. Callers run
     * their query on this executor and post the result back to the UI thread.
     */
    public static final ExecutorService databaseExecutor =
            Executors.newSingleThreadExecutor();

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "habit_db"
                    )
                    .build();
        }
        return instance;
    }
}
