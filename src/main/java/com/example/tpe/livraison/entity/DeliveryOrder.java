package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "delivery_orders")
public class DeliveryOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String number;

    @Column(nullable = false, length = 100)
    private String client;

    @Column(length = 100)
    private String entreprise;

    @Column(length = 255)
    private String objet;

    @Column(nullable = false, length = 255)
    private String pickupAddress;
    @Column(nullable = false, length = 255)
    private String deliveryAddress;

    @Column
    private Double pickupLat = null;

    @Column
    private Double pickupLng = null;

    @Column
    private Double deliveryLat = null;

    @Column
    private Double deliveryLng = null;

    @Column(nullable = false)
    private double weight;

    @Column(nullable = false)
    private double volume;

    @Column(nullable = false)
    private double distance;

    @Column(nullable = false)
    private double traveledDistance;

    @Column(nullable = false)
    private double price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderPriority priority = OrderPriority.NORMALE;

    @Column(length = 100)
    private String deliverer;

    @Column(length = 100)
    private String receiver;

    /**
     * Code de confirmation généré à la création de la commande, communiqué au client
     * et exigé (ressaisi par le client) lors de la remise du colis.
     */
    @Column(name = "confirmation_code", length = 12)
    private String confirmationCode;

    @Column(length = 80)
    private String zone;

    private LocalDateTime departedAt;

    private LocalDateTime arrivedAt;

    /**
     * Date/heure réelle à laquelle la commande a atteint un statut terminal
     * (annulée, échec de livraison ou retournée). Utilisée pour dater les
     * statistiques sur l'événement réel plutôt que sur la date prévue.
     */
    private LocalDateTime closedAt;

    @Column(nullable = false)
    private boolean clientContacted = false;

    @Column(nullable = false)
    private LocalDate expectedDate;

    @Column(nullable = false)
    private LocalDateTime pickupDateTime;

    @Column(nullable = false)
    private LocalDateTime deliveryDateTime;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id")
    private User clientRef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private User entrepriseRef;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deliverer_id")
    private Deliverer delivererRef;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "proof_id")
    private DeliveryProof proof;

    @OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "package_id")
    private Package colis;

    public DeliveryOrder() {
    }

    public DeliveryOrder(Long id, String number, String client, String pickupAddress, String deliveryAddress,
            double weight, double distance, double price, OrderStatus status, String deliverer, String receiver) {
        this.id = id;
        this.number = number;
        this.client = client;
        this.pickupAddress = pickupAddress;
        this.deliveryAddress = deliveryAddress;
        this.weight = weight;
        this.distance = distance;
        this.price = price;
        this.status = status;
        this.deliverer = deliverer;
        this.receiver = receiver;
        this.expectedDate = LocalDate.now().plusDays(1);
        this.pickupDateTime = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0);
        this.deliveryDateTime = LocalDateTime.now().plusDays(1).withHour(17).withMinute(0);
        this.confirmationCode = generateConfirmationCode();
    }

    private static String generateConfirmationCode() {
        return String.format("%06d", java.util.concurrent.ThreadLocalRandom.current().nextInt(1_000_000));
    }

    public DeliveryOrder withStatus(OrderStatus value) {
        this.status = value;
        if (isClosedStatus(value) && this.closedAt == null) {
            this.closedAt = LocalDateTime.now();
        }
        return this;
    }

    private static boolean isClosedStatus(OrderStatus value) {
        return value == OrderStatus.ANNULEE || value == OrderStatus.ECHEC_LIVRAISON
                || value == OrderStatus.RETOURNEE;
    }

    public DeliveryOrder assign(String value) {
        this.status = OrderStatus.ASSIGNEE;
        this.deliverer = value;
        return this;
    }

    public DeliveryOrder deliver(String value) {
        this.status = OrderStatus.LIVREE;
        this.receiver = value;
        return this;
    }

    public DeliveryOrder withProof(DeliveryProof p) {
        this.proof = p;
        return this;
    }

    public Long id() {
        return id;
    }

    public String number() {
        return number;
    }

    public String client() {
        return client;
    }

    public String entreprise() {
        return entreprise;
    }

    public String objet() {
        return objet;
    }

    public Double pickupLat() {
        return pickupLat;
    }

    public Double pickupLng() {
        return pickupLng;
    }

    public Double deliveryLat() {
        return deliveryLat;
    }

    public Double deliveryLng() {
        return deliveryLng;
    }

    public String pickupAddress() {
        return pickupAddress;
    }

    public String deliveryAddress() {
        return deliveryAddress;
    }

    public double weight() {
        return weight;
    }

    public double volume() {
        return volume;
    }

    public double distance() {
        return distance;
    }

    public double traveledDistance() {
        return traveledDistance;
    }

    public void addTraveledDistance(double km) {
        if (km > 0) {
            this.traveledDistance += km;
        }
    }

    public double actualDistance() {
        return traveledDistance;
    }

    public boolean hasMeasuredDistance() {
        return traveledDistance > 0;
    }

    public double price() {
        return price;
    }

    public OrderStatus status() {
        return status;
    }

    public OrderPriority priority() {
        return priority;
    }

    public String deliverer() {
        return deliverer;
    }

    public String receiver() {
        return receiver;
    }

    public String confirmationCode() {
        return confirmationCode;
    }

    public void setConfirmationCode(String confirmationCode) {
        this.confirmationCode = confirmationCode;
    }

    public String zone() {
        return zone;
    }

    public LocalDateTime departedAt() {
        return departedAt;
    }

    public LocalDateTime arrivedAt() {
        return arrivedAt;
    }

    public LocalDateTime closedAt() {
        return closedAt;
    }

    public boolean clientContacted() {
        return clientContacted;
    }

    public void markDeparted(LocalDateTime at) {
        if (this.departedAt == null) {
            this.departedAt = at;
        }
    }

    public void markArrived(LocalDateTime at) {
        if (this.arrivedAt == null) {
            this.arrivedAt = at;
        }
    }

    public void markClientContacted() {
        this.clientContacted = true;
    }

    public LocalDate expectedDate() {
        return expectedDate;
    }

    public LocalDateTime pickupDateTime() {
        return pickupDateTime;
    }

    public LocalDateTime deliveryDateTime() {
        return deliveryDateTime;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public User clientRef() {
        return clientRef;
    }

    public User entrepriseRef() {
        return entrepriseRef;
    }

    public Deliverer delivererRef() {
        return delivererRef;
    }

    public DeliveryProof proof() {
        return proof;
    }

    public Package colis() {
        return colis;
    }

    public void setClientRef(User clientRef) {
        this.clientRef = clientRef;
        if (clientRef != null) {
            this.client = clientRef.fullName();
        }
    }

    public void setEntrepriseRef(User entrepriseRef) {
        this.entrepriseRef = entrepriseRef;
        if (entrepriseRef != null) {
            this.entreprise = entrepriseRef.company();
        }
    }

    public void setDelivererRef(Deliverer delivererRef) {
        this.delivererRef = delivererRef;
        if (delivererRef != null) {
            this.deliverer = delivererRef.fullName();
        }
    }

    public void setColis(Package colis) {
        this.colis = colis;
    }

    public void setPriority(OrderPriority priority) {
        this.priority = priority;
    }

    public void setExpectedDate(LocalDate expectedDate) {
        this.expectedDate = expectedDate;
    }

    public void setVolume(double volume) {
        this.volume = volume;
    }

    public void setObjet(String objet) {
        this.objet = objet;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public void setPickupDateTime(LocalDateTime pickupDateTime) {
        this.pickupDateTime = pickupDateTime;
    }

    public void setDeliveryDateTime(LocalDateTime deliveryDateTime) {
        this.deliveryDateTime = deliveryDateTime;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        if (createdAt != null) {
            this.createdAt = createdAt;
        }
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public void setPickupCoordinates(Double lat, Double lng) {
        if (lat != null) {
            this.pickupLat = lat;
        }
        if (lng != null) {
            this.pickupLng = lng;
        }
    }

    public void setDeliveryCoordinates(Double lat, Double lng) {
        if (lat != null) {
            this.deliveryLat = lat;
        }
        if (lng != null) {
            this.deliveryLng = lng;
        }
    }

    public void setPriceAr(double priceAr) {
        this.price = priceAr;
    }
}