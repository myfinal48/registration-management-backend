package com._projects.registration.dto.core;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AppealResponseDTO {
    private Long id;
    private String reason;
    private LocalDateTime appealDate;
    private String response;
    private LocalDateTime responseDate;
    private boolean resolved;
    private boolean approved;
    private List<Long> documentIds;
} 