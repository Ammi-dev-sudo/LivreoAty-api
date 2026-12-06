package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(name = "tariff_settings")
public class TariffSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private double baseFare = 8000;

    @Column(nullable = false)
    private double pricePerKm = 4000;

    @Column(nullable = false)
    private double pricePerKg = 3000;

    @Column(nullable = false)
    private double pricePerVolume = 1000;

    @Column(nullable = false)
    private double urgentMultiplier = 1.25;

    @Column(nullable = false, columnDefinition = "double default 1.3")
    private double roadFactor = 1.3;

    @Column(nullable = false)
    private double zoneSurchargePercent = 0;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tariff_zone_surcharges", joinColumns = @JoinColumn(name = "tariff_setting_id"))
    @MapKeyColumn(name = "zone", length = 80)
    @Column(name = "surcharge_percent")
    private Map<String, Double> zoneSurcharges = new LinkedHashMap<>();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public TariffSetting() {
    }

    public Long id() {
        return id;
    }

    public double baseFare() {
        return baseFare;
    }

    public double pricePerKm() {
        return pricePerKm;
    }

    public double pricePerKg() {
        return pricePerKg;
    }

    public double pricePerVolume() {
        return pricePerVolume;
    }

    public double urgentMultiplier() {
        return urgentMultiplier;
    }

    public double roadFactor() {
        return roadFactor;
    }

    public double zoneSurchargePercent() {
        return zoneSurchargePercent;
    }

    public Map<String, Double> zoneSurcharges() {
        return zoneSurcharges;
    }

    public double zoneSurchargePercentFor(String zone) {
        if (zone == null || zone.isBlank()) {
            return 0;
        }
        String normalized = zone.trim();
        return zoneSurcharges.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getValue() != null
                        && entry.getKey().trim().equalsIgnoreCase(normalized))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(zoneSurchargePercent);
    }

    public LocalDateTime updatedAt() {
        return updatedAt;
    }

    public void setBaseFare(double baseFare) {
        this.baseFare = baseFare;
    }

    public void setPricePerKm(double pricePerKm) {
        this.pricePerKm = pricePerKm;
    }

    public void setPricePerKg(double pricePerKg) {
        this.pricePerKg = pricePerKg;
    }

    public void setPricePerVolume(double pricePerVolume) {
        this.pricePerVolume = pricePerVolume;
    }

    public void setUrgentMultiplier(double urgentMultiplier) {
        this.urgentMultiplier = urgentMultiplier;
    }

    public void setRoadFactor(double roadFactor) {
        this.roadFactor = Math.max(1.0, roadFactor);
    }

    public void setZoneSurchargePercent(double zoneSurchargePercent) {
        this.zoneSurchargePercent = zoneSurchargePercent;
    }

    public void setZoneSurcharges(Map<String, Double> zoneSurcharges) {
        this.zoneSurcharges = zoneSurcharges == null ? new LinkedHashMap<>() : new LinkedHashMap<>(zoneSurcharges);
    }

    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}
