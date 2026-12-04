package com.ecotwins.demo.view;

import com.ecotwins.demo.model.ProposalView;
import com.ecotwins.demo.model.SignalCommandView;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Builds proposal/command views; preserves baseline/proposed metric maps; marks
 * rejected commands without changing signal state. No source mutation.
 */
public final class ControlViewBuilder {

    public List<ProposalView> orderProposals(List<ProposalView> proposals) {
        List<ProposalView> ordered = new ArrayList<>(proposals == null ? List.of() : proposals);
        ordered.sort(Comparator.comparing(ProposalView::proposalId).thenComparingInt(ProposalView::version));
        return java.util.Collections.unmodifiableList(ordered);
    }

    public List<SignalCommandView> orderCommands(List<SignalCommandView> commands) {
        List<SignalCommandView> ordered = new ArrayList<>(commands == null ? List.of() : commands);
        ordered.sort(Comparator.comparing(SignalCommandView::timestamp).thenComparing(SignalCommandView::commandId));
        return java.util.Collections.unmodifiableList(ordered);
    }

    /** A rejected command is shown as rejected; it never displays applied success. */
    public boolean isRejected(SignalCommandView command) {
        String verification = command.verificationStatus();
        String application = command.applicationStatus();
        return (verification != null && verification.toUpperCase(java.util.Locale.ROOT).contains("REJECT"))
                || (application != null && application.toUpperCase(java.util.Locale.ROOT).contains("REJECT"))
                || (application != null && application.toUpperCase(java.util.Locale.ROOT).contains("NOT_APPLIED"));
    }
}
