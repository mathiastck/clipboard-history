# Postmortem: Local Bundle vs. GitHub Remote Discrepancy

**Date**: 2026-11-24  
**Project**: ClipboardHistory (`com.mattkanninen.cliphistory`)  
**Document**: `docs/git-remote-discrepancy-postmortem.md`  

---

## 1. Executive Summary
During development, an older, pre-hackathon version of the `ClipboardHistory` codebase was temporarily loaded and built because the local Git repository's `origin` remote was pointing to a local Git bundle (`/Users/kanninen/AndroidStudioProjects/PixelClipHistory.bundle`) at commit `8690667`, rather than the official GitHub remote (`https://github.com/mathiastck/clipboard-history.git`).

---

## 2. Root Cause Analysis
- **Remote Configuration**: Running `git remote -v` revealed:
  ```text
  origin  /Users/kanninen/AndroidStudioProjects/PixelClipHistory.bundle (fetch)
  origin  /Users/kanninen/AndroidStudioProjects/PixelClipHistory.bundle (push)
  ```
- **Local Branch HEAD**: `8690667` (*"Rename app display name to ClipboardHistory"*).
- **GitHub Branch HEAD**: `10f3b62` (*"first commit after Meta AI Hackathon"*).
- **Impact**: The app built from `8690667` lacked key features present in `10f3b62`:
  - **Category Chips**: Default `["All", "Unpinned", "Pinned"]` chips were missing (only showed static `["All", "Text", "URL", "Code"]`).
  - **Bubbles & Overlay Service**: TopBar `MoreVert` menu with Bubbles toggling and `OverlayWindowService` integration was absent.
  - **Manual Add Clip Input**: Dedicated `"Add a clip..."` field with `Send` action was missing.
  - **Auto-Scroll Behavior**: Auto-scrolling to new clips on top was missing.

---

## 3. Resolution & Remediation
1. **Remote Origin Re-alignment**:
   Updated the Git remote `origin` to the canonical GitHub URL:
   ```bash
   git remote set-url origin https://github.com/mathiastck/clipboard-history.git
   git fetch origin
   ```
2. **Codebase Alignment**:
   Local `main` branch aligned to `origin/main` (`10f3b62`).
3. **Feature Integration**:
   Re-applied new features cleanly on top of `10f3b62`:
   - **Expandable Multiline Text Editor**: Expands to ~45% height (`fillMaxHeight(0.45f)`) with `animateContentSize()` when typing notes.
   - **Category Tab Rename**: Renamed `"Code"` tab to `"SECURE"` across entities, viewmodel, and UI chips.
   - **Share Target Intent Filters**: Added `ACTION_SEND` and `ACTION_SEND_MULTIPLE` for all MIME types (`*/*`).
