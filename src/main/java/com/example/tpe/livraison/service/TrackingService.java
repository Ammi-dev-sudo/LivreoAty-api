package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.response.EscalationResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.entity.TrackingEvent;
import com.example.tpe.livraison.entity.User;
import java.util.List;

public interface TrackingService {

    void markDeparted(Long orderId, Deliverer deliverer);

    void markArrived(Long orderId, Deliverer deliverer);

    void recordPosition(Long orderId, Deliverer deliverer, Double latitude, Double longitude);

    List<EscalationResponse> escalations();

    long countEscalations();

    int thresholdMinutes();

    EscalationResponse contactClient(Long orderId, User actor, IncidentType type, String note);

    List<TrackingEvent> latestEvents(int limit);
}
