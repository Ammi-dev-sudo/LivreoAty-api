package com.example.tpe.livraison.dto.request;

import jakarta.validation.constraints.NotBlank;

public record DeliveryProofRequest(@NotBlank String receiver, @NotBlank String confirmationCode, String comment) {
}