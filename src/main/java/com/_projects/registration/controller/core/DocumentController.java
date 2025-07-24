package com._projects.registration.controller.core;

import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.dto.core.UploadedDocumentDTO;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.service.core.DocumentService;
import com._projects.registration.service.core.DocumentServiceImpl;
import com._projects.registration.service.core.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com._projects.registration.model.security.User;
import org.springframework.core.io.Resource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;

import com._projects.registration.repository.core.ApplicationRepository;
import org.springframework.http.HttpStatus;

import java.util.List;
import org.springframework.core.io.InputStreamResource;
import java.io.ByteArrayOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("${api.prefix}/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final FileStorageService fileStorageService;
    private final AuditLogService auditLogService;
    private final ApplicationRepository applicationRepository;

    @Operation(
        summary = "Upload a document", 
        description = "Upload a file for a given document type. Le document aura automatiquement le statut PENDING en attente de validation par un agent ou administrateur."
    )
    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<UploadedDocumentDTO> upload(
            @Parameter(description = "File to upload", required = true)
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "Document type. Possible values: CNI_RECTO, CNI_VERSO, BIRTH_CERTIFICATE, DIPLOME_BAC, DIPLOME_SUP, PHOTO_IDENTITE. You must use one of these exact values.", required = true, example = "CNI_RECTO")
            @RequestParam("type") DocumentType type,
            @AuthenticationPrincipal User user) {
        Long userId = user.getId();
        UploadedDocument document = documentService.upload(file, type, userId);
        return ResponseEntity.ok(convertToDTO(document));
    }

    // (Optionnel) Endpoint moderne par applicationId
    @GetMapping("/application/{applicationId}")
    @Operation(
        summary = "Get documents by application ID",
        description = "Récupère tous les documents associés à une candidature spécifique avec leur statut actuel (PENDING, VALIDATED, REJECTED)."
    )
    public ResponseEntity<List<UploadedDocumentDTO>> getDocumentsByApplication(@PathVariable Long applicationId) {
        var application = applicationRepository.findById(applicationId);
        if (application.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(null);
        }
        List<UploadedDocument> documents = documentService.getDocumentsByApplicationId(applicationId);
        List<UploadedDocumentDTO> dtos = documents.stream()
            .map(this::convertToDTO)
            .toList();
        return ResponseEntity.ok(dtos);
    }

    @PatchMapping("/{id}/valider")
    @Operation(
        summary = "Validate or reject a document",
        description = "Permet à un agent ou administrateur de valider (VALIDATED) ou rejeter (REJECTED) un document en attente (PENDING). Un commentaire est obligatoire en cas de rejet."
    )
    public ResponseEntity<UploadedDocumentDTO> validate(
            @PathVariable Long id,
            @RequestParam DocumentStatus status,
            @RequestParam(required = false) String comment,
            @AuthenticationPrincipal User user) {
        if (status == DocumentStatus.REJECTED && (comment == null || comment.isBlank())) {
            return ResponseEntity.badRequest().body(null);
        }
        UploadedDocument document = documentService.validate(id, status, comment, user);
        return ResponseEntity.ok(convertToDTO(document));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long id, @AuthenticationPrincipal User user) {
        UploadedDocument doc = documentService.getById(id);
        Resource file = fileStorageService.getFileAsResource(doc.getFilePath());
        // Audit log
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user != null ? user.getId() : null);
            logDto.setUserRole(user != null ? user.getRole().name() : null);
            logDto.setActionType(ActionType.EXPORT_DOWNLOAD);
            logDto.setTarget("UploadedDocument");
            logDto.setTargetId(doc.getId());
            logDto.setSuccess(true);
            logDto.setDetails("Document downloaded: " + doc.getFileName());
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Erreur lors du logging d'audit (téléchargement document): " + e.getMessage());
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFileName() + "\"")
                .body(file);
    }

    @GetMapping("/user/zip")
    public ResponseEntity<InputStreamResource> downloadAllDocumentsAsZip(@AuthenticationPrincipal User user) throws Exception {
        var docs = documentService.getDocumentsByUser(user.getId());
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        java.util.List<String> missingFiles = new java.util.ArrayList<>();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (var doc : docs) {
                try {
                    var resource = fileStorageService.getFileAsResource(doc.getFilePath());
                    zos.putNextEntry(new ZipEntry(doc.getFileName()));
                    var is = resource.getInputStream();
                    is.transferTo(zos);
                    is.close();
                    zos.closeEntry();
                } catch (Exception e) {
                    // Logger l'erreur et ajouter le fichier à la liste des manquants
                    org.slf4j.LoggerFactory.getLogger(DocumentController.class).warn("Missing or unreadable file: {}", doc.getFileName());
                    missingFiles.add(doc.getFileName());
                }
            }
        }
        if (!missingFiles.isEmpty()) {
            throw new com._projects.registration.exceptions.ApiException(
                "Some files are missing or unreadable: " + String.join(", ", missingFiles),
                org.springframework.http.HttpStatus.NOT_FOUND,
                null
            );
        }
        InputStreamResource resource = new InputStreamResource(new java.io.ByteArrayInputStream(baos.toByteArray()));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=documents.zip")
                .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @DeleteMapping("/{id}")
    @Operation(
        summary = "Delete a document",
        description = "Supprime un document. Seuls les documents avec le statut PENDING ou REJECTED peuvent être supprimés. Les documents VALIDATED ne peuvent pas être supprimés."
    )
    public ResponseEntity<?> deleteDocument(@PathVariable Long id, @AuthenticationPrincipal User user) {
        UploadedDocument doc = documentService.getById(id);
        if (doc.getStatus() == com._projects.registration.model.core.enums.DocumentStatus.PENDING ||
                doc.getStatus() == com._projects.registration.model.core.enums.DocumentStatus.REJECTED) {
            documentService.delete(id);
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.status(403).body("Le document validé ne peut pas être supprimé.");
        }
    }

    /**
     * Converts an UploadedDocument entity to an UploadedDocumentDTO
     * @param document The UploadedDocument entity to convert
     * @return The converted UploadedDocumentDTO
     */
    private UploadedDocumentDTO convertToDTO(UploadedDocument document) {
        if (document == null) {
            return null;
        }
        
        UploadedDocumentDTO dto = new UploadedDocumentDTO();
        dto.setId(document.getId());
        dto.setType(document.getType());
        dto.setFileName(document.getFileName());
        dto.setMimeType(document.getMimeType());
        dto.setSize(document.getSize());
        dto.setUploadedAt(document.getUploadedAt());
        dto.setStatus(document.getStatus());
        dto.setLabel(document.getLabel());
        dto.setValid(document.getValid());
        dto.setValidatedAt(document.getValidatedAt());
        dto.setValidationComment(document.getValidationComment());
        
        if (document.getApplication() != null) {
            dto.setApplicationId(document.getApplication().getId());
        }
        
        return dto;
    }
}