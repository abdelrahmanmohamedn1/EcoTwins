# EcoTwins Phase 2 — Security Layer

This folder contains the Phase 2 registered-sender and cryptographic trust layer, its tests, requirements, task checklist, feature specification, implementation plan, and security notes.

## Build and test

Requires Java 17 and Maven 3.9 or newer. From this folder, run:

```powershell
mvn test
```

Set `ECOTWINS_KEYSTORE_PASSWORD` before using the file-backed PKCS12 key store. Never commit keystores, passwords, logs, or generated `target/` files.