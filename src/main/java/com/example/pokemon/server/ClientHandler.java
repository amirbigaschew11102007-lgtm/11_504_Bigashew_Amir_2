package com.example.pokemon.server;

import com.example.pokemon.model.Battle;
import com.example.pokemon.model.Lobby;
import com.example.pokemon.model.Trainer;
import com.example.pokemon.protocol.Message;
import com.example.pokemon.protocol.MessageCode;
import com.example.pokemon.protocol.MessageType;
import com.example.pokemon.service.GameService;
import com.example.pokemon.service.TrainerService;

import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Map;

//CopyOnWriteArrayList — потокобезопасная коллекция, подходящая для совместного использования несколькими потоками.
public class ClientHandler implements Runnable {
    private static final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final GameService gameService;
    private final Socket socket;
    private BufferedReader bufferedReader;
    private BufferedWriter bufferedWriter;
    private String username;

    public ClientHandler(GameService gameService, Socket socket) {
        this.gameService = gameService;
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            bufferedWriter = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));

            String json;
            while ((json = bufferedReader.readLine()) != null) {
                Message message = MessageCode.decoder(json);
                handleMessage(message);
            }
        } catch (IOException e) {
            System.out.println("Соединение с клиентом потеряно, [ClientHandler]");
        } finally {
            closeConnection();
        }
    }

    private void handleMessage(Message message) {
        switch (message.getMessageType()) {
            case CONNECT -> {
                username = message.getUsername();
                clients.add(this);
                System.out.println("К поединку присоединился тренер " + username);
                sendMessage(new Message(
                        MessageType.CONNECTED,
                        "SERVER",
                        Map.of("message", "Подключение успешно")
                ));
            }
            case CREATE_BATTLE -> {
                String lobbyName = (String) message.getData().get("name");
                String pokemonName = (String) message.getData().get("pokemonName");

                Lobby lobby = gameService.getLobbyService().createLobby(lobbyName, username);
                Trainer trainer = TrainerService.createTrainer(username, pokemonName);
                gameService.getLobbyService().addTrainer(lobby.getId(), trainer);

                sendMessage(new Message(
                        MessageType.LOBBY_UPDATE,
                        "SERVER",
                        Map.of("lobbyId", lobby.getId(),
                                "lobbyName", lobby.getNameLobby(),
                                "isCreator", true)
                ));
            }
            case JOIN_BATTLE -> {
                Long lobbyId = ((Number) message.getData().get("lobbyId")).longValue();
                String pokemonName = (String) message.getData().get("pokemonName");
                Trainer trainer = TrainerService.createTrainer(username, pokemonName);
                boolean joined = gameService.getLobbyService().addTrainer(lobbyId, trainer);

                if (joined) {
                    sendMessage(new Message(
                            MessageType.LOBBY_UPDATE,
                            "SERVER",
                            Map.of(
                                    "lobbyId", lobbyId,
                                    "lobbyName", gameService.getLobbyService()
                                            .getLobbyById(lobbyId).getNameLobby(),
                                    "isCreator", false
                            )
                    ));
                } else {
                    sendMessage(new Message(
                            MessageType.ERROR,
                            "SERVER",
                            Map.of("message", "Не удалось присоединиться к комнате")
                    ));
                }
            }
            case PLAYER_READY -> {
                Long lobbyId = ((Number) message.getData().get("lobbyId")).longValue();
                boolean ready = gameService.getLobbyService().setTrainerReady(lobbyId, username, true);
                if (ready) {
                    sendMessage(new Message(
                            MessageType.LOBBY_UPDATE,
                            "SERVER",
                            Map.of("message", "Вы готовы к бою!")
                    ));
                } else {
                    sendMessage(new Message(
                            MessageType.ERROR,
                            "SERVER",
                            Map.of("message", "Не удалось изменить готовность")
                    ));
                }
            }
            case START_BATTLE -> {
                Long lobbyId = ((Number) message.getData().get("lobbyId")).longValue();
                Lobby lobby = gameService.getLobbyService().getLobbyById(lobbyId);
                if (lobby == null || !lobby.getCreateUsername().equals(username)) {
                    sendMessage(new Message(
                            MessageType.ERROR,
                            "SERVER",
                            Map.of("message", "Только создатель лобби может начать бой")
                    ));
                    return;
                }

                Battle battle = gameService.getBattleService()
                        .startBattleFromLobby(lobbyId, gameService.getLobbyService());
                if (battle != null) {
                    broadcastToBattle(battle.getId(), new Message(
                            MessageType.BATTLE_UPDATE,
                            "SERVER",
                            Map.of("message", "Бой начался!",
                                    "battleId", battle.getId(),
                                    "trainers",battle.getTrainers())
                    ));
                } else {
                    sendMessage(new Message(
                            MessageType.ERROR,
                            "SERVER",
                            Map.of("message", "Не удалось начать бой. Проверьте готовность тренеров.")
                    ));
                }
            }
            case LEAVE_BATTLE -> {
                Long lobbyId = ((Number) message.getData().get("lobbyId")).longValue();
                Lobby lobby = gameService.getLobbyService().getLobbyById(lobbyId);
                if (lobby != null) {
                    Trainer trainer = lobby.getTrainers().stream()
                            .filter(train -> train.getUsername().equals(username))
                            .findFirst()
                            .orElse(null);
                    if (trainer != null) {
                        gameService.getLobbyService().removeTrainer(lobbyId, trainer);
                        gameService.getLobbyService().removeLobbyIfEmpty(lobbyId);
                        sendMessage(new Message(
                                MessageType.LOBBY_UPDATE,
                                "SERVER",
                                Map.of("message", "Вы покинули комнату")
                        ));
                    }
                }
            }
            case PLAYER_ACTION -> {
                Long battleId = ((Number) message.getData().get("battleId")).longValue();
                String action = (String) message.getData().get("action");
                if ("ATTACK".equals(action)) {
                    String targetUsername = (String) message.getData().get("targetUsername");
                    String abilityName = (String) message.getData().get("abilityName");
                    boolean usable = gameService.getBattleService()
                            .attack(battleId, username, targetUsername, abilityName);
                    if (!usable) {
                        sendMessage(new Message(
                                MessageType.ERROR,
                                "SERVER",
                                Map.of("message", "Не удалось выполнить атаку")
                        ));
                    } else {
                        Battle battle = gameService.getBattleService().getBattleById(battleId);
                        if (battle != null) {
                            broadcastToBattle(battleId, new Message(
                                    MessageType.BATTLE_UPDATE,
                                    "SERVER",
                                    Map.of("battle", battle)
                            ));

                            if (!battle.isActive()) {
                                Trainer winner = gameService.getBattleService().getWinner(battleId);
                                if (winner != null) {
                                    sendBattleResult(battleId, winner);
                                }
                            }
                        }
                    }
                } else if ("USE_ITEM".equals(action)) {
                    String itemName = (String) message.getData().get("itemName");
                    String targetUsername = (String) message.getData().get("targetUsername");
                    boolean usable = gameService.getBattleService().useItem(
                            battleId, username, itemName, targetUsername);
                    if (!usable) {
                        sendMessage(new Message(
                                MessageType.ERROR,
                                "SERVER",
                                Map.of("message", "Не удалось использовать предмет")
                        ));
                    } else {
                        Battle battle = gameService.getBattleService().getBattleById(battleId);
                        if (battle != null) {
                            broadcastToBattle(battleId, new Message(
                                    MessageType.BATTLE_UPDATE,
                                    "SERVER",
                                    Map.of("battle", battle)
                            ));

                            if (!battle.isActive()) {
                                Trainer winner = gameService.getBattleService().getWinner(battleId);
                                if (winner != null) {
                                    sendBattleResult(battleId, winner);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void sendMessage(Message message) {
        try {
            String json = MessageCode.encode(message);
            bufferedWriter.write(json);
            bufferedWriter.newLine();
            bufferedWriter.flush();
        } catch (IOException e) {
            System.out.println("Ошибка отправки сообщения в ClientHandler");
            closeConnection();
        }
    }

    private void broadcastToBattle(Long battleId, Message message) {
        Battle battle = gameService.getBattleService().getBattleById(battleId);
        if (battle == null) {
            return;
        }
        for (ClientHandler client : clients) {
            boolean isParticipant = battle.getTrainers().stream()
                    .anyMatch(trainer -> trainer.getUsername().equals(client.username));
            if (isParticipant) {
                client.sendMessage(message);
            }
        }
    }

    private void sendBattleResult(Long battleId, Trainer winner) {
        Battle battle = gameService.getBattleService().getBattleById(battleId);

        if (battle == null) {
            return;
        }
        for (ClientHandler client : clients) {
            boolean isParticipant = battle.getTrainers().stream()
                    .anyMatch(trainer -> trainer.getUsername().equals(client.username));

            if (isParticipant) {
                boolean isWinner = client.username.equals(winner.getUsername());
                String resultMessage = isWinner ? "Поздравляем! Вы победили!" : "К сожалению, вы проиграли!";
                client.sendMessage(new Message(
                        MessageType.BATTLE_UPDATE,
                        "SERVER",
                        Map.of("message", resultMessage)
                ));
            }
        }
    }

    private void closeConnection() {
        System.out.println("Вызван closeConnection() на сервере");
        clients.remove(this);
        if (username != null) {
            Lobby lobby = gameService.getLobbyService().getLobbyByUsername(username);
            if (lobby != null) {
                gameService.getLobbyService().removeTrainer(lobby.getId(),
                        lobby.getTrainers().stream()
                                .filter(trainer -> trainer.getUsername().equals(username))
                                .findFirst()
                                .orElse(null));
                gameService.getLobbyService().removeLobbyIfEmpty(lobby.getId());
            }

            Battle battle = gameService.getBattleService().getActiveBattleByUsername(username);
            if (battle != null) {
                boolean finished = gameService.getBattleService().handleTrainerDisconnect(battle.getId(), username);
                broadcastToBattle(battle.getId(), new Message(
                        MessageType.BATTLE_UPDATE,
                        "SERVER",
                        Map.of(
                                "battle", battle,
                                "message", "Тренер " + username + " отключился от боя."
                        )
                ));
                if (finished) {
                    Trainer winner = gameService.getBattleService().getWinner(battle.getId());
                    if (winner != null) {
                        sendBattleResult(battle.getId(), winner);
                    }
                }
            }
        }

        if (username != null) {
            System.out.println("Тренер " + username + " отключился");
        }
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
