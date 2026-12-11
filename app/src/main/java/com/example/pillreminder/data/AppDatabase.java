package com.example.pillreminder.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {Pill.class, IntakeRecord.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {
    private static AppDatabase instance;
    public abstract PillDao pillDao();
    public static synchronized AppDatabase getInstance(Context ctx) {
        if (instance == null) {
            instance = Room.databaseBuilder(ctx.getApplicationContext(),
                    AppDatabase.class, "pill_reminder_db")
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return instance;
    }
}
