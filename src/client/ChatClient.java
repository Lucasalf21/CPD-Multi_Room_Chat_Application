package client;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ChatClient {
    private static final String HOST = System.getProperty("client.host", "localhost");
    private static final int PORT = 12345;

    public static void main(String[] args) {
        try (
                Socket socket = new Socket(HOST, PORT);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                Scanner scanner = new Scanner(System.in)
        ) {
            System.out.println("Connected to the server!");

            Thread listenerThread = new Thread(() -> {
                try {
                    String fromServer;
                    while ((fromServer = in.readLine()) != null) {
                        System.out.println(fromServer);
                    }
                } catch (IOException e) {
                    System.out.println("Connection closed by server.");
                }
            });

            listenerThread.start();

            while (true) {
                String message = scanner.nextLine();
                out.println(message);

                if (message.equalsIgnoreCase("QUIT")) {
                    System.out.println("Disconnecting...");
                    break;
                }
            }

            // Cleanup
            try {
                socket.close();
            } catch (IOException ignored) {}
            listenerThread.interrupt();  // optionally stop the listening thread if still running

            System.out.println("Disconnected.");

        } catch (IOException e) {
            System.err.println("Client error: " + e.getMessage());
        }
    }
}
