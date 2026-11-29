package ch.heigvd.protocol;

public record Message(Type type, String payload) {
    //peut etre que on pourra en retirer certains mais jpense que c les plus utiles
    public enum Type {
        JOIN, READY, TRAINING, SUBMIT, QUIT,
        OK, ERROR, PLAYERS, COUNTDOWN, START, RESULT, END
    }

    public static Message of(Type type) {
        return new Message(type, "");
    }

    public static Message of(Type type, String payload) {
        return new Message(type, payload == null ? "" : payload);
    }

    public static Message parse(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("empty message");
        }
        int i = line.indexOf(' ');
        String head = i < 0 ? line : line.substring(0, i);
        String body = i < 0 ? "" : line.substring(i + 1);
        return new Message(Type.valueOf(head.trim().toUpperCase()), body);
    }

    public String serialize() {
        return payload.isEmpty() ? type.name() : type.name() + " " + payload;
    }
}