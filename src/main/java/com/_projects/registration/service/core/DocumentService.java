package com._projects.registration.service.core;

import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {
    UploadedDocument upload(MultipartFile file, DocumentType type, Long userId);
    List<UploadedDocument> getDocumentsByUser(Long userId);
    UploadedDocument validate(Long documentId, DocumentStatus status);

    UploadedDocument getById(Long id, Long userId);
    void delete(Long id, Long userId);
}