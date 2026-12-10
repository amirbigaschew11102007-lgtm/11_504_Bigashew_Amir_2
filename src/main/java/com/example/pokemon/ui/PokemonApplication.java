package com.example.pokemon.ui;

import com.example.pokemon.client.Client;
import com.example.pokemon.model.Ability;
import com.example.pokemon.model.Battle;
import com.example.pokemon.model.Item;
import com.example.pokemon.model.Trainer;
import com.example.pokemon.protocol.MessageCode;
import com.example.pokemon.protocol.MessageType;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

//отвечает за расположение элементов
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;

import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import javafx.application.Platform;

import java.util.List;
import java.util.Objects;

public class PokemonApplication extends Application {

    private Client client;

    //Stage - окно приложения
    //Scene - содержимое окна
    //VBox - контейнер, который располагает элементы вертикально.
    //Label - обычная текстовая надпись
    @Override
    public void start(Stage primaryStage) throws Exception {
        Label title = new Label("Pokemon Online");

        TextField hostField = new TextField("localhost");
        hostField.setPromptText("Адрес сервера");

        TextField portField = new TextField("1235");
        portField.setPromptText("Порт");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Имя тренера");

        Button connectButton = new Button("Подключиться");
        Label statusLabel = new Label("Введите данные для подключения");

        connectButton.setOnAction(event -> {
            String host = hostField.getText().trim();
            String username = usernameField.getText().trim();

            if (host.isEmpty() || username.isEmpty()) {
                statusLabel.setText("Заполните все поля");
                return;
            }

            int port;
            try {
                port = Integer.parseInt(portField.getText().trim());
            } catch (NumberFormatException e) {
                statusLabel.setText("Некорректный порт");
                return;
            }

            connectButton.setDisable(true);
            statusLabel.setText("Подключение...");
            new Thread(() -> {
                try {
                    client = new Client(host, port, username);
                    client.setMessageListener(message ->
                            Platform.runLater(() -> {
                                        if (message.getMessageType() == MessageType.CONNECTED) {
                                            showRootPage(primaryStage);
                                        } else if (message.getMessageType() == MessageType.LOBBY_UPDATE) {
                                            if (message.getData().containsKey("lobbyId")) {
                                                String lobbyName = String.valueOf(message.getData().get("lobbyName"));
                                                String lobbyId = String.valueOf(message.getData().get("lobbyId"));
                                                boolean isCreator =
                                                        Boolean.TRUE.equals(message.getData().get("isCreator"));

                                                showWaitingRoom(primaryStage, lobbyName, lobbyId, isCreator);
                                            } else {
                                                System.out.println("Лобби: " + message.getData().get("message"));
                                            }

                                        } else if (message.getMessageType() == MessageType.BATTLE_UPDATE) {
                                            if (message.getData().containsKey("battleId")) {
                                                Long battleId = ((Number) message.getData().get("battleId")).longValue();
                                                List<Trainer> trainers = MessageCode.objectMapper.convertValue(
                                                        message.getData().get("trainers"),
                                                        new TypeReference<List<Trainer>>() {
                                                        });

                                                showBattleScreen(primaryStage, battleId, trainers);
                                            } else {

                                                System.out.println("Получено обновлённое состояние боя");
                                                if (message.getData().containsKey("battle")) {
                                                    Battle battle = MessageCode.objectMapper.convertValue(
                                                            message.getData().get("battle"),
                                                            Battle.class
                                                    );
                                                    showBattleScreen(primaryStage, battle.getId(), battle.getTrainers());
                                                }

                                                if (message.getData().containsKey("message")) {
                                                    String resultMessage =
                                                            String.valueOf(message.getData().get("message"));
                                                    if (resultMessage.contains("победили")) {
                                                        showVictoryScreen(primaryStage, resultMessage);
                                                    } else if (resultMessage.contains("проиграли")) {
                                                        showDefeatScreen(primaryStage, resultMessage);
                                                    }
                                                }
                                            }
                                        } else if (message.getMessageType() == MessageType.ERROR) {
                                            statusLabel.setText(
                                                    String.valueOf(message.getData())
                                            );
                                            connectButton.setDisable(false);
                                        }
                                    }
                            )
                    );
                    client.listenForMessages();
                    client.connectToServer();
                } catch (Exception e) {
                    e.printStackTrace();

                    Platform.runLater(() -> {
                        statusLabel.setText("Не удалось подключиться к серверу");
                        connectButton.setDisable(false);
                    });
                }
            }).start();
        });

        VBox root = new VBox(15, title, hostField, portField, usernameField, connectButton, statusLabel);
        root.setStyle("-fx-padding: 30;");
        Scene scene = new Scene(root, 400, 400);

        primaryStage.setTitle("Pokemon Online");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void showRootPage(Stage stage) {
        Label title = new Label("Главное меню");

        Button createLobbyButton = new Button("Создать лобби");
        Button joinLobbyButton = new Button("Присоединиться к лобби");
        createLobbyButton.setOnAction(event -> showCreateLobby(stage));
        joinLobbyButton.setOnAction(event -> showJoinLobby(stage));

        VBox root = new VBox(15, title, createLobbyButton, joinLobbyButton);
        root.setStyle("-fx-padding: 30;");
        stage.setScene(new Scene(root, 400, 350));
    }

    private void showCreateLobby(Stage stage) {
        Label title = new Label("Создание лобби");

        TextField lobbyNameField = new TextField();
        lobbyNameField.setPromptText("Название лобби");

        TextField pokemonNameField = new TextField();
        pokemonNameField.setPromptText("Имя покемона");

        Button createButton = new Button("Создать");
        Button backButton = new Button("Назад");
        Label statusLabel = new Label();
        createButton.setOnAction(event -> {
            String lobbyName = lobbyNameField.getText().trim();
            String pokemonName = pokemonNameField.getText().trim();
            if (lobbyName.isEmpty()) {
                statusLabel.setText("Введите название лобби");
                return;
            }
            if (pokemonName.isEmpty()) {
                statusLabel.setText("Введите имя покемона");
                return;
            }
            client.createBattle(lobbyName, pokemonName);
            statusLabel.setText("Запрос на создание лобби отправлен...");
        });
        backButton.setOnAction(event -> showRootPage(stage));

        VBox root = new VBox(15, title, lobbyNameField, pokemonNameField,
                createButton, backButton, statusLabel);
        root.setStyle("-fx-padding: 30;");
        stage.setScene(new Scene(root, 400, 350));
    }

    private void showWaitingRoom(Stage stage, String lobbyName, String lobbyId, boolean isCreator) {
        Label title = new Label("Комната ожидания");

        Label nameLabel = new Label("Название: " + lobbyName);
        Label idLabel = new Label("ID лобби: " + lobbyId);

        Label playersLabel = new Label("Ожидаем игроков...");
        Button readyButton = new Button("Готов");
        Button startButton = new Button("Начать бой");
        startButton.setOnAction(event -> client.startBattle(Long.parseLong(lobbyId)));
        readyButton.setOnAction(event -> {
            client.setReady(Long.parseLong(lobbyId));
            readyButton.setDisable(true);
            readyButton.setText("Вы готовы!");
        });
        VBox root;
        if (isCreator) {
            root = new VBox(15, title, nameLabel, idLabel, playersLabel, readyButton, startButton);
        } else {
            root = new VBox(15, title, nameLabel, idLabel, playersLabel, readyButton);
        }
        root.setStyle("-fx-padding: 30;");

        stage.setScene(new Scene(root, 400, 350));
    }

    private void showJoinLobby(Stage stage) {
        Label title = new Label("Присоединение к лобби");

        TextField lobbyIdField = new TextField();
        lobbyIdField.setPromptText("ID лобби");

        TextField pokemonNameField = new TextField();
        pokemonNameField.setPromptText("Имя покемона");

        Button joinButton = new Button("Присоединиться");
        Button backButton = new Button("Назад");
        Label statusLabel = new Label();

        backButton.setOnAction(event -> showRootPage(stage));
        joinButton.setOnAction(event -> {
            long lobbyId;

            try {
                lobbyId = Long.parseLong(lobbyIdField.getText().trim());
            } catch (NumberFormatException e) {
                statusLabel.setText("Введите корректный ID лобби");
                return;
            }

            String pokemonName = pokemonNameField.getText().trim();

            if (pokemonName.isEmpty()) {
                statusLabel.setText("Введите имя покемона");
                return;
            }

            client.joinBattle(lobbyId, pokemonName);
            statusLabel.setText("Запрос на присоединение отправлен...");
        });

        VBox root = new VBox(15, title, lobbyIdField, pokemonNameField, joinButton, backButton, statusLabel);

        root.setStyle("-fx-padding: 30;");

        stage.setScene(new Scene(root, 400, 350));
    }

    private void showBattleScreen(Stage stage, Long battleId, List<Trainer> trainers) {
        Label title = new Label("Бой начался!");
        Label battleIdLabel = new Label("ID боя: " + battleId);
        VBox root = new VBox(15);
        root.getChildren().addAll(title, battleIdLabel);

        Trainer myTrainer = trainers.stream()
                .filter(trainer -> trainer.getUsername().equals(client.getUsername()))
                .findFirst()
                .orElse(null);

        Label myPokemonTitle = new Label("Ваш Pokemon");
        VBox myPokemonBox = new VBox(10, myPokemonTitle);

        Label enemiesTitle = new Label("Противник");
        VBox enemiesBox = new VBox(10, enemiesTitle);

        Label attacksTitle = new Label("Ваши способности");
        VBox attacksBox = new VBox(10, attacksTitle);

        String sectionStyle = "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #354D32;";

        myPokemonTitle.setStyle(sectionStyle);
        enemiesTitle.setStyle(sectionStyle);
        attacksTitle.setStyle(sectionStyle);

        MenuButton attackButton = new MenuButton("Атака");
        attackButton.setStyle(
                "-fx-background-color: #C94C4C;" +
                        "-fx-border-color: #b21d1d;"+
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 4;"
        );

        ComboBox<String> targetSelector = new ComboBox<>();
        targetSelector.setPromptText("Выбери противника");
        targetSelector.setStyle(
                "-fx-background-color: #F5F5DC;" +
                        "-fx-border-color: #536B45;" +
                        "-fx-border-width: 2;" +
                        "-fx-border-radius: 4;" +
                        "-fx-background-radius: 4;"
        );

        for (Trainer trainer : trainers) {
            if (trainer != myTrainer) {
                targetSelector.getItems().add(trainer.getUsername());
            }
        }
        attacksBox.getChildren().add(targetSelector);

        for (Ability ability : myTrainer.getPokemon().getAbilities()) {
            MenuItem abilityItem = new MenuItem(ability.getName());

            abilityItem.setOnAction(event -> {
                String targetUsername = targetSelector.getValue();
                if (targetUsername == null) {
                    return;
                }
                client.attack(battleId, targetUsername, ability.getName());
            });
            attackButton.getItems().add(abilityItem);
        }
        MenuButton itemsButton = new MenuButton("Предметы");
        itemsButton.setStyle(
                "-fx-background-color: #64c853;" +
                        "-fx-border-color: #4b9f1a;"+
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 4;"
        );

        for (Item item : myTrainer.getItems()) {
            MenuItem itemMenu = new MenuItem(item.getName());

            itemMenu.setOnAction(event -> {
                String targetUsername = targetSelector.getValue();

                if (targetUsername == null) {
                    return;
                }

                client.useItem(battleId, targetUsername, item.getName());
            });

            itemsButton.getItems().add(itemMenu);
        }

        attacksBox.getChildren().add(itemsButton);
        attacksBox.getChildren().add(attackButton);
        root.getChildren().add(attacksBox);

        for (Trainer trainer : trainers) {
            Label trainerLabel = new Label(
                    "Тренер: " + trainer.getUsername()
            );

            Label pokemonLabel = new Label(
                    "Покемон: " + trainer.getPokemon().getName()
            );
            pokemonLabel.setStyle(
                    "-fx-font-size: 15px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: #354D32");

            //картинка
            ImageView pokemonImage = createPokemonSprite(trainer.getPokemon().getName(), trainer == myTrainer);

            ProgressBar hpBar = new ProgressBar(
                    (double) trainer.getPokemon().getCurrentHp()
                            / trainer.getPokemon().getMaxHP()
            );
            hpBar.setPrefWidth(200);
            hpBar.setStyle("-fx-accent: #65B84A;");
            Label hpLabel = new Label(
                    "HP: " + trainer.getPokemon().getCurrentHp()
                            + " / " + trainer.getPokemon().getMaxHP()
            );
            hpLabel.setStyle(
                    "-fx-font-size: 13px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #536B45;");


            VBox trainerBox = new VBox(
                    8,
                    trainerLabel,
                    pokemonLabel,
                    pokemonImage,
                    hpLabel,
                    hpBar
            );
            //выравнивание по центру
            trainerBox.setAlignment(Pos.CENTER);

            trainerBox.setStyle(
                    "-fx-padding: 12;" +
                            "-fx-background-color: #E8E8C8;" +
                            "-fx-border-color: #536B45;" +
                            "-fx-border-radius: 4;" +
                            "-fx-background-radius: 4;"
            );
            if (trainer == myTrainer) {
                myPokemonBox.getChildren().add(trainerBox);
            } else {
                enemiesBox.getChildren().add(trainerBox);
            }
        }

        //расположение элементов в окне
        HBox battleArea = new HBox(80,myPokemonBox,enemiesBox);
        battleArea.setAlignment(Pos.CENTER);
        root.getChildren().add(battleArea);

        root.setStyle("-fx-padding: 20;" + "-fx-background-color: #DDE8C8");
        stage.setScene(new Scene(root, 600, 750));
    }

    private ImageView createPokemonSprite(String pokemonName, boolean isBack) {
        String side = isBack ? "back" : "front";
        String imagePath = "/images/pokemon/" + side + "/" + pokemonName.toLowerCase() + ".png";
        Image image = new Image(Objects.requireNonNull(getClass().getResourceAsStream(imagePath)));
        ImageView imageView = new ImageView(image);
        imageView.setFitWidth(128);
        imageView.setFitHeight(128);
        imageView.setPreserveRatio(true);
        return imageView;
    }

    private void showVictoryScreen(Stage stage, String resultMessage) {
        Label title = new Label("Победа!");
        Label message = new Label(resultMessage);

        Button menuButton = new Button("Вернуться в главное меню");
        menuButton.setOnAction(event -> showRootPage(stage));

        VBox root = new VBox(20, title, message, menuButton);
        root.setStyle("-fx-padding: 30;");
        stage.setScene(new Scene(root, 400, 300));
    }

    private void showDefeatScreen(Stage stage, String resultMessage) {
        Label title = new Label("ПОРАЖЕНИЕ");
        Label message = new Label(resultMessage);

        Button menuButton = new Button("Вернуться в главное меню");
        menuButton.setOnAction(event -> showRootPage(stage));

        VBox root = new VBox(20, title, message, menuButton);
        root.setStyle("-fx-padding: 30;");
        stage.setScene(new Scene(root, 400, 300));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
