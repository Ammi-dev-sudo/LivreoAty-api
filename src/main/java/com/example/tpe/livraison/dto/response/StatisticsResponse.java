package com.example.tpe.livraison.dto.response;

import java.util.Map;

/**
 * Statistiques de livraison.
 *
 * @param totalMeasuredDistanceKm distance effectivement mesurée par le suivi GPS des
 *        commandes livrées. Les commandes sans positions enregistrées ne contribuent
 *        pas : cet indicateur n'est donc pas le kilométrage exhaustif de toutes les
 *        livraisons, mais uniquement la distance réellement parcourue et mesurée.
 * @param totalPlannedDistanceKm distance planifiée (route estimée à la commande) des
 *        commandes livrées. Toujours renseignée, elle donne le kilométrage total
 *        planifié de toutes les livraisons réalisées, y compris celles sans GPS.
 */
public record StatisticsResponse(long totalOrders, long delivered, long failed, long cancelled, long inProgress,
        double successRate, double failureRate, double averageDeliveryMinutes, double totalRevenue,
        double averageRevenue, double totalMeasuredDistanceKm, double totalPlannedDistanceKm,
        Map<String, Long> deliveriesByDeliverer, Map<String, Double> revenueByDeliverer,
        long clientCount, long delivererCount) {
}
