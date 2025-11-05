package server;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class ChatServer {
    private static final int PORT = 12345;
    private static final Map<String, ChatRoom> rooms = new HashMap<>();
    private static final Map<String, Session> sessions = new HashMap<>();
    private static final ReentrantLock roomsLock = new ReentrantLock();
    private static final ReentrantLock sessionsLock = new ReentrantLock();
    private static final UserManager userManager = new UserManager();

    public static void main(String[] args) {
        System.out.println("Chat Server is starting on port " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress());
                Thread.startVirtualThread(() -> handleClient(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    private static void printRooms(PrintWriter out) {
        roomsLock.lock();
        try {
            if (rooms.isEmpty()) {
                out.println("No rooms available. Type 'JOIN <name>' to create a room or 'JOIN AI_<name> <prompt>' to create an AI room with a custom prompt.");
            } else {
                out.println("Available rooms:");
                for (Map.Entry<String, ChatRoom> entry : rooms.entrySet()) {
                    out.println(" - " + entry.getKey() + " (" + entry.getValue().getClientCount() + " online)");
                }
            }
        } finally {
            roomsLock.unlock();
        }
    }

    private static void printHelpMenu(PrintWriter out) {
        out.println("""
                ------------------------------------ COMMAND LIST ------------------------------------
                HELP - List all available commands
                LIST - List all available rooms
                JOIN <name> - Join or create a room
                JOIN AI_<name> <prompt> - Create an AI room with a custom prompt
                JOIN AI_<name> - Create an AI room with the default prompt or enter an existing room
                LEAVE - Leave the current room
                QUIT - Disconnect from the server
                REGISTER <username> <password> - Register a new user
                LOGIN <username> <password> - Log in with an existing user
                TOKEN <session_token> - Resume previous session
                --------------------------------------------------------------------------------------""");
    }

    private static void handleClient(Socket clientSocket) {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)
        ) {
            out.println("Welcome! Please LOGIN, REGISTER or use TOKEN <token>.");

            String username = null;
            ChatRoom currentRoom = null;
            String activeToken = null;

            while (true) {
                String line = in.readLine();
                if (line == null) return;

                if (line.trim().equals("QUIT")){
                    out.println("Goodbye!");
                    return;
                }

                String[] parts = line.trim().split(" ", 3);
                if (parts.length < 2) {
                    out.println("Invalid command. Use: LOGIN <username> <password>, REGISTER <username> <password>, or TOKEN <token>");
                    continue;
                }

                String cmd = parts[0];

                if (cmd.equals("TOKEN")) {
                    String token = parts[1];
                    sessionsLock.lock();
                    try {
                        Session session = sessions.get(token);
                        if (session != null) {
                            username = session.username;
                            currentRoom = session.room;
                            session.out = out;
                            activeToken = token;

                            if (currentRoom != null) {
                                currentRoom.addClient(out, username);
                                out.println("Reconnected to room: " + currentRoom.getName());
                                out.println("Type 'LEAVE' to exit the room or 'QUIT' to disconnect.");
                            } else {
                                printRooms(out);
                                out.println("Type 'HELP' to see a list of available commands");
                            }
                            break;
                        } else {
                            out.println("Invalid or expired token.");
                        }
                    } finally {
                        sessionsLock.unlock();
                    }
                } else if (cmd.equals("REGISTER") && parts.length == 3) {
                    Map.Entry<Boolean, String> result = userManager.register(parts[1], parts[2]);
                    out.println(result.getValue());
                } else if (cmd.equals("LOGIN") && parts.length == 3) {
                    String attemptedUser = parts[1];
                    String password = parts[2];

                    if (!userManager.authenticate(attemptedUser, password)) {
                        out.println("Invalid username or password.");
                    } else {
                        sessionsLock.lock();
                        try {
                            boolean alreadyLoggedIn = sessions.values().stream()
                                .anyMatch(session -> session.username.equals(attemptedUser));

                            if (alreadyLoggedIn) {
                                out.println("This user is already logged in from another client.");
                            } else {
                                username = attemptedUser;
                                activeToken = UUID.randomUUID().toString();
                                sessions.put(activeToken, new Session(username, null, out));
                                out.println("Login successful. Welcome, " + username + "!");
                                out.println("SESSION_TOKEN " + activeToken);
                                printRooms(out);
                                out.println("Type 'HELP' to see a list of available commands");

                                break;
                            }
                        } finally {
                            sessionsLock.unlock();
                        }
                    }
                }
 else if (cmd.equals("REGISTER") || cmd.equals("LOGIN")) {
                    out.println("Usage: " + cmd + " <username> <password>");
                } else {
                    out.println("Unknown command. Use: LOGIN, REGISTER or TOKEN");
                }
            }

            boolean alreadyRemoved = false;
            while (true) {
                String line = in.readLine();
                if (line == null) break;

                if (currentRoom == null) {
                    if (line.equals("HELP")) {
                        printHelpMenu(out);
                    } else if (line.equals("LIST")) {
                        printRooms(out);
                    } else if (line.startsWith("JOIN ")) {
                        String[] joinParts = line.substring(5).trim().split(" ", 2);
                        String roomName = joinParts[0];
                        String prompt = joinParts.length > 1 ? joinParts[1].trim() : null;

                        roomsLock.lock();
                        try {
                            currentRoom = rooms.computeIfAbsent(roomName, name -> {
                                if (name.startsWith("AI_")) {
                                    String p = (prompt != null && !prompt.isBlank()) ? prompt : "You are a helpful assistant participating in a group conversation. Reply concisely based on the message history.";
                                    return new AIRoom(name, p);
                                } else {
                                    return new ChatRoom(name);
                                }
                            });
                        } finally {
                            roomsLock.unlock();
                        }

                        currentRoom.addClient(out, username);
                        out.println("Joined room: " + roomName);
                        out.println("Type 'LEAVE' to exit the room or 'QUIT' to disconnect.");

                        sessionsLock.lock();
                        try {
                            Session session = sessions.get(activeToken);
                            if (session != null) session.room = currentRoom;
                        } finally {
                            sessionsLock.unlock();
                        }
                    } else if (line.equals("LEAVE")) {
                        out.println("You are not in any room.");
                    } else if (line.equals("QUIT")) {
                        out.println("Goodbye!");
                        break;
                    } else {
                        out.println("Unknown command. Must be one of: LIST, JOIN <room>, QUIT, HELP");
                    }
                } else {
                    if (line.equals("LEAVE")) {
                        currentRoom.removeClient(out, username);
                        out.println("You left the room.");
                        currentRoom = null;
                        alreadyRemoved = true;
                        sessionsLock.lock();
                        try {
                            Session session = sessions.get(activeToken);
                            if (session != null) session.room = null;
                        } finally {
                            sessionsLock.unlock();
                        }
                    } else if (line.equals("QUIT")) {
                        currentRoom.removeClient(out, username);
                        out.println("Goodbye!");
                        alreadyRemoved = true;
                        break;
                    } else {
                        currentRoom.broadcast(username + ": " + line);
                    }
                }
            }

            if (!alreadyRemoved && currentRoom != null) {
                currentRoom.removeClient(out, username);
            }

        } catch (IOException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}
