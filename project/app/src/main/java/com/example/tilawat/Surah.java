package com.example.tilawat;

public class Surah {
    public int id;
    public String title;
    public String reader;
    public String rawName;
    public boolean favorite;

    public Surah(int id, String title, String reader, String rawName) {
        this.id = id;
        this.title = title;
        this.reader = reader;
        this.rawName = rawName;
    }
}
