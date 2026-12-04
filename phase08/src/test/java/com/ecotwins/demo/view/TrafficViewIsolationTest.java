package com.ecotwins.demo.view;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TrafficViewIsolationTest {

    @Test
    void trafficAndForecastBuildersDoNotImportEmergencyRescueReport() throws Exception {
        String src = read(Path.of("src/main/java/com/ecotwins/demo/view/TrafficViewBuilder.java"))
                + read(Path.of("src/main/java/com/ecotwins/demo/view/ForecastViewBuilder.java"))
                + read(Path.of("src/main/java/com/ecotwins/demo/view/TrafficDashboardService.java"));
        assertFalse(src.contains("com.ecotwins.emergency"), "traffic must not import emergency");
        assertFalse(src.contains("com.ecotwins.rescue"), "traffic must not import rescue");
        assertFalse(src.contains("ReportView"), "traffic must not create report types");
        assertFalse(src.contains("ActiveEmergencyView"), "traffic must not create emergency types");
        assertFalse(src.contains("RescueCaseView"), "traffic must not create rescue types");
    }

    private String read(Path p) throws Exception {
        // resolve from repo root or module root
        for (Path candidate : new Path[]{p, Path.of("..").resolve(p), Path.of("EcoTwins").resolve(p), Path.of("phase08").resolve(p), Path.of("..").resolve(Path.of("phase08")).resolve(p)}) {
            if (Files.exists(candidate)) {
                return Files.readString(candidate);
            }
        }
        return Files.readString(p);
    }
}

