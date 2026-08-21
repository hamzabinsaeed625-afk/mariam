# PRIVATECHAT - Android-First Private Messaging App

A fast, beginner-friendly, secure, Android-first private messaging app built with **Kotlin**, **Jetpack Compose**, **Supabase (PostgreSQL, Auth, Storage, Realtime)**, **WebRTC**, and **AES-256-GCM End-to-End Encryption**.

---

## 🚀 Key Features

1. **User Registration & Login**: Secure Supabase Auth with password hashing, username handles, and zero-exposure email storage.
2. **Profile & Online Status**: User handles, custom display names, live online/offline indicators.
3. **Username Search**: Find and connect with users instantly by exact or partial username.
4. **1-to-1 End-to-End Encrypted Text Messaging**: Messages are encrypted on-device before being saved to Supabase; zero-knowledge server storage.
5. **Sent / Delivered / Read Receipts**: Live status tracking with real-time indicators.
6. **Encrypted Image Sharing**: Send photos with AES-256 encrypted payloads.
7. **Voice Messages**: Record and play back audio voice notes with progress waveform.
8. **WebRTC Voice & Video Calling**: Peer-to-peer encrypted calling with camera switching, mute, speakerphone, and live duration timer.
9. **Privacy-Safe Push Notifications**: Notifications state "New message" without exposing plaintext contents in system notifications.
10. **Block Users**: Block/unblock contacts with local and server enforcement.
11. **Dark & Light Mode**: High-contrast, privacy-focused emerald/navy palette.
12. **Safety Number Verification**: Cryptographic key fingerprint check for peer identity verification.

---

## 🛡️ Security Architecture

- **Encryption Protocol**: AES-256-GCM authenticated encryption with unique 12-byte IVs per message.
- **Key Derivation**: PBKDF2 with SHA-256 and salt per conversation.
- **Zero-Knowledge Backend**: Supabase only receives encrypted ciphertexts, never plaintext.
- **Row Level Security (RLS)**: PostgreSQL policies prevent unauthorized data access.
- **No Service Role Keys in Client**: Client uses publishable anon key only.

---

## 📦 Supabase Setup Instructions

1. Create a free project at [supabase.com](https://supabase.com).
2. Go to the **SQL Editor** in your Supabase dashboard.
3. Copy and run the entire contents of `supabase_schema.sql` included in this repository.
4. Go to **Project Settings > API** and copy:
   - **Project URL** (e.g. `https://xxxxxx.supabase.co`)
   - **Anon / Public Key** (e.g. `eyJhbGciOi...`)
5. In the PRIVATECHAT app:
   - Navigate to **Settings > Supabase Cloud Backend > Configure**.
   - Paste your URL and Anon Key and tap **Save & Connect**.

---

## 📱 Build & Verification

The app compiles using modern Android Gradle toolchain with Jetpack Compose Material 3.
