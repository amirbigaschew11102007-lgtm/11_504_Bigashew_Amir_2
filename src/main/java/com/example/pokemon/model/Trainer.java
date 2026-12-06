package com.example.pokemon.model;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Trainer {
    private String username;
    private Pokemon pokemon;
    private List<Item> items;
    private boolean ready;
    private boolean connected = true;
}
