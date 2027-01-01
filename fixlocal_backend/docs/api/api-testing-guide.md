# FixLocal API Testing Guide

Base URL: `http://localhost:8080`. MongoDB must be available. Configure `JWT_SECRET`, `MONGODB_URI`, `CORS_ALLOWED_ORIGINS`, and `WS_ALLOWED_ORIGINS` as described in the root README.

## Accounts
- Register customers and tradespeople through `POST /api/v1/auth/register`.
- Public registration accepts only `USER` and `TRADESPERSON`; it rejects `ADMIN`.
- Provision an admin with `FIXLOCAL_ADMIN_EMAIL` and `FIXLOCAL_ADMIN_PASSWORD` before backend startup. Use a dedicated email and a password of at least 12 characters. A one-time migration demotes and blocks legacy admin accounts not matching the configured email; if any legacy admins exist, startup requires these variables.
- New tradespeople start unverified. The one-time migration revokes legacy default verification flags; approve profiles through the admin verification endpoint before search/booking.
- `POST /api/v1/auth/forgot-password` returns 410 Gone. Email-only password reset is disabled.

## Main endpoints

| Method | Endpoint | Access |
|---|---|---|
| POST | `/api/v1/auth/register` | Public; USER/TRADESPERSON only |
| POST | `/api/v1/auth/login` | Public |
| GET | `/api/v1/tradespersons/search` | Public |
| GET | `/api/v1/tradespersons/{id}` | Public |
| POST | `/api/v1/bookings` | Customer |
| POST | `/api/v1/bookings/{id}/offers` | Booking participants |
| PATCH | `/api/v1/bookings/{id}/offers/{offerId}/accept` | Booking participants |
| PATCH | `/api/v1/bookings/{id}/accept` | Assigned tradesperson |
| PATCH | `/api/v1/bookings/{id}/reject` | Assigned tradesperson |
| PATCH | `/api/v1/bookings/{id}/start-trip` | Assigned tradesperson |
| PATCH | `/api/v1/bookings/{id}/arrived` | Assigned tradesperson |
| PATCH | `/api/v1/bookings/{id}/complete` | Assigned tradesperson |
| PATCH | `/api/v1/bookings/{id}/cancel` | Booking participants |
| POST/GET | `/api/v1/bookings/{id}/location` | Booking participants; update by tradesperson |
| GET | `/api/v1/chat/conversations/{bookingId}` | Booking participants |
| GET | `/api/v1/chat/conversations/{conversationId}/messages` | Conversation participants |
| POST | `/api/v1/chat/bookings/{bookingId}/messages` | Booking participants |
| GET | `/api/v1/chat/messages/{messageId}/attachment` | Conversation participants |
| POST | `/api/v1/disputes` | Booking participants |
| GET | `/api/v1/disputes/booking/{bookingId}` | Booking participants/admin |
| GET | `/api/v1/disputes/mine` | Authenticated reporter |
| PUT | `/api/v1/disputes/{id}` | Admin; participants may update non-status details |
| GET | `/api/v1/notifications` | Authenticated user |
| PUT | `/api/v1/notifications/{id}/read` | Notification owner |
| PUT | `/api/v1/notifications/read-all` | Authenticated user |

All other protected endpoints require `Authorization: Bearer <JWT>`.

## Booking request

Scheduling fields are not supported. The request requires a tradesperson ID, service address, service description, positive offer amount, and valid customer coordinates.

```json
{
  "tradespersonId": "<verified-tradesperson-id>",
  "serviceAddress": "Customer service address",
  "serviceDescription": "Repair kitchen tap",
  "userCity": "Bengaluru",
  "userLatitude": 12.9716,
  "userLongitude": 77.5946,
  "offerAmount": 750
}
```

Counter-offers do not change the agreed booking price until the other participant accepts the latest offer. A negotiated offer must be explicitly accepted before the tradesperson can accept the booking.

## Demo payment endpoints

- `POST /api/v1/bookings/{id}/payments/initiate?amount=750` – customer who owns the booking; amount must match agreed price.
- `POST /api/v1/bookings/{id}/payments/authorize` – booking customer.
- `POST /api/v1/bookings/{id}/payments/capture` – admin only, after completion.
- `POST /api/v1/bookings/{id}/payments/refund` – admin only, after capture.

These endpoints only update demo status fields. They do not connect to a payment gateway or move real money.

## WebSocket authorization

Connect to `/ws` using SockJS/STOMP and send a native CONNECT header `Authorization: Bearer <JWT>`. Subscriptions are checked against the logged-in account. Test that a user cannot subscribe to another user's notifications, booking, location or chat topics.

## Run checks

```bash
cd fixlocal_backend
mvn test

cd ../fixlocal-frontend
npm ci
npm run build
npm run lint
```

See `docs/VERIFICATION.md` for manual regression cases. The Postman collection may need regeneration before being used as an authoritative endpoint inventory.
