package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.response.EscalationResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.Incident;
import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.TrackingEvent;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.exception.ResourceNotFoundException;
import com.example.tpe.livraison.repository.IncidentRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.repository.TrackingEventRepository;
import com.example.tpe.livraison.service.TrackingService;
import com.example.tpe.livraison.util.GeoUtil;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackingServiceImpl implements TrackingService {

    private final OrderRepository orderRepository;
    private final TrackingEventRepository trackingEventRepository;
    private final IncidentRepository incidentRepository;

    private final int thresholdMinutes;

    public TrackingServiceImpl(OrderRepository orderRepository, TrackingEventRepository trackingEventRepository,
            IncidentRepository incidentRepository,
            @Value("${livraison.escalade.delai-minutes:1}") int thresholdMinutes) {
        this.orderRepository = orderRepository;
        this.trackingEventRepository = trackingEventRepository;
        this.incidentRepository = incidentRepository;
        this.thresholdMinutes = thresholdMinutes;
    }

    @Override
    @Transactional
    public void markDeparted(Long orderId, Deliverer deliverer) {
        DeliveryOrder o = get(orderId);
        requireAssignedDeliverer(o, deliverer);
        if (o.status() != OrderStatus.EN_TRANSIT) {
            throw new BusinessException("Le départ ne peut être enregistré qu'à partir de l'état EN_TRANSIT.");
        }
        if (o.departedAt() == null) {
            o.markDeparted(LocalDateTime.now());
            orderRepository.save(o);
            log(o, "Départ du livreur enregistré" + (o.deliverer() != null ? " (" + o.deliverer() + ")" : ""));
        }
    }

    @Override
    @Transactional
    public void markArrived(Long orderId, Deliverer deliverer) {
        DeliveryOrder o = get(orderId);
        requireAssignedDeliverer(o, deliverer);
        if (o.status() != OrderStatus.EN_TRANSIT) {
            throw new BusinessException("L'arrivée ne peut être enregistrée qu'à partir de l'état EN_TRANSIT.");
        }
        if (o.arrivedAt() == null) {
            o.markArrived(LocalDateTime.now());
            TrackingEvent last = lastCoordinate(orderId);
            if (last != null && o.deliveryLat() != null && o.deliveryLng() != null) {
                o.addTraveledDistance(
                        GeoUtil.haversineKm(last.latitude(), last.longitude(), o.deliveryLat(), o.deliveryLng()));
            }
            orderRepository.save(o);
            log(o, "Livreur arrivé à destination · en attente de validation");
        }
    }

    @Override
    @Transactional
    public void recordPosition(Long orderId, Deliverer deliverer, Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            throw new BusinessException("La position (latitude/longitude) est obligatoire.");
        }
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw new BusinessException("Coordonnées GPS invalides : latitude entre -90 et 90, longitude entre -180 et 180.");
        }
        DeliveryOrder o = get(orderId);
        requireAssignedDeliverer(o, deliverer);
        if (o.status() != OrderStatus.EN_TRANSIT && o.status() != OrderStatus.PRISE_EN_CHARGE) {
            throw new BusinessException("La position ne peut être enregistrée que sur une course active.");
        }
        TrackingEvent last = lastCoordinate(orderId);
        if (last != null) {
            o.addTraveledDistance(GeoUtil.haversineKm(last.latitude(), last.longitude(), latitude, longitude));
        } else if (o.pickupLat() != null && o.pickupLng() != null) {
            o.addTraveledDistance(GeoUtil.haversineKm(o.pickupLat(), o.pickupLng(), latitude, longitude));
        }
        orderRepository.save(o);
        trackingEventRepository.save(new TrackingEvent(o, latitude, longitude, "Position du livreur enregistrée"));
    }

    private TrackingEvent lastCoordinate(Long orderId) {
        return trackingEventRepository.findByOrderIdOrderByHappenedAtAsc(orderId).stream()
                .filter(TrackingEvent::hasCoordinates)
                .reduce((first, second) -> second)
                .orElse(null);
    }

    private void requireAssignedDeliverer(DeliveryOrder o, Deliverer deliverer) {
        if (deliverer == null) {
            throw new BusinessException("Votre profil livreur est introuvable.");
        }
        if (o.delivererRef() == null || !o.delivererRef().id().equals(deliverer.id())) {
            throw new BusinessException("Cette commande ne vous est pas affectée.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<EscalationResponse> escalations() {
        LocalDateTime now = LocalDateTime.now();
        return orderRepository.findByArrivedAtIsNotNullAndClientContactedFalseOrderByArrivedAtAsc().stream()
                .filter(o -> o.status() == OrderStatus.EN_TRANSIT)
                .filter(o -> o.arrivedAt() != null
                        && Duration.between(o.arrivedAt(), now).toMinutes() >= thresholdMinutes)
                .map(o -> toResponse(o, now))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countEscalations() {
        return escalations().size();
    }

    @Override
    public int thresholdMinutes() {
        return thresholdMinutes;
    }

    @Override
    @Transactional
    public EscalationResponse contactClient(Long orderId, User actor, IncidentType type, String note) {
        DeliveryOrder o = get(orderId);
        if (o.arrivedAt() == null) {
            throw new BusinessException("Le livreur n'est pas encore arrivé sur cette course.");
        }
        o.markClientContacted();
        orderRepository.save(o);
        String detail = note == null || note.isBlank() ? "" : " : " + note;
        log(o, "Client contacté par " + actor.fullName() + detail);
        if (type != null) {
            Incident incident = new Incident(null, type, IncidentPriority.NORMALE, IncidentStatus.OUVERT,
                    note == null || note.isBlank()
                            ? "Client contacté par " + actor.fullName() + " (livraison non validée)"
                            : note,
                    LocalDateTime.now());
            incident.setOrder(o);
            incident.setDeliverer(o.delivererRef());
            incidentRepository.save(incident);
        }
        return toResponse(o, LocalDateTime.now());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackingEvent> latestEvents(int limit) {
        int bounded = Math.max(1, limit);
        return trackingEventRepository.findTop100ByOrderByHappenedAtDesc().stream()
                .limit(bounded)
                .toList();
    }

    private void log(DeliveryOrder o, String comment) {
        trackingEventRepository.save(new TrackingEvent(o, o.status(), o.status(), comment));
    }

    private EscalationResponse toResponse(DeliveryOrder o, LocalDateTime now) {
        long waiting = o.arrivedAt() == null ? 0 : Duration.between(o.arrivedAt(), now).toMinutes();
        User client = o.clientRef();
        return new EscalationResponse(o.id(), o.number(), o.client(), client == null ? null : client.phone(),
                o.deliverer(), o.delivererRef() == null ? null : o.delivererRef().phone(), o.zone(),
                o.deliveryAddress(), o.priority(), o.arrivedAt(), waiting);
    }

    private DeliveryOrder get(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande inconnue: " + orderId));
    }
}
