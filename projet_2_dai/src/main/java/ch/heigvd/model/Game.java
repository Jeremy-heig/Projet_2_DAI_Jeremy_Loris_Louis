package ch.heigvd.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Game {

    public enum State { LOBBY, COUNTDOWN, RUNNING }

    private State state = State.LOBBY;
    private Text text;
    private long startMillis;
    private final Map<String, Player> players = new LinkedHashMap<>();
    private final List<Player> ranking = new ArrayList<>();

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public Text getText() {
        return text;
    }

    public List<Player> getPlayers() {
        return new ArrayList<>(players.values());
    }

    public boolean addPlayer(Player player, int max) {
        if (players.size() >= max || players.containsKey(player.getName())) {
            return false;
        }
        players.put(player.getName(), player);
        return true;
    }

    public void removePlayer(Player player) {
        players.remove(player.getName());
    }

    public boolean hasReady() {
        return players.values().stream().anyMatch(Player::isReady);
    }

    public boolean allReady() {
        return !players.isEmpty() && players.values().stream().allMatch(Player::isReady);
    }

    public void start(Text text) {
        this.text = text;
        this.startMillis = System.currentTimeMillis();
        this.ranking.clear();
        players.values().forEach(p -> p.setPlaying(p.isReady()));
        this.state = State.RUNNING;
    }

    public boolean submit(Player player, String typed) {
        if (state != State.RUNNING || !player.isPlaying() || player.isFinished()) {
            return false;
        }
        long elapsed = System.currentTimeMillis() - startMillis;
        player.finish(text.wpm(typed, elapsed), text.accuracy(typed), elapsed);
        ranking.add(player);
        return true;
    }

    public boolean roundOver() {
        return state == State.RUNNING
                && players.values().stream().noneMatch(p -> p.isPlaying() && !p.isFinished());
    }

    public List<Player> scoreboard() {
        List<Player> board = new ArrayList<>(ranking);
        board.sort(Comparator.comparingDouble(Player::getWpm).reversed()
                .thenComparingLong(Player::getTimeMs));
        return board;
    }

    public void reset() {
        state = State.LOBBY;
        text = null;
        ranking.clear();
        players.values().forEach(Player::reset);
    }
}