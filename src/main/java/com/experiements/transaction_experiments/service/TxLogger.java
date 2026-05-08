package com.experiements.transaction_experiments.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@Slf4j
public class TxLogger {

    private final JdbcTemplate jdbcTemplate;

    public TxLogger(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void logTx(String label) {
        boolean isActive = TransactionSynchronizationManager.isActualTransactionActive();
        String txName = TransactionSynchronizationManager.getCurrentTransactionName();
        Integer isolationLevel = TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();

        String isolationStr = "N/A";
        if (isolationLevel != null) {
            isolationStr = switch (isolationLevel) {
                case 1 -> "READ_UNCOMMITTED";
                case 2 -> "READ_COMMITTED";
                case 4 -> "REPEATABLE_READ";
                case 8 -> "SERIALIZABLE";
                default -> "UNKNOWN(" + isolationLevel + ")";
            };
        }

        String dbIsolation = "N/A";
        String backendPid = "N/A";
        if (isActive) {
            try {
                dbIsolation = jdbcTemplate.queryForObject("SHOW transaction_isolation", String.class);
                backendPid = jdbcTemplate.queryForObject("SELECT pg_backend_pid()", String.class);
            } catch (Exception e) {
                dbIsolation = "ERROR";
            }
        }

        log.info("[{}] Thread:[{}] Active:[{}] Name:[{}] SpringIso:[{}] DbIso:[{}] PID:[{}]",
                label,
                Thread.currentThread().getName(),
                isActive,
                txName,
                isolationStr,
                dbIsolation,
                backendPid);
    }

    public void logState(String label, Object state) {
        log.info("[{}] STATE: {}", label, state);
    }
}
