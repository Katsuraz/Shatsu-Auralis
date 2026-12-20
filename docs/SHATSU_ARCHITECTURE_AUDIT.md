# Shatsu Architecture Audit

Updated: 2026-12-21
Repository: `Katsuraz/Shatsu-Auralis`
Branch: `shatsu/product-foundation`
Audit status: **Initial source-level map complete; subsystem deep dives remain open.**
Runtime status: **Not verified. No APK was built.**

## 1. Executive summary

Auralis is a substantial Kotlin/Jetpack Compose Android application with a shared Kotlin module and a separate Compose Multiplatform desktop implementation. The Android app is the correct primary foundation for Shatsu, but the fork is not yet a clean YouTube Music-only product. Provider selection, playlist import, metadata identity, playback matching, lyrics metadata and playlist synchronization still contain Spotify-specific paths.

The architecture should be adapted in place rather than replaced wholesale. The highest-risk areas are:

1. YouTube stream resolution and playback fallback behavior.
2. Provider identity and legacy playlist/library migration.
3. Local Room database migration safety.
4. Account, library sync, Listen Together and production endpoint configuration.
5. Audio engine ownership when Sound Studio and a future Ambient engine coexist.

This document records source evidence, not proof of runtime reliability.

## 2. Repository and module map

The recursive Git tree contains approximately 3,049 entries. Main application areas:

| Area | Location | Responsibility |
|---|---|---|
| Android entry point | `android/app/src/main/java/com/auralis/music/MainActivity.kt` | Activity lifecycle, launch setup, app view-model creation and Compose host |
| Application bootstrap | `AuralisApplication.kt` | App-wide initialization, connectivity, sessions, caches, sync and background managers |
| Compose app shell | `ui/AuralisApp.kt` | Destination state, lazy ViewModel creation, overlays, player sheet and app navigation |
| Android UI | `ui/**` | Home, Explore, Library, player, lyrics, profile, settings and feature screens |
| Domain and repositories | `domain/**`, `data/repository/**` | Models, use cases and repository boundaries |
| Playback | `data/service/**`, `service/AuralisMediaService.kt` | ExoPlayer, fallback engine, queue, MediaSession and notifications |
| Network/providers | `data/network/**` | YouTube Music, InnerTube, NewPipe, Spotify, lyrics and metadata services |
| Local persistence | `data/local/**`, `data/datastore/**` | Room entities/DAOs, preferences, queue and cached data |
| Downloads | `data/download/**` | Download manager, workers, metadata and playlist download flows |
| Social listening | `data/sync/**`, `data/together/**`, `connect-server/**` | Room state, Firestore compatibility, WebSocket transport and server |
| Audio effects | `studio/**` | Sound Studio settings, processors, mixer, spatial and reverb effects |
| Shared Kotlin | `shared/**` | Common models, services and selected provider/playlist logic |
| Desktop | `windows/**` | Separate desktop application and copied/shared core implementation |

The Android module is included conditionally by `settings.gradle.kts` when an Android SDK is detected. Windows, Windows core and the Discord bot are separate Gradle modules. The root Gradle project is still named `Auralis`.

## 3. Application startup and UI flow

### Startup path

```mermaid
flowchart TD
    A[Android process starts] --> B[AuralisApplication.onCreate]
    B --> C[Crash diagnostics and language]
    C --> D[Connectivity and content settings]
    D --> E[YouTube and Spotify sessions]
    E --> F[Catalog settings and local data owner]
    F --> G[Connect initialization]
    G --> H[Async playback resolver and download initialization]
    H --> I[MainActivity.onCreate]
    I --> J[Appearance and refresh-rate setup]
    J --> K[AuralisAudioPlayer singleton]
    K --> L[AppViewModelProvider]
    L --> M[AuralisApp Compose shell]
    M --> N[Home / Explore / Library and feature overlays]
```

Evidence:
- `AuralisApplication.kt` initializes connectivity, content settings/proxy, YouTube session, Spotify session, catalog settings, local data ownership, lyrics cache, Connect, stream resolver and download managers.
- `MainActivity.kt` initializes appearance before first draw, obtains the player singleton, creates the ViewModel provider and hosts `AuralisApp`.
- `AuralisApp.kt` lazily creates Search, Library, Player, Listen Together, Auth and Stats ViewModels based on current state and feature access.

### Current navigation shape

The current app shell has Home, Explore and Library as its primary tab destinations. Listen Together is opened through a sheet/overlay. Ambient and the expanded player are separate player surfaces/overlays. This is not yet the proposed Shatsu five-destination navigation.

**Decision:** Do not refactor navigation during the architecture audit. Batch 2 should map every current route, nested detail, overlay, deep link and back-stack rule before finalizing Shatsu's Listen, Search, Library, Together and Ambient hierarchy.

## 4. Playback and media-session architecture

Observed source components:
- `AuralisAudioPlayer` is a process-level player singleton and owns queue state, persistence, playback settings, audio-device observation, transitions and Sound Studio integration.
- It creates/uses Media3 ExoPlayer and a `YouTubeAudioEngine` fallback.
- `AudioStreamResolver` resolves and caches direct stream URLs, coordinates NewPipe initialization and uses InnerTube-related helpers.
- `InnerTubePlayerResolver` issues YouTube /player requests and has multiple client paths, signed-in session logic and PO-token-related code.
- `AuralisMediaService` is a Media3 `MediaLibraryService` that owns a MediaLibrarySession, notification and Android media controls.
- Queue state is persisted through `QueueDataStore`; track/library metadata also uses Room.

### Playback flow (source-level)

```mermaid
flowchart TD
    A[Search or library selection] --> B[Track and provider identity]
    B --> C[AuralisAudioPlayer queue]
    C --> D[AudioStreamResolver]
    D --> E[InnerTube / NewPipe resolution]
    D --> F[YouTubeAudioEngine fallback]
    E --> G[Media3 ExoPlayer]
    F --> H[WebView-backed playback path]
    G --> I[Sound Studio processors]
    H --> J[Playback state bridge]
    I --> K[AuralisMediaService / MediaSession]
    J --> K
    K --> L[Notification, lock screen and system controls]
```

This diagram is a high-level source map. Exact handoff sequencing, ownership of callbacks, failure states, audio focus, process recreation and service/player lifetime still require a focused call-graph audit.

### High-priority safety and policy gate

The current stream resolver includes direct stream resolution, signature/cipher handling and client fallback behavior. Some comments and branches explicitly describe premium audio itags, signed-in clients and PO tokens.

**No new bypass or circumvention behavior will be added.** Before any playback modification, map the full call graph and assess the relevant service terms, access-control boundaries, and allowed playback methods. Do not add DRM/Premium bypass, proxying, hidden ad blocking or access-control evasion. The existence of source code is not an approval to extend every mechanism.

## 5. Catalog and provider architecture

### Current state

- `CatalogSettingsStore` persists a selected catalog source: YouTube Music or Spotify.
- Android `CatalogSearchRepository` delegates to YouTube by default, but can switch search, artist and album results to Spotify when selected and signed in.
- Spotify catalog tracks use Spotify identities and are resolved to YouTube playback by the existing matching path.
- `SpotifySession` persists Spotify cookies/tokens and account metadata in private SharedPreferences.
- Spotify playlist import, incremental import, library access, playlist sync and artwork/canvas helpers exist.
- `AudioStreamResolver` restores prior recording matches from preferences with keys including `sp_` and `spotify:`.
- Lyrics schema includes a `spotifyTrackId` field.
- The source tree contains 38 Spotify-named paths across Android, shared, desktop and tests.
- The source tree scan found zero Audius-named paths. This is a repository-name scan, not proof that no Audius-derived data or generic integration exists.

### Product implication

Removing Spotify from the active Shatsu catalog is not a one-file UI change. Spotify is coupled to import, external IDs, track matching, playlist sync, persisted preferences and lyric metadata.

**Decision:** Preserve import and matching compatibility until a data inventory and migration strategy are complete. The active Shatsu experience can be YouTube Music-only while legacy Spotify-derived playlist records remain readable and migratable.

## 6. YouTube account and data API boundaries

`YouTubeDataApiClient` uses the official YouTube Data API v3 with OAuth bearer tokens to retrieve channel information, playlists and playlist items. This is a separate integration from the custom InnerTube/NewPipe playback/search mechanisms.

Keep these boundaries explicit:
- Official YouTube account/playlist data API.
- YouTube Music discovery/catalog requests.
- Audio playback resolution.
- Playlist import and local persistence.

Do not treat one integration's permissions, reliability or policy status as evidence for another.

## 7. Persistence and migration

### Room database

- Database: `auralis_music.db`.
- Current schema version observed: 12.
- Entities include tracks, playlists, playlist-track cross references, saved artists/albums, history, play counts, search history, lyrics, negative lyrics and playback events.
- Explicit migrations exist from versions 7 through 12.
- The builder also calls `fallbackToDestructiveMigration()`.

**Critical risk:** a missing migration path can clear local data. This is especially important before changing provider IDs, playlist models, lyric metadata or app identity. The database currently has `exportSchema = false`, so the migration review must inspect entities, converters, DAO queries and migration tests directly.

### Other persistence

- DataStore/SharedPreferences hold settings, appearance, catalog selection, queue, download metadata, Sound Studio state and session state.
- Sound Studio persists its settings bank as JSON in SharedPreferences.
- Download management has its own database/store and worker/coordinator components; do not assume every download record lives in the main Room database.
- Cloud account/library sync is separate from local persistence and needs schema/authority mapping.

**Decision:** No database version bump, provider-ID rewrite, account migration or destructive cleanup during the audit.

## 8. Listen Together and Connect

Listen Together spans:
- `ListenTogetherManager` for room membership, commands and Firestore state.
- `ListenTogetherCloud` for optional Cloudflare room-server transport.
- `TogetherRoomSocket` for WebSocket communication.
- `ListenTogetherRoomController` and ViewModel/UI for local room state and presentation.
- `connect-server/**` for server-side room and protocol logic.

The room cloud layer documents a compatibility strategy: use the configured Cloudflare room server when enabled, retain Firestore behavior for older rooms, and attempt server-first joining with Firestore fallback.

The app also has a distinct Connect subsystem for remote device/player presentation. Do not conflate Connect multi-device control with Listen Together group listening.

**Decision:** Preserve protocol and old-room compatibility. Rebrand and simplify the UX only after the protocol, server contracts, authentication and account lifecycle are mapped.

## 9. Sound Studio and audio ownership

Sound Studio is already a native Android subsystem:
- `SoundStudio` stores a current settings bank, presets and mixer configurations.
- `StudioProcessor` and processor classes provide effects including reverb, spatial processing, stage, clarity, loudness, replay gain and mixer behavior.
- `AuralisAudioPlayer` integrates Sound Studio into Media3 player construction.
- Some stage/HRTF functionality loads native or asset-backed processing resources.

**Architecture question for Shatsu:** Adventuring Ambient must be a separate audio source/mixer path, not a feature that inspects or transforms the music stream. The eventual audio design must specify how independent ambient playback coexists with the current player effects, audio focus, output routing and Android foreground-service lifecycle.

## 10. Build, configuration and external dependencies

Observed build configuration:
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, KSP 2.0.21-1.0.27.
- Android compile SDK 35, target SDK 35, minimum SDK 24.
- Java/Kotlin target 17.
- Media3 1.5.0, Room 2.6.1, DataStore 1.1.1, OkHttp 4.12.0, Coroutines 1.9.0, Firebase BOM 33.7.0.
- Android dependencies include Firebase Auth/Firestore/Realtime Database/Messaging, Google credentials, NewPipe Extractor, Rhino, Zemer Cipher modules, Coil, Haze and a local Discord Social SDK JAR.
- The local Discord SDK artifacts are referenced from `android/app/libs`; they are not ordinary Maven dependencies and must not be assumed available in a clean checkout.
- Gradle reads environment variables, root/android `.env` files and `local.properties`.
- Normal Android build configuration requires production WSS/HTTPS origins for Connect, library, account and Together sync.
- Google/YouTube/Spotify/lyrics provider configuration is passed through BuildConfig fields.
- The `syncPilot` variant has separate staging endpoint values and an application ID suffix; it is an isolated build variant, not permission to change production services.
- `google-services.json` is local and ignored; release configuration checks for it.
- `settings.gradle.kts` includes the Android app only when an Android SDK path is detected.
- The main manifest currently declares `usesCleartextTraffic="true"`; the reason and actual HTTP consumers must be mapped before tightening it.
- Manifest permissions include network, wake lock, foreground media playback/data sync/connected device, notifications, microphone, audio settings and package installation. Each permission needs a feature-to-permission justification.
- The recursive tree scan did not find a `.github/workflows/**` path. Confirm CI elsewhere or decide whether Shatsu needs a dedicated workflow later.

No secrets or local configuration values are reproduced in this document.

## 11. Existing verification assets

The repository contains substantial Android unit and instrumentation test sources, plus shared, desktop and server-side tests. Relevant named coverage includes:
- Playback resolver, queue, startup race, position preservation, UI desync and real-device playback tests.
- Lyrics provider, alignment, imported lyrics, startup speed and real-device sync tests.
- Listen Together rules, realtime, identity, sync and activity tests.
- Sound Studio unit and device tests.
- Playlist import, identity, duplicate handling, sync and download tests.
- Connect playback independence and remote presentation tests.

Presence of tests does not mean they currently pass. The final consolidated verification must distinguish unit, instrumentation, server and physical-device coverage. No tests were run during this source-only audit.

## 12. Initial architecture decisions

| Decision | Current direction | Gate |
|---|---|---|
| Android architecture | Keep native Compose + Media3 | Verify lifecycle and player state ownership |
| Desktop | Defer scope decision; Android first | Revisit after Android foundation |
| Active catalog | YouTube Music only | Separate playback policy review from catalog UI |
| Spotify | Remove from active selection; preserve legacy import/data compatibility until migrated | Provider and data migration audit |
| Audius | No source paths found in initial scan | Keep absent; no migration assumptions |
| Playback resolver | Do not extend until policy and call graph review | Deep playback audit |
| Room protocol | Preserve server and Firestore compatibility | Protocol and auth audit |
| Local data | Preserve Room and DataStore records | Explicit migration plan; no destructive fallback surprises |
| Sound Studio | Retain and adapt | DSP/audio ownership and performance review |
| Adventuring Ambient | New independent audio subsystem | Engine, service, asset-license and mixer architecture |
| Production services | No endpoint or production changes | Explicit approval required |

## 13. Remaining deep-dive checklist

- [ ] Trace full player request, engine handoff, audio focus and MediaSession lifecycle.
- [ ] Map all current destinations, nested pages, overlays, deep links and back behavior.
- [ ] Trace YouTube search, metadata, playlist import and stream-resolution call graphs separately.
- [ ] Classify every Android Spotify path and its stored ID/data contract.
- [ ] Inspect all Room entities, converters, DAOs, migration tests and destructive fallback cases.
- [ ] Map account auth, Firebase rules, Cloudflare endpoint contracts and local build prerequisites.
- [ ] Trace Listen Together host/guest command flow, reconnection and Firestore compatibility.
- [ ] Map Sound Studio processor order, native libraries, memory and CPU costs.
- [ ] Inventory dependency licenses, native binaries, bundled assets and attribution obligations.
- [ ] Confirm CI/test workflows and required local-only SDK artifacts.

## 14. Audit completion criteria

Batch 1 architecture audit is complete only when each deep-dive checklist item has source references, a risk classification, a keep/adapt/replace/remove decision and acceptance criteria. The current document is an initial architecture map and must not be treated as a final migration or implementation authorization.
