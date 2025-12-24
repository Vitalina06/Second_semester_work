package com.spaceships.common.model;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameState implements Serializable {
    private Map<String, Ship> ships;
    private List<Projectile> projectiles;
    private long gameStartTime;
    private boolean gameRunning;
    private String gameId;
    private int maxPlayers;
    private List<String> gameLog;
    private Map<String, Integer> scores;

    public GameState() {
        this("game_" + System.currentTimeMillis(), 4);
    }

    public GameState(String gameId, int maxPlayers) {
        this.gameId = gameId;
        this.maxPlayers = maxPlayers;
        this.ships = new ConcurrentHashMap<>();
        this.projectiles = new CopyOnWriteArrayList<>();
        this.scores = new ConcurrentHashMap<>();
        this.gameLog = new CopyOnWriteArrayList<>();
        this.gameRunning = false;
        this.gameStartTime = 0;
    }

    public void startGame() {
        gameRunning = true;
        gameStartTime = System.currentTimeMillis();
        gameLog.add("Игра началась в " + new Date(gameStartTime));
    }

    public void stopGame() {
        gameRunning = false;
        gameLog.add("Игра завершена в " + new Date(System.currentTimeMillis()));
    }

    public void addShip(Ship ship) {
        if (ships.size() < maxPlayers) {
            ships.put(ship.getId(), ship);
            scores.put(ship.getId(), 0);
            gameLog.add("Игрок " + ship.getName() + " присоединился к игре");
        }
    }

    public void removeShip(String shipId) {
        Ship ship = ships.remove(shipId);
        if (ship != null) {
            gameLog.add("Игрок " + ship.getName() + " покинул игру");
        }
        scores.remove(shipId);
    }

    public Ship getShip(String shipId) {
        return ships.get(shipId);
    }
    public Collection<Ship> getAllShips() {
        return ships.values();
    }
    public void addProjectile(Projectile projectile) {
        projectiles.add(projectile);
    }
    public void removeProjectile(String projectileId) {
        projectiles.removeIf(p -> p.getId().equals(projectileId));
    }
    public void removeProjectile(Projectile projectile) {
        projectiles.remove(projectile);
    }
    public List<Projectile> getProjectiles() {
        return new ArrayList<>(projectiles);
    }
    public void updateScores(String shipId, int points) {
        scores.put(shipId, scores.getOrDefault(shipId, 0) + points);
    }
    public int getScore(String shipId) {
        return scores.getOrDefault(shipId, 0);
    }
    public Map<String, Integer> getScoreboard() {
        return new HashMap<>(scores);
    }
    public void addGameLog(String message) {
        gameLog.add(new Date() + ": " + message);
    }
    public List<String> getGameLog() {
        return new ArrayList<>(gameLog);
    }
    public void clearExpiredProjectiles() {
        projectiles.removeIf(p -> p.isExpired() || p.isOutOfBounds(800, 600));
    }

    public void checkCollisions() {
        // Проверка столкновений снарядов с кораблями
        for (Projectile projectile : projectiles) {
            for (Ship ship : ships.values()) {
                if (ship.isAlive() && projectile.collidesWith(ship) &&
                        !projectile.getOwnerId().equals(ship.getId())) {

                    ship.takeDamage(projectile.getDamage());
                    addGameLog(ship.getName() + " получил урон от " +
                            getShip(projectile.getOwnerId()).getName());

                    // Начисляем очки стрелявшему
                    if (ship.getHealth() <= 0) {
                        updateScores(projectile.getOwnerId(), 100);
                        addGameLog(getShip(projectile.getOwnerId()).getName() +
                                " уничтожил " + ship.getName());
                    } else {
                        updateScores(projectile.getOwnerId(), 10);
                    }

                    projectile.setLifetime(0);
                }
            }
        }

        // Проверка столкновений кораблей друг с другом
        List<Ship> shipList = new ArrayList<>(ships.values());
        for (int i = 0; i < shipList.size(); i++) {
            for (int j = i + 1; j < shipList.size(); j++) {
                Ship ship1 = shipList.get(i);
                Ship ship2 = shipList.get(j);

                if (ship1.isAlive() && ship2.isAlive()) {
                    double distance = ship1.getPosition().distance(ship2.getPosition());
                    if (distance < 30) { // Если корабли слишком близко
                        ship1.takeDamage(5);
                        ship2.takeDamage(5);
                        addGameLog(ship1.getName() + " столкнулся с " + ship2.getName());
                    }
                }
            }
        }
    }

    public void updateAll() {
        // Обновляем позиции всех кораблей
        for (Ship ship : ships.values()) {
            if (ship.isAlive()) {
                ship.updatePosition();
            }
        }

        // Обновляем позиции всех снарядов
        for (Projectile projectile : projectiles) {
            projectile.update();
        }

        // Проверяем столкновения
        checkCollisions();

        // Удаляем старые снаряды
        clearExpiredProjectiles();
    }

    // Геттеры
    public long getGameStartTime() { return gameStartTime; }
    public boolean isGameRunning() { return gameRunning; }
    public String getGameId() { return gameId; }
    public int getMaxPlayers() { return maxPlayers; }
    public int getPlayerCount() { return ships.size(); }
    public long getGameDuration() {
        return gameRunning ? System.currentTimeMillis() - gameStartTime : 0;
    }

    // Сеттеры
    public void setGameRunning(boolean gameRunning) { this.gameRunning = gameRunning; }
    public void setGameId(String gameId) { this.gameId = gameId; }
    public void setMaxPlayers(int maxPlayers) { this.maxPlayers = maxPlayers; }

    @Override
    public String toString() {
        return String.format("GameState{id='%s', players=%d, running=%s, duration=%d}",
                gameId, ships.size(), gameRunning, getGameDuration());
    }

    public String toSummaryString() {
        StringBuilder sb = new StringBuilder();
        sb.append(" ИГРА ").append(gameId).append("\n");
        sb.append("Статус: ").append(gameRunning ? "В процессе" : "Завершена").append("\n");
        sb.append("Игроков: ").append(ships.size()).append("/").append(maxPlayers).append("\n");
        sb.append("Длительность: ").append(getGameDuration() / 1000).append(" сек\n");
        sb.append("Снарядов: ").append(projectiles.size()).append("\n");

        if (!scores.isEmpty()) {
            sb.append("\n Таблица результатов \n");
            scores.entrySet().stream()
                    .sorted((a, b) -> b.getValue() - a.getValue())
                    .forEach(entry -> {
                        Ship ship = ships.get(entry.getKey());
                        if (ship != null) {
                            sb.append(ship.getName()).append(": ").append(entry.getValue())
                                    .append(" очков, здоровье: ").append(ship.getHealth()).append("\n");
                        }
                    });
        }

        return sb.toString();
    }
}