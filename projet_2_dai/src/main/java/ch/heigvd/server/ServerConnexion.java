package ch.heigvd.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServerConnexion {

    private final int port;
    private final ServerGame game;

    public ServerConnexion(int port, int maxPlayers, int countdown) {
        this.port = port;
        this.game = new ServerGame(maxPlayers, countdown);
    }

    public void start() throws IOException {
        ExecutorService pool = Executors.newCachedThreadPool();
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Server listening on port " + port);
            while (!server.isClosed()) {
                Socket socket = server.accept();
                try {
                    pool.execute(new ServerHandler(socket, game));
                } catch (IOException e) {
                    socket.close();
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }
}