package ch.heigvd.server;

import ch.heigvd.model.Game;
import ch.heigvd.model.Player;
import ch.heigvd.model.Text;
import ch.heigvd.protocol.Message;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import static ch.heigvd.protocol.Message.Type.*;



public class ServerGame {

    private final Game game = new Game();
    private final Map<ServerHandler, Player> handlers = new LinkedHashMap<>();
    private final int maxPlayers;
    private final int countdown;

    public ServerGame(int maxPlayers, int countdown) {
        this.maxPlayers = maxPlayers; // max nb of players
        this.countdown = countdown; // duration of the countdown, in seconds
    }

    public static Message resultMessage(double wpm, double accuracy, long timeMs) {
        return Message.of(RESULT, "WPM : " + fmt(wpm) + " Accuracy : " + fmt(accuracy) + "% Time(second) : " + fmt(timeMs/1000.0));
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    public synchronized boolean join(ServerHandler handler, Player player) {
        if (!game.addPlayer(player, maxPlayers)) {
            return false;
        }
        handlers.put(handler, player);
        handler.send(Message.of(OK));
        broadcastPlayers();
        return true;
    }

    public synchronized boolean canTrain(ServerHandler handler) {
        Player player = handlers.get(handler);
        return player == null || (!player.isReady() && !player.isPlaying());
    }

    public synchronized void ready(ServerHandler handler) {
        Player player = handlers.get(handler);
        //this should never happen since we changed the way people join the game (in command line)
        if (player == null) {
            handler.send(Message.of(ERROR, "join first"));
            return;
        }
        if (game.getState() == Game.State.RUNNING) {
            handler.send(Message.of(ERROR, "round in progress"));
            return;
        }
        player.setReady(true);
        broadcastPlayers();
        startCountdown();
    }

    public synchronized void submit(ServerHandler handler, String typed) {
        Player player = handlers.get(handler);
        if (player == null || !game.submit(player, typed)) {
            handler.send(Message.of(ERROR, "nothing to submit"));
            return;
        }
        handler.send(resultMessage(player.getWpm(), player.getAccuracy(), player.getTimeMs()));
        checkEnd();
    }

    public synchronized void leave(ServerHandler handler) {
        Player player = handlers.remove(handler);
        if (player == null) {
            return;
        }
        game.removePlayer(player);
        if (handlers.isEmpty()) {
            if (game.getState() != Game.State.COUNTDOWN) {
                game.reset();
            }
            return;
        }
        broadcastPlayers();
        startCountdown();
        checkEnd();
    }

    private void startCountdown() {
        if (game.getState() == Game.State.LOBBY && game.allReady()) {
            game.setState(Game.State.COUNTDOWN);
            Thread thread = new Thread(this::runCountdown);
            thread.setDaemon(true);
            thread.start();
        }
    }

    private void runCountdown() {
        try {
            for (int i = countdown; i > 0; i--) {
                synchronized (this) {
                    if (game.getState() != Game.State.COUNTDOWN) {
                        return;
                    }
                    if (!game.allReady()) {
                        cancelCountdown();
                        return;
                    }
                    broadcast(Message.of(COUNTDOWN, String.valueOf(i)));
                }
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (this) {
            if (game.getState() != Game.State.COUNTDOWN) {
                return;
            }
            if (!game.allReady()) {
                cancelCountdown();
                return;
            }
            game.start(Text.random());
            Message start = Message.of(START, game.getText().getContent());
            for (Map.Entry<ServerHandler, Player> entry : handlers.entrySet()) {
                if (entry.getValue().isPlaying()) {
                    entry.getKey().send(start);
                }
            }
        }
    }

    private void cancelCountdown() {
        game.setState(Game.State.LOBBY);
        broadcast(Message.of(ERROR, "countdown cancelled: not everyone is ready"));
        broadcastPlayers();
    }
    private void checkEnd() {
        if (game.roundOver()) {
            String board = game.scoreboard().stream()
                    .map(p -> p.getName() + ":" + fmt(p.getWpm()) + ":" + fmt(p.getAccuracy()))
                    .collect(Collectors.joining(","));
            if (!board.isEmpty()) {
                broadcast(Message.of(END, board));
            }
            game.reset();
            broadcastPlayers();
        }
    }

    private void broadcastPlayers() {
        String payload = game.getPlayers().stream()
                .map(p -> p.getName() + ":" + (p.isReady() ? 1 : 0))
                .collect(Collectors.joining(","));
        Message message = Message.of(PLAYERS, payload);
        boolean running = game.getState() == Game.State.RUNNING;
        for (Map.Entry<ServerHandler, Player> entry : handlers.entrySet()) {
            if (!running || !entry.getValue().isPlaying()) {
                entry.getKey().send(message);
            }
        }
    }

    private synchronized void broadcast(Message message) {
        for (ServerHandler handler : handlers.keySet()) {
            handler.send(message);
        }
    }
}