package com.experiements.transaction_experiments.repository;

import com.experiements.transaction_experiments.entity.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdWithPessimisticWrite(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdWithPessimisticRead(@Param("id") Long id);

    @Query(value = "SELECT * FROM account WHERE id = :id FOR UPDATE SKIP LOCKED", nativeQuery = true)
    Optional<Account> findByIdWithPessimisticWriteSkipLocked(@Param("id") Long id);

    @Query(value = "SELECT * FROM account WHERE id = :id FOR UPDATE NOWAIT", nativeQuery = true)
    Optional<Account> findByIdWithPessimisticWriteNoWait(@Param("id") Long id);
}
