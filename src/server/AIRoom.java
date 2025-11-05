package server;

import common.Message;

import java.io.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class AIRoom extends ChatRoom {
    private final List<Message> history = new ArrayList<>();
    private final String prompt;
    private final ReentrantLock lock = new ReentrantLock();

    public AIRoom(String name, String prompt) {
        super(name);
        this.prompt = prompt;
    }

    @Override
    public void broadcast(String message) {
        super.broadcast(message);

        lock.lock();
        try {
            history.add(new Message("user", message));
        } finally {
            lock.unlock();
        }

        // Generate AI response in a separate virtual thread
        Thread.startVirtualThread(() -> {
            String response = queryLocalLLM();

            lock.lock();
            try {
                history.add(new Message("Bot", response));
            } finally {
                lock.unlock();
            }

            super.broadcast("Bot: " + response);
        });
    }

    private List<String> getFormattedHistory() {
        lock.lock();
        try {
            List<String> lines = new ArrayList<>();
            for (Message msg : history) {
                lines.add(msg.format());
            }
            return lines;
        } finally {
            lock.unlock();
        }
    }

    private String queryLocalLLM() {
        try {
            ProcessBuilder pb = new ProcessBuilder("ollama", "run", "llama3");
            Process process = pb.start();

            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

            writer.write(prompt + "\n\n");
            lock.lock();
            try {
                for (String line : getFormattedHistory()) {
                    writer.write(line + "\n");
                }
            } finally {
                lock.unlock();
            }

            writer.flush();
            writer.close();

            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line).append("\n");
            }

            process.waitFor();

            int exitCode = process.waitFor();
            if (exitCode != 0 || response.toString().trim().isEmpty()){
                return "(Bot error: failed to get response from LLM)";
            }

            return response.toString().trim();

        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            return "(Error generating AI response)";
        }
    }
}
