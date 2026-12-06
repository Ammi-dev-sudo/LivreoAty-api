package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.request.TariffRequest;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.TariffSetting;

public interface PricingService {

    TariffSetting current();

    TariffSetting update(TariffRequest request);

    double estimate(double distanceKm, double weightKg, double volumeM3, OrderPriority priority, String zone);
}
