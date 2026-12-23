# Mirsal — Supabase migration

- New Supabase project: `rykfnkdyxodqyttwheux` in `eu-central-1`.
- Postgres schema and RLS deployed through migrations.
- D1 is being replaced by Postgres.
- Worker auth is being replaced by Supabase Auth.
- Durable Object realtime is being replaced by Supabase Realtime (Broadcast and Presence).
- D1 attachment rows are being replaced by a private Storage bucket.
- Android WebView is being replaced by a native Java Android application.

## Security
- The APK contains only the Supabase publishable key, never a service-role key.
- All application tables have RLS enabled.
- Private E2EE identity-key backup is isolated in an owner-only table.
- Message content remains ciphertext; the backend stores ciphertext and IV.
- Admin settings and audit tables are not exposed to ordinary mobile clients.

## Implementation status
Database schema and RLS foundation are deployed. Native Supabase authentication UI is the first Android milestone. Profile/key onboarding, conversations, realtime, notifications, media, and WebRTC are not yet complete. The Cloudflare deployment remains untouched.
