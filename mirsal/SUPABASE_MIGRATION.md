# Mirsal — Supabase and native Android migration

## Backend replacement
- Cloudflare D1 data model is recreated in Supabase Postgres.
- Supabase Auth replaces the custom Worker authentication endpoint.
- Cloudflare Durable Object messaging transport is replaced by Supabase Realtime WebSocket subscriptions and Postgres Changes.
- D1 attachment rows are replaced by a private Supabase Storage bucket.
- Worker-side notification fan-out is replaced by database triggers and in-app notification rows.
- The previous Cloudflare deployment is intentionally left untouched.

## Android client

The Android module is a native Java application, not a WebView wrapper.

Implemented in this migration branch:
- Native Arabic login and registration, Supabase Auth, sign-up profile metadata, email OTP verification, and password recovery email request.
- Profile bootstrap, device-side P-256 ECDH identity keys, password-derived AES-GCM private-key backup, ECDH/HKDF conversation-key wrapping, and AES-256-GCM message encryption.
- Native chat list, user search, direct chats and groups created atomically through RLS-enforced RPCs, conversation info, realtime message subscriptions, reply shortcut, message editing/deletion/reporting, unread counters, and in-app notifications.
- Encrypted image and generic file messages, plus recorded audio attachments, through the private `mirsal-media` bucket.
- Text and image statuses, privacy control, status viewer and deletion through a separate private `mirsal-statuses` bucket.
- Profile name/handle/bio editing and private avatar storage, blocked-user management, device registry registration/list/removal (remote token revocation is not yet implemented), support tickets, notification history, and logout.
- Admin-only console for report moderation, support replies, app settings and audit history; admin identity is enforced by Supabase RLS.
- Seven color themes, light/dark/automatic mode, local wallpaper, button styles, font scale, and sound preference.

## Remaining production work

- Native voice/video calls and TURN relay configuration.
- FCM push delivery and push-token lifecycle.
- Google sign-in and the admin setup-code flow.
- Full group administration and role/member management.
- Audio recording, general file attachments, emoji/reaction picker, full typing/presence, and delivery/read receipts.
- Full status view receipts and account deletion flow.
- Admin/developer dashboard parity.
- Account recovery/device-transfer hardening, key rotation, and forward secrecy.
- Physical-device and two-account end-to-end tests. A successful GitHub Actions build is compilation evidence only, not a runtime test.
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
- Image statuses and detailed status-viewer UI.
- Account recovery/device transfer hardening, key rotation, and forward secrecy.
- Full runtime tests on physical Android devices and multi-user end-to-end tests.
