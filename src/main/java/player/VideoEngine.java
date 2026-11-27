package player;

import java.io.File;
import javax.swing.SwingUtilities;
import uk.co.caprica.vlcj.player.base.MediaPlayer;
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter;
import uk.co.caprica.vlcj.player.component.EmbeddedMediaPlayerComponent;
import util.UnsupportedFormatException;

// Wraps the vlcj player so the rest of the program does not touch vlcj directly
public class VideoEngine {
    private static final String[] SUPPORTED = {"mp4", "mkv", "avi", "mov", "flv", "wmv", "m4v", "webm"};

    private EmbeddedMediaPlayerComponent videoComponent;
    private PlayerListener listener;

    public VideoEngine(PlayerListener listener) {
        this.listener = listener;
        videoComponent = new EmbeddedMediaPlayerComponent();

        videoComponent.mediaPlayer().events().addMediaPlayerEventListener(new MediaPlayerEventAdapter() {
            // vlcj calls these from its own thread, so every call below
            // is moved onto the Swing thread with invokeLater
            @Override
            public void timeChanged(MediaPlayer mp, long newTime) {
                final long total = mp.status().length();
                SwingUtilities.invokeLater(() -> VideoEngine.this.listener.onProgress(newTime, total));
            }

            @Override
            public void playing(MediaPlayer mp) {
                SwingUtilities.invokeLater(() -> VideoEngine.this.listener.onPlayStateChanged(true));
            }

            @Override
            public void paused(MediaPlayer mp) {
                SwingUtilities.invokeLater(() -> VideoEngine.this.listener.onPlayStateChanged(false));
            }

            @Override
            public void stopped(MediaPlayer mp) {
                SwingUtilities.invokeLater(() -> VideoEngine.this.listener.onPlayStateChanged(false));
            }

            @Override
            public void finished(MediaPlayer mp) {
                SwingUtilities.invokeLater(() -> VideoEngine.this.listener.onFinished());
            }

            @Override
            public void error(MediaPlayer mp) {
                SwingUtilities.invokeLater(() -> VideoEngine.this.listener.onError("This video could not be played."));
            }
        });
    }

    // The panel that shows the video; add this to the window
    public EmbeddedMediaPlayerComponent getVideoComponent() {
        return videoComponent;
    }

    public static boolean isSupported(File file) {
        String name = file.getName().toLowerCase();
        for (String ext : SUPPORTED) {
            if (name.endsWith("." + ext)) {
                return true;
            }
        }
        return false;
    }

    public void load(File file) throws UnsupportedFormatException {
        load(file, 0);
    }

    public void load(File file, long startMs) throws UnsupportedFormatException {
        if (!file.exists()) {
            throw new UnsupportedFormatException("The file was not found:\n" + file.getPath());
        }
        if (!isSupported(file)) {
            throw new UnsupportedFormatException("Flicker cannot play this type of file:\n" + file.getName());
        }
        if (startMs > 0) {
            videoComponent.mediaPlayer().media().play(file.getAbsolutePath(), ":start-time=" + (startMs / 1000.0));
        } else {
            videoComponent.mediaPlayer().media().play(file.getAbsolutePath());
        }
    }

    public void play() {
        videoComponent.mediaPlayer().controls().play();
    }

    public void pause() {
        videoComponent.mediaPlayer().controls().setPause(true);
    }

    public void togglePause() {
        videoComponent.mediaPlayer().controls().pause();
    }

    public void stop() {
        videoComponent.mediaPlayer().controls().stop();
    }

    public boolean isPlaying() {
        return videoComponent.mediaPlayer().status().isPlaying();
    }

    public void seekTo(long ms) {
        if (ms < 0) {
            ms = 0;
        }
        videoComponent.mediaPlayer().controls().setTime(ms);
    }

    public void skip(long deltaMs) {
        long now = videoComponent.mediaPlayer().status().time();
        seekTo(now + deltaMs);
    }

    // volume is 0 to 100
    public void setVolume(int volume) {
        if (volume < 0) volume = 0;
        if (volume > 100) volume = 100;
        videoComponent.mediaPlayer().audio().setVolume(volume);
    }

    public void setMute(boolean mute) {
        videoComponent.mediaPlayer().audio().setMute(mute);
    }

    public void setSpeed(float rate) {
        videoComponent.mediaPlayer().controls().setRate(rate);
    }

    public long getLength() {
        return videoComponent.mediaPlayer().status().length();
    }

    public long getTime() {
        return videoComponent.mediaPlayer().status().time();
    }

    public void takeScreenshot(File target) {
        videoComponent.mediaPlayer().snapshots().save(target);
    }

    
    public void release() {
        videoComponent.release();
    }
}