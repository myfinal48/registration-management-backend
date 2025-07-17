package com._projects.registration.controller.core;

import com._projects.registration.model.core.Stat;
import com._projects.registration.model.core.Session;
import com._projects.registration.service.core.StatistiqueService;
import com._projects.registration.service.core.StatDetailService;
import com._projects.registration.service.core.SessionService;
import com._projects.registration.service.core.storage.FileStorageService;
import com._projects.registration.dto.core.StatDetailDTO;
import com._projects.registration.dto.core.StatDTO;
import com._projects.registration.model.security.User;
import com._projects.registration.service.audit.AuditLogService;
import com._projects.registration.dto.audit.AuditLogRequestDTO;
import com._projects.registration.model.audit.ActionType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.io.Resource;

import java.util.List;
import java.util.ArrayList;

@RestController
@RequestMapping("${api.prefix}/stats")
@RequiredArgsConstructor
@Tag(name = "Statistics", description = "Financial and global statistics endpoints")
@SecurityRequirement(name = "bearerAuth")
public class StatistiqueController {
    
    private final StatistiqueService statistiqueService;
    private final StatDetailService statDetailService;
    private final SessionService sessionService;
    private final FileStorageService fileStorageService;
    private final AuditLogService auditLogService;

    // @PostMapping("/{sessionId}/calculate")
    // @Operation(summary = "Calculate session statistics", description = "Calculates and saves financial statistics for a session")
    // @ApiResponse(responseCode = "200", description = "Statistics calculated successfully")
    // @ApiResponse(responseCode = "404", description = "Session not found")
    // @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    // public ResponseEntity<StatDTO> calculateSessionStats(
    //         @Parameter(description = "Session ID") @PathVariable Long sessionId) {
    //     Stat stat = statistiqueService.calculateStat(sessionId);
    //     StatDTO dto = convertToDTO(stat);
    //     return ResponseEntity.ok(dto);
    // }

    // @GetMapping("/{sessionId}")
    // @Operation(summary = "Get session statistics", description = "Retrieves existing statistics for a session")
    // @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
    // @ApiResponse(responseCode = "404", description = "Statistics not found")
    // @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    // public ResponseEntity<StatDTO> getSessionStats(
    //         @Parameter(description = "Session ID") @PathVariable Long sessionId) {
    //     Stat stat = statistiqueService.getStatBySessionId(sessionId);
    //     StatDTO dto = convertToDTO(stat);
    //     return ResponseEntity.ok(dto);
    // }

    @GetMapping("/{sessionId}/refresh")
    @Operation(summary = "Refresh session statistics", description = "Recalculates and updates statistics for a session")
    @ApiResponse(responseCode = "200", description = "Statistics refreshed successfully")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<StatDTO> refreshSessionStats(
            @Parameter(description = "Session ID") @PathVariable Long sessionId) {
        Stat stat = statistiqueService.calculateStat(sessionId);
        StatDTO dto = convertToDTO(stat);
        return ResponseEntity.ok(dto);
    }
    
    private StatDTO convertToDTO(Stat stat) {
        StatDTO dto = new StatDTO();
        dto.setId(stat.getId());
        dto.setSessionId(stat.getSessionId());
        dto.setReceivedAmount(stat.getReceivedAmount());
        dto.setApplicationCount(stat.getApplicationCount());
        dto.setExpectedAmount(stat.getExpectedAmount());
        dto.setRejectionRate(stat.getRejectionRate());
        dto.setCalculatedDate(stat.getCalculatedDate());
        
        // Add session info if available
        if (stat.getSession() != null) {
            dto.setSessionName(stat.getSession().getName());
            dto.setSessionYear(stat.getSession().getYear());
        }
        
        return dto;
    }

    // @PostMapping("/fix-applications")
    // @Operation(summary = "Fix applications without session", description = "Associates existing applications to active session")
    // @PreAuthorize("hasRole('ADMIN')")
    // public ResponseEntity<String> fixApplicationsWithoutSession() {
    //     statistiqueService.fixApplicationsWithoutSession();
    //     return ResponseEntity.ok("Applications fixed successfully");
    // }
    
    @GetMapping("/{sessionId}/detail")
    @Operation(summary = "Get detailed statistics by session ID", description = "Retrieves detailed statistics for a specific session")
    @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Statistics not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<StatDetailDTO> getDetailedStatsBySessionId(@PathVariable Long sessionId) {
        return ResponseEntity.ok(statDetailService.getStatDetailBySessionId(sessionId));
    }
    
    // @GetMapping("/{sessionId}/detail/calculate")
    // @Operation(summary = "Calculate and get detailed statistics", description = "Calculates and retrieves detailed statistics for a specific session")
    // @ApiResponse(responseCode = "200", description = "Statistics calculated and retrieved successfully")
    // @ApiResponse(responseCode = "404", description = "Session not found")
    // @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    // public ResponseEntity<StatDetailDTO> calculateAndGetDetailedStats(@PathVariable Long sessionId) {
    //     // First calculate the stats
    //     statistiqueService.calculateStat(sessionId);
    //     // Then get the detailed view
    //     return ResponseEntity.ok(statDetailService.getStatDetailBySessionId(sessionId));
    // }

    @GetMapping("/{sessionId}/export/summary")
    @Operation(summary = "Export session summary to Excel", description = "Generates and downloads Excel file with session summary statistics")
    @ApiResponse(responseCode = "200", description = "Excel file generated and downloaded successfully")
    @ApiResponse(responseCode = "404", description = "Session not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<Resource> exportSessionSummary(
            @Parameter(description = "Session ID") @PathVariable Long sessionId,
            @AuthenticationPrincipal User user) {
        
        try {
            // Get session statistics
            StatDetailDTO sessionDetail = statDetailService.getStatDetailBySessionId(sessionId);
            List<StatDetailDTO> sessionStats = new ArrayList<>();
            sessionStats.add(sessionDetail);
            
            // Generate Excel file
            String filePath = fileStorageService.generateSessionSummaryExcel(sessionStats, user.getEmail());
            Resource file = fileStorageService.getFileAsResource(filePath);
            
            // Log the export action
            logExportAction(user, "Session Summary Export", "Session ID: " + sessionId);
            
            // Return file with proper headers
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"session_summary_" + sessionDetail.getSessionName().replaceAll("\\s+", "_") + ".xlsx\"")
                    .body(file);
                    
        } catch (Exception e) {
            throw new RuntimeException("Error exporting session summary", e);
        }
    }

    @GetMapping("/{sessionId}/export/details")
    @Operation(summary = "Export detailed applications to Excel", description = "Generates and downloads Excel file with detailed application records")
    @ApiResponse(responseCode = "200", description = "Excel file generated and downloaded successfully")
    @ApiResponse(responseCode = "404", description = "Session not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<Resource> exportApplicationDetails(
            @Parameter(description = "Session ID") @PathVariable Long sessionId,
            @AuthenticationPrincipal User user) {
        
        try {
            // Get detailed session statistics
            StatDetailDTO sessionDetail = statDetailService.getStatDetailBySessionId(sessionId);
            
            // Generate Excel file
            String filePath = fileStorageService.generateDetailedApplicationsExcel(sessionDetail, user.getEmail());
            Resource file = fileStorageService.getFileAsResource(filePath);
            
            // Log the export action
            logExportAction(user, "Application Details Export", "Session ID: " + sessionId);
            
            // Return file with proper headers
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"application_details_" + sessionDetail.getSessionName().replaceAll("\\s+", "_") + ".xlsx\"")
                    .body(file);
                    
        } catch (Exception e) {
            throw new RuntimeException("Error exporting application details", e);
        }
    }

    @GetMapping("/export/comprehensive")
    @Operation(summary = "Export comprehensive report to Excel", description = "Generates and downloads Excel file with both summary and detailed records for all sessions")
    @ApiResponse(responseCode = "200", description = "Excel file generated and downloaded successfully")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<Resource> exportComprehensiveReport(@AuthenticationPrincipal User user) {
        
        try {
            // Get all session statistics - you'll need to implement this method in your service
            List<StatDetailDTO> allSessionStats = getAllSessionStats();
            
            // Generate Excel file
            String filePath = fileStorageService.generateComprehensiveExcel(allSessionStats, user.getEmail());
            Resource file = fileStorageService.getFileAsResource(filePath);
            
            // Log the export action
            logExportAction(user, "Comprehensive Report Export", "All sessions included");
            
            // Return file with proper headers
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"comprehensive_report.xlsx\"")
                    .body(file);
                    
        } catch (Exception e) {
            throw new RuntimeException("Error exporting comprehensive report", e);
        }
    }

    private void logExportAction(User user, String action, String details) {
        try {
            AuditLogRequestDTO logDto = new AuditLogRequestDTO();
            logDto.setUserId(user.getId());
            logDto.setUserRole(user.getRole().name());
            logDto.setActionType(ActionType.EXPORT_DOWNLOAD);
            logDto.setTarget("Statistics");
            logDto.setSuccess(true);
            logDto.setDetails(action + " - " + details + " - Exported by: " + user.getEmail());
            auditLogService.log(logDto);
        } catch (Exception e) {
            // Log error but don't fail the export
            System.err.println("Error logging export action: " + e.getMessage());
        }
    }

    private List<StatDetailDTO> getAllSessionStats() {
        List<StatDetailDTO> allStats = new ArrayList<>();
        
        try {
            // Get all sessions
            List<Session> sessions = sessionService.getAllSessions();
            
            // Get detailed statistics for each session
            for (Session session : sessions) {
                try {
                    StatDetailDTO sessionDetail = statDetailService.getStatDetailBySessionId(session.getId());
                    allStats.add(sessionDetail);
                } catch (Exception e) {
                    // Log error but continue with other sessions
                    System.err.println("Error getting stats for session " + session.getId() + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Error getting all session stats: " + e.getMessage());
        }
        
        return allStats;
    }
}