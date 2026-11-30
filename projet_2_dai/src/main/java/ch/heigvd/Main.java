package ch.heigvd;

import java.util.concurrent.Callable;

import ch.heigvd.client.ClientConnection;
import ch.heigvd.server.ServerConnexion;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "typerace", mixinStandardHelpOptions = true, version = "1.0",
        description = "Typing race: use -s to start the server, otherwise a client is started")
public class Main implements Callable<Integer> {

    @Option(names = {"-s", "--server"}, description = "Start in server mode")
    boolean server;

    @Option(names = {"-p", "--port"}, defaultValue = "1234", description = "Port (default: ${DEFAULT-VALUE})")
    int port;

    @Option(names = {"-m", "--max-players"}, defaultValue = "8", description = "Server: max players (default: ${DEFAULT-VALUE})")
    int maxPlayers;

    @Option(names = {"-c", "--countdown"}, defaultValue = "3", description = "Server: countdown in seconds (default: ${DEFAULT-VALUE})")
    int countdown;

    @Option(names = {"-H", "--host"}, defaultValue = "localhost", description = "Client: server host (default: ${DEFAULT-VALUE})")
    String host;

    @Option(names = {"-n", "--name"}, description = "Client: player name")
    String name;

    @Override
    public Integer call() throws Exception {
        if (server) {
            new ServerConnexion(port, maxPlayers, countdown).start();
            return 0;
        }
        if (name == null) {
            System.err.println("Missing option: --name (-n) is required in client mode");
            return 2;
        }
        new ClientConnection(host, port, name).start();
        return 0;
    }

    public static void main(String[] args) {
        System.exit(new CommandLine(new Main()).execute(args));
    }
}