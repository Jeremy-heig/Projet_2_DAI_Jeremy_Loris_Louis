package ch.heigvd.client;

import java.io.IOException;

public class ClientConnexion {

    private final String host;
    private final int port;
    private final String name;

    public ClientConnexion(String host, int port, String name) {
        this.host = host;
        this.port = port;
        this.name = name;
    }

    public void start() throws IOException {
    }
}