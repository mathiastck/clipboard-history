# Long Press Context Menu Proposals & Feature Roadmap

**Date**: 2026-11-24  
**Project**: ClipboardHistory (`com.mattkanninen.cliphistory`)  

---

## 1. Current Active Long Press Menu Features
Long pressing any clip card performs a immediate copy to system clipboard with a toast notification, followed by presenting a context menu:

- 🔒 **SECURE THIS**: Tags/secures clip and moves it exclusively to the `SECURE` tab (hiding it from `All`/`Unpinned`/`Pinned`).
- 📌 **Pin Note / Unpin Note**: Toggles sticky retention (redundant with pin icon).
- ✏️ **Edit Note**: Loads note content into the expandable multiline scratchpad for live editing.
- 📤 **Share Note**: Launches Android system share sheet (`ACTION_SEND`) to share text to other apps.
- 📋 **Copy to Clipboard**: Re-copies text with toast feedback.
- 🗑️ **Delete Note**: Permanently removes clip from Room database (redundant with trash icon).

---

## 2. Proposed Additional Long Press Menu Options

### A. Text Transformations & Utility
1. 🧹 **Clean / Format Text**:
   - Strip extra line breaks, trim leading/trailing whitespace, normalize spaces.
   - Format raw JSON / XML strings nicely into readable indented text.
2. 🔠 **Case Converter**:
   - Toggle UPPERCASE, lowercase, or Title Case.
3. 🔗 **Extract Entities**:
   - **Extract Links**: Pull out embedded HTTP/HTTPS URLs from long text block into a separate URL clip.
   - **Extract Emails / Phone Numbers**: Isolate contact info with a single tap.

### B. Security, Privacy & Lifecycle
4. ⏱️ **Set Auto-Delete Expiry**:
   - Set expiry timer for sensitive clips: *Delete in 1 hour*, *24 hours*, *7 days*.
5. 🔏 **Mask / Conceal Content**:
   - Obfuscate clip text in the list UI (e.g. `••••••••1234`) while preserving full text on copy.
6. 🏷️ **Tag / Category Assign**:
   - Assign custom tag (Work, Personal, Code, Project X) for quick filtering.

### C. System & Smart Integration
7. 🔍 **Search Web**:
   - Launch browser search query directly for the clip content.
8. 🌐 **Translate Text**:
   - Send clip text to Android system text-translation intent or local AI model.
9. 🔊 **Read Aloud (TTS)**:
   - Use Android `TextToSpeech` engine to read clip content out loud.
10. 📷 **Run Image OCR**:
    - For shared image clips (`[Image Text / OCR Stub]`), invoke on-device ML Kit text recognition to replace image URI with recognized text.
//TODO post this file to the bus and sharead drive
