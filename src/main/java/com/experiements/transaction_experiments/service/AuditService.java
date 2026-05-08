package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.AuditLog;
import com.experiements.transaction_experiments.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final TxLogger txLogger;

    @Transactional
    public void log(String message) {
        txLogger.logTx("AuditService.log");
        AuditLog log = AuditLog.builder()
                .message(message)
                .createdAt(LocalDateTime.now())
                .build();
        auditLogRepository.save(log);
    }
}
