package ch.heigvd;
import ch.heigvd.client.ClientConnexion;
import ch.heigvd.server.ServerConnexion;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

@Command(name = "typerace", mixinStandardHelpOptions = true, version = "1.0",
        subcommands = {Main.Server.class, Main.Client.class})
public class Main implements Runnable {

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    @Command(name = "server", mixinStandardHelpOptions = true, description = "Start the server")
    public static class Server implements Callable<Integer> {

        @Option(names = {"-p", "--port"}, defaultValue = "1234", description = "Port (default: ${DEFAULT-VALUE})")
        int port;

        @Option(names = {"-m", "--max-players"}, defaultValue = "8", description = "Max players (default: ${DEFAULT-VALUE})")
        int maxPlayers;

        @Option(names = {"-c", "--countdown"}, defaultValue = "3", description = "Countdown in seconds (default: ${DEFAULT-VALUE})")
        int countdown;

        @Override
        public Integer call() throws Exception {
            new ServerConnexion(port, maxPlayers, countdown).start();
            return 0;
        }
    }

    @Command(name = "client", mixinStandardHelpOptions = true, description = "Start a client")
    public static class Client implements Callable<Integer> {

        @Option(names = {"-H", "--host"}, defaultValue = "localhost", description = "Server host (default: ${DEFAULT-VALUE})")
        String host;

        @Option(names = {"-p", "--port"}, defaultValue = "1234", description = "Server port (default: ${DEFAULT-VALUE})")
        int port;

        @Option(names = {"-n", "--name"}, required = true, description = "Player name")
        String name;

        @Override
        public Integer call() throws Exception {
            new ClientConnexion(host, port, name).start();
            return 0;
        }
    }

    public static void main(String[] args) {
        System.exit(new CommandLine(new Main()).execute(args));
    }
}