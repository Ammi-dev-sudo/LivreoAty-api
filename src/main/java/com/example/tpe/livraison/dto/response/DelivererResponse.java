package com.example.tpe.livraison.dto.response;

import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;

public record DelivererResponse(Long id, String firstName, String lastName, String fullName, String phone,
        String vehicle, String zone, DelivererStatus status, int maxCapacity, int currentLoad, double rating,
        boolean active, double maxWeightKg, double maxVolumeM3) {

    public int loadPercent() {
        return maxCapacity == 0 ? 0 : (int) Math.min(100.0, currentLoad * 100.0 / maxCapacity);
    }

    public static DelivererResponse from(Deliverer d) {
        return new DelivererResponse(d.id(), d.firstName(), d.lastName(), d.fullName(), d.phone(), d.vehicle(),
                d.zone(), d.status(), d.maxCapacity(), d.currentLoad(), d.rating(), d.isActive(), d.maxWeightKg(),
                d.maxVolumeM3());
    }
}