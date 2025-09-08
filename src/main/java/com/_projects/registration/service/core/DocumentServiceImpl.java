package com._projects.registration.service.core;

import com._projects.registration.model.core.Application;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.repository.core.ApplicationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.service.core.storage.FileStorageService;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.model.security.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final UploadedDocumentRepository docRepo;
    private final ApplicationRepository appRepo;
    private final FileStorageService fileStorageService;
    private final com._projects.registration.repository.security.UserRepository userRepo;
    private final AuditLogService auditLogService;

    @Override
    public UploadedDocument upload(MultipartFile file, DocumentType type, Long userId) {
        if (file.isEmpty() || file.getSize() > 5_000_000) {
            throw new IllegalArgumentException("Invalid or too large file");
        }
        String contentType = file.getContentType();
        if (contentType == null) {
            throw new IllegalArgumentException("Unable to determine file type");
        }
        String filename = file.getOriginalFilename();
        switch (type) {
            case DIPLOME_BAC, DIPLOME_SUP, BIRTH_CERTIFICATE:
                if (!contentType.equals("application/pdf") && (filename == null || !filename.toLowerCase().endsWith(".pdf"))) {
                    throw new IllegalArgumentException("File must be a PDF");
                }
                break;
            case CNI_RECTO, CNI_VERSO, PHOTO_IDENTITE:
                if (!(contentType.equals("image/jpeg") || contentType.equals("image/png")) && (filename == null || !(filename.toLowerCase().endsWith(".jpg") || filename.toLowerCase().endsWith(".jpeg") || filename.toLowerCase().endsWith(".png")))) {
                    throw new IllegalArgumentException("File must be a JPG or PNG image");
                }
                break;
            default:
                throw new IllegalArgumentException("Unsupported document type");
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
        UploadedDocument existing = docRepo.findByApplicationId(app.getId()).stream()
            .filter(d -> d.getType() == type)
            .findFirst().orElse(null);
        if (existing != null) {
            if (existing.getStatus() == DocumentStatus.VALIDATED) {
                throw new IllegalStateException("Document already validated and cannot be modified");
            } else if (existing.getStatus() == DocumentStatus.PENDING) {
                // Remove previous pending version before replacing
                docRepo.delete(existing);
            } else if (existing.getStatus() == DocumentStatus.REJECTED) {
                // Replace rejected document in-place and move it back to PENDING
                String replacedPath = fileStorageService.saveFile(file, userId, type.name());
                existing.setFileName(file.getOriginalFilename());
                existing.setFilePath(replacedPath);
                existing.setMimeType(file.getContentType());
                existing.setSize(file.getSize());
                existing.setStatus(DocumentStatus.PENDING);
                existing.setValidatedAt(null);
                existing.setValidationComment(null);
                UploadedDocument saved = docRepo.save(existing);
                // Cleanup duplicates: keep only this saved doc for the same (applicationId, type)
                docRepo.findByApplicationId(app.getId()).stream()
                        .filter(d -> d.getType() == type && !d.getId().equals(saved.getId()))
                        .forEach(d -> docRepo.deleteById(d.getId()));
                return saved;
            }
        }
        String path = fileStorageService.saveFile(file, userId, type.name());
        UploadedDocument doc = new UploadedDocument();
        doc.setApplication(app);
        doc.setType(type);
        doc.setFileName(file.getOriginalFilename());
        doc.setFilePath(path);
        doc.setMimeType(file.getContentType());
        doc.setSize(file.getSize());
        doc.setStatus(DocumentStatus.PENDING);
        UploadedDocument savedNew = docRepo.save(doc);
        // Cleanup duplicates for safety (if any legacy duplicates exist)
        docRepo.findByApplicationId(app.getId()).stream()
                .filter(d -> d.getType() == type && !d.getId().equals(savedNew.getId()))
                .forEach(d -> docRepo.deleteById(d.getId()));
        return savedNew;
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

    public UploadedDocument validate(Long documentId, DocumentStatus status, String comment) {
        UploadedDocument doc = docRepo.findById(documentId).orElseThrow();
        doc.setStatus(status);
        doc.setValidatedAt(java.time.LocalDateTime.now());
        if (status == DocumentStatus.REJECTED) {
            doc.setValidationComment(comment);
        } else {
            doc.setValidationComment(null);
        }
        UploadedDocument savedDoc = docRepo.save(doc);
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
            System.err.println("Error logging audit (document validation): " + e.getMessage());
        }
        return savedDoc;
    }

    public UploadedDocument validate(Long documentId, DocumentStatus status, String comment, User user) {
        UploadedDocument doc = docRepo.findById(documentId).orElseThrow();
        doc.setStatus(status);
        doc.setValidatedAt(java.time.LocalDateTime.now());
        if (status == DocumentStatus.REJECTED) {
            doc.setValidationComment(comment);
        } else {
            doc.setValidationComment(null);
        }
        UploadedDocument savedDoc = docRepo.save(doc);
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
            logDto.setDetails("Document " + status.name().toLowerCase());
            auditLogService.log(logDto);
        } catch (Exception e) {
            System.err.println("Error logging audit (document validation): " + e.getMessage());
        }
        return savedDoc;
    }

    @Override
    public UploadedDocument getById(Long id) {
        return docRepo.findById(id).orElseThrow();
    }

    @Override
    public void delete(Long id) {
        docRepo.deleteById(id);
    }
}