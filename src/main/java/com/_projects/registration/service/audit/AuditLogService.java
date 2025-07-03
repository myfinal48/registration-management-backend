package com._projects.registration.service.audit;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.dto.audit.AuditLogResponseDTO;
import java.util.List;

public interface AuditLogService {
    void log(AuditLogRequestDTO dto);
    List<AuditLogResponseDTO> getAllLogs();
    AuditLogResponseDTO getAuditLogById(Long id);
    // Ajoute d'autres méthodes selon les besoins (par filtre, pagination, etc.)
} 