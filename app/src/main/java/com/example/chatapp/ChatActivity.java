package com.example.chatapp;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.*;
import java.net.Socket;
import java.util.ArrayList;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private MessageAdapter messageAdapter;
    private ArrayList<Message> messageList;

    private EditText messageInput;
    private ImageButton sendButton;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    private String username;
    private String recipient;
    private final String SERVER_IP = "18.224.166.236";
    private final int SERVER_PORT = 1234;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        recyclerView = findViewById(R.id.recycler_view);
        messageInput = findViewById(R.id.message_input);
        sendButton = findViewById(R.id.send_button);
        TextView recipientName = findViewById(R.id.recipient_name);

        username = getIntent().getStringExtra("USERNAME");
        recipient = getIntent().getStringExtra("RECIPIENT");
        recipientName.setText(recipient);
        

        messageList = new ArrayList<>();
        messageAdapter = new MessageAdapter(this, messageList, username);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(messageAdapter);
        

        loadChatHistory();

        new Thread(() -> {
            try {
                socket = new Socket(SERVER_IP, SERVER_PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                out.println(username);

                String msg;
                while ((msg = in.readLine()) != null) {
                    if (msg.startsWith("FROM|")) {
                        String[] parts = msg.split("\\|");
                        if (parts.length == 4) {
                            final String sender = parts[1];
                            final String text = parts[2];
                            if(sender.equals(username)){
                                continue;
                            }
                            long timestamp;
                            try {
                                timestamp = Long.parseLong(parts[3]);
                            } catch (NumberFormatException e) {
                                timestamp = System.currentTimeMillis();
                            }
                            final long finalTimestamp = timestamp;
                            Message receivedMsg = new Message(sender, text, timestamp, false);
                            runOnUiThread(() -> {
                                boolean exists = false;
                                for (Message m : messageList) {
                                    if (m.getSender().equals(sender) &&
                                        m.getText().equals(text) &&
                                        m.getTimestamp() == finalTimestamp &&
                                        !m.isSent()) {
                                        exists = true;
                                        break;
                                    }
                                }
                                if(!exists){
                                    messageList.add(receivedMsg);
                                    messageList.sort((m1, m2) -> Long.compare(m1.getTimestamp(), m2.getTimestamp()));
                                    messageAdapter.updateMessages(messageList);
                                    recyclerView.scrollToPosition(messageList.size() - 1);
                                    appendToHistory(sender, text, finalTimestamp, false);

                                }
                                
                            });
                            
                        }
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    messageList.add(new Message("System", "❌ Connection error", System.currentTimeMillis(), false));
                    messageAdapter.updateMessages(messageList);
                });
            }
        }).start();

        sendButton.setOnClickListener(v -> {
            String message = messageInput.getText().toString().trim();
            if (!message.isEmpty()) {
                long timestamp = System.currentTimeMillis();
                String fullMsg = "TO:" + recipient + ":" + message;

                new Thread(() -> {
                    try {
                        out.println(fullMsg);
                    } catch (Exception e) {
                        e.printStackTrace();
                        runOnUiThread(() -> {
                            messageList.add(new Message("System", "❌ Failed to send message", System.currentTimeMillis(), false));
                            messageAdapter.updateMessages(messageList);
                        });
                    }
                }).start();

                Message sentMsg = new Message(username, message, timestamp, true);
                boolean exists = false;
                for (Message m : messageList) {
                    if (m.getSender().equals(username) &&
                        m.getText().equals(message) &&
                        m.getTimestamp() == timestamp &&
                        m.isSent()) {
                        exists = true;
                        break;
                    }
                }
                if(!exists){
                    messageList.add(sentMsg);
                    messageAdapter.updateMessages(messageList);
                    recyclerView.scrollToPosition(messageList.size() - 1);
                    appendToHistory(username, message, timestamp, true);
                }
                messageInput.setText("");
            }
        });
    }

    private void loadChatHistory() {
        messageList.clear();
        File file = new File(getFilesDir(), username + "_" + recipient + ".txt");
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split("\\|");
                  
                    if (parts.length == 4) {
                        String sender = parts[0];
                        String text = parts[1];
                        long timestamp = Long.parseLong(parts[2]);
                        boolean isSent = Boolean.parseBoolean(parts[3]);
                        messageList.add(new Message(sender, text, timestamp, isSent));
                    }
                }
                messageList.sort((m1, m2) -> Long.compare(m1.getTimestamp(), m2.getTimestamp()));
                messageAdapter.updateMessages(messageList);
                recyclerView.scrollToPosition(messageList.size() - 1);
            } catch (IOException ignored) {}
        }
    }

    private void appendToHistory(String sender, String text, long timestamp, boolean isSent) {
        File file = new File(getFilesDir(), username + "_" + recipient + ".txt");
        String newLine = sender + "|" + text + "|" + timestamp + "|" + isSent;

        try {
        // Check if the line already exists
            if (file.exists()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.equals(newLine)) {
                            return; // Skip appending if already exists
                        }
                    }
                }
            }


            try (FileWriter writer = new FileWriter(file, true)) {
                writer.write(newLine + "\n");

            } 
            
        }catch (IOException ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }
}
