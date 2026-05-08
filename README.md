# Spring Boot Transaction Lab

This repository contains an educational "laboratory" for experimenting with Spring `@Transactional` behavior, PostgreSQL transaction isolation, locks, anomalies, and common proxy mistakes.

## Prerequisites
- Docker (for PostgreSQL)
- JDK 21

## 1. Setup PostgreSQL

Start the local PostgreSQL container:
```bash
docker run --name tx-lab-postgres \
  -e POSTGRES_USER=lab \
  -e POSTGRES_PASSWORD=lab \
  -e POSTGRES_DB=txlab \
  -p 5432:5432 \
  -d postgres:16
```

## 2. Run the Application

Execute using the Maven wrapper:
```bash
./mvnw spring-boot:run
```
(Application will automatically create schema on startup).

## 3. Usage & Seeding Data

All data is managed by the `StateService`. Before running experiments, or to clean up between experiments, you can reset the state:
```bash
curl -X POST localhost:8080/lab/reset
```

View the current state:
```bash
curl -X GET localhost:8080/lab/state
```

---

## Experiments

Below are commands you can run against the running server. Responses are in JSON, documenting exactly what happened. All endpoints wrap their internal processing in a safe try/catch and will return errors safely to the JSON payload without crashing the server.

### 1. Basic Transaction Rules
Spring rolls back on Runtime Exceptions by default, but not on Checked Exceptions.

```bash
# Rolls back by default
curl -X POST localhost:8080/lab/basic/runtime-exception

# Will NOT rollback (checked exception without specific rollback rules)
curl -X POST localhost:8080/lab/basic/checked-exception

# Will rollback (explicit rollbackFor)
curl -X POST localhost:8080/lab/basic/rollback-for-checked-exception
```

### 2. Transaction Propagation
Understand how proxies join or suspend transactions. **Self-invocation** occurs when you call an `@Transactional` method from another method in the *same class* using `this.`—it bypasses the proxy entirely.

```bash
curl -X POST localhost:8080/lab/propagation/required
curl -X POST localhost:8080/lab/propagation/requires-new
curl -X POST localhost:8080/lab/propagation/nested-if-supported

# Bug: Expect REQUIRES_NEW but proxy is bypassed
curl -X POST localhost:8080/lab/propagation/self-invocation-bug

# Fixed: Calling an external bean properly respects REQUIRES_NEW
curl -X POST localhost:8080/lab/propagation/self-invocation-fixed
```

### 3. Isolation & Concurrency
PostgreSQL treats `READ_UNCOMMITTED` identically to `READ_COMMITTED` (you will never see dirty reads in PostreSQL).

Open two terminals. Run the "START" command in Terminal A, and while it sleeps (default 5000ms), run the "OTHER" command in Terminal B.

#### Non-Repeatable Read
Under `READ_COMMITTED`, reading the same row twice might yield different results if another transaction commits in between.
```bash
# Terminal A
curl -X POST "localhost:8080/lab/isolation/read-committed/non-repeatable-read/start?sleepMs=10000"

# Terminal B (run while A is sleeping)
curl -X POST "localhost:8080/lab/isolation/read-committed/non-repeatable-read/update-other"
```

*Repeat the exact same sequence but with `repeatable-read` to see the anomaly prevented!*
```bash
curl -X POST "localhost:8080/lab/isolation/repeatable-read/non-repeatable-read/start?sleepMs=10000"
```

#### Write Skew
Two doctors are on call. Rule: At least one must be on call. Under `REPEATABLE_READ` both transactions independently verify that 2 doctors are on call, and both proceed to set their doctor off call, resulting in 0 doctors on call. `SERIALIZABLE` isolation prevents this.

```bash
# Reset state first
curl -X POST localhost:8080/lab/reset

# Terminal A - Doctor 1 goes off call
curl -X POST "localhost:8080/lab/anomaly/write-skew/serializable?doctorIdToSleep=1&sleepMs=5000"

# Terminal B - Doctor 2 goes off call (run immediately)
curl -X POST "localhost:8080/lab/anomaly/write-skew/serializable?doctorIdToSleep=2&sleepMs=100"
```

### 4. Locking
How to block concurrent modification using Pessimistic locks (SELECT FOR UPDATE) vs Optimistic locks (@Version).

```bash
# Terminal A - Grabs PESSIMISTIC_WRITE lock and sleeps
curl -X POST "localhost:8080/lab/locking/pessimistic-write?sleepMs=8000"

# Terminal B - Try to skip locked rows (returns immediately if locked)
curl -X POST "localhost:8080/lab/locking/skip-locked/workers"

# Terminal C - Try NOWAIT (throws exception immediately if locked)
curl -X POST "localhost:8080/lab/locking/nowait"
```

### 5. Mistakes / Gotchas
```bash
# HTTP call / Network delay inside an open transaction (holding DB locks for 5 seconds!)
curl -X POST localhost:8080/lab/mistakes/network-call-inside-transaction

# Passing the transaction boundary to a new thread via @Async (New thread won't share the same Tx!)
curl -X POST localhost:8080/lab/mistakes/async-transaction-boundary
```

### 6. Transactional Outbox Pattern
Never publish a message to an external broker directly inside a DB transaction (Dual Write Failure). Instead, save an OutboxEvent row inside the transaction, then publish via an Async Publisher.

```bash
# Wrong way: Saves entity, hits HTTP API, throws exception (HTTP already sent, DB rolled back!)
curl -X POST localhost:8080/lab/outbox/wrong-send-event-inside-transaction

# Correct way: Save domain event to outbox table during same Tx
curl -X POST localhost:8080/lab/outbox/save-event-with-transaction

# Separate job processing outbox
curl -X POST localhost:8080/lab/outbox/publish-pending
```

---
*Happy Experimenting! Watch the application console logs—the `TxLogger` will print the exact Thread, Active Transaction Name, and DB Connection PID for every method execution so you can trace proxy entries/exits perfectly.*
