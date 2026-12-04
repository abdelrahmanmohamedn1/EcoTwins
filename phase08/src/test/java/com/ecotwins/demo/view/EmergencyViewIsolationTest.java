package com.ecotwins.demo.view;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class EmergencyViewIsolationTest {

    @Test
    void emergencyRescueBuildersDoNotImportForecastControlCrypto() throws Exception {
        String src = read("src/main/java/com/ecotwins/demo/view/EmergencyViewBuilder.java")
                + read("src/main/java/com/ecotwins/demo/view/RescueViewBuilder.java")
                + read("src/main/java/com/ecotwins/demo/view/UrgencyOrderViewBuilder.java")
                + read("src/main/java/com/ecotwins/demo/view/EmergencyDashboardService.java");
        assertFalse(src.contains("com.ecotwins.forecast"), "no forecast import");
        assertFalse(src.contains("com.ecotwins.control"), "no control import");
        assertFalse(src.contains("com.ecotwins.security.crypto"), "no crypto import");
        assertFalse(src.contains("ForecastView"), "no forecast type");
        assertFalse(src.contains("SignalCommand"), "no control type");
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

