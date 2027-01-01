# Verification Checklist

Use separate customer, tradesperson, and admin accounts. Provision the admin with the protected environment variables documented in the root README.

## Authentication and authorization
1. Register as USER and TRADESPERSON. Verify public registration rejects role ADMIN.
2. Verify a blocked account's existing JWT receives 401 on protected REST routes and cannot establish a STOMP connection.
3. Verify forgot-password returns 410 Gone; an email address alone cannot change an account password.
4. Confirm the configured admin account is created only from FIXLOCAL_ADMIN_EMAIL and FIXLOCAL_ADMIN_PASSWORD.

## Booking and offers
1. Verify unapproved tradespeople do not appear in search and cannot be booked.
2. Create a booking with the customer's service address and an explicit positive offer amount.
3. Submit a counter-offer. Confirm the booking price does not change until the other participant accepts the latest offer.
4. Confirm older offers cannot be accepted and a tradesperson cannot bypass a customer's pending response using direct Accept.
5. Complete a booking and verify completedJobs increments, currentBookingId is cleared, and a tradesperson who was OFFLINE is not forced online.

## Chat, disputes, payments and WebSockets
1. Confirm only booking participants can fetch a conversation, messages, attachments, and booking disputes.
2. Confirm reporterId supplied by a client is ignored; the authenticated participant is recorded.
3. Confirm only the customer who owns a booking can initiate/authorize demo payment and only an admin can record capture/refund.
4. Confirm payment amount must equal the agreed booking price and transitions follow INITIATED → AUTHORIZED → CAPTURED → REFUNDED.
5. Attempt STOMP CONNECT without a token and SUBSCRIBE to another user's notification, booking, location, and chat topics. Each must be rejected.
6. Confirm booking participants can subscribe to their own live location and chat topics.
7. Confirm attachment responses never expose server storage paths.

## Frontend and operations
1. Refresh a protected dashboard route; auth must restore the stored session before redirect decisions.
2. Toggle the sidebar while viewing a form; local page state must remain intact.
3. Verify a 401 from a protected API clears the local session.
4. Confirm frontend .env.example uses VITE_WS_BASE_URL with an http:// URL.
5. Verify CORS and SockJS work from configured production origins.
6. Verify uploads above 5 MB return 413 and malformed JSON/enum values return 400.
7. Confirm booking address, city, price and coordinates are saved correctly; location updates write lastKnownLatitude/Longitude.

## Limitations
- Password reset is intentionally disabled until an email-delivered, single-use, expiring reset token is implemented.
- Payment tracking is simulated only. No payment gateway or escrow is integrated.
- Search's secondary filters are applied after loading all city/occupation matches. Pagination is accurate but this approach may need a geospatial query/index for scale.
- Run backend tests and frontend build/lint before merging.


## Deferred production items

The following are not claimed as complete: HttpOnly cookie/CSRF token storage migration, secure email reset tokens, real payment gateway/escrow, booking scheduling, real-time chat/notification UI subscriptions, atomic review-average aggregation, indexed geo search at scale, and replacing/contracting external free geocoding/routing services.
