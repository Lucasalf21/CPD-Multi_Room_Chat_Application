package server;

import common.User;

import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

public class UserManager {
    private final Map<String, User> users = new HashMap<>();
    private final File userFile = new File("users.txt");
    private final ReentrantLock lock = new ReentrantLock();

    public UserManager() {
        loadUsers();
    }

    private void loadUsers() {
        if (!userFile.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(userFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(" ");
                if (parts.length == 2) {
                    users.put(parts[0], new User(parts[0], parts[1]));
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load users: " + e.getMessage());
        }
    }

    private void saveUser(User user) {
        try (FileWriter writer = new FileWriter(userFile, true)) {
            writer.write(user.username() + " " + user.password() + "\n");
        } catch (IOException e) {
            System.err.println("Failed to save user: " + e.getMessage());
        }
    }

    public Map.Entry<Boolean, String> register(String username, String password) {
        lock.lock();
        try {
            if (username.equals("Bot")){
                return Map.entry(false, "The name 'Bot' is reserved. Please choose another.");
            }
            if (users.containsKey(username)){ 
                return Map.entry(false, "Username already taken.");
            }
            User user = new User(username, password);
            users.put(username, user);
            saveUser(user);
            return Map.entry(true, "Registration successful. Please LOGIN.");
        } finally {
            lock.unlock();
        }
    }

    public boolean authenticate(String username, String password) {
        lock.lock();
        try {
            User user = users.get(username);
            return user != null && user.password().equals(password);
        } finally {
            lock.unlock();
        }
    }
}
