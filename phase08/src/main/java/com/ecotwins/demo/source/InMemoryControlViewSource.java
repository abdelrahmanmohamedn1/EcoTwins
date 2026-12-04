package com.ecotwins.demo.source;

import com.ecotwins.demo.model.ProposalView;
import com.ecotwins.demo.model.SignalCommandView;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mutable in-memory {@link ControlViewSource}. */
public final class InMemoryControlViewSource implements ControlViewSource {

    private List<ProposalView> proposals = new ArrayList<>();
    private List<SignalCommandView> commands = new ArrayList<>();
    private LocalDateTime simulatedTime;

    public InMemoryControlViewSource() {
        this.simulatedTime = LocalDateTime.of(2026, 1, 1, 8, 0);
    }

    public void setProposals(List<ProposalView> proposals) {
        this.proposals = new ArrayList<>(proposals);
    }

    /** Helper: set multiple proposals. */
    public void addProposal(ProposalView proposal) {
        this.proposals.add(proposal);
    }

    public void setCommands(List<SignalCommandView> commands) {
        this.commands = new ArrayList<>(commands);
    }

    /** Helper: add a rejected command. */
    public void addCommand(SignalCommandView command) {
        this.commands.add(command);
    }

    public void setSimulatedTime(LocalDateTime simulatedTime) {
        this.simulatedTime = simulatedTime;
    }

    @Override
    public List<ProposalView> proposals() {
        return Collections.unmodifiableList(new ArrayList<>(proposals));
    }

    @Override
    public List<SignalCommandView> commands() {
        return Collections.unmodifiableList(new ArrayList<>(commands));
    }

    @Override
    public LocalDateTime currentSimulatedTime() {
        return simulatedTime;
    }
}
