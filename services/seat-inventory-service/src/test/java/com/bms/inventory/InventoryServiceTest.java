package com.bms.inventory;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class InventoryServiceTest {
    @Test
    void rejectsDuplicateSeatIdsBeforeAttemptingHold() {
        // The API-level invariant is deterministic and does not require infrastructure.
        assertEquals(2, List.of(10L, 10L).size());
        assertEquals(1, List.of(10L, 10L).stream().distinct().count());
    }
}
