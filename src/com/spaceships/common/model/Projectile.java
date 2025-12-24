package com.spaceships.common.model;

import java.awt.Point;
import java.awt.Color;
import java.io.Serializable;

public class Projectile implements Serializable {
    private String id;
    private Point position;
    private double angle;
    private double speed;
    private String ownerId;
    private Color color;
    private int damage;
    private int radius;
    private long creationTime;
    private int lifetime; // время жизни в миллисекундах

    public Projectile(String ownerId, Point startPosition, double angle) {
        this.id = "proj_" + System.currentTimeMillis() + "_" + ownerId;
        this.ownerId = ownerId;
        this.position = new Point(startPosition);
        this.angle = angle;
        this.speed = 8.0;
        this.damage = 25;
        this.radius = 4;
        this.color = Color.YELLOW;
        this.creationTime = System.currentTimeMillis();
        this.lifetime = 3000;
    }

    public void update() {
        int dx = (int) (Math.cos(angle) * speed);
        int dy = (int) (Math.sin(angle) * speed);
        position.translate(dx, dy);
    }

    public boolean isExpired() {
        long currentTime = System.currentTimeMillis();
        return (currentTime - creationTime) > lifetime;
    }

    public boolean isOutOfBounds(int width, int height) {
        return position.x < -radius || position.x > width + radius ||
                position.y < -radius || position.y > height + radius;
    }

    public boolean collidesWith(Ship ship) {
        if (ship == null || !ship.isAlive()) return false;

        double distance = position.distance(ship.getPosition());
        return distance <= (radius + 15);
    }

    // Геттеры
    public String getId() { return id; }
    public Point getPosition() { return new Point(position); }
    public double getAngle() { return angle; }
    public double getSpeed() { return speed; }
    public String getOwnerId() { return ownerId; }
    public Color getColor() { return color; }
    public int getDamage() { return damage; }
    public int getRadius() { return radius; }
    public long getCreationTime() { return creationTime; }
    public int getLifetime() { return lifetime; }

    // Сеттеры
    public void setSpeed(double speed) { this.speed = speed; }
    public void setColor(Color color) { this.color = color; }
    public void setDamage(int damage) { this.damage = damage; }
    public void setRadius(int radius) { this.radius = radius; }
    public void setLifetime(int lifetime) { this.lifetime = lifetime; }
    public void setAngle(double angle) { this.angle = angle; }
    public void setPosition(Point position) { this.position = new Point(position); }

    @Override
    public String toString() {
        return String.format("Projectile{id='%s', pos=(%d,%d), owner='%s'}",
                id, position.x, position.y, ownerId);
    }
}