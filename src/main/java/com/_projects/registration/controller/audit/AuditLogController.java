package com._projects.registration.controller.audit;

import com._projects.registration.dto.audit.AuditLogResponseDTO;
import com._projects.registration.dto.audit.AuditLogFilterDTO;
import com._projects.registration.model.audit.ActionType;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.exceptions.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("${api.prefix}/auditlogs-search")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<List<AuditLogResponseDTO>> getAuditLogs(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String userRole,
            @RequestParam(required = false) ActionType actionType,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to
    ) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("The start date cannot be after the end date");
        }
        
        if (from != null && to != null && from.plusYears(1).isBefore(to)) {
            throw new BadRequestException("The date range cannot exceed 1 year");
        }
        
        AuditLogFilterDTO filter = new AuditLogFilterDTO();
        filter.setUserId(userId);
        filter.setUserRole(userRole);
        filter.setActionType(actionType);
        filter.setSuccess(success);
        
        if (from != null) {
            filter.setFrom(from.atStartOfDay());
        }
        if (to != null) {
            filter.setTo(to.atTime(LocalTime.MAX));
        }
        
        return ResponseEntity.ok(auditLogService.search(filter));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AuditLogResponseDTO> getAuditLogById(@PathVariable Long id) {
        AuditLogResponseDTO dto = auditLogService.getAuditLogById(id);
        return ResponseEntity.ok(dto);
    }
} 