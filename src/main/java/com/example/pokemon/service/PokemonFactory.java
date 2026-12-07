package com.example.pokemon.service;

import com.example.pokemon.model.Ability;
import com.example.pokemon.model.Pokemon;
import com.example.pokemon.model.Type;

import java.util.List;

public class PokemonFactory {

    public static Pokemon createCharmander() {
        List<Ability> abilities = List.of(
                new Ability("Ember", 40, Type.FIRE, 100),
                new Ability("Fire Spin", 50, Type.FIRE, 85),
                new Ability("Doom", 120, Type.NORMAL, 45),
                new Ability("Scratch", 30, Type.NORMAL, 100)
        );
        return new Pokemon(
                "Charmander",
                Type.FIRE,
                250,
                250,
                52,
                43,
                65,
                abilities
        );
    }

    public static Pokemon createSquirtle() {
        List<Ability> abilities = List.of(
                new Ability("Water Gun", 140, Type.WATER, 30),
                new Ability("Bubble", 30, Type.WATER, 100),
                new Ability("Tackle", 35, Type.NORMAL, 100),
                new Ability("Aqua Tail", 60, Type.WATER, 90)
        );
        return new Pokemon(
                "Squirtle",
                Type.WATER,
                300,
                300,
                48,
                65,
                43,
                abilities
        );
    }

    public static Pokemon createBulbasaur() {
        List<Ability> abilities = List.of(
                new Ability("Vine Whip", 45, Type.GRASS, 100),
                new Ability("Razor Leaf", 55, Type.GRASS, 95),
                new Ability("Tackle", 35, Type.NORMAL, 100),
                new Ability("Seed Bomb", 80, Type.GRASS, 90)
        );
        return new Pokemon(
                "Bulbasaur",
                Type.GRASS,
                210,
                210,
                49,
                49,
                45,
                abilities
        );
    }

    public static Pokemon createPikachu() {
        List<Ability> abilities = List.of(
                new Ability("Thunder Shock", 40, Type.ELECTRIC, 100),
                new Ability("Thunderbolt", 60, Type.ELECTRIC, 90),
                new Ability("Quick Attack", 35, Type.NORMAL, 100),
                new Ability("Electro Ball", 50, Type.ELECTRIC, 95)
        );
        return new Pokemon(
                "Pikachu",
                Type.ELECTRIC,
                190,
                190,
                55,
                40,
                90,
                abilities
        );
    }
}
