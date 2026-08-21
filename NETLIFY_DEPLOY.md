# Deploying Maryam to Netlify

This repository contains both the **Native Android (Kotlin & Jetpack Compose)** app and the **Standalone Web Application (React + TypeScript + Tailwind CSS)**.

The project is pre-configured with `netlify.toml` for automatic zero-configuration deployment to Netlify.

---

## 🚀 Option 1: 1-Click Git Deployment (Recommended)

1. Push or import this repository to your **GitHub / GitLab / Bitbucket** account.
2. Log in to [Netlify](https://app.netlify.com/).
3. Click **"Add new site" > "Import an existing project"**.
4. Select this repository.
5. Netlify will automatically detect the settings from `netlify.toml`:
   - **Base directory**: `web`
   - **Build command**: `npm run build`
   - **Publish directory**: `dist` (or `web/dist`)
6. (Optional) In **Site configuration > Environment variables**, add:
   - `VITE_GEMINI_API_KEY`: Your Google Gemini API Key
7. Click **"Deploy Maryam"**.

Your web app will be live at `https://your-site-name.netlify.app`.

---

## 💻 Option 2: Deploying via Netlify CLI

If you have the Netlify CLI installed on your machine:

```bash
cd web
npm install
npm run build
netlify deploy --prod --dir=dist
```

---

## 📱 Features Included in the Web Version

- **End-to-End Encryption**: Authenticated AES-256-GCM cipher with PBKDF2 key derivation using the Web Crypto API (`window.crypto.subtle`).
- **Maryam AI Companion**: Gemini 1.5 Flash integration with chat assistance, smart replies, message polishing, and search grounding.
- **WebRTC Voice & Video Calls**: Peer-to-peer audio and video calling with microphone/camera stream toggling and timer.
- **Voice Notes**: In-browser audio recording simulator with direct encrypted transmission.
- **Modern Responsive Layout**: Full desktop dual-pane and mobile single-pane adaptive views with custom dark obsidian & cyan palette.
