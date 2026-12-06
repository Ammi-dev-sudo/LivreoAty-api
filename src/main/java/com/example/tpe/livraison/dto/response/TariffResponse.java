package com.example.tpe.livraison.dto.response;

import com.example.tpe.livraison.entity.TariffSetting;
import java.time.LocalDateTime;
import java.util.Map;

public record TariffResponse(double baseFare, double pricePerKm, double pricePerKg, double pricePerVolume,
        double urgentMultiplier, double roadFactor, double zoneSurchargePercent, Map<String, Double> zoneSurcharges,
        LocalDateTime updatedAt) {

    public static TariffResponse from(TariffSetting setting) {
        return new TariffResponse(setting.baseFare(), setting.pricePerKm(), setting.pricePerKg(),
                setting.pricePerVolume(), setting.urgentMultiplier(), setting.roadFactor(),
                setting.zoneSurchargePercent(), setting.zoneSurcharges(), setting.updatedAt());
    }
}
