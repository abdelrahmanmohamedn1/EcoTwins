package com.ecotwins.security.decision;

/** Outcome of decision verification (FR-024). Rejected decisions have no effect. */
public record DecisionVerificationResult(boolean accepted, String reason, String verifiedDecisionId) {

    public static DecisionVerificationResult accepted(String verifiedDecisionId) {
        return new DecisionVerificationResult(true, null, verifiedDecisionId);
    }

    public static DecisionVerificationResult rejected(String reason) {
        return new DecisionVerificationResult(false, reason, null);
    }
}
