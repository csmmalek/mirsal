# Mirsal Android — Native UI parity specification

This document is the implementation contract for the native Android client. The web application is the source of truth for product behavior and visual language; this is not permission to replace it with a generic chat UI.

## Source of truth

Web application:
- `mirsal/src/App.tsx`
- `mirsal/src/index.css`
- `mirsal/src/themes.ts`
- `mirsal/src/components/AuthGate.tsx`
- `mirsal/src/components/SidebarNav.tsx`
- `mirsal/src/components/ConversationList.tsx`
- `mirsal/src/components/ChatWorkspace.tsx`
- `mirsal/src/components/StatusPanel.tsx`
- `mirsal/src/components/CallOverlay.tsx`
- `mirsal/src/components/SettingsModal.tsx`
- `mirsal/src/components/SideModals.tsx`
- `mirsal/src/components/DevModals.tsx`
- `mirsal/src/components/ChatInfoModal.tsx`

Backend source used to define behavior:
- `mirsal/worker/index.ts` (routing: /ws, /api/*, static assets)
- `mirsal/worker/api.ts` (API contracts and authorization)
- `mirsal/worker/hub.ts` and `mirsal/worker/realtime.ts` (live events)
- `mirsal/worker/db.ts`, `schema.ts`, `types.ts`

## Visual language to preserve

- RTL-first Arabic interface; Cairo / IBM Plex Sans Arabic typography.
- Dark default with the Neon theme: deep violet-black background, layered dark surfaces, purple accent. Preserve all seven themes (Neon, Sky, Nature, Night, Pink, Gold, Pearl) and light/dark/automatic mode.
- Rounded 14–28dp surfaces, glass-like translucent panels, restrained borders and shadows, clear hierarchy, consistent iconography.
- Native Android layouts and controls only. No WebView, no remote HTML, no browser-based rendering.
- Phone layout uses a bottom navigation bar; conversation list and chat become separate full-screen destinations with a clear back action. Larger screens may use a split list/chat layout.
- Use real avatars, initials fallback, online indicators, unread badges, typing indicators, message delivery/read marks, and status rings. Do not replace these with generic buttons.

## Required screen parity

1. Authentication: login/register switch, email/password, display name, unique handle and availability, email verification code, admin setup-code path, Google sign-in and its unlock/register states, inline validation and loading/error states.
2. Main shell: app identity, navigation for Chats and Status, profile entry, unread badges, notification indicator, theme persistence.
3. Chats: live connection state, search, All/Unread filters, new-chat action, conversation avatar/title/last-message preview/time/unread badge, message type previews, typing and online state.
4. Conversation: peer/group header, online/last-seen/typing, call and video actions, chat info, date separators, grouped bubbles, outgoing delivery/read state, reply/edit/delete/report/retry actions, emoji picker, image/audio/file attachments, recording UI, encrypted-message indicators and wallpaper.
5. Status: own status composer (text and image), background palette, 24-hour expiry, contact status rings, fresh/seen groups, viewer progress, view receipts and privacy.
6. Profile and settings: avatar/name/handle/UID/bio, account edit, privacy, blocked users, devices, notifications, support, sound, theme mode, color theme, button style, font scale, wallpaper, logout and account deletion.
7. Chat info and devices: member list, safety fingerprint / encryption details, block/report controls, active device sessions and revoke actions.
8. Developer/admin: settings and registration switch, announcement/maintenance, audit log, reports, health checks and error diagnostics, only for authorized admin identity.
9. Calls: incoming/outgoing voice/video states, encrypted-call indicator, peer identity, timer, mute, camera, speaker, accept/reject/end controls.

## Backend migration rule

Every user-facing action must call the matching Supabase repository/RPC/Realtime/Storage implementation. Do not leave a screen as a decorative mock. Preserve the original endpoint semantics, validation, privacy, membership checks, unread behavior, and encryption boundaries. Never ship a Supabase service-role key in the Android application.

## Acceptance gates

- Screen-by-screen comparison against the live Mirsal web application at phone dimensions.
- No WebView or embedded browser.
- All controls either work end-to-end or are explicitly disabled with a clear reason; no fake success toasts.
- Arabic RTL, keyboard resize, system bars, accessibility labels, loading/empty/error states, and dark/light themes verified.
- CI debug build plus runtime tests on at least two Android devices/accounts for messaging, media, statuses, privacy and Realtime.
- Do not mark the PR production-ready until voice/video, push notifications, account recovery, key rotation/forward secrecy, and multi-device tests are complete.
