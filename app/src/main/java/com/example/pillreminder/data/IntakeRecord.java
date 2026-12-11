package com.example.pillreminder.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "intake_history")
public class IntakeRecord {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int pillId;
    public long timestamp;
    public String status;

    public IntakeRecord() {}

    public IntakeRecord(int pillId, long timestamp, String status) {
        this.pillId = pillId;
        this.timestamp = timestamp;
        this.status = status;
    }
}
