# Project Overview

This is a Java-based multi-room chat application developed for the CPD 24/25 course. It features user registration and authentication, fault-tolerant sessions through the use of reconnection tokens, and AI integration in rooms through the use of local LLM integration (via Ollama).

# Requirements

- Java SE 21 or newer
- Unix-like shell
- [Ollama](https://ollama.com) installed
- `llama3`

# How to run

## Compile and start the server
```bash
./run_server.sh
```

## Launch a client
```bash
./run_client.sh [host]
```
- `host` is the IP address of the server (e.g., `192.168.1.42`).  
- If omitted, it defaults to `localhost`.
- Use it when connecting to a remote machine on your local network.

# Command List

## On login
- `REGISTER <username> <password>` - Register a new user
- `LOGIN <username> <password>` - Log in with an existing user
- `TOKEN <session_token>` - Resume previous session

## After logging in
- `HELP` - List all available commands
- `LIST` - List all available rooms
- `JOIN <room>` - Join or create a room
- `JOIN AI_<room> <prompt>` - Create an AI room with a custom prompt
- `JOIN AI_<room>` - Create an AI room with the default prompt or enter an existing AI room
- `LEAVE` - Leave the current room
- `QUIT` - Disconnect from the server

# AI Rooms

Rooms that start with `AI_` are powered by a local LLM, in this case Ollama with the `llama3` model. Each message sent in the room triggers a bot response using the conversation's full history.

In order to properly run these rooms, the computer acting as the server needs to have [Ollama](https://ollama.com) with the `llama3` model installed, which can be done by running `ollama pull llama3`

Example:
```bash
JOIN AI_doodle Speak like a Victorian child
```

When the prompt is omitted, the default promt sent to the LLM is `You are a helpful assistant participating in a group conversation. Reply concisely based on the message history.`

# Fault Tolerance

After login, the server sends a session token:
```
SESSION_TOKEN a3546de1-5e1d-4f5b-b2c1-b98d8fcd775d
```

If a client disconnects, it can quickly reconnect using:
```bash
TOKEN a3546de1-5e1d-4f5b-b2c1-b98d8fcd775d
```

Which will restore its session, username, and rooms without the need to authenticate again.

# Authors
- Lucas Alfonsi (up202207410)
- Rodrigo Tsou (up202208354)