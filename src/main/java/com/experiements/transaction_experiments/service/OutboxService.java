package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.entity.OutboxEvent;
import com.experiements.transaction_experiments.repository.AccountRepository;
import com.experiements.transaction_experiments.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final AccountRepository accountRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final TxLogger txLogger;

    @Transactional
    public void wrongSendEventInsideTransaction() {
        txLogger.logTx("Outbox: Wrong Send Event");
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().add(BigDecimal.TEN));
        accountRepository.save(a);

        // The bad part: calling external system directly inside the transaction
        log.info("Calling HTTP API to notify balance updated to {}", a.getBalance());

        throw new RuntimeException("DB transaction rolls back, but HTTP call already went out! (Dual Write Failure)");
    }

    @Transactional
    public void saveEventWithTransaction() {
        txLogger.logTx("Outbox: Save Event (Correct)");
        Account a = accountRepository.findAll().get(0);
        a.setBalance(a.getBalance().add(BigDecimal.TEN));
        accountRepository.save(a);

        OutboxEvent event = OutboxEvent.builder()
                .aggregateType("ACCOUNT")
                .aggregateId(a.getId())
                .type("BALANCE_UPDATED")
                .payload("{\"balance\":" + a.getBalance() + "}")
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();

        outboxEventRepository.save(event);
        log.info("Saved outbox event in the same transaction.");

        // Either both account update and event write succeed, or both fail.
    }

    @Transactional
    public void publishPending() {
        txLogger.logTx("Outbox: Publish Pending");
        List<OutboxEvent> pendingEvents = outboxEventRepository.findByStatus("PENDING");

        for (OutboxEvent event : pendingEvents) {
            log.info("Publishing event to message broker: {}", event.getPayload());
            event.setStatus("PUBLISHED");
            outboxEventRepository.save(event);
        }
    }
}
