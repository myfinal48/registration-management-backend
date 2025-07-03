package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class Etape4DTO {
    // Ajoutez ici les champs nécessaires
    @NotNull
    private Long filierePrimaireId;
    @NotNull private Long filiereSecondaireId;
} 