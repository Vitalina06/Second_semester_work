package com.spaceships.server;

import com.spaceships.common.Constants;
import java.util.Scanner;

public class ServerMain {
    private static GameServer gameServer;
    private static Thread serverThread;

    public static void main(String[] args) {
        try {
            int port = Constants.SERVER_PORT;

            if (args.length > 0) {
                try {
                    port = Integer.parseInt(args[0]);
                    if (port < 1 || port > 65535) {
                        System.out.println("Invalid port. Using default: " + Constants.SERVER_PORT);
                        port = Constants.SERVER_PORT;
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Invalid port number. Using default: " + Constants.SERVER_PORT);
                }
            }

            System.out.println("SPACE SHIPS SERVER");
            System.out.println("Server started on port: " + port);
            System.out.println("Max players: " + Constants.MAX_CONNECTIONS);
            System.out.println("Game field: " + Constants.GAME_WIDTH + "x" + Constants.GAME_HEIGHT);
            System.out.println("Protocol version: " + Constants.PROTOCOL_VERSION);

            // Создаем и запускаем сервер
            gameServer = new GameServer(port);
            serverThread = new Thread(() -> {
                try {
                    gameServer.start();
                } catch (Exception e) {
                    System.err.println("Critical server error: " + e.getMessage());
                    e.printStackTrace();
                }
            });
            serverThread.start();
            startAdminConsole();

        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void startAdminConsole() {
        Scanner scanner = new Scanner(System.in);

        System.out.println("\nAdmin console started.");
        System.out.println("Available commands:");
        System.out.println("  status   - Show server status");
        System.out.println("  players  - List connected players");
        System.out.println("  start    - Start game");
        System.out.println("  stop     - Stop game");
        System.out.println("  restart  - Restart game");
        System.out.println("  help     - Show help");
        System.out.println("  exit     - Shutdown server");

        while (true) {
            System.out.print("\n> ");
            String command = scanner.nextLine().trim().toLowerCase();

            switch (command) {
                case "status":
                    showServerStatus();
                    break;
                case "players":
                    showPlayers();
                    break;
                case "start":
                    startGame();
                    break;
                case "stop":
                    stopGame();
                    break;
                case "restart":
                    restartGame();
                    break;
                case "help":
                    showHelp();
                    break;
                case "exit":
                case "quit":
                    shutdownServer(scanner);
                    return;
                default:
                    System.out.println("Unknown command. Type 'help' for list.");
                    break;
            }
        }
    }

    private static void showServerStatus() {
        if (gameServer == null) {
            System.out.println("Server not running.");
            return;
        }

        System.out.println("\n SERVER STATUS ");
        System.out.println("Connected players: " + gameServer.getConnectedPlayers() +
                "/" + Constants.MAX_CONNECTIONS);
        System.out.println("Game state: " +
                (gameServer.isGameRunning() ? "Running" : "Stopped"));
        System.out.println("Game duration: " + gameServer.getGameDuration() + " sec");
        System.out.println("Server address: localhost:" + Constants.SERVER_PORT);
    }

    private static void showPlayers() {
        if (gameServer == null) {
            System.out.println("Server not running.");
            return;
        }

        var playerNames = gameServer.getPlayerNames();
        if (playerNames.isEmpty()) {
            System.out.println("No connected players.");
        } else {
            System.out.println("\n CONNECTED PLAYERS ");
            int i = 1;
            for (var entry : playerNames.entrySet()) {
                System.out.println(i++ + ". " + entry.getValue() + " (ID: " + entry.getKey() + ")");
            }
        }
    }

    private static void startGame() {
        if (gameServer == null) {
            System.out.println("Server not running.");
            return;
        }

        if (gameServer.isGameRunning()) {
            System.out.println("Game already running.");
            return;
        }

        if (gameServer.getConnectedPlayers() < 1) {
            System.out.println("Not enough players to start game.");
            return;
        }

        System.out.println("Game started manually.");
    }

    private static void stopGame() {
        if (gameServer == null) {
            System.out.println("Server not running.");
            return;
        }

        if (!gameServer.isGameRunning()) {
            System.out.println("Game already stopped.");
            return;
        }

        System.out.println("Game stopped manually.");
    }

    private static void restartGame() {
        stopGame();
        System.out.println("Game restarted.");
    }

    private static void showHelp() {
        System.out.println("\n COMMAND HELP ");
        System.out.println("status   - Show server status and game info");
        System.out.println("players  - Show list of connected players");
        System.out.println("start    - Manually start the game");
        System.out.println("stop     - Manually stop the game");
        System.out.println("restart  - Restart the game (stop and start)");
        System.out.println("help     - Show this help message");
        System.out.println("exit     - Safely shutdown the server");
    }

    private static void shutdownServer(Scanner scanner) {
        System.out.println("\nShutting down server...");

        if (gameServer != null) {
            gameServer.shutdown();
        }

        if (serverThread != null && serverThread.isAlive()) {
            try {
                serverThread.join(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        scanner.close();
        System.out.println("Server shutdown complete.");
        System.exit(0);
    }

    // Обработка сигнала завершения
    static {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (gameServer != null) {
                System.out.println("\nShutdown signal received. Stopping server...");
                gameServer.shutdown();
            }
        }));
    }
}