package com.example.pillreminder.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface PillDao {
    @Insert
    long add(Pill p);

    @Update
    void upd(Pill p);

    @Delete
    void rem(Pill p);

    @Query("SELECT * FROM pills WHERE dayOfWeek = :d")
    List<Pill> getByDay(int d);

    @Query("SELECT * FROM pills")
    List<Pill> all();

    @Insert
    void addRec(IntakeRecord r);

    @Update
    void updRec(IntakeRecord r);

    @Query("SELECT * FROM intake_history WHERE pillId = :pId AND timestamp >= :s AND timestamp <= :e LIMIT 1")
    IntakeRecord today(int pId, long s, long e);

    @Query("SELECT * FROM intake_history ORDER BY timestamp DESC")
    List<IntakeRecord> history();

    @Query("SELECT * FROM intake_history WHERE timestamp >= :since ORDER BY timestamp DESC")
    List<IntakeRecord> recent(long since);

    @Query("SELECT COUNT(*) FROM intake_history WHERE pillId = :pId AND status = 'TAKEN' AND timestamp >= :s")
    int isTaken(int pId, long s);

    @Query("SELECT * FROM pills WHERE time = :t AND dayOfWeek = :d")
    List<Pill> find(String t, int d);
}
