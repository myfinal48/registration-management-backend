package com._projects.registration.dto.core;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Etape2DTO {
    // Ajoutez ici les champs nécessaires
    @NotBlank
    private String adresse;
    @NotBlank private String ville;
    @NotBlank private String pays;
    @NotBlank private String telephone;
    @Email
    @NotBlank private String email;
} 