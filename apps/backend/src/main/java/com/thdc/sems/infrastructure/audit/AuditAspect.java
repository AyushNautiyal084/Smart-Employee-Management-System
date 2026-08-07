package com.thdc.sems.infrastructure.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thdc.sems.domain.report.model.AuditLog;
import com.thdc.sems.domain.report.repository.AuditLogRepository;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Aspect for auditing all service layer operations.
 * Provides comprehensive audit trail for compliance and security.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Around("@annotation(auditable)")
    public Object auditOperation(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object result = null;
        Exception exception = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            createAuditLog(joinPoint, auditable, result, exception, duration);
        }
    }

    private void createAuditLog(ProceedingJoinPoint joinPoint, Auditable auditable,
                                 Object result, Exception exception, long duration) {
        try {
            HttpServletRequest request = getCurrentRequest();
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();

            AuditLog.AuditLogBuilder builder = AuditLog.builder()
                .action(auditable.action())
                .entityType(auditable.entityType())
                .module(auditable.module())
                .subModule(auditable.subModule())
                .description(auditable.description())
                .timestamp(LocalDateTime.now())
                .durationMs(duration)
                .status(exception == null ? "SUCCESS" : "FAILED")
                .errorMessage(exception != null ? exception.getMessage() : null);

            if (request != null) {
                builder
                    .ipAddress(getClientIp(request))
                    .userAgent(request.getHeader("User-Agent"))
                    .requestUrl(request.getRequestURI())
                    .httpMethod(request.getMethod())
                    .sessionId(request.getSession(false) != null ? request.getSession().getId() : null);
            }

            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails userDetails) {
                builder
                    .userId(userDetails.getUserId())
                    .userName(userDetails.getUsername())
                    .employeeId(userDetails.getEmployeeId());
            }

            if (auditable.logParameters()) {
                Object[] args = joinPoint.getArgs();
                if (args != null && args.length > 0) {
                    try {
                        builder.newValues(objectMapper.writeValueAsString(args));
                    } catch (Exception e) {
                        log.warn("Failed to serialize method arguments: {}", e.getMessage());
                    }
                }
            }

            if (auditable.logResult() && result != null) {
                try {
                    builder.newValues(objectMapper.writeValueAsString(result));
                } catch (Exception e) {
                    log.warn("Failed to serialize method result: {}", e.getMessage());
                }
            }

            auditLogRepository.save(builder.build());

        } catch (Exception e) {
            log.error("Failed to create audit log: {}", e.getMessage());
        }
    }

    private HttpServletRequest getCurrentRequest() {
        return Optional.ofNullable(RequestContextHolder.getRequestAttributes())
            .filter(attrs -> attrs instanceof ServletRequestAttributes)
            .map(attrs -> ((ServletRequestAttributes) attrs).getRequest())
            .orElse(null);
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }
}
