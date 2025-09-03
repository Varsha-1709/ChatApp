package com.example.chatapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;

public class UserListActivity extends AppCompatActivity {
    private ListView userListView;
    private EditText searchEditText;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> userList = new ArrayList<>();

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String username;

    private final String SERVER_IP = "18.224.166.236"; // Your server IP
    private final int SERVER_PORT = 1234;

    private TextView debugLog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user);

        username = getIntent().getStringExtra("USERNAME");
        if (username == null) {
            username = "Unknown";
        }

        userListView = findViewById(R.id.user_list);
        searchEditText = findViewById(R.id.searchEditText);
        debugLog = findViewById(R.id.debug_log);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, userList);
        userListView.setAdapter(adapter);

        // Search filter
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        userListView.setOnItemClickListener((parent, view, position, id) -> {
            String selectedUser = adapter.getItem(position);
            Intent intent = new Intent(UserListActivity.this, ChatActivity.class);
            intent.putExtra("USERNAME", username);
            intent.putExtra("RECIPIENT", selectedUser);
            startActivity(intent);
        });

        connectToServer();
    }

    private void connectToServer() {
        new Thread(() -> {
            try {
                socket = new Socket(SERVER_IP, SERVER_PORT);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                out.println(username);

                String serverMsg;
                while ((serverMsg = in.readLine()) != null) {
                    String finalServerMsg = serverMsg;
                    runOnUiThread(() -> debugLog.setText("Server: " + finalServerMsg));

                    if (serverMsg.startsWith("USERS:")) {
                        String[] users = serverMsg.substring(6).split(",");
                        userList.clear();
                        for (String user : users) {
                            if (!user.equals(username) && !user.trim().isEmpty()) {
                                userList.add(user.trim());
                            }
                        }
                        runOnUiThread(() -> adapter.notifyDataSetChanged());
                    }
                }
            } catch (IOException e) {
                runOnUiThread(() -> Toast.makeText(UserListActivity.this, "Failed to connect", Toast.LENGTH_SHORT).show());
                e.printStackTrace();
            }
        }).start();
    }
}
