package com.bms.inventory;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class SeatInventoryController {
    private final InventoryService service;
    public SeatInventoryController(InventoryService service) { this.service = service; }

    @PostMapping("/inventory/shows/{showId}/seats")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> seed(@PathVariable String showId, @Valid @RequestBody SeedRequest request) {
        service.seed(showId, request.seatIds());
        return Map.of("showId", showId, "seatCount", request.seatIds().stream().distinct().count());
    }

    @GetMapping("/inventory/shows/{showId}")
    public List<SeatView> inventory(@PathVariable String showId) { return service.list(showId); }

    @PostMapping("/seat-holds")
    @ResponseStatus(HttpStatus.CREATED)
    public HoldResponse hold(@Valid @RequestBody HoldRequest request,
                             org.springframework.security.core.Authentication authentication) {
        return service.hold(new HoldRequest(request.showId(), request.seatIds(), authentication.getName(), request.holdSeconds()));
    }

    @PostMapping("/seat-holds/{holdId}/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@PathVariable UUID holdId, @Valid @RequestBody ConfirmRequest request,
                        org.springframework.security.core.Authentication authentication) {
        service.confirm(holdId, new ConfirmRequest(authentication.getName(), request.bookingId()));
    }

    @DeleteMapping("/seat-holds/{holdId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable UUID holdId,
                        org.springframework.security.core.Authentication authentication) {
        service.release(holdId, authentication.getName());
    }
}
