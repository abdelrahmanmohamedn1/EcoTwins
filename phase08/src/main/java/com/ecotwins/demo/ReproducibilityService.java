package com.ecotwins.demo;

import com.ecotwins.demo.evaluation.EvaluationReport;
import com.ecotwins.demo.model.IntegratedView;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Compares two {@link IntegratedView}s and two {@link EvaluationReport}s ignoring
 * run/report ids and real timestamps; returns precise differences.
 */
public final class ReproducibilityService {

    private static final Set<String> VOLATILE_KEYS = Set.of(
            "runId", "reportId", "generatedAt", "realTime", "startedRealAt", "lastRealAt",
            "realNow", "eventId", "causationId");

    private final ObjectMapper mapper;

    public ReproducibilityService() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    /** Differences between two integrated views (empty = reproducible). */
    public List<String> compareViews(IntegratedView a, IntegratedView b) {
        return diffNormalized(a, b, "view");
    }

    /** Differences between two evaluation reports ignoring ids + real time (empty = reproducible). */
    public List<String> compareReports(EvaluationReport a, EvaluationReport b) {
        return diffNormalized(a, b, "report");
    }

    public List<String> diffNormalized(Object a, Object b, String label) {
        List<String> diffs = new ArrayList<>();
        JsonNode na = scrub(mapper.valueToTree(a));
        JsonNode nb = scrub(mapper.valueToTree(b));
        diff(na, nb, label, diffs);
        return diffs;
    }

    private JsonNode scrub(JsonNode node) {
        if (node == null) {
            return node;
        }
        if (node.isObject()) {
            com.fasterxml.jackson.databind.node.ObjectNode obj = (com.fasterxml.jackson.databind.node.ObjectNode) node;
            TreeSet<String> remove = new TreeSet<>();
            Iterator<String> it = obj.fieldNames();
            while (it.hasNext()) {
                String f = it.next();
                if (VOLATILE_KEYS.contains(f)) {
                    remove.add(f);
                }
            }
            obj.remove(remove);
            obj.fields().forEachRemaining(e -> e.setValue(scrub(e.getValue())));
        } else if (node.isArray()) {
            for (JsonNode child : node) {
                scrub(child);
            }
        }
        return node;
    }

    private void diff(JsonNode a, JsonNode b, String path, List<String> diffs) {
        if (a == null || b == null) {
            if (a != b) {
                diffs.add(path + ": " + a + " != " + b);
            }
            return;
        }
        if (a.isNumber() && b.isNumber()) {
            if (Double.compare(a.asDouble(), b.asDouble()) != 0) {
                diffs.add(path + ": " + a + " != " + b);
            }
            return;
        }
        if (!a.getNodeType().equals(b.getNodeType())) {
            diffs.add(path + ": type " + a.getNodeType() + " != " + b.getNodeType());
            return;
        }
        if (a.isObject()) {
            TreeSet<String> keys = new TreeSet<>();
            a.fieldNames().forEachRemaining(keys::add);
            b.fieldNames().forEachRemaining(keys::add);
            for (String k : keys) {
                diff(a.get(k), b.get(k), path + "." + k, diffs);
            }
        } else if (a.isArray()) {
            if (a.size() != b.size()) {
                diffs.add(path + ".size: " + a.size() + " != " + b.size());
            }
            int n = Math.min(a.size(), b.size());
            for (int i = 0; i < n; i++) {
                diff(a.get(i), b.get(i), path + "[" + i + "]", diffs);
            }
        } else if (!a.equals(b)) {
            diffs.add(path + ": " + a + " != " + b);
        }
    }
}
