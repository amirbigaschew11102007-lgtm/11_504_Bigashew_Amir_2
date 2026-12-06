package com.example.pokemon.model;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Battle {
    private Long id;
    private List<Trainer> trainers;
    private int currentTurn;
    private boolean active;
}
