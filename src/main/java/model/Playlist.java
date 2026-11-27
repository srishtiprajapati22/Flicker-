package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Playlist {
    public static final int REPEAT_OFF = 0;
    public static final int REPEAT_ALL = 1;
    public static final int REPEAT_ONE = 2;

    private ArrayList<VideoItem> items = new ArrayList<>();
    private int currentIndex = -1;
    private boolean shuffle = false;
    private int repeatMode = REPEAT_OFF;
    private Random random = new Random();

    public void add(VideoItem item) {
        items.add(item);
        if (currentIndex == -1) {
            currentIndex = 0;
        }
    }

    public void remove(int index) {
        if (index < 0 || index >= items.size()) {
            return;
        }
        items.remove(index);
        if (items.isEmpty()) {
            currentIndex = -1;
        } else if (index < currentIndex) {
            currentIndex--;
        } else if (currentIndex >= items.size()) {
            currentIndex = items.size() - 1;
        }
    }

    public void clear() {
        items.clear();
        currentIndex = -1;
    }

    public VideoItem getCurrent() {
        if (currentIndex < 0 || currentIndex >= items.size()) {
            return null;
        }
        return items.get(currentIndex);
    }

    public boolean setCurrent(int index) {
        if (index < 0 || index >= items.size()) {
            return false;
        }
        currentIndex = index;
        return true;
    }

    // Moves to the next video. Returns null if there is nothing to play next.
    public VideoItem next() {
        if (items.isEmpty()) {
            return null;
        }
        if (repeatMode == REPEAT_ONE) {
            return getCurrent();
        }
        if (shuffle && items.size() > 1) {
            int newIndex;
            do {
                newIndex = random.nextInt(items.size());
            } while (newIndex == currentIndex);
            currentIndex = newIndex;
            return getCurrent();
        }
        if (currentIndex + 1 < items.size()) {
            currentIndex++;
        } else if (repeatMode == REPEAT_ALL) {
            currentIndex = 0;
        } else {
            return null; // reached the end
        }
        return getCurrent();
    }

    public VideoItem previous() {
        if (items.isEmpty()) {
            return null;
        }
        if (currentIndex > 0) {
            currentIndex--;
        } else if (repeatMode == REPEAT_ALL) {
            currentIndex = items.size() - 1;
        }
        return getCurrent();
    }

    public void shuffleOrder() {
        VideoItem playing = getCurrent();
        Collections.shuffle(items);
        if (playing != null) {
            currentIndex = items.indexOf(playing);
        }
    }

    public List<VideoItem> getItems() { return items; }
    public int getCurrentIndex() { return currentIndex; }
    public int size() { return items.size(); }
    public boolean isEmpty() { return items.isEmpty(); }

    public boolean isShuffle() { return shuffle; }
    public void setShuffle(boolean shuffle) { this.shuffle = shuffle; }

    public int getRepeatMode() { return repeatMode; }
    public void setRepeatMode(int repeatMode) { this.repeatMode = repeatMode; }
}