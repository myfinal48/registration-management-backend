package com._projects.registration.dto.core;

import lombok.Data;

@Data
public class MajorDTO {
    private Long id;
    private String name;
    private String code;
    private String description;
    private boolean isActive = true;
}
