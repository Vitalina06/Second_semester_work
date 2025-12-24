package com.spaceships.client;

import com.spaceships.client.ui.GameWindow;
import com.spaceships.common.Constants;
import javax.swing.*;
import java.awt.*;

public class ClientMain {
    public static void main(String[] args) {
        // Устанавливаем Look and Feel для лучшего внешнего вида
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.out.println("Не удалось установить системный Look and Feel");
        }

        SwingUtilities.invokeLater(() -> {
            showLoginDialog();
        });
    }

    private static void showLoginDialog() {
        // Создаем диалоговое окно
        JDialog dialog = new JDialog((JFrame) null, "Connect to Server", true);
        dialog.setLayout(new BorderLayout());

        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));

        // Поля ввода
        JTextField serverField = new JTextField("localhost");
        JTextField portField = new JTextField(String.valueOf(Constants.SERVER_PORT));
        JTextField nameField = new JTextField("Player_" + (System.currentTimeMillis() % 1000));

        // Выбор цвета
        String[] colors = {"Red", "Blue", "Green", "Yellow", "Purple", "Cyan", "Orange"};
        JComboBox<String> colorCombo = new JComboBox<>(colors);
        colorCombo.setSelectedIndex(0);

        // Добавляем компоненты
        panel.add(new JLabel("Server address:"));
        panel.add(serverField);
        panel.add(new JLabel("Port:"));
        panel.add(portField);
        panel.add(new JLabel("Player name:"));
        panel.add(nameField);
        panel.add(new JLabel("Ship color:"));
        panel.add(colorCombo);

        // Кнопки
        JPanel buttonPanel = new JPanel();
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");

        okButton.addActionListener(e -> {
            dialog.dispose();
            processLogin(serverField.getText(), portField.getText(),
                    nameField.getText(), colorCombo.getSelectedIndex());
        });

        cancelButton.addActionListener(e -> {
            dialog.dispose();
            System.exit(0);
        });

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        dialog.add(panel, BorderLayout.CENTER);
        dialog.add(buttonPanel, BorderLayout.SOUTH);

        // Настраиваем и показываем диалог
        dialog.setSize(400, 200);
        dialog.setLocationRelativeTo(null);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        // Фокус на первое поле
        serverField.requestFocusInWindow();

        dialog.setVisible(true);
    }

    private static void processLogin(String serverAddress, String portStr, String playerName, int colorIndex) {
        try {
            if (serverAddress.isEmpty()) {
                serverAddress = "localhost";
            }

            int port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("Port must be 1-65535");
            }

            if (playerName.isEmpty()) {
                playerName = "Player_" + System.currentTimeMillis();
            }

            // Создаем игровое окно
            new GameWindow(serverAddress, port, playerName, colorIndex);

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(null,
                    "Invalid port: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            showLoginDialog(); // Показываем диалог снова
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Error starting client: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}