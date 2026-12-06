package com.example.pokemon.model;

import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class Ability {
    private String name;
    private int damage;
    private Type type;
    private int accuracy;
}
