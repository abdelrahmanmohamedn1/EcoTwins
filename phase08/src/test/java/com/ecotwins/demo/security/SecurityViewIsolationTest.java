package com.ecotwins.demo.security;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SecurityViewIsolationTest {

    @Test
    void securityViewsDoNotImportEmergencyRescueForecastDomain() throws Exception {
        String src = read("src/main/java/com/ecotwins/demo/security/SecurityDashboardService.java")
                + read("src/main/java/com/ecotwins/demo/view/SecurityViewBuilder.java")
                + read("src/main/java/com/ecotwins/demo/view/SecurityStatusSummaryBuilder.java");
        assertFalse(src.contains("com.ecotwins.emergency"), "no emergency import");
        assertFalse(src.contains("com.ecotwins.rescue"), "no rescue import");
        assertFalse(src.contains("com.ecotwins.forecast"), "no forecast import");
        assertFalse(src.contains("ActiveEmergencyView"), "no emergency type");
        assertFalse(src.contains("RescueCaseView"), "no rescue type");
    }

    private String read(String p) throws Exception {
        for (Path candidate : new Path[]{Path.of(p), Path.of("..").resolve(p), Path.of("EcoTwins").resolve(p), Path.of("phase08").resolve(p), Path.of("..").resolve(Path.of("phase08")).resolve(p)}) {
            if (Files.exists(candidate)) {
                return Files.readString(candidate);
            }
        }
        return Files.readString(Path.of(p));
    }
}

