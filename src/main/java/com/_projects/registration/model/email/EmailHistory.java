package com._projects.registration.model.email;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String recipient;
    private String subject;
    @Column(length = 2000)
    private String body;
    private LocalDateTime sentAt;
    private boolean success;
    private String errorMessage;
}
