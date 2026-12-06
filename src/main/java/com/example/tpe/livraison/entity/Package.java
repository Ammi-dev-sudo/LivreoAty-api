package com.example.tpe.livraison.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "packages")
public class Package {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String description;

    @Column(nullable = false)
    private double weight;

    @Column(nullable = false)
    private double volume;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private boolean fragile = false;

    public Package() {
    }

    public Package(Long id, String description, double weight, double volume, int quantity, boolean fragile) {
        this.id = id;
        this.description = description;
        this.weight = weight;
        this.volume = volume;
        this.quantity = quantity;
        this.fragile = fragile;
    }

    public Long id() {
        return id;
    }

    public String description() {
        return description;
    }

    public double weight() {
        return weight;
    }

    public double volume() {
        return volume;
    }

    public int quantity() {
        return quantity;
    }

    public boolean isFragile() {
        return fragile;
    }
}