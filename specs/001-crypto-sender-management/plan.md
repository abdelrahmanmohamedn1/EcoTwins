# Implementation Plan: Cryptography & Registered Sender Management

**Feature:** 001-crypto-sender-management  
**Roadmap phase:** Phase 02  
**Status:** Reconstructed execution plan for the implementation on my-work  
**Specification:** spec.md  
**Checklist:** phase02/task

## Scope

Implement only the reusable trust/security boundary required by the Phase 02 specification: registered sender identities and credentials, key lifecycle, protected messages, freshness and replay checks, authenticated Administrator Decisions, verified Signal Commands, audit records, tests, and usage documentation.

Emergency acceptance, Driver confirmation, traffic simulation, forecasting, routing, dashboards, and real-world dispatch belong to later phases.

## Architecture

The Java module is organized by security responsibility under com.ecotwins.security:

| Package | Responsibility |
|---|---|
| config | Validated security defaults and file/environment settings |
| domain | Immutable sender, credential, message, decision, and audit records |
| crypto | Secure randomness, canonical signing input, signatures, encryption |
| keys | KeyManager contract plus in-memory and persistent implementations |
| registry | Sender registry and authority for registration and lifecycle |
| messaging | Message signing, protection, authentication, and verification |
| replay | Freshness and bounded nonce replay checks |
| decision | Administrator decision signing and verification |
| signal | Command issuance/verification and safe modeled state |
| audit | Structured JSON Lines audit records with sensitive-data redaction |
| error | Typed fail-closed security exceptions |

TrustService is the public composition boundary. Higher phases should depend on it or explicit interfaces rather than key-store internals.

## Data and trust boundaries

- RegisteredSender owns an identity, category, status, registration/lifecycle timestamps, and references to signing/encryption credentials.
- CredentialRecord identifies owner, purpose, status, and lifecycle timestamps.
- ProtectedMessage authenticates sender, recipient, message type, timestamp, nonce, wrapped content key, IV, ciphertext, and signature.
- AdministratorDecision authenticates decision identity/type, Administrator, subject, attributes, timestamp, nonce, and signature.
- SignalCommand authenticates the signal, command type/parameters, authorizing decision, timestamp, nonce, and controller signature.
- AuditRecord contains event identity/time, actor, subject, outcome, and redacted safe details only.

Plaintext payloads, passwords, and private key material must not enter logs or public-facing records. A successful authenticity check does not prove the incident itself occurred.

## Security decisions

| Decision | Chosen behavior | Reason / limitation |
|---|---|---|
| Message confidentiality | Per-message content key and authenticated encryption; wrap the key for the intended recipient | Isolates recipients and detects ciphertext/tag modification |
| Message authenticity | Sign canonical protected-envelope fields; verify sender status and signature before decrypting | Prevents metadata substitution and avoids decrypting untrusted messages |
| Canonical representation | Length-prefixed fields with fixed byte order; include all security-relevant envelope fields | Stable signatures and unambiguous boundaries |
| Sender roles | Explicit category and status checks at the authority boundary | Prevents non-Administrators authorizing decisions and unregistered senders acting |
| Freshness/replay | UTC timestamp, configured freshness window, sender-scoped nonce, bounded thread-safe in-memory guard | Fail-closed single-process demo; not persistent or distributed across restarts |
| Key lifecycle | Active, retired, and revoked credentials; rotation retires old keys; revocation is terminal | Preserves verification of eligible pre-retirement messages while stopping revoked keys |
| Persistent key storage | Password-protected PKCS12 file; password supplied via configured environment-variable name | No hardcoded secret; the current JDK-only implementation stores encoded asymmetric material in protected PKCS12 secret-key entries and reconstructs key objects |
| Audit | Append-only JSON Lines records with redaction and no payload plaintext | Supports demo traceability; no cryptographic chaining, tamper-evidence, or automatic rotation |
| Signal state | Minimal signalId/mode/version state updated only after verified command | Safe Phase 02 contract; real timing-plan behavior is out of scope |

All cryptographic operations use standard Java cryptography APIs. The implementation uses Ed25519 for signatures, AES-256-GCM for payload encryption, and RSA-2048 OAEP-SHA-256 for content-key wrapping. Exact provider support is determined by the Java 17 runtime.

## Dependencies

- Java 17 and Maven 3.9 or newer.
- JUnit 5 for tests and Jackson Databind for audit serialization.
- No additional runtime cryptography library.
- The project Constitution and Glossary govern security, domain terminology, and later-phase integration.
- The task checklist supplies file-level implementation order and coverage.

## Verification approach

1. Run Maven tests from the repository root.
2. Cover normal, boundary, concurrency, tampering, wrong-key, replay, authorization, key-lifecycle, audit-redaction, and end-to-end cases.
3. Run the local performance criterion for 100 verifications and report its environment-specific result.
4. Compare implementation and documented limitations against spec.md; update task statuses only when each task is verified.

## Known limitations and follow-up

- Replay protection is in-memory and single-process; a distributed deployment requires a shared persistent replay store.
- PKCS12 storage is password-protected, but encoded asymmetric keys are kept as secret-key entries rather than certificate-backed PrivateKeyEntry records.
- Audit output is redacted but is not chained, signed, or rotated.
- No HSM/PKCS11, certificate revocation service, key escrow, network clock synchronization, or distributed revocation is included.
- The Signal model tracks only minimal simulated state; real signal timing semantics belong to a later phase.
- Emergency acceptance, Driver confirmation, and traffic/routing behavior are explicitly deferred.

