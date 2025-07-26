package com._projects.registration.service.core;

import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.StepRegistration;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.model.core.enums.StepStatus;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.repository.core.StepRegistrationRepository;
import com._projects.registration.service.core.storage.FileStorageService;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.security.User;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

/**
 * Implémentation du service de gestion des documents.
 * Gère l'upload, la validation des documents et la synchronisation avec l'étape 4.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentServiceImpl.class);

    private final UploadedDocumentRepository docRepo;
    private final ApplicationRepository appRepo;
    private final StepRegistrationRepository stepRepo;
    private final FileStorageService fileStorageService;
    private final com._projects.registration.repository.security.UserRepository userRepo;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    @Override
    public UploadedDocument upload(MultipartFile file, DocumentType type, Long userId) {
        if (file.isEmpty() || file.getSize() > 5_000_000) {
            throw new IllegalArgumentException("Fichier invalide ou trop volumineux");
        }
        String contentType = file.getContentType();
        if (contentType == null) {
            throw new IllegalArgumentException("Impossible de déterminer le type du fichier.");
        }
        String filename = file.getOriginalFilename();
        switch (type) {
            case DIPLOME_BAC, DIPLOME_SUP, BIRTH_CERTIFICATE:
                if (!contentType.equals("application/pdf") && (filename == null || !filename.toLowerCase().endsWith(".pdf"))) {
                    throw new IllegalArgumentException("Le fichier doit être un PDF");
                }
                break;
            case CNI_RECTO, CNI_VERSO, PHOTO_IDENTITE:
                if (!(contentType.equals("image/jpeg") || contentType.equals("image/png")) && (filename == null || !(filename.toLowerCase().endsWith(".jpg") || filename.toLowerCase().endsWith(".jpeg") || filename.toLowerCase().endsWith(".png")))) {
                    throw new IllegalArgumentException("Le fichier doit être une image JPG ou PNG");
                }
                break;
            default:
                throw new IllegalArgumentException("Type de document non supporté");
        }
        List<Application> apps = appRepo.findAllByUserId(userId);
        Application app;
        if (apps.isEmpty()) {
            Application newApp = new Application();
            newApp.setUser(userRepo.findById(userId).orElseThrow());
            app = appRepo.save(newApp);
        } else {
            app = apps.get(0);
        }
        // Correction : recherche du document existant par application et type
        UploadedDocument existing = docRepo.findByApplicationId(app.getId()).stream()
            .filter(d -> d.getType() == type)
            .findFirst().orElse(null);
        if (existing != null) {
            if (existing.getStatus() == DocumentStatus.VALIDATED) {
                throw new IllegalStateException("Le document est déjà validé et ne peut être modifié");
            } else if (existing.getStatus() == DocumentStatus.PENDING) {
                docRepo.delete(existing);
            }
        }
        String path = fileStorageService.saveFile(file, userId, type.name());
        // Utilisation du constructeur pour garantir le statut PENDING
        UploadedDocument doc = new UploadedDocument(
            type,
            file.getOriginalFilename(),
            path,
            file.getContentType(),
            file.getSize(),
            app
        );
        
        // Double vérification pour garantir le statut PENDING
        if (doc.getStatus() != DocumentStatus.PENDING) {
            doc.setStatus(DocumentStatus.PENDING);
        }
        
        UploadedDocument savedDoc = docRepo.save(doc);
        
        // Synchroniser l'étape 4 avec les documents
        synchronizeStep4WithDocuments(app.getId());
        
        // Log pour vérification
        logger.info("Document uploadé avec succès - ID: {}, Type: {}, Statut: {}, Utilisateur: {}", 
                savedDoc.getId(), savedDoc.getType(), savedDoc.getStatus(), userId);
        
        return savedDoc;
    }

    /**
     * @deprecated Use getDocumentsByApplicationId for all nouvelles logiques métier (par candidature)
     */
    @Override
    @Deprecated
    public List<UploadedDocument> getDocumentsByUser(Long userId) {
        return docRepo.findByApplicationUserId(userId);
    }

    @Override
    public List<UploadedDocument> getDocumentsByApplicationId(Long applicationId) {
        return docRepo.findByApplicationId(applicationId);
    }

    /**
     * @deprecated Utiliser validate(Long, DocumentStatus, String, User) pour une meilleure traçabilité
     */
    @Deprecated
    public UploadedDocument validate(Long documentId, DocumentStatus status, String comment) {
        UploadedDocument doc = docRepo.findById(documentId).orElseThrow();
        doc.setStatus(status);
        doc.setValidatedAt(LocalDateTime.now());
        if (status == DocumentStatus.REJECTED) {
            doc.setValidationComment(comment);
        } else {
            doc.setValidationComment(null);
        }
        UploadedDocument savedDoc = docRepo.save(doc);
        
        // Synchroniser l'étape 4 avec les documents
        synchronizeStep4WithDocuments(doc.getApplication().getId());
        
        // Audit log
        try {
            Long userId = doc.getApplication().getUser().getId();
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(userId);
            logDto.setUserRole(doc.getApplication().getUser().getRole().name());
            logDto.setActionType(ActionType.DOCUMENT_VALIDATION);
            logDto.setTarget("UploadedDocument");
            logDto.setTargetId(doc.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Document " + status.name().toLowerCase());
            auditLogService.log(logDto);
        } catch (Exception e) {
            logger.error("Erreur lors du logging d'audit (validation document): {}", e.getMessage());
        }
        return savedDoc;
    }

    @Override
    public UploadedDocument validate(Long documentId, DocumentStatus status, String comment, User user) {
        logger.info("Validation du document {} par l'utilisateur {} avec le statut {}", 
                   documentId, user != null ? user.getId() : "inconnu", status);
        
        UploadedDocument doc = docRepo.findById(documentId).orElseThrow(
            () -> new IllegalArgumentException("Document non trouvé avec l'ID: " + documentId)
        );
        
        doc.setStatus(status);
        doc.setValidatedAt(LocalDateTime.now());
        if (status == DocumentStatus.REJECTED) {
            doc.setValidationComment(comment);
        } else {
            doc.setValidationComment(null);
        }
        
        UploadedDocument savedDoc = docRepo.save(doc);
        
        // Synchroniser l'étape 4 avec les documents après validation
        synchronizeStep4WithDocuments(doc.getApplication().getId());
        
        // Audit log
        try {
            Long userId = user != null ? user.getId() : null;
            String userRole = user != null ? user.getRole().name() : null;
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(userId);
            logDto.setUserRole(userRole);
            logDto.setActionType(ActionType.DOCUMENT_VALIDATION);
            logDto.setTarget("UploadedDocument");
            logDto.setTargetId(doc.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Document " + status.name().toLowerCase() + 
                             (comment != null ? " - " + comment : ""));
            auditLogService.log(logDto);
        } catch (Exception e) {
            logger.error("Erreur lors du logging d'audit (validation document): {}", e.getMessage());
        }
        
        return savedDoc;
    }

    @Override
    public UploadedDocument getById(Long id) {
        return docRepo.findById(id).orElseThrow();
    }

    @Override
    public void delete(Long id) {
        logger.info("Suppression du document avec l'ID: {}", id);
        
        UploadedDocument doc = docRepo.findById(id).orElseThrow(
            () -> new IllegalArgumentException("Document non trouvé avec l'ID: " + id)
        );
        
        Long applicationId = doc.getApplication().getId();
        docRepo.deleteById(id);
        
        // Synchroniser l'étape 4 après suppression
        synchronizeStep4WithDocuments(applicationId);
    }

    @Override
    public void synchronizeStep4WithDocuments(Long applicationId) {
        logger.debug("Synchronisation de l'étape 4 pour la candidature: {}", applicationId);
        
        try {
            // Récupérer tous les documents de la candidature
            List<UploadedDocument> documents = docRepo.findByApplicationId(applicationId);
            List<Long> documentIds = documents.stream()
                    .map(UploadedDocument::getId)
                    .collect(Collectors.toList());
            
            // Récupérer ou créer l'étape 4
            Application application = appRepo.findById(applicationId).orElseThrow(
                () -> new IllegalArgumentException("Candidature non trouvée avec l'ID: " + applicationId)
            );
            
            StepRegistration step4 = stepRepo.findByApplicationAndStepNumber(application, 4)
                    .orElse(new StepRegistration(4, application, StepStatus.NOT_STARTED));
            
            // Mettre à jour les IDs de documents
            step4.setDocumentIds(documentIds);
            step4.setLastModifiedDate(LocalDateTime.now());
            
            // Déterminer le statut de l'étape 4 basé sur l'état des documents
            StepStatus newStatus = determineStep4Status(documents);
            step4.setStatus(newStatus);
            
            stepRepo.save(step4);
            
            logger.debug("Étape 4 synchronisée avec {} documents, statut: {}", 
                        documentIds.size(), newStatus);
            
        } catch (Exception e) {
            logger.error("Erreur lors de la synchronisation de l'étape 4: {}", e.getMessage(), e);
        }
    }

    @Override
    public boolean areAllDocumentsValidated(Long applicationId) {
        List<UploadedDocument> documents = docRepo.findByApplicationId(applicationId);
        
        // Vérifier que tous les types de documents requis sont présents et validés
        boolean allTypesPresent = Arrays.stream(DocumentType.values())
                .allMatch(type -> documents.stream()
                        .anyMatch(doc -> doc.getType() == type && doc.getStatus() == DocumentStatus.VALIDATED));
        
        return allTypesPresent && documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDATED);
    }

    @Override
    public boolean hasAnyDocumentRejected(Long applicationId) {
        List<UploadedDocument> documents = docRepo.findByApplicationId(applicationId);
        return documents.stream()
                .anyMatch(doc -> doc.getStatus() == DocumentStatus.REJECTED);
    }

    /**
     * Détermine le statut de l'étape 4 basé sur l'état des documents
     */
    private StepStatus determineStep4Status(List<UploadedDocument> documents) {
        if (documents.isEmpty()) {
            return StepStatus.NOT_STARTED;
        }
        
        // Si au moins un document est rejeté
        if (documents.stream().anyMatch(doc -> doc.getStatus() == DocumentStatus.REJECTED)) {
            return StepStatus.REJECTED;
        }
        
        // Si tous les documents requis sont présents et validés
        boolean allTypesPresent = Arrays.stream(DocumentType.values())
                .allMatch(type -> documents.stream()
                        .anyMatch(doc -> doc.getType() == type));
        
        if (allTypesPresent && documents.stream()
                .allMatch(doc -> doc.getStatus() == DocumentStatus.VALIDATED)) {
            return StepStatus.VALIDATED;
        }
        
        // Si au moins un document est uploadé mais pas tous validés
        return StepStatus.IN_PROGRESS;
    }
}