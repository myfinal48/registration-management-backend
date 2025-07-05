package com._projects.registration.repository.audit;

import com._projects.registration.dto.audit.AuditLogResponseDTO;
import com._projects.registration.model.audit.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long>, JpaSpecificationExecutor<AuditLog> {
    
    @Query("SELECT new com._projects.registration.dto.audit.AuditLogResponseDTO(" +
           "al.id, " +
           "al.userId, " +
           "COALESCE(u.firstName, '[Utilisateur supprimé]'), " +
           "COALESCE(u.lastName, ''), " +
           "COALESCE(al.userRole, '[Rôle inconnu]'), " +
           "al.timestamp, " +
           "al.actionType, " +
           "al.target, " +
           "al.targetId, " +
           "al.success, " +
           "al.details) " +
           "FROM AuditLog al " +
           "LEFT JOIN com._projects.registration.model.security.User u ON al.userId = u.id " +
           "ORDER BY al.timestamp DESC")
    List<AuditLogResponseDTO> findAllAuditLogsWithUserData();
    
    @Query("SELECT new com._projects.registration.dto.audit.AuditLogResponseDTO(" +
           "al.id, " +
           "al.userId, " +
           "COALESCE(u.firstName, '[Utilisateur supprimé]'), " +
           "COALESCE(u.lastName, ''), " +
           "COALESCE(al.userRole, '[Rôle inconnu]'), " +
           "al.timestamp, " +
           "al.actionType, " +
           "al.target, " +
           "al.targetId, " +
           "al.success, " +
           "al.details) " +
           "FROM AuditLog al " +
           "LEFT JOIN com._projects.registration.model.security.User u ON al.userId = u.id " +
           "WHERE al.userId = :userId " +
           "ORDER BY al.timestamp DESC")
    List<AuditLogResponseDTO> findAuditLogsByUserId(@Param("userId") Long userId);
    
    @Query("SELECT new com._projects.registration.dto.audit.AuditLogResponseDTO(" +
           "al.id, " +
           "al.userId, " +
           "COALESCE(u.firstName, '[Utilisateur supprimé]'), " +
           "COALESCE(u.lastName, ''), " +
           "COALESCE(al.userRole, '[Rôle inconnu]'), " +
           "al.timestamp, " +
           "al.actionType, " +
           "al.target, " +
           "al.targetId, " +
           "al.success, " +
           "al.details) " +
           "FROM AuditLog al " +
           "LEFT JOIN com._projects.registration.model.security.User u ON al.userId = u.id " +
           "WHERE al.timestamp BETWEEN :from AND :to " +
           "ORDER BY al.timestamp DESC")
    List<AuditLogResponseDTO> findAuditLogsByDateRange(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );
    
    @Query("SELECT new com._projects.registration.dto.audit.AuditLogResponseDTO(" +
           "al.id, " +
           "al.userId, " +
           "COALESCE(u.firstName, '[Utilisateur supprimé]'), " +
           "COALESCE(u.lastName, ''), " +
           "COALESCE(al.userRole, '[Rôle inconnu]'), " +
           "al.timestamp, " +
           "al.actionType, " +
           "al.target, " +
           "al.targetId, " +
           "al.success, " +
           "al.details) " +
           "FROM AuditLog al " +
           "LEFT JOIN com._projects.registration.model.security.User u ON al.userId = u.id " +
           "WHERE al.id = :id")
    AuditLogResponseDTO findAuditLogWithUserDataById(@Param("id") Long id);
} 