package com._projects.registration.dto.core;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationFormDTO {
    @Valid @NotNull private Step1DTO personalInfo;
    @Valid @NotNull private Step2DTO contactInfo;
    @Valid @NotNull private Step3DTO education;
    @Valid @NotNull private Step4DTO majorChoices;
}
