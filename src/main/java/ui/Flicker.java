package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import javax.swing.TransferHandler;
import javax.swing.border.AbstractBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import model.Playlist;
import model.VideoItem;
import player.PlayerListener;
import player.VideoEngine;
import storage.DataStore;
import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery;
import util.AppInfo;
import util.IconFactory;
import util.UnsupportedFormatException;

// Main window of Flicker. It implements PlayerListener, so the engine reports back to it.
public class Flicker extends JFrame implements PlayerListener {

    // playback speeds 
    private static final String[] SPEED_LABELS = {"0.5x", "0.75x", "1x", "1.25x", "1.5x", "2x"};
    private static final float[] SPEED_VALUES = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f};
    private static final String[] REPEAT_LABELS = {"Repeat: Off", "Repeat: All", "Repeat: One"};

    private VideoEngine engine;
    private Playlist playlist = new Playlist();
    private DataStore store = new DataStore();
    private VideoItem currentItem = null;

    private DefaultListModel<VideoItem> listModel = new DefaultListModel<>();
    private JList<VideoItem> videoList = new JList<>(listModel);

    private JButton openButton = new JButton("Open");
    private JButton prevButton = new JButton("Prev");
    private JButton playButton = new JButton("Play");
    private JButton stopButton = new JButton("Stop");
    private JButton nextButton = new JButton("Next");
    private JToggleButton shuffleButton = new JToggleButton("Shuffle");
    private JButton repeatButton = new JButton(REPEAT_LABELS[0]);
    private JComboBox<String> speedBox = new JComboBox<>(SPEED_LABELS);
    private JButton shotButton = new JButton("Snapshot");
    private JButton muteButton = new JButton("Mute");
    private JButton fullButton = new JButton("Full Screen");
    private JSlider volumeSlider = new JSlider(0, 100, 80);
    private SeekBar seekBar = new SeekBar();
    private JLabel timeLabel = new JLabel("00:00 / 00:00");
    private JLabel titleLabel = new JLabel("No video loaded");

    private JMenuBar menuBar = new JMenuBar();
    private JMenu recentMenu = new JMenu("Recent Videos");
    private JPanel playlistPanel;

    private boolean stopped = true;
    private boolean muted = false;
    private boolean fullScreen = false;
    private float currentSpeed = 1f;

    public Flicker() {
        super(AppInfo.NAME);
        store.loadAll();
        engine = new VideoEngine(this);
        setIconImage(IconFactory.loadLogo());

        buildWindow();
        buildMenu();
        addActions();
        makeNonFocusable();

        volumeSlider.setValue(store.getVolume());
        engine.setVolume(store.getVolume());
        rebuildRecentMenu();
        loadPlaylistInBackground(store.getDefaultPlaylistFile(), false);
    }

    // ================= building the window =================

    private void styleButton(AbstractButton b) {
        b.setBackground(Theme.ACCENT);
        b.setForeground(Color.WHITE);
        b.setFont(Theme.BOLD);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
    }

    private void buildWindow() {
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        // centre: the video
        JPanel videoPanel = new JPanel(new BorderLayout());
        videoPanel.setBackground(Theme.VIDEO_BG);
        videoPanel.add(engine.getVideoComponent(), BorderLayout.CENTER);
        add(videoPanel, BorderLayout.CENTER);

        // right: the playlist
        playlistPanel = new JPanel(new BorderLayout(0, 6));
        playlistPanel.setBackground(Theme.PANEL);
        playlistPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        playlistPanel.setPreferredSize(new Dimension(240, 0));

        JLabel plTitle = new JLabel("Tonight's Reels");
        plTitle.setFont(Theme.TITLE);
        plTitle.setForeground(Theme.TEXT);

        videoList.setBackground(Theme.BACKGROUND);
        videoList.setForeground(Theme.TEXT);
        videoList.setFont(Theme.NORMAL);
        videoList.setSelectionBackground(Theme.ACCENT);
        videoList.setSelectionForeground(Color.WHITE);
        videoList.setCellRenderer(new TicketRenderer());

        JButton removeButton = new JButton("Remove");
        JButton clearButton = new JButton("Clear");
        JButton saveListButton = new JButton("Save List");
        JButton loadListButton = new JButton("Load List");
        JButton[] listButtons = {removeButton, clearButton, saveListButton, loadListButton};
        JPanel listButtonPanel = new JPanel(new GridLayout(2, 2, 4, 4));
        listButtonPanel.setOpaque(false);
        for (JButton b : listButtons) {
            styleButton(b);
            b.setFocusable(false);
            listButtonPanel.add(b);
        }
        removeButton.addActionListener(e -> {
            int i = videoList.getSelectedIndex();
            if (i >= 0) {
                playlist.remove(i);
                listModel.remove(i);
            }
        });
        clearButton.addActionListener(e -> {
            playlist.clear();
            listModel.clear();
        });
        saveListButton.addActionListener(e -> savePlaylistDialog());
        loadListButton.addActionListener(e -> loadPlaylistDialog());

        playlistPanel.add(plTitle, BorderLayout.NORTH);
        playlistPanel.add(new JScrollPane(videoList), BorderLayout.CENTER);
        playlistPanel.add(listButtonPanel, BorderLayout.SOUTH);
        add(playlistPanel, BorderLayout.EAST);

        // bottom: seek bar and buttons
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setBackground(Theme.PANEL);
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        titleLabel.setFont(Theme.BOLD);
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setPreferredSize(new Dimension(170, 20));
        timeLabel.setFont(Theme.NORMAL);
        timeLabel.setForeground(Theme.TEXT);
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);
        top.add(titleLabel, BorderLayout.WEST);
        top.add(seekBar, BorderLayout.CENTER);
        top.add(timeLabel, BorderLayout.EAST);

        // left of the button row: Open
        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftGroup.setOpaque(false);
        styleButton(openButton);
        leftGroup.add(openButton);

        // middle: the transport buttons
        JPanel centreGroup = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        centreGroup.setOpaque(false);
        for (JButton b : new JButton[]{prevButton, playButton, stopButton, nextButton}) {
            styleButton(b);
            centreGroup.add(b);
        }

        // right: extras
        JPanel rightGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightGroup.setOpaque(false);
        styleButton(shuffleButton);
        shuffleButton.addItemListener(e -> shuffleButton.setBackground(
                shuffleButton.isSelected() ? Theme.TEXT : Theme.ACCENT));
        styleButton(repeatButton);
        repeatButton.setPreferredSize(new Dimension(115, 34));
        speedBox.setFont(Theme.NORMAL);
        speedBox.setBackground(Theme.BACKGROUND);
        speedBox.setSelectedIndex(2);
        speedBox.setToolTipText("Playback speed");
        styleButton(shotButton);
        styleButton(muteButton);
        styleButton(fullButton);
        volumeSlider.setOpaque(false);
        volumeSlider.setPreferredSize(new Dimension(90, 24));
        JLabel volLabel = new JLabel("Vol");
        volLabel.setFont(Theme.NORMAL);
        volLabel.setForeground(Theme.TEXT);
        rightGroup.add(shuffleButton);
        rightGroup.add(repeatButton);
        rightGroup.add(speedBox);
        rightGroup.add(shotButton);
        rightGroup.add(muteButton);
        rightGroup.add(volLabel);
        rightGroup.add(volumeSlider);
        rightGroup.add(fullButton);

        JPanel buttonRow = new JPanel(new BorderLayout());
        buttonRow.setOpaque(false);
        buttonRow.add(leftGroup, BorderLayout.WEST);
        buttonRow.add(centreGroup, BorderLayout.CENTER);
        buttonRow.add(rightGroup, BorderLayout.EAST);

        bottom.add(top, BorderLayout.NORTH);
        bottom.add(buttonRow, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        setSize(1280, 720);
        setMinimumSize(new Dimension(1100, 500));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
    }

    private void buildMenu() {
        menuBar.setBackground(Theme.PANEL);

        JMenu fileMenu = new JMenu("File");
        JMenuItem openItem = new JMenuItem("Open Video(s)...");
        JMenuItem saveItem = new JMenuItem("Save Playlist...");
        JMenuItem loadItem = new JMenuItem("Load Playlist...");
        JMenuItem exitItem = new JMenuItem("Exit");
        openItem.addActionListener(e -> openFiles());
        saveItem.addActionListener(e -> savePlaylistDialog());
        loadItem.addActionListener(e -> loadPlaylistDialog());
        exitItem.addActionListener(e -> closeApp());
        fileMenu.add(openItem);
        fileMenu.add(recentMenu);
        fileMenu.addSeparator();
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);

        JMenu helpMenu = new JMenu("Help");
        JMenuItem keysItem = new JMenuItem("Keyboard Shortcuts");
        JMenuItem aboutItem = new JMenuItem("About Flicker");
        keysItem.addActionListener(e -> showShortcuts());
        aboutItem.addActionListener(e -> showAbout());
        helpMenu.add(keysItem);
        helpMenu.add(aboutItem);

        for (JMenu m : new JMenu[]{fileMenu, helpMenu}) {
            m.setFont(Theme.NORMAL);
            m.setForeground(Theme.TEXT);
            menuBar.add(m);
        }
        recentMenu.setFont(Theme.NORMAL);
        for (JMenuItem item : new JMenuItem[]{openItem, saveItem, loadItem, exitItem, keysItem, aboutItem}) {
            item.setFont(Theme.NORMAL);
        }
        setJMenuBar(menuBar);
    }

    private void makeNonFocusable() {
        for (AbstractButton b : new AbstractButton[]{openButton, prevButton, playButton, stopButton,
                nextButton, shuffleButton, repeatButton, shotButton, muteButton, fullButton}) {
            b.setFocusable(false);
        }
        speedBox.setFocusable(false);
        volumeSlider.setFocusable(false);
        seekBar.setFocusable(false);
        videoList.setFocusable(false);
        engine.getVideoComponent().setFocusable(false);
    }

    // ================= event handling =================

    private void addActions() {
        openButton.addActionListener(e -> openFiles());
        playButton.addActionListener(e -> togglePlay());
        stopButton.addActionListener(e -> stopPlayback());
        nextButton.addActionListener(e -> goNext());
        prevButton.addActionListener(e -> goPrevious());
        muteButton.addActionListener(e -> toggleMute());
        fullButton.addActionListener(e -> toggleFullScreen());
        shotButton.addActionListener(e -> takeSnapshot());

        shuffleButton.addActionListener(e -> playlist.setShuffle(shuffleButton.isSelected()));
        repeatButton.addActionListener(e -> {
            int mode = (playlist.getRepeatMode() + 1) % 3;
            playlist.setRepeatMode(mode);
            repeatButton.setText(REPEAT_LABELS[mode]);
        });
        speedBox.addActionListener(e -> {
            currentSpeed = SPEED_VALUES[speedBox.getSelectedIndex()];
            engine.setSpeed(currentSpeed);
        });
        volumeSlider.addChangeListener(e -> engine.setVolume(volumeSlider.getValue()));

        // seek bar
        seekBar.setSeekListener(fraction -> {
            long total = engine.getLength();
            if (total > 0 && !stopped) {
                engine.seekTo((long) (fraction * total));
            }
        });
        
        seekBar.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                long total = engine.getLength();
                if (total > 0 && !stopped) {
                    seekBar.setToolTipText(formatTime((long) (seekBar.fractionAt(e.getX()) * total)));
                }
            }
        });

        videoList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int i = videoList.locationToIndex(e.getPoint());
                    if (playlist.setCurrent(i)) {
                        playItem(playlist.getCurrent());
                    }
                }
            }
        });

        // keyboard shortcuts
        JRootPane root = getRootPane();
        bindKey(root, "SPACE", () -> togglePlay());
        bindKey(root, "RIGHT", () -> engine.skip(10000));
        bindKey(root, "LEFT", () -> engine.skip(-10000));
        bindKey(root, "UP", () -> volumeSlider.setValue(Math.min(100, volumeSlider.getValue() + 5)));
        bindKey(root, "DOWN", () -> volumeSlider.setValue(Math.max(0, volumeSlider.getValue() - 5)));
        bindKey(root, "F11", () -> toggleFullScreen());
        bindKey(root, "ESCAPE", () -> { if (fullScreen) toggleFullScreen(); });
        bindKey(root, "N", () -> goNext());
        bindKey(root, "P", () -> goPrevious());
        bindKey(root, "M", () -> toggleMute());

        // drag and drop video files onto the window
        TransferHandler dropHandler = makeDropHandler();
        ((JComponent) getContentPane()).setTransferHandler(dropHandler);
        playlistPanel.setTransferHandler(dropHandler);
        videoList.setTransferHandler(dropHandler);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeApp();
            }
        });
    }

    private void bindKey(JRootPane root, String key, Runnable action) {
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        root.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private TransferHandler makeDropHandler() {
        return new TransferHandler() {
            @Override
            public boolean canImport(TransferSupport support) {
                return support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
            }

            @Override
            @SuppressWarnings("unchecked")
            public boolean importData(TransferSupport support) {
                if (!canImport(support)) {
                    return false;
                }
                try {
                    List<File> files = (List<File>) support.getTransferable()
                            .getTransferData(DataFlavor.javaFileListFlavor);
                    addFiles(files.toArray(new File[0]));
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            }
        };
    }

    // ================= opening and playing =================

    private void openFiles() {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Video files (mp4, mkv, avi, mov, flv, wmv, m4v, webm)",
                "mp4", "mkv", "avi", "mov", "flv", "wmv", "m4v", "webm"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            addFiles(chooser.getSelectedFiles());
        }
    }

    // adds files to the playlist
    private void addFiles(File[] files) {
        boolean wasEmpty = playlist.isEmpty();
        int firstNew = playlist.size();
        int skipped = 0;
        for (File f : files) {
            if (f.isDirectory()) {
                continue;
            }
            if (!VideoEngine.isSupported(f)) {
                skipped++;
                continue;
            }
            VideoItem item = new VideoItem(f.getAbsolutePath());
            playlist.add(item);
            listModel.addElement(item);
            store.addRecent(f.getAbsolutePath());
        }
        if (skipped > 0) {
            JOptionPane.showMessageDialog(this, skipped + " file(s) skipped because Flicker cannot play that type.",
                    AppInfo.NAME, JOptionPane.WARNING_MESSAGE);
        }
        rebuildRecentMenu();
        if (playlist.size() > firstNew && (wasEmpty || stopped)) {
            playlist.setCurrent(firstNew);
            playItem(playlist.getCurrent());
        }
    }

    // plays one file right now, adding it to the playlist if it is not there yet
    private void playFile(File f) {
        int index = -1;
        for (int i = 0; i < playlist.size(); i++) {
            if (playlist.getItems().get(i).getPath().equals(f.getAbsolutePath())) {
                index = i;
            }
        }
        if (index < 0) {
            VideoItem item = new VideoItem(f.getAbsolutePath());
            playlist.add(item);
            listModel.addElement(item);
            index = playlist.size() - 1;
        }
        playlist.setCurrent(index);
        playItem(playlist.getCurrent());
    }

    private void playItem(VideoItem item) {
        if (item == null) {
            showInfo("The playlist is empty. Click Open to add videos.");
            return;
        }
        if (!item.fileExists()) {
            int index = playlist.getItems().indexOf(item);
            showError("This video was moved or deleted, so it was removed from the playlist:\n" + item.getPath());
            if (index >= 0) {
                playlist.remove(index);
                listModel.remove(index);
            }
            return;
        }

        saveCurrentPosition();   // remember where the previous video stopped

        long start = store.getResume(item.getPath());
        if (start > 5000) {
            int answer = JOptionPane.showConfirmDialog(this,
                    "Resume \"" + item.getTitle() + "\" from " + formatTime(start) + "?",
                    AppInfo.NAME, JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                start = 0;
            }
        }

        try {
            engine.load(new File(item.getPath()), start);
            currentItem = item;
            stopped = false;
            titleLabel.setText(item.getTitle());
            setTitle(AppInfo.NAME + " - " + item.getTitle());
            videoList.setSelectedIndex(playlist.getCurrentIndex());
            videoList.repaint();
            watchForFailure(item);
        } catch (UnsupportedFormatException ex) {
            showError(ex.getMessage());
        }
    }

    private void watchForFailure(VideoItem item) {
        Timer check = new Timer(3000, e -> {
            if (currentItem == item && !stopped && !engine.isPlaying() && engine.getLength() <= 0) {
                stopped = true;
                playButton.setText("Play");
                showError("Flicker could not play this file. It may be damaged:\n" + item.getPath());
            }
        });
        check.setRepeats(false);
        check.start();
    }

    private void togglePlay() {
        if (playlist.isEmpty()) {
            openFiles();
            return;
        }
        if (stopped) {
            playItem(playlist.getCurrent());   // load again after Stop or end of video
        } else {
            engine.togglePause();
        }
    }

    private void stopPlayback() {
        engine.stop();
        stopped = true;
        if (currentItem != null) {
            store.clearResume(currentItem.getPath());
        }
        seekBar.setFraction(0);
        timeLabel.setText("00:00 / 00:00");
        playButton.setText("Play");
    }

    private void goNext() {
        if (playlist.isEmpty()) {
            showInfo("The playlist is empty. Click Open to add videos.");
            return;
        }
        VideoItem item = playlist.next();
        if (item == null) {
            showInfo("This is the last video in the playlist.");
        } else {
            playItem(item);
        }
    }

    private void goPrevious() {
        if (playlist.isEmpty()) {
            showInfo("The playlist is empty. Click Open to add videos.");
            return;
        }
        playItem(playlist.previous());
    }

    private void toggleMute() {
        muted = !muted;
        engine.setMute(muted);
        muteButton.setText(muted ? "Unmute" : "Mute");
    }

    private void toggleFullScreen() {
        GraphicsDevice device = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        fullScreen = !fullScreen;
        playlistPanel.setVisible(!fullScreen);
        menuBar.setVisible(!fullScreen);
        fullButton.setText(fullScreen ? "Exit Full" : "Full Screen");
        device.setFullScreenWindow(fullScreen ? this : null);
        revalidate();
    }

    private void takeSnapshot() {
        if (currentItem == null || stopped) {
            showInfo("Play a video first, then take a snapshot.");
            return;
        }
        File dir = new File(System.getProperty("user.home"), "Pictures" + File.separator + "Flicker");
        if (!dir.exists() && !dir.mkdirs()) {
            showError("Could not create the folder:\n" + dir.getPath());
            return;
        }
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        File out = new File(dir, currentItem.getTitle() + "_" + stamp + ".png");
        engine.takeScreenshot(out);
        showInfo("Snapshot saved to:\n" + out.getPath());
    }

    // ================= remembering things =================

    // saves where the current video is, so it can be resumed next time
    private void saveCurrentPosition() {
        if (currentItem == null || stopped) {
            return;
        }
        long time = engine.getTime();
        long length = engine.getLength();
        if (length > 0 && time > 5000 && length - time > 5000) {
            store.setResume(currentItem.getPath(), time);
        } else {
            store.clearResume(currentItem.getPath());
        }
    }

    private void rebuildRecentMenu() {
        recentMenu.removeAll();
        List<String> recent = store.getRecent();
        if (recent.isEmpty()) {
            JMenuItem none = new JMenuItem("(nothing yet)");
            none.setEnabled(false);
            recentMenu.add(none);
            return;
        }
        for (String path : recent) {
            File f = new File(path);
            JMenuItem item = new JMenuItem(f.getName());
            item.setFont(Theme.NORMAL);
            item.setToolTipText(path);
            item.addActionListener(e -> {
                if (!f.exists()) {
                    showError("This file no longer exists:\n" + path);
                    store.removeRecent(path);
                    rebuildRecentMenu();
                } else {
                    playFile(f);
                }
            });
            recentMenu.add(item);
        }
    }

    private void savePlaylistDialog() {
        if (playlist.isEmpty()) {
            showInfo("The playlist is empty, so there is nothing to save.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Flicker playlist (*.fpl)", "fpl"));
        chooser.setSelectedFile(new File("MyPlaylist.fpl"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase().endsWith(".fpl")) {
            target = new File(target.getPath() + ".fpl");
        }
        try {
            store.savePlaylist(playlist.getItems(), target);
            showInfo("Playlist saved:\n" + target.getPath());
        } catch (IOException ex) {
            showError("Could not save the playlist:\n" + ex.getMessage());
        }
    }

    private void loadPlaylistDialog() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Flicker playlist (*.fpl)", "fpl"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            loadPlaylistInBackground(chooser.getSelectedFile(), true);
        }
    }

    // Reading a playlist file and checking every video still exists can be slow,
    private void loadPlaylistInBackground(File file, boolean manual) {
        if (!file.exists()) {
            return;
        }
        new SwingWorker<List<VideoItem>, Void>() {
            private int missing = 0;

            @Override
            protected List<VideoItem> doInBackground() throws Exception {
                List<VideoItem> loaded = store.loadPlaylist(file);
                List<VideoItem> good = new ArrayList<>();
                for (VideoItem v : loaded) {
                    if (v.fileExists()) {
                        good.add(v);
                    } else {
                        missing++;
                    }
                }
                return good;
            }

            @Override
            protected void done() {
                try {
                    List<VideoItem> good = get();
                    if (manual) {
                        playlist.clear();
                        listModel.clear();
                    }
                    for (VideoItem v : good) {
                        playlist.add(v);
                        listModel.addElement(v);
                    }
                    if (manual && missing > 0) {
                        showInfo(missing + " video(s) in that playlist were moved or deleted and were skipped.");
                    }
                } catch (Exception ex) {
                    if (manual) {
                        showError("That playlist file is damaged or is not a Flicker playlist.");
                    }
                }
            }
        }.execute();
    }

    private void closeApp() {
        saveCurrentPosition();
        store.setVolume(volumeSlider.getValue());
        store.saveAll();
        try {
            store.savePlaylist(playlist.getItems(), store.getDefaultPlaylistFile());
        } catch (IOException ex) {
            System.err.println("Could not save the playlist: " + ex.getMessage());
        }
        engine.release();
        dispose();
        System.exit(0);
    }

    // ================= small helpers =================

    private String formatTime(long ms) {
        long s = ms / 1000;
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long sec = s % 60;
        if (h > 0) {
            return String.format("%d:%02d:%02d", h, m, sec);
        }
        return String.format("%02d:%02d", m, sec);
    }

    private void showInfo(String text) {
        JOptionPane.showMessageDialog(this, text, AppInfo.NAME, JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String text) {
        JOptionPane.showMessageDialog(this, text, AppInfo.NAME, JOptionPane.ERROR_MESSAGE);
    }

    private void showShortcuts() {
        String text = "Space       Play / Pause\n"
                + "Left / Right    Skip 10 seconds back / forward\n"
                + "Up / Down       Volume up / down\n"
                + "N / P           Next / Previous video\n"
                + "M               Mute\n"
                + "F11             Full screen\n"
                + "Esc             Leave full screen";
        JOptionPane.showMessageDialog(this, text, "Keyboard Shortcuts", JOptionPane.PLAIN_MESSAGE);
    }

    private void showAbout() {
        Image scaled = IconFactory.loadLogo().getScaledInstance(96, 96, Image.SCALE_SMOOTH);
        String text = AppInfo.NAME + " " + AppInfo.VERSION + "\n"
                + "A desktop video player made with Java Swing\n\n"
                + "Made by: " + AppInfo.AUTHOR + "\n"
                + "Roll No: " + AppInfo.ROLL_NO + "\n"
                + AppInfo.COURSE + "\n\n"
                + "Playback engine: VLC (libvlc, used through vlcj)";
        JOptionPane.showMessageDialog(this, text, "About " + AppInfo.NAME,
                JOptionPane.PLAIN_MESSAGE, new ImageIcon(scaled));
    }

    // ================= playlist look: a list of tickets =================
    private static class DashedLineBorder extends AbstractBorder {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(0xB8AE98));
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{4f, 3f}, 0f));
            g2.drawLine(x, y + h - 1, x + w, y + h - 1);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(0, 0, 1, 0);
        }
    }

    private class TicketRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, false);
            boolean nowPlaying = (currentItem != null && index == playlist.getCurrentIndex());
            label.setText((nowPlaying ? "> " : "   ") + (index + 1) + ". " + value);
            label.setFont(nowPlaying ? Theme.BOLD : Theme.NORMAL);
            label.setBorder(BorderFactory.createCompoundBorder(
                    new DashedLineBorder(), BorderFactory.createEmptyBorder(7, 4, 7, 4)));
            return label;
        }
    }

    // ================= PlayerListener methods (called by the engine) =================

    @Override
    public void onProgress(long currentMs, long totalMs) {
        if (!seekBar.isDragging() && totalMs > 0) {
            seekBar.setFraction((double) currentMs / totalMs);
        }
        timeLabel.setText(formatTime(currentMs) + " / " + formatTime(totalMs));
    }

    @Override
    public void onPlayStateChanged(boolean playing) {
        playButton.setText(playing ? "Pause" : "Play");
        if (playing) {
            // a new video starts at normal speed and volume, so set them again
            engine.setSpeed(currentSpeed);
            engine.setVolume(volumeSlider.getValue());
            engine.setMute(muted);
        }
    }

    @Override
    public void onFinished() {
        if (currentItem != null) {
            store.clearResume(currentItem.getPath());
        }
        VideoItem nextItem = playlist.next();
        if (nextItem != null) {
            playItem(nextItem);
        } else {
            stopped = true;
            seekBar.setFraction(0);
            timeLabel.setText("00:00 / 00:00");
            playButton.setText("Play");
        }
    }

    @Override
    public void onError(String message) {
        stopped = true;
        playButton.setText("Play");
        showError(message);
    }

    // ================= start of the program =================

    public static void main(String[] args) {
        JPopupMenu.setDefaultLightWeightPopupEnabled(false);
        ToolTipManager.sharedInstance().setLightWeightPopupEnabled(false);

        boolean vlcFound = new NativeDiscovery().discover();
        SwingUtilities.invokeLater(() -> {
            if (!vlcFound) {
                JOptionPane.showMessageDialog(null,
                        "Flicker needs VLC media player (64-bit) to play videos.\n"
                        + "Please install it from videolan.org and start Flicker again.",
                        AppInfo.NAME, JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            new Splash().showThen(() -> new Flicker().setVisible(true));
        });
    }
}