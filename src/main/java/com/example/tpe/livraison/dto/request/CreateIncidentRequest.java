package com.example.tpe.livraison.dto.request;

import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateIncidentRequest(
        @NotNull IncidentType type,
        IncidentPriority priority,
        @NotBlank @Size(max = 400) String description) {
}
