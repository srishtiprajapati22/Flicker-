package model;

import java.io.File;
import java.io.Serializable;

// One video in the playlist. Serializable so the playlist can be saved to a file.
public class VideoItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private String path;
    private String title;
    private long durationMs;

    public VideoItem(String path) {
        this.path = path;
        File f = new File(path);
        String name = f.getName();
        int dot = name.lastIndexOf('.');
        this.title = (dot > 0) ? name.substring(0, dot) : name;
        this.durationMs = 0;
    }

    public String getPath() { return path; }
    public String getTitle() { return title; }
    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public boolean fileExists() {
        return new File(path).exists();
    }

    @Override
    public String toString() {
        return title;
    }
}