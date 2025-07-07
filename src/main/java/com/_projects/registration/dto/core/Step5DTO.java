package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class Step5DTO {
    @NotNull private List<String> requiredDocuments;
} 