package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.response.DashboardStats;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.repository.IncidentRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.service.DashboardService;
import com.example.tpe.livraison.service.TrackingService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final OrderRepository orderRepository;
    private final DelivererRepository delivererRepository;
    private final IncidentRepository incidentRepository;
    private final TrackingService trackingService;

    public DashboardServiceImpl(OrderRepository orderRepository, DelivererRepository delivererRepository,
            IncidentRepository incidentRepository, TrackingService trackingService) {
        this.orderRepository = orderRepository;
        this.delivererRepository = delivererRepository;
        this.incidentRepository = incidentRepository;
        this.trackingService = trackingService;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardStats load() {
        List<DeliveryOrder> all = orderRepository.findAll();
        LocalDate today = LocalDate.now();

        long todayCount = countOn(all, today);
        long yesterdayCount = countOn(all, today.minusDays(1));
        long inProgress = all.stream().filter(o -> o.status() == OrderStatus.ASSIGNEE
                || o.status() == OrderStatus.PRISE_EN_CHARGE || o.status() == OrderStatus.EN_TRANSIT).count();
        long delivered = all.stream().filter(o -> o.status() == OrderStatus.LIVREE).count();
        long failed = all.stream().filter(o -> o.status() == OrderStatus.ECHEC_LIVRAISON).count();
        long concluded = delivered + failed;
        int successRate = concluded == 0 ? 0 : (int) Math.round(delivered * 100.0 / concluded);
        double revenue = all.stream().filter(o -> o.status() == OrderStatus.LIVREE)
                .mapToDouble(DeliveryOrder::price).sum();

        long onTime = all.stream().filter(o -> o.status() == OrderStatus.LIVREE && o.proof() != null
                && o.proof().proofDate() != null && o.deliveryDateTime() != null
                && !o.proof().proofDate().isAfter(o.deliveryDateTime())).count();
        int onTimeRate = delivered == 0 ? 100 : (int) Math.round(onTime * 100.0 / delivered);

        List<Deliverer> fleet = delivererRepository.findByActiveTrueOrderByLastNameAsc();
        int capacity = fleet.stream().mapToInt(Deliverer::maxCapacity).sum();
        int load = fleet.stream().mapToInt(Deliverer::currentLoad).sum();
        int fleetUsage = capacity == 0 ? 0 : (int) Math.round(load * 100.0 / capacity);

        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Integer> weekly = new ArrayList<>();
        int chartMax = 0;
        for (int i = 0; i < 7; i++) {
            int count = (int) countOn(all, monday.plusDays(i));
            weekly.add(count);
            chartMax = Math.max(chartMax, count);
        }

        long todayDelta = yesterdayCount == 0 ? (todayCount > 0 ? 100 : 0)
                : Math.round((todayCount - yesterdayCount) * 100.0 / yesterdayCount);

        return new DashboardStats(todayCount, todayDelta, inProgress, successRate, delivered, revenue, onTimeRate,
                fleetUsage, incidentRepository.countByStatus(IncidentStatus.OUVERT), trackingService.countEscalations(),
                weekly, chartMax);
    }

    private static long countOn(List<DeliveryOrder> orders, LocalDate day) {
        return orders.stream()
                .filter(o -> o.createdAt() != null && o.createdAt().toLocalDate().equals(day))
                .count();
    }
}
