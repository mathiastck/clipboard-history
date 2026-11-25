# Repository Version & Project Structure Clarification

**Date**: 2026-11-24  
**Package Name**: `com.mattkanninen.cliphistory`  

---

## 1. Directory Path & Version Disambiguation
- **Active Working Copy**: `/Users/kanninen/AndroidStudioProjects/PixelClipHistory` (contains the active `:app` module for `ClipboardHistory`).
- **Root Gradle Fix**: A root `local.properties` file has been established pointing directly to the local Android SDK (`/Users/kanninen/Library/Android/sdk`), resolving previous missing SDK location errors when building from root.
- **Git Status**: Working directory is clean and in sync with `origin/main`.

---

## 2. Share-Target Receiver Implementation Summary (Nov 24, 2026)
`ClipboardHistory` is now registered to accept **ALL** Android share intents from the system share sheet across all MIME types (`*/*`).

### Registered Intent Filters (`AndroidManifest.xml`)
- `android.intent.action.SEND` with `<data android:mimeType="*/*" />`
- `android.intent.action.SEND_MULTIPLE` with `<data android:mimeType="*/*" />`
- Launch mode set to `singleTop` on `MainActivity` for seamless intent handling via `onNewIntent`.

### Processing Pipeline (`ClipHistoryViewModel` & `MainActivity`)
1. **Text Sharing**: Extracts `Intent.EXTRA_TEXT` and saves directly via `ClipRepository.saveClip`.
2. **Image Sharing**: Routes `image/*` stream URIs through `processSharedImage(uri)`, creating a dedicated stub path for text extraction / OCR processing.
3. **Multi-Item Sharing**: Handles `ACTION_SEND_MULTIPLE` lists of text and media stream URIs cleanly.
4. **User Feedback**: Displays Toast confirmation (`"Saved X item(s) to Clipboard History"`) upon receiving shared content.
