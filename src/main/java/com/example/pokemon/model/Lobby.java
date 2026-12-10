package com.example.pokemon.model;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Lobby {
    private Long id;
    private String nameLobby;
    private String createUsername;
    private List<Trainer> trainers;
    private int maxPlayers;
}