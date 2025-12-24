package com.spaceships.common.protocol;

import java.util.HashMap;
import com.spaceships.common.Constants;
import java.util.Map;

public class MessageParser {

    public static GameMessage parse(String message) {
        if (message == null || message.isEmpty()) {
            return null;
        }

        String[] parts = message.split("\\|", 5);
        if (parts.length < 5) {
            return null;
        }

        try {
            // Парсим версию протокола
            int version = Integer.parseInt(parts[0]);

            // Парсим тип сообщения
            MessageType type = MessageType.valueOf(parts[1]);

            // Получаем ID игрока
            String playerId = parts[2];

            // Парсим timestamp
            long timestamp = Long.parseLong(parts[3]);

            // Парсим данные
            Map<String, String> data = parseData(parts[4]);

            // Создаем сообщение
            GameMessage gameMessage = new GameMessage(type, playerId, data);
            gameMessage.setProtocolVersion(version);

            return gameMessage;

        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка парсинга сообщения: " + e.getMessage());
            return null;
        }
    }

    public static String serialize(GameMessage message) {
        if (message == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        // Версия протокола
        sb.append(message.getProtocolVersion()).append("|");

        // Тип сообщения
        sb.append(message.getType().name()).append("|");

        // ID игрока
        sb.append(message.getPlayerId()).append("|");

        // Timestamp
        sb.append(message.getTimestamp()).append("|");

        // Данные
        sb.append(serializeData(message.getData()));

        return sb.toString();
    }

    private static Map<String, String> parseData(String dataString) {
        Map<String, String> data = new HashMap<>();

        if (dataString == null || dataString.isEmpty()) {
            return data;
        }

        String[] pairs = dataString.split(";");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                // Декодируем специальные символы
                String key = decode(keyValue[0]);
                String value = decode(keyValue[1]);
                data.put(key, value);
            }
        }

        return data;
    }

    private static String serializeData(Map<String, String> data) {
        if (data == null || data.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        boolean first = true;

        for (Map.Entry<String, String> entry : data.entrySet()) {
            if (!first) {
                sb.append(";");
            }
            // Кодируем специальные символы
            sb.append(encode(entry.getKey()))
                    .append("=")
                    .append(encode(entry.getValue()));
            first = false;
        }

        return sb.toString();
    }

    private static String encode(String str) {
        if (str == null) return "";
        return str.replace("%", "%25")
                .replace("|", "%7C")
                .replace("=", "%3D")
                .replace(";", "%3B");
    }

    private static String decode(String str) {
        if (str == null) return "";
        return str.replace("%3B", ";")
                .replace("%3D", "=")
                .replace("%7C", "|")
                .replace("%25", "%");
    }

    public static boolean isValid(GameMessage message) {
        if (message == null) return false;
        if (message.getType() == null) return false;
        if (message.getPlayerId() == null || message.getPlayerId().isEmpty()) return false;
        if (message.getProtocolVersion() != Constants.PROTOCOL_VERSION) return false;

        // Проверяем обязательные поля для каждого типа сообщения
        return validateMessageContent(message);
    }

    private static boolean validateMessageContent(GameMessage message) {
        switch (message.getType()) {
            case PLAYER_JOIN:
                return message.hasData("name") && message.hasData("color");
            case SHIP_UPDATE:
                return message.hasData("x") && message.hasData("y") &&
                        message.hasData("angle") && message.hasData("health");
            case PROJECTILE_FIRED:
                return message.hasData("x") && message.hasData("y") &&
                        message.hasData("angle");
            case GAME_STATE:
                return message.hasData("gameId") && message.hasData("running");
            case CHAT_MESSAGE:
                return message.hasData("text");
            case PLAYER_HIT:
                return message.hasData("shooter") && message.hasData("target") &&
                        message.hasData("damage");
            case SCORE_UPDATE:
                return message.hasData("score");
            case ERROR:
                return message.hasData("code");
            default:
                return true;
        }
    }

    public static String createErrorMessageString(String errorCode, String description) {
        GameMessage errorMsg = GameMessage.createErrorMessage(errorCode, description);
        return serialize(errorMsg);
    }
}