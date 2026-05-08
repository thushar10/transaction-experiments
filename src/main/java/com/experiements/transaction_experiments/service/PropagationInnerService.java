package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class PropagationInnerService {

    private final AccountRepository accountRepository;
    private final TxLogger txLogger;
    private final AuditService auditService;

    @Transactional(propagation = Propagation.REQUIRED)
    public void required() {
        txLogger.logTx("PropagationInnerService.required");
        auditService.log("Inner REQUIRED");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requiresNew() {
        txLogger.logTx("PropagationInnerService.requiresNew");
        auditService.log("Inner REQUIRES_NEW");
    }

    @Transactional(propagation = Propagation.NESTED)
    public void nested() {
        txLogger.logTx("PropagationInnerService.nested");
        auditService.log("Inner NESTED");
    }

    @Transactional(propagation = Propagation.SUPPORTS)
    public void supports() {
        txLogger.logTx("PropagationInnerService.supports");
        auditService.log("Inner SUPPORTS");
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void notSupported() {
        txLogger.logTx("PropagationInnerService.notSupported");
        auditService.log("Inner NOT_SUPPORTED");
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void mandatory() {
        txLogger.logTx("PropagationInnerService.mandatory");
        auditService.log("Inner MANDATORY");
    }

    @Transactional(propagation = Propagation.NEVER)
    public void never() {
        txLogger.logTx("PropagationInnerService.never");
        auditService.log("Inner NEVER");
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void selfInvocationFixed() {
        txLogger.logTx("PropagationInnerService.selfInvocationFixed");
        auditService.log("Inner selfInvocationFixed");
    }
}
