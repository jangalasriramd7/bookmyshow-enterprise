# Initial API contract

## Seat Inventory
- `POST /api/v1/inventory/shows/{showId}/seats` (admin/dev seed)
- `GET /api/v1/inventory/shows/{showId}`
- `POST /api/v1/seat-holds` (atomic, all-or-nothing)
- `POST /api/v1/seat-holds/{holdId}/confirm`
- `DELETE /api/v1/seat-holds/{holdId}`

A production API must derive `userId` from the authenticated principal, not trust a client-supplied user ID. The starter accepts it in the request only to keep the first slice runnable; authentication is a next implementation step.

## Hold request
```json
{
  "showId": 100,
  "seatIds": [1, 2],
  "userId": "user-42",
  "holdSeconds": 300
}
```

## Error semantics
- `409 SEAT_UNAVAILABLE`: one or more seats are booked or held by another user
- `404 HOLD_NOT_FOUND`: unknown hold ID
- `409 HOLD_EXPIRED`: hold can no longer be confirmed
- `400 VALIDATION_ERROR`: malformed request
