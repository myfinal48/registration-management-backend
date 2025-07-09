package com._projects.registration.controller.core;

import com._projects.registration.model.core.UploadedDocument;
import com._projects.registration.model.core.enums.DocumentStatus;
import com._projects.registration.model.core.enums.DocumentType;
import com._projects.registration.service.core.DocumentService;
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
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("${api.prefix}/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final FileStorageService fileStorageService;

    @Operation(summary = "Upload a document", description = "Upload a file for a given document type.")
    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<UploadedDocument> upload(
            @Parameter(description = "File to upload", required = true)
            @RequestParam("file") MultipartFile file,
            @Parameter(description = "Document type", required = true, example = "CNI")
            @RequestParam("type") DocumentType type,
            @AuthenticationPrincipal User user) {
        Long userId = user.getId();
        return ResponseEntity.ok(documentService.upload(file, type, userId));
    }

    @GetMapping("/user")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    public ResponseEntity<List<UploadedDocument>> getUserDocuments(@AuthenticationPrincipal User user) {
        Long userId = user.getId();
        return ResponseEntity.ok(documentService.getDocumentsByUser(userId));
    }

    @PatchMapping("/{id}/valider")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UploadedDocument> validate(
            @PathVariable Long id,
            @RequestParam DocumentStatus status,
            @RequestParam(required = false) String comment) {
        if (status == DocumentStatus.REJECTED && (comment == null || comment.isBlank())) {
            return ResponseEntity.badRequest().body(null);
        }
        return ResponseEntity.ok(documentService.validate(id, status, comment));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UploadedDocument> rejectDocument(@PathVariable Long id, @RequestParam String reason) {
        UploadedDocument doc = documentService.validate(id, com._projects.registration.model.core.enums.DocumentStatus.REJECTED, reason);
        return ResponseEntity.ok(doc);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CANDIDATE')")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long id) {
        UploadedDocument doc = documentService.getById(id);
        Resource file = fileStorageService.getFileAsResource(doc.getFilePath());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFileName() + "\"")
                .body(file);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDocument(@PathVariable Long id, @AuthenticationPrincipal User user) {
        UploadedDocument doc = documentService.getById(id);
        if (doc.getStatus() == com._projects.registration.model.core.enums.DocumentStatus.PENDING ||
                doc.getStatus() == com._projects.registration.model.core.enums.DocumentStatus.REJECTED) {
            documentService.delete(id);
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.status(403).body("A validated document cannot be deleted.");
        }
    }
}