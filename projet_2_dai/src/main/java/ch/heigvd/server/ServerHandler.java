package ch.heigvd.server;

import ch.heigvd.model.Player;
import ch.heigvd.model.Text;
import ch.heigvd.protocol.IOHelper;
import ch.heigvd.protocol.Message;

import java.io.IOException;
import java.net.Socket;
import java.util.regex.Pattern;

import static ch.heigvd.protocol.Message.Type.*;

public class ServerHandler implements Runnable {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,16}");

    private final IOHelper io;
    private final ServerGame game;
    private boolean joined;
    private Text trainingText;
    private long trainingStart;

    public ServerHandler(Socket socket, ServerGame game) throws IOException {
        this.io = new IOHelper(socket);
        this.game = game;
    }

    @Override
    public void run() {
        try {
            while (true) {
                Message message;
                try {
                    message = io.receive();
                } catch (IllegalArgumentException e) {
                    send(Message.of(ERROR, "invalid message"));
                    continue;
                }
                if (message == null || !handle(message)) {
                    break;
                }
            }
        } catch (IOException ignored) {
        } finally {
            game.leave(this);
            close();
        }
    }

    private boolean handle(Message message) {
        switch (message.type()) {
            case JOIN -> join(message.payload().trim());
            case READY -> ready();
            case TRAINING -> training();
            case SUBMIT -> submit(message.payload());
            case QUIT -> {
                return false;
            }
            default -> send(Message.of(ERROR, "unexpected message"));
        }
        return true;
    }

    private void join(String name) {
        if (joined) {
            send(Message.of(ERROR, "already joined"));
            return;
        }
        if (!NAME.matcher(name).matches()) {
            send(Message.of(ERROR, "invalid name"));
            return;
        }
        if (game.join(this, new Player(name))) {
            joined = true;
        } else {
            send(Message.of(ERROR, "name taken or server full"));
        }
    }

    private void ready() {
        if (trainingText != null) {
            send(Message.of(ERROR, "finish training first"));
            return;
        }
        game.ready(this);
    }

    private void training() {
        if (trainingText != null || !game.canTrain(this)) {
            send(Message.of(ERROR, "training unavailable"));
            return;
        }
        trainingText = Text.random();
        trainingStart = System.nanoTime();
        send(Message.of(START, trainingText.getContent()));
    }

    private void submit(String typed) {
        if (trainingText == null) {
            game.submit(this, typed);
            return;
        }
        long elapsed = (System.nanoTime() - trainingStart) / 1_000_000;
        send(ServerGame.resultMessage(trainingText.wpm(typed, elapsed), trainingText.accuracy(typed), elapsed));
        trainingText = null;
    }

    public void send(Message message) {
        try {
            io.send(message);
        } catch (IOException e) {
            close();
        }
    }

    private void close() {
        try {
            io.close();
        } catch (IOException ignored) {
        }
    }
}