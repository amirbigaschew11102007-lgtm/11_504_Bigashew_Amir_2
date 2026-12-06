package com.example.pokemon.protocol;

public enum MessageType {
    // Подключение игроков
    CONNECT,
    CONNECTED,
    DISCONNECT,

    // Комнаты
    CREATE_BATTLE,
    JOIN_BATTLE,
    LEAVE_BATTLE,
    PLAYER_READY,
    LOBBY_UPDATE,

    // Сражение
    START_BATTLE,
    PLAYER_ACTION,
    BATTLE_UPDATE,
    BATTLE_FINISHED,

    // Ошибки
    ERROR
}
