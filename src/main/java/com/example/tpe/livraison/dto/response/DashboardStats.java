package com.example.tpe.livraison.dto.response;

import java.util.List;

public record DashboardStats(long todayCount, long todayDelta, long inProgress, int successRate, long delivered,
        double revenue, int onTimeRate, int fleetUsage, long openIncidents, long pendingValidation,
        List<Integer> weekly, int chartMax) {
}
