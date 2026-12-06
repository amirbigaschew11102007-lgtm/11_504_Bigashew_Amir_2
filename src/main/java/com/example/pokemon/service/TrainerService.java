package com.example.pokemon.service;

import com.example.pokemon.model.Pokemon;
import com.example.pokemon.model.Trainer;

public class TrainerService {

    public static Trainer createTrainer(String username, String pokemonName) {
        Pokemon pokemon = switch (pokemonName) {
            case "Charmander" -> PokemonFactory.createCharmander();
            case "Squirtle" -> PokemonFactory.createSquirtle();
            case "Bulbasaur" -> PokemonFactory.createBulbasaur();
            case "Pikachu" -> PokemonFactory.createPikachu();
            default -> throw new IllegalArgumentException("Неизвестный покемон");
        };
        return new Trainer(username, pokemon, ItemFactory.createStarterItems(), false,true);
    }
}