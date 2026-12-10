package com.bms.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class WebhookSignatureVerifier {
    private final String secret;
    public WebhookSignatureVerifier(@Value("${app.webhooks.secret:local-dev-webhook-secret-change-me}") String secret) {
        this.secret=secret;
    }
    public boolean verify(String rawBody, String suppliedSignature) {
        if (suppliedSignature==null || suppliedSignature.isBlank()) return false;
        try {
            Mac mac=Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected=mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            String actual=suppliedSignature.startsWith("sha256=") ? suppliedSignature.substring(7) : suppliedSignature;
            byte[] provided=HexFormat.of().parseHex(actual);
            return MessageDigest.isEqual(expected, provided);
        } catch (Exception ex) { return false; }
    }
}
