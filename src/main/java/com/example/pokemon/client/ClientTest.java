package com.example.pokemon.client;

import java.io.IOException;
import java.util.Scanner;

public class ClientTest {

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

            System.out.println("Для выхода нажмите Enter");
            scanner.nextLine();

            client.closeConnection();

        } catch (IOException e) {
            System.out.println("Не удалось подключиться к серверу");
            e.printStackTrace();
        }
    }
}
