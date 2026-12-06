package com.example.pokemon.model;

import lombok.*;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Item {
    private String name;
    private ItemType itemType;
    private int effectValue;
}
