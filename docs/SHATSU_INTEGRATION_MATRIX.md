# Shatsu Integration Matrix

Updated: 2026-12-21
Audit stage: initial source inspection, not runtime verification.

Status key:
- **Present**: source implementation exists; quality/runtime status not independently verified in this audit.
- **Adapt**: preserve the capability but change branding, UX or product policy.
- **Audit**: inspect dependencies, lifecycle, data compatibility or policy before changing.
- **New**: Shatsu-specific implementation still needs to be designed and integrated.

| Area | Current source evidence | Initial status | Shatsu action / gate |
|---|---|---|---|
| Native Android UI | Compose app under `android/app/src/main/java/com/auralis/music/ui` | Present / Adapt | Rebrand and establish Shatsu design system; retain Compose architecture. |
| Playback | `AuralisAudioPlayer`, Media3 ExoPlayer, queue persistence, SoundStudio integration | Present / Audit | Verify state ownership, lifecycle, queue restore, audio focus and interruption behavior. |
| Background media | `AuralisMediaService`, Media3 MediaLibraryService/MediaSession | Present / Audit | Verify foreground service and lock-screen controls on physical devices; don't equate source presence with proven reliability. |
| YouTube Music catalog | Search repository, InnerTube/NewPipe-related network stack, artist/album/playlist models | Present / Audit | Sole active catalog direction. Review unofficial endpoint resilience, regional behavior, attribution and legal/policy risks. |
| Direct audio resolution | `AudioStreamResolver`, `InnerTubePlayerResolver`, `NewPipeDownloader` | Present / High-priority audit | Do not modify until full flow, fallback, token/cipher handling and platform/policy constraints are understood. No DRM/Premium bypass or stream proxying additions. |
| YouTube Data API | `YouTubeDataApiClient` for authenticated channel/playlist data | Present / Audit | Separate official API use from music playback. Review OAuth scopes, API key configuration and quota. |
| Spotify catalog | `CatalogSearchRepository`, `CatalogSettingsStore`, `SpotifySession`, Spotify API/importers | Present / Deprecate from active UI | Remove selectable Spotify catalog/provider only after tracing imports, metadata IDs, existing playlists and data migration. |
| Audius | Not established in the initial Auralis source scan | Unknown | Search full source tree before concluding absent; never reintroduce as an active provider. |
| Lyrics | `LyricsClient`, provider adapters, TTML/LRC parsing, sync/alignment engine, Compose renderers | Present / Adapt | Preserve sync pipeline and provider credits; bring Shatsu lyric presentation and mod identity. |
| Listen Together | `ListenTogetherManager`, room controller/cloud/socket, queue and permissions | Present / Adapt | Preserve protocol and recovery semantics; rebrand and simplify room flows. |
| Account/cloud sync | Firebase Auth/Firestore and Connect/Cloudflare service configuration | Present / High-priority audit | Preserve data. Map production/staging endpoints, account compatibility and local build gates. No live changes. |
| Library/downloads | Room database, DAOs, download manager/workers, queue/history stores | Present / Adapt | Audit schema, storage behavior, provider-specific metadata and offline states before migration. |
| Sound Studio | `SoundStudio`, `StudioProcessor`, effects and mixer integrated with player | Present / Audit | Map DSP chain, supported effects, audio-session ownership, CPU/battery cost and UI settings. |
| Adventuring Ambient | No dedicated Shatsu ambient engine found in initial module scan | New | Design independent native audio subsystem, scheduler, scene manifests, mix controls and licensed sound asset pipeline. |
| Appearance/themes | Compose theme and appearance settings, artwork palettes, glass effects, motion settings | Present / Adapt | Define Shatsu tokens, restrained glass, lavender/violet identity, compact navigation and battery/reduced-motion modes. |
| Listening stats/Wrapped | Stats repositories, playback event DAO, history and Wrapped UI | Present / Audit | Retain real event-based stats; confirm privacy, persistence and sync semantics. |
| Music recognition | Recognition manager and signature generation in source tree | Present / Audit | Keep only if useful and permissions/UX are clear; don't request microphone access without explicit feature use. |
| Android Auto / car | Media service, automotive descriptors and car-specific browsing files | Present / Audit | Preserve media-session integration; verify automotive navigation separately. |
| Discord integration | Discord Social SDK code and ignored local SDK files | Present / Audit | Decide whether this is a Shatsu feature; document optional SDK build requirements and never commit proprietary SDK files. |
| Windows/macOS desktop | Compose Multiplatform `:windows`, `:windows-core`, shared modules | Present / Defer decision | Android is primary. Avoid desktop feature expansion until Android scope is integrated. |
| Build & CI | Gradle monorepo, Android workflow, local configuration requirements | Present / Audit | Map exact secrets/config gates; no APK until consolidated QA. |
| Tests | Android unit/instrumentation tests, media/lyrics/sync/device test sources | Present / Audit | Inventory existing test coverage and identify which tests need device/runtime credentials. |

## Configuration and release gates found

- Android Gradle config requires production WSS and HTTPS endpoint properties for Connect, library sync, account sync and Together sync.
- Google web client ID, YouTube API key, Spotify client ID/secret and lyrics publishable key are read from environment/local configuration. Never commit local values.
- `google-services.example.json` exists; actual local Firebase configuration is ignored. Never invent a Firebase project or use production credentials for tests.
- Discord SDK headers/libraries are locally supplied and ignored. Treat this as an optional proprietary SDK dependency until its build behavior is confirmed.
- Android manifest declares network, wake lock, media playback foreground service, data sync, notifications, microphone and audio settings permissions. Audit permission rationale and runtime prompts before changing them.
- `android:usesCleartextTraffic="true"` is currently enabled in the manifest. Security review must determine whether it is still required and constrain it if possible; do not change blindly without tracing local endpoints and networking.
- Upstream AGENTS.md contains extensive desktop-specific packaging instructions and a prescribed Android build process. Preserve it.

## High-priority unknowns before implementation

1. Full audio stream resolution path and whether it relies on unsupported/unofficial behaviors.
2. Whether current player uses direct native stream, WebView fallback, or both in normal playback and under failure conditions.
3. Exact Firebase/Connect production and staging ownership, configuration, account migration state and whether any endpoint is mandatory for normal UI.
4. Whether Spotify import data is stored in a way that can be migrated or retained after removing Spotify from active product UI.
5. Existing app icon, name, application ID, package and signing compatibility implications of rebranding.
6. Sound Studio effect graph, DSP threading and how it shares ExoPlayer audio processing.
7. Full test inventory and which tests require Firebase, Discord SDK, real devices or production-like endpoints.
8. Asset licenses and upstream attribution requirements for bundled artwork, audio, fonts and media.

## Audit rule

This matrix is not a certification that any feature works. Source presence is not runtime verification. Each area must have a traced user flow, lifecycle/data review, dependency/config review and appropriate tests before it is marked integrated.
