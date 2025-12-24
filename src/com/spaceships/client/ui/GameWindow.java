package com.spaceships.client.ui;

import com.spaceships.client.GameClient;
import com.spaceships.common.Constants;
import com.spaceships.common.protocol.*;
import com.spaceships.common.model.*;
import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GameWindow extends JFrame {
    private GameClient gameClient;
    private SpacePanel spacePanel;
    private ControlPanel controlPanel;
    private JTextArea chatArea;
    private JTextField chatInput;
    private JLabel statusLabel;
    private javax.swing.Timer gameTimer;
    private javax.swing.Timer uiTimer;
    private Map<String, Ship> remoteShips;
    private Map<String, Projectile> projectiles;
    private Ship localShip;
    private boolean keysPressed[];
    private String playerName;
    private int playerColorIndex;
    private boolean isFocused;
    private boolean isLoggedIn;

    public GameWindow(String serverAddress, int port, String playerName, int colorIndex) {
        this.playerName = playerName;
        this.playerColorIndex = colorIndex;
        this.remoteShips = new ConcurrentHashMap<>();
        this.projectiles = new ConcurrentHashMap<>();
        this.keysPressed = new boolean[256];
        this.isFocused = true;
        this.isLoggedIn = false;

        setupWindow();
        setupNetwork(serverAddress, port);
        setupTimers();
        setupKeyListeners();
        setupFocusHandling();

        setVisible(true);
    }

    private void setupWindow() {
        setTitle(Constants.GAME_TITLE + " - " + playerName);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        spacePanel = new SpacePanel();
        add(spacePanel, BorderLayout.CENTER);

        controlPanel = new ControlPanel();
        setupControlPanelListeners();
        add(controlPanel, BorderLayout.WEST);

        JPanel chatPanel = createChatPanel();
        add(chatPanel, BorderLayout.SOUTH);

        statusLabel = new JLabel("Status: Connecting...");
        statusLabel.setBorder(BorderFactory.createEtchedBorder());
        add(statusLabel, BorderLayout.NORTH);

        setSize(Constants.GAME_WIDTH + 250, Constants.GAME_HEIGHT + 150);
        setLocationRelativeTo(null);
        setResizable(false);
    }

    private void setupFocusHandling() {
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                isFocused = true;
                requestFocusInWindow();
            }

            @Override
            public void windowLostFocus(WindowEvent e) {
                isFocused = false;
                Arrays.fill(keysPressed, false);
            }
        });

        KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .addKeyEventDispatcher(new KeyEventDispatcher() {
                    @Override
                    public boolean dispatchKeyEvent(KeyEvent e) {
                        if (e.getKeyCode() == KeyEvent.VK_ESCAPE && e.getID() == KeyEvent.KEY_PRESSED) {
                            requestFocusInWindow();
                            return true;
                        }
                        return false;
                    }
                });
    }

    private JPanel createChatPanel() {
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setBorder(BorderFactory.createTitledBorder("Chat"));
        chatPanel.setPreferredSize(new Dimension(0, 150));

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(chatArea);

        chatInput = new JTextField();
        chatInput.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {}

            @Override
            public void focusLost(FocusEvent e) {
                SwingUtilities.invokeLater(() -> {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                    requestFocusInWindow();
                });
            }
        });

        chatInput.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    sendChatMessage();
                }
            }
        });

        JButton sendButton = new JButton("Send");
        sendButton.addActionListener(e -> sendChatMessage());

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.add(chatInput, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        chatPanel.add(scrollPane, BorderLayout.CENTER);
        chatPanel.add(inputPanel, BorderLayout.SOUTH);

        return chatPanel;
    }

    private void setupControlPanelListeners() {
        controlPanel.setConnectListener(e -> {
            JOptionPane.showMessageDialog(this,
                    "Restart client to connect",
                    "Info", JOptionPane.INFORMATION_MESSAGE);
            requestFocusInWindow();
        });

        controlPanel.setDisconnectListener(e -> {
            disconnectFromServer();
            requestFocusInWindow();
        });

        controlPanel.setFireListener(e -> {
            fireProjectile();
            requestFocusInWindow();
        });

        controlPanel.setSpeedListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                JSlider source = (JSlider) e.getSource();
                if (!source.getValueIsAdjusting() && localShip != null) {
                    localShip.setVelocity(source.getValue() / 20.0);
                }
                requestFocusInWindow();
            }
        });

        controlPanel.setSettingsListener(e -> {
            showSettingsDialog();
            requestFocusInWindow();
        });
    }

    private void setupNetwork(String serverAddress, int port) {
        try {
            gameClient = new GameClient(serverAddress, port);

            if (gameClient.login(playerName, playerColorIndex)) {
                statusLabel.setText("Status: Connected to " + serverAddress + ":" + port);
                statusLabel.setForeground(Color.GREEN);
                controlPanel.setConnected(true);
                isLoggedIn = true;

                createLocalShip();
                startMessageProcessor();
            } else {
                statusLabel.setText("Status: Login failed");
                statusLabel.setForeground(Color.RED);
                JOptionPane.showMessageDialog(this,
                        "Failed to login. Name might be taken.",
                        "Login Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (Exception e) {
            statusLabel.setText("Status: Connection error");
            statusLabel.setForeground(Color.RED);
            JOptionPane.showMessageDialog(this,
                    "Connection failed: " + e.getMessage(),
                    "Connection Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createLocalShip() {
        Random rand = new Random();
        int x = 100 + rand.nextInt(Constants.GAME_WIDTH - 200);
        int y = 100 + rand.nextInt(Constants.GAME_HEIGHT - 200);

        Color color = Constants.PLAYER_COLORS[playerColorIndex % Constants.PLAYER_COLORS.length];
        localShip = new Ship(gameClient.getPlayerId(), playerName, new Point(x, y), color);
        spacePanel.setLocalShip(localShip);

        // Отправляем начальную позицию
        if (gameClient.isConnected()) {
            gameClient.sendShipUpdate(x, y, localShip.getAngle(), 0, localShip.getHealth());
        }
    }

    private void startMessageProcessor() {
        Thread messageThread = new Thread(() -> {
            while (gameClient != null && gameClient.isConnected()) {
                try {
                    GameMessage message = gameClient.pollMessage();
                    if (message != null) {
                        processIncomingMessage(message);
                    } else {
                        Thread.sleep(10);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        messageThread.setDaemon(true);
        messageThread.start();
    }

    private void processIncomingMessage(GameMessage message) {
        SwingUtilities.invokeLater(() -> {
            System.out.println("Received message: " + message.getType());

            switch (message.getType()) {
                case CHAT_MESSAGE:
                    handleChatMessage(message);
                    break;
                case PLAYER_JOIN:
                    handlePlayerJoin(message);
                    break;
                case SHIP_UPDATE:
                    handleShipUpdate(message);
                    break;
                case PROJECTILE_FIRED:
                    handleProjectileFired(message);
                    break;
                case PLAYER_HIT:
                    handlePlayerHit(message);
                    break;
                case PLAYER_LEFT:
                    handlePlayerLeft(message);
                    break;
                case PLAYER_DIED:
                    handlePlayerDied(message);
                    break;
                case GAME_STATE:
                    handleGameState(message);
                    break;
                case SCORE_UPDATE:
                    handleScoreUpdate(message);
                    break;
                case ERROR:
                    handleErrorMessage(message);
                    break;
                default:
                    System.out.println("Unhandled message type: " + message.getType());
                    break;
            }
        });
    }

    private void handleChatMessage(GameMessage message) {
        String sender = message.getPlayerId();
        String text = message.getData("text");
        chatArea.append("[" + sender + "]: " + text + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void handlePlayerJoin(GameMessage message) {
        String playerId = message.getPlayerId();
        String name = message.getData("name");
        int colorIndex = message.getIntData("color", 0);

        if (playerId.equals(gameClient.getPlayerId())) {
            return;
        }

        Color color = Constants.PLAYER_COLORS[colorIndex % Constants.PLAYER_COLORS.length];

        Random rand = new Random(playerId.hashCode());
        int x = 100 + rand.nextInt(Constants.GAME_WIDTH - 200);
        int y = 100 + rand.nextInt(Constants.GAME_HEIGHT - 200);

        Ship ship = new Ship(playerId, name, new Point(x, y), color);
        remoteShips.put(playerId, ship);
        spacePanel.setRemoteShips(remoteShips);

        chatArea.append("Player " + name + " joined the game\n");
        spacePanel.repaint();
    }

    private void handleShipUpdate(GameMessage message) {
        String playerId = message.getPlayerId();

        if (playerId.equals(gameClient.getPlayerId())) {
            if (localShip != null) {
                int x = message.getIntData("x", localShip.getPosition().x);
                int y = message.getIntData("y", localShip.getPosition().y);
                double angle = message.getDoubleData("angle", localShip.getAngle());
                double velocity = message.getDoubleData("velocity", localShip.getVelocity());
                int health = message.getIntData("health", localShip.getHealth());

                localShip.setPosition(new Point(x, y));
                localShip.setAngle(angle);
                localShip.setVelocity(velocity);
                localShip.setHealth(health);
                localShip.setAlive(health > 0);

                controlPanel.updateSpeedLabel(localShip.getVelocity());
            }
            return;
        }

        Ship ship = remoteShips.get(playerId);
        if (ship == null) {
            ship = new Ship(playerId, "Unknown", new Point(400, 300), Color.GRAY);
            remoteShips.put(playerId, ship);
            spacePanel.setRemoteShips(remoteShips);
        }

        int x = message.getIntData("x", ship.getPosition().x);
        int y = message.getIntData("y", ship.getPosition().y);
        double angle = message.getDoubleData("angle", ship.getAngle());
        double velocity = message.getDoubleData("velocity", ship.getVelocity());
        int health = message.getIntData("health", ship.getHealth());

        ship.setPosition(new Point(x, y));
        ship.setAngle(angle);
        ship.setVelocity(velocity);
        ship.setHealth(health);
        ship.setAlive(health > 0);

        spacePanel.repaint();
    }

    private void handleProjectileFired(GameMessage message) {
        String playerId = message.getPlayerId();

        if (playerId.equals(gameClient.getPlayerId())) {
            return;
        }

        int x = message.getIntData("x", 0);
        int y = message.getIntData("y", 0);
        double angle = message.getDoubleData("angle", 0);
        int damage = message.getIntData("damage", 25);

        Projectile projectile = new Projectile(playerId, new Point(x, y), angle);
        projectile.setDamage(damage);
        projectiles.put(projectile.getId(), projectile);
        spacePanel.setProjectiles(projectiles);
        spacePanel.repaint();
    }

    private void handlePlayerHit(GameMessage message) {
        String shooterId = message.getData("shooter");
        String targetId = message.getData("target");
        int damage = message.getIntData("damage", 0);

        System.out.println("PLAYER_HIT: " + shooterId + " -> " + targetId + " damage: " + damage);

        // Находим имена игроков
        String shooterName = getPlayerName(shooterId);
        String targetName = getPlayerName(targetId);

        // Если попали в тебя
        if (targetId.equals(gameClient.getPlayerId()) && localShip != null) {
            localShip.takeDamage(damage);

            chatArea.append("You took " + damage + " damage from " + shooterName +
                    " (Health: " + localShip.getHealth() + "%)\n");

            System.out.println("Our health: " + localShip.getHealth());

            if (!localShip.isAlive()) {
                chatArea.append("Your ship was destroyed!\n");
                JOptionPane.showMessageDialog(this,
                        "Your ship was destroyed by " + shooterName + "!",
                        "Game Over", JOptionPane.INFORMATION_MESSAGE);
            }
        }
        // Если попали в другого игрока
        else {
            Ship targetShip = remoteShips.get(targetId);
            if (targetShip != null) {
                targetShip.takeDamage(damage);

                String who = shooterId.equals(gameClient.getPlayerId()) ? "You" : shooterName;
                chatArea.append(who + " hit " + targetName +
                        " for " + damage + " damage\n");

                System.out.println(targetName + " health: " + targetShip.getHealth());

                if (!targetShip.isAlive()) {
                    chatArea.append(targetName + " was destroyed!\n");
                }
            }
        }

        spacePanel.repaint();
    }

    private String getPlayerName(String playerId) {
        if (playerId.equals(gameClient.getPlayerId())) {
            return playerName;
        }

        Ship ship = remoteShips.get(playerId);
        if (ship != null) {
            return ship.getName();
        }

        return "Unknown";
    }

    private void handlePlayerDied(GameMessage message) {
        String playerId = message.getPlayerId();
        Ship ship = remoteShips.get(playerId);
        if (ship != null) {
            ship.setAlive(false);
            ship.setHealth(0);
            chatArea.append(ship.getName() + " was destroyed\n");
            spacePanel.repaint();
        }
    }

    private void handlePlayerLeft(GameMessage message) {
        String playerId = message.getPlayerId();
        Ship ship = remoteShips.remove(playerId);
        spacePanel.setRemoteShips(remoteShips);

        if (ship != null) {
            chatArea.append(ship.getName() + " disconnected\n");
        } else {
            chatArea.append("Player disconnected\n");
        }
        spacePanel.repaint();
    }

    private void handleGameState(GameMessage message) {
        String gameId = message.getData("gameId");
        boolean running = message.getBooleanData("running", false);
        int players = message.getIntData("players", 0);

        String status = running ? "Game running" : "Waiting for players";
        statusLabel.setText("Status: " + status + " | Players: " + players);
    }

    private void handleScoreUpdate(GameMessage message) {
        String playerId = message.getPlayerId();
        int score = message.getIntData("score", 0);

        if (playerId.equals(gameClient.getPlayerId())) {
            chatArea.append("Your score: " + score + "\n");
        } else {
            Ship ship = remoteShips.get(playerId);
            if (ship != null) {
                chatArea.append(ship.getName() + "'s score: " + score + "\n");
            }
        }
    }

    private void handleErrorMessage(GameMessage message) {
        String errorCode = message.getData("code");
        String description = message.getData("desc");

        chatArea.append("[ERROR " + errorCode + "]: " + description + "\n");

        if (errorCode.equals("ERR003")) {
            JOptionPane.showMessageDialog(this,
                    "Player name already exists. Please choose another name.",
                    "Registration Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setupTimers() {
        gameTimer = new javax.swing.Timer(50, e -> {
            if (isFocused && isLoggedIn) {
                updateGame();
            }
        });
        gameTimer.start();

        uiTimer = new javax.swing.Timer(16, e -> {
            if (isLoggedIn) {
                spacePanel.repaint();
                updateProjectiles();
            }
        });
        uiTimer.start();
    }

    private void updateGame() {
        if (localShip == null || !localShip.isAlive() || !gameClient.isConnected()) {
            return;
        }

        updateShipFromKeys();
        sendShipUpdate();
        updateProjectiles();
        cleanupOldProjectiles();
    }

    private void updateShipFromKeys() {
        double rotationSpeed = Constants.SHIP_ROTATION_SPEED;
        double acceleration = Constants.SHIP_ACCELERATION;

        if (keysPressed[KeyEvent.VK_A] || keysPressed[KeyEvent.VK_LEFT]) {
            localShip.rotate(-rotationSpeed);
        }
        if (keysPressed[KeyEvent.VK_D] || keysPressed[KeyEvent.VK_RIGHT]) {
            localShip.rotate(rotationSpeed);
        }

        if (keysPressed[KeyEvent.VK_W] || keysPressed[KeyEvent.VK_UP]) {
            localShip.accelerate(acceleration);
        }
        if (keysPressed[KeyEvent.VK_S] || keysPressed[KeyEvent.VK_DOWN]) {
            localShip.decelerate(acceleration * 2);
        }

        localShip.decelerate(acceleration * 0.5);

        localShip.updatePosition();

        Point pos = localShip.getPosition();
        pos.x = Math.max(20, Math.min(pos.x, Constants.GAME_WIDTH - 20));
        pos.y = Math.max(20, Math.min(pos.y, Constants.GAME_HEIGHT - 20));
        localShip.setPosition(pos);
    }

    private void sendShipUpdate() {
        if (localShip != null && gameClient.isConnected()) {
            Point pos = localShip.getPosition();
            gameClient.sendShipUpdate(
                    pos.x, pos.y,
                    localShip.getAngle(),
                    localShip.getVelocity(),
                    localShip.getHealth()
            );
        }
    }

    private void updateProjectiles() {
        Iterator<Map.Entry<String, Projectile>> iterator = projectiles.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Projectile> entry = iterator.next();
            Projectile projectile = entry.getValue();
            projectile.update();
        }
        spacePanel.setProjectiles(projectiles);
    }

    private void cleanupOldProjectiles() {
        projectiles.entrySet().removeIf(entry ->
                entry.getValue().isOutOfBounds(Constants.GAME_WIDTH, Constants.GAME_HEIGHT) ||
                        entry.getValue().isExpired()
        );
        spacePanel.setProjectiles(projectiles);
    }

    private void setupKeyListeners() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    requestFocusInWindow();
                    return;
                }

                if (!isFocused) {
                    return;
                }

                if (e.getKeyCode() < keysPressed.length) {
                    keysPressed[e.getKeyCode()] = true;
                }

                if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                    fireProjectile();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() < keysPressed.length) {
                    keysPressed[e.getKeyCode()] = false;
                }
            }
        });

        setFocusable(true);
        requestFocusInWindow();
    }

    private void fireProjectile() {
        if (localShip == null || !localShip.isAlive() || !gameClient.isConnected() || !isFocused) {
            return;
        }

        if (localShip.canShoot()) {
            Projectile projectile = localShip.shoot();
            if (projectile != null) {
                projectiles.put(projectile.getId(), projectile);
                spacePanel.setProjectiles(projectiles);

                Point pos = projectile.getPosition();
                System.out.println("Firing projectile at: " + pos.x + "," + pos.y + " angle: " + projectile.getAngle());

                gameClient.sendProjectileFired(
                        pos.x, pos.y,
                        projectile.getAngle(),
                        projectile.getDamage()
                );
            }
        }
    }

    private void sendChatMessage() {
        String text = chatInput.getText().trim();
        if (!text.isEmpty() && gameClient != null && gameClient.isConnected()) {
            gameClient.sendChatMessage(text);
            chatInput.setText("");
        }

        SwingUtilities.invokeLater(() -> {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            requestFocusInWindow();
        });
    }

    private void disconnectFromServer() {
        if (gameClient != null) {
            gameClient.disconnect();
            controlPanel.setConnected(false);
            statusLabel.setText("Status: Disconnected");
            statusLabel.setForeground(Color.RED);
            isLoggedIn = false;

            if (gameTimer != null && gameTimer.isRunning()) {
                gameTimer.stop();
            }
            if (uiTimer != null && uiTimer.isRunning()) {
                uiTimer.stop();
            }
        }
    }

    private void showSettingsDialog() {
        JOptionPane.showMessageDialog(this,
                "Controls:\n• WASD/Arrows - Move\n• SPACE - Shoot\n• ESC - Return focus to game\n• Chat - Type below and press Enter",
                "Settings",
                JOptionPane.INFORMATION_MESSAGE);
        requestFocusInWindow();
    }

    @Override
    public void dispose() {
        if (gameTimer != null && gameTimer.isRunning()) {
            gameTimer.stop();
        }
        if (uiTimer != null && uiTimer.isRunning()) {
            uiTimer.stop();
        }
        if (gameClient != null) {
            gameClient.disconnect();
        }
        super.dispose();
    }
}