# EcoTwins Phase 08 — Integration, Dashboard & Evaluation

## Scope

Phase 08 integrates prior-phase outputs into one read-only dashboard, runs deterministic
end-to-end scenarios, exposes security/command verification, produces reproducible
baseline evaluation, and records a traceable, secret-free audit trail.

**Simulation honesty.** Everything is simulation-only. No real-world integration, no
physical sensors, no real dispatch, no real emergency-service integration. Simulated
traffic is labelled `SIMULATED`; estimates `SIMULATED_ESTIMATE`. Message authenticity is
shown separately from incident confirmation. Baseline results are not claims of real-world
field performance.

**Out of scope (not reimplemented).** Forecasting, emergency acceptance, prioritization,
routing, cryptography, signal control remain owned by Phases 02-07. Phase 08 only adapts
prior-phase public interfaces inside `com.ecotwins.demo.integration` and never reimplements
prior-phase algorithms or creates prior-phase entities.

## Prerequisites

- Java 17, Maven 3.9+, JUnit 5.10.x, Jackson Databind 2.17.x + `jackson-datatype-jsr310`
  2.17.x, JDK `com.sun.net.httpserver.HttpServer`. No Spring/Javalin/Spark/browser
  framework/database.
- `phase08/task`, `phase08/requirements.md`, root `plan.md`, `constitution.md`, `Glossary.md`.
- `specs/007-integration-dashboard-evaluation/spec.md`: **ABSENT in this repository** (the
  `specs/` directory is empty). Requirements are taken from `phase08/task`, this document,
  root `plan.md`, the constitution, and Phase 02-07 public interfaces.
- **Phase 02 implemented** (`com.ecotwins:ecotwins-security`, package `com.ecotwins.security`),
  integrated as a Maven module and dependency; never modified.
- **Phases 03, 04, 05, 06, 07 NOT implemented in this repository** (only `requirements.md` +
  task files; no `com.ecotwins.simulation`/`twin`/`forecast`/`control`/`emergency`/`rescue`
  sources). See **Known blockers** below.

## Build / run commands

```sh
mvn -q test                 # from repository root
mvn -q -DskipTests package  # from repository root
```

The root `pom.xml` is a **Maven reactor parent** (`packaging pom`, `com.ecotwins:ecotwins-parent`)
with modules `phase02` + `phase08`; root `mvn test` / `mvn -q test` is the build entry point.
**Phase 02** (`phase02/`, `com.ecotwins:ecotwins-security`, `com.ecotwins.security`) is preserved
and **not modified**; **Phase 08** (`phase08/`, `com.ecotwins:ecotwins-phase08`, `com.ecotwins.demo`)
is its own module `phase08/pom.xml` and depends on `ecotwins-security`. Phase 08 sources:
`phase08/src/main/java/com/ecotwins/demo/` (packages `config,error,model,source,snapshot,scenario,
security,evaluation,audit,view,integration,web`); tests: `phase08/src/test/java/com/ecotwins/demo/`.
Phase 08 dashboard static page: `phase08/Front-end/integration/ecotwins-dashboard.html`
(+ `ecotwins-dashboard.js`, served at `/`); Phase 08 task list `phase08/task`; this document
`phase08/docs/integration-dashboard-evaluation.md`. No duplicated source trees.

Demo server launch (after packaging; in PowerShell, classpath = built classes + dependencies):

```powershell
mvn -q dependency:build-classpath "-Dmdep.outputFile=cp.txt"
$deps = Get-Content cp.txt -Raw
java -cp "phase08/target/classes;phase02/target/classes;$deps" com.ecotwins.demo.web.DemoServerLauncher
# dashboard at http://localhost:8091/
# static assets resolved from phase08/Front-end/integration (or Front-end/integration) relative to working directory
```

`DemoServerLauncher` wires `DemoConfiguration`, `StandardScenarioCatalog`, in-memory stores,
prior-phase adapters, `PriorPhaseScenarioActionAdapter`, `DemoFixtureFactory`, and
`DemoHttpServer` on `DemoDefaults.HTTP_PORT` (8091).

## Architecture

- **model**: immutable view records + `ViewAvailability` + scenario model.
- **source**: read-only source ports + in-memory sources.
- **snapshot**: `IntegrationViewService` (per-source failure isolation, staleness, warnings).
- **scenario**: `ScenarioRunService`, `EndToEndScenarioService`, `ScenarioFacade`,
  `ScenarioCatalog`, `StandardScenarioCatalog`, `ScenarioActionPort`, `SourceFailureHandler`.
- **view**: builders + `TrafficDashboardService`, `EmergencyDashboardService`,
  `IntegrationViewJsonCodec`.
- **security**: `SensitiveFieldGuard`, `SecurityEventSanitizer`, `SecurityDashboardService`.
- **evaluation**: `EvaluationMetricCalculator`, `BaselineComparisonBuilder`, `EvaluationService`,
  `EvaluationFacade`, `EvaluationReportJsonCodec`, `EvaluationReportStore`.
- **audit**: `IntegrationAuditService`, append-only `IntegrationAuditPort`, mappers,
  `RunTraceService`, `AuditTraceJsonCodec`, `AuditIdGenerator`.
- **integration**: adapters over prior-phase public interfaces; Phase 08 core never imports
  prior packages.
- **web**: `DemoHttpServer`, `DemoApiHandler`, `DemoServerLauncher`.

**Time.** Simulated domain time `LocalDateTime`; real security/audit time `Instant`.
`LocalDateTime.now()` / `Instant.now()` are NEVER called in domain, view, or evaluation
services; callers pass both.

## Scenario list (standard catalog)

`SCN-NORMAL`, `SCN-CONGESTED`, `SCN-EMERGENCY`, `SCN-SECURITY`, `SCN-EVALUATION`
(default `DemoDefaults.DEFAULT_SCENARIO_ID`). Stage order:
SETUP -> TRAFFIC -> EMISSIONS -> FORECAST -> TRAFFIC_CONTROL -> [EMERGENCY -> RESCUE] ->
EVALUATION. Event type -> stage mapping per `phase08/task`. Run id `RUN-<scenarioId>-<UUID>`;
evaluation id `EVAL-<runId>-<sequence>`; audit id `AUD-<runId>-<six-digit-sequence>`.
Baseline `DemoDefaults.BASELINE_PLAN_ID = BASELINE-FIXED-TIME`.

## HTTP endpoints (read-only GET; mutations only via POST)

- `GET /` static `phase08/Front-end/integration/ecotwins-dashboard.html` (+ `/ecotwins-dashboard.js`)
- `GET /api/demo/scenarios`
- `GET /api/demo/runs/{runId}`
- `GET /api/demo/runs/{runId}/view`
- `GET /api/demo/runs/{runId}/evaluation`
- `GET /api/demo/runs/{runId}/audit`
- `POST /api/demo/scenarios/{scenarioId}/start`
- `POST /api/demo/runs/{runId}/pause`
- `POST /api/demo/runs/{runId}/resume`
- `POST /api/demo/runs/{runId}/step`
- `POST /api/demo/runs/{runId}/abort`
- `POST /api/demo/runs/{runId}/reset`

GET routes never mutate domain state. Unknown paths -> 404; invalid transitions -> 4xx.
POST bodies may carry `simulatedNow` (LocalDateTime ISO-8601), `realNow` (Instant ISO-8601),
`reason`. Simulated/real time are caller-supplied; the server never reads a wall clock for
domain time. Jackson `JavaTimeModule`, `WRITE_DATES_AS_TIMESTAMPS=false`, ISO-8601.

## Evaluation metric definitions

Six keys (exact names, units, directions); missing metrics `UNAVAILABLE`, never zero-filled;
epsilon `1e-9`; deltas = scenario - baseline; improvement strictly beyond epsilon:

| key | display | unit | direction |
|-----|---------|------|-----------|
| `average_speed_kph` | Average Speed | km/h | HIGHER_IS_BETTER |
| `congestion_severity` | Congestion Severity | index | LOWER_IS_BETTER |
| `idle_co2_grams` | Idle CO2 | g | LOWER_IS_BETTER |
| `rescue_time_seconds` | Rescue Time | s | LOWER_IS_BETTER |
| `resolved_emergencies` | Resolved Emergencies | count | HIGHER_IS_BETTER |
| `signal_delay_seconds` | Signal Delay | s | LOWER_IS_BETTER |

Conclusions: `IMPROVED`, `NO_IMPROVEMENT`, `REGRESSION`, `MIXED`, `UNAVAILABLE`.
Only `COMPLETED`/`INCOMPLETE` runs; time range `from < to`, max `EVALUATION_MAX_DURATION`
(24h); simulation-labelled; reproducible (identical inputs -> identical metrics within
documented rounding); never invents metrics. Rescue Time only once arrived/resolved.

**Baseline caveats.** Baseline = fixed-timing plan without ambulance priority. Baseline
metrics come from `BaselineMetricSource`; unsupported baselines -> `Optional.empty()` ->
`UNAVAILABLE`. `PriorPhaseBaselineMetricAdapter` (T127) cannot map Phase 05 baseline
comparisons because Phase 05 is not implemented.

## Security / redaction

Never expose, in views, audit, evaluation, or JSON: `description`, `payload`, `privateKey`,
`signature`, `ciphertext`, `secret`, `credential`, `wrappedKey`, `iv`, sensitive report
descriptions, keys, ciphertext, wrapped keys, IVs. `SensitiveFieldGuard` rejects/removes;
`SecurityEventSanitizer` normalizes reasons; no sensitive content in audit. Sender
authenticity != incident confirmation. Rejected commands never display applied success and
signal state is unchanged.

## Known blockers (prior-phase absence rule)

Phases 03-07 are **not implemented** in this repository. Integration adapters that require
their public interfaces are **blocked**; no unverified data is marked verified, no routes
fabricated, no prior-phase workflow bypassed. Core Phase 08 work and Phase 02 integration
are complete. Blocked tasks (deferred):

- **T084** `TwinViewAdapter` via `com.ecotwins.twin.TwinFacade` - Phase 04 absent.
- **T085** `ForecastViewAdapter` via `com.ecotwins.forecast.ForecastFacade` - Phase 05 absent.
- **T086** `ControlViewAdapter` via `com.ecotwins.control.TrafficControlFacade` - Phase 05 absent.
- **T077** `TwinViewAdapterTest` - blocked with T084.
- **T078** `ForecastControlViewAdapterTest` - blocked with T085/T086.
- **T106** `EmergencyViewAdapter` via `com.ecotwins.emergency.EmergencyFacade` + `ReportStore` - Phase 06 absent.
- **T107** `RescueViewAdapter` via `com.ecotwins.rescue.RescueCoordinator` - Phase 07 absent.
- **T100** `EmergencyRescueViewAdapterTest` - blocked with T106/T107.
- **T112** `RescueViewAdapterTest` - blocked with T107.
- **T127** `PriorPhaseBaselineMetricAdapter` via Phase 05 `TrafficControlFacade` baseline comparisons - Phase 05 absent.
- **T143** `Phase05SecurityEventAdapter` (`com.ecotwins.control.ControlAuditEvent`) - Phase 05 absent.
- **T144** `Phase06SecurityEventAdapter` + `Phase07SecurityEventAdapter` - Phases 06/07 absent.
- **T139** (Phase 05/06/07 audit-record mapping portion) - blocked; Phase 02 portion implemented (T142).

`PriorPhaseScenarioActionAdapter` (T185) is implemented and tested; its per-event dispatch
targets (Phase 03-07 facades) are injected. In `DemoServerLauncher`, Phase 03-07 facades are
not wired (those phases are absent), so dispatched events surface `ScenarioException`
("missing prior-phase action") rather than fabricated success. `PriorPhaseScenarioMetricAdapter`
(T128) derives metrics from Phase-08 source ports (omitting unsupported metrics).
`DemoFixtureFactory` (T187) builds Phase-02 admin-decision/signal-command/protected-envelope
fixtures through Phase-02 public APIs with in-memory test keys, plus Phase-08 own fixtures;
Phase-03/04/05/07 fixture types cannot be produced through absent prior-phase APIs.

**Validation environment blockers.** This environment has **no Maven binary** (`mvn` not on
PATH; no Maven wrapper in the repository; no Maven distribution in the local `.m2`; no Maven
core jar) and **no Java 17 JDK** (a JDK **25** at
`C:\Users\NUMBER 1\.gradle\jdks\eclipse_adoptium-25-amd64-windows.2` is available; **Git** is
present, branch `my-work`). Tools were NOT installed silently. Exact `mvn -q test` /
`mvn -q -DskipTests package` **cannot run here** (no Maven); they remain **blocked**, not passed.
**Verified manual result in this session:** `javac --release 17` compilation of **Phase 02 +
Phase 08** (separate modules; Phase 02 unmodified) succeeded on JDK 25, and a **JUnit Platform
launcher** run reported **Phase 08 176/176** + **Phase 02 121/121** (297 total, 0 failures),
using **locally cached Jackson 2.18.6** (`jackson-databind`/`jackson-core`/`jackson-annotations`/
`jackson-datatype-jsr310`, all 2.18.6; the `phase08` pom pins Jackson 2.17.2 for a real Maven
build; Maven would resolve its own classpath). No `LocalDateTime.now()`/`Instant.now()` in
Phase 08. `specs/007.../spec.md` + `tasks.md` absent.

## Traceability review (T189)

Source `specs/007-integration-dashboard-evaluation/spec.md` is **absent**; FR-001..FR-065 and
SC-001..SC-020 requirement *texts* cannot be verified against it. Mapping below is to
`phase08/task` task IDs and tests. Unavailable coverage is listed explicitly.

### Functional requirements FR-001..FR-065

Requirement text is unavailable (spec.md absent). Requirement IDs are mapped to task ranges;
no requirement is claimed verified against missing source text. Blocked sub-coverage is
noted. Every FR ID FR-001..FR-065 appears below.

| Requirement | Tasks | Coverage |
|---|---|---|
| FR-001 | T001-T014 | model; text unverified |
| FR-002 | T001-T014 | model; text unverified |
| FR-003 | T001-T014 | model; text unverified |
| FR-004 | T001-T014 | model; text unverified |
| FR-005 | T001-T014 | model; text unverified |
| FR-006 | T015-T036 | views/sources; text unverified |
| FR-007 | T015-T036 | views/sources; text unverified |
| FR-008 | T015-T036 | views/sources; text unverified |
| FR-009 | T015-T036 | views/sources; text unverified |
| FR-010 | T015-T036 | views/sources; text unverified |
| FR-011 | T015-T036 | views/sources; text unverified |
| FR-012 | T015-T036 | views/sources; text unverified |
| FR-013 | T015-T036 | views/sources; text unverified |
| FR-014 | T015-T036 | views/sources; text unverified |
| FR-015 | T015-T036 | views/sources; text unverified |
| FR-016 | T038-T062 | snapshot+scenario; text unverified |
| FR-017 | T038-T062 | snapshot+scenario; text unverified |
| FR-018 | T038-T062 | snapshot+scenario; text unverified |
| FR-019 | T038-T062 | snapshot+scenario; text unverified |
| FR-020 | T038-T062 | snapshot+scenario; text unverified |
| FR-021 | T038-T062 | snapshot+scenario; text unverified |
| FR-022 | T038-T062 | snapshot+scenario; text unverified |
| FR-023 | T038-T062 | snapshot+scenario; text unverified |
| FR-024 | T038-T062 | snapshot+scenario; text unverified |
| FR-025 | T038-T062 | snapshot+scenario; text unverified |
| FR-026 | T071-T093 | traffic; text unverified |
| FR-027 | T071-T093 | traffic; text unverified |
| FR-028 | T071-T093 | traffic; text unverified |
| FR-029 | T071-T093 | traffic; text unverified |
| FR-030 | T071-T093 | traffic; text unverified |
| FR-031 | T071-T093 | traffic; text unverified |
| FR-032 | T071-T093 | traffic; text unverified |
| FR-033 | T071-T093 | traffic; text unverified |
| FR-034 | T071-T093 | traffic; text unverified |
| FR-035 | T071-T093 | traffic; text unverified |
| FR-036 | T080-T083 | emissions/forecast; text unverified |
| FR-037 | T080-T083 | emissions/forecast; text unverified |
| FR-038 | T080-T083 | emissions/forecast; text unverified |
| FR-039 | T080-T083 | emissions/forecast; text unverified |
| FR-040 | T080-T083 | emissions/forecast; text unverified |
| FR-041 | T080-T083 | emissions/forecast; text unverified |
| FR-042 | T080-T083 | emissions/forecast; text unverified |
| FR-043 | T080-T083 | emissions/forecast; text unverified |
| FR-044 | T080-T083 | emissions/forecast; text unverified |
| FR-045 | T080-T083 | emissions/forecast; text unverified |
| FR-046 | T079-T093 | control; text unverified; Phase05 adapter T086 blocked |
| FR-047 | T079-T093 | control; text unverified |
| FR-048 | T079-T093 | control; text unverified |
| FR-049 | T079-T093 | control; text unverified |
| FR-050 | T079-T093 | control; text unverified |
| FR-051 | T079-T093 | control; text unverified |
| FR-052 | T079-T093 | control; text unverified |
| FR-053 | T079-T093 | control; text unverified |
| FR-054 | T079-T093 | control; text unverified |
| FR-055 | T079-T093 | control; text unverified |
| FR-056 | T094-T113 | emergency; text unverified; Phase06 adapter T106 blocked |
| FR-057 | T094-T113 | emergency; text unverified |
| FR-058 | T094-T113 | emergency; text unverified |
| FR-059 | T094-T113 | emergency; text unverified |
| FR-060 | T094-T113 | emergency/rescue; text unverified; Phase07 adapter T107 blocked |
| FR-061 | T094-T113 | emergency/rescue; text unverified |
| FR-062 | T094-T113 | emergency/rescue; text unverified |
| FR-063 | T094-T113 | emergency/rescue; text unverified |
| FR-064 | T114-T133 | evaluation; text unverified; baseline T127 blocked |
| FR-065 | T134-T169 | security+audit; text unverified; Phase05/06/07 security adapters blocked |

### Success criteria SC-001..SC-020

Requirement text is unavailable (spec.md absent); not verified against missing source.
Criteria map to phase08 task tests (T041-T194) and are honest about UNAVAILABLE/blocked
coverage. Every SC ID SC-001..SC-020 appears below.

| Criterion | Tasks | Coverage |
|---|---|---|
| SC-001 | T045,T178 | integrated snapshot; text unverified |
| SC-002 | T053,T054,T183 | scenario completion/incomplete; text unverified |
| SC-003 | T050,T155,T183 | reset preserves audit; text unverified |
| SC-004 | T071-T076 | traffic view honesty; text unverified |
| SC-005 | T072,T081 | emissions labels; text unverified |
| SC-006 | T073,T074 | forecast + predicted-event separation; text unverified |
| SC-007 | T075,T092 | proposal + command integrity; text unverified; Phase05 blocked |
| SC-008 | T094-T099 | emergency view; text unverified; Phase06 blocked |
| SC-009 | T095,T101 | urgency order; text unverified; Phase07 blocked |
| SC-010 | T096-T098 | rescue route/time; text unverified; Phase07 blocked |
| SC-011 | T098,T105 | unreachable honesty; text unverified |
| SC-012 | T099,T113,T180 | redaction; text unverified |
| SC-013 | T114-T120 | metric correctness; text unverified |
| SC-014 | T116,T184 | missing metric UNAVAILABLE; text unverified |
| SC-015 | T117,T156,T169 | reproducibility; text unverified |
| SC-016 | T119,T124 | report completeness; text unverified |
| SC-017 | T134-T137 | security rejection visibility; text unverified |
| SC-018 | T138,T150 | authenticity != incident; text unverified |
| SC-019 | T151-T168 | audit traceability; text unverified |
| SC-020 | T179,T180,T182-T184 | performance + hardening; text unverified |

## Validation results (T190, T191, T194)

- **T190 `mvn -q test`** (from repository root; root `mvn test` is the entry point): BLOCKED - no
  Maven binary in this environment (see blockers); **not** claimed passed. Manual verification
  instead: JDK 25 `javac --release 17` clean compile of Phase 02 + Phase 08 (separate modules;
  Phase 02 unmodified) + JUnit Platform launcher — Phase 08 suite **176/176** + Phase 02 suite
  **121/121** (297 total, 0 failures), locally cached **Jackson 2.18.6**; exact `mvn` output could
  not be captured here. No assertions weakened; Phase 08 restructured as its own `phase08` Maven
  module under a `pom`-packaged reactor parent.
- **T191 `mvn -q -DskipTests package`**: BLOCKED - no Maven binary; **not** claimed passed.
  Compilation verified via `javac --release 17`. Prior-phase imports confined to
  `com.ecotwins.demo.integration` + `web` (`ScopeBoundaryTest` T181 + manual scan).
- **T192 spec review**: no `specs/007...spec.md`; no out-of-scope real-world integration; no
  fabricated metrics/routes; no sensitive-data exposure. `ScopeBoundaryTest` + redaction suite.
- **T193 checklist format**: `phase08/task` checkbox + sequential ID + `[P]`/`[USn]` + exact
  path verified; `specs/007...tasks.md` absent (checklist source is `phase08/task`).
- **T194 final validation**: results + blockers recorded above.


