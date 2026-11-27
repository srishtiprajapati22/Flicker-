package player;

public interface PlayerListener {
    void onProgress(long currentMs, long totalMs);
    void onPlayStateChanged(boolean playing);
    void onFinished();
    void onError(String message);
}