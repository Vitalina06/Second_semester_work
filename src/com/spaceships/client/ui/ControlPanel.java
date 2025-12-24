package com.spaceships.client.ui;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.*;

public class ControlPanel extends JPanel {
    private JButton connectButton;
    private JButton disconnectButton;
    private JButton fireButton;
    private JButton settingsButton;
    private JSlider speedSlider;
    private JSlider rotationSlider;
    private JLabel statusLabel;
    private JLabel speedLabel;
    private JLabel rotationLabel;
    private JComboBox<String> colorCombo;

    public ControlPanel() {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createTitledBorder("Управление"));
        setPreferredSize(new Dimension(200, 0));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        setupComponents(gbc);
    }

    private void setupComponents(GridBagConstraints gbc) {
        // Кнопка подключения
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        connectButton = new JButton("Connect");
        connectButton.setBackground(new Color(60, 160, 60));
        connectButton.setForeground(Color.WHITE);
        add(connectButton, gbc);

        // Кнопка отключения
        gbc.gridy = 1;
        disconnectButton = new JButton("Disconnect");
        disconnectButton.setBackground(new Color(180, 60, 60));
        disconnectButton.setForeground(Color.WHITE);
        disconnectButton.setEnabled(false);
        add(disconnectButton, gbc);

        // Кнопка выстрела
        gbc.gridy = 2;
        fireButton = new JButton("FIRE!");
        fireButton.setBackground(Color.RED);
        fireButton.setForeground(Color.WHITE);
        fireButton.setFont(new Font("Arial", Font.BOLD, 14));
        fireButton.setEnabled(false);
        add(fireButton, gbc);

        // Выбор цвета
        gbc.gridy = 3;
        gbc.gridwidth = 1;
        JLabel colorLabel = new JLabel("Цвет:");
        add(colorLabel, gbc);

        gbc.gridx = 1;
        colorCombo = new JComboBox<>(new String[]{
                "Red", "Blue", "Green", "Yellow",
                "Purple", "Cyan", "Orange"
        });
        colorCombo.setSelectedIndex(0);
        add(colorCombo, gbc);

        // Слайдер скорости
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        speedLabel = new JLabel("Engine power:");
        add(speedLabel, gbc);

        gbc.gridy = 5;
        speedSlider = new JSlider(JSlider.HORIZONTAL, 0, 100, 50);
        speedSlider.setMajorTickSpacing(25);
        speedSlider.setMinorTickSpacing(5);
        speedSlider.setPaintTicks(true);
        speedSlider.setPaintLabels(true);
        add(speedSlider, gbc);

        // Слайдер вращения
        gbc.gridy = 6;
        rotationLabel = new JLabel("Rotation sensitivity:");
        add(rotationLabel, gbc);

        gbc.gridy = 7;
        rotationSlider = new JSlider(JSlider.HORIZONTAL, 1, 10, 5);
        rotationSlider.setMajorTickSpacing(3);
        rotationSlider.setMinorTickSpacing(1);
        rotationSlider.setPaintTicks(true);
        rotationSlider.setPaintLabels(true);
        add(rotationSlider, gbc);

        // Кнопка настроек
        gbc.gridy = 8;
        settingsButton = new JButton("Settings");
        settingsButton.setBackground(new Color(80, 80, 180));
        settingsButton.setForeground(Color.WHITE);
        add(settingsButton, gbc);

        // Статус
        gbc.gridy = 9;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.SOUTH;
        statusLabel = new JLabel("Disconnected", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 12));
        statusLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        add(statusLabel, gbc);
    }

    // Методы для установки слушателей
    public void setConnectListener(ActionListener listener) {
        connectButton.addActionListener(listener);
    }
    public void setDisconnectListener(ActionListener listener) {
        disconnectButton.addActionListener(listener);
    }
    public void setFireListener(ActionListener listener) {
        fireButton.addActionListener(listener);
    }
    public void setSettingsListener(ActionListener listener) {
        settingsButton.addActionListener(listener);
    }
    public void setSpeedListener(ChangeListener listener) {
        speedSlider.addChangeListener(listener);
    }
    public void setRotationListener(ChangeListener listener) {
        rotationSlider.addChangeListener(listener);
    }

    // Методы управления состоянием
    public void setConnected(boolean connected) {
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        fireButton.setEnabled(connected);
        colorCombo.setEnabled(!connected);

        if (connected) {
            statusLabel.setText("ПОДКЛЮЧЕНО");
            statusLabel.setForeground(Color.GREEN);
        } else {
            statusLabel.setText("ОТКЛЮЧЕНО");
            statusLabel.setForeground(Color.RED);
        }
    }

    public int getSpeedValue() {
        return speedSlider.getValue();
    }
    public int getRotationSensitivity() {
        return rotationSlider.getValue();
    }
    public int getSelectedColorIndex() {
        return colorCombo.getSelectedIndex();
    }
    public void setStatus(String status, Color color) {
        statusLabel.setText(status);
        statusLabel.setForeground(color);
    }

    public void updateSpeedLabel(double actualSpeed) {
        speedLabel.setText(String.format("Скорость: %.1f", actualSpeed));
    }

    public void updateRotationLabel(double rotation) {
        rotationLabel.setText(String.format("Угол: %.0f°", rotation));
    }
}