package com.example.tpe.livraison.dto.response;

import com.example.tpe.livraison.entity.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record OrderResponse(Long id, String number, String client, String pickupAddress, String deliveryAddress,
        double weight, double distance, double price, OrderStatus status, OrderPriority priority, String deliverer,
        String receiver, LocalDateTime createdAt, String entreprise, String objet, String zone,
        LocalDate expectedDate, LocalDateTime pickupDateTime, LocalDateTime deliveryDateTime,
        Long clientId, Long entrepriseId, Long delivererId, int quantity, boolean fragile) {
}