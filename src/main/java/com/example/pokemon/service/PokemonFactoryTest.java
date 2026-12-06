package com.example.pokemon.service;

import com.example.pokemon.model.Lobby;
import com.example.pokemon.model.Pokemon;

public class PokemonFactoryTest {

    public static void main(String[] args) {

        Pokemon charmander = PokemonFactory.createCharmander();
        Pokemon squirtle = PokemonFactory.createSquirtle();
        Pokemon bulbasaur = PokemonFactory.createBulbasaur();
        Pokemon pikachu = PokemonFactory.createPikachu();

        printPokemon(charmander);
        printPokemon(squirtle);
        printPokemon(bulbasaur);
        printPokemon(pikachu);

        System.out.println("\nСтартовый набор предметов:");

        ItemFactory.createStarterItems().forEach(item ->
                System.out.println(
                        item.getName() + " — эффект: " + item.getEffectValue()
                )
        );
    }

    private static void printPokemon(Pokemon pokemon) {
        System.out.println("Покемон: " + pokemon.getName());
        System.out.println("Тип: " + pokemon.getType());
        System.out.println("HP: " + pokemon.getCurrentHp() + "/" + pokemon.getMaxHP());
        System.out.println("Атака: " + pokemon.getAttack());
        System.out.println("Защита: " + pokemon.getDefense());
        System.out.println("Скорость: " + pokemon.getSpeed());
        System.out.println("Способности:");

        pokemon.getAbilities().forEach(ability ->
                System.out.println(" - " + ability.getName()
                        + ", урон: " + ability.getDamage())
        );

        System.out.println("-------------------------");
    }
}