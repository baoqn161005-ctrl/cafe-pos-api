package com.cafepos.demo.audit;

import com.cafepos.demo.audit.dto.AuditLogResponse;
import com.cafepos.demo.audit.dto.AuditPageResponse;
import com.cafepos.demo.audit.entity.AuditAction;
import com.cafepos.demo.audit.entity.AuditLog;
import com.cafepos.demo.audit.repository.AuditLogRepository;
import com.cafepos.demo.exception.BadRequestException;
import com.cafepos.demo.user.entity.User;
import com.cafepos.demo.user.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
public class AuditLogService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(
            User actor,
            AuditAction action,
            String entityType,
            Long entityId,
            String entityLabel,
            Map<String, Object> oldData,
            Map<String, Object> newData,
            String summary) {
        AuditLog entry = new AuditLog(
            actor,
            action,
            entityType,
            entityId,
            entityLabel,
            toJson(oldData),
            toJson(newData),
            trimLen(summary, 500)
        );
        auditLogRepository.save(entry);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void recordCurrentActor(
            AuditAction action,
            String entityType,
            Long entityId,
            String entityLabel,
            Map<String, Object> oldData,
            Map<String, Object> newData,
            String summary) {
        record(resolveCurrentActor(), action, entityType, entityId, entityLabel, oldData, newData, summary);
    }

    @Transactional(readOnly = true)
    public AuditPageResponse search(
            LocalDate from,
            LocalDate to,
            Long actorId,
            AuditAction action,
            String entityType,
            String q,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Ngày bắt đầu không được sau ngày kết thúc");
        }

        Specification<AuditLog> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (from != null) {
                Instant start = from.atStartOfDay(SHOP_ZONE).toInstant();
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.<Instant>get("createdAt"), start));
            }
            if (to != null) {
                Instant endExclusive = to.plusDays(1).atStartOfDay(SHOP_ZONE).toInstant();
                predicates.add(criteriaBuilder.lessThan(root.<Instant>get("createdAt"), endExclusive));
            }
            if (actorId != null) {
                predicates.add(criteriaBuilder.equal(root.get("actor").get("id"), actorId));
            }
            if (action != null) {
                predicates.add(criteriaBuilder.equal(root.get("action"), action));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(criteriaBuilder.equal(root.get("entityType"), entityType.trim().toUpperCase()));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("summary"), "")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("entityLabel"), "")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("actorUsername"), "")), pattern)
                ));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(
            safePage,
            safeSize,
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<AuditLog> result = auditLogRepository.findAll(specification, pageable);
        return new AuditPageResponse(
            result.getContent().stream().map(AuditLogResponse::from).toList(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages()
        );
    }

    public static Map<String, Object> snapshot(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            map.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
        }
        return map;
    }

    private User resolveCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return null;
        String name = authentication.getName();
        if (name == null || "anonymousUser".equals(name)) return null;
        try {
            return userRepository.findById(Long.parseLong(name)).orElse(null);
        } catch (NumberFormatException ignored) {
            return userRepository.findByUsernameIgnoreCase(name).orElse(null);
        }
    }

    private String toJson(Map<String, Object> data) {
        if (data == null || data.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception exception) {
            return data.toString();
        }
    }

    private String trimLen(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
