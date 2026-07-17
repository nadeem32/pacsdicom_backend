package com.medisync.util;

import com.medisync.model.AuditLog;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;

public class AuditHelper {
    public static AuditLog createAuditLog(HttpServletRequest request, String category, String description, String target, String severity) {
        String operator = request.getHeader("X-Operator-Username");
        String role = request.getHeader("X-Operator-Role");
        
        if (operator == null || operator.trim().isEmpty()) {
            operator = "system";
        }
        if (role == null || role.trim().isEmpty()) {
            role = "Administrator";
        }
        
        AuditLog log = new AuditLog();
        log.setCategory(category);
        log.setOperator(operator);
        log.setRole(role);
        log.setDescription(description);
        log.setTarget(target);
        log.setIpAddress(request.getRemoteAddr());
        log.setSeverity(severity);
        log.setTimestamp(OffsetDateTime.now());
        return log;
    }
}
