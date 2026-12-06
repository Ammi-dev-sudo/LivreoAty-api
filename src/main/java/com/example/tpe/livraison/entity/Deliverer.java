package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "deliverers")
public class Deliverer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 30)
    private String phone;

    @Column(nullable = false, length = 50)
    private String vehicle;

    @Column(nullable = false, length = 80)
    private String zone;

    private Double latitude;

    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DelivererStatus status;

    @Column(nullable = false)
    private int maxCapacity;

    @Column(nullable = false)
    private int currentLoad;

    @Column(nullable = false)
    private double maxWeightKg = 100.0;

    @Column(nullable = false)
    private double maxVolumeM3 = 1.0;

    @Column(nullable = false)
    private double rating = 4.5;

    @Column(nullable = false)
    private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_ref_id")
    private User userRef;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Deliverer() {
    }

    public Deliverer(Long id, String firstName, String lastName, String phone, String vehicle, String zone,
            DelivererStatus status, int maxCapacity, int currentLoad, double rating, boolean active) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.vehicle = vehicle;
        this.zone = zone;
        this.status = status;
        this.maxCapacity = maxCapacity;
        this.currentLoad = currentLoad;
        this.rating = rating;
        this.active = active;
    }

    public Long id() {
        return id;
    }

    public String firstName() {
        return firstName;
    }

    public String lastName() {
        return lastName;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    public String phone() {
        return phone;
    }

    public String vehicle() {
        return vehicle;
    }

    public String zone() {
        return zone;
    }

    public Double latitude() {
        return latitude;
    }

    public Double longitude() {
        return longitude;
    }

    public DelivererStatus status() {
        return status;
    }

    public int maxCapacity() {
        return maxCapacity;
    }

    public int currentLoad() {
        return currentLoad;
    }

    public double rating() {
        return rating;
    }

    public double maxWeightKg() {
        return maxWeightKg;
    }

    public double maxVolumeM3() {
        return maxVolumeM3;
    }

    public int loadPercent() {
        return maxCapacity == 0 ? 0 : (int) Math.min(100.0, (double) currentLoad * 100 / maxCapacity);
    }

    public boolean isActive() {
        return active;
    }

    public User userRef() {
        return userRef;
    }

    public void setUserRef(User userRef) {
        this.userRef = userRef;
    }

    public void setCurrentLoad(int currentLoad) {
        this.currentLoad = currentLoad;
    }

    public void setCoordinates(Double latitude, Double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public void setStatus(DelivererStatus status) {
        this.status = status;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setVehicle(String vehicle) {
        this.vehicle = vehicle;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    public void setMaxWeightKg(double maxWeightKg) {
        this.maxWeightKg = maxWeightKg;
    }

    public void setMaxVolumeM3(double maxVolumeM3) {
        this.maxVolumeM3 = maxVolumeM3;
    }
}