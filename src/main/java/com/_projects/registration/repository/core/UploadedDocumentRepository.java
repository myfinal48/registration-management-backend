package com._projects.registration.repository.core;

import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UploadedDocumentRepository extends JpaRepository<UploadedDocument, Long> {
    List<UploadedDocument> findByApplicationUserId(Long userId);
    Optional<UploadedDocument> findByApplicationUserIdAndType(Long userId, DocumentType type);
    List<UploadedDocument> findByApplicationId(Long applicationId);
}