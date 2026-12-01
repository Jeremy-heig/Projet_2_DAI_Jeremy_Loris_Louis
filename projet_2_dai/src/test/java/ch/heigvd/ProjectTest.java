package ch.heigvd;

import ch.heigvd.model.Game;
import ch.heigvd.model.Player;
import ch.heigvd.model.Text;
import ch.heigvd.protocol.IOHelper;
import ch.heigvd.protocol.Message;
import ch.heigvd.server.ServerGame;
import ch.heigvd.server.ServerHandler;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {

    @Test
    void parsesMessageWithPayload() {
        Message message = Message.parse("JOIN Jade");
        assertEquals(Message.Type.JOIN, message.type());
        assertEquals("Jade", message.payload());
    }

    @Test
    void parsesMessageWithoutPayload() {
        Message message = Message.parse("READY");
        assertEquals(Message.Type.READY, message.type());
        assertEquals("", message.payload());
    }

    @Test
    void parsesMessageTypeWithoutCaseSensitivity() {
        Message message = Message.parse("join Noah");
        assertEquals(Message.Type.JOIN, message.type());
    }

    @Test
    void keepsSpacesInsidePayload() {
        Message message = Message.parse("SUBMIT hello world");
        assertEquals("hello world", message.payload());
    }

    @Test
    void refusesEmptyMessage() {
        assertThrows(IllegalArgumentException.class, () -> Message.parse("   "));
    }

    @Test
    void refusesNullMessage() {
        assertThrows(IllegalArgumentException.class, () -> Message.parse(null));
    }

    @Test
    void refusesUnknownMessageType() {
        assertThrows(IllegalArgumentException.class, () -> Message.parse("UNKNOWN test"));
    }

    @Test
    void replacesNullPayloadWithEmptyPayload() {
        Message message = Message.of(Message.Type.ERROR, null);
        assertEquals("", message.payload());
        assertEquals("ERROR", message.serialize());
    }

    @Test
    void serializesMessageWithPayload() {
        Message message = Message.of(Message.Type.ERROR, "invalid name");
        assertEquals("ERROR invalid name", message.serialize());
    }

    @Test
    void serializesMessageWithoutPayload() {
        Message message = Message.of(Message.Type.READY);
        assertEquals("READY", message.serialize());
    }

    @Test
    void roundTripsEveryMessageType() {
        for (Message.Type type : Message.Type.values()) {
            Message original = Message.of(type, "payload");
            Message parsed = Message.parse(original.serialize());
            assertEquals(original, parsed);
        }
    }

    @Test
    void replacesLineBreaksInText() {
        Text text = new Text("Hello\nWorld\r!");
        assertEquals("Hello World !", text.getContent());
    }

    @Test
    void returnsTextLength() {
        Text text = new Text("hello");
        assertEquals(5, text.length());
    }

    @Test
    void randomTextComesFromKnownPool() {
        Text text = Text.random();
        List<String> possibleTexts = List.of(
                "Le renard brun saute par dessus le chien paresseux",
                "La programmation reseau demande de la rigueur et de la patience",
                "Un bon protocole applicatif est simple clair et bien documente",
                "Les sockets TCP garantissent l ordre et la fiabilite des donnees",
                "Taper vite sans faire d erreur est un art qui s apprend"
        );
        assertTrue(possibleTexts.contains(text.getContent()));
    }

    @Test
    void calculatesPerfectAccuracy() {
        Text text = new Text("hello");
        assertEquals(100.0, text.accuracy("hello"), 0.001);
    }

    @Test
    void calculatesPartialAccuracy() {
        Text text = new Text("hello");
        assertEquals(80.0, text.accuracy("hallo"), 0.001);
    }

    @Test
    void penalizesTypedTextThatIsTooShort() {
        Text text = new Text("hello");
        assertEquals(60.0, text.accuracy("hel"), 0.001);
    }

    @Test
    void penalizesTypedTextThatIsTooLong() {
        Text text = new Text("hello");
        assertEquals(100.0 * 5.0 / 6.0, text.accuracy("hello!"), 0.001);
    }

    @Test
    void calculatesZeroAccuracyWhenNothingMatches() {
        Text text = new Text("hello");
        assertEquals(0.0, text.accuracy("xxxxx"), 0.001);
    }

    @Test
    void calculatesZeroAccuracyForEmptyTexts() {
        Text text = new Text("");
        assertEquals(0.0, text.accuracy(""), 0.001);
    }

    @Test
    void calculatesWordsPerMinute() {
        Text text = new Text("hello");
        assertEquals(60.0, text.wpm("hello", 1000), 0.001);
    }

    @Test
    void calculatesWordsPerMinuteOnlyFromMatchingCharacters() {
        Text text = new Text("hello");
        assertEquals(48.0, text.wpm("hallo", 1000), 0.001);
    }

    @Test
    void returnsZeroWordsPerMinuteWhenNothingMatches() {
        Text text = new Text("hello");
        assertEquals(0.0, text.wpm("xxxxx", 1000), 0.001);
    }

    @Test
    void protectsWordsPerMinuteAgainstZeroElapsedTime() {
        Text text = new Text("hello");
        assertEquals(60000.0, text.wpm("hello", 0), 0.001);
    }

    @Test
    void createsPlayerWithDefaultState() {
        Player player = new Player("Jade");
        assertEquals("Jade", player.getName());
        assertFalse(player.isReady());
        assertFalse(player.isPlaying());
        assertFalse(player.isFinished());
        assertEquals(0.0, player.getWpm(), 0.001);
        assertEquals(0.0, player.getAccuracy(), 0.001);
        assertEquals(0, player.getTimeMs());
    }

    @Test
    void changesReadyAndPlayingState() {
        Player player = new Player("Nina");
        player.setReady(true);
        player.setPlaying(true);
        assertTrue(player.isReady());
        assertTrue(player.isPlaying());
    }

    @Test
    void finishesPlayerWithResult() {
        Player player = new Player("Manon");
        player.finish(72.5, 96.2, 2450);
        assertTrue(player.isFinished());
        assertEquals(72.5, player.getWpm(), 0.001);
        assertEquals(96.2, player.getAccuracy(), 0.001);
        assertEquals(2450, player.getTimeMs());
    }

    @Test
    void resetsPlayer() {
        Player player = new Player("Leo");
        player.setReady(true);
        player.setPlaying(true);
        player.finish(50.0, 95.0, 2000);

        player.reset();

        assertFalse(player.isReady());
        assertFalse(player.isPlaying());
        assertFalse(player.isFinished());
        assertEquals(0.0, player.getWpm(), 0.001);
        assertEquals(0.0, player.getAccuracy(), 0.001);
        assertEquals(0, player.getTimeMs());
    }

    @Test
    void gameStartsInLobby() {
        Game game = new Game();
        assertEquals(Game.State.LOBBY, game.getState());
        assertNull(game.getText());
        assertTrue(game.getPlayers().isEmpty());
    }

    @Test
    void changesGameState() {
        Game game = new Game();
        game.setState(Game.State.COUNTDOWN);
        assertEquals(Game.State.COUNTDOWN, game.getState());
    }

    @Test
    void addsPlayer() {
        Game game = new Game();
        Player player = new Player("Elias");
        assertTrue(game.addPlayer(player, 4));
        assertEquals(1, game.getPlayers().size());
        assertSame(player, game.getPlayers().get(0));
    }

    @Test
    void refusesDuplicatePlayerName() {
        Game game = new Game();
        assertTrue(game.addPlayer(new Player("Emma"), 4));
        assertFalse(game.addPlayer(new Player("Emma"), 4));
    }

    @Test
    void refusesPlayerWhenGameIsFull() {
        Game game = new Game();
        assertTrue(game.addPlayer(new Player("Nina"), 1));
        assertFalse(game.addPlayer(new Player("Ines"), 1));
    }

    @Test
    void refusesPlayerWhenMaximumIsZero() {
        Game game = new Game();
        assertFalse(game.addPlayer(new Player("Zoé"), 0));
    }

    @Test
    void returnsDefensiveCopyOfPlayers() {
        Game game = new Game();
        game.addPlayer(new Player("Arthur"), 4);
        List<Player> copy = game.getPlayers();
        copy.clear();
        assertEquals(1, game.getPlayers().size());
    }

    @Test
    void removesPlayer() {
        Game game = new Game();
        Player player = new Player("Nathan");
        game.addPlayer(player, 4);
        game.removePlayer(player);
        assertTrue(game.getPlayers().isEmpty());
    }

    @Test
    void hasReadyIsFalseWithoutReadyPlayer() {
        Game game = new Game();
        game.addPlayer(new Player("Lina"), 4);
        assertFalse(game.hasReady());
    }

    @Test
    void hasReadyIsTrueWithOneReadyPlayer() {
        Game game = new Game();
        Player player = new Player("Gabriel");
        game.addPlayer(player, 4);
        player.setReady(true);
        assertTrue(game.hasReady());
    }

    @Test
    void allReadyIsFalseWhenGameIsEmpty() {
        Game game = new Game();
        assertFalse(game.allReady());
    }

    @Test
    void allReadyIsFalseWhenOnlySomePlayersAreReady() {
        Game game = new Game();
        Player playerOne = new Player("Tom");
        Player playerTwo = new Player("Leo");
        game.addPlayer(playerOne, 4);
        game.addPlayer(playerTwo, 4);
        playerOne.setReady(true);
        assertFalse(game.allReady());
    }

    @Test
    void detectsWhenAllPlayersAreReady() {
        Game game = new Game();
        Player playerOne = new Player("Nora");
        Player playerTwo = new Player("Lea");
        game.addPlayer(playerOne, 4);
        game.addPlayer(playerTwo, 4);
        playerOne.setReady(true);
        playerTwo.setReady(true);
        assertTrue(game.allReady());
    }

    @Test
    void startStoresTextAndChangesState() {
        Game game = new Game();
        Text text = new Text("hello");
        game.start(text);
        assertSame(text, game.getText());
        assertEquals(Game.State.RUNNING, game.getState());
    }

    @Test
    void startsOnlyReadyPlayers() {
        Game game = new Game();
        Player readyPlayer = new Player("Antoine");
        Player waitingPlayer = new Player("Lucas");
        game.addPlayer(readyPlayer, 4);
        game.addPlayer(waitingPlayer, 4);
        readyPlayer.setReady(true);

        game.start(new Text("hello"));

        assertTrue(readyPlayer.isPlaying());
        assertFalse(waitingPlayer.isPlaying());
    }

    @Test
    void refusesSubmitWhenGameIsNotRunning() {
        Game game = new Game();
        Player player = new Player("Lea");
        game.addPlayer(player, 4);
        player.setReady(true);
        assertFalse(game.submit(player, "hello"));
    }

    @Test
    void refusesSubmitFromPlayerWhoIsNotPlaying() {
        Game game = new Game();
        Player player = new Player("Antoine");
        game.addPlayer(player, 4);
        game.start(new Text("hello"));
        assertFalse(game.submit(player, "hello"));
    }

    @Test
    void acceptsSubmitFromPlayingPlayer() {
        Game game = new Game();
        Player player = new Player("Paul");
        game.addPlayer(player, 4);
        player.setReady(true);
        game.start(new Text("hello"));

        assertTrue(game.submit(player, "hello"));
        assertTrue(player.isFinished());
        assertEquals(100.0, player.getAccuracy(), 0.001);
    }

    @Test
    void refusesSecondSubmitFromFinishedPlayer() {
        Game game = new Game();
        Player player = new Player("Raphael");
        game.addPlayer(player, 4);
        player.setReady(true);
        game.start(new Text("hello"));
        assertTrue(game.submit(player, "hello"));
        assertFalse(game.submit(player, "hello"));
    }

    @Test
    void roundIsNotOverWhilePlayingPlayerHasNotFinished() {
        Game game = new Game();
        Player player = new Player("Nathan");
        game.addPlayer(player, 4);
        player.setReady(true);
        game.start(new Text("hello"));
        assertFalse(game.roundOver());
    }

    @Test
    void detectsEndOfRoundAfterAllPlayingPlayersFinish() {
        Game game = new Game();
        Player player = new Player("Victor");
        game.addPlayer(player, 4);
        player.setReady(true);
        game.start(new Text("hello"));
        game.submit(player, "hello");
        assertTrue(game.roundOver());
    }

    @Test
    void ignoresNonPlayingPlayersWhenCheckingRoundEnd() {
        Game game = new Game();
        Player playing = new Player("Victor");
        Player waiting = new Player("Gabriel");
        game.addPlayer(playing, 4);
        game.addPlayer(waiting, 4);
        playing.setReady(true);
        game.start(new Text("hello"));
        game.submit(playing, "hello");
        assertTrue(game.roundOver());
    }

    @Test
    void scoreboardOrdersPlayersByWordsPerMinute() {
        Game game = new Game();
        Player fast = new Player("Maxime");
        Player slow = new Player("Nolan");
        game.addPlayer(fast, 4);
        game.addPlayer(slow, 4);
        fast.setReady(true);
        slow.setReady(true);
        game.start(new Text("hello"));

        assertTrue(game.submit(slow, "xxxxx"));
        assertTrue(game.submit(fast, "hello"));

        List<Player> board = game.scoreboard();
        assertEquals("Maxime", board.get(0).getName());
        assertEquals("Nolan", board.get(1).getName());
    }

    @Test
    void resetReturnsGameToLobbyAndKeepsPlayers() {
        Game game = new Game();
        Player player = new Player("Antoine");
        game.addPlayer(player, 4);
        player.setReady(true);
        game.start(new Text("hello"));
        game.submit(player, "hello");

        game.reset();

        assertEquals(Game.State.LOBBY, game.getState());
        assertNull(game.getText());
        assertEquals(1, game.getPlayers().size());
        assertFalse(player.isReady());
        assertFalse(player.isPlaying());
        assertFalse(player.isFinished());
        assertTrue(game.scoreboard().isEmpty());
    }

    @Test
    void ioHelperSendsSerializedMessage() throws Exception {
        try (SocketPair pair = new SocketPair(); IOHelper io = new IOHelper(pair.serverSide)) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(pair.clientSide.getInputStream(), StandardCharsets.UTF_8));
            io.send(Message.of(Message.Type.JOIN, "Lucie"));
            assertEquals("JOIN Lucie", reader.readLine());
        }
    }

    @Test
    void ioHelperReceivesAndParsesMessage() throws Exception {
        try (SocketPair pair = new SocketPair(); IOHelper io = new IOHelper(pair.serverSide)) {
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(pair.clientSide.getOutputStream(), StandardCharsets.UTF_8), true);
            writer.println("READY");
            Message message = io.receive();
            assertEquals(Message.Type.READY, message.type());
            assertEquals("", message.payload());
        }
    }

    @Test
    void ioHelperReturnsNullWhenPeerClosesConnection() throws Exception {
        try (SocketPair pair = new SocketPair(); IOHelper io = new IOHelper(pair.serverSide)) {
            pair.clientSide.close();
            assertNull(io.receive());
        }
    }

    @Test
    void ioHelperPropagatesInvalidMessage() throws Exception {
        try (SocketPair pair = new SocketPair(); IOHelper io = new IOHelper(pair.serverSide)) {
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(pair.clientSide.getOutputStream(), StandardCharsets.UTF_8), true);
            writer.println("UNKNOWN");
            assertThrows(IllegalArgumentException.class, io::receive);
        }
    }

    @Test
    void ioHelperCloseClosesSocket() throws Exception {
        SocketPair pair = new SocketPair();
        IOHelper io = new IOHelper(pair.serverSide);
        assertFalse(io.isClosed());
        io.close();
        assertTrue(io.isClosed());
        pair.close();
    }

    @Test
    void formatsResultMessage() {
        Message message = ServerGame.resultMessage(60.0, 98.5, 2500);
        assertEquals("RESULT WPM : 60.0 Accuracy : 98.5% Time(second) : 2.5", message.serialize());
    }

    @Test
    void serverGameJoinSendsOkAndPlayersList() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            assertTrue(game.join(fixture.handler, new Player("Alice")));
            assertEquals(Message.Type.OK, fixture.handler.messages.get(0).type());
            assertEquals("PLAYERS Alice:0", fixture.handler.messages.get(1).serialize());
        }
    }

    @Test
    void serverGameRefusesDuplicateName() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture first = new HandlerFixture(game);
             HandlerFixture second = new HandlerFixture(game)) {
            assertTrue(game.join(first.handler, new Player("Sarah")));
            assertFalse(game.join(second.handler, new Player("Sarah")));
        }
    }

    @Test
    void serverGameRefusesPlayerWhenFull() throws Exception {
        ServerGame game = new ServerGame(1, 3);
        try (HandlerFixture first = new HandlerFixture(game);
             HandlerFixture second = new HandlerFixture(game)) {
            assertTrue(game.join(first.handler, new Player("Tom")));
            assertFalse(game.join(second.handler, new Player("Lina")));
        }
    }

    @Test
    void unjoinedHandlerCanTrain() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            assertTrue(game.canTrain(fixture.handler));
        }
    }

    @Test
    void joinedWaitingPlayerCanTrain() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.join(fixture.handler, new Player("Enzo"));
            assertTrue(game.canTrain(fixture.handler));
        }
    }

    @Test
    void readyWithoutJoinReturnsError() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.ready(fixture.handler);
            assertEquals("ERROR join first", fixture.handler.lastMessage().serialize());
        }
    }

    @Test
    void submitWithoutJoinReturnsError() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.submit(fixture.handler, "hello");
            assertEquals("ERROR nothing to submit", fixture.handler.lastMessage().serialize());
        }
    }

    @Test
    void leavingWithoutJoinDoesNothing() throws Exception {
        ServerGame game = new ServerGame(4, 3);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.leave(fixture.handler);
            assertTrue(fixture.handler.messages.isEmpty());
        }
    }

    @Test
    void leavingPlayerFreesItsName() throws Exception {
        ServerGame game = new ServerGame(1, 3);
        try (HandlerFixture first = new HandlerFixture(game);
             HandlerFixture second = new HandlerFixture(game)) {
            assertTrue(game.join(first.handler, new Player("Arthur")));
            game.leave(first.handler);
            assertTrue(game.join(second.handler, new Player("Arthur")));
        }
    }

    @Test
    void zeroCountdownStartsRoundForReadyPlayer() throws Exception {
        ServerGame game = new ServerGame(1, 0);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.join(fixture.handler, new Player("Raphael"));
            fixture.handler.messages.clear();

            game.ready(fixture.handler);

            assertTrue(waitForType(fixture.handler, Message.Type.START, 1000));
            assertFalse(game.canTrain(fixture.handler));
        }
    }

    @Test
    void readyDuringRunningRoundReturnsError() throws Exception {
        ServerGame game = new ServerGame(1, 0);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.join(fixture.handler, new Player("Lucas"));
            game.ready(fixture.handler);
            assertTrue(waitForType(fixture.handler, Message.Type.START, 1000));

            game.ready(fixture.handler);

            assertEquals("ERROR round in progress", fixture.handler.lastMessage().serialize());
        }
    }

    @Test
    void validSubmitSendsResultAndEndsSinglePlayerRound() throws Exception {
        ServerGame game = new ServerGame(1, 0);
        try (HandlerFixture fixture = new HandlerFixture(game)) {
            game.join(fixture.handler, new Player("Lina"));
            game.ready(fixture.handler);
            assertTrue(waitForType(fixture.handler, Message.Type.START, 1000));
            Message start = fixture.handler.firstOfType(Message.Type.START);

            game.submit(fixture.handler, start.payload());

            assertTrue(waitForType(fixture.handler, Message.Type.RESULT, 1000));
            assertTrue(waitForType(fixture.handler, Message.Type.END, 1000));
            assertTrue(fixture.handler.messages.stream().anyMatch(m -> m.type() == Message.Type.PLAYERS));
        }
    }

    private static boolean waitForType(RecordingHandler handler, Message.Type type, long timeoutMs) throws InterruptedException {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            if (handler.messages.stream().anyMatch(message -> message.type() == type)) {
                return true;
            }
            Thread.sleep(5);
        }
        return false;
    }

    private static class SocketPair implements AutoCloseable {
        final Socket clientSide;
        final Socket serverSide;

        SocketPair() throws Exception {
            try (ServerSocket listener = new ServerSocket(0)) {
                clientSide = new Socket("127.0.0.1", listener.getLocalPort());
                serverSide = listener.accept();
            }
        }

        @Override
        public void close() throws Exception {
            if (!clientSide.isClosed()) {
                clientSide.close();
            }
            if (!serverSide.isClosed()) {
                serverSide.close();
            }
        }
    }

    private static class HandlerFixture implements AutoCloseable {
        final SocketPair pair;
        final RecordingHandler handler;

        HandlerFixture(ServerGame game) throws Exception {
            pair = new SocketPair();
            handler = new RecordingHandler(pair.serverSide, game);
        }

        @Override
        public void close() throws Exception {
            pair.close();
        }
    }

    private static class RecordingHandler extends ServerHandler {
        final List<Message> messages = new CopyOnWriteArrayList<>();

        RecordingHandler(Socket socket, ServerGame game) throws Exception {
            super(socket, game);
        }

        @Override
        public void send(Message message) {
            messages.add(message);
        }

        Message lastMessage() {
            return messages.get(messages.size() - 1);
        }

        Message firstOfType(Message.Type type) {
            return messages.stream()
                    .filter(message -> message.type() == type)
                    .findFirst()
                    .orElseThrow();
        }
    }
}
