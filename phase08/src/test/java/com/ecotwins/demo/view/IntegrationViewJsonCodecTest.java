package com.ecotwins.demo.view;

import com.ecotwins.demo.error.DemoException;
import com.ecotwins.demo.model.IntegratedView;
import com.ecotwins.demo.support.DemoTestFixtures;
import com.ecotwins.demo.source.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.model.ScenarioRun;
import com.ecotwins.demo.model.RunStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class IntegrationViewJsonCodecTest {

    @Test
    void roundTripEqualityIso8601Nullable() {
        IntegrationViewService svc = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), new InMemoryEmergencyViewSource(), new InMemoryRescueViewSource(),
                new InMemorySecurityViewSource(), null);
        ScenarioRun run = DemoTestFixtures.scenarioRun("RUN-1", "S", RunStatus.RUNNING);
        IntegratedView view = svc.snapshot(run, LocalDateTime.of(2026, 1, 1, 8, 0));
        IntegrationViewJsonCodec codec = new IntegrationViewJsonCodec();
        String json = codec.encode(view);
        // ISO-8601 not timestamps
        assertTrue(json.contains("2026-01-01T08:00"), json);
        IntegratedView back = codec.decode(json);
        assertEquals(view, back);
    }

    @Test
    void malformedRejected() {
        IntegrationViewJsonCodec codec = new IntegrationViewJsonCodec();
        assertThrows(DemoException.class, () -> codec.decode("not json"));
        assertThrows(DemoException.class, () -> codec.decode(""));
        assertThrows(DemoException.class, () -> codec.decode("{\"foo\":1}"));
    }
}
