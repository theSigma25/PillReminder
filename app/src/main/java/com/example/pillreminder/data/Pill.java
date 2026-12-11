package com.example.pillreminder.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pills")
public class Pill {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String name;
    public String time;
    public int dayOfWeek;
    public String imageUri;

    public Pill() {}

    public Pill(String name, String time, int dayOfWeek, String imageUri) {
        this.name = name;
        this.time = time;
        this.dayOfWeek = dayOfWeek;
        this.imageUri = imageUri;
    }
}
