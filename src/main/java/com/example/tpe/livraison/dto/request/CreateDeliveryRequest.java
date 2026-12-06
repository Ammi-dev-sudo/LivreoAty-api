package com.example.tpe.livraison.dto.request;

import com.example.tpe.livraison.entity.OrderPriority;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

public record CreateDeliveryRequest(
        @NotBlank String objet,
        @NotBlank String pickupAddress,
        @NotBlank String deliveryAddress,
        @NotBlank String receiver,
        @NotNull @FutureOrPresent LocalDate date,
        @NotNull LocalTime time,
        @Positive double weight,
        @PositiveOrZero Double volume,
        @Positive Integer quantity,
        Boolean fragile,
        @Size(max = 80) String zone,
        @NotNull Long companyId,
        OrderPriority priority,
        Double pickupLat,
        Double pickupLng,
        Double deliveryLat,
        Double deliveryLng) {
}
