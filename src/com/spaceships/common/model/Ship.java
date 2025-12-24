package com.spaceships.common.model;

import java.awt.Color;
import java.awt.Point;
import java.io.Serializable;

public class Ship implements Serializable {
    private String id;
    private String name;
    private Point position;
    private double angle;
    private double velocity;
    private int health;
    private int maxHealth;
    private Color color;
    private boolean isAlive;
    private int score;
    private long lastShotTime;
    private int shotCooldown;

    public Ship(String id, String name, Point position, Color color) {
        this.id = id;
        this.name = name;
        this.position = new Point(position);
        this.color = color;
        this.health = 100;
        this.maxHealth = 100;
        this.isAlive = true;
        this.angle = Math.PI / 2;
        this.velocity = 0;
        this.score = 0;
        this.lastShotTime = 0;
        this.shotCooldown = 500;
    }

    public void updatePosition() {
        int dx = (int) (Math.cos(angle) * velocity);
        int dy = (int) (Math.sin(angle) * velocity);
        position.translate(dx, dy);

        position.x = Math.max(0, Math.min(position.x, 800));
        position.y = Math.max(0, Math.min(position.y, 600));
    }

    public void rotate(double deltaAngle) {
        this.angle += deltaAngle;
        while (angle > 2 * Math.PI) angle -= 2 * Math.PI;
        while (angle < 0) angle += 2 * Math.PI;
    }

    public void accelerate(double acceleration) {
        velocity = Math.min(velocity + acceleration, 5.0);
        if (velocity < 0) velocity = 0;
    }

    public void decelerate(double deceleration) {
        velocity = Math.max(velocity - deceleration, 0);
    }

    public void takeDamage(int damage) {
        System.out.println("SHIP " + name + " TAKING DAMAGE: " + damage + " (current: " + health + ")");
        health -= damage;
        if (health <= 0) {
            health = 0;
            isAlive = false;
            System.out.println("SHIP " + name + " DESTROYED!");
        }
    }

    public void heal(int amount) {
        health = Math.min(health + amount, maxHealth);
    }

    public boolean canShoot() {
        long currentTime = System.currentTimeMillis();
        return (currentTime - lastShotTime) >= shotCooldown;
    }

    public Projectile shoot() {
        if (!canShoot()) {
            return null;
        }

        lastShotTime = System.currentTimeMillis();

        int projectileX = position.x + (int)(Math.cos(angle) * 25);
        int projectileY = position.y + (int)(Math.sin(angle) * 25);

        System.out.println("SHIP " + name + " SHOOTING from (" + position.x + "," + position.y +
                ") to (" + projectileX + "," + projectileY + ") angle: " + angle);

        Projectile projectile = new Projectile(id, new Point(projectileX, projectileY), angle);
        projectile.setDamage(25);
        return projectile;
    }

    public void addScore(int points) {
        score += points;
    }

    public void reset() {
        health = maxHealth;
        isAlive = true;
        velocity = 0;
        position.setLocation(400, 300);
    }

    // Геттеры
    public String getId() { return id; }
    public String getName() { return name; }
    public Point getPosition() { return new Point(position); }
    public double getAngle() { return angle; }
    public double getVelocity() { return velocity; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public Color getColor() { return color; }
    public boolean isAlive() { return isAlive; }
    public int getScore() { return score; }
    public long getLastShotTime() { return lastShotTime; }
    public int getShotCooldown() { return shotCooldown; }

    // Сеттеры
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPosition(Point position) { this.position = new Point(position); }
    public void setAngle(double angle) { this.angle = angle; }
    public void setVelocity(double velocity) { this.velocity = velocity; }
    public void setHealth(int health) {
        this.health = health;
        if (this.health <= 0) {
            this.health = 0;
            this.isAlive = false;
        }
    }
    public void setMaxHealth(int maxHealth) { this.maxHealth = maxHealth; }
    public void setColor(Color color) { this.color = color; }
    public void setAlive(boolean alive) { isAlive = alive; }
    public void setScore(int score) { this.score = score; }
    public void setLastShotTime(long lastShotTime) { this.lastShotTime = lastShotTime; }
    public void setShotCooldown(int shotCooldown) { this.shotCooldown = shotCooldown; }

    @Override
    public String toString() {
        return String.format("Ship{id='%s', name='%s', pos=(%d,%d), health=%d, alive=%s}",
                id, name, position.x, position.y, health, isAlive);
    }
}