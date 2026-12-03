# Feature Specification: Cryptography & Registered Sender Management

**Feature ID:** 001-crypto-sender-management  
**Roadmap phase:** Phase 02  
**Status:** Canonical Phase 02 specification, reconstructed from the project artifacts listed below

## Specification provenance

The task checklist referenced a feature specification at this path, but the file was absent from the repository. This specification consolidates the Phase 02 scope in the EcoTwins project overview, the Constitution, the Glossary, the Phase 02 checklist, and its acceptance tests. It formalizes the requirements those artifacts describe; it does not claim to reproduce missing original wording. The requirements and success criteria below are the canonical traceability target for this feature.

Implementation-level algorithm and storage choices are recorded in plan.md and docs/security-layer.md.

## Problem statement

EcoTwins needs a reusable trust boundary for messages and commands exchanged by registered senders in its software-only demonstration. The system must identify senders, protect sensitive message contents, reject forged, altered, stale, and replayed inputs, authenticate Administrator decisions, and let a Signal apply only commands authorized by a verified decision. Security verification establishes origin and integrity; it does not prove that a reported incident actually occurred.

## User stories

### US1 — Register and authenticate senders

As a system operator, I need each sender to be registered with an identity and role so that the system accepts messages only from authorized senders.

**Acceptance scenarios**

- Given an unregistered sender, when its message is presented, then the system rejects it without accepting its contents.
- Given a registered active sender with a valid signature, when an unaltered message is presented, then the system accepts it and identifies the authenticated sender.
- Given a duplicate identity, invalid role, suspended sender, revoked sender, unknown key, or altered message, then registration or authentication is rejected and an audit outcome is recorded.

### US2 — Protect sensitive message exchange

As a sender or recipient, I need Emergency Reports and Sensor Readings protected in transit so that only the intended recipient can recover their contents and any alteration is detected.

**Acceptance scenarios**

- Given an active registered sender and recipient, when either supported message type is protected and verified, then the recipient recovers the original payload.
- Given a wrong recipient or changed payload, metadata, message type, or protected envelope, then verification fails and no payload is accepted.
- The security layer treats message type and sender/recipient identity as authenticated message context.

### US3 — Reject stale and replayed messages

As a system operator, I need message freshness and one-time-use checks so that old or duplicated valid messages cannot be accepted again.

**Acceptance scenarios**

- Given a fresh message with a new nonce, then it may be accepted once.
- Given a stale, future-dated, or previously accepted sender/nonce pair, then the system rejects it.
- Given concurrent duplicate submissions or a full replay store, then at most one duplicate succeeds and capacity exhaustion fails closed.

### US4 — Authenticate Administrator decisions

As an Administrator, I need decisions signed and auditable so that downstream components can verify who approved an action and whether the decision was altered or replayed.

**Acceptance scenarios**

- Given a valid decision signed by an active Administrator, then the verifier accepts it and records an audit outcome.
- Given a non-Administrator signer, invalid signature, altered decision, missing timestamp/nonce, stale decision, or replay, then verification fails and no effect is applied.
- Audit records identify actor, subject, and outcome without storing sensitive plaintext.

### US5 — Apply only verified Signal Commands

As a Signal Controller, I need commands bound to a verified Administrator decision so that a Signal changes only after authorization and signature checks succeed.

**Acceptance scenarios**

- Given a verified Administrator decision and a valid command, then the controller can verify the command and update the modeled Signal state.
- Given a missing or invalid decision, invalid command signature, altered command, stale command, or replay, then the command is rejected and the Signal remains in its previous state.

### US6 — Manage credential lifecycle

As a system operator, I need to rotate, suspend, reactivate, and revoke credentials so that key changes and sender status changes take effect consistently.

**Acceptance scenarios**

- Given a sender whose keys are rotated, then new messages use the new active keys and old signing credentials are accepted only for messages timestamped no later than retirement and still within the freshness window.
- Given a suspended sender, its messages are rejected until valid reactivation.
- Given a revoked sender or credential, it is rejected immediately; revocation is terminal and reactivation never restores revoked credentials.
- Lifecycle changes are auditable.

## Functional requirements

### Registered senders and credentials

- **FR-001:** The system shall assign each Registered Sender a non-blank unique sender identity, category, status, registration time, and signing/encryption credential references.
- **FR-002:** The system shall recognize the sender categories Administrator, Demo Feed, Institutional Sender, Driver, and Signal Controller.
- **FR-003:** An authorized registration operation shall create the sender identity and its required signing and encryption credentials as one logical operation and record the outcome.
- **FR-004:** The registry shall reject duplicate sender identities and duplicate credential bindings and shall support lookup, listing, and status updates.
- **FR-005:** Message authentication shall require a registered sender, an acceptable sender status, a valid signature, and an active credential or an eligible retired signing credential.
- **FR-006:** Suspension shall reject sender activity; revocation shall reject it immediately and terminally; reactivation shall not restore revoked credentials.

### Key and credential management

- **FR-007:** The key-management boundary shall generate, find, check for, and delete signing and encryption credentials by key identity; unknown lookups shall return no key.
- **FR-008:** Persistent key storage shall protect private key material at rest and shall not expose it through public service interfaces.
- **FR-009:** Security identifiers and random values shall be generated using a cryptographically secure source of randomness.
- **FR-010:** Each credential record shall identify its owner, purpose, status, creation time, and applicable retirement/revocation time.
- **FR-011:** Rotation shall activate replacement credentials and retire previous credentials. Revoked credentials shall never be accepted; retired signing credentials may verify only messages timestamped at or before retirement and within the freshness window.

### Message protection and authenticity

- **FR-012:** The system shall protect message payload confidentiality for the intended recipient and reject decryption by an unauthorized recipient.
- **FR-013:** The message boundary shall distinguish Emergency Reports, Sensor Readings, Administrator Decisions, and Signal Commands, and shall authenticate the declared type.
- **FR-014:** The system shall detect altered payloads or protected-message metadata and reject the message before accepting its contents.
- **FR-015:** The system shall sign a deterministic representation of the message context so that sender, recipient, type, timestamp, nonce, and protected content cannot be changed without detection.
- **FR-016:** Successful message verification shall return the identity of the authenticated Registered Sender; an unknown sender or invalid signature shall be rejected.
- **FR-017:** A successful authenticity check shall be described only as evidence of registered origin, integrity, and applicable freshness/replay checks. It shall not be treated as proof that an incident occurred or that a sender's claim is factually true.

### Freshness and replay protection

- **FR-018:** Protected messages, Administrator Decisions, and Signal Commands shall carry a timestamp in UTC.
- **FR-019:** The system shall enforce a configurable freshness window and reject stale and future-dated inputs.
- **FR-020:** Each replay-protected operation shall carry a nonce bound to its authenticated contents.
- **FR-021:** The system shall accept a sender/nonce pair at most once within the freshness period, including when a replay changes other message contents.
- **FR-022:** Replay state shall be bounded and safe under concurrent requests; expired entries shall be eligible for cleanup, and capacity exhaustion shall fail closed.

### Administrator decisions, Signal Commands, and audit

- **FR-023:** An Administrator Decision shall identify its decision, active Administrator, subject, decision type, attributes, timestamp, nonce, and signature.
- **FR-024:** A decision shall be accepted only when its signer is an active Administrator and its signature, freshness, and replay checks succeed.
- **FR-025:** Accepted and rejected decisions shall produce auditable outcomes; rejected decisions shall have no downstream effect.
- **FR-026:** A Signal Controller shall issue a Signal Command only when the authorizing Administrator Decision is verified.
- **FR-027:** A Signal Command shall authenticate its signal identity, command type, parameters, authorizing decision, timestamp, nonce, and controller identity.
- **FR-028:** A Signal shall change state only after command verification succeeds and shall retain its prior state after rejection.
- **FR-029:** Authentication, authorization, integrity, configuration, and replay uncertainty shall fail closed; rejected inputs shall not trigger protected actions.
- **FR-030:** Audit records shall include event identity/time, actor, subject, outcome, and safe details while excluding plaintext sensitive payloads, passwords, and private key material.

### Configuration and reusable boundary

- **FR-031:** The feature shall expose a reusable trust-service boundary that wires sender registration, key management, message protection/verification, replay checks, Administrator Decisions, Signal Commands, and audit operations.
- **FR-032:** Authenticated representations shall be deterministic and preserve field boundaries so different field sequences cannot produce an ambiguous signing input.
- **FR-033:** Security configuration shall provide documented defaults and reject invalid freshness, storage, password-source, or replay-capacity settings before the service performs protected operations.

## Success criteria

- **SC-001:** Registering one sender creates one identity with its required credentials; duplicate identities and credential bindings are consistently rejected.
- **SC-002:** A valid active sender is authenticated, while unregistered, suspended, revoked, or incorrectly signed messages are rejected.
- **SC-003:** Emergency Report and Sensor Reading payloads round-trip only for the intended recipient; wrong-recipient access fails.
- **SC-004:** Any tested alteration to a payload, type, identity, timestamp, nonce, or protected envelope is rejected before acceptance.
- **SC-005:** Fresh inputs are accepted; stale and future-dated inputs are rejected according to the configured boundary.
- **SC-006:** A sender/nonce pair is accepted no more than once, including concurrent duplicate submissions; bounded-state exhaustion rejects safely.
- **SC-007:** Only valid active Administrator Decisions are accepted and audited; invalid decisions have no effect and no sensitive plaintext is written to audit.
- **SC-008:** Only commands authorized by a verified Administrator Decision change Signal state; every rejected command leaves the previous state unchanged.
- **SC-009:** Rotation, suspension, reactivation, and revocation produce consistent credential behavior and auditable lifecycle outcomes.
- **SC-010:** A complete demonstration flow can register senders, protect and verify messages, reject tampering and replay, verify a decision and Signal Command, exercise credential lifecycle, and confirm audit outcomes.
- **SC-011:** In the documented local test environment, at least 95 of 100 protected-message verifications complete within 250 ms.

## Assumptions and dependencies

- EcoTwins is a software-only demonstration. Traffic and sender activity are simulated; no physical sensor, camera, dispatch, or traffic-controller integration is part of this feature.
- A trusted registration authority provisions identities and credentials before a sender participates.
- The Glossary governs role names and domain meanings.
- Phase 2 supplies a trust layer for later phases; those phases integrate it through the reusable boundary.
- Cryptographic algorithms, Java packages, key-store format, and concrete storage choices are implementation decisions documented in plan.md and the feature task list.

## Out of scope

This feature does not implement emergency acceptance, Driver-report Administrator confirmation, proposal generation, traffic simulation, forecasting, rescue routing, dashboards, real-world dispatch, physical Signals, distributed revocation, or multi-node replay persistence. Authenticity does not establish the truth of an incident report.

## Traceability

| Requirement group | Task checklist coverage |
|---|---|
| FR-001–FR-006: sender identity, categories, registration, status | T006–T010, T026–T033, T060, T063–T065 |
| FR-007–FR-011: key management and credential lifecycle | T011, T019–T021, T031, T059–T065 |
| FR-012–FR-017: message confidentiality, integrity, signatures, authenticity limits | T014–T016, T022–T023, T030–T038 |
| FR-018–FR-022: timestamp, freshness, nonce, replay, bounded state | T039–T044 |
| FR-023–FR-025: Administrator Decisions and audit | T045–T050 |
| FR-026–FR-028: Signal Command authorization and safe state | T051–T058 |
| FR-029–FR-030: fail-closed behavior and audit redaction | T005, T012, T017–T018, T033, T038, T050, T070 |
| FR-031–FR-033: trust facade, deterministic input, configuration | T004, T014, T066–T067 |
| SC-001–SC-010: scenario and lifecycle criteria | T026–T068 |
| SC-011: verification performance | T069 |

