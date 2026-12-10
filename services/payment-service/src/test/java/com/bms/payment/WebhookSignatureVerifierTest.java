package com.bms.payment;

import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;

class WebhookSignatureVerifierTest {
    @Test
    void acceptsValidHmacAndRejectsTamperedPayload() throws Exception {
        String secret="test-secret";
        String payload="{\"eventId\":\"evt-1\"}";
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
        String signature=HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));

        WebhookSignatureVerifier verifier=new WebhookSignatureVerifier(secret);
        assertTrue(verifier.verify(payload,signature));
        assertFalse(verifier.verify(payload+" ",signature));
        assertFalse(verifier.verify(payload,"invalid"));
    }
}
