package com._projects.registration.controller.core;

import com._projects.registration.model.core.Stat;
import com._projects.registration.service.core.StatistiqueService;
import com._projects.registration.service.core.StatDetailService;
import com._projects.registration.dto.core.StatDetailDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("${api.prefix}/stats")
@RequiredArgsConstructor
@Tag(name = "Statistics", description = "Financial and global statistics endpoints")
@SecurityRequirement(name = "bearerAuth")
public class StatistiqueController {
    
    private final StatistiqueService statistiqueService;
    private final StatDetailService statDetailService;

    @PostMapping("/{sessionId}/calculate")
    @Operation(summary = "Calculate session statistics", description = "Calculates and saves financial statistics for a session")
    @ApiResponse(responseCode = "200", description = "Statistics calculated successfully")
    @ApiResponse(responseCode = "404", description = "Session not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<Stat> calculateSessionStats(
            @Parameter(description = "Session ID") @PathVariable Long sessionId) {
        Stat stat = statistiqueService.calculateStat(sessionId);
        return ResponseEntity.ok(stat);
    }

    @GetMapping("/{sessionId}")
    @Operation(summary = "Get session statistics", description = "Retrieves existing statistics for a session")
    @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Statistics not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<Stat> getSessionStats(
            @Parameter(description = "Session ID") @PathVariable Long sessionId) {
        Stat stat = statistiqueService.getStatBySessionId(sessionId);
        return ResponseEntity.ok(stat);
    }

    @GetMapping("/{sessionId}/refresh")
    @Operation(summary = "Refresh session statistics", description = "Recalculates and updates statistics for a session")
    @ApiResponse(responseCode = "200", description = "Statistics refreshed successfully")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<Stat> refreshSessionStats(
            @Parameter(description = "Session ID") @PathVariable Long sessionId) {
        Stat stat = statistiqueService.calculateStat(sessionId);
        return ResponseEntity.ok(stat);
    }

    @PostMapping("/fix-applications")
    @Operation(summary = "Fix applications without session", description = "Associates existing applications to active session")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> fixApplicationsWithoutSession() {
        statistiqueService.fixApplicationsWithoutSession();
        return ResponseEntity.ok("Applications fixed successfully");
    }
    
    @GetMapping("/{sessionId}/detail")
    @Operation(summary = "Get detailed statistics by session ID", description = "Retrieves detailed statistics for a specific session")
    @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Statistics not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<StatDetailDTO> getDetailedStatsBySessionId(@PathVariable Long sessionId) {
        return ResponseEntity.ok(statDetailService.getStatDetailBySessionId(sessionId));
    }
    
    @GetMapping("/{sessionId}/detail/calculate")
    @Operation(summary = "Calculate and get detailed statistics", description = "Calculates and retrieves detailed statistics for a specific session")
    @ApiResponse(responseCode = "200", description = "Statistics calculated and retrieved successfully")
    @ApiResponse(responseCode = "404", description = "Session not found")
    @PreAuthorize("hasRole('ADMIN') or hasRole('FINANCIAL')")
    public ResponseEntity<StatDetailDTO> calculateAndGetDetailedStats(@PathVariable Long sessionId) {
        // First calculate the stats
        statistiqueService.calculateStat(sessionId);
        // Then get the detailed view
        return ResponseEntity.ok(statDetailService.getStatDetailBySessionId(sessionId));
    }
}