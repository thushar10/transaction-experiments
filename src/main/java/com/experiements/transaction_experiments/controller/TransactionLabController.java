package com.experiements.transaction_experiments.controller;

import com.experiements.transaction_experiments.entity.OutboxEvent;
import com.experiements.transaction_experiments.repository.OutboxEventRepository;
import com.experiements.transaction_experiments.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/lab")
@RequiredArgsConstructor
public class TransactionLabController {

    private final StateService stateService;
    private final BasicTransactionService basicTransactionService;
    private final PropagationOuterService propagationOuterService;
    private final IsolationExperimentService isolationExperimentService;
    private final LockingExperimentService lockingExperimentService;
    private final TransactionMistakeService transactionMistakeService;
    private final OutboxService outboxService;
    private final OutboxEventRepository outboxEventRepository;

    private Map<String, Object> respond(String experiment, String expected, Runnable action) {
        String whatHappened = "Success";
        try {
            action.run();
        } catch (Exception e) {
            whatHappened = e.getClass().getSimpleName() + ": " + e.getMessage();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("experiment", experiment);
        response.put("whatHappened", whatHappened);
        response.put("expected", expected);
        response.put("state", stateService.getState());
        return response;
    }

    // --- SETUP ---
    @PostMapping("/reset")
    public Map<String, Object> reset() {
        return respond("SETUP", "Data reset successfully", stateService::reset);
    }

    @GetMapping("/state")
    public Map<String, Object> state() {
        return respond("SETUP", "View current state", () -> {
        });
    }

    // --- BASIC TRANSACTIONS ---
    @PostMapping("/basic/success")
    public Map<String, Object> basicSuccess() {
        return respond("Basic Success", "Transaction commits", basicTransactionService::basicSuccess);
    }

    @PostMapping("/basic/runtime-exception")
    public Map<String, Object> basicRuntimeException() {
        return respond("Basic Runtime Exception", "Transaction rolls back", basicTransactionService::runtimeException);
    }

    @PostMapping("/basic/checked-exception")
    public Map<String, Object> basicCheckedException() {
        return respond("Basic Checked Exception",
                "Transaction commits because checked exceptions do not trigger rollback automatically", () -> {
                    try {
                        basicTransactionService.checkedException();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
    }

    @PostMapping("/basic/rollback-for-checked-exception")
    public Map<String, Object> basicRollbackForCheckedException() {
        return respond("Basic Checked Exception with rollbackFor", "Transaction rolls back", () -> {
            try {
                basicTransactionService.rollbackForCheckedException();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @PostMapping("/basic/no-rollback-for-runtime-exception")
    public Map<String, Object> basicNoRollbackForRuntimeException() {
        return respond("Basic Runtime Exception with noRollbackFor", "Transaction commits",
                basicTransactionService::noRollbackForRuntimeException);
    }

    // --- PROPAGATION ---
    @PostMapping("/propagation/required")
    public Map<String, Object> propRequired() {
        return respond("Propagation REQUIRED", "Joins existing transaction", propagationOuterService::callRequired);
    }

    @PostMapping("/propagation/requires-new")
    public Map<String, Object> propRequiresNew() {
        return respond("Propagation REQUIRES_NEW", "Creates new Tx, Outer rolls back but inner commits",
                propagationOuterService::callRequiresNewAndThrow);
    }

    @PostMapping("/propagation/nested-if-supported")
    public Map<String, Object> propNested() {
        return respond("Propagation NESTED", "Uses savepoint (if dialet supports it)",
                propagationOuterService::callNestedAndCatch);
    }

    @PostMapping("/propagation/supports")
    public Map<String, Object> propSupports() {
        return respond("Propagation SUPPORTS", "Runs in Tx", propagationOuterService::callSupports);
    }

    @PostMapping("/propagation/not-supported")
    public Map<String, Object> propNotSupported() {
        return respond("Propagation NOT_SUPPORTED", "Suspends outer tx, inner runs non-tx",
                propagationOuterService::callNotSupported);
    }

    @PostMapping("/propagation/mandatory")
    public Map<String, Object> propMandatory() {
        return respond("Propagation MANDATORY", "Runs in Tx", propagationOuterService::callMandatory);
    }

    @PostMapping("/propagation/never")
    public Map<String, Object> propNever() {
        return respond("Propagation NEVER", "Throws exception because outer has Tx",
                propagationOuterService::callNever);
    }

    @PostMapping("/propagation/self-invocation-bug")
    public Map<String, Object> propSelfBug() {
        return respond("Self Invocation Bug", "Expected inner REQUIRES_NEW but runs in same Tx and rolls back",
                propagationOuterService::selfInvocationBug);
    }

    @PostMapping("/propagation/self-invocation-fixed")
    public Map<String, Object> propSelfFixed() {
        return respond("Self Invocation Fixed", "Calls external bean, REQUIRES_NEW respected",
                propagationOuterService::selfInvocationFixed);
    }

    // --- ISOLATION / ANOMALIES ---
    @PostMapping("/isolation/read-committed/non-repeatable-read/start")
    public Map<String, Object> isoRcStart(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("READ COMMITTED Non Repeatable Read Start", "Will see different balance if updated concurrently",
                () -> isolationExperimentService.readCommittedRead(accountId, sleepMs));
    }

    @PostMapping("/isolation/read-committed/non-repeatable-read/update-other")
    public Map<String, Object> isoRcUpdate(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount) {
        return respond("READ COMMITTED Update", "Updates balance",
                () -> isolationExperimentService.readCommittedUpdate(accountId, amount));
    }

    @PostMapping("/isolation/repeatable-read/non-repeatable-read/start")
    public Map<String, Object> isoRrStart(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("REPEATABLE READ test", "Will NOT see different balance even if updated concurrently",
                () -> isolationExperimentService.repeatableReadRead(accountId, sleepMs));
    }

    @PostMapping("/isolation/phantom/read-committed/start")
    public Map<String, Object> isoPhantomRcStart(@RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("READ COMMITTED Phantom Start", "Will see new bookings appearing",
                () -> isolationExperimentService.phantomReadCommittedStart(sleepMs));
    }

    @PostMapping("/isolation/phantom/read-committed/insert-other")
    public Map<String, Object> isoPhantomInsert() {
        return respond("Insert Booking", "Inserts booking for phantom test", isolationExperimentService::insertBooking);
    }

    @PostMapping("/isolation/serializable/write-skew/start")
    public Map<String, Object> isoWsSerStart(@RequestParam(defaultValue = "1") Long doctorIdToSleep,
            @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("SERIALIZABLE Write Skew Start",
                "Should throw serialization failure if both try to set off-call",
                () -> isolationExperimentService.writeSkewSerializableStart(doctorIdToSleep, sleepMs));
    }

    @PostMapping("/isolation/serializable/write-skew/other")
    public Map<String, Object> isoWsSerOther(@RequestParam(defaultValue = "2") Long doctorIdToSleep,
            @RequestParam(defaultValue = "1") long sleepMs) {
        return respond("SERIALIZABLE Write Skew Other", "Should commit or fail based on timing",
                () -> isolationExperimentService.writeSkewSerializableStart(doctorIdToSleep, sleepMs));
    }

    // --- CONCURRENCY ANOMALIES MULTIPLIERS (same underlying calls mapped
    // differently for clarity) ---
    // Using mapping names to match requirements
    @PostMapping("/anomaly/lost-update/unsafe")
    public Map<String, Object> anomLuUnsafe(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount, @RequestParam(defaultValue = "5000") long sleepMs) {
        // Simple optimistic lock will actually fail here if version doesn't match! We
        // rely on @Version
        return respond("Lost Update Unsafe", "Relies on Optimistic locking (@Version)",
                () -> lockingExperimentService.optimistic(accountId, amount, sleepMs));
    }

    @PostMapping("/anomaly/lost-update/pessimistic")
    public Map<String, Object> anomLuPess(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount, @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("Lost Update Pessimistic", "Uses SELECT FOR UPDATE",
                () -> lockingExperimentService.pessimisticWrite(accountId, amount, sleepMs));
    }

    // Write skew variations mapped back
    @PostMapping("/anomaly/write-skew/repeatable-read")
    public Map<String, Object> anomWsRr(@RequestParam(defaultValue = "1") Long doctorIdToSleep,
            @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("Write Skew RR", "Will NOT prevent write skew, both can go off call",
                () -> isolationExperimentService.writeSkewRepeatableReadStart(doctorIdToSleep, sleepMs));
    }

    @PostMapping("/anomaly/write-skew/serializable")
    public Map<String, Object> anomWsSer(@RequestParam(defaultValue = "1") Long doctorIdToSleep,
            @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("Write Skew SERIALIZABLE", "Will prevent write skew",
                () -> isolationExperimentService.writeSkewSerializableStart(doctorIdToSleep, sleepMs));
    }

    // --- LOCKING ---
    @PostMapping("/locking/pessimistic-write")
    public Map<String, Object> lockPessWrite(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount, @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("Locking Pessimistic Write", "Blocks other reads/writes",
                () -> lockingExperimentService.pessimisticWrite(accountId, amount, sleepMs));
    }

    @PostMapping("/locking/pessimistic-read")
    public Map<String, Object> lockPessRead(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount, @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("Locking Pessimistic Read", "Blocks other writes",
                () -> lockingExperimentService.pessimisticRead(accountId, amount, sleepMs));
    }

    @PostMapping("/locking/optimistic")
    public Map<String, Object> lockOpt(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount, @RequestParam(defaultValue = "5000") long sleepMs) {
        return respond("Locking Optimistic", "Fails on commit if version updated",
                () -> lockingExperimentService.optimistic(accountId, amount, sleepMs));
    }

    @PostMapping("/locking/deadlock/a")
    public Map<String, Object> lockDeadlockA(@RequestParam(defaultValue = "1") Long acc1,
            @RequestParam(defaultValue = "2") Long acc2, @RequestParam(defaultValue = "3000") long sleepMs) {
        return respond("Deadlock A", "Locks 1 then 2", () -> lockingExperimentService.deadlockA(acc1, acc2, sleepMs));
    }

    @PostMapping("/locking/deadlock/b")
    public Map<String, Object> lockDeadlockB(@RequestParam(defaultValue = "2") Long acc1,
            @RequestParam(defaultValue = "1") Long acc2, @RequestParam(defaultValue = "100") long sleepMs) {
        return respond("Deadlock B", "Locks 2 then 1", () -> lockingExperimentService.deadlockB(acc1, acc2, sleepMs));
    }

    @PostMapping("/locking/skip-locked/workers")
    public Map<String, Object> lockSkipLocked(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount) {
        return respond("Skip Locked", "Returns null instantly if locked",
                () -> lockingExperimentService.pessimisticWriteSkipLocked(accountId, amount));
    }

    @PostMapping("/locking/nowait")
    public Map<String, Object> lockNoWait(@RequestParam(defaultValue = "1") Long accountId,
            @RequestParam(defaultValue = "10") BigDecimal amount) {
        return respond("NoWait Lock", "Throws instantly if locked",
                () -> lockingExperimentService.pessimisticWriteNoWait(accountId, amount));
    }

    // --- MISTAKES ---
    @PostMapping("/mistakes/network-call-inside-transaction")
    public Map<String, Object> mistakeNetwork() {
        return respond("Network Call Mistake", "Holds DB connection while waiting HTTP",
                () -> transactionMistakeService.networkCallInsideTransaction(5000));
    }

    @PostMapping("/mistakes/transaction-too-large")
    public Map<String, Object> mistakeTooLarge() {
        return respond("Tx Too Large", "Holds locks during slow processing",
                transactionMistakeService::transactionTooLarge);
    }

    @PostMapping("/mistakes/private-method-transactional")
    public Map<String, Object> mistakePrivate() {
        return respond("Private Method Tx", "No transaction boundary", transactionMistakeService::callPrivateMethod);
    }

    @PostMapping("/mistakes/final-method-transactional")
    public Map<String, Object> mistakeFinal() {
        return respond("Final Method Tx", "Works or fails depending on CGLIB setup",
                transactionMistakeService::finalMethodTransactional);
    }

    @PostMapping("/mistakes/self-invocation")
    public Map<String, Object> mistakeSelf() {
        return respond("Self Invocation", "Boundary ignored", propagationOuterService::selfInvocationBug);
    }

    @PostMapping("/mistakes/async-transaction-boundary")
    public Map<String, Object> mistakeAsync() {
        return respond("Async Boundary", "New thread loses transaction context",
                transactionMistakeService::asyncTransactionBoundary);
    }

    // --- OUTBOX ---
    @PostMapping("/outbox/wrong-send-event-inside-transaction")
    public Map<String, Object> outboxWrong() {
        return respond("Wrong Outbox", "Sends event before commit", outboxService::wrongSendEventInsideTransaction);
    }

    @PostMapping("/outbox/save-event-with-transaction")
    public Map<String, Object> outboxCorrect() {
        return respond("Correct Outbox", "Saves event transactionally", outboxService::saveEventWithTransaction);
    }

    @PostMapping("/outbox/publish-pending")
    public Map<String, Object> outboxPublish() {
        return respond("Publish Outbox", "Cron/Job processing", outboxService::publishPending);
    }

    @GetMapping("/outbox/events")
    public List<OutboxEvent> outboxEvents() {
        return outboxEventRepository.findAll();
    }

}
