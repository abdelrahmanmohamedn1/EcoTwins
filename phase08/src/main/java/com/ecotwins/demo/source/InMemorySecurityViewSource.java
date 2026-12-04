package com.ecotwins.demo.source;

import com.ecotwins.demo.model.SecurityEventView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mutable in-memory {@link SecurityViewSource}. */
public final class InMemorySecurityViewSource implements SecurityViewSource {

    private List<SecurityEventView> events = new ArrayList<>();

    public void setEvents(List<SecurityEventView> events) {
        this.events = new ArrayList<>(events);
    }

    /** Helper: add a security event. */
    public void addEvent(SecurityEventView event) {
        this.events.add(event);
    }

    @Override
    public List<SecurityEventView> events() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }
}
