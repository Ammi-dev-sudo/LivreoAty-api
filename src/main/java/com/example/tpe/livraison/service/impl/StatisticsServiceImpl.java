package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.response.StatisticsResponse;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.DeliveryProof;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.repository.UserRepository;
import com.example.tpe.livraison.service.StatisticsService;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatisticsServiceImpl implements StatisticsService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DelivererRepository delivererRepository;

    public StatisticsServiceImpl(OrderRepository orderRepository, UserRepository userRepository,
            DelivererRepository delivererRepository) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.delivererRepository = delivererRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public StatisticsResponse compute(LocalDate from, LocalDate to, Long delivererId, String zone) {
        List<DeliveryOrder> orders = orderRepository.findAll().stream()
                .filter(o -> withinRange(o, from, to))
                .filter(o -> delivererId == null || (o.delivererRef() != null && o.delivererRef().id().equals(delivererId)))
                .filter(o -> zone == null || zone.isBlank()
                        || (o.zone() != null && o.zone().equalsIgnoreCase(zone)))
                .toList();

        long total = orders.size();
        long delivered = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE).count();
        long failed = orders.stream().filter(o -> o.status() == OrderStatus.ECHEC_LIVRAISON
                || o.status() == OrderStatus.RETOURNEE).count();
        long cancelled = orders.stream().filter(o -> o.status() == OrderStatus.ANNULEE).count();
        long inProgress = total - delivered - failed - cancelled;

        double totalRevenue = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToDouble(DeliveryOrder::price).sum();
        // Distance réellement mesurée par le suivi GPS : les commandes sans positions
        // enregistrées ne contribuent pas (ce n'est pas la somme des trajets planifiés).
        double totalMeasuredDistance = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .filter(DeliveryOrder::hasMeasuredDistance)
                .mapToDouble(DeliveryOrder::actualDistance).sum();
        // Distance planifiée (route estimée à la commande) : toujours renseignée, elle
        // couvre l'ensemble des livraisons réalisées, y compris sans suivi GPS.
        double totalPlannedDistance = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToDouble(DeliveryOrder::distance).sum();
        double averageRevenue = delivered == 0 ? 0 : totalRevenue / delivered;

        long concluded = delivered + failed;
        double successRate = concluded == 0 ? 0 : delivered * 100.0 / concluded;
        double failureRate = concluded == 0 ? 0 : failed * 100.0 / concluded;

        double averageMinutes = orders.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToLong(StatisticsServiceImpl::deliveryMinutes)
                .filter(m -> m >= 0)
                .average().orElse(0);

        Map<String, Long> deliveriesByDeliverer = new LinkedHashMap<>();
        Map<String, Double> revenueByDeliverer = new LinkedHashMap<>();
        for (DeliveryOrder o : orders) {
            if (o.status() != OrderStatus.LIVREE) {
                continue;
            }
            String name = o.deliverer() == null ? "Non affectée" : o.deliverer();
            deliveriesByDeliverer.merge(name, 1L, Long::sum);
            revenueByDeliverer.merge(name, o.price(), Double::sum);
        }

        long clientCount = userRepository.countByRoleAndActiveTrue(UserRole.CLIENT)
                + userRepository.countByRoleAndActiveTrue(UserRole.ENTREPRISE);
        long delivererCount = delivererRepository.countByActiveTrue();

        return new StatisticsResponse(total, delivered, failed, cancelled, inProgress, round(successRate),
                round(failureRate), round(averageMinutes), round(totalRevenue), round(averageRevenue),
                round(totalMeasuredDistance), round(totalPlannedDistance), deliveriesByDeliverer,
                revenueByDeliverer, clientCount, delivererCount);
    }

    /**
     * Durée du trajet : temps écoulé entre le départ du livreur et son arrivée à
     * destination. Les commandes dépourvues de ces jalons sont exclues du calcul.
     */
    private static long deliveryMinutes(DeliveryOrder o) {
        if (o.departedAt() == null || o.arrivedAt() == null) {
            return -1;
        }
        return Duration.between(o.departedAt(), o.arrivedAt()).toMinutes();
    }

    private static boolean withinRange(DeliveryOrder o, LocalDate from, LocalDate to) {
        LocalDate date = statisticsDate(o);
        if (date == null) {
            return true;
        }
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    /**
     * Date de référence pour les statistiques : date de livraison effective lorsque la
     * commande est livrée, date réelle de l'événement terminal lorsqu'elle a été
     * annulée / échouée / retournée, sinon date de livraison prévue, puis date demandée
     * et enfin date de création en dernier recours.
     */
    private static LocalDate statisticsDate(DeliveryOrder o) {
        if (o == null) {
            return null;
        }
        if (o.status() == OrderStatus.LIVREE) {
            DeliveryProof proof = o.proof();
            if (proof != null && proof.proofDate() != null) {
                return proof.proofDate().toLocalDate();
            }
        } else if (o.status() == OrderStatus.ECHEC_LIVRAISON || o.status() == OrderStatus.RETOURNEE
                || o.status() == OrderStatus.ANNULEE) {
            // Date réelle de l'événement terminal lorsqu'elle est connue.
            if (o.closedAt() != null) {
                return o.closedAt().toLocalDate();
            }
            if (o.deliveryDateTime() != null) {
                return o.deliveryDateTime().toLocalDate();
            }
            if (o.expectedDate() != null) {
                return o.expectedDate();
            }
            return o.createdAt() == null ? null : o.createdAt().toLocalDate();
        }
        if (o.deliveryDateTime() != null) {
            return o.deliveryDateTime().toLocalDate();
        }
        if (o.expectedDate() != null) {
            return o.expectedDate();
        }
        return o.createdAt() == null ? null : o.createdAt().toLocalDate();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
