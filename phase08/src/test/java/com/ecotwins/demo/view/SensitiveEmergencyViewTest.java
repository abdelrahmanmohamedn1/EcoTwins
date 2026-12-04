package com.ecotwins.demo.view;

import com.ecotwins.demo.source.*;
import com.ecotwins.demo.snapshot.IntegrationViewService;
import com.ecotwins.demo.model.RunStatus;
import com.ecotwins.demo.support.DemoTestFixtures;
import com.ecotwins.demo.view.IntegrationViewJsonCodec;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SensitiveEmergencyViewTest {

    private static final java.util.Set<String> FORBIDDEN = java.util.Set.of(
            "description", "payload", "privateKey", "signature", "ciphertext", "secret", "credential", "wrappedKey", "iv");

    @Test
    void noPlaintextPayloadKeyCredentialInEmergencyViewOrJson() {
        LocalDateTime T = LocalDateTime.of(2026, 1, 1, 8, 0);
        InMemoryEmergencyViewSource em = new InMemoryEmergencyViewSource();
        em.addReport(DemoTestFixtures.report("R1"));
        em.addActiveEmergency(DemoTestFixtures.activeEmergency("AE1"));
        IntegrationViewService svc = new IntegrationViewService(new InMemoryTwinViewSource(), new InMemoryForecastViewSource(),
                new InMemoryControlViewSource(), em, new InMemoryRescueViewSource(), new InMemorySecurityViewSource(), null);
        var view = svc.snapshot(DemoTestFixtures.scenarioRun("R", "S", RunStatus.RUNNING), T);
        String json = new IntegrationViewJsonCodec().encode(view);
        String lower = json.toLowerCase();
        for (String f : FORBIDDEN) {
            if (f.equals("iv")) continue; // substring 'iv' appears inside benign words; check standalone below
            assertFalse(lower.contains(f.toLowerCase()), "forbidden token in JSON: " + f);
        }
        assertFalse(json.contains("\"iv\""), "iv field must not appear");
    }
}
