package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.service.AssignmentService;
import com.example.tpe.livraison.util.GeoUtil;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AssignmentServiceImpl implements AssignmentService {

    /**
     * Score attribué lorsque la distance ne peut pas être mesurée (position du
     * livreur ou de l'enlèvement manquante). On reste neutre plutôt que d'inventer
     * des coordonnées qui fausseraient le classement.
     */
    private static final double NEUTRAL_DISTANCE_SCORE = 0.5;

    private final DelivererRepository delivererRepository;

    public AssignmentServiceImpl(DelivererRepository delivererRepository) {
        this.delivererRepository = delivererRepository;
    }

    @Override
    public Deliverer bestDeliverer(DeliveryOrder order) {
        List<Deliverer> candidates = delivererRepository
                .findByStatusInAndActiveTrue(List.of(DelivererStatus.DISPONIBLE, DelivererStatus.EN_LIVRAISON))
                .stream()
                .filter(d -> canTransport(d, order))
                .toList();
        if (candidates.isEmpty()) {
            return null;
        }
        Comparator<Deliverer> byScore = Comparator
                .comparingDouble((Deliverer d) -> score(d, order))
                .thenComparingDouble(d -> {
                    Double distance = distance(d, order);
                    // Distance inconnue : moins prioritaire qu'une distance connue.
                    return distance == null ? Double.NEGATIVE_INFINITY : -distance;
                });
        return candidates.stream().max(byScore).orElse(null);
    }

    @Override
    public boolean canTransport(Deliverer d, DeliveryOrder order) {
        if (d == null || !d.isActive()) {
            return false;
        }
        if (d.status() == DelivererStatus.INDISPONIBLE || d.status() == DelivererStatus.PAUSE) {
            return false;
        }
        if (d.currentLoad() >= d.maxCapacity()) {
            return false;
        }
        double weight = order.colis() != null ? order.colis().weight() : order.weight();
        double volume = order.colis() != null ? order.colis().volume() : order.volume();
        return weight <= d.maxWeightKg() && volume <= d.maxVolumeM3();
    }

    private double score(Deliverer d, DeliveryOrder order) {
        boolean urgent = order.priority() == OrderPriority.URGENTE;
        Double distance = distance(d, order);
        double distanceScore = distance == null ? NEUTRAL_DISTANCE_SCORE : 1.0 / (1.0 + distance);
        double zoneScore = order.zone() != null && order.zone().equalsIgnoreCase(d.zone()) ? 1.0 : 0.0;
        double capacityRatio = d.maxCapacity() == 0 ? 1.0 : (double) d.currentLoad() / d.maxCapacity();
        double capacityScore = 1.0 - Math.min(1.0, capacityRatio);
        double loadScore = 1.0 / (1.0 + d.currentLoad());
        double ratingScore = d.rating() / 5.0;

        double wDist = urgent ? 0.35 : 0.30;
        double wZone = urgent ? 0.25 : 0.20;
        double wCap = 0.20;
        double wLoad = urgent ? 0.10 : 0.15;
        double wRating = urgent ? 0.10 : 0.15;

        return wDist * distanceScore + wZone * zoneScore + wCap * capacityScore
                + wLoad * loadScore + wRating * ratingScore;
    }

    /**
     * Distance réelle entre le livreur et le point d'enlèvement, ou {@code null}
     * lorsque l'une des deux positions est absente. Aucune coordonnée par défaut
     * n'est utilisée afin de ne pas produire un score trompeur.
     */
    private Double distance(Deliverer d, DeliveryOrder order) {
        if (d.latitude() == null || d.longitude() == null
                || order.pickupLat() == null || order.pickupLng() == null) {
            return null;
        }
        return GeoUtil.haversineKm(d.latitude(), d.longitude(), order.pickupLat(), order.pickupLng());
    }
}
