# VESPER 0.2.1 — Eclipse
Android personal cinema · OBSIDIAN Engine Rust/JNI.
Local files, direct HTTPS media, built-in open-film sample list, user-managed HTTPS JSON catalogs and website bookmarks (external browser). No required account or own server. Network diagnosis and playback retry.
## Catalog format
A UTF-8 HTTPS JSON endpoint returning an array or {"videos":[...]}.
Example:
```json
[{"title":"Big Buck Bunny","url":"https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4","note":"Blender Foundation"}]
```
Only use sources you have permission to access. No generic website extraction. Catalogs and URLs are stored on device. External services can see requests.
## Build
GitHub Actions → Build VESPER APK → Artifacts → VESPER-APK. Debug build, signing key may differ between runs; uninstalling the prior build removes its local data.

Playback diagnostic update: Mux HLS alternate demo, independent Google/Mux probes, 25-second buffering watchdog and retry. Device testing pending.
