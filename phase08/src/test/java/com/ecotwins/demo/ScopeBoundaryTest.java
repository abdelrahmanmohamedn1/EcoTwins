package com.ecotwins.demo;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 08 must not reimplement forecasting, emergency acceptance, prioritization,
 * routing, or cryptography algorithms, and must not create prior-phase entities.
 * Prior-phase imports are confined to com.ecotwins.demo.integration and web wiring.
 */
class ScopeBoundaryTest {

    private static final Path SRC = resolveSourceRoot();

    /**
     * Locate {@code com/ecotwins/demo} sources whether tests run from the repository root
     * ({@code phase08/src/main/java}) or the Phase 08 module directory ({@code src/main/java}),
     * or from any module working directory under the reactor.
     */
    private static Path resolveSourceRoot() {
        String rel = "src/main/java/com/ecotwins/demo";
        String relPhase08 = "phase08/src/main/java/com/ecotwins/demo";
        List<Path> candidates = List.of(
                Path.of(rel),
                Path.of(relPhase08),
                Path.of("..").resolve(relPhase08),
                Path.of(".").resolve(relPhase08),
                Path.of(System.getProperty("user.dir")).resolve(rel),
                Path.of(System.getProperty("user.dir")).resolve(relPhase08));
        for (Path c : candidates) {
            if (Files.exists(c)) {
                return c;
            }
        }
        return Path.of(relPhase08); // fall back; test will fail loudly if truly absent
    }

    @Test
    void priorPhaseImportsConfinedToIntegrationAndWeb() throws Exception {
        List<String> priorPackages = List.of("com.ecotwins.simulation", "com.ecotwins.twin", "com.ecotwins.forecast",
                "com.ecotwins.control", "com.ecotwins.emergency", "com.ecotwins.rescue");
        try (Stream<Path> files = walk(SRC)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String content = Files.readString(p);
                String rel = SRC.relativize(p).toString().replace('\\', '/');
                boolean inIntegrationOrWeb = rel.startsWith("integration/") || rel.startsWith("web/");
                if (inIntegrationOrWeb) {
                    continue;
                }
                for (String pkg : priorPackages) {
                    assertFalse(content.contains("import " + pkg), rel + " imports prior package " + pkg);
                }
                // Phase 02 only allowed inside integration/web
                assertFalse(content.contains("import com.ecotwins.security"), rel + " imports Phase 02 outside integration/web");
            }
        }
    }

    @Test
    void noCryptographyReimplementation() throws Exception {
        try (Stream<Path> files = walk(SRC)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String rel = SRC.relativize(p).toString().replace('\\', '/');
                if (rel.startsWith("integration/")) continue; // adapters wrap Phase 02, don't reimplement
                String content = Files.readString(p);
                assertFalse(content.contains("javax.crypto"), rel + " reimplements crypto");
                assertFalse(content.contains("Ed25519"), rel + " reimplements signing");
                assertFalse(content.contains("AES/GCM"), rel + " reimplements encryption");
            }
        }
    }

    private Stream<Path> walk(Path root) throws Exception {
        if (Files.exists(root)) {
            return Files.walk(root);
        }
        return Files.walk(root);
    }
}

