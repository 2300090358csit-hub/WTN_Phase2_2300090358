package com.rentwheels.auth.service;

import com.rentwheels.auth.dto.AuthDtos.AuditLogDto;
import com.rentwheels.auth.dto.PageResponse;
import com.rentwheels.auth.entity.AuditLog;
import com.rentwheels.auth.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(Long actorUserId, String actorEmail, String actorRole,
                    String action, String resourceType, String resourceId,
                    String details, String ipAddress) {
        AuditLog log = new AuditLog();
        log.setActorUserId(actorUserId);
        log.setActorEmail(actorEmail);
        log.setActorRole(actorRole);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setDetails(details);
        log.setIpAddress(ipAddress);
        auditLogRepository.save(log);
    }

    public PageResponse<AuditLogDto> getLogs(Pageable pageable) {
        Page<AuditLogDto> mapped = auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(l -> new AuditLogDto(
                        l.getId(), l.getActorUserId(), l.getActorEmail(), l.getActorRole(),
                        l.getAction(), l.getResourceType(), l.getResourceId(),
                        l.getDetails(), l.getIpAddress(), l.getCreatedAt()
                ));
        return PageResponse.from(mapped);
    }
}
