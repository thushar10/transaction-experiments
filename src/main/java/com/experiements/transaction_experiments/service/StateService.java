package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.entity.Doctor;
import com.experiements.transaction_experiments.repository.AccountRepository;
import com.experiements.transaction_experiments.repository.AuditLogRepository;
import com.experiements.transaction_experiments.repository.BookingRepository;
import com.experiements.transaction_experiments.repository.DoctorRepository;
import com.experiements.transaction_experiments.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StateService {

    private final AccountRepository accountRepository;
    private final DoctorRepository doctorRepository;
    private final BookingRepository bookingRepository;
    private final AuditLogRepository auditLogRepository;
    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public void reset() {
        accountRepository.deleteAllInBatch();
        doctorRepository.deleteAllInBatch();
        bookingRepository.deleteAllInBatch();
        auditLogRepository.deleteAllInBatch();
        outboxEventRepository.deleteAllInBatch();

        accountRepository.save(Account.builder().owner("Alice").balance(new BigDecimal("100.00")).build());
        accountRepository.save(Account.builder().owner("Bob").balance(new BigDecimal("100.00")).build());

        doctorRepository.save(Doctor.builder().name("Dr. Smith").onCall(true).build());
        doctorRepository.save(Doctor.builder().name("Dr. Jones").onCall(true).build());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getState() {
        return Map.of(
                "accounts", accountRepository.findAll(),
                "doctors", doctorRepository.findAll(),
                "bookings", bookingRepository.findAll(),
                "auditLogs", auditLogRepository.findAll(),
                "outboxEvents", outboxEventRepository.findAll());
    }
}
