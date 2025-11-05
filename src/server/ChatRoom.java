package server;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public class ChatRoom {
    private final String name;
    private final List<PrintWriter> clients = new ArrayList<>();
    private final ReentrantLock lock = new ReentrantLock();

    public ChatRoom(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void addClient(PrintWriter out, String username) {
        lock.lock();
        try {
            clients.add(out);
            broadcast("[" + username + " enters the room]");
        } finally {
            lock.unlock();
        }
    }

    public void removeClient(PrintWriter out, String username) {
        lock.lock();
        try {
            clients.remove(out);
            broadcast("[" + username + " leaves the room]");
        } finally {
            lock.unlock();
        }
    }

    public void broadcast(String message) {
        lock.lock();
        try {
            for (PrintWriter client : clients) {
                client.println(message);
            }
        } finally {
            lock.unlock();
        }
    }

    public int getClientCount() {
        lock.lock();
        try {
            return clients.size();
        } finally {
            lock.unlock();
        }
    }
}
