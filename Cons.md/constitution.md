# EcoTwins Constitution

**Version:** 0.1.0  
**Status:** Draft — pending project-team ratification  
**Created:** 2026-11-29  
**Last Amended:** 2026-11-29

## 1. Purpose and Authority

This Constitution defines the non-negotiable engineering, domain, security, simulation, and evaluation
principles for EcoTwins. It governs all feature specifications, plans, task lists, implementation,
tests, and documentation. If a feature artifact or implementation conflicts with this Constitution,
the conflict must be resolved before the feature is considered complete.

The project overview, `GLOSSARY.md`, and `0001-simulation-only-demo-feed.md` provide the
project context. The glossary is authoritative for domain terms and their meanings. Technical
choices not established by these documents must be justified and resolved through the relevant
Spec Kit feature planning process, not invented as fixed project requirements.

## 2. Core Principles

### I. Software-Only Simulation First

EcoTwins MUST be implementable and demonstrable without physical hardware. The initial release
MUST NOT depend on physical sensors, cameras, live traffic feeds, deployed traffic signals,
or real emergency-service integrations. Traffic conditions and Sensor Readings in the initial
release are simulated by the Demo Feed. The application MUST clearly distinguish simulated
activity and calculated estimates from real-world observations.

**Rationale:** Hardware is unavailable and the project is intended to demonstrate algorithms,
data structures, cryptographic operations, and system behavior in software.

### II. Real Road Geometry, Explicitly Bounded Scope

The Road Graph MUST represent the defined corridor in front of Delta University using real
Google Earth coordinates. Its scope extends from the university gate area to the nearest
hospital, and MUST NOT extend beyond that scope unless an approved specification changes it.
Road segments and their lengths MUST derive from the geographic geometry. Signals in the
simulation are hypothetical Signals placed at chosen junctions; they MUST NOT be presented as
existing real-world signal installations.

**Rationale:** The physical geometry anchors the model, while simulated traffic and controls
remain clearly identified as hypothetical.

### III. Replaceable Simulation Source and Stable Message Boundary

The Demo Feed MUST be implemented as a Registered Sender and its Sensor Readings MUST pass
through the same encryption, authenticity, integrity, and replay-verification pipeline required
of the corresponding message source. Traffic-source logic MUST be separated from downstream
message processing and Digital Twin behavior behind a defined interface or contract. Future
hardware-backed sources MAY be introduced later, but hardware integration is outside the
initial scope and MUST NOT require redesigning the downstream message pipeline.

**Rationale:** The system must work today without hardware while preserving a realistic
replacement path for future data sources.

### IV. Glossary and Domain-Rule Fidelity

All project artifacts and implementation MUST use the domain definitions in `GLOSSARY.md`
consistently. The glossary MUST be treated as the authoritative vocabulary. New or changed
domain terms and rules MUST be proposed explicitly, reviewed, and reflected in the glossary
before or alongside implementation. Avoid the glossary's listed alternative terms when naming
domain concepts in requirements, user interfaces, documentation, and code.

**Rationale:** Consistent terminology prevents different modules from assigning conflicting
meaning to the same event, report, command, or state.

### V. Separation of Traffic Intelligence and Emergency Domain

Traffic forecasting and emergency handling MUST remain distinct domain workflows connected through
explicit, testable interfaces. A Predicted Event MUST NOT create an Active Emergency. A
Predicted Event is limited to forecast congestion or road blockage. Speeding is a simulated
risk factor, not itself a Predicted Event; a simulated collision that blocks a road may produce
a blockage Predicted Event. An Active Emergency can be created only from an accepted Emergency
Report.

**Rationale:** Forecasting a traffic condition must not be confused with receiving and accepting
an emergency request.

### VI. Emergency Acceptance, Priority, and Routing Correctness

Emergency Report acceptance MUST follow sender-specific rules: Authentic Emergency Reports from
Institutional Senders are accepted automatically; Driver-originated reports require
Administrator confirmation before acceptance. Only accepted reports create Active Emergencies.
While an Active Emergency exists, ambulance movement takes precedence over other goals.
Simultaneous Active Emergencies MUST be ordered by severity first, estimated arrival time
second, and waiting time third. A Rescue Route MUST minimize predicted travel time while
avoiding blocked or incident-affected road segments, and it MUST be applied automatically for
an Active Emergency without an Administrator approval step. Rescue Time MUST be measured from
report acceptance until the ambulance reaches the incident point.

**Rationale:** Emergency state transitions and dispatch behavior must be deterministic,
consistent with the glossary, and covered by tests.

### VII. Cryptographic Protection and Verifiable Commands

Messages from unregistered senders MUST be rejected. A message is Authentic only when it is
signed by a Registered Sender, remains unaltered, and has not been replayed; authenticity
MUST NOT be treated as proof that the reported incident occurred. Sensitive Emergency Reports
MUST be protected in transit using the approved cryptographic design. Administrator decisions
MUST be signed and include a timestamp and one-time number, and MUST be verified before taking
effect. Signal Commands MUST be issued by the Signal Controller only after verifying the
associated signed Administrator decision, and a Signal MUST obey a Signal Command only if its
signature verifies. Cryptographic algorithm, key lifecycle, storage, and protocol details MUST
be selected and documented in the appropriate security-focused feature plan.

**Rationale:** Authentication, integrity, replay resistance, decision verification, and incident
confirmation are separate requirements and must not be conflated.

### VIII. Administrator Authority and Auditable Decisions

The Administrator is the decision-authorized role for confirming Driver Emergency Reports and
approving Proposals. Each Administrator decision MUST be authenticated with the Administrator's
key and MUST carry a timestamp and one-time number. Decisions MUST be verified before they
take effect. Implementation plans MUST provide a traceable record of security-relevant
decisions and command outcomes, with sensitive data protected.

**Rationale:** Elevated actions require demonstrable authorization and verifiable records.

### IX. Java, Modularity, and Maintainable Engineering

The core application MUST be implemented in Java, with modules separated by responsibility and
dependencies made explicit. Road Graph modeling, simulation source, message/security
processing, Digital Twin state, forecasting, emissions, emergency workflow, rescue routing,
Signal Control, and presentation MUST not be collapsed into one monolithic component.
Implementation details and supporting technologies MUST be selected during feature planning
and documented with their trade-offs. Code MUST favor clear interfaces, cohesive components,
and maintainable algorithms and data structures.

**Rationale:** The project is an implementation-focused software system intended to demonstrate
algorithmic, data-structure, and cryptographic work and remain extensible.

### X. Testing, Reproducibility, and Verification

Features MUST define testable acceptance criteria before implementation. Tests MUST cover
relevant normal, boundary, failure, and security cases. Simulation scenarios MUST be
repeatable so results can be reproduced and compared. Domain state transitions, routing
constraints, cryptographic verification, replay rejection, and command authorization MUST be
verified with automated tests where practical. A feature MUST NOT be declared complete merely
because code has been written; its acceptance criteria and applicable tests must be satisfied
or remaining gaps explicitly documented and approved.

**Rationale:** Reproducible, verifiable behavior is required for a trustworthy demonstration
and for comparing algorithms.

### XI. Honest Metrics and Baseline Evaluation

Traffic and emissions metrics MUST be labeled as simulation results or estimates. Idle Emissions
MUST be calculated from simulated vehicle idle time and the assumed emission rate for each
vehicle class. Reported traffic-control improvements MUST be compared against the Baseline
Signal Plan, which is the fixed-timing plan without ambulance priority. Evaluation scenarios,
assumptions, metrics, and calculation methods MUST be documented. The project MUST NOT claim
real-world impact or validated field performance based solely on simulated results.

**Rationale:** Results must be interpretable and honest about the assumptions and limits of
the software-only model.

### XII. Spec-Driven Development and Traceability

EcoTwins MUST use Spec Kit for specification-driven development. The Constitution is
project-wide. The roadmap phases organize delivery, but a phase MAY contain multiple
independently testable feature specifications. Each feature MUST define scope, requirements,
acceptance criteria, and relevant dependencies before implementation. Its plan MUST record
technical decisions, architecture, and risks; its tasks MUST be actionable and traceable to
requirements. Clarification, checklist review, and analysis steps MUST be used when needed to
resolve ambiguity, validate completeness, or detect conflicts. Implementation MUST be reviewed
against its specification during convergence. Work that is out of scope for the current
feature MUST NOT be silently added.

**Rationale:** Small, traceable feature specifications support incremental implementation and
prevent the AI agent from making broad, unreviewed assumptions.

## 3. Development and Quality Gates

Every feature MUST pass the following gates before it is considered complete:

1. **Specification gate:** Scope, user/system requirements, acceptance criteria, and exclusions
   are clear and reviewed.
2. **Planning gate:** Technical approach, interfaces, data models, dependencies, risks, and
   decisions are documented; unresolved choices are explicitly identified.
3. **Task gate:** Tasks are ordered, actionable, and traceable to requirements.
4. **Implementation gate:** Changes remain within the approved scope and follow the Constitution.
5. **Verification gate:** Relevant automated tests and acceptance checks pass; failures and
   limitations are reported.
6. **Convergence gate:** The implemented behavior is compared with the specification and
   remaining gaps are fixed, explicitly deferred, or accepted by the project team.

Security-sensitive features MUST receive explicit review for confidentiality, integrity,
authentication, replay handling, authorization, and failure behavior appropriate to their scope.

## 4. Spec Kit and Roadmap Governance

The eight project roadmap phases are planning groupings, not Spec Kit commands or mandatory
one-to-one specification boundaries. Each phase MAY be split into several feature specifications.
Feature specifications MUST be small enough to plan, implement, test, and converge reliably.

The project-wide Constitution is established before feature work and MUST be read during
subsequent feature workflows. The working feature workflow follows the commands and steps
supported by the installed Spec Kit version and coding-agent integration. At a minimum, use
Specify, Plan, Tasks, Implement, and Converge. Use Clarify, Checklist, and Analyze as quality
steps when the feature requires them, and follow the installed workflow's supported command
sequence.

## 5. Governance and Amendments

This Constitution is binding on project specifications, plans, tasks, implementation, tests,
and documentation. If a conflict is found, the affected work MUST be paused or corrected;
the conflict MUST be resolved by amending the feature artifacts or formally amending this
Constitution, not by silently ignoring a principle.

Amendments MUST be proposed with a rationale and reviewed by the project team. Versioning
uses semantic versioning for governance changes:

- **MAJOR:** A backward-incompatible change, removal, or redefinition of an existing
  principle.
- **MINOR:** Addition of a principle or material expansion of governance requirements.
- **PATCH:** Clarification, editorial correction, or non-semantic refinement.

Every amendment MUST update the version and last-amended date and include a concise impact
summary. Feature plans and reviews MUST include a Constitution Check documenting compliance
and any justified complexity or exception. Exceptions require explicit team approval and
must be recorded; they MUST NOT silently weaken security, simulation honesty, or emergency
domain rules.

## 6. Source Documents and Authority

- `GLOSSARY.md` — authoritative domain language and business rules.
- `0001-simulation-only-demo-feed.md` — authoritative statement of simulation-only scope and
  the replaceable Demo Feed boundary.
- `PROJECT_OVERVIEW.md` — project summary and roadmap; subordinate to this Constitution and
  the two source documents above where domain or scope conflicts arise.

If any source documents conflict, the conflict MUST be surfaced and resolved by the project
team. The Constitution MUST NOT silently override domain facts from the glossary or simulation
scope from the Demo Feed document.

## 7. Ratification

This Constitution is a proposed baseline and takes effect after project-team review and
ratification. Until ratified, the version and principles are a draft for review.

**Ratification date:** Pending approval.
