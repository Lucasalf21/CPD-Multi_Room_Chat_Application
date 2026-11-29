# Multi-Room Chat Application

A Java client and server for terminal-based group chat. Multiple clients can join separate rooms, and a reconnecting client can resume its previous room membership with a session token.

**Team** · Lucas Alfonsi and Rodrigo Tsou.

## Key Features

- **Concurrent clients** use Java virtual threads. Locks protect shared room, user, and session state. [Server](src/server/ChatServer.java)
- **Resumable sessions** use a server-issued token to restore room membership after a disconnect.
- **Optional AI rooms** use a local Ollama model to answer based on room history. Room creators can supply a custom prompt. [AI room implementation](src/server/AIRoom.java)

## Run locally

Use JDK 21 or newer. From the repository root, start the server in one terminal and a client in another.

```bash
cd src
bash run_server.sh
```

```bash
cd src
bash run_client.sh
```

The default server port is `12345`. At the client prompt, use `REGISTER <username> <password>` or `LOGIN <username> <password>`, then `JOIN demo`. Join the same room from a second client to see messages delivered to both. Use test credentials in a local demo.

To try AI rooms, start Ollama on the server machine, pull `llama3` with `ollama pull llama3`, then enter `JOIN AI_demo` in the client. See the [full command reference](doc/README.md) for login, reconnection, and room commands.
