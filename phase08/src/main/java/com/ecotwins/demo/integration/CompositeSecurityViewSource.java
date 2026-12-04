package com.ecotwins.demo.integration;

import com.ecotwins.demo.model.SecurityEventView;
import com.ecotwins.demo.source.SecurityViewSource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Combines multiple {@link SecurityViewSource}s; sorts deterministically; isolates
 * a failing adapter without hiding successful results.
 */
public final class CompositeSecurityViewSource implements SecurityViewSource {

    private final List<SecurityViewSource> sources;

    public CompositeSecurityViewSource(List<SecurityViewSource> sources) {
        this.sources = new ArrayList<>(sources == null ? List.of() : sources);
    }

    @Override
    public List<SecurityEventView> events() {
        List<SecurityEventView> out = new ArrayList<>();
        for (SecurityViewSource source : sources) {
            try {
                List<SecurityEventView> events = source.events();
                if (events != null) {
                    out.addAll(events);
                }
            } catch (RuntimeException ignored) {
                // isolate failing adapter; keep successful results
            }
        }
        out.sort(Comparator.comparing(SecurityEventView::realTime).thenComparing(SecurityEventView::eventId));
        return out;
    }
}
