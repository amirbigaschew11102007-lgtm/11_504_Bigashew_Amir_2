package com.example.pokemon.service;

import lombok.Getter;

@Getter
public class GameService {
    private final LobbyService lobbyService;
    private final BattleService battleService;

    public GameService() {
        this.lobbyService = new LobbyService();
        this.battleService = new BattleService();
    }

}
