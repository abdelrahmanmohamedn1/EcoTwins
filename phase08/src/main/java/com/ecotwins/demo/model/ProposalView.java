package com.ecotwins.demo.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Traffic-control proposal view. Baseline/proposed metric maps are preserved.
 *
 * @param proposalId      nonblank proposal id
 * @param version         version (>= 0)
 * @param type            proposal type
 * @param state           lifecycle state
 * @param affectedSegments immutable
 * @param affectedSignals immutable
 * @param rationale       rationale
 * @param expectedEffect  expected effect
 * @param validityStart   non-null validity start
 * @param validityEnd     non-null validity end (>= start)
 * @param decisionId      authorizing admin decision id (nullable)
 * @param commandId       issued command id (nullable)
 * @param baselinePlanId  baseline plan id (nullable)
 * @param baselineMetrics immutable baseline metric map
 * @param proposedMetrics immutable proposed metric map
 * @param improved        proposal improves vs baseline
 */
public record ProposalView(
        String proposalId,
        int version,
        String type,
        String state,
        List<String> affectedSegments,
        List<String> affectedSignals,
        String rationale,
        String expectedEffect,
        LocalDateTime validityStart,
        LocalDateTime validityEnd,
        String decisionId,
        String commandId,
        String baselinePlanId,
        Map<String, Double> baselineMetrics,
        Map<String, Double> proposedMetrics,
        boolean improved) {

    public ProposalView {
        SegmentTrafficView.requireNonBlank(proposalId, "proposalId");
        if (version < 0) {
            throw new IllegalArgumentException("version must be >= 0");
        }
        Objects.requireNonNull(validityStart, "validityStart must not be null");
        Objects.requireNonNull(validityEnd, "validityEnd must not be null");
        if (validityEnd.isBefore(validityStart)) {
            throw new IllegalArgumentException("validityEnd must not be before validityStart");
        }
        affectedSegments = copyList(affectedSegments);
        affectedSignals = copyList(affectedSignals);
        baselineMetrics = copyMap(baselineMetrics);
        proposedMetrics = copyMap(proposedMetrics);
    }

    private static List<String> copyList(List<String> in) {
        List<String> copy = new ArrayList<>();
        if (in != null) {
            copy.addAll(in);
        }
        return Collections.unmodifiableList(copy);
    }

    private static Map<String, Double> copyMap(Map<String, Double> in) {
        Map<String, Double> copy = new TreeMap<>();
        if (in != null) {
            copy.putAll(in);
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(copy));
    }
}
