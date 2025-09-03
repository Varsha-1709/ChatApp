package com.example.chatapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final Context context;
    private final List<Object> messages = new ArrayList<>();
    private final String username;

    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;
    private static final int TYPE_DATE_HEADER = 3;

    public MessageAdapter(Context context, List<Message> messageList, String username) {
        this.context = context;
        this.username = username;
        this.messages.addAll(generateGroupedMessages(messageList));
    }

    @Override
    public int getItemViewType(int position) {
        Object item = messages.get(position);
        if (item instanceof String) return TYPE_DATE_HEADER;
        Message message = (Message) item;
        return message.getSender().equals(username) ? TYPE_SENT : TYPE_RECEIVED;

    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(context);
        if (viewType == TYPE_SENT) {
            View view = inflater.inflate(R.layout.item_message_sent, parent, false);
            return new MessageViewHolder(view);
        } else if (viewType == TYPE_RECEIVED) {
            View view = inflater.inflate(R.layout.item_message_received, parent, false);
            return new MessageViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_date_header, parent, false);
            return new DateHeaderViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof MessageViewHolder) {
            Message message = (Message) messages.get(position);
            ((MessageViewHolder) holder).bind(message);
        } else {
            String date = (String) messages.get(position);
            ((DateHeaderViewHolder) holder).dateText.setText(date);
        }
    }

    private List<Object> generateGroupedMessages(List<Message> originalMessages) {
        List<Object> grouped = new ArrayList<>();
        String lastDate = "";
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        originalMessages.sort((m1, m2) -> Long.compare(m1.getTimestamp(), m2.getTimestamp()));

        for (Message msg : originalMessages) {
            String date = dateFormat.format(new Date(msg.getTimestamp()));
            if (!date.equals(lastDate)) {
                grouped.add(date);
                lastDate = date;
            }
            grouped.add(msg);
        }
        return grouped;
    }

    // New method to update adapter data and refresh UI
    public void updateMessages(List<Message> newMessages) {
        messages.clear();
        messages.addAll(generateGroupedMessages(newMessages));
        notifyDataSetChanged();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText, messageTime;
        LinearLayout messageContainer;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.message_text);
            messageTime = itemView.findViewById(R.id.message_time);
            messageContainer = itemView.findViewById(R.id.message_container);
        }

        public void bind(Message message) {
            messageText.setText(message.getText());
            messageTime.setText(new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date(message.getTimestamp())));
        }
    }

    static class DateHeaderViewHolder extends RecyclerView.ViewHolder {
        TextView dateText;

        public DateHeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            dateText = itemView.findViewById(R.id.date_header_text);
        }
    }
}
