package com.example.tpe.livraison.dto.response;

import com.example.tpe.livraison.entity.Incident;
import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.IncidentType;
import java.time.LocalDateTime;

public record IncidentResponse(Long id, IncidentType type, IncidentPriority priority, IncidentStatus status,
        String description, LocalDateTime happenedAt, Long orderId, String orderNumber, Long delivererId,
        String delivererName, LocalDateTime resolvedAt, String resolution) {

    public static IncidentResponse from(Incident i) {
        return new IncidentResponse(i.id(), i.type(), i.priority(), i.status(), i.description(), i.happenedAt(),
                i.order() == null ? null : i.order().id(), i.order() == null ? null : i.order().number(),
                i.deliverer() == null ? null : i.deliverer().id(),
                i.deliverer() == null ? null : i.deliverer().fullName(), i.resolvedAt(), i.resolution());
    }
}
