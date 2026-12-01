# TypingRace
 
TypingRace is a small online shell typing game where you have to write a sentence as fast as possible and with as few mistakes as possible. You can compete alone or against other players.

## Authors
 
- Loris Voce Torquemada
- Jeremy Bortone
- Louis Garcia

## Table of contents
 
- [Description](#description)
- [Protocol specification](#protocol-specification)
- [Dependencies](#dependencies)
- [Command line options](#command-line-options)
- [Using the REPL](#using-the-repl)
- [Build the Docker image](#build-the-docker-image)
- [Publish the image on GitHub Container Registry](#publish-the-image-on-github-container-registry)
- [Run with Docker](#run-with-docker)
- [Tests](#tests)
- [Sources and AI usage](#sources-and-ai-usage)

## Description
 
Several players connect to a server, each with a name. When everybody is ready, the server counts down and sends the same text to all players. Each player types it as fast as possible, and the server finally sends the ranking. A player can also practise alone with the `training` command.
 
 
## Protocol specification
 
The full application protocol (transport, port, messages, errors, diagrams) is described in [protocol.md](protocol.md).
 
## Dependencies
 
| Dependency | Version | Why we use it |
|---|---|---|
| Maven (Maven Wrapper `./mvnw`) | <3.9.11> | Build tool, produces the executable jar |
| picocli | <4.7.6> | Command line parsing |
| JUnit | <5.10.2> | Unit tests of the protocol logic |
 
 
## Command line options
 
The same jar starts the server (with `-s`) or the client (with `-n <name>`).
 
| Option | Used by | Default | Description |
|---|---|---|---|
| `-s`, `--server` | | off | Starts the server. Without it, a client is started |
| `-p`, `--port` | server and client | `1234` | Port the server listens on, or port the client connects to |
| `-H`, `--host` | client | `localhost` | Host of the server |
| `-n`, `--name` | client | none | Player name, sent to the server when the client connects |
| `-m`, `--max-players` | server | `8` | Maximum number of players |
| `-c`, `--countdown` | server | `3` | Countdown before the start, in seconds |
 
## Using the REPL
 
The client provides a **REPL (Read-Eval-Print Loop)**: you type commands and read the answers without leaving the application.

note : These command are for Linux/MacOS (bash) users , if you want to use these commands on Windows (Powershell) replace the / by `
 
| Command | Description |
|---|---|
| `help` | Displays the available commands |
| `ready` | Tells the server you are ready. The race starts when all players are ready |
| `training` | Plays alone, without ranking |
| `quit` | Quits the client |
 
Example:
 
```text
> help
Ready: puts you in the queue to play the game , you have to wait for other players to get ready !
Training: puts you in training mode where you can practise !
Quit: allows you to quit the Typing race app !
Help: command to explain the other commands (you are currently using it :))
> ready
OK
3...
2...
1...
<text to type>
```
 
## Build the Docker image
 
Requirements: Git and a JDK 21 (needed only to build).
 
```bash
git clone https://github.com/Jeremy-heig/Projet_2_DAI_Jeremy_Loris_Louis.git
cd Projet_2_DAI_Jeremy_Loris_Louis/projet_2_dai
./mvnw clean package
docker build -t ghcr.io/yriiix/typingrace:latest .
```
 
## Publish the image on GitHub Container Registry
 
1. Create a Personal Access Token (classic) on GitHub with the `write:packages` scope.
2. Log in and push:
```bash
echo <your-token> | docker login ghcr.io -u <github-username> --password-stdin
docker push ghcr.io/<github-username>/typingrace:latest
```
 
3. On GitHub, open your profile, then **Packages**, then `typingrace`, then **Package settings**, and set the visibility to **Public**.
## Run with Docker
 
The only requirement is **Docker**. The image is public, so there is nothing to clone or build. 

 
### 1. Create a network (once)
 
```bash
docker network create typingrace-net
```
 
### 2. Start the server
 
```bash
docker run  --rm \
  --name typingrace-server \
  --network typingrace-net \
  -p 1234:1234 \
  ghcr.io/yriiix/typingrace:latest -s
```
 
The server listens on port 1234 by default. With other options, for example port 5000, 4 players at most and a 5 second countdown:
 
```bash
docker run  --rm --name typingrace-server --network typingrace-net \
  -p 5000:5000 ghcr.io/yriiix/typingrace:latest -s -p 5000 -m 4 -c 5
```
 
### 3. Start a client
 
In a new terminal, for each player:
 
```bash
docker run -it --rm \
  --network typingrace-net \
  ghcr.io/yriiix/typingrace:latest -H typingrace-server -n <name>
```
 
Use `-p <port>` if the server does not use port 1234. `-it` is required for the interactive REPL.
 
### 4. Stop the server
 
```bash
docker stop typingrace-server
```
 
## Tests
 
```bash
./mvnw test
```
 
## Sources and AI usage
 
We mainly used the DAI course, but also used AI to understand the way to program some concepts (for the TCP part , for instance how to use a volatile variable)
We also used AI to format the Readme and for the tests.
 