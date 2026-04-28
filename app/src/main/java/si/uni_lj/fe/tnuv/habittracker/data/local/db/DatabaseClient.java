package si.uni_lj.fe.tnuv.habittracker.data.local.db;

import android.content.Context;

import androidx.room.Room;

public class DatabaseClient {

    private static AppDatabase instance;

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "habit_db"
                    )
                    .fallbackToDestructiveMigration()
                    .allowMainThreadQueries() // TEMP (remove later)
                    .build();
        }
        return instance;
    }
}