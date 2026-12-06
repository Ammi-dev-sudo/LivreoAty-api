package com.example.tpe.livraison.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.Map;

public record TariffRequest(
        @PositiveOrZero double baseFare,
        @PositiveOrZero double pricePerKm,
        @PositiveOrZero double pricePerKg,
        @PositiveOrZero double pricePerVolume,
        @DecimalMin(value = "1.0", message = "Le multiplicateur d'urgence doit être au moins égal à 1") double urgentMultiplier,
        @PositiveOrZero Double roadFactor,
        @PositiveOrZero double zoneSurchargePercent,
        Map<String, Double> zoneSurcharges) {
}
