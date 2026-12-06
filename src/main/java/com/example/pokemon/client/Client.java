package com.example.pokemon.client;

import com.example.pokemon.protocol.Message;
import com.example.pokemon.protocol.MessageCode;
import com.example.pokemon.protocol.MessageType;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.io.*;
import java.net.Socket;
import java.util.Map;

public class Client {
    private Socket socket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    private String username;

    public Client(String host, int port, String username) throws IOException {
        this.username = username;
        socket = new Socket(host, port);
        bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
        System.out.println("Подключение к серверу установлено");
    }

    public void connectToServer() {
        Message message = new Message(MessageType.CONNECT, username, Map.of());
        sendMessage(message);
    }

    public void sendMessage(Message message) {
        try {
            String json = MessageCode.encode(message);
            bufferedWriter.write(json);
            bufferedWriter.newLine();
            bufferedWriter.flush();
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            System.out.println("Ошибка отправки сообщения в Client");
            closeConnection();
        }
    }

    public void listenForMessages() {
        Thread listenerThread = new Thread(() -> {
            try {
                String json;
                while ((json = bufferedReader.readLine()) != null) {
                    Message message = MessageCode.decoder(json);
                    handleMessage(message);
                }
            } catch (IOException e) {
                System.out.println("Соединение с сервером потеряно [Client]");
            } finally {
                closeConnection();
            }
        });
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    private void handleMessage(Message message) {
        switch (message.getMessageType()) {
            case CONNECTED -> {
                System.out.println("Server: " + message.getData().get("message"));
                break;
            }
            case ERROR -> {
                System.out.println("Error: " + message.getData());
                break;
            }
            default -> System.out.println("Получено сообщение: " + message.getMessageType());
        }
    }

    public void closeConnection() {
        try {
            if (bufferedReader != null) {
                bufferedReader.close();
            }
            if (bufferedWriter != null) {
                bufferedWriter.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}