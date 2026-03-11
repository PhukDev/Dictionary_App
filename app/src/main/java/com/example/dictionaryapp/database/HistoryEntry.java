package com.example.dictionaryapp.database;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "history_table")
public class HistoryEntry {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String word;
    private String meaning;
    private long timestamp;


    public HistoryEntry(String word, String meaning, long timestamp) {
        this.word = word;
        this.meaning = meaning;
        this.timestamp = timestamp;
    }


    @Ignore
    public HistoryEntry(String word, long timestamp) {
        this.word = word;
        this.meaning = ""; // Mặc định rỗng
        this.timestamp = timestamp;
    }

    // Getters and Setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getWord() {
        return word;
    }

    public void setWord(String word) {
        this.word = word;
    }

    public String getMeaning() {
        return meaning;
    }

    public void setMeaning(String meaning) {
        this.meaning = meaning;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}