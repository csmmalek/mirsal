# Mirsal — Supabase and native Android migration

## Backend replacement
- Cloudflare D1 data model is recreated in Supabase Postgres.
- Supabase Auth replaces the custom Worker authentication endpoint.
- Cloudflare Durable Object messaging transport is replaced by Supabase Realtime WebSocket subscriptions and Postgres Changes.
- D1 attachment rows are replaced by a private Supabase Storage bucket.
- Worker-side notification fan-out is replaced by database triggers and in-app notification rows.
- The previous Cloudflare deployment is intentionally left untouched.

## Android client
The Android module is now a native Java application, not a WebView wrapper.

Implemented in this migration branch:
- Arabic native sign-in and sign-up screens.
- Supabase Auth session persistence and token refresh.
- Profile bootstrap on sign-up.
- Device-side P-256 ECDH identity keys.
- Password-derived AES-GCM protection for the private-key backup.
- ECDH/HKDF conversation-key wrapping and AES-256-GCM message encryption.
- User search by 5-digit Mirsal ID or handle.
- Direct conversation creation and encrypted text messages.
- Conversation history loading.
- Supabase Realtime message subscriptions and heartbeat.
- Unread counters and in-app notifications.
- Encrypted image upload/download through private Supabase Storage.

## Security
- Only the Supabase publishable key is embedded in the Android client. No service-role key is shipped.
- RLS is enabled on all public application tables.
- Anonymous role has no application-table data privileges.
- Private identity-key backups are readable only by their owner.
- Message bodies and uploaded image bytes are encrypted on the device before storage.
- Membership authorization helper lives in the non-exposed private schema.
- App settings and admin audit tables are not accessible to ordinary mobile clients.

## Remaining production work
- Native voice/video calling and TURN configuration.
- FCM push notifications; requires Firebase project credentials and Supabase Edge Function secrets.
- Group chat administration, message receipts, edits/deletes, and full attachment types.
- Status privacy/contacts model and complete status UI.
- Account recovery/device transfer hardening, key rotation, and forward secrecy.
- Full runtime tests on physical Android devices and multi-user end-to-end tests.
