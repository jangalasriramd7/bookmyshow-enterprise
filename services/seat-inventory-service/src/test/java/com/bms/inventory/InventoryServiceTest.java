package com.bms.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock private SeatInventoryRepository inventory;
    @Mock private OutboxRepository outbox;

    private InventoryService service;

    @BeforeEach
    void setUp() {
        service = new InventoryService(inventory, outbox, new ObjectMapper());
    }

    @Test
    void seedIsSequentiallyIdempotentAndPersistsSeatsInStableOrder() {
        when(inventory.existsByShowIdAndSeatId("show-1", 10L)).thenReturn(false);
        when(inventory.existsByShowIdAndSeatId("show-1", 20L)).thenReturn(false);

        service.seed("show-1", List.of(20L, 10L, 20L));

        ArgumentCaptor<SeatInventory> seats = ArgumentCaptor.forClass(SeatInventory.class);
        verify(inventory, times(2)).save(seats.capture());
        assertEquals(List.of(10L, 20L),
                seats.getAllValues().stream().map(SeatInventory::getSeatId).toList());
        verify(inventory).existsByShowIdAndSeatId("show-1", 10L);
        verify(inventory).existsByShowIdAndSeatId("show-1", 20L);
    }

    @Test
    void holdRejectsDuplicateSeatIdsBeforeTouchingPersistence() {
        HoldRequest request = new HoldRequest("show-1", List.of(10L, 10L), "customer-1", 60);

        assertThrows(IllegalArgumentException.class, () -> service.hold(request));

        verifyNoInteractions(inventory, outbox);
    }

    @Test
    void holdAcquiresSeatsInDeterministicOrderAndWritesOneOutboxEvent() {
        when(inventory.tryHold(eq("show-1"), eq(10L), any(UUID.class), eq("customer-1"),
                any(Instant.class), any(Instant.class))).thenReturn(1);
        when(inventory.tryHold(eq("show-1"), eq(20L), any(UUID.class), eq("customer-1"),
                any(Instant.class), any(Instant.class))).thenReturn(1);

        HoldResponse response = service.hold(
                new HoldRequest("show-1", List.of(20L, 10L), "customer-1", 60));

        assertEquals("show-1", response.showId());
        assertEquals(List.of(10L, 20L), response.seatIds());
        assertEquals("HELD", response.status());
        assertNotNull(response.holdId());
        assertTrue(response.expiresAt().isAfter(Instant.now()));

        InOrder order = inOrder(inventory);
        order.verify(inventory).tryHold(eq("show-1"), eq(10L), any(UUID.class), eq("customer-1"),
                any(Instant.class), any(Instant.class));
        order.verify(inventory).tryHold(eq("show-1"), eq(20L), any(UUID.class), eq("customer-1"),
                any(Instant.class), any(Instant.class));
        verify(outbox, times(1)).save(any(OutboxEvent.class));
    }

    @Test
    void holdDoesNotWriteEventWhenAnySeatIsUnavailable() {
        when(inventory.tryHold(eq("show-1"), eq(10L), any(UUID.class), eq("customer-1"),
                any(Instant.class), any(Instant.class))).thenReturn(1);
        when(inventory.tryHold(eq("show-1"), eq(20L), any(UUID.class), eq("customer-1"),
                any(Instant.class), any(Instant.class))).thenReturn(0);

        assertThrows(SeatUnavailableException.class, () -> service.hold(
                new HoldRequest("show-1", List.of(10L, 20L), "customer-1", 60)));

        verify(outbox, never()).save(any(OutboxEvent.class));
    }

    @Test
    void confirmRejectsExpiredOrForeignHoldWithoutPublishingEvent() {
        UUID holdId = UUID.randomUUID();
        when(inventory.confirmHold(eq(holdId), eq("customer-1"), any(UUID.class), any(Instant.class)))
                .thenReturn(0);

        assertThrows(HoldExpiredException.class,
                () -> service.confirm(holdId, new ConfirmRequest("customer-1", UUID.randomUUID())));

        verify(outbox, never()).save(any(OutboxEvent.class));
    }

    @Test
    void confirmWritesEventOnlyAfterDatabaseConfirmsHold() {
        UUID holdId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        when(inventory.confirmHold(eq(holdId), eq("customer-1"), eq(bookingId), any(Instant.class)))
                .thenReturn(2);

        service.confirm(holdId, new ConfirmRequest("customer-1", bookingId));

        verify(inventory).confirmHold(eq(holdId), eq("customer-1"), eq(bookingId), any(Instant.class));
        verify(outbox).save(any(OutboxEvent.class));
    }

    @Test
    void releaseDoesNotEmitEventWhenNoSeatsWereReleased() {
        UUID holdId = UUID.randomUUID();
        when(inventory.releaseHold(holdId, "customer-1")).thenReturn(0);

        service.release(holdId, "customer-1");

        verify(outbox, never()).save(any(OutboxEvent.class));
    }

    @Test
    void releaseEmitsEventWhenSeatsWereReleased() {
        UUID holdId = UUID.randomUUID();
        when(inventory.releaseHold(holdId, "customer-1")).thenReturn(2);

        service.release(holdId, "customer-1");

        verify(outbox).save(any(OutboxEvent.class));
    }
}
