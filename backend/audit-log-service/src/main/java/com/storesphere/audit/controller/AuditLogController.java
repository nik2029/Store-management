package com.storesphere.audit.controller;

import com.storesphere.audit.dto.AuditDtos.*;
import com.storesphere.audit.service.AuditLogService;
import com.storesphere.common.api.ApiResponse;
import com.storesphere.common.api.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/api/v1/audit-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public PagedResponse<AuditLogResponse> listAuditLogs(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "occurredAt,desc") String sort
    ) {
        return PagedResponse.from(auditLogService.search(storeId, entityType, action, page, size, sort));
    }

    @GetMapping("/api/v1/audit-logs/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','STORE_OWNER','ACCOUNTANT')")
    public ApiResponse<AuditLogResponse> getAuditLog(@PathVariable UUID id) {
        return ApiResponse.ok(auditLogService.getById(id));
    }

    @GetMapping("/api/v1/audit-logs/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ORG_ADMIN','ACCOUNTANT')")
    public ResponseEntity<byte[]> exportXlsx() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=storesphere-audit-logs.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(auditLogService.exportXlsx());
    }

    @PostMapping("/internal/v1/audit-logs")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuditLogResponse> recordInternal(@Valid @RequestBody RecordAuditRequest request) {
        return ApiResponse.ok(auditLogService.record(request));
    }
}
