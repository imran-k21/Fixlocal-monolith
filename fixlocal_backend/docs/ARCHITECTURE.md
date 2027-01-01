# FixLocal Backend Architecture

## Platform overview

FixLocal is a marketplace for customers and local tradespeople. The backend uses Spring Boot 3.5, Java 17, Spring Security, MongoDB, REST APIs and STOMP over SockJS.

## Layering

| Layer | Responsibilities |
|---|---|
| Controllers | REST endpoints, request validation and response DTOs |
| Services | Booking, offer, chat, dispute, notification and user workflows |
| Domain | MongoDB documents, enums and DTOs |
| Infrastructure | Repositories, JWT filter, CORS, WebSocket configuration and storage |

## Core domain

- **User:** customer, tradesperson or administrator. Tradesperson profiles start unverified. A one-time startup migration revokes legacy default verification flags; administrators must approve them again.
- **Booking:** service address, description, agreed offer price, offer history, status, participants and lifecycle timestamps. Scheduling windows and overlap detection are not implemented.
- **PriceOffer:** offers alternate between the two booking participants. Counter-offers do not change the booking's agreed price until the latest offer is accepted.
- **Chat:** one conversation per booking; only the booking's customer and tradesperson may read it or subscribe to its topic. Attachment storage paths are not returned in API payloads.
- **Dispute:** reporter identity is derived from the authenticated account. Only booking participants can create or view a booking dispute; administrators can manage resolution status.
- **Payment:** payment status and demo reference only. There is no payment gateway, escrow, capture or refund of real funds.
- **LiveLocation:** latest coordinates are stored with a TTL record and copied to the tradesperson's last-known coordinates for radius search.

## Booking lifecycle

`PENDING → ACCEPTED → EN_ROUTE → ARRIVED → COMPLETED`, with `REJECTED` and `CANCELLED` branches.

Tradesperson acceptance atomically claims an AVAILABLE user record, marks it BUSY and stores `currentBookingId`. Completion increments `completedJobs`, clears the active booking reference and returns a BUSY tradesperson to AVAILABLE. An OFFLINE tradesperson is not forced online.

## Real-time topics

The SockJS endpoint is `/ws`. STOMP CONNECT requires a valid JWT in the native `Authorization: Bearer <token>` header. SUBSCRIBE is authorized per destination:

- `/topic/bookings/{userId}` – only that user.
- `/topic/bookings/tradesperson/{tradespersonId}` – only that tradesperson.
- `/topic/bookings/{bookingId}/location` – only booking participants.
- `/topic/chat/{conversationId}` – only conversation participants.
- `/topic/notifications/{userId}` – only that user.

Events are published by `NotificationService`; there are no separate `BookingEventPublisher` or `LocationEventPublisher` classes.

## Security and configuration

- Public registration permits only USER and TRADESPERSON. ADMIN is provisioned from `FIXLOCAL_ADMIN_EMAIL` and `FIXLOCAL_ADMIN_PASSWORD` at startup. A one-time migration demotes and blocks legacy ADMIN accounts not matching that configured email.
- Password reset is disabled (HTTP 410) until an email-delivered, single-use, expiring reset-token flow is implemented.
- The JWT filter checks blocked accounts on every authenticated REST request. Blocked users receive 401 even when they have an unexpired token.
- CORS and WebSocket origins are configured using `CORS_ALLOWED_ORIGINS` and `WS_ALLOWED_ORIGINS`.
- JWT signing key is required from `JWT_SECRET`; never commit it.
- Multipart limits are 5 MB per file and 6 MB per request.

## Search and known limitations

Search applies rating, tag and radius filters before constructing the returned page, so totals and page sizes are consistent. To achieve this it currently loads all matching city/occupation records into memory; add MongoDB geospatial indexes/queries before scaling to large datasets. Coordinates are populated by live-location updates; a tradesperson without a prior location update cannot match a radius filter.

## Verification

Run backend tests with MongoDB available:

```bash
cd fixlocal_backend
mvn test
```

Run the frontend build and lint from `fixlocal-frontend`:

```bash
npm ci
npm run build
npm run lint
```

See `docs/VERIFICATION.md` for the security and booking regression checklist.


## Remaining production work

- The frontend still stores the JWT in browser localStorage. The Content Security Policy is defense in depth, not a substitute for an HttpOnly Secure cookie plus CSRF protection; complete that migration before handling high-trust production accounts.
- Password recovery remains disabled until a verified, expiring, single-use email token workflow is implemented.
- Payment status is simulated; no real payment gateway or escrow is connected.
- Booking time-slot scheduling and overlap detection are not implemented.
- Only live-location updates currently have a frontend STOMP consumer; chat and notification screens still rely on REST polling/refresh rather than their real-time topics.
- Review average aggregation still uses a read-modify-write flow and should be converted to an atomic Mongo update before high-concurrency launch.
- Search filtering is correct but loads all city/occupation matches into memory before pagination; move filters into indexed Mongo queries for scale.
- External geocoding, routing and city-list providers have independent rate limits and availability.
