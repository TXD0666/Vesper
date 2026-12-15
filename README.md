# VESPER 0.4.0 — ECLIPSE REBORN (development)
Branch eclipse-reborn; main remains NOCTURNE.
- Local bilingual discovery index + online Wikidata CC0, TVmaze CC BY-SA, optional personal TMDB token and existing authorized JSON catalogs. Apple store links only. Search native ranking uses Rust JNI with fallback; tests included. Index entries do not provide media.
- Home uses real online metadata and locally authored title-card placeholders when no permitted artwork is supplied. TMDB token required for TMDB movie images/trending. TVmaze images are sourced from its API. No fabricated ratings or sources.
- OBSIDIAN OPTICS: themes, reduced-effects mode, glass-like panels; Compose blur on the artwork layer on API 31+, tint fallback below that; not a full scene-wide live glass compositor.
- Existing Media3 controls preserved; branded overlay, speed, external player, PiP where supported, bounded startup/rebuffer and same-title alternative URLs. Playback only for local, openly licensed or authorized streams; metadata alone is not playable.
- No own server or app telemetry; third-party requests are sent to selected providers. TMDB token stored locally as before.
- Still requires build and physical device testing. Persistent signing, full episode navigation, downloads, adaptive per-image palette, full graphics compositor, all-Rust networking, complete custom source UI and recommendations are not finished.
Build: GitHub Actions → Build VESPER APK → select eclipse-reborn branch. APK is a debug build; signature can differ from prior APK. Do not remove installed version before backing up any important local data.

Local metadata cache (7 days, 24 query slots), watchlist, library filters and poster metadata migration included. Cached entries do not contain playable remote links; detail opening refreshes authorized source matching. Permanent signing is optional through GitHub Actions repository secrets VESPER_KS_B64, VESPER_KS_ALIAS, VESPER_KS_PASSWORD, VESPER_KEY_PASSWORD; no key is created or committed. Without secrets, build remains debug-signed. An existing app signed with another key cannot be updated in place.
