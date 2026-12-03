# EcoTwins Security Layer — Phase 02

**Scope.** Reusable cryptographic + sender-trust layer (`com.ecotwins.security`, single Maven module,
Java 17). Builds *only* the trust layer: registered senders, key management + rotation/revocation,
signed + encrypted messages, integrity + freshness + replay protection, authenticated Administrator
decisions, verified Signal Commands, and security auditing. It does **not** implement emergency
acceptance, traffic simulation, forecasting, routing, dashboards, or any later-phase behavior.

Source specification for this phase: `requirements.md`. Task checklist: `task`.
Constitution: `../constitution.md`. Vocabulary: `../Glossary.md`. See **Requirement gaps** below.

---

## Algorithms

| Purpose | Primitive | JCA identifier |
|---|---|---|
| Digital signatures | **Ed25519** | `KeyPairGenerator`/`Signature` `"Ed25519"` |
| Payload confidentiality | **AES-256-GCM**, 128-bit tag | `AES/GCM/NoPadding`, 32-byte key, **fresh random 12-byte IV per message** |
| Content-key wrapping | **RSA-2048 OAEP-SHA-256 / MGF1-SHA-256** | `RSA/ECB/OAEPWithSHA-256AndMGF1Padding`, `Cipher.WRAP_MODE`/`UNWRAP_MODE`, `"AES"` secret |
| Randomness | CSPRNG | `java.security.SecureRandom` (`SecureRandomProvider`) |
| Key storage | **PKCS12** `KeyStore` | `KeyStore.getInstance("PKCS12")` |
| Signing input | custom canonical, length-prefixed | `CanonicalEncoder` (4-byte big-endian length + UTF-8; 8-byte big-endian longs) |
| Audit serialization | JSON Lines | Jackson Databind 2.17.x |

No third-party dependencies are added beyond **JUnit 5.10.x**, **Jackson Databind 2.17.x**,
**Maven Surefire 3.2.x**, and the **maven-enforcer-plugin** (build-time only). Cryptography uses
only the JDK (`java.security`, `javax.crypto`).

### Fresh keys / IVs
Every protected message gets a **fresh random 32-byte AES key** and **fresh random 12-byte IV**
(`EncryptionService`). The AES key is wrapped per-recipient. Key material is zeroized best-effort
and never reused.

### Canonical signing input (FR-015, FR-032)
`CanonicalEncoder` produces deterministic bytes; field order is explicit; **no JSON property order**
is relied on. Each string is UTF-8 with a 4-byte big-endian byte-length prefix; each raw field is
length-prefixed; longs are 8-byte big-endian; nulls are rejected. Length-prefixing makes field
boundaries unambiguous (`("ab","c") != ("a","bc")`). Maps (`AdministratorDecision.attributes`,
`SignalCommand.parameters`) are encoded in **sorted key order** with an explicit count. Domain
separation strings are included (`EcoTwins/SignedMessage/v1`, `EcoTwins/ProtectedMessage/v1`,
`EcoTwins/AdministratorDecision/v1`, `EcoTwins/SignalCommand/v1`).

### Signed message (`SignedMessage`, FR-015)
Canonical input = `context ‖ type ‖ senderId ‖ recipientId ‖ timestampEpochMillis ‖ nonce ‖ payload`.
### Protected message (`ProtectedMessage`, FR-012/013/014)
Envelope = `senderId, recipientId, type, wrappedKey, iv, encryptedPayload, timestamp, nonce`.
Canonical input = `context ‖ type ‖ senderId ‖ recipientId ‖ wrappedKey ‖ iv ‖ encryptedPayload ‖
timestampEpochMillis ‖ nonce`; **Ed25519 signature verified BEFORE decryption**; then AES-256-GCM
integrity; then freshness + replay. Rejected `MessageType` change invalidates the signature.
### Administrator decision (`AdministratorDecision`, FR-023/024)
Canonical input = `context ‖ decisionId ‖ administratorId ‖ decisionType ‖ subjectId ‖ sortedAttributes
‖ timestampEpochMillis ‖ nonce`. Signer must be **ACTIVE + `SenderCategory.ADMINISTRATOR`** with a
usable signing credential. **Timestamp + nonce are mandatory**; freshness + replay enforced.
### Signal command (`SignalCommand`, FR-026/027)
Canonical input = `context ‖ commandId ‖ signalId ‖ commandType ‖ sortedParameters ‖
authorizingDecisionId ‖ timestampEpochMillis ‖ nonce`. Signature verified with the registered
**Signal Controller** key; the linked Administrator decision is **re-verified**; freshness + replay
enforced; no Signal mutation on rejection.

---

## Registered senders & credentials (FR-001..FR-011)

- **`RegisteredSender`**: `senderId`, `category`, `status`, `registeredAt`, `suspendedAt`, `revokedAt`,
  `signingKeyId`, `encryptionKeyId`. Non-blank identity; required key ids; categories =
  `ADMINISTRATOR, DEMO_FEED, INSTITUTIONAL_SENDER, DRIVER, SIGNAL_CONTROLLER`. Status =
  `ACTIVE, SUSPENDED, REVOKED`. Only `ACTIVE` senders may send.
- **`CredentialRecord`**: `keyId`, `ownerSenderId`, `purpose(SIGNING|ENCRYPTION)`, `status`,
  `createdAt`, `retiredAt`, `revokedAt`. Status = `ACTIVE, RETIRED, REVOKED`.
- **`RegistrationAuthority`**: `register` (creates signing + encryption keypairs, two `ACTIVE`
  credentials, audit; rejects duplicate sender id + duplicate key binding + unsupported/blank
  category), `rotateKeys`, `suspendSender`, `reactivateSender`, `revokeSender`, `revokeCredential`.
- **`SenderRegistry` / `InMemorySenderRegistry`**: thread-safe; `add`, `findBySenderId`,
  `updateStatus`, `exists`, `all`, `updateSender`, `findCredential`, `credentialsFor`,
  `updateCredential`, `addCredential`.
- A message does **not** carry a key id. Verification tries **every usable signing credential** owned
  by the sender (`ACTIVE`, or `RETIRED` per policy) and never a `REVOKED` one; decryption tries
  every usable recipient encryption key. The sender's current key id is always considered.

### Credential lifecycle (FR-010, FR-011, T064)
Enforced identically in `SenderAuthenticator`, `MessageVerifier`, `DecisionVerifier`,
`SignalCommandVerifier`:
- `REVOKED` credential → **reject** immediately.
- `RETIRED` credential → accept **only** if `messageTimestamp <= retiredAt` **and** the message is
  within the freshness window; messages after retirement must use the new key.
- `ACTIVE` → accept. `REVOKED` sender / `SUSPENDED` sender → reject. `REVOKED` sender is **terminal**;
  reactivation never revives `REVOKED` credentials; revoked sender cannot be reactivated.

### Key rotation (FR-010, `rotateKeys`)
Generate new signing + encryption keys; mark old `ACTIVE` credentials `RETIRED` with `retiredAt`;
**never** revive `REVOKED`; update `signingKeyId`/`encryptionKeyId`; add new `ACTIVE` credentials;
audit. Messages signed with a retired key **before** `retiredAt` remain verifiable within the
freshness window; new messages must use the new key. Old key material is not deleted automatically.

---

## Key management (FR-007, FR-008, FR-009)

`KeyManager` interface: `generateSigningKeyPair`, `generateEncryptionKeyPair`, `findPrivateKey`,
`findPublicKey`, `contains`, `delete`, `close`. Returns opaque `PrivateKey`/`PublicKey`; **never
returns or logs encoded private key material, passwords, or PEM**. Overwriting an existing key id is
rejected; unknown key lookup returns empty; `SecureRandomProvider` for key/IV/nonce/id generation.

- **`InMemoryKeyManager`** — thread-safe `ConcurrentMap`; process-lifetime; tests/demos.
- **`FileKeyStoreKeyManager`** — **PKCS12** file; `new FileKeyStoreKeyManager(Path, char[] password)`
  for tests; `FileKeyStoreKeyManager.open(SecurityConfig)` production factory reads the password from
  the **environment variable** named by `keyStorePasswordEnvVar` (default `ECOTWINS_KEYSTORE_PASSWORD`).
  **No hardcoded/default password; missing or empty password → `SecurityConfigurationException`
  (fail closed).** Parent dirs created; atomic write (temp + move); reopening preserves keys; wrong
  password fails closed.

### PKCS12 layout (documented limitation)
JDK PKCS12 `KeyStore.setKeyEntry(alias, key, pw, chain)` for **asymmetric** keys requires an X.509
certificate chain, and JDK 17 has **no standard API to create a self-signed certificate** (and no
third-party library may be added). Therefore keys are persisted as **PKCS12 secret-key bags holding
encoded key bytes** (encrypted with the keystore password), with per-key aliases `keyId.private`
(PKCS#8), `keyId.public` (X.509), `keyId.alg`. They are reconstructed into opaque `PrivateKey`/
`PublicKey` via `KeyFactory`. This **is a real PKCS12 keystore protected by the supplied password**,
but it is not a native asymmetric-key-entry PKCS12. See *Requirement gaps*.

---

## Replay protection & freshness (FR-018..FR-022)

`ReplayGuard.checkAndRecord(senderId, nonce, timestamp, now)` throws `ReplayException` (fail closed):
- **freshness**: `timestamp` must not be future-dated (`timestamp <= now`) and not older than
  `now - freshnessWindow`; boundary `timestamp == now - window` accepted, `timestamp == now` accepted;
- **replay**: `(senderId, nonce)` recorded once atomically; duplicate rejected; distinct nonces from
  one sender accepted; nonces namespaced per sender;
- **bounded state**: expired entries cleaned; `replayCacheMaxEntries` bound; capacity exceeded →
  fail closed.
Order in `MessageVerifier`/`DecisionVerifier`/`SignalCommandVerifier`: signature first, then
decryption (messages), then `checkAndRecord`, then success. Replayed + stale rejected; audited.
**Default freshness window = 5 minutes** (`Duration.ofMinutes(5)`, UTC `java.time.Instant`).

---

## Authenticated Administrator decisions (FR-023..FR-025)

`DecisionAuthenticator.signDecision(...)` (Active Administrator, registered signing key, timestamp +
nonce required). `DecisionVerifier.verify(...)` → `DecisionVerificationResult(accepted, reason,
verifiedDecisionId)`; **rejected decisions have no effect**; checks active Administrator + credential
+ signature + freshness + replay; **both accepted and rejected are audited**; accepted decisions are
remembered for downstream verification. Consistent rejection reasons; no secret leakage.

## Signal Controller & Signal Commands (FR-026..FR-028)

`SignalController.issueCommand(...)` issues a command **only after** the authorizing Administrator
decision verifies; signs with the registered Signal Controller key; refuses (empty) otherwise.
`SignalCommandVerifier.verify(command)` checks controller key + active controller + linked verified
decision + freshness + replay; boolean; **no mutation**. `Signal`/`SimulatedSignal`: `apply` changes
immutable `SignalState` **only** on verified command; **prior state preserved after failure**;
replayed command rejected. (Signal *timing semantics* are out of Phase-02 scope; `mode`+`version`
is a minimal immutable state.)

---

## Security auditing (FR-030)

`AuditLogger` (`record`, `readAll`); `FileAuditLogger` appends **one JSON object per line** to
`auditLogPath`; creates parent dirs; `Jackson`; `Instant` ISO-8601 UTC. `AuditRecord`:
`eventId, occurredAt, eventType, actorId, subjectId, outcome, details`. Event types include
`SENDER_REGISTERED, SENDER_STATUS_CHANGED, KEY_GENERATED, KEY_ROTATED, KEY_RETIRED, KEY_REVOKED,
KEY_DELETED, MESSAGE_ACCEPTED, MESSAGE_REJECTED, REPLAY_REJECTED, STALE_REJECTED, INTEGRITY_REJECTED,
DECISION_ACCEPTED, DECISION_REJECTED, SIGNAL_COMMAND_ACCEPTED, SIGNAL_COMMAND_REJECTED`.
**Never** logs raw payload bytes, plaintext, private keys, keystore passwords, or secrets;
`SensitiveDataRedactor` redacts sensitive keys (`password`, `secret`, `private`, `keymaterial`,
`plaintext`, `payload`, `token`, …) and PEM blocks; `readAll()` returns written records.
Audit failure on an accept path **fails closed**.

## Fail closed (FR-029)

Any verification uncertainty, missing field, unknown sender/key, invalid signature, integrity
failure, stale/replay, inactive sender/credential, audit failure, or configuration error →
**reject**. `SenderAuthenticator` throws `AuthenticationException`; `MessageVerifier` throws
`AuthenticationException`/`IntegrityException`/`ReplayException`; `DecisionVerifier` returns rejected;
`SignalCommandVerifier` returns `false`. Base `SecurityLayerException`; `RegistrationException`,
`AuthorizationException`, `SecurityConfigurationException`. Exception messages contain no plaintext
or key material. **Constant-time** comparison is used where applicable (JCA signature verification);
no manual secret `equals`. **No hardcoded secrets.**

---

## Configuration (FR-033)

`SecurityConfig` record + `defaults()`; validated:
- `freshnessWindow` — `Duration`, positive, **default 5 minutes**
- `auditLogPath` — **default `audit/security-audit.log`**
- `keyStorePath` — **default `keys/ecotwins.p12`**
- `keyStorePasswordEnvVar` — **default `ECOTWINS_KEYSTORE_PASSWORD`**; keystore password read from
  this environment variable (never hardcoded, never logged)
- `replayCacheMaxEntries` — **default 100000**, positive

Environment: `export ECOTWINS_KEYSTORE_PASSWORD='…'` (PowerShell `$env:ECOTWINS_KEYSTORE_PASSWORD='…'`).
`audit/`, `keys/`, `*.p12`, `*.log`, `target/` are git-ignored.

---

## Usage

```java
SecurityConfig config = SecurityConfig.defaults(); // read ECOTWINS_KEYSTORE_PASSWORD for PKCS12
TrustService trust = TrustService.open(config, "signal-controller"); // or withInMemoryKeys(...)

trust.register("university-security", SenderCategory.INSTITUTIONAL_SENDER);
trust.register("admin-1", SenderCategory.ADMINISTRATOR);
trust.register("signal-controller", SenderCategory.SIGNAL_CONTROLLER);

ProtectedMessage msg = trust.protect("university-security", "control-center",
        MessageType.EMERGENCY_REPORT, payloadBytes);
byte[] recovered = trust.verify(msg); // active sender, sig-before-decrypt, integrity, freshness, replay

AdministratorDecision decision = trust.signDecision("admin-1", "APPROVE_PROPOSAL", "p1", Map.of());
DecisionVerificationResult r = trust.verifyDecision(decision);

Optional<SignalCommand> cmd = trust.issueSignalCommand(decision2, "signal-1", "SET_GREEN", Map.of());
boolean ok = trust.verifySignalCommand(cmd.orElseThrow());

trust.rotateKeys("university-security");
trust.revokeSender("university-security");
```

`TrustService` (FR-031) wires `SecurityConfig, KeyManager, SenderRegistry, RegistrationAuthority,
SigningService, EncryptionService, ReplayGuard, AuditLogger, MessageProtector, MessageVerifier,
DecisionAuthenticator, DecisionVerifier, SignalController, SignalCommandVerifier` behind one
constructor and exposes the public operations; component accessors are provided.

---

## Authenticity ≠ incident occurrence (FR-017)

A **verified** message/decision/command proves only that it was **signed by a registered, active
sender**, is **unaltered**, is **fresh**, and is **not replayed**. **It does NOT prove the reported
incident occurred**, that a sender is honest, or that an Administrator's claim is factually correct.
Emergency acceptance, incident confirmation, administrator-confirmation rules for Drivers, etc. are
**separate** concerns handled in later phases (not implemented here).

## Performance (SC-011)

`VerificationPerformanceTest`: 95th percentile of 100 protected-message verifications **< 250 ms**
in the local test environment.

---

## Limitations & requirement gaps (T073)

1. **Specification provenance and traceability.** The checklist referenced ../specs/001-crypto-sender-management/spec.md, which was absent at the start of implementation. The canonical feature specification and plan now live in ../specs/001-crypto-sender-management/. They were reconstructed from the Phase 02 overview, Constitution, Glossary, task checklist, and acceptance tests; they do not claim to reproduce missing original wording. The implementation was reviewed against this canonical spec, and the implementation trade-offs and later-phase exclusions below remain explicit.2. **PKCS12 asymmetric keys.** Native X.509-cert key entries aren't created (no JDK self-signed-cert
   API, no extra deps); keys are stored as password-protected PKCS12 **secret-key bags** of encoded
   key bytes (see above). Functionally a password-protected PKCS12 keystore; documented.
3. **Signal semantics.** `SignalState` is minimal (`signalId, mode, version`); accepted command sets
   `mode = commandType`. Real timing-plan semantics are out of Phase-02 scope.
4. **`RETIRED`-key policy.** Retired-key acceptance is implemented for signing credentials
   (`ts <= retiredAt` + freshness); recipient encryption uses any non-revoked key; old key material
   is not auto-purged. Cross-check boundary `ts == retiredAt`.
5. **Replay model.** In-memory single-node `InMemoryReplayGuard`; not a distributed/shared store;
   `senderId`+`nonce` namespace; expiry = `max(ts,now)+window`; bounded + fail-closed. No persistent
   replay log across restarts.
6. **Clock.** `java.time.Instant` UTC; `Clock.systemUTC()`; no network time sync; callers may pass
   `now` explicitly for testing. No future-skew allowance (future-dated rejected).
7. **Audit.** JSON Lines file; not tamper-evident chained/signed; "protected" = redaction + no
   secrets; concurrent append is `synchronized` per logger. No log rotation.
8. **No secret zeroization guarantee** for `java.security`/`javax.crypto` internals; best-effort
   zeroization of local buffers; `char[]` password cleared on `close`.
9. **Constant-time.** Reliance on JCA Ed25519 constant-time verification; byte-array `equals` on keys/ciphertext/signatures uses `java.security.MessageDigest.isEqual`; no secret is compared with `String.equals`/`Arrays.equals`.
10. **Not implemented (out of Phase-02 scope):** emergency acceptance rules, Driver admin-confirmation,
    proposals, routing, simulation, dashboards, distributed key revocation lists, certificate
    revocation (CRL/OCSP), hardware keystores (HSM/PKCS11), key escrow, multi-party admin thresholds.
11. **Build environment.** `mvn test` requires **Java 17** + **Maven 3.9+** (enforcer); `*.p12`,
    passwords, `keys/`, `audit/` not committed. `mvn test` result: **121 tests, 0 failures** at time
    of writing (rerun to confirm).

## Constitution compliance (summary)
Java 17 + Maven, modular `com.ecotwins.security.*`, no monolith; no extra third-party deps;
Ed25519 + AES-256-GCM + RSA-2048-OAEP-SHA-256 + PKCS12 as specified; glossary terms (Registered
Sender, Administrator, Signal Controller, Signal Command, Authentic, Signal, Demo Feed as
`DEMO_FEED`, Institutional Sender, Driver, Emergency Report, Sensor Reading, `MessageType`); fail
closed; **Authentic ≠ incident occurred**; signed Administrator decisions verified before effect;
Signal Commands only after verifying Administrator decision + controller signature; replay +
freshness; auditable + redacted; no hardcoded secrets; no private-key exposure; tests for
crypto/tamper/wrong-key/replay/freshness/authorization/lifecycle/audit-redaction/e2e; scope not
expanded into later phases.

