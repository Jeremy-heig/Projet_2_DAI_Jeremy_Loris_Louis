# TypingRace application protocol
 
## 1. Overview
 
TypingRace is a multiplayer typing game. Several players connect to one server, each with a name. When every player is ready, the server counts down and sends the same text to all players. Each player types it as fast as possible and submits what they typed. When all players have finished, the server sends the results.
 
A player can also practise alone with the `TRAINING` command: the result is sent to this player only, without any ranking.
 
The protocol is a text protocol between one server and several clients. The client sends commands; the server sends responses and notifications (messages that are not an answer to a command, such as `COUNTDOWN`).
 
## 2. Transport protocol
 
The protocol uses TCP.
 
Justification:
- A race needs every message to arrive, in order (`START` before `SUBMIT`, `END` before `RESULT`). TCP guarantees this, UDP does not.
- The server must know when a player disconnects. TCP gives one connection per player, so a closed connection is detected immediately.
- The traffic is low, so the overhead of TCP is not a problem.
## 3. Port and encoding
 
| Item | Value |
|---|---|
| Default port | `1234` (TCP) |
| Encoding | UTF-8 |
 
The server listens on port 1234 by default and the client connects to this port by default. Both can be changed with the `-p` option.
 
## 4. Message format and framing
 
- Every message is one line of text.
- A message ends with a line feed (`\n`). A message therefore cannot contain a line feed.
- A message is a keyword in upper case, optionally followed by a space and a payload. Keywords are case sensitive. The client REPL accepts lower case from the user and converts it before sending.
- The payload is either a list of parameters separated by single spaces, or a free text that runs until the end of the line (for `SUBMIT`, `START` and `ERROR`).
```
<KEYWORD>[ <payload>]\n
```
 
## 5. Messages
 
### 5.1 Messages sent by the client
 
| Message | Syntax | Description |
|---|---|---|
| `JOIN` | `JOIN <name>` | Joins the game with the player name `<name>`. It is sent automatically by the client right after the connection, with the name given by the user (`-n`): it is not a command of the REPL. The name must be 1 to 16 characters long (letters, digits, `-` or `_`). |
| `HELP` | `HELP` | Asks for the list of commands. |
| `READY` | `READY` | Tells the server the player is ready to start. |
| `TRAINING` | `TRAINING` | Starts a solo session, without ranking. |
| `SUBMIT` | `SUBMIT <typed text>` | Sends the text typed by the player. The text may contain spaces. The server measures the elapsed time itself, since it sent `START`, and computes the speed (words per minute) and the accuracy. |
| `QUIT` | `QUIT` | Closes the session. The server does not answer: it closes the connection. |
 
### 5.2 Messages sent by the server
 
| Message | Syntax | Description |
|---|---|---|
| `OK` | `OK [<text>]` | The message was accepted. The optional text gives details. |
| `ERROR` | `ERROR <message>` | The message was refused. The message is one of the texts in section 6. |
| `HELP` | `HELP <text>` | List of the commands available. |
| `PLAYERS` | `PLAYERS <name1> [<name2> ...]` | Names of the players in the game. |
| `COUNTDOWN` | `COUNTDOWN <n>` | Seconds left before the start. It counts down from the server countdown value (3 by default) to 1. |
| `START` | `START <text>` | The race (or the training) starts. `<text>` is the text to type. |
| `END` | `END` | All players have finished (or left): the race is over. |
| `RESULT` | `RESULT <wpm> <accuracy> <time_ms>` | Result of the player: speed in words per minute, accuracy and time in milliseconds. |
 
### 5.3 Responses to each client message
 
| Client message | Responses |
|---|---|
| (connection opened) | `OK connected to <host>:<port>`, then `HELP <text>` |
| `JOIN <name>` | `OK`, then `PLAYERS ...`. Or `ERROR invalid name`, `ERROR already joined`, `ERROR name taken or server full`. |
| `HELP` | `HELP <text>` |
| `READY` | `OK`, or `ERROR finish training first` during a training. When the last player is ready, the server sends `COUNTDOWN`, then `START <text>` to all players. |
| `TRAINING` | `START <text>`, or `ERROR training unavailable`. |
| `SUBMIT <typed text>` | During a training: `RESULT ...` immediately. During a race: nothing until all players have submitted, then `END` and `RESULT ...` to all of them. |
| `QUIT` | No answer, the server closes the connection. |
| line that is not a valid message | `ERROR invalid message` |
| valid keyword that a client cannot send (`OK`, `ERROR`, `PLAYERS`, `COUNTDOWN`, `START`, `END`, `RESULT`) | `ERROR unexpected message` |
 
## 6. Errors
 
Errors have no number: an error is the keyword `ERROR` followed by a text. The texts below are part of the protocol and are sent exactly as written.
 
| Message | Meaning |
|---|---|
| `ERROR invalid message` | The line is not a valid message (unknown keyword or wrong syntax). |
| `ERROR unexpected message` | The keyword exists but only the server may send it. |
| `ERROR invalid name` | The name is empty, longer than 16 characters, or contains forbidden characters. |
| `ERROR already joined` | `JOIN` sent by a player who already joined. |
| `ERROR name taken or server full` | Another player uses this name, or the server has reached its maximum number of players (`-m`). |
| `ERROR finish training first` | `READY` sent during a training. |
| `ERROR training unavailable` | `TRAINING` sent during a training, or when the player cannot train now. |
| TODO: add the errors sent by `ServerGame` | For example `READY` or `SUBMIT` sent at the wrong time. |
 
- **Unknown or malformed message:** the server answers `ERROR invalid message` and keeps the connection open.
- **Message sent at the wrong time:** the server answers with the matching `ERROR` and keeps the connection open.
- **Refused `JOIN`:** the connection stays open, the client can send another `JOIN`.
## 7. States of a session
 
| State | Entered when | Messages allowed from the client |
|---|---|---|
| `CONNECTED` | The TCP connection is opened | `JOIN`, `HELP`, `QUIT` |
| `JOINED` | `JOIN` accepted | `HELP`, `READY`, `TRAINING`, `QUIT` |
| `READY` | `READY` accepted | `HELP`, `QUIT` |
| `PLAYING` | `START` sent after the countdown | `SUBMIT`, `QUIT` |
| `FINISHED` | `SUBMIT` sent in a race | `HELP`, `QUIT` |
| `TRAINING` | `TRAINING` accepted | `SUBMIT`, `QUIT` |
 
After `RESULT`, the player goes back to the `JOINED` state and can send `READY` again for a new race. A player who disconnects during a race is removed from it, and the server does not wait for its `SUBMIT`.
 
```mermaid
stateDiagram-v2
    [*] --> CONNECTED
    CONNECTED --> JOINED: JOIN accepted
    JOINED --> READY: READY
    JOINED --> TRAINING: TRAINING
    TRAINING --> JOINED: SUBMIT and RESULT
    READY --> PLAYING: START
    PLAYING --> FINISHED: SUBMIT
    FINISHED --> JOINED: RESULT
    JOINED --> [*]: QUIT
```
 
## 8. Examples
 
### 8.1 Successful communication: a race with two players
 
```mermaid
sequenceDiagram
    participant A as Client Alice
    participant S as Server
    participant B as Client Bob
 
    A->>S: TCP connection
    S-->>A: OK connected to localhost:1234
    S-->>A: HELP commands list
    A->>S: JOIN alice
    S-->>A: OK
    S-->>A: PLAYERS alice
 
    B->>S: TCP connection
    S-->>B: OK connected to localhost:1234
    S-->>B: HELP commands list
    B->>S: JOIN bob
    S-->>B: OK
    S-->>B: PLAYERS alice bob
 
    A->>S: READY
    S-->>A: OK
    B->>S: READY
    S-->>B: OK
 
    S-->>A: COUNTDOWN 3
    S-->>B: COUNTDOWN 3
    S-->>A: COUNTDOWN 2
    S-->>B: COUNTDOWN 2
    S-->>A: COUNTDOWN 1
    S-->>B: COUNTDOWN 1
    S-->>A: START the quick brown fox
    S-->>B: START the quick brown fox
 
    A->>S: SUBMIT the quick brown fox
    B->>S: SUBMIT the quick brown fix
 
    S-->>A: END
    S-->>B: END
    S-->>A: RESULT 48 100 12500
    S-->>B: RESULT 42 96 14200
 
    A->>S: QUIT
    Note over A,S: The server closes the connection
```
 
### 8.2 Unsuccessful communication: errors
 
```mermaid
sequenceDiagram
    participant A as Client Alice
    participant B as Client Bob
    participant S as Server
 
    A->>S: TCP connection
    S-->>A: OK connected to localhost:1234
    S-->>A: HELP commands list
    A->>S: JOIN alice
    S-->>A: OK
    S-->>A: PLAYERS alice
 
    A->>S: HELLO
    S-->>A: ERROR invalid message
 
    A->>S: OK
    S-->>A: ERROR unexpected message
 
    A->>S: JOIN alice2
    S-->>A: ERROR already joined
 
    A->>S: TRAINING
    S-->>A: START the quick brown fox
    A->>S: READY
    S-->>A: ERROR finish training first
 
    B->>S: TCP connection
    S-->>B: OK connected to localhost:1234
    S-->>B: HELP commands list
    B->>S: JOIN alice
    S-->>B: ERROR name taken or server full
    B->>S: JOIN bob
    S-->>B: OK
    S-->>B: PLAYERS alice bob
```
 
## 9. Implementation notes
 
- The server handles each client in its own session (`ServerHandler`). The list of players is shared between the sessions and protected against concurrent access.
- The protocol logic (parsing a line and producing the answer) is separated from the socket code, so it can be tested with JUnit without a network.
 