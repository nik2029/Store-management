package com.storesphere.audit.service;

import com.storesphere.audit.dto.AuditDtos.*;
import com.storesphere.audit.entity.AuditLogEntity;
import com.storesphere.audit.repository.AuditLogRepository;
import com.storesphere.common.api.SortValidator;
import com.storesphere.common.exception.BadRequestException;
import com.storesphere.common.exception.ResourceNotFoundException;
import com.storesphere.common.security.DataMasker;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuditLogService {

    private static final Set<String> ALLOWED_SORTS = Set.of("occurredAt", "action", "entityType", "actorRole");

    private final AuditLogRepository auditRepository;

    public AuditLogService(AuditLogRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Transactional
    public AuditLogResponse record(RecordAuditRequest req) {
        AuditLogEntity entity = new AuditLogEntity();
        entity.setActorId(req.actorId());
        entity.setActorEmailMasked(DataMasker.maskEmail(req.actorEmail()));
        entity.setActorRole(req.actorRole().trim().toUpperCase());
        entity.setAction(req.action().trim());
        entity.setEntityType(req.entityType().trim());
        entity.setEntityId(req.entityId().trim());
        entity.setStoreId(req.storeId());
        entity.setStoreName(req.storeName());
        entity.setIpAddress(req.ipAddress());
        entity.setCorrelationId(req.correlationId() != null ? req.correlationId() : MDC.get("correlationId"));
        entity.setDiffPayload(req.diffPayload());
        entity.setOccurredAt(Instant.now());
        return toResponse(auditRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(UUID storeId, String entityType, String action, int page, int size, String sort) {
        Pageable pageable = SortValidator.toSafePageable(page, size, sort, ALLOWED_SORTS, Sort.by("occurredAt").descending());
        return auditRepository.search(storeId, entityType, action, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public AuditLogResponse getById(UUID id) {
        return toResponse(auditRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("AuditLog", id)));
    }

    @Transactional(readOnly = true)
    public byte[] exportXlsx() {
        List<AuditLogEntity> logs = auditRepository.findAll(Sort.by("occurredAt").descending());
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Audit Trail");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Occurred At");
            header.createCell(1).setCellValue("Actor (Masked)");
            header.createCell(2).setCellValue("Role");
            header.createCell(3).setCellValue("Action");
            header.createCell(4).setCellValue("Entity");
            header.createCell(5).setCellValue("Entity ID");
            header.createCell(6).setCellValue("Correlation ID");

            int idx = 1;
            for (AuditLogEntity a : logs) {
                Row r = sheet.createRow(idx++);
                r.createCell(0).setCellValue(a.getOccurredAt().toString());
                r.createCell(1).setCellValue(a.getActorEmailMasked());
                r.createCell(2).setCellValue(a.getActorRole());
                r.createCell(3).setCellValue(a.getAction());
                r.createCell(4).setCellValue(a.getEntityType());
                r.createCell(5).setCellValue(a.getEntityId());
                r.createCell(6).setCellValue(a.getCorrelationId() != null ? a.getCorrelationId() : "");
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BadRequestException("AUDIT_EXPORT_FAILED", "Failed to export audit logs.");
        }
    }

    private AuditLogResponse toResponse(AuditLogEntity a) {
        return new AuditLogResponse(
                a.getId(), a.getActorId(), a.getActorEmailMasked(), a.getActorRole(),
                a.getAction(), a.getEntityType(), a.getEntityId(), a.getStoreId(),
                a.getStoreName(), a.getIpAddress(), a.getCorrelationId(), a.getDiffPayload(), a.getOccurredAt()
        );
    }
}
