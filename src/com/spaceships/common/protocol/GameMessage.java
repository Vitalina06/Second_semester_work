package com.spaceships.common.protocol;

import java.io.Serializable;
import com.spaceships.common.Constants;
import java.util.HashMap;
import java.util.Map;

public class GameMessage implements Serializable {
    private MessageType type;
    private String playerId;
    private Map<String, String> data;
    private long timestamp;
    private int protocolVersion;

    public GameMessage(MessageType type, String playerId) {
        this(type, playerId, new HashMap<>());
    }

    public GameMessage(MessageType type, String playerId, Map<String, String> data) {
        this.type = type;
        this.playerId = playerId;
        this.data = data != null ? new HashMap<>(data) : new HashMap<>();
        this.timestamp = System.currentTimeMillis();
        this.protocolVersion = Constants.PROTOCOL_VERSION;
    }

    public static GameMessage createJoinMessage(String playerId, String playerName, int colorIndex) {
        Map<String, String> data = new HashMap<>();
        data.put("name", playerName);
        data.put("color", String.valueOf(colorIndex));
        return new GameMessage(MessageType.PLAYER_JOIN, playerId, data);
    }

    public static GameMessage createShipUpdate(String playerId, int x, int y, double angle, double velocity, int health) {
        Map<String, String> data = new HashMap<>();
        data.put("x", String.valueOf(x));
        data.put("y", String.valueOf(y));
        data.put("angle", String.valueOf(angle));
        data.put("velocity", String.valueOf(velocity));
        data.put("health", String.valueOf(health));
        return new GameMessage(MessageType.SHIP_UPDATE, playerId, data);
    }

    public static GameMessage createProjectileFired(String playerId, int x, int y, double angle, int damage) {
        Map<String, String> data = new HashMap<>();
        data.put("x", String.valueOf(x));
        data.put("y", String.valueOf(y));
        data.put("angle", String.valueOf(angle));
        data.put("damage", String.valueOf(damage));
        return new GameMessage(MessageType.PROJECTILE_FIRED, playerId, data);
    }

    public static GameMessage createGameState(String gameId, boolean running, int playerCount, long gameTime) {
        Map<String, String> data = new HashMap<>();
        data.put("gameId", gameId);
        data.put("running", String.valueOf(running));
        data.put("players", String.valueOf(playerCount));
        data.put("gameTime", String.valueOf(gameTime));
        return new GameMessage(MessageType.GAME_STATE, "SERVER", data);
    }

    public static GameMessage createChatMessage(String playerId, String message) {
        Map<String, String> data = new HashMap<>();
        data.put("text", message);
        return new GameMessage(MessageType.CHAT_MESSAGE, playerId, data);
    }

    public static GameMessage createPlayerHit(String shooterId, String targetId, int damage) {
        Map<String, String> data = new HashMap<>();
        data.put("shooter", shooterId);
        data.put("target", targetId);
        data.put("damage", String.valueOf(damage));
        return new GameMessage(MessageType.PLAYER_HIT, shooterId, data);
    }

    public static GameMessage createScoreUpdate(String playerId, int score) {
        Map<String, String> data = new HashMap<>();
        data.put("score", String.valueOf(score));
        return new GameMessage(MessageType.SCORE_UPDATE, playerId, data);
    }

    public static GameMessage createErrorMessage(String errorCode, String description) {
        Map<String, String> data = new HashMap<>();
        data.put("code", errorCode);
        data.put("desc", description);
        return new GameMessage(MessageType.ERROR, "SERVER", data);
    }

    // Геттеры и сеттеры
    public MessageType getType() { return type; }
    public String getPlayerId() { return playerId; }
    public Map<String, String> getData() { return new HashMap<>(data); }
    public String getData(String key) { return data.get(key); }
    public long getTimestamp() { return timestamp; }
    public int getProtocolVersion() { return protocolVersion; }
    public void setData(String key, String value) {
        data.put(key, value);
    }
    public void setProtocolVersion(int version) {
        this.protocolVersion = version;
    }
    public boolean hasData(String key) {
        return data.containsKey(key);
    }

    public int getIntData(String key, int defaultValue) {
        try {
            return Integer.parseInt(data.get(key));
        } catch (NumberFormatException | NullPointerException e) {
            return defaultValue;
        }
    }

    public double getDoubleData(String key, double defaultValue) {
        try {
            return Double.parseDouble(data.get(key));
        } catch (NumberFormatException | NullPointerException e) {
            return defaultValue;
        }
    }

    public boolean getBooleanData(String key, boolean defaultValue) {
        try {
            return Boolean.parseBoolean(data.get(key));
        } catch (NullPointerException e) {
            return defaultValue;
        }
    }

    @Override
    public String toString() {
        return "GameMessage{" +
                "type=" + type +
                ", playerId='" + playerId + '\'' +
                ", data=" + data +
                ", timestamp=" + timestamp +
                ", version=" + protocolVersion +
                '}';
    }
}