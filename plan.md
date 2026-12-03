    # EcoTwins — Project Overview

## Executive SummaryE

**EcoTwins** is a software-only smart digital twin and emergency-management system focused on the road corridor in front of Delta University. It combines simulated real-time traffic monitoring, congestion forecasting, carbon-emission tracking, emergency-report handling, rescue prioritization and routing, and a cryptographic security layer.

The system models road geometry using real Google Earth coordinates, while traffic conditions are simulated through a Demo Feed instead of physical sensors or cameras. The project aims to demonstrate how traffic intelligence and emergency response can work together: monitor congestion, forecast road events, estimate idle emissions, prioritize accepted emergencies, route ambulances around blocked or incident-affected road segments, and protect communications and dispatch commands against forgery, modification, and replay.

EcoTwins is designed as a modular Java application emphasizing algorithms, data structures, cryptographic operations, testability, and reproducible simulation. Reported improvements will be evaluated against a Baseline Signal Plan.

## Project Objectives

- Model a limited real-world road corridor using geographic coordinates and a Road Graph.
- Simulate traffic conditions and Sensor Readings through a cryptographically authenticated Demo Feed.
- Monitor congestion and forecast traffic events using a Historical Profile adjusted by recent readings.
- Estimate CO₂ attributed to vehicle idling using simulated vehicles, idle time, and assumed emission rates.
- Receive, authenticate, and accept Emergency Reports according to sender type and administrator-confirmation rules.
- Prioritize Active Emergencies and calculate Rescue Routes that avoid blocked or incident-affected segments.
- Protect messages, sensitive emergency information, sender identities, administrator decisions, and Signal Commands through a security layer.
- Evaluate the demo against the Baseline Signal Plan using measurable outcomes.

## Scope and Assumptions

- **Software-only demo:** No physical sensors, cameras, or real-world traffic feed are used in the initial version.
- **Real geometry, simulated traffic:** The road geometry is based on real Google Earth coordinates; the traffic volumes, vehicle activity, and readings are simulated.
- **Demo Feed:** The built-in simulation source is a Registered Sender. Its readings are encrypted and verified through the same pipeline intended for other senders.
- **Historical Profile:** Traffic patterns are assumed or hand-counted for representative periods and adjusted using recent simulated readings.
- **Limited corridor:** The modeled Road Graph covers the university gate area up to the nearest hospital, and no farther.
- **No real dispatch integration:** Emergency and ambulance activity is simulated for demonstration and evaluation.
- **Baseline evaluation:** Traffic-control improvements are compared with the Baseline Signal Plan; emergency outcomes are measured using clearly defined metrics and scenarios.

## Main System Components

### 1. Road Graph and Road Model
Represents junctions and road segments, including the university gate and nearest hospital, using real coordinates and derived road lengths. Signals are hypothetical and exist only within the simulation.

### 2. Demo Feed and Traffic Simulation
Generates simulated vehicle activity and Sensor Readings. The Demo Feed is treated as a Registered Sender and its messages are encrypted and authenticated before being accepted by the system.

### 3. Digital Twin and Traffic Monitoring
Maintains the modeled road state based on incoming Sensor Readings and supports congestion, traffic-density, speed, and idle-time monitoring.

### 4. Forecasting and Traffic Control
Uses Historical Profiles adjusted by recent Sensor Readings to identify Predicted Events and produce Proposals, such as alternative routes or signal timing. Proposals require Administrator approval before resulting Signal Commands are issued.

### 5. Carbon Emission Tracking
Calculates Idle Emissions using simulated vehicle classes, vehicle idle time, and assumed emission rates. Values are presented as simulation estimates, not measured emissions.

### 6. Emergency Management
Accepts Emergency Reports from Registered Senders. Authentic Institutional Sender reports can be accepted automatically; Driver reports require Administrator confirmation. Only accepted reports create Active Emergencies.

### 7. Prioritization and Rescue Routing
Orders simultaneous Active Emergencies by severity, then estimated arrival time, then waiting time. Calculates Rescue Routes with the lowest predicted travel time while avoiding blocked or incident-affected road segments. Active emergency ambulance movement takes precedence over other goals.

### 8. Cryptography and Trust Layer
Provides sender authentication, encryption, integrity checks, digital signatures, replay protection, key-management processes, and verification of Administrator decisions and Signal Commands. Authenticity does not by itself prove that a reported incident actually occurred.

### 9. Dashboard, Integration, and Evaluation
Provides the demonstration interface, integrated traffic and emergency views, security status visibility, scenario execution, audit information, and baseline comparisons.

## Development Phases

Each phase will be developed as a distinct Spec Kit feature/specification. A phase's requirements, plan, task list, implementation, and validation should be reviewed before moving on. Dependencies and cross-phase decisions must be documented.


### Phase 01 — Road Graph & System Foundation
**Goal:** Establish the project structure and core road-domain model.

**Scope:**
- Road Graph, junctions, and road segments
- University gate and nearest hospital
- Coordinate-based geometry and road distances
- Hypothetical Signals and Baseline Signal Plan
- Core domain entities, interfaces, and data structures

**Deliverable:** A tested foundational model of the selected corridor.

### Phase 02 — Cryptography & Registered Sender Management
**Goal:** Establish security and trust mechanisms used by all modules.

**Scope:**
- Registered Sender identities and registration rules
- Key-management design and implementation
- Message encryption and integrity verification
- Digital signatures and sender authentication
- Replay protection
- Protection of Emergency Reports and Sensor Readings
- Administrator decision authentication
- Signal Controller command-verification requirements

**Deliverable:** A reusable cryptographic and sender-trust layer with tests.

### Phase 03 — Demo Feed & Traffic Simulation
**Goal:** Produce repeatable simulated traffic and authenticated readings.

**Scope:**
- Demo Feed as a Registered Sender
- Simulated vehicles and vehicle classes
- Sensor Readings generation
- Historical Profile representation
- Vehicle speed, traffic density, and activity simulation
- Simulated speeding and collision/blockage behavior as defined by the project rules
- Encrypted and authenticated reading pipeline

**Deliverable:** A repeatable traffic simulation that feeds the system securely.

### Phase 04 — Digital Twin & Emission Monitoring
**Goal:** Update the modeled road state and track simulated traffic impact.

**Scope:**
- Digital Twin state updates from Sensor Readings
- Traffic and congestion monitoring
- Vehicle idle-time calculation
- Idle Emissions and CO₂ estimation by vehicle class
- Current and historical simulation metrics
- Monitoring views and visual representation

**Deliverable:** An updating road twin with congestion and idle-emission estimates.

### Phase 05 — Forecasting & Intelligent Traffic Control
**Goal:** Predict traffic conditions and propose controlled traffic improvements.

**Scope:**
- Historical Profile adjustment using recent readings
- Congestion and blockage forecasting
- Predicted Events
- Proposals for alternative routes or signal timing
- Administrator approval workflow
- Signed Signal Commands
- Signal Controller signature verification
- Comparison with the Baseline Signal Plan

**Deliverable:** A prediction and traffic-control workflow with authenticated commands and measurable evaluation.

### Phase 06 — Emergency Reporting & Authentication
**Goal:** Securely receive and process emergency reports.

**Scope:**
- Institutional Sender and Driver roles
- Emergency Report creation and transmission
- Encryption and authenticity verification
- Institutional report acceptance rules
- Driver report confirmation by the Administrator
- Emergency acceptance and state transitions
- Active Emergency creation only after acceptance

**Deliverable:** A secure emergency intake and acceptance workflow.

### Phase 07 — Emergency Prioritization & Rescue Routing
**Goal:** Coordinate simulated ambulance movement for accepted emergencies.

**Scope:**
- Urgency Order for simultaneous Active Emergencies
- Severity, estimated arrival time, and waiting-time ordering
- Rescue Route computation
- Avoidance of blocked or incident-affected road segments
- Automatic routing for Active Emergencies
- Rescue Time measurement
- Emergency resolution and state handling

**Deliverable:** A tested prioritization and rescue-routing engine.

### Phase 08 — Integration, Dashboard & Evaluation
**Goal:** Integrate the modules into a coherent demonstration and evaluate the system.

**Scope:**
- Integration of traffic, emissions, forecasting, emergency, routing, and cryptography modules
- Traffic and emergency dashboard views
- Authentication and command-verification visibility
- End-to-end simulation scenarios
- Testing, debugging, and integration validation
- Baseline comparisons and evaluation metrics
- Documentation and demonstration preparation

**Deliverable:** The integrated EcoTwins software-only demonstration.

## Spec Kit Workflow

The project will use Spec Kit's specification-driven workflow. The Constitution is project-wide and established once. Each phase then follows the feature workflow, using the installed Spec Kit commands and skills supported by the selected coding agent.

1. **Specify:** Write the feature requirements and acceptance criteria in `spec.md`.
2. **Clarify:** Resolve ambiguities and unanswered requirements before planning.
3. **Plan:** Record technical approach, architecture, data models, interfaces, dependencies, and decisions in `plan.md` and related artifacts.
4. **Checklist:** Review requirements for completeness and quality.
5. **Tasks:** Generate ordered, actionable implementation tasks and dependencies.
6. **Analyze:** Check for inconsistencies, missing requirements, and conflicts across artifacts.
7. **Implement:** Execute tasks in small, verifiable steps; add tests as appropriate.
8. **Converge:** Review implementation against the specification and resolve gaps.

The exact slash-command names and options should be confirmed against the installed Spec Kit version and coding-agent integration rather than assumed.


## Project-Wide Principles

- **Simulation honesty:** Clearly distinguish real road geometry from simulated traffic and estimated metrics.
- **Security first:** Authenticate and verify messages and commands at the appropriate boundaries.
- **Modular design:** Separate road modeling, traffic simulation, digital-twin state, forecasting, emissions, emergencies, routing, cryptography, and presentation.
- **Domain consistency:** Preserve the definitions and rules in `GLOSSARY.md`.
- **Emergency correctness:** A Predicted Event cannot create an Active Emergency. Only an accepted Emergency Report can.
- **Emergency priority:** Active Emergency ambulance movement takes precedence over other goals.
- **Command integrity:** Signal Commands must be verified; Administrator decisions must be authenticated and auditable.
- **Reproducibility:** Scenarios and simulation runs should be repeatable for testing and comparison.
- **Testability:** Algorithms, state transitions, and cryptographic behavior must have clear tests.
- **Measurable evaluation:** Compare traffic-control outcomes to the Baseline Signal Plan and report emergency metrics under defined scenarios.
- **Glossary compliance:** Use the terminology in `GLOSSARY.md`; avoid casually substituting terms with different meanings.

## Initial Repository Structure (Proposed)

```text
EcoTwins/
├── README.md
├── GLOSSARY.md
├── PROJECT_OVERVIEW.md
├── specs/                   # Feature specifications and phase artifacts
├── src/                      # Java application source
├── tests/                     # Automated tests
├── docs/                      # Architecture and project documentation
└── simulation/                 # Scenario and simulation configuration/data
```

This is a starting proposal, not a fixed implementation decision. Spec Kit planning may refine the repository structure.

## Definition of Progress

A phase is not considered complete simply because its code exists. Before proceeding, confirm that:
- The specification and acceptance criteria are approved.
- The plan and key technical decisions are documented.
- Tasks have been implemented or explicitly deferred with justification.
- Tests and acceptance checks pass for the phase's intended scope.
- The implementation is consistent with the Constitution and `GLOSSARY.md`.
- Any integration dependencies or unresolved risks are recorded.

## Project Source Documents

- `GLOSSARY.md` — authoritative domain terminology and rules.
- `0001-simulation-only-demo-feed.md` — establishes the simulation-only approach and Demo Feed in place of real sensors.

This overview summarizes the current direction. Detailed behavior and technical decisions will be established and validated in the relevant phase specifications.
