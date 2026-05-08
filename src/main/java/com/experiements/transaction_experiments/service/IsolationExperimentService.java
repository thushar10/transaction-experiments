package com.experiements.transaction_experiments.service;

import com.experiements.transaction_experiments.entity.Account;
import com.experiements.transaction_experiments.entity.Booking;
import com.experiements.transaction_experiments.entity.Doctor;
import com.experiements.transaction_experiments.repository.AccountRepository;
import com.experiements.transaction_experiments.repository.BookingRepository;
import com.experiements.transaction_experiments.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class IsolationExperimentService {

    private final AccountRepository accountRepository;
    private final DoctorRepository doctorRepository;
    private final BookingRepository bookingRepository;
    private final TxLogger txLogger;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void readCommittedRead(Long accountId, long sleepMs) {
        txLogger.logTx("Isolation: Read Committed Start");
        Account a1 = accountRepository.findById(accountId).orElseThrow();
        log.info("Read1 balance: {}", a1.getBalance());
        sleep(sleepMs);
        Account a2 = accountRepository.findById(accountId).orElseThrow();
        log.info("Read2 balance: {}", a2.getBalance());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void readCommittedUpdate(Long accountId, BigDecimal amount) {
        txLogger.logTx("Isolation: Read Committed Update");
        Account a = accountRepository.findById(accountId).orElseThrow();
        a.setBalance(a.getBalance().add(amount));
        accountRepository.save(a);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void repeatableReadRead(Long accountId, long sleepMs) {
        txLogger.logTx("Isolation: Repeatable Read Start");
        Account a1 = accountRepository.findById(accountId).orElseThrow();
        log.info("Read1 balance: {}", a1.getBalance());
        sleep(sleepMs);
        Account a2 = accountRepository.findById(accountId).orElseThrow();
        log.info("Read2 balance: {}", a2.getBalance());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void phantomReadCommittedStart(long sleepMs) {
        txLogger.logTx("Isolation: Phantom Check Read Committed");
        long count1 = bookingRepository.count();
        log.info("Count1: {}", count1);
        sleep(sleepMs);
        long count2 = bookingRepository.count();
        log.info("Count2: {}", count2);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void phantomSerializableStart(long sleepMs) {
        txLogger.logTx("Isolation: Phantom Check Serializable");
        long count1 = bookingRepository.count();
        log.info("Count1: {}", count1);
        sleep(sleepMs);
        long count2 = bookingRepository.count();
        log.info("Count2: {}", count2);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void insertBooking() {
        txLogger.logTx("Isolation: Insert Booking");
        bookingRepository.save(Booking.builder()
                .roomName("Room A")
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now().plusHours(1))
                .build());
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void writeSkewSerializableStart(Long doctorIdToSleep, long sleepMs) {
        txLogger.logTx("Isolation: Write Skew Serializable Start");
        long onCallCount = doctorRepository.findByOnCallTrue().size();
        log.info("Doctors on call initially: {}", onCallCount);

        if (onCallCount > 1) {
            sleep(sleepMs);
            Doctor d = doctorRepository.findById(doctorIdToSleep).orElseThrow();
            d.setOnCall(false);
            doctorRepository.save(d);
            log.info("Doctor {} set off call", d.getName());
        }
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void writeSkewRepeatableReadStart(Long doctorIdToSleep, long sleepMs) {
        txLogger.logTx("Isolation: Write Skew Repeatable Read Start");
        long onCallCount = doctorRepository.findByOnCallTrue().size();
        log.info("Doctors on call initially: {}", onCallCount);

        if (onCallCount > 1) {
            sleep(sleepMs);
            Doctor d = doctorRepository.findById(doctorIdToSleep).orElseThrow();
            d.setOnCall(false);
            doctorRepository.save(d);
            log.info("Doctor {} set off call", d.getName());
        }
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
