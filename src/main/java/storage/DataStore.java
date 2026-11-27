package storage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import model.VideoItem;

public class DataStore {
    private static final int MAX_RECENT = 8;

    private final File folder = new File(System.getProperty("user.home"), ".flicker");
    private final File settingsFile = new File(folder, "settings.properties");
    private final File resumeFile = new File(folder, "resume.txt");
    private final File recentFile = new File(folder, "recent.txt");
    private final File playlistFile = new File(folder, "playlist.dat");

    private HashMap<String, Long> resume = new HashMap<>();     
    private LinkedList<String> recent = new LinkedList<>();      
    private int volume = 80;

    public DataStore() {
        folder.mkdirs();
    }

    // ---------- loading ----------
    public void loadAll() {
        loadSettings();
        loadResume();
        loadRecent();
    }

    private void loadSettings() {
        if (!settingsFile.exists()) {
            return;
        }
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(settingsFile)) {
            p.load(in);
            // properties are always text, so wrapper class Integer converts it
            volume = Integer.parseInt(p.getProperty("volume", "80").trim());
        } catch (IOException | NumberFormatException e) {
            volume = 80;   
        }
    }

    private void loadResume() {
        resume.clear();
        if (!resumeFile.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(resumeFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                int bar = line.indexOf('|');
                if (bar <= 0) {
                    continue;
                }
                try {
                    Long ms = Long.valueOf(line.substring(0, bar));
                    resume.put(line.substring(bar + 1), ms);
                } catch (NumberFormatException e) {
                    // skip a damaged line
                }
            }
        } catch (IOException e) {
            // nothing to resume
        }
    }

    private void loadRecent() {
        recent.clear();
        if (!recentFile.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(recentFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    recent.add(line);
                }
            }
        } catch (IOException e) {
            // no recent list
        }
    }

    // ---------- saving ----------
    public void saveAll() {
        saveSettings();
        saveResume();
        saveRecent();
    }

    private void saveSettings() {
        Properties p = new Properties();
        p.setProperty("volume", String.valueOf(volume));
        try (FileOutputStream out = new FileOutputStream(settingsFile)) {
            p.store(out, "Flicker settings");
        } catch (IOException e) {
            System.err.println("Could not save settings: " + e.getMessage());
        }
    }

    private void saveResume() {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(resumeFile), StandardCharsets.UTF_8))) {
            for (Map.Entry<String, Long> entry : resume.entrySet()) {
                bw.write(entry.getValue() + "|" + entry.getKey());
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Could not save resume positions: " + e.getMessage());
        }
    }

    private void saveRecent() {
        try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(recentFile), StandardCharsets.UTF_8))) {
            for (String path : recent) {
                bw.write(path);
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Could not save recent list: " + e.getMessage());
        }
    }

    // ---------- volume ----------
    public int getVolume() { return volume; }
    public void setVolume(int volume) { this.volume = volume; }

    
    public long getResume(String path) {
        Long ms = resume.get(path);
        return (ms == null) ? 0 : ms;
    }

    public void setResume(String path, long ms) {
        resume.put(path, ms);
    }

    public void clearResume(String path) {
        resume.remove(path);
    }

    // ---------- recent videos (LinkedList) ----------
    public List<String> getRecent() {
        return new ArrayList<>(recent);
    }

    public void addRecent(String path) {
        recent.remove(path);
        recent.addFirst(path);
        while (recent.size() > MAX_RECENT) {
            recent.removeLast();
        }
    }

    public void removeRecent(String path) {
        recent.remove(path);
    }

    // ---------- playlist (serialization) ----------
    public File getDefaultPlaylistFile() {
        return playlistFile;
    }

    public void savePlaylist(List<VideoItem> items, File target) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(target))) {
            out.writeObject(new ArrayList<>(items));
        }
    }

    @SuppressWarnings("unchecked")
    public List<VideoItem> loadPlaylist(File source) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(source))) {
            return (List<VideoItem>) in.readObject();
        }
    }
}