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
import java.util.List;
import java.util.ArrayList;

import com._projects.registration.model.security.User;
import java.time.LocalDateTime;

/**
 * Entity representing a step of the registration process.
 * 
 * Each step contains specific data according to its number :
 * - Step 1: Personal information
 * - Step 2: Contact/Address information
 * - Step 3: Academic/education information
 * - Step 4: List of uploaded document IDs
 * - Step 5: Choice of majors
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StepRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private int stepNumber;
    
    @Enumerated(EnumType.STRING) 
    @Column(nullable = false)
    private StepStatus status;
    
    @Column(nullable = false)
    private LocalDateTime lastModifiedDate;
    
    @Version
    private Long version;

    /**
     * JSON data of the step.
     * For step 4: contains the list of uploaded document IDs
     */
    @Column(columnDefinition = "TEXT")
    private String data;
    
    /**
     * Validation/rejection comment by the agent
     * Stored as TEXT to allow for longer comments
     */
    @Column(columnDefinition = "TEXT")
    private String validationComment;
    
    /**
     * Validation/rejection date and time
     */
    private LocalDateTime validatedAt;
    
    /**
     * ID of the agent who validated/rejected the step
     */
    private Long validatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validator_id")
    private User validator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    @JsonBackReference
    private Application application;

    public StepRegistration(int stepNumber, Application application) {
        this.stepNumber = stepNumber;
        this.application = application;
        this.status = StepStatus.IN_PROGRESS;
        this.lastModifiedDate = LocalDateTime.now();
    }

    /**
     * Constructor with initial status
     */
    public StepRegistration(int stepNumber, Application application, StepStatus initialStatus) {
        this.stepNumber = stepNumber;
        this.application = application;
        this.status = initialStatus;
        this.lastModifiedDate = LocalDateTime.now();
    }

    @JsonProperty("dataObject")
    public Map<String, Object> getDataObject() throws IOException {
        if (this.data == null) {
            return new java.util.HashMap<>();
        }
        ObjectMapper mapper = new ObjectMapper();
        return mapper.readValue(this.data, new TypeReference<Map<String, Object>>() {});
    }
    
    /**
     * Retrieves the list of document IDs for step 4
     */
    @JsonProperty("documentIds")
    public List<Long> getDocumentIds() throws IOException {
        if (this.stepNumber != 4 || this.data == null) {
            return new ArrayList<>();
        }
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> dataMap = mapper.readValue(this.data, new TypeReference<Map<String, Object>>() {});
        Object documentIds = dataMap.get("documentIds");
        if (documentIds instanceof List) {
            return (List<Long>) documentIds;
        }
        return new ArrayList<>();
    }
    
    /**
     * Updates the list of document IDs for step 4
     */
    public void setDocumentIds(List<Long> documentIds) throws IOException {
        if (this.stepNumber == 4) {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> dataMap = this.data != null ? 
                mapper.readValue(this.data, new TypeReference<Map<String, Object>>() {}) : 
                new java.util.HashMap<>();
            dataMap.put("documentIds", documentIds);
            this.data = mapper.writeValueAsString(dataMap);
        }
    }
}
