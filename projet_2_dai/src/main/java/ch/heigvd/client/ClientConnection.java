package ch.heigvd.client;

import java.io.IOException;
import java.net.Socket;

public class ClientConnection {

    private final String host;
    private final int port;
    private final String name;

    public ClientConnection(String host, int port, String name) {
        this.host = host;
        this.port = port;
        this.name = name;
    }

    public void start() throws IOException {
        try (Socket socket = new Socket(host, port)) {
            System.out.println("Connected to " + host + ":" + port);
            new ClientHandler(socket, name).run();
        }
        System.out.println("Disconnected.");
    }
}
