package com.spaceships.server;

import com.spaceships.common.protocol.GameMessage;
import com.spaceships.common.protocol.MessageParser;
import com.spaceships.common.protocol.MessageType;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class ClientHandler implements Runnable {
    private Socket socket;
    private String clientId;
    private GameServer server;
    private BufferedReader in;
    private PrintWriter out;
    private BlockingQueue<String> outgoingMessages;
    private volatile boolean isConnected;
    private long lastActivityTime;

    // Константы для таймаутов
    private static final long MESSAGE_TIMEOUT_MS = 5000;
    private static final long PING_INTERVAL_MS = 30000;
    private static final int MAX_MESSAGE_LENGTH = 4096;

    public ClientHandler(Socket socket, String clientId, GameServer server) {
        this.socket = socket;
        this.clientId = clientId;
        this.server = server;
        this.outgoingMessages = new LinkedBlockingQueue<>();
        this.isConnected = true;
        this.lastActivityTime = System.currentTimeMillis();

        try {
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            System.err.println("Ошибка создания потоков для клиента " + clientId + ": " + e.getMessage());
            disconnect();
        }
    }

    @Override
    public void run() {
        try {
            // Запускаем поток для отправки сообщений
            Thread senderThread = new Thread(this::sendMessages);
            senderThread.setDaemon(true);
            senderThread.start();

            // Отправляем приветственное сообщение
            sendWelcomeMessage();

            // Ждем сообщение о регистрации игрока
            String message;
            while (isConnected && (message = in.readLine()) != null) {
                lastActivityTime = System.currentTimeMillis();

                if (message.trim().isEmpty()) {
                    continue;
                }

                // Парсим сообщение
                GameMessage gameMessage = MessageParser.parse(message);
                if (gameMessage != null) {
                    // Если это регистрация игрока - обрабатываем
                    if (gameMessage.getType() == MessageType.PLAYER_JOIN) {
                        // Обрабатываем регистрацию
                        server.processMessage(clientId, gameMessage);
                        break; // Выходим из цикла ожидания регистрации
                    } else {
                        // Отправляем сообщение об ошибке
                        sendErrorMessage("ERR004", "Please register first with PLAYER_JOIN message");
                    }
                } else {
                    // Отправляем сообщение об ошибке
                    sendErrorMessage("ERR001", "Некорректный формат сообщения");
                }

                // Проверяем таймаут
                checkTimeout();
            }

            // После регистрации продолжаем основной цикл
            while (isConnected && (message = in.readLine()) != null) {
                lastActivityTime = System.currentTimeMillis();

                if (message.trim().isEmpty()) {
                    continue;
                }

                // Парсим сообщение
                GameMessage gameMessage = MessageParser.parse(message);
                if (gameMessage != null) {
                    // Обрабатываем сообщение
                    server.processMessage(clientId, gameMessage);
                } else {
                    // Отправляем сообщение об ошибке
                    sendErrorMessage("ERR001", "Некорректный формат сообщения");
                }

                // Проверяем таймаут
                checkTimeout();
            }

        } catch (SocketException e) {
            // Соединение разорвано клиентом
            System.out.println("Соединение разорвано: " + clientId + " - " + e.getMessage());
        } catch (IOException e) {
            if (isConnected) {
                System.err.println("Ошибка ввода-вывода для клиента " + clientId + ": " + e.getMessage());
            }
        } finally {
            disconnect();
        }
    }

    private void sendWelcomeMessage() {
        GameMessage welcomeMsg = GameMessage.createChatMessage("SERVER",
                "Welcome! Please register with PLAYER_JOIN message. Your temporary ID: " + clientId);
        sendMessage(welcomeMsg);
    }

    private void sendMessages() {
        try {
            while (isConnected) {
                // Пытаемся получить сообщение из очереди
                String message = outgoingMessages.poll();
                if (message != null && out != null) {
                    // Ограничиваем длину сообщения
                    if (message.length() > MAX_MESSAGE_LENGTH) {
                        message = message.substring(0, MAX_MESSAGE_LENGTH);
                    }

                    out.println(message);
                    out.flush();
                } else {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

                // Периодически проверяем соединение
                if (System.currentTimeMillis() - lastActivityTime > PING_INTERVAL_MS) {
                    sendPing();
                }
            }
        } catch (Exception e) {
            if (isConnected) {
                System.err.println("Ошибка отправки сообщения клиенту " + clientId + ": " + e.getMessage());
            }
        }
    }

    private void sendPing() {
        if (isConnected) {
            GameMessage pingMsg = new GameMessage(MessageType.PING, "SERVER");
            sendMessage(pingMsg);
        }
    }

    private void checkTimeout() {
        long inactiveTime = System.currentTimeMillis() - lastActivityTime;
        if (inactiveTime > MESSAGE_TIMEOUT_MS * 2) {
            System.out.println("Таймаут клиента " + clientId + ": неактивен " +
                    (inactiveTime / 1000) + " секунд");
            disconnect();
        }
    }

    private void sendErrorMessage(String errorCode, String description) {
        GameMessage errorMsg = GameMessage.createErrorMessage(errorCode, description);
        sendMessage(errorMsg);
    }

    public void sendMessage(String message) {
        if (isConnected && message != null && !message.trim().isEmpty()) {
            try {
                outgoingMessages.put(message);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void sendMessage(GameMessage message) {
        if (message != null) {
            sendMessage(MessageParser.serialize(message));
        }
    }

    public void disconnect() {
        if (isConnected) {
            isConnected = false;

            // Закрываем потоки
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                System.err.println("Ошибка при закрытии соединения с клиента " + clientId + ": " + e.getMessage());
            }

            // Удаляем клиента с сервера
            server.removeClient(clientId);
            System.out.println("Клиент отключен: " + clientId);
        }
    }
    public String getClientId() {
        return clientId;
    }
    public Socket getSocket() {
        return socket;
    }
    public boolean isConnected() {
        return isConnected;
    }
    public InetAddress getClientAddress() {
        return socket != null ? socket.getInetAddress() : null;
    }
}