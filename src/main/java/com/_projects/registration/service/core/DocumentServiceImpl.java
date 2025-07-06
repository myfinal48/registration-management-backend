package com._projects.registration.service.core;

import com._projects.registration.model.core.CandidateApplication;
import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.model.core.DocumentHistory;
import com._projects.registration.repository.core.CandidateApplicationRepository;
import com._projects.registration.repository.core.UploadedDocumentRepository;
import com._projects.registration.repository.core.DocumentHistoryRepository;
import com._projects.registration.service.core.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final UploadedDocumentRepository docRepo;
    private final CandidateApplicationRepository appRepo;
    private final FileStorageService fileStorageService;
    private final com._projects.registration.repository.security.UserRepository userRepo;
    private final DocumentHistoryRepository historyRepo;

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
            case DIPLOME_BAC, DIPLOME_SUP, ACTE_NAISSANCE:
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
        CandidateApplication app = appRepo.findByUserId(userId).orElseGet(() -> {
            CandidateApplication newApp = new CandidateApplication();
            newApp.setUser(userRepo.findById(userId).orElseThrow());
            return appRepo.save(newApp);
        });
        UploadedDocument existing = docRepo.findByApplicationUserIdAndType(userId, type).orElse(null);
        if (existing != null) {
            if (existing.getStatus() == DocumentStatus.VALIDE) {
                throw new IllegalStateException("Le document est déjà validé et ne peut être modifié");
            } else if (existing.getStatus() == DocumentStatus.EN_ATTENTE) {
                // Archivage avant suppression
                DocumentHistory history = new DocumentHistory();
                history.setOriginalDocumentId(existing.getId());
                history.setUserId(userId);
                history.setFileName(existing.getFileName());
                history.setFilePath(existing.getFilePath());
                history.setMimeType(existing.getMimeType());
                history.setSize(existing.getSize());
                history.setType(existing.getType());
                history.setStatus(existing.getStatus());
                history.setArchivedAt(LocalDateTime.now());
                history.setReason("Remplacement lors d'un nouvel upload");
                historyRepo.save(history);
                docRepo.delete(existing);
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
        doc.setStatus(DocumentStatus.EN_ATTENTE);
        return docRepo.save(doc);
    }

    @Override
    public List<UploadedDocument> getDocumentsByUser(Long userId) {
        return docRepo.findByApplicationUserId(userId);
    }

    @Override
    public UploadedDocument validate(Long documentId, DocumentStatus status) {
        UploadedDocument doc = docRepo.findById(documentId).orElseThrow();
        doc.setStatus(status);
        return docRepo.save(doc);
    }

    @Override
    public UploadedDocument getById(Long id, Long userId) {
        UploadedDocument doc = docRepo.findById(id).orElseThrow();
        if (!doc.getApplication().getUser().getId().equals(userId)) {
            throw new com._projects.registration.exceptions.BadRequestException("Accès refusé : ce document ne vous appartient pas.");
        }
        return doc;
    }

    @Override
    public void delete(Long id, Long userId) {
        UploadedDocument doc = docRepo.findById(id).orElseThrow();
        if (!doc.getApplication().getUser().getId().equals(userId)) {
            throw new com._projects.registration.exceptions.BadRequestException("Suppression refusée : ce document ne vous appartient pas.");
        }
        // Archivage avant suppression
        DocumentHistory history = new DocumentHistory();
        history.setOriginalDocumentId(doc.getId());
        history.setUserId(userId);
        history.setFileName(doc.getFileName());
        history.setFilePath(doc.getFilePath());
        history.setMimeType(doc.getMimeType());
        history.setSize(doc.getSize());
        history.setType(doc.getType());
        history.setStatus(doc.getStatus());
        history.setArchivedAt(LocalDateTime.now());
        history.setReason("Suppression par l'utilisateur");
        historyRepo.save(history);
        docRepo.deleteById(id);
    }
}