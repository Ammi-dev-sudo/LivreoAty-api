package com.example.tpe.livraison.dto.response;

import java.time.LocalDateTime;

public record LiveMissionResponse(Long orderId, String deliverer, String zone, String vehicle, String status,
        String orderNumber, String pickupAddress, String deliveryAddress, double fromLat, double fromLng, double toLat,
        double toLng, Double lastLatitude, Double lastLongitude, LocalDateTime lastPositionAt) {
}
