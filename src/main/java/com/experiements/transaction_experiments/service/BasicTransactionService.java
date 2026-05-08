package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class BasicTransactionService {

    private final AccountRepository accountRepository;
    private final TxLogger txLogger;

    @Transactional
    public void basicSuccess() {
        txLogger.logTx("BasicTransactionService.basicSuccess");
        Account acc = accountRepository.findAll().get(0);
        acc.setBalance(acc.getBalance().add(BigDecimal.TEN));
        accountRepository.save(acc);
    }

    @Transactional
    public void runtimeException() {
        txLogger.logTx("BasicTransactionService.runtimeException");
        Account acc = accountRepository.findAll().get(0);
        acc.setBalance(acc.getBalance().add(BigDecimal.TEN));
        accountRepository.save(acc);
        throw new RuntimeException("Simulated RuntimeException - should rollback");
    }

    @Transactional
    public void checkedException() throws Exception {
        txLogger.logTx("BasicTransactionService.checkedException");
        Account acc = accountRepository.findAll().get(0);
        acc.setBalance(acc.getBalance().add(BigDecimal.TEN));
        accountRepository.save(acc);
        throw new Exception("Simulated Checked Exception - should NOT rollback by default");
    }

    @Transactional(rollbackFor = Exception.class)
    public void rollbackForCheckedException() throws Exception {
        txLogger.logTx("BasicTransactionService.rollbackForCheckedException");
        Account acc = accountRepository.findAll().get(0);
        acc.setBalance(acc.getBalance().add(BigDecimal.TEN));
        accountRepository.save(acc);
        throw new Exception("Simulated Checked Exception - SHOULD rollback because of rollbackFor");
    }

    @Transactional(noRollbackFor = RuntimeException.class)
    public void noRollbackForRuntimeException() {
        txLogger.logTx("BasicTransactionService.noRollbackForRuntimeException");
        Account acc = accountRepository.findAll().get(0);
        acc.setBalance(acc.getBalance().add(BigDecimal.TEN));
        accountRepository.save(acc);
        throw new RuntimeException("Simulated RuntimeException - should NOT rollback because of noRollbackFor");
    }
}
