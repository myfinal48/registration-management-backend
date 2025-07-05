package com._projects.registration.service.audit;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.dto.audit.AuditLogResponseDTO;
import com._projects.registration.dto.audit.AuditLogFilterDTO;
import com._projects.registration.model.audit.AuditLog;
import com._projects.registration.repository.audit.AuditLogRepository;
import com._projects.registration.mapper.audit.AuditLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private AuditLogMapper auditLogMapper;

    @Override
    public void log(AuditLogRequestDTO dto) {
        AuditLog log = auditLogMapper.toEntity(dto);
        auditLogRepository.save(log);
    }

    @Override
    public List<AuditLogResponseDTO> getAllLogs() {
        return auditLogRepository.findAllAuditLogsWithUserData();
    }

    @Override
    public AuditLogResponseDTO getAuditLogById(Long id) {
        AuditLogResponseDTO dto = auditLogRepository.findAuditLogWithUserDataById(id);
        if (dto == null) {
            throw new RuntimeException("Audit log not found with id: " + id);
        }
        return dto;
    }

    @Override
    public List<AuditLogResponseDTO> search(AuditLogFilterDTO filter) {
        List<AuditLogResponseDTO> results = auditLogRepository.findAllAuditLogsWithUserData();
        
        // Appliquer les filtres en Java
        return results.stream()
                .filter(log -> filter.getUserId() == null || filter.getUserId().equals(log.getUserId()))
                .filter(log -> filter.getUserRole() == null || filter.getUserRole().equals(log.getUserRole()))
                .filter(log -> filter.getActionType() == null || filter.getActionType().equals(log.getActionType()))
                .filter(log -> filter.getSuccess() == null || filter.getSuccess().equals(log.getSuccess()))
                .filter(log -> filter.getFrom() == null || !log.getTimestamp().isBefore(filter.getFrom()))
                .filter(log -> filter.getTo() == null || !log.getTimestamp().isAfter(filter.getTo()))
                .collect(Collectors.toList());
    }
} 