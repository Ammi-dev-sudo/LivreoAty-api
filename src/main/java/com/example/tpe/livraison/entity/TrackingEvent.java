package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tracking_events")
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private DeliveryOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus toStatus;

    @Column(nullable = false)
    private LocalDateTime happenedAt = LocalDateTime.now();

    @Column(length = 255)
    private String comment;

    private Double latitude;

    private Double longitude;

    public TrackingEvent() {
    }

    public TrackingEvent(DeliveryOrder order, OrderStatus fromStatus, OrderStatus toStatus, String comment) {
        this.order = order;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.comment = comment;
    }

    public TrackingEvent(DeliveryOrder order, Double latitude, Double longitude, String comment) {
        this.order = order;
        this.fromStatus = order.status();
        this.toStatus = order.status();
        this.latitude = latitude;
        this.longitude = longitude;
        this.comment = comment;
    }

    public void setHappenedAt(LocalDateTime happenedAt) {
        if (happenedAt != null) {
            this.happenedAt = happenedAt;
        }
    }

    public Long id() {
        return id;
    }

    public DeliveryOrder order() {
        return order;
    }

    public OrderStatus fromStatus() {
        return fromStatus;
    }

    public OrderStatus toStatus() {
        return toStatus;
    }

    public LocalDateTime happenedAt() {
        return happenedAt;
    }

    public String comment() {
        return comment;
    }

    public Double latitude() {
        return latitude;
    }

    public Double longitude() {
        return longitude;
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }
}