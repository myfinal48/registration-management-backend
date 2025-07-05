package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Step3DTO {
    @NotBlank
    private String previousSchool;
    @NotBlank
    private String educationLevel;
    @NotBlank
    private String graduationYear;
    @NotBlank
    private String honors;
    @NotBlank
    private String diplomaCountry;
} 