package com.spaceships.common;

import java.awt.Color;

public class Constants {
    // Сетевые настройки
    public static final int SERVER_PORT = 5555;
    public static final String DEFAULT_SERVER_HOST = "localhost";
    public static final int MAX_CONNECTIONS = 4;
    public static final int BUFFER_SIZE = 4096;

    // Протокол
    public static final int PROTOCOL_VERSION = 1;

    // Игровые настройки
    public static final int GAME_WIDTH = 800;
    public static final int GAME_HEIGHT = 600;
    public static final int SHIP_SIZE = 30;
    public static final int PROJECTILE_SIZE = 8;
    public static final int MAX_HEALTH = 100;

    // Физика
    public static final double SHIP_MAX_SPEED = 5.0;
    public static final double SHIP_ACCELERATION = 0.2;
    public static final double SHIP_ROTATION_SPEED = 0.1;
    public static final double PROJECTILE_SPEED = 8.0;

    // Время
    public static final int GAME_TICK_MS = 50;
    public static final int PROJECTILE_LIFETIME_MS = 3000;
    public static final int SHOT_COOLDOWN_MS = 500;

    // Коллизии
    public static final int COLLISION_RADIUS = 20;
    public static final int PROJECTILE_COLLISION_RADIUS = 5;
    public static final int PROJECTILE_DAMAGE = 25;

    // Цвета игроков
    public static final Color[] PLAYER_COLORS = {
            Color.RED,
            Color.BLUE,
            Color.GREEN,
            Color.YELLOW,
            Color.MAGENTA,
            Color.CYAN,
            Color.ORANGE,
            Color.PINK
    };

    // UI
    public static final String GAME_TITLE = "Space Ships";
    public static final int UI_UPDATE_INTERVAL_MS = 16;

    // Ошибки
    public static final String ERROR_SERVER_FULL = "SERVER_FULL";
    public static final String ERROR_INVALID_MESSAGE = "INVALID_MESSAGE";
    public static final String ERROR_GAME_RUNNING = "GAME_RUNNING";

    public static String getPlayerColorName(int index) {
        String[] colorNames = {"Red", "Blue", "Green", "Yellow",
                "Purple", "Cyan", "Orange", "Pink"};
        return colorNames[index % colorNames.length];
    }
}