package com._projects.registration.dto.core;

import lombok.*;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionDTO {
    private String name;
    private String year;
    private LocalDate startDate;
    private LocalDate endDate;
}