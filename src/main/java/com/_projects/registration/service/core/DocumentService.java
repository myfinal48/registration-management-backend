package com._projects.registration.service.core;

import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.model.security.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Service de gestion des documents uploadés.
 * Gère l'upload, la validation et la liaison avec l'étape 4 du processus d'inscription.
 */
public interface DocumentService {
    
    /**
     * Upload un document et met à jour l'étape 4 correspondante
     * @param file Le fichier à uploader
     * @param type Le type de document
     * @param userId L'ID de l'utilisateur
     * @return Le document uploadé
     */
    UploadedDocument upload(MultipartFile file, DocumentType type, Long userId);
    
    /**
     * @deprecated Utiliser getDocumentsByApplicationId pour la nouvelle logique métier
     */
    @Deprecated
    List<UploadedDocument> getDocumentsByUser(Long userId);
    
    /**
     * Valide ou rejette un document et met à jour l'étape 4 correspondante
     * @param documentId L'ID du document
     * @param status Le nouveau statut
     * @param comment Le commentaire de validation/rejet
     * @param user L'utilisateur qui effectue la validation
     * @return Le document mis à jour
     */
    UploadedDocument validate(Long documentId, DocumentStatus status, String comment, User user);
    
    /**
     * Récupère un document par son ID
     */
    UploadedDocument getById(Long id);
    
    /**
     * Supprime un document et met à jour l'étape 4 correspondante
     */
    void delete(Long id);
    
    /**
     * Récupère tous les documents d'une candidature
     */
    List<UploadedDocument> getDocumentsByApplicationId(Long applicationId);
    
    /**
     * Synchronise l'étape 4 avec l'état actuel des documents
     * @param applicationId L'ID de la candidature
     */
    void synchronizeStep4WithDocuments(Long applicationId);
    
    /**
     * Vérifie si tous les documents requis sont uploadés et validés
     * @param applicationId L'ID de la candidature
     * @return true si tous les documents sont validés
     */
    boolean areAllDocumentsValidated(Long applicationId);
    
    /**
     * Vérifie si au moins un document est rejeté
     * @param applicationId L'ID de la candidature
     * @return true si au moins un document est rejeté
     */
    boolean hasAnyDocumentRejected(Long applicationId);
}