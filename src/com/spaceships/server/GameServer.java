package com.spaceships.server;

import com.spaceships.common.Constants;
import com.spaceships.common.model.GameState;
import com.spaceships.common.protocol.*;
import com.spaceships.common.model.Ship;
import com.spaceships.common.model.Projectile;
import java.awt.Color;
import java.awt.Point;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class GameServer {
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private Map<String, ClientHandler> clients;
    private GameState gameState;
    private Thread gameLoopThread;
    private boolean isRunning;
    private String serverId;
    private Map<String, String> playerNames;
    private Map<String, Integer> playerColors;
    private Map<String, Ship> playerShips;
    private List<Projectile> projectiles;

    // Локальные константы
    private static final String ERR_SERVER_FULL = "ERR002";
    private static final String ERR_PLAYER_EXISTS = "ERR003";
    private static final String ERR_INVALID_MESSAGE = "ERR001";
    private static final String ERR_INVALID_DATA = "ERR006";

    public GameServer(int port) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.threadPool = Executors.newCachedThreadPool();
        this.clients = new ConcurrentHashMap<>();
        this.gameState = new GameState();
        this.isRunning = true;
        this.serverId = "server_" + System.currentTimeMillis();
        this.playerNames = new ConcurrentHashMap<>();
        this.playerColors = new ConcurrentHashMap<>();
        this.playerShips = new ConcurrentHashMap<>();
        this.projectiles = new CopyOnWriteArrayList<>();

        System.out.println("Server started on port " + port);
        System.out.println("Server ID: " + serverId);
    }

    public void start() {
        startGameLoop();
        startAcceptingConnections();
    }

    private void startGameLoop() {
        gameLoopThread = new Thread(() -> {
            while (isRunning) {
                try {
                    updateGameState();
                    broadcastGameState();
                    Thread.sleep(Constants.GAME_TICK_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    System.err.println("Error in game loop: " + e.getMessage());
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        });
        gameLoopThread.start();
        System.out.println("Game loop started");
    }

    private void startAcceptingConnections() {
        threadPool.execute(() -> {
            while (isRunning && !serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    handleNewConnection(clientSocket);
                } catch (IOException e) {
                    if (isRunning) {
                        System.out.println("Error accepting connection: " + e.getMessage());
                    }
                }
            }
        });
    }

    private void handleNewConnection(Socket clientSocket) {
        String clientId = generateClientId();

        try {
            if (clients.size() >= Constants.MAX_CONNECTIONS) {
                sendErrorMessage(clientSocket, ERR_SERVER_FULL,
                        "Server full. Max players: " + Constants.MAX_CONNECTIONS);
                clientSocket.close();
                return;
            }

            ClientHandler clientHandler = new ClientHandler(clientSocket, clientId, this);
            clients.put(clientId, clientHandler);
            threadPool.execute(clientHandler);

            System.out.println("New connection: " + clientId + " (" +
                    clientSocket.getInetAddress() + ")");

        } catch (IOException e) {
            System.out.println("Connection handling error: " + e.getMessage());
        }
    }

    private void sendErrorMessage(Socket socket, String errorCode, String description) {
        try {
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            GameMessage errorMessage = GameMessage.createErrorMessage(errorCode, description);
            out.println(MessageParser.serialize(errorMessage));
        } catch (IOException e) {
            System.err.println("Failed to send error message: " + e.getMessage());
        }
    }

    private String generateClientId() {
        return "player_" + System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    public void registerPlayer(String clientId, String playerName, int colorIndex) {
        playerNames.put(clientId, playerName);
        playerColors.put(clientId, colorIndex % Constants.PLAYER_COLORS.length);

        Ship ship = createPlayerShip(clientId, playerName, colorIndex);
        playerShips.put(clientId, ship);
        gameState.addShip(ship);

        System.out.println("Player registered: " + playerName + " (ID: " + clientId + ")");
        sendAllPlayersToNewClient(clientId);
        broadcastPlayerJoin(clientId, playerName, colorIndex);
        sendGameStateToClient(clientId);
    }

    private void sendAllPlayersToNewClient(String newClientId) {
        ClientHandler newClient = clients.get(newClientId);
        if (newClient == null) return;

        // Отправляем информацию о всех уже подключенных игроках
        for (Map.Entry<String, String> entry : playerNames.entrySet()) {
            String existingId = entry.getKey();
            String existingName = entry.getValue();

            if (!existingId.equals(newClientId)) {
                Integer color = playerColors.get(existingId);
                if (color == null) color = 0;

                // Отправляем JOIN сообщение для существующего игрока
                GameMessage joinMsg = GameMessage.createJoinMessage(
                        existingId, existingName, color);
                newClient.sendMessage(joinMsg);

                // Отправляем текущую позицию существующего игрока
                Ship existingShip = playerShips.get(existingId);
                if (existingShip != null) {
                    Point pos = existingShip.getPosition();
                    GameMessage posMsg = GameMessage.createShipUpdate(
                            existingId,
                            pos.x, pos.y,
                            existingShip.getAngle(),
                            existingShip.getVelocity(),
                            existingShip.getHealth()
                    );
                    newClient.sendMessage(posMsg);
                }
            }
        }
    }

    private void broadcastPlayerJoin(String newClientId, String playerName, int colorIndex) {
        // Уведомляем всех существующих игроков о новом игроке
        GameMessage joinMsg = GameMessage.createJoinMessage(newClientId, playerName, colorIndex);
        broadcast(joinMsg, newClientId); // всем, кроме нового игрока

        // Сообщение в чат
        broadcast(GameMessage.createChatMessage("SERVER",
                playerName + " joined the game"), newClientId);
    }

    private void sendGameStateToClient(String clientId) {
        ClientHandler client = clients.get(clientId);
        if (client == null) return;

        GameMessage gameStateMsg = GameMessage.createGameState(
                gameState.getGameId(),
                gameState.isGameRunning(),
                gameState.getPlayerCount(),
                gameState.getGameDuration()
        );
        client.sendMessage(gameStateMsg);
    }

    private Ship createPlayerShip(String clientId, String playerName, int colorIndex) {
        Random rand = new Random(clientId.hashCode());
        int x = 100 + rand.nextInt(Constants.GAME_WIDTH - 200);
        int y = 100 + rand.nextInt(Constants.GAME_HEIGHT - 200);

        Color color = Constants.PLAYER_COLORS[colorIndex % Constants.PLAYER_COLORS.length];
        return new Ship(clientId, playerName, new Point(x, y), color);
    }

    public void broadcast(GameMessage message) {
        broadcast(message, null);
    }

    public void broadcast(GameMessage message, String excludeClientId) {
        String serializedMessage = MessageParser.serialize(message);
        broadcastRaw(serializedMessage, excludeClientId);
    }

    public void broadcastRaw(String message, String excludeClientId) {
        if (message == null || message.isEmpty()) return;

        synchronized (clients) {
            for (Map.Entry<String, ClientHandler> entry : clients.entrySet()) {
                String clientId = entry.getKey();
                ClientHandler client = entry.getValue();

                if (excludeClientId == null || !excludeClientId.equals(clientId)) {
                    client.sendMessage(message);
                }
            }
        }
    }

    private void updateGameState() {
        if (!gameState.isGameRunning() && clients.size() >= 1) {
            gameState.startGame();
            broadcast(GameMessage.createChatMessage("SERVER", "Game started!"));
            System.out.println("Game started automatically");
        }

        if (gameState.isGameRunning()) {
            updateProjectiles();
            checkProjectileCollisions();
            cleanupOldProjectiles();
            updateShipPositions();
        }
    }

    private void updateProjectiles() {
        for (Projectile projectile : projectiles) {
            projectile.update();
        }
    }

    private void checkProjectileCollisions() {
        List<Projectile> projectilesToRemove = new ArrayList<>();

        for (Projectile projectile : projectiles) {
            for (Ship ship : playerShips.values()) {
                if (ship.isAlive() && !projectile.getOwnerId().equals(ship.getId())) {
                    double distance = projectile.getPosition().distance(ship.getPosition());
                    if (distance < 30) {
                        int damage = projectile.getDamage();

                        // Получаем имена игроков
                        String shooterName = playerNames.get(projectile.getOwnerId());
                        String targetName = playerNames.get(ship.getId());

                        if (shooterName == null) shooterName = "Unknown";
                        if (targetName == null) targetName = "Unknown";

                        // Наносим урон
                        ship.takeDamage(damage);

                        System.out.println("HIT: " + shooterName + " -> " + targetName +
                                " damage: " + damage + " health: " + ship.getHealth());

                        // Отправляем сообщение о попадании игрокам
                        GameMessage hitMsg = GameMessage.createPlayerHit(
                                projectile.getOwnerId(),
                                ship.getId(),
                                damage
                        );
                        broadcast(hitMsg);
                        broadcast(GameMessage.createChatMessage("SERVER",
                                shooterName + " hit " + targetName + " for " + damage + " damage"));

                        // Если корабль уничтожен
                        if (!ship.isAlive()) {
                            GameMessage deathMsg = new GameMessage(MessageType.PLAYER_DIED, ship.getId());
                            broadcast(deathMsg);

                            broadcast(GameMessage.createChatMessage("SERVER",
                                    targetName + " was destroyed by " + shooterName));

                            Ship shooter = playerShips.get(projectile.getOwnerId());
                            if (shooter != null) {
                                shooter.addScore(100);
                                broadcast(GameMessage.createScoreUpdate(shooter.getId(), shooter.getScore()));
                            }
                        }

                        projectilesToRemove.add(projectile);
                        break;
                    }
                }
            }
        }

        // Удаляем снаряды, которые попали в корабли
        projectiles.removeAll(projectilesToRemove);
    }

    private void cleanupOldProjectiles() {
        projectiles.removeIf(projectile ->
                projectile.isOutOfBounds(Constants.GAME_WIDTH, Constants.GAME_HEIGHT) ||
                        projectile.isExpired()
        );
    }

    private void updateShipPositions() {
        for (Ship ship : playerShips.values()) {
            if (ship.isAlive()) {
                ship.updatePosition();

                Point pos = ship.getPosition();
                pos.x = Math.max(0, Math.min(pos.x, Constants.GAME_WIDTH));
                pos.y = Math.max(0, Math.min(pos.y, Constants.GAME_HEIGHT));
                ship.setPosition(pos);
            }
        }
    }

    private void broadcastGameState() {
        for (Ship ship : playerShips.values()) {
            if (ship.isAlive()) {
                Point pos = ship.getPosition();
                GameMessage updateMsg = GameMessage.createShipUpdate(
                        ship.getId(),
                        pos.x, pos.y,
                        ship.getAngle(),
                        ship.getVelocity(),
                        ship.getHealth()
                );
                broadcast(updateMsg);
            }
        }
    }

    public void processMessage(String clientId, GameMessage message) {
        if (!MessageParser.isValid(message)) {
            sendToClient(clientId, GameMessage.createErrorMessage(
                    ERR_INVALID_MESSAGE, "Invalid message format"));
            return;
        }

        try {
            switch (message.getType()) {
                case PLAYER_JOIN:
                    handlePlayerJoin(clientId, message);
                    break;
                case SHIP_UPDATE:
                    handleShipUpdate(clientId, message);
                    break;
                case PROJECTILE_FIRED:
                    handleProjectileFired(clientId, message);
                    break;
                case CHAT_MESSAGE:
                    handleChatMessage(clientId, message);
                    break;
                case PING:
                    handlePing(clientId);
                    break;
                default:
                    broadcast(message, clientId);
                    break;
            }
        } catch (Exception e) {
            System.err.println("Error processing message from " + clientId + ": " + e.getMessage());
            sendToClient(clientId, GameMessage.createErrorMessage(
                    ERR_INVALID_DATA, "Message processing error"));
        }
    }

    private void handlePlayerJoin(String clientId, GameMessage message) {
        String playerName = message.getData("name");
        int colorIndex = message.getIntData("color", 0);

        // Проверяем уникальность имени
        if (playerNames.containsValue(playerName)) {
            sendToClient(clientId, GameMessage.createErrorMessage(
                    ERR_PLAYER_EXISTS, "Player with this name already exists"));
            return;
        }

        registerPlayer(clientId, playerName, colorIndex);

        // Приветственное сообщение
        sendToClient(clientId, GameMessage.createChatMessage("SERVER",
                "Welcome, " + playerName + "!"));
    }

    private void handleShipUpdate(String clientId, GameMessage message) {
        Ship ship = playerShips.get(clientId);
        if (ship == null || !ship.isAlive()) return;

        // Обновляем состояние корабля
        int x = message.getIntData("x", ship.getPosition().x);
        int y = message.getIntData("y", ship.getPosition().y);
        double angle = message.getDoubleData("angle", ship.getAngle());
        double velocity = message.getDoubleData("velocity", ship.getVelocity());
        int health = message.getIntData("health", ship.getHealth());

        ship.setPosition(new Point(x, y));
        ship.setAngle(angle);
        ship.setVelocity(velocity);
        ship.setHealth(health);

        // Рассылаем обновление всем, кроме отправителя
        broadcast(message, clientId);
    }

    private void handleProjectileFired(String clientId, GameMessage message) {
        Ship ship = playerShips.get(clientId);
        if (ship == null || !ship.isAlive() || !ship.canShoot()) return;

        // Получаем параметры выстрела
        int x = message.getIntData("x", 0);
        int y = message.getIntData("y", 0);
        double angle = message.getDoubleData("angle", 0);
        int damage = message.getIntData("damage", 25);

        // Создаем снаряд
        Projectile projectile = new Projectile(clientId, new Point(x, y), angle);
        projectile.setDamage(damage);
        projectiles.add(projectile);

        System.out.println("SHOT: " + playerNames.get(clientId) +
                " at (" + x + "," + y + ") angle: " + angle);

        // Рассылаем сообщение о выстреле игрокам
        broadcast(message);
        ship.setLastShotTime(System.currentTimeMillis());
    }

    private void handleChatMessage(String clientId, GameMessage message) {
        String playerName = playerNames.get(clientId);
        String text = message.getData("text");

        if (playerName != null && text != null && !text.trim().isEmpty()) {
            if (text.length() > 200) {
                text = text.substring(0, 200) + "...";
            }

            GameMessage chatMsg = GameMessage.createChatMessage(playerName, text);
            broadcast(chatMsg, null);

            System.out.println("Chat [" + playerName + "]: " + text);
        }
    }

    private void handlePing(String clientId) {
        GameMessage pongMsg = new GameMessage(MessageType.PONG, clientId);
        sendToClient(clientId, pongMsg);
    }

    public void sendToClient(String clientId, String message) {
        ClientHandler client = clients.get(clientId);
        if (client != null) {
            client.sendMessage(message);
        }
    }

    public void sendToClient(String clientId, GameMessage message) {
        sendToClient(clientId, MessageParser.serialize(message));
    }

    public void removeClient(String clientId) {
        ClientHandler client = clients.remove(clientId);
        if (client != null) {
            String playerName = playerNames.remove(clientId);
            playerColors.remove(clientId);
            playerShips.remove(clientId);

            gameState.removeShip(clientId);

            if (playerName != null) {
                // Уведомляем всех об уходе игрока
                broadcast(GameMessage.createChatMessage("SERVER",
                        playerName + " left the game"), clientId);

                // Отправляем сообщение
                GameMessage leftMsg = new GameMessage(MessageType.PLAYER_LEFT, clientId);
                broadcast(leftMsg, clientId);

                System.out.println("Player disconnected: " + playerName + " (ID: " + clientId + ")");
            }

            if (clients.size() < 1 && gameState.isGameRunning()) {
                gameState.stopGame();
                System.out.println("Game stopped: no players");
            }
        }
    }
    public GameState getGameState() {
        return gameState;
    }
    public boolean isGameRunning() {
        return gameState != null && gameState.isGameRunning();
    }
    public long getGameDuration() {
        return gameState != null ? gameState.getGameDuration() / 1000 : 0;
    }
    public Map<String, String> getPlayerNames() {
        return new HashMap<>(playerNames);
    }
    public Integer getPlayerColor(String playerId) {
        return playerColors.get(playerId);
    }
    public int getConnectedPlayers() {
        return clients.size();
    }

    public void shutdown() {
        System.out.println("Shutting down server...");

        isRunning = false;

        if (gameLoopThread != null && gameLoopThread.isAlive()) {
            gameLoopThread.interrupt();
        }

        for (ClientHandler client : clients.values()) {
            client.disconnect();
        }
        clients.clear();

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing server socket: " + e.getMessage());
        }

        if (threadPool != null) {
            threadPool.shutdownNow();
        }
        System.out.println("Server stopped");
    }
}