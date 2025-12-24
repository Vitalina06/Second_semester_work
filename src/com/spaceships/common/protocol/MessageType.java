package com.spaceships.common.protocol;

public enum MessageType {
    PLAYER_JOIN,      // Присоединение игрока
    SHIP_UPDATE,      // Обновление позиции корабля
    PROJECTILE_FIRED, // Выстрел снаряда
    GAME_STATE,       // Состояние игры
    PLAYER_LEFT,      // Игрок вышел
    CHAT_MESSAGE,     // Сообщение в чат
    GAME_START,       // Начало игры
    GAME_END,         // Конец игры
    PLAYER_HIT,       // Игрок получил урон
    PLAYER_DIED,      // Игрок уничтожен
    SCORE_UPDATE,     // Обновление счета
    ERROR,            // Ошибка
    PING,             // Проверка связи
    PONG              // Ответ на ping
}