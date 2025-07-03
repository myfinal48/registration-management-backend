package com._projects.registration.service.audit;

import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.dto.audit.AuditLogResponseDTO;
import com._projects.registration.dto.audit.AuditLogFilterDTO;
import com._projects.registration.model.audit.AuditLog;
import com._projects.registration.repository.audit.AuditLogRepository;
import com._projects.registration.repository.audit.AuditLogSpecification;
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
        return auditLogRepository.findAll()
                .stream()
                .map(auditLogMapper::toResponseDto)
                .collect(Collectors.toList());
    }

    @Override
    public AuditLogResponseDTO getAuditLogById(Long id) {
        AuditLog log = auditLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Audit log not found with id: " + id));
        return auditLogMapper.toResponseDto(log);
    }

    @Override
    public List<AuditLogResponseDTO> search(AuditLogFilterDTO filter) {
        return auditLogRepository.findAll(AuditLogSpecification.withFilters(filter))
                .stream()
                .map(auditLogMapper::toResponseDto)
                .collect(Collectors.toList());
    }
} 