package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.response.StatisticsResponse;
import java.time.LocalDate;

public interface StatisticsService {

    StatisticsResponse compute(LocalDate from, LocalDate to, Long delivererId, String zone);
}
