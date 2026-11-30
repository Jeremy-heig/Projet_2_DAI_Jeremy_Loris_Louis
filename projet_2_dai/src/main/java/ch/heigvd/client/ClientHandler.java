package ch.heigvd.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;

import ch.heigvd.protocol.IOHelper;
import ch.heigvd.protocol.Message;
import static ch.heigvd.protocol.Message.Type.COUNTDOWN;
import static ch.heigvd.protocol.Message.Type.END;
import static ch.heigvd.protocol.Message.Type.ERROR;
import static ch.heigvd.protocol.Message.Type.JOIN;
import static ch.heigvd.protocol.Message.Type.OK;
import static ch.heigvd.protocol.Message.Type.PLAYERS;
import static ch.heigvd.protocol.Message.Type.QUIT;
import static ch.heigvd.protocol.Message.Type.READY;
import static ch.heigvd.protocol.Message.Type.RESULT;
import static ch.heigvd.protocol.Message.Type.START;
import static ch.heigvd.protocol.Message.Type.SUBMIT;
import static ch.heigvd.protocol.Message.Type.TRAINING;


public class ClientHandler implements Runnable {

    private final IOHelper io;

    // true apres un START : la prochaine ligne tapee est le texte a soumettre
    private volatile boolean typing;
    private final String name;

    public ClientHandler(Socket socket, String name) throws IOException {
        this.io = new IOHelper(socket);
        this.name = name;
    }

    @Override
    public void run() {
        // Thread qui ecoute le serveur en continu
        Thread listener = new Thread(this::listen, "server-listener");
        listener.setDaemon(true);
        listener.start();

        // Thread principal : lit le clavier et envoie les messages
        try (BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in))) {
            printHelp();
            String line;
            while (!io.isClosed() && (line = keyboard.readLine()) != null) {
                if (!handleInput(line.trim())) {
                    break;
                }
            }
        } catch (IOException ignored) {
        } finally {
            close();
        }
    }

    // ---------- Reception (serveur -> client) ----------

    private void listen() {
        try {
            while (true) {
                Message message;
                try {
                    message = io.receive();
                } catch (IllegalArgumentException e) {
                    System.out.println("[client] unknown message from server");
                    continue;
                }
                if (message == null) {
                    break; // le serveur a ferme la connexion
                }
                display(message);
            }
        } catch (IOException ignored) {
        } finally {
            System.out.println("[client] connection closed by server (press Enter to exit)");
            close();
        }
    }

    private void display(Message message) {
        switch (message.type()) {
            case START -> {
                typing = true;
                System.out.println("Type this text and press Enter:");
                System.out.println(message.payload());
            }
            case RESULT -> {
                typing = false;
                System.out.println("Result: " + message.payload());
            }
            case PLAYERS -> printReadyState(message.payload());
            case COUNTDOWN -> System.out.println("Starting in " + message.payload() + "...");
            case END -> printPlayersResult(message.payload());
            case ERROR -> System.out.println("Error: " + message.payload());
            case OK -> System.out.println("OK " + message.payload());
            default -> System.out.println(message.serialize());
        }
    }

    // ---------- Envoi (client -> serveur) ----------

    private boolean handleInput(String line) {
        if (line.isEmpty()) {
            return true;
        }

        // Apres un START, la ligne tapee est le texte a soumettre
        if (typing) {
            typing = false;
            return send(Message.of(SUBMIT, line));
        }

        String[] parts = line.split(" ", 2);
        String command = parts[0].toLowerCase();
        String arguments = parts.length > 1 ? parts[1] : "";

        switch (command) {
            case "join" -> {
                return send(Message.of(JOIN, arguments));
            }
            case "ready" -> {
                return send(Message.of(READY));
            }
            case "training" -> {
                return send(Message.of(TRAINING));
            }
            case "quit" -> {
                send(Message.of(QUIT));
                return false;
            }
            case "help" -> printHelp();
            default -> System.out.println("Unknown command. Type 'help'.");
        }
        return true;
    }

    private boolean send(Message message) {
        try {
            io.send(message);
            return true;
        } catch (IOException e) {
            System.out.println("[client] could not send message");
            return false;
        }
    }

    private void printHelp() {
        System.out.println("Commands: join <name> | ready | training | quit | help");
    }

    private void close() {
        try {
            io.close();
        } catch (IOException ignored) {
        }
    }

    private void printPlayersResult(String payload){
        System.out.println("===== Game Over =====");
        String[] entries = payload.split(",");
        for (int i = 0; i < entries.length; i++) {
            String[] p = entries[i].split(":");
            System.out.printf("%d. %-16s %6s WPM  %6s%% Accuracy%n", i + 1, p[0], p[1], p[2]);
        }
    }

    private void printReadyState(String payload){
        System.out.println("===== Players =====");
        if (payload.isEmpty()) {
            return;
        }
        for (String entry : payload.split(",")) {
            String[] p = entry.split(":");
            System.out.println(p[0] + " : " + (p[1].equals("1") ? "ready" : "not ready"));
        }
    }
}

