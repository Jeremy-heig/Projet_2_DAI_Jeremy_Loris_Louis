package ch.heigvd.model;

public class Player {

    private final String name;
    private volatile boolean ready;
    private volatile boolean playing;
    private volatile boolean finished;
    private volatile double wpm;
    private volatile double accuracy;
    private volatile long timeMs;

    public Player(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
    }

    public boolean isFinished() {
        return finished;
    }

    public double getWpm() {
        return wpm;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public long getTimeMs() {
        return timeMs;
    }

    public void finish(double wpm, double accuracy, long timeMs) {
        this.wpm = wpm;
        this.accuracy = accuracy;
        this.timeMs = timeMs;
        this.finished = true;
    }

    public void reset() {
        ready = false;
        playing = false;
        finished = false;
        wpm = 0;
        accuracy = 0;
        timeMs = 0;
    }
}