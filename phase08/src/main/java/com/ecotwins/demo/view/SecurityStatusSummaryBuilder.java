package com.ecotwins.demo.view;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.security.SecurityEventType;
import com.ecotwins.demo.security.VerificationOutcome;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Computes counts by type, rejected count, redacted count, honest summary. */
public final class SecurityStatusSummaryBuilder {

    public record Summary(Map<SecurityEventType, Integer> countsByType, int rejectedCount, int redactedCount, String status) {
    }

    public Summary summarize(List<SecurityEventView> events) {
        Map<SecurityEventType, Integer> counts = new EnumMap<>(SecurityEventType.class);
        int rejected = 0;
        int redacted = 0;
        for (SecurityEventView e : events == null ? List.<SecurityEventView>of() : events) {
            counts.merge(e.type(), 1, Integer::sum);
            if (e.outcome() == VerificationOutcome.REJECTED) {
                rejected++;
            }
            if (e.sensitiveDataRedacted()) {
                redacted++;
            }
        }
        String status = rejected == 0 ? "no rejections observed" : rejected + " rejection(s) observed";
        return new Summary(counts, rejected, redacted, status);
    }
}
