// ==================== ChatServer.java ====================
package server;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServer {
    private static final int PORT = 1234;
    static final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Server is running on port " + PORT);

        while (true) {
            Socket socket = serverSocket.accept();
            new ClientHandler(socket).start();
        }
    }

    static Set<String> getConnectedUsers() {
        return clients.keySet();
    }

    static void broadcastUserList() {
        String userList = "USERS:" + String.join(",", getConnectedUsers());
        System.out.println("Broadcasting user list: "+ userList);
        for (ClientHandler ch : clients.values()) {
            ch.send(userList);
        }
    }
}

// ==================== ClientHandler.java ====================
class ClientHandler extends Thread {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            
            username = in.readLine();
            System.out.println("New client connected: " + username);
            if (username == null || username.isEmpty()) return;

            ChatServer.clients.put(username, this);
            ChatServer.broadcastUserList();

            // Send chat history if exists
            File historyFile = new File(username + ".txt");
            if (historyFile.exists()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(historyFile))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        send(line);
                    }
                }
            }

            String input;
            while ((input = in.readLine()) != null) {
                if (input.startsWith("TO:")) {
                    String[] parts = input.split(":", 3);
                    String recipient = parts[1];
                    String message = parts[2];
                    long timestamp = System.currentTimeMillis();

                    String formattedMessage = "FROM|" + username + "|" + message + "|" + timestamp;

                    // Send to recipient
                    ClientHandler target = ChatServer.clients.get(recipient);
                    if (target != null) {
                        target.send(formattedMessage);
                        appendHistory(username, recipient, username, message, timestamp);
                        appendHistory(recipient, username, username, message, timestamp);
                    } else {
                        send("User not online");
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("❌ Error: " + e.getMessage());
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
            if (username != null) ChatServer.clients.remove(username);
            ChatServer.broadcastUserList();
        }
    }

    void send(String msg) {
        out.println(msg);
    }

    void appendHistory(String user, String partner, String sender, String text, long timestamp) {
        String formatted = "FROM|" + sender + "|" + text + "|" + timestamp;
        try (PrintWriter writer = new PrintWriter(new FileWriter(user + ".txt", true))) {
            writer.println(formatted);
        } catch (IOException ignored) {}
    }
}
