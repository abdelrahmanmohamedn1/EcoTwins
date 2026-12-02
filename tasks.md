---
description: "Task list for Cryptography & Registered Sender Management"
---

# Tasks: Cryptography & Registered Sender Management

**Feature**: `specs/001-crypto-sender-management/spec.md`

**Input**: Design documents from `specs/001-crypto-sender-management/`

**Prerequisites**: `spec.md` (available). `plan.md`, `data-model.md`, `contracts/`, and `research.md` are **not present**. These tasks embed explicit implementation assumptions so a lower-cost model can execute them without guessing. If `/speckit.plan` is later run and contradicts these assumptions, regenerate this file.

**Tests**: Included because Constitution Principle X requires automated tests for security behavior, replay rejection, cryptographic verification, and command authorization. Test tasks are marked in each user-story phase.

**Organization**: Tasks are grouped by user story so each increment can be implemented and tested.

## Implementation Assumptions (until `plan.md` exists)

- **Language/runtime**: Java 17 (records, sealed types, `java.security` Ed25519 support).
- **Build**: Maven 3.9+, single module at repository root.
- **Dependencies**: JUnit 5.10.x, Jackson Databind 2.17.x, Maven Surefire 3.2.x. No other third-party libraries.
- **Signing**: Ed25519 via `java.security.Signature` with algorithm `Ed25519`.
- **Encryption**: AES-256-GCM for payload confidentiality, RSA-2048 OAEP-SHA-256 for wrapping the AES key (`RSA/ECB/OAEPWithSHA-256AndMGF1Padding`). Fresh random 12-byte IV and 32-byte AES key per message.
- **Key storage**: PKCS12 `KeyStore` file; password supplied via environment variable `ECOTWINS_KEYSTORE_PASSWORD`. In-memory implementation is used by tests.
- **Serialization**: Jackson for JSON audit records; a custom length-prefixed canonical encoder for signature inputs (never rely on JSON property order).
- **Time**: `java.time.Instant` in UTC. Default freshness window is 5 minutes.
- **Base package**: `com.ecotwins.security`.
- **Main sources**: `src/main/java/com/ecotwins/security/...`
- **Test sources**: `src/test/java/com/ecotwins/security/...`
- **Scope**: Build the reusable trust layer only. Do not implement full emergency acceptance, traffic simulation, forecasting, routing, or dashboard behavior.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: `[US1]` … `[US6]` for user-story phases only
- Every task includes an exact file path

## Path Conventions

- Single Maven project: `src/main/java/...`, `src/test/java/...`, `pom.xml`
- Documentation: `docs/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Initialize the Java project and shared configuration/error types.

- [ ] T001 Create `pom.xml` at repository root with Java 17 (`maven.compiler.release`), JUnit 5.10.x, Jackson Databind 2.17.x, Maven Surefire 3.2.x, and UTF-8 encoding.
- [ ] T002 Create the package tree under `src/main/java/com/ecotwins/security/{config,domain,crypto,audit,keys,registry,messaging,replay,decision,signal,error}` and the matching tree under `src/test/java/com/ecotwins/security/`.
- [ ] T003 [P] Create/append `.gitignore` at repository root to ignore `target/`, `*.p12`, `*.log`, `audit/`, and `keys/` (do not ignore source files).
- [ ] T004 [P] Implement `SecurityConfig` record in `src/main/java/com/ecotwins/security/config/SecurityConfig.java` with `Duration freshnessWindow` (default 5 minutes), `Path auditLogPath` (default `audit/security-audit.log`), `Path keyStorePath` (default `keys/ecotwins.p12`), `String keyStorePasswordEnvVar` (default `ECOTWINS_KEYSTORE_PASSWORD`), and `int replayCacheMaxEntries` (default 100000); add a `defaults()` factory and validation (FR-033).
- [ ] T005 [P] Create unchecked exceptions in `src/main/java/com/ecotwins/security/error/`: `SecurityLayerException` (base), `AuthenticationException`, `IntegrityException`, `ReplayException`, `RegistrationException`, `AuthorizationException`, and `SecurityConfigurationException` (FR-029).

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Domain records, crypto primitives, key management, and audit infrastructure required by every user story.

**⚠️ CRITICAL**: No user-story work can begin until this phase is complete.

- [ ] T006 [P] Create `SenderCategory` enum in `src/main/java/com/ecotwins/security/domain/SenderCategory.java` with `ADMINISTRATOR`, `DEMO_FEED`, `INSTITUTIONAL_SENDER`, `DRIVER`, `SIGNAL_CONTROLLER` (FR-002).
- [ ] T007 [P] Create `SenderStatus` enum in `src/main/java/com/ecotwins/security/domain/SenderStatus.java` with `ACTIVE`, `SUSPENDED`, `REVOKED`.
- [ ] T008 [P] Create `CredentialStatus` and `CredentialPurpose` enums in `src/main/java/com/ecotwins/security/domain/CredentialStatus.java` and `src/main/java/com/ecotwins/security/domain/CredentialPurpose.java`; status values `ACTIVE`, `RETIRED`, `REVOKED`; purpose values `SIGNING`, `ENCRYPTION` (FR-010, FR-011).
- [ ] T009 [P] Create `MessageType` enum in `src/main/java/com/ecotwins/security/domain/MessageType.java` with `EMERGENCY_REPORT`, `SENSOR_READING`, `ADMINISTRATOR_DECISION`, `SIGNAL_COMMAND` (FR-013).
- [ ] T010 [P] Create `RegisteredSender` record in `src/main/java/com/ecotwins/security/domain/RegisteredSender.java` with `senderId`, `category`, `status`, `registeredAt`, `suspendedAt`, `revokedAt`, `signingKeyId`, `encryptionKeyId`; validate non-blank identity and required key IDs (FR-001).
- [ ] T011 [P] Create `CredentialRecord` record in `src/main/java/com/ecotwins/security/domain/CredentialRecord.java` with `keyId`, `ownerSenderId`, `purpose`, `status`, `createdAt`, `retiredAt`, `revokedAt` (FR-010).
- [ ] T012 [P] Create `AuditRecord` record in `src/main/java/com/ecotwins/security/domain/AuditRecord.java` with `eventId`, `occurredAt`, `eventType`, `actorId`, `subjectId`, `outcome`, and a `Map<String,String> details` that must never contain plaintext sensitive payloads (FR-030).
- [ ] T013 [P] Implement `SecureRandomProvider` in `src/main/java/com/ecotwins/security/crypto/SecureRandomProvider.java` using `SecureRandom` with `randomBytes(int)` and `randomId()` returning a UUID string (FR-009).
- [ ] T014 [P] Implement `CanonicalEncoder` in `src/main/java/com/ecotwins/security/crypto/CanonicalEncoder.java` that writes length-prefixed UTF-8 strings, 4-byte big-endian lengths, and 8-byte big-endian longs; provide `addString`, `addBytes`, `addLong`, and `toByteArray` for deterministic signing input (FR-015).
- [ ] T015 [P] Implement `SigningService` in `src/main/java/com/ecotwins/security/crypto/SigningService.java` with `generateKeyPair()`, `sign(PrivateKey, byte[])`, and `verify(PublicKey, byte[], byte[])` using Ed25519; return `false` rather than throwing on invalid signatures (FR-015).
- [ ] T016 [P] Implement `EncryptedPayload` record and `EncryptionService` in `src/main/java/com/ecotwins/security/crypto/EncryptedPayload.java` and `src/main/java/com/ecotwins/security/crypto/EncryptionService.java`; generate RSA-2048 key pairs, encrypt with a random AES-256-GCM key wrapped by RSA-OAEP-SHA-256, and decrypt; reject tampered ciphertext/tag via `IntegrityException` (FR-012, FR-014).
- [ ] T017 [P] Create `AuditLogger` interface in `src/main/java/com/ecotwins/security/audit/AuditLogger.java` with `void record(AuditRecord record)` and `List<AuditRecord> readAll()` (FR-030).
- [ ] T018 Implement `FileAuditLogger` in `src/main/java/com/ecotwins/security/audit/FileAuditLogger.java` that appends one JSON object per line to `SecurityConfig.auditLogPath`, creates parent directories, never logs raw payload bytes, and reads records back for verification (depends on T004, T012, T017).
- [ ] T019 [P] Create `KeyManager` interface in `src/main/java/com/ecotwins/security/keys/KeyManager.java` with `generateSigningKeyPair(String keyId)`, `generateEncryptionKeyPair(String keyId)`, `Optional<PrivateKey> findPrivateKey(String keyId)`, `Optional<PublicKey> findPublicKey(String keyId)`, `boolean contains(String keyId)`, `void delete(String keyId)`, and `void close()` (FR-007).
- [ ] T020 [P] Implement `InMemoryKeyManager` in `src/main/java/com/ecotwins/security/keys/InMemoryKeyManager.java` backed by thread-safe maps for tests and demos (FR-007).
- [ ] T021 Implement `FileKeyStoreKeyManager` in `src/main/java/com/ecotwins/security/keys/FileKeyStoreKeyManager.java` using a PKCS12 `KeyStore`; allow a test constructor with a `char[]` password and a production factory that reads `SecurityConfig.keyStorePasswordEnvVar`; persist and load keys without exposing private key material (FR-008).
- [ ] T022 [P] Write `SigningServiceTest` and `EncryptionServiceTest` in `src/test/java/com/ecotwins/security/crypto/` covering: valid sign/verify, wrong key rejection, tampered data rejection, encrypt/decrypt round trip, tampered ciphertext rejection, and wrong-recipient decryption failure.
- [ ] T023 [P] Write `CanonicalEncoderTest` and `SecureRandomProviderTest` in `src/test/java/com/ecotwins/security/crypto/` covering: identical field sequences produce identical bytes, field boundaries prevent ambiguity, random outputs differ, and requested lengths are exact.
- [ ] T024 [P] Write `InMemoryKeyManagerTest` and `FileKeyStoreKeyManagerTest` in `src/test/java/com/ecotwins/security/keys/` covering: store/load both key purposes, unknown key lookup, overwrite rejection or defined behavior, delete removes the key, and reopening the PKCS12 file preserves keys.
- [ ] T025 [P] Write `FileAuditLoggerTest` in `src/test/java/com/ecotwins/security/audit/` covering: records append in order, JSON is one object per line, sensitive detail values are redacted, and `readAll()` returns the written records.

**Checkpoint**: Foundation ready — domain models, crypto primitives, key management, and audit logging compile and pass their unit tests.

---

## Phase 3: User Story 1 - Register and Authenticate Registered Senders (Priority: P1) 🎯 MVP

**Goal**: Enroll senders into a registry and verify sender identity, signature, and integrity before accepting a signed message.

**Independent Test**: Register one sender, leave another unregistered, sign messages with both, and confirm only the registered sender's unaltered message is accepted; a tampered message and a message signed with an unregistered key must be rejected.

### Tests for User Story 1

- [ ] T026 [P] [US1] Write `SenderRegistrationTest` in `src/test/java/com/ecotwins/security/registry/SenderRegistrationTest.java` covering: successful registration creates signing and encryption credentials; duplicate `senderId` is rejected; duplicate credential binding is rejected; unsupported category is rejected; suspended/revoked sender messages are rejected (FR-001–FR-006).
- [ ] T027 [P] [US1] Write `SenderAuthenticationTest` in `src/test/java/com/ecotwins/security/messaging/SenderAuthenticationTest.java` covering: valid signature accepted; altered payload rejected; signature by a different key rejected; unregistered sender rejected; authenticated sender identity is returned (FR-015, FR-016).

### Implementation for User Story 1

- [ ] T028 [P] [US1] Create `SenderRegistry` interface in `src/main/java/com/ecotwins/security/registry/SenderRegistry.java` with `add(RegisteredSender, List<CredentialRecord>)`, `findBySenderId(String)`, `updateStatus(String, SenderStatus, Instant)`, `exists(String)`, and `all()` (FR-001).
- [ ] T029 [US1] Implement `InMemorySenderRegistry` in `src/main/java/com/ecotwins/security/registry/InMemorySenderRegistry.java` with thread-safe storage, duplicate identity/key rejection, and status updates (depends on T028; FR-004, FR-005).
- [ ] T030 [P] [US1] Create `SignedMessage` record in `src/main/java/com/ecotwins/security/messaging/SignedMessage.java` with `senderId`, `recipientId`, `MessageType type`, `byte[] payload`, `Instant timestamp`, `String nonce`, and `byte[] signature`.
- [ ] T031 [US1] Implement `RegistrationAuthority` in `src/main/java/com/ecotwins/security/registry/RegistrationAuthority.java` with `register(String senderId, SenderCategory category)` that creates signing and encryption key pairs, records credentials, rejects duplicates, writes an audit event, and returns the `RegisteredSender` (depends on T019–T021, T028–T029, T015–T016, T013, T017; FR-003, FR-007).
- [ ] T032 [P] [US1] Implement `MessageSigner` in `src/main/java/com/ecotwins/security/messaging/MessageSigner.java` that builds canonical bytes from type, sender ID, recipient ID, timestamp epoch millis, nonce, and payload, then signs with the sender's signing key (depends on T014, T015, T030).
- [ ] T033 [US1] Implement `SenderAuthenticator` in `src/main/java/com/ecotwins/security/messaging/SenderAuthenticator.java` that looks up the sender, requires `ACTIVE` status and an active signing credential, verifies the signature over canonical bytes, returns the authenticated sender ID, audits accept/reject, and fails closed (depends on T028–T029, T032, T019, T017; FR-015–FR-017, FR-029).

**Checkpoint (MVP)**: US1 works independently — sender registration and authenticated message acceptance/rejection are fully testable.

---

## Phase 4: User Story 2 - Confidential and Tamper-Evident Message Exchange (Priority: P2)

**Goal**: Encrypt sensitive payloads for an authorized recipient and verify integrity before accepting Emergency Reports or Sensor Readings.

**Independent Test**: Protect a payload labeled `EMERGENCY_REPORT`, confirm the transmitted bytes do not contain readable plaintext, decrypt it as the intended recipient, and reject a modified protected message. Repeat for `SENSOR_READING`.

**Depends on**: US1 (sender registry and signing) plus Foundational.

### Tests for User Story 2

- [ ] T034 [P] [US2] Write `MessageConfidentialityTest` in `src/test/java/com/ecotwins/security/messaging/MessageConfidentialityTest.java` covering: plaintext is not recoverable from protected bytes without the recipient key; authorized recipient recovers exact content; wrong recipient fails; modified content or metadata is rejected (FR-012, FR-014).
- [ ] T035 [P] [US2] Write `ProtectedContentRoundTripTest` in `src/test/java/com/ecotwins/security/messaging/ProtectedContentRoundTripTest.java` covering round trips for `MessageType.EMERGENCY_REPORT` and `MessageType.SENSOR_READING`, and rejection when the declared type is altered (FR-013, FR-014).

### Implementation for User Story 2

- [ ] T036 [P] [US2] Create `ProtectedMessage` record in `src/main/java/com/ecotwins/security/messaging/ProtectedMessage.java` with `senderId`, `recipientId`, `MessageType type`, `byte[] wrappedKey`, `byte[] iv`, `byte[] encryptedPayload`, `Instant timestamp`, `String nonce`, and `byte[] signature`.
- [ ] T037 [US2] Implement `MessageProtector` in `src/main/java/com/ecotwins/security/messaging/MessageProtector.java` that encrypts the payload for the recipient, builds canonical bytes over the full protected envelope, signs with the sender's signing key, and returns a `ProtectedMessage` (depends on T015–T016, T019–T021, T030, T036; FR-012, FR-013, FR-015).
- [ ] T038 [US2] Implement `MessageVerifier` in `src/main/java/com/ecotwins/security/messaging/MessageVerifier.java` that requires an active registered sender, verifies the envelope signature before decrypting, decrypts with the recipient key, confirms integrity, audits accept/reject, and fails closed (depends on T028–T029, T019–T021, T015–T016, T036; FR-012–FR-017, FR-029).

**Checkpoint**: US2 works with US1 — protected Emergency Report and Sensor Reading round trips succeed and tampering is rejected.

---

## Phase 5: User Story 3 - Replay Protection (Priority: P2)

**Goal**: Reject stale messages and reused one-time numbers so a valid message can be accepted only once while fresh.

**Independent Test**: Accept a fresh message, resend it and observe rejection, submit an out-of-window timestamp and observe rejection, and reuse a one-time number with different content and observe rejection.

**Depends on**: US2 (verified protected messages) plus Foundational.

### Tests for User Story 3

- [ ] T039 [P] [US3] Write `ReplayProtectionTest` in `src/test/java/com/ecotwins/security/replay/ReplayProtectionTest.java` covering: first acceptance, identical replay rejection, same nonce with different content rejection, and distinct fresh messages accepted (FR-020–FR-021).
- [ ] T040 [P] [US3] Write `FreshnessWindowTest` in `src/test/java/com/ecotwins/security/replay/FreshnessWindowTest.java` covering: inside-window acceptance, too-old rejection, future-dated rejection, and exact boundary behavior (FR-018–FR-019).

### Implementation for User Story 3

- [ ] T041 [P] [US3] Create `ReplayGuard` interface in `src/main/java/com/ecotwins/security/replay/ReplayGuard.java` with `void checkAndRecord(String senderId, String nonce, Instant timestamp, Instant now)` that throws `ReplayException` when replayed or stale (FR-019–FR-021).
- [ ] T042 [US3] Implement `InMemoryReplayGuard` in `src/main/java/com/ecotwins/security/replay/InMemoryReplayGuard.java` with thread-safe sender-to-nonce expiry storage, boundary cleanup, and a maximum-entry guard (depends on T004, T041; FR-022).
- [ ] T043 [US3] Update `src/main/java/com/ecotwins/security/messaging/MessageVerifier.java` to call `ReplayGuard.checkAndRecord` after signature verification and before returning success, audit replay/stale rejections, and keep verification rejections fail-closed (depends on T038, T041–T042; FR-018–FR-022, FR-029).
- [ ] T044 [P] [US3] Write `InMemoryReplayGuardTest` in `src/test/java/com/ecotwins/security/replay/InMemoryReplayGuardTest.java` covering: expiry cleanup removes old entries, concurrent distinct nonces from one sender are accepted, concurrent duplicate nonces accept exactly one, and capacity limits fail closed (FR-021–FR-022).

**Checkpoint**: US3 works with US2 — replayed and stale protected messages are rejected while fresh distinct messages still succeed.

---

## Phase 6: User Story 4 - Authenticated Administrator Decisions and Audit (Priority: P3)

**Goal**: Sign and verify Administrator decisions with timestamps and one-time numbers, and keep a protected audit record of outcomes.

**Independent Test**: Verify a valid Administrator decision and confirm it is recorded; then reject a forged, altered, or replayed decision and confirm it has no effect.

**Depends on**: US1 (registry/signing) and US3 (replay guard).

### Tests for User Story 4

- [ ] T045 [P] [US4] Write `AdministratorDecisionAuthenticationTest` in `src/test/java/com/ecotwins/security/decision/AdministratorDecisionAuthenticationTest.java` covering: valid decision verified; non-Administrator signer rejected; altered decision rejected; replayed decision rejected; missing timestamp or nonce rejected (FR-023–FR-024).
- [ ] T046 [P] [US4] Write `DecisionAuditTest` in `src/test/java/com/ecotwins/security/decision/DecisionAuditTest.java` covering: accepted and rejected decisions both produce audit records with actor, subject, outcome, and no plaintext sensitive details (FR-025, FR-030).

### Implementation for User Story 4

- [ ] T047 [P] [US4] Create `AdministratorDecision` record in `src/main/java/com/ecotwins/security/decision/AdministratorDecision.java` with `decisionId`, `administratorId`, `decisionType`, `subjectId`, `Map<String,String> attributes`, `Instant timestamp`, `String nonce`, and `byte[] signature` (FR-023).
- [ ] T048 [US4] Implement `DecisionAuthenticator` in `src/main/java/com/ecotwins/security/decision/DecisionAuthenticator.java` that builds canonical bytes and signs a decision with the Administrator's registered signing key (depends on T014–T015, T019–T020, T028–T029, T047).
- [ ] T049 [P] [US4] Create `DecisionVerificationResult` record in `src/main/java/com/ecotwins/security/decision/DecisionVerificationResult.java` with `accepted`, `reason`, and `verifiedDecisionId`.
- [ ] T050 [US4] Implement `DecisionVerifier` in `src/main/java/com/ecotwins/security/decision/DecisionVerifier.java` that requires the signer to be `ACTIVE` with category `ADMINISTRATOR`, verifies signature, checks freshness and nonce via `ReplayGuard`, returns `DecisionVerificationResult`, records an audit event, and applies no effect when rejected (depends on T041–T042, T048–T049; FR-024–FR-025, FR-029–FR-030).

**Checkpoint**: US4 works independently once US1 and US3 exist — valid decisions verify and are audited; invalid decisions have no effect.

---

## Phase 7: User Story 5 - Signal Controller Command Verification (Priority: P3)

**Goal**: Issue Signal Commands only after verifying the authorizing Administrator decision, and let a Signal obey only verified commands.

**Independent Test**: With a verified Administrator decision, issue a command and confirm the Signal changes; then test missing decision, invalid decision signature, missing command signature, and altered command, confirming the Signal stays in its prior state.

**Depends on**: US4 (decision verification) plus Foundational.

### Tests for User Story 5

- [ ] T051 [P] [US5] Write `SignalCommandVerificationTest` in `src/test/java/com/ecotwins/security/signal/SignalCommandVerificationTest.java` covering: valid command with verified decision accepted; command without decision rejected; invalid decision signature rejected; invalid command signature rejected; altered command rejected (FR-026–FR-028).
- [ ] T052 [P] [US5] Write `SignalStateSafetyTest` in `src/test/java/com/ecotwins/security/signal/SignalStateSafetyTest.java` covering: Signal state unchanged on every rejected command; repeated valid command handling follows replay policy; Signal exposes prior state after failure (FR-028).

### Implementation for User Story 5

- [ ] T053 [P] [US5] Create `SignalState` record and `Signal` interface in `src/main/java/com/ecotwins/security/signal/SignalState.java` and `src/main/java/com/ecotwins/security/signal/Signal.java`; `Signal` exposes `getId()`, `getState()`, and `boolean apply(SignalCommand)`.
- [ ] T054 [P] [US5] Create `SignalCommand` record in `src/main/java/com/ecotwins/security/signal/SignalCommand.java` with `commandId`, `signalId`, `commandType`, `Map<String,String> parameters`, `authorizingDecisionId`, `Instant timestamp`, `String nonce`, and `byte[] signature` (FR-026–FR-027).
- [ ] T055 [US5] Implement `SignalCommandVerifier` in `src/main/java/com/ecotwins/security/signal/SignalCommandVerifier.java` that verifies the command signature with the Signal Controller key, verifies the linked Administrator decision via `DecisionVerifier`, checks freshness/nonce, and returns a boolean result without mutating any Signal (depends on T050, T054, T015, T028–T029; FR-026–FR-028).
- [ ] T056 [US5] Implement `SimulatedSignal` in `src/main/java/com/ecotwins/security/signal/SimulatedSignal.java` holding an immutable `SignalState`; `apply` must accept a command only if `SignalCommandVerifier` approves and otherwise leave state unchanged (depends on T053, T055).
- [ ] T057 [US5] Implement `SignalController` in `src/main/java/com/ecotwins/security/signal/SignalController.java` that verifies the signed Administrator decision before creating and signing a `SignalCommand` with the Signal Controller's registered key (depends on T050, T054, T014–T015, T019–T020; FR-026).
- [ ] T058 [P] [US5] Write `SignalControllerDecisionGateTest` in `src/test/java/com/ecotwins/security/signal/SignalControllerDecisionGateTest.java` covering: controller refuses to issue any command when the decision is unverified, and issues a verifiable command only when the decision verifies (FR-026).

**Checkpoint**: US5 works with US4 — commands are provably authorized and unverifiable commands cannot change Signal state.

---

## Phase 8: User Story 6 - Key Lifecycle: Rotation and Revocation (Priority: P3)

**Goal**: Rotate sender credentials and suspend or revoke senders/credentials, enforcing credential status during verification.

**Independent Test**: Rotate a sender's keys and confirm new messages verify under the new key while retired-key behavior follows policy; revoke a sender and confirm every subsequent message is rejected.

**Depends on**: US1–US5 (registry, verifiers, decision and command paths).

### Tests for User Story 6

- [ ] T059 [P] [US6] Write `KeyRotationTest` in `src/test/java/com/ecotwins/security/registry/KeyRotationTest.java` covering: rotation creates new active keys, old keys become `RETIRED`, messages before retirement remain verifiable within the freshness window, and new messages must use the new key (FR-010, FR-011).
- [ ] T060 [P] [US6] Write `KeyRevocationTest` in `src/test/java/com/ecotwins/security/registry/KeyRevocationTest.java` covering: revoked sender rejected; revoked credential rejected immediately; suspension rejects until reactivation; revoked sender cannot be silently reactivated (FR-006, FR-011).

### Implementation for User Story 6

- [ ] T061 [US6] Extend `SenderRegistry` and `InMemorySenderRegistry` in `src/main/java/com/ecotwins/security/registry/SenderRegistry.java` and `src/main/java/com/ecotwins/security/registry/InMemorySenderRegistry.java` with `Optional<CredentialRecord> findCredential(String keyId)` and `List<CredentialRecord> credentialsFor(String senderId)` (depends on T011, T028–T029; FR-010).
- [ ] T062 [US6] Implement `rotateKeys(String senderId)` in `src/main/java/com/ecotwins/security/registry/RegistrationAuthority.java`: create new signing/encryption keys, mark old credentials `RETIRED` with `retiredAt`, update the sender's key IDs, and audit the change (depends on T031, T061; FR-010).
- [ ] T063 [US6] Implement `suspendSender`, `reactivateSender`, and `revokeSender` in `src/main/java/com/ecotwins/security/registry/RegistrationAuthority.java` with status transitions, credential status updates, and audit events; reactivation must not revive `REVOKED` credentials (depends on T062; FR-006, FR-011).
- [ ] T064 [US6] Update `SenderAuthenticator` and `MessageVerifier` in `src/main/java/com/ecotwins/security/messaging/SenderAuthenticator.java` and `src/main/java/com/ecotwins/security/messaging/MessageVerifier.java` to enforce credential status: reject `REVOKED`; for `RETIRED`, accept only when the message timestamp is at or before `retiredAt` and within the freshness window; reject `SUSPENDED` senders (depends on T061, T063; FR-005–FR-006, FR-011).
- [ ] T065 [P] [US6] Write `RegistrationAuthorityLifecycleTest` in `src/test/java/com/ecotwins/security/registry/RegistrationAuthorityLifecycleTest.java` covering full transitions: active → suspended → active, active → revoked (terminal), rotation then verification of old and new messages, and audit records for every transition.

**Checkpoint**: US6 works with all previous stories — credential lifecycle is enforced consistently across authentication, message, decision, and signal verification.

---

## Phase 9: Polish & Cross-Cutting Concerns

**Purpose**: Consolidate the reusable facade, documentation, end-to-end verification, and performance validation.

- [ ] T066 [P] Implement `TrustService` facade in `src/main/java/com/ecotwins/security/TrustService.java` that wires `SecurityConfig`, `KeyManager`, `SenderRegistry`, `RegistrationAuthority`, `SigningService`, `EncryptionService`, `ReplayGuard`, `AuditLogger`, `MessageProtector`, `MessageVerifier`, `DecisionAuthenticator`, `DecisionVerifier`, `SignalController`, and `SignalCommandVerifier` behind one constructor and exposes the public operations (FR-031).
- [ ] T067 [P] Write `docs/security-layer.md` documenting algorithms (Ed25519, RSA-OAEP-SHA-256, AES-256-GCM), key storage, freshness window, replay policy, audit format, configuration defaults, usage examples, and the explicit statement that authenticity is not proof an incident occurred (FR-017, FR-033).
- [ ] T068 Write `TrustLayerEndToEndTest` in `src/test/java/com/ecotwins/security/TrustLayerEndToEndTest.java` covering the full flow: register senders → protect and verify an Emergency Report and a Sensor Reading → reject tampering and replay → sign/verify an Administrator decision → issue/verify a Signal Command → rotate and revoke keys → confirm audit records (FR-001–FR-033).
- [ ] T069 [P] Write `VerificationPerformanceTest` in `src/test/java/com/ecotwins/security/VerificationPerformanceTest.java` asserting that 95% of 100 protected-message verifications complete within 250 ms in the local test environment (SC-011).
- [ ] T070 Perform security hardening across `src/main/java/com/ecotwins/security/`: confirm fail-closed behavior, no plaintext sensitive data in logs or exceptions, no private key exposure, constant-time comparison where applicable, and consistent rejection reasons that do not leak secrets.
- [ ] T071 [P] Update `pom.xml` with `maven-enforcer-plugin` requiring Java 17 and Maven 3.9+, and configure Surefire to fail on test errors.
- [ ] T072 Run `mvn test` from the repository root (`pom.xml`) and fix all compilation or test failures until the suite is green.
- [ ] T073 Review `specs/001-crypto-sender-management/spec.md` against the implementation and record any remaining FR/SC gaps in `docs/security-layer.md`; do not silently expand scope into later phases.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: Starts immediately.
- **Phase 2 (Foundational)**: Depends on Phase 1; blocks every user story.
- **Phase 3 (US1)**: Depends on Phase 2; delivers the MVP.
- **Phase 4 (US2)**: Depends on US1 + Foundational.
- **Phase 5 (US3)**: Depends on US2 + Foundational.
- **Phase 6 (US4)**: Depends on US1 + US3.
- **Phase 7 (US5)**: Depends on US4 + Foundational.
- **Phase 8 (US6)**: Depends on US1–US5.
- **Phase 9 (Polish)**: Depends on all desired user stories.

### User Story Dependencies

- **US1 (P1)**: No dependency on other stories; MVP.
- **US2 (P2)**: Requires US1 for registry and signing.
- **US3 (P2)**: Requires US2 for protected-message verification.
- **US4 (P3)**: Requires US1 (registry/signing) and US3 (replay).
- **US5 (P3)**: Requires US4 (verified decisions).
- **US6 (P3)**: Requires all verifiers so lifecycle rules apply everywhere.

### Within Each User Story

- Write/replace test files first where practical. Java tests that reference not-yet-created classes will not compile until the implementation tasks in that phase are complete; run `mvn test` only after the phase's implementation tasks exist.
- Records/enums before services.
- Services before integration points.
- Finish a story's checkpoint before moving to the next priority.

### Parallel Opportunities

- Setup: T003, T004, T005 run in parallel after T001–T002.
- Foundational: T006–T017 and T019–T020 can run in parallel; T018 depends on T017, and T021 depends on T019.
- Foundational tests T022–T025 run in parallel after their targets exist.
- US1: T026/T027 tests in parallel; T028 and T030 in parallel; T031, T032, T033 in parallel where their inputs exist.
- US2: T034/T035 tests in parallel; T036 in parallel with them; T037 then T038.
- US3: T039/T040 tests in parallel; T041 then T042; T043 after; T044 in parallel with T043 (different file).
- US4: T045/T046 tests in parallel; T047 and T049 in parallel; T048 after T047; T050 after T048/T049.
- US5: T051/T052 tests in parallel; T053 and T054 in parallel; T055 after T054; T056 after T055; T057 after T050; T058 after T057.
- US6: T059/T060 tests in parallel; T061 then T062 then T063 then T064; T065 after T063.
- Polish: T066, T067, T069, T071 in parallel; T068 after US1–US6; T070/T072/T073 last.

---

## Parallel Example: User Story 1

```bash
# After Foundational is complete, launch the independent US1 pieces:
Task: "Write SenderRegistrationTest in src/test/java/com/ecotwins/security/registry/SenderRegistrationTest.java"
Task: "Write SenderAuthenticationTest in src/test/java/com/ecotwins/security/messaging/SenderAuthenticationTest.java"
Task: "Create SenderRegistry interface in src/main/java/com/ecotwins/security/registry/SenderRegistry.java"
Task: "Create SignedMessage record in src/main/java/com/ecotwins/security/messaging/SignedMessage.java"
```

## Parallel Example: User Story 5

```bash
# After US4 is complete:
Task: "Write SignalCommandVerificationTest in src/test/java/com/ecotwins/security/signal/SignalCommandVerificationTest.java"
Task: "Write SignalStateSafetyTest in src/test/java/com/ecotwins/security/signal/SignalStateSafetyTest.java"
Task: "Create SignalState and Signal in src/main/java/com/ecotwins/security/signal/"
Task: "Create SignalCommand record in src/main/java/com/ecotwins/security/signal/SignalCommand.java"
```

---

## Implementation Strategy

### MVP First (US1 Only)

1. Complete Phase 1 (T001–T005).
2. Complete Phase 2 (T006–T025).
3. Complete Phase 3 (US1, T026–T033).
4. **STOP and VALIDATE**: run `mvn test`; confirm registration and authentication tests pass.
5. The MVP proves sender trust and message authenticity.

### Incremental Delivery

1. Foundation + US1 → authenticated senders (MVP).
2. Add US2 → confidential, tamper-evident Emergency Reports and Sensor Readings.
3. Add US3 → replay and freshness protection.
4. Add US4 → authenticated Administrator decisions and audit.
5. Add US5 → verified Signal Commands.
6. Add US6 → rotation and revocation.
7. Polish → `TrustService`, documentation, end-to-end and performance tests.

### Notes for a Lower-Cost Model

- Follow task order; do not skip Phase 2.
- Use the exact class names and file paths in the tasks.
- Prefer immutable records and constructor validation.
- Do not log payload plaintext, private keys, passwords, or full exception stack traces containing secrets.
- On any verification uncertainty, reject the message/decision/command (fail closed).
- Run `mvn test` after each phase and fix failures before advancing.

---

## Requirement Traceability (summary)

| Requirements | Primary tasks |
|---|---|
| FR-001–FR-006 (registry, categories, registration, status) | T028–T031, T061–T064 |
| FR-007–FR-011 (credentials, keys, randomness, rotation, revocation) | T013–T016, T019–T021, T031, T061–T064 |
| FR-012–FR-017 (confidentiality, integrity, signatures, authenticity) | T014–T016, T032–T033, T036–T038 |
| FR-018–FR-022 (timestamp, nonce, freshness, replay, bounded state) | T039–T044 |
| FR-023–FR-025 (Administrator decisions, audit) | T045–T050 |
| FR-026–FR-028 (Signal verification, safe state) | T051–T058 |
| FR-029–FR-030 (fail closed, audit) | T005, T012, T017–T018, T033, T038, T050, T070 |
| FR-031–FR-033 (reusable facade, determinism, configuration) | T004, T014, T066–T067 |
| SC-001–SC-011 | T026–T069, especially T068–T069 |
