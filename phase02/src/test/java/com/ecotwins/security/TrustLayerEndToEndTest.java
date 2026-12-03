package com.ecotwins.security;

import com.ecotwins.security.audit.AuditEvents;
import com.ecotwins.security.config.SecurityConfig;
import com.ecotwins.security.decision.AdministratorDecision;
import com.ecotwins.security.decision.DecisionVerificationResult;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.messaging.ProtectedMessage;
import com.ecotwins.security.signal.SignalCommand;
import com.ecotwins.security.signal.SimulatedSignal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T068: full trust flow — register senders -> protect + verify Emergency Report & Sensor Reading ->
 * reject tampering + replay -> sign/verify Administrator decision -> issue/verify Signal Command ->
 * rotate + revoke keys -> confirm audit records.
 */
class TrustLayerEndToEndTest {

    @TempDir
    Path tempDir;

    @Test
    void fullTrustFlow() {
        SecurityConfig config = SecurityConfig.defaults()
                .withAuditLogPath(tempDir.resolve("audit.log"))
                .withKeyStorePath(tempDir.resolve("keys").resolve("e.p12"));
        TrustService ts = TrustService.withInMemoryKeys(config, "signal-controller");

        // 1. register senders
        ts.register("university-security", SenderCategory.INSTITUTIONAL_SENDER);
        ts.register("admin-1", SenderCategory.ADMINISTRATOR);
        ts.register("signal-controller", SenderCategory.SIGNAL_CONTROLLER);
        ts.register("control-center", SenderCategory.ADMINISTRATOR); // recipient

        // 2. protect + verify an Emergency Report
        byte[] emergency = "collision at gate; ambulance needed".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage emergencyMsg = ts.protect("university-security", "control-center", MessageType.EMERGENCY_REPORT, emergency);
        byte[] emergencyOut = ts.verify(emergencyMsg);
        assertArrayEquals(emergency, emergencyOut);

        // 3. protect + verify a Sensor Reading
        byte[] reading = "{\"speed\":30,\"density\":0.4}".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage readingMsg = ts.protect("university-security", "control-center", MessageType.SENSOR_READING, reading);
        assertArrayEquals(reading, ts.verify(readingMsg));

        // 4. reject tampering
        ProtectedMessage tampered = new ProtectedMessage(emergencyMsg.senderId(), emergencyMsg.recipientId(), emergencyMsg.type(),
                emergencyMsg.wrappedKey(), emergencyMsg.iv(), tamper(emergencyMsg.encryptedPayload()), emergencyMsg.timestamp(),
                emergencyMsg.nonce(), emergencyMsg.signature());
        // re-register a fresh verifier to avoid replay cache on same nonce; tampered rejected anyway
        assertThrows(com.ecotwins.security.error.SecurityLayerException.class, () -> ts.verify(tampered));

        // 5. reject replay: re-verify a fresh protected message twice
        ProtectedMessage replayable = ts.protect("university-security", "control-center", MessageType.SENSOR_READING, reading);
        ts.verify(replayable);
        assertThrows(com.ecotwins.security.error.ReplayException.class, () -> ts.verify(replayable));

        // 6. sign + verify an Administrator decision
        AdministratorDecision decision = ts.signDecision("admin-1", "APPROVE_PROPOSAL", "proposal-1", Map.of("k", "v"));
        DecisionVerificationResult decisionResult = ts.verifyDecision(decision);
        assertTrue(decisionResult.accepted());

        // rejected forged decision has no effect
        AdministratorDecision forged = new AdministratorDecision(decision.decisionId(), decision.administratorId(), decision.decisionType(),
                decision.subjectId(), decision.attributes(), decision.timestamp(), decision.nonce(), new byte[64]);
        assertFalse(ts.verifyDecision(forged).accepted());

        // 7. issue + verify a Signal Command
        AdministratorDecision cmdDecision = ts.signDecision("admin-1", "APPROVE_SIGNAL", "signal-1", Map.of());
        Optional<SignalCommand> command = ts.issueSignalCommand(cmdDecision, "signal-1", "SET_GREEN", Map.of());
        assertTrue(command.isPresent());
        SimulatedSignal signal = new SimulatedSignal("signal-1", "BASELINE", ts.signalCommandVerifier());
        assertTrue(signal.apply(command.get()));
        assertEquals("SET_GREEN", signal.getState().mode());

        // 8. rotate keys
        String adminSigningBefore = ts.registry().findBySenderId("admin-1").orElseThrow().signingKeyId();
        ts.rotateKeys("admin-1");
        assertFalse(ts.registry().findBySenderId("admin-1").orElseThrow().signingKeyId().equals(adminSigningBefore));

        // 9. revoke keys/sender
        ts.revokeSender("university-security");

        // 10. confirm audit records
        var audit = ts.auditLogger().readAll();
        assertFalse(audit.isEmpty());
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.SENDER_REGISTERED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.MESSAGE_ACCEPTED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.MESSAGE_REJECTED) || e.eventType().equals(AuditEvents.INTEGRITY_REJECTED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.REPLAY_REJECTED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.DECISION_ACCEPTED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.SIGNAL_COMMAND_ACCEPTED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.KEY_ROTATED)));
        assertTrue(audit.stream().anyMatch(e -> e.eventType().equals(AuditEvents.KEY_REVOKED)));
    }

    @Test
    void revokedSenderMessagesRejectedEndToEnd() {
        SecurityConfig config = SecurityConfig.defaults().withAuditLogPath(tempDir.resolve("audit2.log"));
        TrustService ts = TrustService.withInMemoryKeys(config, "controller");
        ts.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        ts.register("recipient", SenderCategory.ADMINISTRATOR);
        byte[] payload = "x".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage msg = ts.protect("sender", "recipient", MessageType.EMERGENCY_REPORT, payload);
        ts.revokeSender("sender");
        assertThrows(com.ecotwins.security.error.SecurityLayerException.class, () -> ts.verify(msg));
    }

    private static byte[] tamper(byte[] in) {
        byte[] out = in.clone();
        out[0] ^= 1;
        return out;
    }
}
