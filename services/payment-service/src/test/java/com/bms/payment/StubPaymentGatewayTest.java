package com.bms.payment;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class StubPaymentGatewayTest {
    @Test
    void providerIdempotencyKeyReturnsSameResult() {
        StubPaymentGateway gateway=new StubPaymentGateway();
        PaymentAttempt payment=new PaymentAttempt(UUID.randomUUID(), UUID.randomUUID(),
            "customer-1","key-1","hash","STUB",new BigDecimal("500.00"),"INR");
        ProviderResult first=gateway.initiate(payment,"provider-key-1");
        ProviderResult second=gateway.initiate(payment,"provider-key-1");
        assertEquals(first.reference(),second.reference());
        assertEquals(first.status(),second.status());
    }
}
