# EcoTwins

Simulation-only EcoTwins project. Single-root **Maven reactor**; build entry point is **`mvn test`**
(`mvn -q test` quiet; `mvn -q -DskipTests package` to package) **from repository root**.

## Module layout

```
pom.xml                     # reactor parent (com.ecotwins:ecotwins-parent, packaging pom)
  modules: phase02, phase08
phase02/                    # Phase 02 — com.ecotwins:ecotwins-security (com.ecotwins.security)
                            #   PRESERVED + UNMODIFIED; standalone module; not a child of any phase08 changes
phase08/                    # Phase 08 — com.ecotwins:ecotwins-phase08 (com.ecotwins.demo)
  pom.xml                   #   Phase 08 jar module; depends on com.ecotwins:ecotwins-security
  src/main/java/...         #   Phase 08 sources
  src/test/java/...         #   Phase 08 tests
  Front-end/integration/    #   read-only dashboard: ecotwins-dashboard.html + ecotwins-dashboard.js
  docs/integration-dashboard-evaluation.md  # Phase 08 validation record
  task                      #   authoritative Phase 08 checklist (T001-T194)
  requirements.md
phase03/ phase04/ phase05/ phase06/ phase07/   # NOT implemented (task files only); adapters stay blocked
specs/                      # empty; no specs/007 source in this repository
```

## Build & test

```sh
mvn test                    # from repository root (Java 17, Maven 3.9+); builds phase02 then phase08
mvn -q test                 # quiet
mvn -q -DskipTests package  # package jars without tests
```

Root `mvn test` is the entry point; **Phase 02 is not modified**. `phase02` can also be built
standalone (`cd phase02; mvn test`) as before.

## Phase 08 dashboard (read-only, simulation-only)

After `mvn -q -DskipTests package`:

```sh
java -cp "phase08/target/classes:phase02/target/classes:<deps>" com.ecotwins.demo.web.DemoServerLauncher
# http://localhost:8091/
```

Static assets resolve from `phase08/Front-end/integration` (or `Front-end/integration`).
See `phase08/docs/integration-dashboard-evaluation.md`.

## Scope & honesty

Phase 08 integrates prior-phase outputs and never reimplements prior-phase algorithms, never
creates prior-phase entities, never fabricates metrics/routes, and exposes no secrets. Prior-phase
adapters for **Phase 03-07 are blocked because those phases are not implemented** here; Phase 02
(`com.ecotwins.security`) integration is available. Everything is `SIMULATED`; estimates labelled;
`UNAVAILABLE` is shown honestly; authenticity != incident confirmation.

## Validation

Validation on Java 17 / Maven 3.9.16: `mvn -q test` passed **297/297 tests** (Phase 08 176,
Phase 02 121; 0 failures/errors/skips), and `mvn -q -DskipTests package` succeeded. The remaining
blocked tasks depend on absent Phase 03–07 public APIs; see `phase08/docs/integration-dashboard-evaluation.md`.
