package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class LockingExperimentService {

    private final AccountRepository accountRepository;
    private final TxLogger txLogger;

    @Transactional
    public void pessimisticWrite(Long accountId, BigDecimal amount, long sleepMs) {
        txLogger.logTx("Locking: Pessimistic Write");
        Account a = accountRepository.findByIdWithPessimisticWrite(accountId).orElseThrow();
        log.info("Acquired write lock on account {}", accountId);
        sleep(sleepMs);
        a.setBalance(a.getBalance().add(amount));
        accountRepository.save(a);
    }

    @Transactional
    public void pessimisticRead(Long accountId, BigDecimal amount, long sleepMs) {
        txLogger.logTx("Locking: Pessimistic Read");
        Account a = accountRepository.findByIdWithPessimisticRead(accountId).orElseThrow();
        log.info("Acquired read lock on account {}", accountId);
        sleep(sleepMs);
        a.setBalance(a.getBalance().add(amount));
        accountRepository.save(a);
    }

    @Transactional
    public void optimistic(Long accountId, BigDecimal amount, long sleepMs) {
        txLogger.logTx("Locking: Optimistic");
        Account a = accountRepository.findById(accountId).orElseThrow();
        log.info("Read account {} with version {}", accountId, a.getVersion());
        sleep(sleepMs);
        a.setBalance(a.getBalance().add(amount));
        accountRepository.save(a);
    }

    @Transactional
    public void pessimisticWriteSkipLocked(Long accountId, BigDecimal amount) {
        txLogger.logTx("Locking: Pessimistic Write Skip Locked");
        accountRepository.findByIdWithPessimisticWriteSkipLocked(accountId).ifPresentOrElse(a -> {
            log.info("Acquired lock using SKIP LOCKED on account {}", accountId);
            a.setBalance(a.getBalance().add(amount));
            accountRepository.save(a);
        }, () -> log.info("Account {} was locked by another transaction, skipped.", accountId));
    }

    @Transactional
    public void pessimisticWriteNoWait(Long accountId, BigDecimal amount) {
        txLogger.logTx("Locking: Pessimistic Write NoWait");
        Account a = accountRepository.findByIdWithPessimisticWriteNoWait(accountId).orElseThrow();
        log.info("Acquired lock using NOWAIT on account {}", accountId);
        a.setBalance(a.getBalance().add(amount));
        accountRepository.save(a);
    }

    @Transactional
    public void deadlockA(Long accountId1, Long accountId2, long sleepMs) {
        txLogger.logTx("Locking: Deadlock A");
        accountRepository.findByIdWithPessimisticWrite(accountId1);
        sleep(sleepMs);
        accountRepository.findByIdWithPessimisticWrite(accountId2);
    }

    @Transactional
    public void deadlockB(Long accountId2, Long accountId1, long sleepMs) {
        txLogger.logTx("Locking: Deadlock B");
        accountRepository.findByIdWithPessimisticWrite(accountId2);
        sleep(sleepMs);
        accountRepository.findByIdWithPessimisticWrite(accountId1);
    }

    private void sleep(long ms) {
        if (ms <= 0)
            return;
        try {
            log.info("Sleeping for {}ms", ms);
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
