package com._projects.registration.dto.core;

import com._projects.registration.validation.MinAge;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class Step1DTO {
    @NotBlank
    @Pattern(regexp = "^[A-Za-zÀ-ÿ\\s-]+$", message = "Last name must contain only letters")
    private String lastName;

    @NotEmpty
    private List<@Pattern(regexp = "^[A-Za-zÀ-ÿ\\s-]+$", message = "First name must contain only letters") String> firstNames;

    @NotBlank
    @Pattern(regexp = "M|F|Non-binary", message = "Gender must be M, F or Non-binary")
    private String gender;

    @NotNull
    @Past
    @MinAge(16)
    private LocalDate birthDate;

    @NotBlank
    private String nationality;

    @NotBlank
    @Pattern(regexp = "CNI|Passport|BirthCertificate", message = "ID type must be CNI, Passport or BirthCertificate")
    private String idType;
} 