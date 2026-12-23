# Native Android client

This module is being migrated from the previous WebView wrapper to a native Java application.

Current milestone:
- Native Arabic authentication screens.
- Supabase Auth email/password requests over HTTPS.
- Session stored in private Android SharedPreferences.
- Supabase publishable key only; no service-role key in the APK.

Next milestones:
1. Complete profile creation and device-bound ECDH identity key setup.
2. Build conversations, members, and encrypted message repository.
3. Add Supabase Realtime subscriptions and typing/presence.
4. Add Storage uploads, FCM push notifications, and WebRTC calls.
