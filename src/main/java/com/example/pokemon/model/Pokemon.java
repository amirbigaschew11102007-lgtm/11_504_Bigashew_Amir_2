package com.example.pokemon.model;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class Pokemon {
    private String name;
    private Type type;
    private int maxHP;
    private int currentHp;
    private int attack;
    private int defense;
    private int speed;
    private List<Ability> abilities;
}
