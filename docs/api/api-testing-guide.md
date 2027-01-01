# FixLocal API reference

The API base path is `/api/v1`. For current endpoints, access rules, request examples and verification steps, use the maintained [backend API testing guide](../../fixlocal_backend/docs/api/api-testing-guide.md).

Important security behavior:
- Public registration permits only `USER` and `TRADESPERSON`; ADMIN accounts are provisioned from protected environment variables.
- Password reset is disabled (HTTP 410) until a secure email-token flow is implemented.
- Tradespeople require admin approval before appearing in search or accepting bookings.
- Chat, dispute, payment and WebSocket access is scoped to the authenticated account and booking/conversation participants.
- Payment endpoints update demo status only; no real payment gateway or escrow is connected.

The legacy Postman collection in this directory is not an authoritative source of current endpoints and should be regenerated before running it.
