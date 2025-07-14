package com._projects.registration.dto.core;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Step2DTO {
    @NotBlank private String phone;
    @Email @NotBlank private String email;
    @NotBlank private String address;
    @NotBlank private String country;
    @NotBlank private String city;
    @NotBlank private String district;
} 