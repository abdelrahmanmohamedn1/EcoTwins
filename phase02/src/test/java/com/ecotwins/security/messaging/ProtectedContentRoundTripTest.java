package com.ecotwins.security.messaging;

import com.ecotwins.security.TestEnv;
import com.ecotwins.security.domain.MessageType;
import com.ecotwins.security.domain.SenderCategory;
import com.ecotwins.security.error.SecurityLayerException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProtectedContentRoundTripTest {

    @TempDir
    Path tempDir;

    @Test
    void emergencyReportRoundTrip() {
        roundTrip(MessageType.EMERGENCY_REPORT, "ambulance needed at gate".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void sensorReadingRoundTrip() {
        roundTrip(MessageType.SENSOR_READING, "{\"speed\":42,\"density\":0.7}".getBytes(StandardCharsets.UTF_8));
    }

    private void roundTrip(MessageType type, byte[] payload) {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        ProtectedMessage pm = env.protect("sender", "recipient", type, payload, env.clock.instant(), "n-" + type);
        byte[] recovered = env.messageVerifier.verify(pm, env.clock.instant());
        assertArrayEquals(payload, recovered);
    }

    @Test
    void rejectionWhenDeclaredTypeAltered() {
        TestEnv env = new TestEnv(tempDir);
        env.register("sender", SenderCategory.INSTITUTIONAL_SENDER);
        env.register("recipient", SenderCategory.ADMINISTRATOR);
        byte[] payload = "x".getBytes(StandardCharsets.UTF_8);
        ProtectedMessage pm = env.protect("sender", "recipient", MessageType.EMERGENCY_REPORT, payload, env.clock.instant(), "n1");
        // change declared type
        ProtectedMessage tampered = new ProtectedMessage(pm.senderId(), pm.recipientId(), MessageType.SENSOR_READING,
                pm.wrappedKey(), pm.iv(), pm.encryptedPayload(), pm.timestamp(), pm.nonce(), pm.signature());
        assertThrows(SecurityLayerException.class, () -> env.messageVerifier.verify(tampered, env.clock.instant()));
    }
}
