package com.example.pokemon.client;

import com.example.pokemon.protocol.Message;
import com.example.pokemon.protocol.MessageCode;
import com.example.pokemon.protocol.MessageType;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.Getter;
import lombok.Setter;

import java.util.function.Consumer;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.Scanner;

public class Client {
    private Socket socket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    @Getter
    private String username;
    @Setter
    private Consumer<Message> messageListener;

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

    public void createBattle(String lobbyName,String pokemonName) {
        Message message = new Message(
                MessageType.CREATE_BATTLE,
                username,
                Map.of("name", lobbyName,
                        "pokemonName", pokemonName)
        );
        sendMessage(message);
    }

    public void joinBattle(Long lobbyId, String pokemonName) {
        Message message = new Message(
                MessageType.JOIN_BATTLE,
                username,
                Map.of(
                        "lobbyId", lobbyId,
                        "pokemonName", pokemonName
                )
        );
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
        if (messageListener !=null){
            messageListener.accept(message);
        }
        switch (message.getMessageType()) {
            case CONNECTED -> {
                System.out.println("Server: " + message.getData().get("message"));
                break;
            }
            case ERROR -> {
                System.out.println("Error: " + message.getData());
                break;
            }
            case LOBBY_UPDATE -> {
                System.out.println("Лобби: " + message.getData());
            }
            case BATTLE_UPDATE -> {
                if (message.getData().containsKey("message")) {
                    System.out.println(message.getData().get("message"));
                }
                System.out.println("Информация о бое: " + message.getData());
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

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        try {
            System.out.print("Введите имя тренера: ");
            String username = scanner.nextLine();

            Client client = new Client(
                    "localhost",
                    1235,
                    username
            );

            client.listenForMessages();
            client.connectToServer();

            while (true) {
                System.out.println("\n=== МЕНЮ ===");
                System.out.println("1. Создать лобби");
                System.out.println("2. Присоединиться к лобби");
                System.out.println("3. Готов к бою");
                System.out.println("4. Начать бой");
                System.out.println("5. Атаковать");
                System.out.println("6. Использовать предмет");
                System.out.println("0. Выйти");

                String choice = scanner.nextLine();

                switch (choice) {
                    case "1" -> {
                        System.out.print("Введите название лобби: ");
                        String lobbyName = scanner.nextLine();
                        System.out.print("Введите имя покемона: ");
                        String pokemonName = scanner.nextLine();
                        client.createBattle(lobbyName, pokemonName);
                    }
                    case "2" -> {
                        System.out.print("Введите ID лобби: ");
                        Long lobbyId = Long.parseLong(scanner.nextLine());

                        System.out.print("Введите имя покемона: ");
                        String pokemonName = scanner.nextLine();

                        client.joinBattle(lobbyId, pokemonName);
                    }
                    case "3" -> {
                        System.out.print("Введите ID лобби: ");
                        Long lobbyId = Long.parseLong(scanner.nextLine());
                        client.setReady(lobbyId);
                    }
                    case "4" -> {
                        System.out.print("Введите ID лобби: ");
                        Long lobbyId = Long.parseLong(scanner.nextLine());
                        client.startBattle(lobbyId);
                    }
                    case "5" -> {
                        System.out.print("Введите ID боя: ");
                        Long battleId = Long.parseLong(scanner.nextLine());

                        System.out.print("Введите имя противника: ");
                        String targetUsername = scanner.nextLine();

                        System.out.print("Введите название способности: ");
                        String abilityName = scanner.nextLine();

                        client.attack(battleId, targetUsername, abilityName);
                    }
                    case "6" -> {
                        System.out.print("Введите ID боя: ");
                        Long battleId = Long.parseLong(scanner.nextLine());

                        System.out.print("Введите имя цели: ");
                        String targetUsername = scanner.nextLine();

                        System.out.print("Введите название предмета: ");
                        String itemName = scanner.nextLine();

                        client.useItem(battleId, targetUsername, itemName);
                    }
                    case "0" -> {
                        client.closeConnection();
                        return;
                    }
                    default -> System.out.println("Неизвестная команда");
                }
            }

        } catch (IOException e) {
            System.out.println("Не удалось подключиться к серверу");
            e.printStackTrace();
        }
    }

    public void setReady(Long lobbyId) {
        Message message = new Message(
                MessageType.PLAYER_READY,
                username,
                Map.of("lobbyId", lobbyId)
        );
        sendMessage(message);
    }

    public void startBattle(Long lobbyId) {
        Message message = new Message(
                MessageType.START_BATTLE,
                username,
                Map.of("lobbyId", lobbyId)
        );
        sendMessage(message);
    }

    public void attack(Long battleId, String targetUsername, String abilityName) {
        Message message = new Message(
                MessageType.PLAYER_ACTION,
                username,
                Map.of(
                        "battleId", battleId,
                        "action", "ATTACK",
                        "targetUsername", targetUsername,
                        "abilityName", abilityName
                )
        );
        sendMessage(message);
    }

    public void useItem(Long battleId, String targetUsername, String itemName) {
        sendMessage(new Message(
                MessageType.PLAYER_ACTION,
                username,
                Map.of(
                        "battleId", battleId,
                        "action", "USE_ITEM",
                        "targetUsername", targetUsername,
                        "itemName", itemName
                )
        ));
    }
}