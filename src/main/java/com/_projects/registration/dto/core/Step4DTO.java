package com._projects.registration.dto.core;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class Step4DTO {
    @NotNull
    private String email;
    @NotNull
    private String phone;
    @NotNull
    private String address;
    @NotNull
    private String city;
    @NotNull
    private String country;
    @NotNull
    private String emergencyContact;
} 