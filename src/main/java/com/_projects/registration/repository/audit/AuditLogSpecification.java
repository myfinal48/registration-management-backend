package com._projects.registration.repository.audit;

import com._projects.registration.dto.audit.AuditLogFilterDTO;
import com._projects.registration.model.audit.AuditLog;
import org.springframework.data.jpa.domain.Specification;

public class AuditLogSpecification {
    public static Specification<AuditLog> withFilters(AuditLogFilterDTO filter) {
        return (root, query, cb) -> {
            var predicates = cb.conjunction();

            if (filter.getUserId() != null) {
                predicates = cb.and(predicates, cb.equal(root.get("userId"), filter.getUserId()));
            }
            if (filter.getUserRole() != null) {
                predicates = cb.and(predicates, cb.equal(root.get("userRole"), filter.getUserRole()));
            }
            if (filter.getActionType() != null) {
                predicates = cb.and(predicates, cb.equal(root.get("actionType"), filter.getActionType()));
            }
            if (filter.getSuccess() != null) {
                predicates = cb.and(predicates, cb.equal(root.get("success"), filter.getSuccess()));
            }
            if (filter.getFrom() != null) {
                predicates = cb.and(predicates, cb.greaterThanOrEqualTo(root.get("timestamp"), filter.getFrom()));
            }
            if (filter.getTo() != null) {
                predicates = cb.and(predicates, cb.lessThanOrEqualTo(root.get("timestamp"), filter.getTo()));
            }
            return predicates;
        };
    }
} 