package com._projects.registration.model.core;

import com._projects.registration.model.core.enums.StepStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Map;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepRegistration {
    @Id
    @GeneratedValue
    private Long id;
    private int stepNumber;
    @Enumerated(EnumType.STRING) private StepStatus status;
    private LocalDateTime lastModifiedDate;
    @Version
    private Long version;

    private String data;

    @ManyToOne
    @JsonBackReference
    private CandidateApplication application;

    public StepRegistration(int stepNumber, CandidateApplication application) {
        this.stepNumber = stepNumber;
        this.application = application;
        this.status = StepStatus.IN_PROGRESS;
        this.lastModifiedDate = LocalDateTime.now();
    }

    @JsonProperty("dataObject")
    public Map<String, Object> getDataObject() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(this.data, new TypeReference<Map<String, Object>>() {});
    }
}
