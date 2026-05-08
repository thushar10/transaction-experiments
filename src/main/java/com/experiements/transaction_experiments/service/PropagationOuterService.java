package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class PropagationOuterService {

    private final AccountRepository accountRepository;
    private final PropagationInnerService innerService;
    private final TxLogger txLogger;

    @Transactional
    public void callRequired() {
        txLogger.logTx("PropagationOuterService.callRequired");
        updateAccount("callRequired");
        innerService.required();
    }

    @Transactional
    public void callRequiresNewAndThrow() {
        txLogger.logTx("PropagationOuterService.callRequiresNewAndThrow");
        updateAccount("callRequiresNew");
        innerService.requiresNew();
        throw new RuntimeException(
                "Outer throwing exception - expecting outer to rollback, inner REQUIRES_NEW to commit");
    }

    @Transactional
    public void callNestedAndCatch() {
        txLogger.logTx("PropagationOuterService.callNestedAndCatch");
        updateAccount("callNestedOuter");
        try {
            innerService.nested(); // Note: JPA dialect for Postgres might not fully support savepoints easily by
                                   // default, but let's test it
        } catch (Exception e) {
            txLogger.logState("caught inner exception", e.getMessage());
        }
    }

    @Transactional
    public void callSupports() {
        txLogger.logTx("PropagationOuterService.callSupports");
        innerService.supports();
    }

    public void callSupportsNoTx() {
        txLogger.logTx("PropagationOuterService.callSupportsNoTx");
        innerService.supports();
    }

    @Transactional
    public void callNotSupported() {
        txLogger.logTx("PropagationOuterService.callNotSupported");
        updateAccount("callNotSupported");
        innerService.notSupported();
    }

    @Transactional
    public void callMandatory() {
        txLogger.logTx("PropagationOuterService.callMandatory");
        innerService.mandatory();
    }

    public void callMandatoryNoTx() {
        txLogger.logTx("PropagationOuterService.callMandatoryNoTx");
        innerService.mandatory();
    }

    @Transactional
    public void callNever() {
        txLogger.logTx("PropagationOuterService.callNever");
        innerService.never();
    }

    public void callNeverNoTx() {
        txLogger.logTx("PropagationOuterService.callNeverNoTx");
        innerService.never();
    }

    @Transactional
    public void selfInvocationBug() {
        txLogger.logTx("PropagationOuterService.selfInvocationBug");
        updateAccount("selfInvocationBug");
        // Calling an internal method without proxy
        this.internalRequiresNew();
        throw new RuntimeException(
                "Outer throwing exception - expecting entire tx to rollback because REQUIRES_NEW was ignored");
    }

    @Transactional
    public void selfInvocationFixed() {
        txLogger.logTx("PropagationOuterService.selfInvocationFixed");
        updateAccount("selfInvocationFixed");
        innerService.selfInvocationFixed();
        throw new RuntimeException("Outer throwing exception");
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void internalRequiresNew() {
        txLogger.logTx("PropagationOuterService.internalRequiresNew");
        // This is called via `this.`, so the @Transactional(REQUIRES_NEW) is ignored.
        // It will run in the outer transaction context.
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().subtract(BigDecimal.ONE));
        accountRepository.save(a);
    }

    private void updateAccount(String label) {
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().add(BigDecimal.ONE));
        accountRepository.save(a);
    }
}
