package com.example.tpe.livraison.dto.request;

import jakarta.validation.constraints.*;

public record CreateDelivererRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank String phone,
        @NotBlank String vehicle,
        @NotBlank String zone,
        @Positive(message = "La capacité maximale doit être positive") int maxCapacity,
        @Positive(message = "La capacité en poids doit être positive") Double maxWeightKg,
        @Positive(message = "La capacité en volume doit être positive") Double maxVolumeM3,
        @DecimalMin(value = "-90.0", message = "La latitude doit être comprise entre -90 et 90")
        @DecimalMax(value = "90.0", message = "La latitude doit être comprise entre -90 et 90") Double latitude,
        @DecimalMin(value = "-180.0", message = "La longitude doit être comprise entre -180 et 180")
        @DecimalMax(value = "180.0", message = "La longitude doit être comprise entre -180 et 180") Double longitude,
        @DecimalMin(value = "0.0", message = "La note doit être comprise entre 0 et 5")
        @DecimalMax(value = "5.0", message = "La note doit être comprise entre 0 et 5") Double rating) {
}
