package com.cafepos.demo.audit.dto;

import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.audit.entity.AuditLog;
import java.time.Instant;

public record AuditLogResponse(
    Long id,
    Long actorId,
    String actorUsername,
    String actorName,
    AuditAction action,
    String entityType,
    Long entityId,
    String entityLabel,
    String oldValue,
    String newValue,
    String summary,
    Instant createdAt
) {
    public static AuditLogResponse from(AuditLog auditLog) {
        return new AuditLogResponse(
            auditLog.getId(),
            auditLog.getActor() != null ? auditLog.getActor().getId() : null,
            auditLog.getActorUsername(),
            auditLog.getActorName(),
            auditLog.getAction(),
            auditLog.getEntityType(),
            auditLog.getEntityId(),
            auditLog.getEntityLabel(),
            auditLog.getOldValue(),
            auditLog.getNewValue(),
            auditLog.getSummary(),
            auditLog.getCreatedAt()
        );
    }
}
