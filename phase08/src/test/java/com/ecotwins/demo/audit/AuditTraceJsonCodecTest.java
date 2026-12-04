package com.ecotwins.demo.audit;

import com.ecotwins.demo.error.DemoException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AuditTraceJsonCodecTest {

    @Test
    void roundTripEquality() {
        IntegrationAuditEvent ev = new IntegrationAuditEvent("AUD-RUN-1-000001", "RUN-1", AuditCategory.STAGE,
                LocalDateTime.of(2026, 1, 1, 8, 0), Instant.parse("2026-01-01T08:00:00Z"), "actor", "STAGE_COMPLETED",
                "TRAFFIC", "OK", null, "AUD-RUN-1-000000");
        AuditTrace trace = new AuditTrace("RUN-1", List.of(ev), Map.of("AUD-RUN-1-000000", List.of("AUD-RUN-1-000001")), true);
        AuditTraceJsonCodec codec = new AuditTraceJsonCodec();
        String json = codec.encode(trace);
        assertTrue(json.contains("2026-01-01T08:00"), json);
        AuditTrace back = codec.decode(json);
        assertEquals(trace, back);
    }

    @Test
    void malformedRejected() {
        AuditTraceJsonCodec codec = new AuditTraceJsonCodec();
        assertThrows(DemoException.class, () -> codec.decode("nope"));
        assertThrows(DemoException.class, () -> codec.decode(""));
    }
}
