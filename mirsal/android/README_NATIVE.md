# Mirsal Native Android

The Android client is a native Java application. It does not use WebView.

## Implemented native screens and flows

- Arabic RTL authentication with Supabase email/password, sign-up metadata (display name and handle), email OTP verification, and password recovery email request.
- Profile bootstrap, P-256 ECDH identity, password-derived AES-GCM private-key backup, ECDH/HKDF conversation-key wrapping, and AES-GCM message encryption.
- Conversation list, user search by 5-digit Mirsal ID or handle, direct chats and groups created atomically with per-member wrapped keys, realtime message refresh, and encrypted image attachments.
- Native conversation header and information panel; reply shortcut, edit/delete own messages, and report incoming messages.
- Text and image statuses, 24-hour expiry from the database, status privacy, status viewer, and status deletion.
- Profile name/handle/bio editing and private avatar upload, blocked-user list/unblock, device registry list/removal (remote token revocation is not yet implemented), support tickets, in-app notifications, and logout.
- Admin-only console (verified admin identity enforced in Supabase RLS) for reports, support replies, app settings and audit log.
- Seven color themes, dark/light/automatic mode, local wallpaper selection, three button styles, three font sizes, and sound preference.
- Private Supabase Storage buckets for status images (RLS follows visible status rows) and profile avatars (owner upload/delete, authenticated reads).

## Build

GitHub Actions workflow: `.github/workflows/mirsal-native-ci.yml`

The workflow produces a debug APK artifact. A successful CI build proves compilation only; it does not prove runtime behavior on physical devices.

## Not yet complete / not to be represented as working

- Native WebRTC voice/video calling and TURN relay.
- FCM push delivery and token registration.
- Google sign-in and the original admin setup-code flow.
- Full group administration (roles, member management, group ownership transfer).
- Full voice-note waveform/player UI, emoji/reaction picker, full typing/presence and read/delivery receipts.
- Full status receipt analytics and account deletion flow.
- Full admin/developer dashboard parity (announcement/maintenance controls, health checks, diagnostics and remaining moderation tools).
- Recovery/device transfer hardening, key rotation and forward secrecy.
- Two-account and physical-device end-to-end testing.

No service-role key is embedded in the client. Do not merge this branch to production until the remaining gates in `NATIVE_UI_PARITY.md` are passed.
