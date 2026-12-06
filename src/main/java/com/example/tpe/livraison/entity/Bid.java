package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bids")
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private DeliveryOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deliverer_id", nullable = false)
    private Deliverer deliverer;

    @Column(nullable = false)
    private double priceAr;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private boolean accepted = false;

    public Bid() {
    }

    public Bid(DeliveryOrder order, Deliverer deliverer, double priceAr) {
        this.order = order;
        this.deliverer = deliverer;
        this.priceAr = priceAr;
    }

    public Long id() {
        return id;
    }

    public DeliveryOrder order() {
        return order;
    }

    public Deliverer deliverer() {
        return deliverer;
    }

    public double priceAr() {
        return priceAr;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public boolean isAccepted() {
        return accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }
}