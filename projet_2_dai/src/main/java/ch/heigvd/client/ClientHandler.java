package ch.heigvd.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;

import ch.heigvd.protocol.IOHelper;
import ch.heigvd.protocol.Message;
import static ch.heigvd.protocol.Message.Type.JOIN;
import static ch.heigvd.protocol.Message.Type.QUIT;
import static ch.heigvd.protocol.Message.Type.READY;
import static ch.heigvd.protocol.Message.Type.SUBMIT;
import static ch.heigvd.protocol.Message.Type.TRAINING;


public class ClientHandler implements Runnable {

    private final IOHelper io;

    
    private volatile boolean typing;
    private volatile boolean closing;
    private final String name;

    public ClientHandler(Socket socket, String name) throws IOException {
        this.io = new IOHelper(socket);
        this.name = name;
    }

    @Override
    public void run() {
        
        Thread listener = new Thread(this::listen, "server-listener");
        listener.setDaemon(true);
        listener.start();

        
        try (BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in))) {
            send(Message.of(JOIN, name));
            System.out.println("Commands: ready | training | quit | help");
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
                    break; 
                }
                display(message);
            }
        } catch (IOException ignored) {
        } finally {
            if (!closing) {
                System.out.println("[client] connection closed by server (press Enter to exit)");
            }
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
            case OK -> System.out.println("Connected as :  " + name);
            default -> System.out.println(message.serialize());
        }
    }

    

    private boolean handleInput(String line) {
        if (line.isEmpty()) {
            return true;
        }

        
        if (typing) {
            typing = false;
            return send(Message.of(SUBMIT, line));
        }

        String[] parts = line.split(" ", 2);
        String command = parts[0].toLowerCase();
        

        switch (command) {
            case "ready" -> {
                return send(Message.of(READY));
            }
            case "training" -> {
                return send(Message.of(TRAINING));
            }
            case "quit" -> {
                closing = true;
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
        //System.out.println("Commands: ready | training | quit | help");
        System.out.println("Ready: puts you in the queue to play the game , you have to wait for other players to get ready !");
        System.out.println("Training: puts you in training mode where you can practise !");
        System.out.println("Quit: allows you to quit the Typing race app !");
        System.out.println("Help: command to explain the other commands (you are currently using it :))");
    }

    private void close() {
        closing = true;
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

