package com.example.pokemon.service;

import com.example.pokemon.model.Item;
import com.example.pokemon.model.ItemType;


import java.util.ArrayList;
import java.util.List;

public class ItemFactory {

    public static List<Item> createStarterItems() {
        List<Item> items = new ArrayList<>();
        items.add(new Item("Potion", ItemType.POTION,20));
        items.add(new Item("Potion", ItemType.POTION,20));
        items.add(new Item("Super Potion", ItemType.SUPER_POTION,50));
        items.add(new Item("Poke Ball", ItemType.POKE_BALL,15));
        items.add(new Item("Poke Ball", ItemType.POKE_BALL,15));
        return items;
    }
}
