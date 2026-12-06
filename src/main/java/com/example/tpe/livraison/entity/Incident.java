package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "incidents")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private IncidentType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentStatus status;

    @Column(nullable = false, length = 400)
    private String description;

    @Column(nullable = false)
    private LocalDateTime happenedAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private DeliveryOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deliverer_id")
    private Deliverer deliverer;

    private LocalDateTime resolvedAt;

    @Column(length = 400)
    private String resolution;

    public Incident() {
    }

    public Incident(Long id, IncidentType type, IncidentPriority priority, IncidentStatus status, String description,
            LocalDateTime happenedAt) {
        this.id = id;
        this.type = type;
        this.priority = priority;
        this.status = status;
        this.description = description;
        this.happenedAt = happenedAt;
    }

    public void setHappenedAt(LocalDateTime happenedAt) {
        if (happenedAt != null) {
            this.happenedAt = happenedAt;
        }
    }

    public Long id() {
        return id;
    }

    public IncidentType type() {
        return type;
    }

    public IncidentPriority priority() {
        return priority;
    }

    public IncidentStatus status() {
        return status;
    }

    public String description() {
        return description;
    }

    public LocalDateTime happenedAt() {
        return happenedAt;
    }

    public DeliveryOrder order() {
        return order;
    }

    public Deliverer deliverer() {
        return deliverer;
    }

    public void setOrder(DeliveryOrder order) {
        this.order = order;
    }

    public void setDeliverer(Deliverer deliverer) {
        this.deliverer = deliverer;
    }

    public LocalDateTime resolvedAt() {
        return resolvedAt;
    }

    public String resolution() {
        return resolution;
    }

    public Incident resolve(String resolution) {
        this.status = IncidentStatus.RESOLU;
        this.resolution = resolution;
        this.resolvedAt = LocalDateTime.now();
        return this;
    }
}