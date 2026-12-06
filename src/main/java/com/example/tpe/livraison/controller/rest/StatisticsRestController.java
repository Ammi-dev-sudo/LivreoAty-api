package com.example.tpe.livraison.controller.rest;

import com.example.tpe.livraison.dto.response.StatisticsResponse;
import com.example.tpe.livraison.service.StatisticsService;
import com.example.tpe.livraison.util.StatisticsPeriod;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsRestController {

    private final StatisticsService statisticsService;

    public StatisticsRestController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping({"/deliveries", "/revenue"})
    public StatisticsResponse stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long delivererId,
            @RequestParam(required = false) String zone,
            @RequestParam(required = false) StatisticsPeriod period) {
        LocalDate reference = LocalDate.now();
        LocalDate effectiveFrom = StatisticsPeriod.resolveFrom(period, from, reference);
        LocalDate effectiveTo = StatisticsPeriod.resolveTo(period, to, reference);
        return statisticsService.compute(effectiveFrom, effectiveTo, delivererId, zone);
    }
}
