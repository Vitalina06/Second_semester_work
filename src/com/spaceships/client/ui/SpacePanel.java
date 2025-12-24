package com.spaceships.client.ui;

import com.spaceships.common.Constants;
import com.spaceships.common.model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;

public class SpacePanel extends JPanel {
    private Ship localShip;
    private Map<String, Ship> remoteShips;
    private Map<String, Projectile> projectiles;
    private double compassAngle;
    private javax.swing.Timer animationTimer;
    private Font gameFont;

    public SpacePanel() {
        setBackground(Color.BLACK);
        setPreferredSize(new Dimension(Constants.GAME_WIDTH, Constants.GAME_HEIGHT));

        remoteShips = new HashMap<>();
        projectiles = new HashMap<>();
        compassAngle = 0;
        gameFont = new Font("Arial", Font.BOLD, 12);

        animationTimer = new javax.swing.Timer(50, e -> {
            compassAngle += 0.02;
            if (compassAngle > 2 * Math.PI) {
                compassAngle -= 2 * Math.PI;
            }
            repaint();
        });
        animationTimer.start();
    }

    public void setLocalShip(Ship ship) {
        this.localShip = ship;
        repaint();
    }

    public void setRemoteShips(Map<String, Ship> ships) {
        if (ships != null) {
            this.remoteShips = new HashMap<>(ships);
        } else {
            this.remoteShips = new HashMap<>();
        }
        System.out.println("Remote ships updated: " + this.remoteShips.size() + " ships");
        repaint();
    }

    public void setProjectiles(Map<String, Projectile> projectiles) {
        this.projectiles = projectiles != null ? projectiles : new HashMap<>();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        drawStars(g2d);

        // Рисуем удаленные корабли
        for (Ship ship : remoteShips.values()) {
            if (ship.isAlive()) {
                drawShip(g2d, ship, false);
            }
        }

        // Рисуем снаряды
        for (Projectile projectile : projectiles.values()) {
            drawProjectile(g2d, projectile);
        }

        // Рисуем локальный корабль
        if (localShip != null && localShip.isAlive()) {
            drawShip(g2d, localShip, true);
        }

        drawCompass(g2d);
        drawHUD(g2d);
    }

    private void drawStars(Graphics2D g2d) {
        g2d.setColor(Color.WHITE);
        Random rand = new Random(12345);

        for (int i = 0; i < 150; i++) {
            int x = rand.nextInt(getWidth());
            int y = rand.nextInt(getHeight());
            int size = rand.nextInt(2) + 1;
            int alpha = 100 + rand.nextInt(155);
            g2d.setColor(new Color(255, 255, 255, alpha));
            g2d.fillOval(x, y, size, size);
        }

        g2d.setColor(Color.WHITE);
        for (int i = 0; i < 20; i++) {
            int x = rand.nextInt(getWidth());
            int y = rand.nextInt(getHeight());
            int size = 3 + rand.nextInt(3);
            g2d.fillOval(x, y, size, size);
        }
    }

    private void drawShip(Graphics2D g2d, Ship ship, boolean isLocal) {
        int x = ship.getPosition().x;
        int y = ship.getPosition().y;

        AffineTransform oldTransform = g2d.getTransform();

        // Вращаем вокруг центра корабля
        g2d.rotate(ship.getAngle(), x, y);

        // Форма корабля
        int[] xPoints = {x, x - 10, x - 8, x - 10, x, x + 10, x + 8, x + 10};
        int[] yPoints = {y - 20, y - 8, y, y + 8, y + 20, y + 8, y, y - 8};

        Color shipColor = ship.getColor();
        if (!ship.isAlive()) {
            shipColor = Color.GRAY;
        }

        // Корпус
        g2d.setColor(shipColor);
        g2d.fillPolygon(xPoints, yPoints, 8);

        // Обводка
        g2d.setColor(isLocal ? Color.WHITE : Color.LIGHT_GRAY);
        g2d.setStroke(new BasicStroke(2));
        g2d.drawPolygon(xPoints, yPoints, 8);

        // Окно кабины
        g2d.setColor(new Color(200, 230, 255, 200));
        g2d.fillOval(x - 4, y - 15, 8, 8);

        // Двигатель (только если есть скорость)
        if (ship.getVelocity() > 0) {
            drawEngineFire(g2d, x, y, ship.getVelocity());
        }

        g2d.setTransform(oldTransform);

        // Имя и здоровье
        drawShipInfo(g2d, ship, x, y, isLocal);
    }

    private void drawEngineFire(Graphics2D g2d, int x, int y, double velocity) {
        // Двигатель сзади корабля (y + 20)
        int flameLength = (int)(velocity * 8);

        // Создаем форму пламени
        int[] flameX = {x - 6, x, x + 6};
        int[] flameY = {y + 20, y + 20 + flameLength, y + 20};

        // Градиент от желтого к красному
        GradientPaint gradient = new GradientPaint(
                x, y + 20, Color.YELLOW,
                x, y + 20 + flameLength, Color.RED
        );
        g2d.setPaint(gradient);
        g2d.fillPolygon(flameX, flameY, 3);

        // Обводка пламени
        g2d.setColor(new Color(255, 100, 0, 100));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawPolyline(flameX, flameY, 3);
    }

    private void drawShipInfo(Graphics2D g2d, Ship ship, int x, int y, boolean isLocal) {
        String name = ship.getName();
        int health = ship.getHealth();

        g2d.setFont(gameFont);
        FontMetrics fm = g2d.getFontMetrics();
        int nameWidth = fm.stringWidth(name);

        g2d.setColor(isLocal ? Color.CYAN : Color.WHITE);
        g2d.drawString(name, x - nameWidth / 2, y - 30);

        // Полоска здоровья
        int barWidth = 40;
        int barHeight = 6;
        int barX = x - barWidth / 2;
        int barY = y - 40;

        g2d.setColor(Color.DARK_GRAY);
        g2d.fillRect(barX, barY, barWidth, barHeight);

        float healthPercent = health / 100.0f;
        Color healthColor;
        if (healthPercent > 0.5) {
            healthColor = new Color(
                    (int)(255 * (1 - healthPercent) * 2),
                    255,
                    0
            );
        } else {
            healthColor = new Color(
                    255,
                    (int)(255 * healthPercent * 2),
                    0
            );
        }

        g2d.setColor(healthColor);
        g2d.fillRect(barX, barY, (int)(barWidth * healthPercent), barHeight);

        g2d.setColor(Color.GRAY);
        g2d.setStroke(new BasicStroke(1));
        g2d.drawRect(barX, barY, barWidth, barHeight);

        if (health < 100) {
            g2d.setColor(Color.WHITE);
            g2d.drawString(health + "%", x - 10, barY - 2);
        }
    }

    private void drawProjectile(Graphics2D g2d, Projectile projectile) {
        int x = projectile.getPosition().x;
        int y = projectile.getPosition().y;

        // Ядро снаряда
        g2d.setColor(projectile.getColor());
        g2d.fillOval(x - 4, y - 4, 8, 8);

        // Свечение
        g2d.setColor(new Color(255, 255, 200, 100));
        g2d.fillOval(x - 8, y - 8, 16, 16);

        // Хвост
        int tailLength = 12;
        int tailX = (int)(x - Math.cos(projectile.getAngle()) * tailLength);
        int tailY = (int)(y - Math.sin(projectile.getAngle()) * tailLength);

        g2d.setColor(new Color(255, 255, 0, 150));
        g2d.setStroke(new BasicStroke(2));
        g2d.drawLine(x, y, tailX, tailY);
    }

    private void drawCompass(Graphics2D g2d) {
        int centerX = 50;
        int centerY = getHeight() - 50;
        int radius = 35;

        GradientPaint gradient = new GradientPaint(
                centerX - radius, centerY - radius, new Color(30, 30, 40),
                centerX + radius, centerY + radius, new Color(10, 10, 20)
        );
        g2d.setPaint(gradient);
        g2d.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);

        g2d.setColor(new Color(100, 100, 120));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);

        g2d.setColor(new Color(200, 200, 220));
        g2d.setStroke(new BasicStroke(1));
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            int x1 = centerX + (int)(Math.cos(angle) * (radius - 5));
            int y1 = centerY + (int)(Math.sin(angle) * (radius - 5));
            int x2 = centerX + (int)(Math.cos(angle) * (radius - 15));
            int y2 = centerY + (int)(Math.sin(angle) * (radius - 15));
            g2d.drawLine(x1, y1, x2, y2);
        }

        g2d.setColor(Color.YELLOW);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));

        g2d.drawString("N", centerX - 4, centerY - radius + 15);
        g2d.drawString("E", centerX + radius - 12, centerY + 4);
        g2d.drawString("S", centerX - 4, centerY + radius - 5);
        g2d.drawString("W", centerX - radius + 5, centerY + 4);

        // Стрелка компаса
        int arrowLength = radius - 8;
        int endX = centerX + (int)(Math.cos(compassAngle) * arrowLength);
        int endY = centerY + (int)(Math.sin(compassAngle) * arrowLength);

        GradientPaint arrowGradient = new GradientPaint(
                centerX, centerY, Color.RED,
                endX, endY, Color.ORANGE
        );
        g2d.setPaint(arrowGradient);
        g2d.setStroke(new BasicStroke(3));
        g2d.drawLine(centerX, centerY, endX, endY);

        g2d.setColor(Color.RED);
        g2d.fillOval(endX - 3, endY - 3, 6, 6);
    }

    private void drawHUD(Graphics2D g2d) {
        g2d.setColor(new Color(0, 0, 0, 180));
        g2d.fillRoundRect(10, 10, 200, 120, 10, 10);

        g2d.setColor(new Color(0, 150, 255, 200));
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRoundRect(10, 10, 200, 120, 10, 10);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));

        int yPos = 30;
        int lineHeight = 20;

        g2d.setColor(Color.CYAN);
        g2d.drawString("SPACE SHIP", 20, yPos);
        yPos += lineHeight;

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));

        if (localShip != null) {
            g2d.drawString("Pilot: " + localShip.getName(), 20, yPos);
            yPos += lineHeight;

            g2d.drawString("Health: " + localShip.getHealth() + "%", 20, yPos);
            yPos += lineHeight;

            g2d.drawString("Speed: " + String.format("%.1f", localShip.getVelocity()), 20, yPos);
            yPos += lineHeight;

            g2d.drawString("Angle: " + String.format("%.0f°",
                    Math.toDegrees(localShip.getAngle()) % 360), 20, yPos);
            yPos += lineHeight;
        }

        g2d.drawString("Players: " + (remoteShips.size() + 1), 20, yPos);
    }

    public void stopAnimation() {
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
    }
}