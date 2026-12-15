# VESPER 0.3.0 — NOCTURNE
Compose mobile redesign · OBSIDIAN Rust/JNI · Android Media3.
Search: open Blender films (CC BY), Apple US store metadata, TVmaze (CC BY-SA), optional TMDB API Read Access Token and configured HTTPS JSON catalogs. Search results distinguish metadata and actual playback. Apple and TVmaze entries link to their sites; they do not supply full video. TMDB attribution in settings. Open films have creator attribution and project link. Network availability is not guaranteed. Automatic source ranking checks HTTPS responses, then tries alternatives on pre-ready playback failures. No DRM circumvention or arbitrary site extraction.
Custom JSON entries: title, url, note; optional original, year, kind, poster, alternatives (array of same-title HTTPS streams). Matching metadata requires exact normalized title and year. Only add authorized sources.
## Build
GitHub Actions → Build VESPER APK → Artifacts → VESPER-APK. Debug build, signing key may differ; uninstalling the old build deletes local data. Full permanent signing, episodes, custom player overlay, TV UI and hardware tests are not included yet.
