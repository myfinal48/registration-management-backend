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
 * Entité représentant une étape du processus d'inscription.
 * 
 * Chaque étape contient des données spécifiques selon son numéro :
 * - Étape 1: Informations personnelles
 * - Étape 2: Informations de contact/adresse
 * - Étape 3: Informations académiques/éducation
 * - Étape 4: Liste des IDs de documents uploadés
 * - Étape 5: Choix de filières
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
     * Données JSON de l'étape.
     * Pour l'étape 4: contient la liste des IDs de documents uploadés
     */
    @Column(columnDefinition = "TEXT")
    private String data;
    
    /**
     * Commentaire de validation/rejet par l'agent
     */
    private String validationComment;

    /**
     * Commentaire d'appel de l'utilisateur
     */
    private String appealComment;
    
    /**
     * Date et heure de validation/rejet
     */
    private LocalDateTime validatedAt;
    
    /**
     * ID de l'agent qui a validé/rejeté l'étape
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
     * Constructeur avec statut initial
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
     * Récupère la liste d'IDs de documents pour l'étape 4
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
     * Met à jour les IDs de documents pour l'étape 4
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
