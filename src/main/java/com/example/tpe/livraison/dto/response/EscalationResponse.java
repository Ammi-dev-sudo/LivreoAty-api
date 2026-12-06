package com.example.tpe.livraison.dto.response;

import com.example.tpe.livraison.entity.OrderPriority;
import java.time.LocalDateTime;

public record EscalationResponse(Long orderId, String number, String client, String clientPhone, String deliverer,
        String delivererPhone, String zone, String deliveryAddress, OrderPriority priority, LocalDateTime arrivedAt,
        long minutesWaiting) {
}
