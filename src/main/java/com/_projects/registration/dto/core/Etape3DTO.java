package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Etape3DTO {
    // Ajoutez ici les champs nécessaires
    @NotBlank
    private String etablissementPrecedent;
    @NotBlank private String niveauEtude;
    @NotBlank private String anneeObtentionDiplome;
    @NotBlank private String mention;
    @NotBlank private String paysDiplome;  
} 