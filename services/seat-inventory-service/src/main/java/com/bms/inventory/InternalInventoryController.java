package com.bms.inventory;

import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/internal/seat-holds")
public class InternalInventoryController {
    private final InventoryService inventory;
    private final byte[] expectedKey;
    public InternalInventoryController(InventoryService inventory,
            @Value("${app.security.internal-api-key}") String key) {
        this.inventory = inventory;
        this.expectedKey = key.getBytes(StandardCharsets.UTF_8);
    }
    private void authenticate(String supplied) {
        byte[] candidate = supplied == null ? new byte[0] : supplied.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedKey, candidate))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    @PostMapping("/{holdId}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable UUID holdId, @RequestHeader("X-Internal-Api-Key") String key,
                        @Valid @RequestBody ConfirmRequest request) {
        authenticate(key);
        inventory.confirm(holdId, request);
    }
    @DeleteMapping("/{holdId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable UUID holdId, @RequestHeader("X-Internal-Api-Key") String key,
                        @RequestParam String userId) {
        authenticate(key);
        inventory.release(holdId, userId);
    }
}
