package com.example.tpe.livraison.dto.request;

import com.example.tpe.livraison.entity.UserRole;
import jakarta.validation.constraints.*;

public record RegistrationRequest(@NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName, @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(max = 30) String phone, @Size(max = 150) String company,
        @NotNull UserRole role, @NotBlank @Size(min = 8) String password) {
}