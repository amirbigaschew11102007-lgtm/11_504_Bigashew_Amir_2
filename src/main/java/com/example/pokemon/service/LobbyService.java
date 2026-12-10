package com.example.pokemon.service;

import com.example.pokemon.model.Lobby;
import com.example.pokemon.model.Trainer;

import java.util.ArrayList;
import java.util.List;

public class LobbyService {
    private final List<Lobby> lobbies = new ArrayList<>();
    private Long nextLobbyId = 1L;

    public Lobby createLobby(String nameLobby,String creatorUsername) {
        Lobby lobby = new Lobby(nextLobbyId++, nameLobby,creatorUsername, new ArrayList<>(), 5);
        lobbies.add(lobby);
        return lobby;
    }

    public List<Lobby> getLobbies() {
        return new ArrayList<>(lobbies);
    }

    public Lobby getLobbyById(Long id) {
        return lobbies.stream()
                .filter(lobby -> lobby.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public boolean addTrainer(Long lobbyId, Trainer trainer) {
        Lobby lobby = getLobbyById(lobbyId);

        if (lobby == null || lobby.getTrainers().size() >= lobby.getMaxPlayers()) {
            return false;
        }
        lobby.getTrainers().add(trainer);
        return true;
    }

    public boolean removeTrainer(Long lobbyId, Trainer trainer) {
        Lobby lobby = getLobbyById(lobbyId);
        if (lobby == null) {
            return false;
        }
        return lobby.getTrainers().remove(trainer);
    }

    public boolean areAllTrainerReady(Long lobbyId) {
        Lobby lobby = getLobbyById(lobbyId);
        if (lobby == null || lobby.getTrainers().size() < 2) {
            return false;
        }
        return lobby.getTrainers().stream()
                .allMatch(Trainer::isReady);
    }

    public boolean setTrainerReady(Long lobbyId, String username, boolean ready) {
        Lobby lobby = getLobbyById(lobbyId);
        if (lobby == null) {
            return false;
        }
        for (Trainer trainer : lobby.getTrainers()) {
            if (trainer.getUsername().equals(username)) {
                trainer.setReady(ready);
                return true;
            }
        }
        return false;
    }

    public boolean removeLobbyIfEmpty(Long lobbyId) {
        Lobby lobby = getLobbyById(lobbyId);
        if (lobby == null || !lobby.getTrainers().isEmpty()) {
            return false;
        }
        return lobbies.remove(lobby);
    }

    public boolean removeLobby(Long lobbyId) {
        Lobby lobby = getLobbyById(lobbyId);
        if (lobby == null) {
            return false;
        }
        return lobbies.remove(lobby);
    }

    public Lobby getLobbyByUsername(String username){
        return lobbies.stream()
                .filter(lobby -> lobby.getTrainers().stream()
                        .anyMatch(trainer -> trainer.getUsername().equals(username)))
                .findFirst()
                .orElse(null);
    }
}
