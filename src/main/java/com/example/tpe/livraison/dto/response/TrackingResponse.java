package com.example.tpe.livraison.dto.response;

import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.TrackingEvent;
import java.time.LocalDateTime;

public record TrackingResponse(Long id, OrderStatus fromStatus, OrderStatus toStatus, LocalDateTime happenedAt,
        String comment, Double latitude, Double longitude) {

    public static TrackingResponse from(TrackingEvent event) {
        return new TrackingResponse(event.id(), event.fromStatus(), event.toStatus(), event.happenedAt(),
                event.comment(), event.latitude(), event.longitude());
    }
}
