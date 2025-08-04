package com._projects.registration.repository.core;

import com._projects.registration.model.core.Document;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentHistoryRepository extends JpaRepository<Document, Long> {
} 