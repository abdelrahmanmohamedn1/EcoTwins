package com.ecotwins.demo.audit;

import java.util.List;

/** Append-only integration audit sink. */
public interface IntegrationAuditPort {

    void record(IntegrationAuditEvent event);

    List<IntegrationAuditEvent> readAll();
}
