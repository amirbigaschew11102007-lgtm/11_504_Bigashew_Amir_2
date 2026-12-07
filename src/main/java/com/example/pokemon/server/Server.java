package com.example.pokemon.server;

import com.example.pokemon.service.GameService;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private final GameService gameService;
    private final ServerSocket serverSocket;

    public Server(GameService gameService, ServerSocket serverSocket) {
        this.gameService = gameService;
        this.serverSocket = serverSocket;
    }

    public void startServer() {
        System.out.println("Started server!");
        try {
            while (!serverSocket.isClosed()) {
                Socket socket = serverSocket.accept();
                System.out.println("Подключился новый клиент");
                ClientHandler clientHandler = new ClientHandler(gameService, socket);
                Thread thread = new Thread(clientHandler);
                thread.start();
            }
        } catch (IOException e) {
            if (!serverSocket.isClosed()) {
                System.out.println("Ошибка работы сервера в Server");
                e.printStackTrace();
            }
        }
    }

    public void closeServerSocket() {
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(1235);
        GameService gameService = new GameService();

        Server server = new Server(gameService, serverSocket);
        server.startServer();
    }
}
