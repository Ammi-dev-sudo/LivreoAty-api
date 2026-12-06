package com.example.tpe.livraison.dto.request;

import com.example.tpe.livraison.entity.OrderPriority;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * {@code date} et {@code time} doivent etre fournis ensemble : soit les deux pour une
 * collecte planifiee, soit aucun des deux pour une collecte immediate (maintenant + 2h).
 * {@code distance} est optionnelle lorsque les coordonnees de retrait et de livraison
 * sont fournies : elle est alors calculee par le systeme. Elle est obligatoire dans le
 * cas contraire.
 */
public record CreateOrderRequest(@NotBlank String client, @NotBlank String pickupAddress,
        @NotBlank String deliveryAddress, @Positive double weight, @Positive Double distance,
        @PositiveOrZero double volume, OrderPriority priority, @Size(max = 80) String zone,
        @Size(max = 255) String description, @Positive Integer quantity, Boolean fragile,
        @FutureOrPresent LocalDate date, LocalTime time, String receiver,
        Double pickupLat, Double pickupLng, Double deliveryLat, Double deliveryLng) {
}