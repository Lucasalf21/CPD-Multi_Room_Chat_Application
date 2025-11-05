package server;

import java.io.PrintWriter;

public class Session {
    public final String username;
    public ChatRoom room;
    public PrintWriter out;

    public Session(String username, ChatRoom room, PrintWriter out) {
        this.username = username;
        this.room = room;
        this.out = out;
    }
}
