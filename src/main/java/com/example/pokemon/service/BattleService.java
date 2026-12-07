package com.example.pokemon.service;

import com.example.pokemon.model.*;

import java.util.ArrayList;
import java.util.List;

public class BattleService {
    private final List<Battle> battles = new ArrayList<>();
    private Long nextButtle = 1L;

    public Battle createButtle(List<Trainer> trainers) {
        Battle battle = new Battle(nextButtle++, trainers, 0, true);
        battles.add(battle);
        return battle;
    }

    public Battle getBattleById(Long id) {
        return battles.stream()
                .filter(battle -> battle.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public List<Battle> getActiveBattles() {
        return battles.stream()
                .filter(Battle::isActive)
                .toList();
    }

    public boolean finishBattle(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null || !battle.isActive()) {
            return false;
        }
        battle.setActive(false);
        return true;
    }

    public boolean removeBattle(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null || battle.isActive()) {
            return false;
        }
        return battles.remove(battle);
    }

    public Battle startBattleFromLobby(Long lobbyId, LobbyService lobbyService) {
        Lobby lobby = lobbyService.getLobbyById(lobbyId);
        if (lobby == null || !lobbyService.areAllTrainerReady(lobbyId) ||
                battles.stream().anyMatch(battle ->
                        battle.isActive() &&
                                battle.getTrainers().equals(lobby.getTrainers()))) {
            return null;
        }
        Battle battle = createButtle(lobby.getTrainers());
        lobbyService.removeLobby(lobbyId);
        return battle;
    }

    public boolean nextTurn(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null || !battle.isActive()) {
            return false;
        }
        int nextTurn = battle.getCurrentTurn();
        do {
            nextTurn++;
            if (nextTurn >= battle.getTrainers().size()) {
                nextTurn = 0;
            }
        } while (!battle.getTrainers().get(nextTurn).isConnected());

        battle.setCurrentTurn(nextTurn);
        return true;
    }

    public Trainer getCurrentTrainer(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null || !battle.isActive()) {
            return null;
        }
        Trainer trainer = battle.getTrainers().get(battle.getCurrentTurn());
        return trainer.isConnected() ? trainer : null;
    }

    public boolean isTrainerTurn(Long battleId, String username) {
        Trainer trainer = getCurrentTrainer(battleId);
        return trainer != null && trainer.getUsername().equals(username);
    }

    public boolean checkBattleEnd(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null || !battle.isActive()) {
            return false;
        }
        long aliveTrainers = getAliveTrainers(battleId).size();

        if (aliveTrainers <= 1) {
            finishBattle(battleId);
            return true;
        }
        return false;

    }

    public Trainer getWinner(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null || battle.isActive()) {
            return null;
        }

        List<Trainer> aliveTrainers = getAliveTrainers(battleId);
        if (aliveTrainers.size() == 1) {
            return aliveTrainers.getFirst();
        }
        return null;
    }

    public List<Trainer> getAliveTrainers(Long battleId) {
        Battle battle = getBattleById(battleId);
        if (battle == null) {
            return new ArrayList<>();
        }
        return battle.getTrainers().stream()
                .filter(Trainer::isConnected)
                .filter(trainer -> trainer.getPokemon().getCurrentHp() > 0)
                .toList();
    }

    public Trainer getTrainerByUsername(Long battleId, String username) {
        Battle battle = getBattleById(battleId);
        if (battle == null) {
            return null;
        }
        return battle.getTrainers().stream()
                .filter(trainer -> trainer.getUsername().equals(username))
                .findFirst()
                .orElse(null);
    }

    public boolean attack(Long battleId, String attackerUsername, String targetUsername, String abilityName) {
        Battle battle = getBattleById(battleId);
        if (battle == null || !battle.isActive() || !isTrainerTurn(battleId, attackerUsername)) {
            return false;
        }
        Trainer attacker = getTrainerByUsername(battleId, attackerUsername);
        Trainer target = getTrainerByUsername(battleId, targetUsername);

        if (attacker == null || target == null || attacker.getPokemon().getCurrentHp() <= 0 ||
                target.getPokemon().getCurrentHp() <= 0 || attackerUsername.equals(targetUsername)) {
            return false;
        }

        Ability ability = attacker.getPokemon().getAbilities().stream()
                .filter(abil -> abil.getName().equals(abilityName))
                .findFirst()
                .orElse(null);
        if (ability == null) {
            return false;
        }

        int rate = (int) (Math.random() * 100) + 1;
        if (rate > ability.getAccuracy()) {
            if (!checkBattleEnd(battleId)) {
                nextTurn(battleId);
            }
            return true;
        }

        int damage = (int) (getTypeMultiplier(ability.getType(), target.getPokemon().getType()) *
                (ability.getDamage() + attacker.getPokemon().getAttack()
                        - target.getPokemon().getDefense()));
        damage = Math.max(0, damage);

        target.getPokemon().setCurrentHp(
                Math.max(0, target.getPokemon().getCurrentHp() - damage)
        );

        if (!checkBattleEnd(battleId)) {
            nextTurn(battleId);
        }

        return true;
    }

    private double getTypeMultiplier(Type attackType, Type targetType) {
        if (attackType == Type.FIRE && targetType == Type.GRASS ||
                attackType == Type.WATER && targetType == Type.FIRE ||
                attackType == Type.GRASS && targetType == Type.WATER ||
                attackType == Type.ELECTRIC && targetType == Type.WATER) {
            return 2.0;
        }

        if (attackType == Type.GRASS && targetType == Type.FIRE ||
                attackType == Type.FIRE && targetType == Type.WATER ||
                attackType == Type.WATER && targetType == Type.GRASS ||
                attackType == Type.ELECTRIC && targetType == Type.GRASS) {
            return 0.5;
        }

        return 1.0;
    }

    public boolean useItem(Long battleId, String username, String itemName, String targetUsername) {
        Battle battle = getBattleById(battleId);
        if (battle == null || !battle.isActive() || !isTrainerTurn(battleId, username)) {
            return false;
        }

        Trainer trainer = getTrainerByUsername(battleId, username);
        if (trainer == null || trainer.getPokemon().getCurrentHp() <= 0) {
            return false;
        }

        Item item = trainer.getItems().stream()
                .filter(it -> it.getName().equals(itemName))
                .findFirst()
                .orElse(null);

        if (item == null) {
            return false;
        }
        if (item.getItemType() != ItemType.POTION &&
                item.getItemType() != ItemType.SUPER_POTION &&
                item.getItemType() != ItemType.POKE_BALL) {
            return false;
        }

        if (item.getItemType() == ItemType.POKE_BALL) {
            Trainer target = getTrainerByUsername(battleId, targetUsername);
            if (target == null || target.getPokemon().getCurrentHp() <= 0
                    || targetUsername.equals(username) || !target.isConnected()) {
                return false;
            }
            int rate = (int) (Math.random() * 100) + 1;
            if (rate <= item.getEffectValue()) {
                target.getPokemon().setCurrentHp(0);
            }
            trainer.getItems().remove(item);
            if (!checkBattleEnd(battleId)) {
                nextTurn(battleId);
            }
            return true;
        }

        if (item.getItemType() == ItemType.POTION || item.getItemType() == ItemType.SUPER_POTION) {
            Pokemon pokemon = trainer.getPokemon();
            if (pokemon.getCurrentHp() >= pokemon.getMaxHP()) {
                return false;
            }
            pokemon.setCurrentHp(Math.min(pokemon.getMaxHP(), pokemon.getCurrentHp() + item.getEffectValue()));
        }

        trainer.getItems().remove(item);
        if (!checkBattleEnd(battleId)) {
            nextTurn(battleId);
        }
        return true;
    }

    public Battle getActiveBattleByUsername(String username) {
        return battles.stream()
                .filter(Battle::isActive)
                .filter(battle -> battle.getTrainers().stream()
                        .anyMatch(trainer -> trainer.getUsername().equals(username)))
                .findFirst()
                .orElse(null);
    }

    public boolean handleTrainerDisconnect(Long battleId, String username) {
        Trainer trainer = getTrainerByUsername(battleId, username);
        if (trainer == null) {
            return false;
        }
        Battle battle = getBattleById(battleId);
        boolean wasCurrentTurn = battle.getTrainers().get(battle.getCurrentTurn()).getUsername().equals(username);

        trainer.setConnected(false);
        if(checkBattleEnd(battleId)){
            return true;
        }
        if(wasCurrentTurn){
            nextTurn(battleId);
        }
        return false;
    }

}