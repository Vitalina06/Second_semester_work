package com.spaceships.client;

import com.spaceships.common.Constants;
import com.spaceships.common.protocol.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class GameClient {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String playerId;
    private BlockingQueue<GameMessage> messageQueue;
    private volatile boolean connected;
    private Thread receiverThread;
    private String serverAddress;
    private int serverPort;
    private long lastPingTime;
    private long pingResponseTime;

    public GameClient(String serverAddress, int serverPort) throws IOException {
        this.serverAddress = serverAddress;
        this.serverPort = serverPort;
        this.playerId = "local_" + System.currentTimeMillis();
        this.messageQueue = new LinkedBlockingQueue<>();
        this.connected = false;
        this.lastPingTime = 0;
        this.pingResponseTime = 0;

        connect();
    }

    private void connect() throws IOException {
        socket = new Socket(serverAddress, serverPort);
        socket.setSoTimeout(5000);

        out = new PrintWriter(socket.getOutputStream(), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        connected = true;

        // Запускаем поток для приема сообщений
        receiverThread = new Thread(this::receiveMessages);
        receiverThread.setDaemon(true);
        receiverThread.start();

        System.out.println("Подключено к серверу " + serverAddress + ":" + serverPort);
    }

    public boolean login(String playerName, int colorIndex) {
        if (!connected) return false;

        try {
            // Отправляем сообщение о присоединении
            GameMessage joinMessage = GameMessage.createJoinMessage(playerId, playerName, colorIndex);
            sendMessage(joinMessage);

            // Ждем ответа
            Thread.sleep(1000);

            return true;
        } catch (Exception e) {
            System.err.println("Ошибка входа: " + e.getMessage());
            return false;
        }
    }

    private void receiveMessages() {
        try {
            while (connected) {
                String message = in.readLine();
                if (message == null) {
                    // Сервер закрыл соединение
                    disconnect();
                    break;
                }

                if (message.trim().isEmpty()) {
                    continue;
                }

                GameMessage gameMessage = MessageParser.parse(message);
                if (gameMessage != null) {
                    if (gameMessage.getType() == MessageType.PONG) {
                        pingResponseTime = System.currentTimeMillis() - lastPingTime;
                        System.out.println("Ping: " + pingResponseTime + "ms");
                        continue;
                    }

                    // Добавляем сообщение в очередь
                    messageQueue.put(gameMessage);
                } else {
                    System.err.println("Некорректное сообщение от сервера: " + message);
                }
            }
        } catch (SocketTimeoutException e) {
            System.out.println("Таймаут чтения сокета");
        } catch (IOException e) {
            if (connected) {
                System.err.println("Ошибка приема сообщений: " + e.getMessage());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            disconnect();
        }
    }

    public void sendMessage(GameMessage message) {
        if (connected && message != null) {
            String serialized = MessageParser.serialize(message);
            sendRawMessage(serialized);
        }
    }

    public void sendRawMessage(String message) {
        if (connected && out != null && message != null && !message.trim().isEmpty()) {
            out.println(message);
            out.flush();
        }
    }

    public void sendChatMessage(String text) {
        if (text != null && !text.trim().isEmpty()) {
            GameMessage message = GameMessage.createChatMessage(playerId, text);
            sendMessage(message);
        }
    }

    public void sendShipUpdate(int x, int y, double angle, double velocity, int health) {
        GameMessage message = GameMessage.createShipUpdate(playerId, x, y, angle, velocity, health);
        sendMessage(message);
    }

    public void sendProjectileFired(int x, int y, double angle, int damage) {
        GameMessage message = GameMessage.createProjectileFired(playerId, x, y, angle, damage);
        sendMessage(message);
    }

    public void sendPing() {
        lastPingTime = System.currentTimeMillis();
        GameMessage message = new GameMessage(MessageType.PING, playerId);
        sendMessage(message);
    }

    public GameMessage pollMessage() {
        return messageQueue.poll();
    }

    public GameMessage takeMessage() throws InterruptedException {
        return messageQueue.take();
    }

    public GameMessage takeMessage(long timeoutMillis) throws InterruptedException {
        long startTime = System.currentTimeMillis();
        while (System.currentTimeMillis() - startTime < timeoutMillis) {
            GameMessage message = messageQueue.poll();
            if (message != null) {
                return message;
            }
            Thread.sleep(10);
        }
        return null;
    }

    public void disconnect() {
        if (connected) {
            connected = false;

            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                System.err.println("Ошибка при закрытии соединения: " + e.getMessage());
            }

            // Очищаем очередь сообщений
            messageQueue.clear();
            System.out.println("Отключено от сервера");
        }
    }

    public boolean isConnected() {
        return connected && socket != null && socket.isConnected() && !socket.isClosed();
    }
    public String getPlayerId() {
        return playerId;
    }
    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }
    public String getServerAddress() {
        return serverAddress;
    }
    public int getServerPort() {
        return serverPort;
    }
    public long getPingResponseTime() {
        return pingResponseTime;
    }
    public int getMessageQueueSize() {
        return messageQueue.size();
    }
}