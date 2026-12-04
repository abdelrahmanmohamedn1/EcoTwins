package com.ecotwins.demo.view;

import com.ecotwins.demo.model.ActiveEmergencyView;
import com.ecotwins.demo.model.ReportView;
import com.ecotwins.demo.support.DemoTestFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmergencyViewBuilderTest {

    @Test
    void reportAndEmergencyValuesNoDescriptionOrderingByAcceptanceThenId() {
        EmergencyViewBuilder b = new EmergencyViewBuilder();
        LocalDateTime t1 = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime t2 = t1.plusMinutes(1);
        ReportView r1 = new ReportView("R2", "S", "INSTITUTIONAL", "SEG-1", "HIGH", "ACCEPTED", t2, null, null);
        ReportView r2 = new ReportView("R1", "S", "INSTITUTIONAL", "SEG-1", "HIGH", "ACCEPTED", t1, null, null);
        List<ReportView> reports = b.orderReports(List.of(r1, r2));
        assertEquals(List.of("R1", "R2"), reports.stream().map(ReportView::reportId).toList());
        // no description/payload fields on report view
        assertFalse(r1.toString().toLowerCase().contains("description"));

        ActiveEmergencyView a1 = new ActiveEmergencyView("AE2", "R", "S", "HIGH", t2, "ACTIVE");
        ActiveEmergencyView a2 = new ActiveEmergencyView("AE1", "R", "S", "HIGH", t1, "ACTIVE");
        assertEquals(List.of("AE1", "AE2"), b.orderEmergencies(List.of(a1, a2)).stream().map(ActiveEmergencyView::activeEmergencyId).toList());
    }
}
