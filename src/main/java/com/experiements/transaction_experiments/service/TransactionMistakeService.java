package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionMistakeService {

    private final AccountRepository accountRepository;
    private final TxLogger txLogger;

    @Transactional
    public void networkCallInsideTransaction(long sleepMs) {
        txLogger.logTx("Mistake: Network Call Inside Tx");
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().add(BigDecimal.ONE));
        accountRepository.save(a);

        log.info("Simulating long HTTP request inside active transaction...");
        sleep(sleepMs);
        log.info("HTTP request finished.");
    }

    @Transactional
    public void transactionTooLarge() {
        txLogger.logTx("Mistake: Transaction Too Large");
        log.info("Simulating heavy processing (file ops, CPU) while holding DB locks...");
        sleep(2000); // Bad practice
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().add(BigDecimal.ONE));
        accountRepository.save(a);
    }

    @Transactional
    private void privateMethodTransactional() {
        txLogger.logTx("Mistake: Private Method Transactional");
        // Spring AOP proxies do not intercept private methods.
        // This @Transactional is silently ignored if called internally.
        // Actually, you can't easily call this from outside without reflection,
        // so to demo it, we call it from another non-transactional method.
    }

    public void callPrivateMethod() {
        txLogger.logTx("Mistake: Call Private Method");
        this.privateMethodTransactional();
    }

    @Transactional
    public final void finalMethodTransactional() {
        txLogger.logTx("Mistake: Final Method Transactional");
        // Final methods cannot be overridden by CGLIB, so this annotation can fail to
        // wrap properly
        // depending on the proxy setup.
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().add(BigDecimal.ONE));
        accountRepository.save(a);
    }

    @Transactional
    public void asyncTransactionBoundary() {
        txLogger.logTx("Mistake: Async Boundary Outer");
        Account a1 = accountRepository.findAll().get(0);
        a1.setBalance(a1.getBalance().add(BigDecimal.ONE));
        accountRepository.save(a1);

        // Call an @Async method which does NOT share the current transaction
        this.fireAndForgetAsync(a1.getId());
    }

    @Async
    @Transactional
    public void fireAndForgetAsync(Long accountId) {
        txLogger.logTx("Mistake: Async Boundary Inner");
        try {
            Thread.sleep(500); // ensure outer goes forward
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        Account a = accountRepository.findById(accountId).orElseThrow();
        a.setBalance(a.getBalance().add(BigDecimal.TEN));
        accountRepository.save(a);
    }

    private void sleep(long ms) {
        if (ms <= 0)
            return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
