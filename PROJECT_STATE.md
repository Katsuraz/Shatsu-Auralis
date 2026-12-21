# Shatsu Project State

Updated: 2026-12-21
Repository: https://github.com/Katsuraz/Shatsu-Auralis
Working branch: `shatsu/product-foundation`
Upstream: `Shreyanshh071/Auralis`
Base branch: `main`

## Current direction

Shatsu is being rebuilt on the Auralis Android-native foundation. This repository is a real GitHub fork of Auralis. The previous `Katsuraz/Shatsu` repository is preserved and is not being overwritten.

The product must retain Shatsu's own identity and design language. Auralis is the technical/product foundation, not the final brand or a mandate to copy every Auralis feature unchanged.

## User-approved workflow constraints

- Integrate and plan the full feature set before producing an Android APK.
- Do not create interim APKs or ask the user to repeatedly test incomplete builds.
- Perform one consolidated build and QA pass after the planned integrations are ready.
- Do not merge, publish releases, deploy services, migrate accounts, or change production configuration without explicit approval.
- Continue work in small batches. A user message of `next` means advance the next batch with actual repository work.
- Preserve upstream functionality unless a documented Shatsu product decision requires changing it.
- Avoid destructive history rewrites and keep the original Shatsu repository intact.

## Baseline audit

- Fork confirmed: `fork=true`, parent/source `Shreyanshh071/Auralis`.
- Default branch: `main`; working branch: `shatsu/product-foundation`.
- Upstream is a large Kotlin/Compose Android + Compose Multiplatform desktop monorepo.
- Android stack includes Jetpack Compose, Material 3, AndroidX Media3/ExoPlayer, Room, DataStore, Coroutines/Flow, OkHttp, Firebase Auth/Firestore, NewPipe Extractor and a custom InnerTube client.
- Existing feature areas include YouTube Music search/playback, background media session, lyrics aggregation and word/syllable synchronization, library/playlists, downloads/cache, Listen Together, device handoff, Sound Studio, artwork/theming, listening stats, recognition and Android Auto.
- Existing source also contains Spotify catalog/import and other third-party integrations. These require product-scope and dependency review; do not remove them blindly before mapping dependencies and migration implications.
- Existing project guidance includes extensive Android/desktop build and platform-specific rules. Read and preserve these before code changes.
- Android build configuration currently requires production endpoint Gradle properties for Connect and account/library/together sync. It also contains provider configuration fields. Do not substitute fake endpoints or secrets.
- The upstream README and LICENSE identify GPL-3.0. Keep copyright/license notices and review bundled dependency licenses before redistributing builds.

## Product principles

1. **Shatsu identity:** premium, minimal, calm, expressive music experience. Visual direction should feel polished and intentional, not like a reskinned generic player.
2. **YouTube Music as the sole active music catalog/playback direction:** no Audius or Spotify as active music providers in the Shatsu product. Existing import/migration compatibility must be audited separately before removal.
3. **Native Android first:** Compose, Media3, native lifecycle and system media controls. Avoid reverting to the old WebView app architecture.
4. **Reliable playback:** background playback, lock-screen controls, audio focus, queue persistence, and interruption handling must be real and tested.
5. **Lyrics are a signature feature:** preserve Auralis's advanced lyric pipeline and integrate Shatsu Music's lyric presentation/identity where compatible.
6. **Adventuring Ambient:** immersive, randomized themed soundscapes (Medieval Fantasy, Cyberpunk, Enchanted Forest, Ancient Ruins, Ocean Voyage, Desert Nomad, Snowbound, Cozy Tavern, Space Odyssey), with layered events, anti-repeat scheduling, quiet gaps, spatial positioning and environmental acoustics. Ambient audio remains a separate layer and must not extract or process the music stream.
7. **Sound Studio:** retain and evaluate Auralis audio effects and mixer. Add Shatsu-specific controls only after mapping the current DSP chain and performance cost.
8. **Listen Together:** preserve room sync, queue, permissions and recovery behavior; rebrand and improve UX without breaking protocol compatibility.
9. **No fake functionality:** no inert controls, fabricated search results, pretend sync, fake audio visualization, or unverified capability claims.
10. **Privacy and safety:** never commit credentials, personal user data, local config, signing keys or production account data.

## Planned batches

### Batch 0 — Foundation and audit (current)
- Confirm fork, working branch, repository structure, project instructions, licensing and build gates.
- Establish Shatsu project state and product blueprint.
- Inventory major Android subsystems, provider integrations, external services, assets and test coverage.
- Identify upstream-specific features that must be preserved, adapted, deprecated or removed.

### Batch 1 — Product architecture and dependency decisions
- Map app startup/navigation, player lifecycle, media session, catalog/search, persistence, lyrics, rooms, account sync, Sound Studio and appearance.
- Audit YouTube Music integration and its regional/third-party dependency risks.
- Audit Firebase/Connect endpoints, OAuth/client IDs, Discord SDK requirements and build-time configuration.
- Decide how to retain account/library compatibility while removing Spotify/Audius from the active product experience.
- Produce an integration matrix and a migration/deprecation plan before implementation.

### Batch 2 — Shatsu visual identity and navigation
- Define design tokens, typography, surfaces, motion, artwork colors, navigation hierarchy and player surfaces.
- Keep navigation minimal and predictable, with clear access to Listen, Search/Explore, Library, Rooms, Ambient and Settings.
- Apply the Shatsu Music mod as the primary brand/experience reference.

### Batch 3 — Core music experience
- Native YouTube Music discovery/search, artist/album/playlist pages, queue, persistent playback and background behavior.
- Keep provider boundaries explicit and error states honest.

### Batch 4 — Lyrics and immersive player
- Preserve word/syllable sync, duet/speaker handling, translation/romanization and lyric presentation.
- Adapt Shatsu Music's visual language without regressing Auralis lyric timing.

### Batch 5 — Library, rooms and social
- Library, playlists, history, favorites, listening stats, Listen Together, invites/chat/room controls and account sync.
- Preserve compatibility where existing users or room protocols depend on it.

### Batch 6 — Sound Studio and Adventuring Ambient
- Integrate Sound Studio and design a native ambient engine with deterministic randomized scheduling, bounded voices, mix controls, spatialization fallbacks and licensed audio assets.
- Ambient must coexist with music without accessing the music stream.

### Batch 7 — Shatsu polish and platform integration
- Artwork-driven themes, battery/performance modes, notifications, Android Auto, accessibility, onboarding, app identity and settings.
- Review desktop modules and decide whether they remain in scope or are deferred; Android is the primary target.

### Batch 8 — Consolidated verification
- Run unit, integration, instrumentation and static checks as appropriate.
- Verify build configuration without exposing secrets.
- Produce one consolidated Android build only after feature integration is complete.
- Perform device QA for playback/background behavior, lyrics, rooms, downloads, ambient, audio focus, low-memory behavior and accessibility.
- Report known limitations honestly. No release or deployment without explicit approval.

## Important technical and compliance gates

- Auralis's YouTube playback relies on custom InnerTube/NewPipe-related mechanisms. These are unofficial integrations and can break when YouTube changes; review their current implementation and terms before modifying them.
- Do not add audio extraction, stream proxying, DRM/Premium bypass, hidden ad blocking or copied third-party audio assets.
- Auralis's GPL-3.0 license is a project-level constraint. Preserve notices and source availability obligations for distributed derivative builds; verify each dependency's license separately.
- Keep upstream remote history and branch relationship intact. Prefer focused commits and avoid broad mechanical rewrites.
- Never enable production sync or change live Firebase/Cloudflare settings as part of local feature work.

## Last completed work

- Verified the new repository is a fork of `Shreyanshh071/Auralis`.
- Created working branch `shatsu/product-foundation` from `main`.
- Performed an initial README, license, project-guidelines, Gradle and source-tree audit.
- No app code, production settings, or APKs changed/created yet.


- Added Shatsu-specific rules to the existing upstream `AGENTS.md`, preserving the original Auralis guidance.
- Added `docs/SHATSU_PRODUCT_BLUEPRINT.md` and `docs/SHATSU_INTEGRATION_MATRIX.md`.
- Confirmed upstream is GPL-3.0 and that the fork contains a large native Android/Compose codebase with Media3, Room, DataStore, lyrics, rooms, Sound Studio and account/sync subsystems.
- Flagged high-priority review items: unofficial InnerTube/NewPipe playback path, Spotify catalog/import coupling, production sync configuration, manifest cleartext traffic, and optional Discord SDK dependencies.
- No source implementation, production configuration, or APK changed/created.

## Next action

Complete Batch 0 by mapping the major Android modules and configuration dependencies, then write the integration matrix and Batch 1 decision record.


## Batch 1 progress — initial architecture map

- Added `docs/SHATSU_ARCHITECTURE_AUDIT.md` in commit `f169515c85b628d472c5af8b1b7f2e31bc26321f`.
- Mapped Android startup, Compose app shell, player/media service, catalog/provider boundary, local persistence, Listen Together/Connect, Sound Studio, build configuration and existing verification assets.
- Confirmed the Android app currently exposes Home/Explore/Library as primary tabs, while Listen Together and Ambient are separate overlays/surfaces; Shatsu navigation still needs a route-by-route audit.
- Confirmed Spotify is not isolated: Android catalog selection, Spotify session, playlist import/sync, metadata IDs, recording-match persistence and lyrics metadata reference it. The repository tree scan found 38 Spotify-named paths and no Audius-named paths.
- Confirmed Room schema version 12 has explicit migrations but also uses `fallbackToDestructiveMigration()`; migration coverage and data-loss implications are a high-priority review item.
- Confirmed Listen Together has Firestore compatibility plus optional Cloudflare WebSocket transport. The separate Connect subsystem must not be conflated with group listening.
- Flagged YouTube stream resolution/client fallback and premium/PO-token-related code for policy and call-graph review before any playback changes.
- No app code, production configuration, account data, APKs or runtime tests were changed/run.

### Remaining Batch 1 work

1. Complete player and MediaSession lifecycle/call-graph review.
2. Complete navigation and deep-link inventory.
3. Complete provider and legacy-data classification, including Spotify playlist sync and matching.
4. Review Room entities, DAO contracts, migrations and migration tests.
5. Review account, Firebase, Cloudflare and Listen Together protocol boundaries.
6. Review Sound Studio processor order/native dependencies and ambient coexistence.
7. Complete dependency/license/configuration inventory and CI/build prerequisite review.

Current status: **initial architecture map documented; Batch 1 is still in progress.**


## Batch 1 progress — playback, navigation, persistence and provider migration

- Added `docs/SHATSU_PROVIDER_MIGRATION_PLAN.md` in commit `dc6730da3137ddfc60adf9cd68b4d2ce8a59eff7`.
- Confirmed current primary destinations are Home, Explore and Library. Listen Together is a separate room surface and Ambient is currently a separate overlay/surface, so Batch 2 must map the complete navigation/back-stack before redesign.
- Confirmed the catalog repository can select Spotify search/artist/album results and falls back to YouTube in some failure paths. Spotify is not just a display label.
- Confirmed Spotify sessions contain cookies/tokens in private SharedPreferences. Hiding Spotify must not silently sign the user out or erase credentials.
- Confirmed Spotify playlist import and library flows, resolver aliases, optional lyrics Spotify IDs, and Spotify-specific lyrics matching are present.
- Confirmed local Room tracks/playlists use opaque string IDs and playlist cross refs. Favorites, history and play counts reference track IDs; downloads use logical IDs as file/metadata keys; account restore also treats IDs as opaque strings.
- Confirmed lyrics retrieval is a multi-provider cascade with word/syllable timing and caching. Spotify is an optional matching hint and legacy metadata, not the sole lyrics provider.
- Confirmed Listen Together includes host/guest command permissions, approval, queue edit validation, drift correction, clock offset estimation, heartbeat and room lifecycle logic.
- Confirmed Sound Studio uses a single Media3 AudioProcessor chain with mixer, stage, spatial, clarity, reverb, loudness and 8D processors. Ambient should remain an independent source and must not inspect or process the music stream.
- No source code, provider settings, credentials, cloud documents, database records or APKs were changed. No tests were run.

### Remaining Batch 1 work

1. Finish exact player/service lifecycle and failure-handoff map, including audio focus, process death and playback restoration.
2. Finish the complete navigation/deep-link/back-stack inventory.
3. Finish Room migration and destructive-fallback review with all entity/DAO relationships and tests.
4. Map Firebase auth, account sync, Connect, Together backend contracts and server rules.
5. Complete dependency/license/native asset and Android permission inventory.
6. Verify build prerequisites and CI/test workflows.
7. Produce the final feature readiness matrix and implementation gates.

Current status: **architecture and provider migration documented; Batch 1 remains in progress.**

## Latest batch: dependency and backend audit

- Added `docs/SHATSU_DEPENDENCY_BACKEND_AUDIT.md`.
- Commit: `31c0ff3c504b528cd88d2362905f61237efb2939`.
- Updated source-level map of the three independent cloud systems: account/library sync, Connect, and Listen Together.
- Documented Firebase identity and data ownership boundaries, Firestore rule protections, Cloudflare Durable Object routing, staging/production separation, and compatibility requirements.
- Recorded security/release risks for follow-up: globally enabled cleartext traffic, release build currently using debug signing, BuildConfig-embedded provider credentials, Firebase config kept local, and token-revocation/account-deletion limitations.
- Recorded manifest permission/component inventory and the need to map every permission to its actual runtime call site before cleanup.
- Captured dependency versions, native/local SDK constraints, GPL-3.0 and third-party notice obligations.
- No GitHub Actions workflows were present in the inspected branch tree; only `.github/FUNDING.yml` was found.
- No builds, tests, deployments, Firebase changes, Worker changes, or production mutations were performed.

### Next audit work
1. Finish permission/exported-component call-site mapping.
2. Inspect Worker route handlers and rule tests for edge cases and old-client compatibility.
3. Resolve the complete dependency graph and license inventory, including local/native artifacts.
4. Confirm CI status and prepare a non-deploying verification workflow if needed.
5. Reconcile product features against the backend contracts before implementation.

## Latest batch: permission and backend edge-case follow-up

- Expanded `docs/SHATSU_DEPENDENCY_BACKEND_AUDIT.md` with concrete permission call-site findings and backend protocol edge cases.
- Commit: `924e9c2ed2b713e8fe9ddff20f89620d8a67d6d5`.
- Confirmed `RECORD_AUDIO` is used by voice search/music recognition; Connect presence and media playback have explicit foreground-service owners; playlist downloads use an API 34+ user-initiated JobService.
- Flagged `CHANGE_NETWORK_STATE` as likely unnecessary based on the inspected ConnectivityMonitor (which reads network state rather than changing it), but did not remove it.
- `REQUEST_INSTALL_PACKAGES`, `FOREGROUND_SERVICE_DATA_SYNC`, `MODIFY_AUDIO_SETTINGS`, `WAKE_LOCK`, and legacy storage still need exact call-site verification.
- Reviewed Worker authentication, anonymous Together guest boundary, account-scoped Durable Objects, library idempotency/revisions/migration fence, listening-history merge rules, and Together room cleanup/hibernation behavior.
- Existing Firestore emulator tests and Worker tests cover meaningful security and compatibility cases, but were not run.
- No source implementation, builds, tests, deployments, or production changes were made.

### Next batch
Complete exact manifest/service call-site verification and prepare the integration-readiness checklist: required compatibility contracts, test gates, CI, asset/dependency licensing and release blockers. Then close Batch 1 audit and move to the next planned integration phase without producing an APK.


## Batch 1 closure — integration readiness baseline

- Added `docs/SHATSU_INTEGRATION_READINESS.md`.
- Commit: `5e2657c9c047ed8feca0bda9c700dc81d27422d4`.
- Consolidated the non-negotiable data/provider/backend/media compatibility contracts and the final consolidated verification matrix.
- Added a validation-only CI proposal with explicit prohibition on deployment, release publishing and production mutations.
- Classified manifest permissions and exported components by current evidence, including unresolved call-site checks. No permission was removed.
- Recorded release blockers: debug signing configuration, global cleartext allowance, extractable BuildConfig values, local native SDK reproducibility, full license/asset inventory, privacy/account deletion and distribution policy.
- Closed Batch 1 as an architecture/readiness baseline only. Exact permission call-site closure, full license graph, complete navigation/player lifecycle audit, playback policy review and runtime verification remain open gates.
- No source implementation, builds, tests, APKs, deployments, releases, account migrations or production mutations were performed.

### Next phase — Batch 2: Shatsu visual identity and navigation architecture

- Inventory every current route, screen, overlay, deep link, notification/media action and back-stack transition.
- Define the minimal destination hierarchy and entry points for Listen, Search, Library, Together, Ambient and Settings.
- Specify Shatsu design tokens, typography, artwork-derived color rules, surfaces, motion, accessibility and player surfaces.
- Preserve Android media-session, Android Auto, launcher and notification entry points.
- Keep this phase specification-led; no APK build or repeated testing before the integrated feature set is ready.


## Batch 2 progress — navigation and screen inventory

- Added `docs/SHATSU_NAVIGATION_INVENTORY.md`.
- Commit: `718407d229f3083bea50bff7da7e75ac98a30876`.
- Confirmed current primary destinations are Home, Explore and Library; selected tab/origin state is saveable but this is not a full Navigation Compose back stack.
- Mapped global playback surfaces, Profile/account, Settings, History, Stats/Wrapped, Listen Together sheet/popup, Connect picker, recognition modal, Ambient Mode player presentation, updater and nested Search/Library states.
- Identified an important naming collision: current "Ambient Mode" is a landscape Now Playing/lyrics presentation, while Shatsu's Adventuring Ambient is the separate immersive soundscape product feature.
- Proposed five Shatsu destinations: Listen, Search, Library, Together and Ambient, with a persistent mini player and global profile/settings entry.
- Documented Back precedence, nested-stack expectations and platform entry points that must survive navigation redesign.
- This is a source-level inventory, not a complete deep-link or runtime audit. Intent/PendingIntent creation sites, Android Auto browse tree, updater return flow, and exact per-tab restoration remain open.
- No UI implementation, builds, tests, APKs, deployments, releases, account migrations or production changes were performed.

### Next Batch 2 work
Define Shatsu's visual system: design tokens, typography, color/artwork palette behavior, surface hierarchy, navigation dock, mini-player/Now Playing surfaces, motion and accessibility rules. Keep it specification-led until the design system is coherent.


## Batch 2 progress — Shatsu visual system

- Added `docs/SHATSU_VISUAL_SYSTEM.md`.
- Commit: `9ae701f6d7ea001d7a4b6b01db49b4708afb98e0`.
- Defined Shatsu's proposed obsidian/lavender dark foundation and warm-neutral light companion, semantic colors, typography scale, spacing, shapes and elevation.
- Specified artwork-reactive accent behavior that keeps navigation, core surfaces and text contrast stable; reuse the existing artwork palette engine rather than creating another extractor.
- Defined restrained glass/blur rules and opaque low-power fallbacks.
- Specified five-destination navigation dock, persistent mini-player, expanded Now Playing, queue/lyrics hierarchy, motion tokens, iconography and accessibility requirements.
- Added theme preference migration constraints so existing Auralis choices are not silently reset.
- This is a specification only. No theme or UI source was changed, and no build/test was run.
- Still open before broad UI implementation: finish route/deep-link/intent inventory, map existing theme persistence keys and typography, and inspect current player/dock component boundaries so the redesign can be integrated without breaking MediaSession or existing user settings.

### Next Batch 2 work
Complete the source-level design implementation map: identify theme preference keys and migration behavior, typography/font resources, navigation dock and mini-player component boundaries, player/lyrics/queue composables, and reusable surface components. Then prepare a sequenced implementation contract before changing UI code.


## Batch 2 progress — design implementation source map

- Added docs/SHATSU_DESIGN_IMPLEMENTATION_MAP.md.
- Commit: c88ef4fd28cdd1dd8ef6dacfa8f163e05760da7f.
- Mapped Android theme/color owners, artwork palette cache, theme settings screen and existing AppearanceSettingsDataStore preference keys.
- Confirmed current Android typography uses Outfit for display/headings and Plus Jakarta Sans for body/labels through the Google Fonts provider; a BBH Bartle font resource exists but is not the primary Material typography family.
- Mapped the existing app shell, current three-destination enum, bottom chrome/inset coordination, mini-player compatibility wrapper and actual mini-player renderer.
- Mapped Now Playing, Player/Lyrics/Queue tabs, fixed-height inline lyric preview, optimistic queue reorder and guest permission constraints.
- Documented safe preference migration rules and a source implementation order that reuses the existing theme and player architecture.
- No UI source was changed. No builds, tests, emulator runs or APKs were produced.

### Next Batch 2 work

Complete the remaining focused source review before UI implementation: trace the full theme preview/save flow, identify the exact bottom dock and destination content branches, and map Now Playing callback/component boundaries. Then produce the component-level implementation contract. Continue deferring builds and testing until the integrated feature set is ready.


## Batch 2 progress — component-level UI implementation contract

- Added docs/SHATSU_UI_COMPONENT_IMPLEMENTATION_CONTRACT.md.
- Commit: 63ef5b318d489b657b79e129aa37a9b890e5b85f.
- Traced ThemeAndColorsScreen preview generation and persistence behavior: theme/palette changes save immediately; surface-style changes use a short debounce and flush pending changes on disposal.
- Identified AuralisFloatingDock.kt as the actual three-item dock renderer and documented its contextual action, collapse/expand, inset and artwork-blur contracts.
- Mapped AuralisApp root routing behavior, same-tab detail reset, overlay closure, lazy ViewModel creation and distinction between existing Ambient Mode and the planned Adventuring Ambient feature.
- Captured the full NowPlayingModal callback surface and the NowPlayingTabHost lazy composition/reduced-motion behavior as compatibility contracts for visual refactoring.
- Listed existing navigation/dock/queue tests and the additional focused regression cases required before consolidated QA.
- No source UI or tests were changed or run. No build or APK was produced.

### Next Batch 2 work

Batch 2 specification and source mapping are now sufficiently complete to prepare the integrated visual implementation change. Before source edits, finish the remaining platform-entry audit (deep links, notification PendingIntents, Android Auto browse tree and tab restoration) and decide exact destination behavior for Together and Adventuring Ambient. Do not build or test incrementally; retain the single consolidated verification gate.


## Batch 2 progress — Android platform navigation audit

- Added `docs/SHATSU_PLATFORM_NAVIGATION_AUDIT.md`.
- Commit: `72656efe2632f12719ecee15b338b58fc4b84d28`.
- Confirmed MainActivity is a singleTask launcher target; no general Shatsu app-link/deep-link filter exists. Discord's custom scheme is an isolated OAuth callback.
- Mapped intent-extra routing, updater notification entry, download notification PendingIntents and media-session activity launch behavior.
- Confirmed selected top-level destination is saveable, while nested detail-origin and visited-tab state are not a durable full back stack.
- Mapped Android Auto's independent MediaLibraryService browse tree and music-only sections. Shatsu's Ambient and Together tabs should not be mirrored into the car browse tree by default.
- Defined intended Shatsu destination contracts: Together owns persistent room state across tab changes; Ambient owns explicit Adventuring Ambient playback and remains distinct from the existing Ambient Mode player presentation; Library owns download/job entry; Settings/Profile remains global.
- Recorded typed route parsing, notification identity, back-stack, process-death and runtime verification safeguards.
- This was source inspection only. No UI/source implementation, tests, builds, APKs, production payloads, backend services or account data changed.

### Remaining Batch 2 platform work

- Complete repository-wide PendingIntent/notification producer inventory, including all FCM payload producers, shortcuts/widgets and third-party callbacks.
- Finish exact route/back-stack restoration contract and notification destination semantics.
- After the platform entry map is closed, begin the integrated Shatsu visual/navigation source implementation without interim builds or APKs.

Current status: **visual system and component contract documented; platform navigation audit added; source implementation has not started.**


### Batch 2 progress — notification and PendingIntent follow-up

- Extended `docs/SHATSU_PLATFORM_NAVIGATION_AUDIT.md` with a focused notification producer and PendingIntent identity review.
- Commit: `15ad9c41039b893aa820bf1445c0c756688d1719`.
- Confirmed three Android notification/session paths: Media3 playback session activity, per-job playlist download notifications/actions, and Firebase update/announcement notifications.
- Recorded the FCM fixed notification ID/request code behavior and the need to validate the raw `nav_destination` payload through an allowlisted typed route parser.
- Specified Library > Downloads job routing, route-free media-session app restoration, stable per-job PendingIntent identity and non-exported download action receiver preservation.
- Confirmed the inspected tree has no dedicated Android widget/app-shortcut implementation in the reviewed paths; this is not claimed as an exhaustive repository-wide absence.
- No server-side FCM payload producer, source implementation, notification behavior, tests, builds, APKs, backend services or account data were changed.
- GitHub code search did not return usable matches, so the follow-up explicitly distinguishes confirmed call sites from the remaining exhaustive call-site verification requirement.

### Next Batch 2 work

Close the route/state implementation contract: define how fresh launch, saved top-level destination, notification entry routes, nested Search/Library state, player overlays, Together room state and Ambient playback state interact through activity recreation and process death. Then begin the integrated navigation + visual implementation in one coherent source batch, still deferring builds and tests until consolidated QA.


### Batch 2 progress — navigation state and restoration contract

- Added `docs/SHATSU_NAVIGATION_STATE_CONTRACT.md`.
- Commit: `c56bf5011da43ed716cd347d33a534e0f7e5d299`.
- Defined explicit stable IDs for Listen, Search, Library, Together and Ambient, including legacy Home/Explore mappings.
- Defined one-time launch precedence for validated notification/deep-link entries, saved shell state, default-tab preference and safe Listen fallback.
- Separated shell, nested route, global presentation and feature-session state ownership.
- Specified Search/Library nested restoration, same-tab re-tap and Back behavior.
- Defined Together room and Ambient engine invariants across tab switches and process recreation; neither feature session may be owned by a disposable tab composable.
- Required conservative process-death recovery: do not auto-start Ambient or resurrect stale transient overlays; validate room/job/entity identifiers before opening.
- Added consolidated regression gates for entry-route validation, player/media-session continuity, room state, ambient lifecycle and route restoration.
- No source implementation, tests, builds, APKs, notification payloads, production services or account data were changed.

### Next implementation batch

Begin the integrated navigation foundation: stable destination identifiers and legacy mapping, typed activity entry routes, then update root routing and the five-item dock as one coherent source change. Keep existing media/session and feature state owners intact. Do not build or test until the planned integrations are complete.

## Source integration progress — external entry-route validation

- Added `android/app/src/main/java/com/auralis/music/AppEntryRoute.kt` with a typed, allowlisted external-entry route model.
- Updated `MainActivity.extractNavDestination` to accept only recognized updater aliases from explicit intent extras. Unknown or arbitrary destination strings are ignored instead of being forwarded into the app shell.
- Preserved the legacy Firebase notification fallback to the updater when no explicit route is supplied.
- Kept in-app navigation separate from external intent routing. This is intentional: internal destinations such as Listen, Search, Library, Together and Ambient are not yet exposed as externally addressable routes.
- No manifest intent filters, exported components, notification producers, media-session behavior, or backend payloads were changed.
- No APK build or tests were run, in line with the consolidated-verification workflow.
- Commits: `1f19dccfd4f7373a56b124d9ee60a6ce4515a592`, `55291157b5dfab5e5923afb4af36994f550e17a1`.

### Next source batch

Map all exhaustive destination switches and current overlay ownership, then implement the five-destination Shatsu shell as one coordinated change without breaking existing player, Together, Ambient Mode, or nested Search/Library state.

## Source integration progress — stable destination identities

- Added stable product route IDs to the existing top-level destinations: Listen (`listen`), Search (`search`) and Library (`library`).
- Added a single compatibility resolver that accepts both the new IDs and legacy Auralis preference values (`home`, `explore`, `library`).
- Updated both initial destination selection and the one-time default-tab application in `AuralisApp` to use that resolver.
- Unknown stored values safely resolve to Listen. Existing enum names and current three-page rendering remain unchanged, avoiding a partial five-tab shell that would route users into unimplemented pages.
- This is navigation groundwork, not completion of the five-destination UI. Together and Ambient still need to be wired to their existing feature surfaces as first-class destinations in a coordinated follow-up.
- No build or tests were run, per the agreed consolidated verification workflow.
- Commits: `73ac7dd002f7b71884d4cdd1a7af85fd3410bb33`, `ebc427d3909278811f4656a40533e5a257363178`.

### Next source batch

Trace the root navigation transition and existing Together/Ambient overlay entry points, then add those two destinations as intentional feature routes without duplicating their session state or confusing the existing Ambient Mode player screen with Adventuring Ambient.

## Source integration progress — navigation compatibility tests

- Added `AppNavigationRouteTest.kt` covering the external updater allowlist, rejection of arbitrary internal destinations, legacy Auralis stored-tab compatibility, safe fallback behavior, and stable Shatsu route IDs.
- The test source is committed but deliberately not executed yet. These tests will be included in the consolidated verification pass after the navigation and feature integrations are complete.
- Existing three-page UI behavior is unchanged in this batch. The current Together sheet and Ambient Mode player remain distinct from the planned first-class Together and Adventuring Ambient destinations.
- Commit: `fad7c29365d4bddff104ba1e15bdcd0cfc23bd7c`.

### Next source batch

Audit and integrate the feature entry points behind the future Together and Adventuring Ambient destinations. Together must preserve its existing room session and guest permissions; Adventuring Ambient must get its own engine and state rather than reusing the existing Ambient Mode music-player surface.

## Source integration progress — Adventuring Ambient foundation

- Added `domain/ambient/AdventuringAmbient.kt` with nine stable world IDs and initial presets: Medieval Fantasy, Cyberpunk, Enchanted Forest, Ancient Ruins, Ocean Voyage, Desert Nomad, Snowbound, Cozy Tavern and Space Odyssey.
- Added typed layer roles, spatial positions, validated layer/event definitions, and a seeded weighted event director with cooldowns, recent-event suppression, minimum spacing and a concurrent-one-shot limit.
- The director is intentionally independent from audio playback. No sound files, network retrieval, playback engine, foreground service or music-stream inspection were added. Preset asset IDs are logical catalog references only; the next integration must provide a licensed asset manifest and an audio-engine boundary before playback can be wired.
- Added `AdventuringAmbientTest.kt` for world coverage, deterministic scheduling, repeat suppression and voice limits. Tests remain unexecuted under the no-interim-build policy.
- Together's existing `ListenTogetherManager` and `ListenTogetherViewModel` remain the session and permission authorities. No parallel room state or alternate permission path was introduced.
- Commits:
  - `4ed3050bbdce2f83aaddb78d56fd89615a3b974f` — ambient domain model and presets.
  - `53525cbd324677c9fceac9c19b13e1bbbe2ce69e` — empty event-pool guard.
  - `a7888cece0b1bcaafe6b0b279d2e67219fa16289` — ambient director tests.

### Next source batch

Define the licensed ambient asset manifest and resolver contract, including attribution, source/license metadata, duration, loop points, checksum and cache constraints. Then connect the event director to an isolated playback engine without coupling it to the YouTube Music player.

## Product addition — randomized adventure environments

- Added a second layer of variety to Adventuring Ambient: world themes now contain changing environments, so a session can feel like an actual journey rather than a static loop.
- Initial environments include Open Air, Underwater, Cave, Forest Path, Dense Forest, Ruins Interior, Settlement, Tavern Interior, Ship Deck, Mountain Pass, Desert Dunes, Snow Cavern and Spacecraft Interior.
- Added environment-specific acoustic profiles for reverb, decay, high-frequency damping, occlusion, optional low-pass filtering and stereo width.
- Added `AmbientJourneyDirector` for seeded weighted scene selection, randomized dwell times and recent-scene suppression. Each environment has its own ambience bed and event pool; the audio engine will later combine world-specific and environment-specific content.
- Added tests for scene transitions, no transition before a scene's minimum stay, and distinct underwater/cave/open-air acoustic behavior. Tests remain unexecuted until consolidated QA.
- Updated the product blueprint to distinguish world theme from environment identity and describe the intended journey behavior.
- No sound assets or playback engine were added in this batch. Asset provenance and engine integration remain required before these scene definitions can produce audio.
- Commits:
  - `76671f5a09446f3ef9ef21195ad65e23e7ab1a9c` — environment scenes and journey director.
  - `641ede2c9d373c2414464561c7bd5542a19d444c` — journey tests.
  - `2f0334b3fbb7c73169dd9d2fdf3a8f7c5737b34a` — product blueprint update.

### Next ambient integration

Create the asset provenance manifest and resolver around the combined world + environment model. The resolver must reject missing or unlicensed assets and support cache/loop metadata. After that, define the isolated ambient playback engine and crossfade/transition behavior.

## Source integration progress — licensed ambient asset catalog

- Added `domain/ambient/AmbientAssetCatalog.kt` as the metadata and resolver boundary for soundscape assets.
- Manifest entries record stable asset ID, filename/format, creator, HTTPS source URL, license type/name, required CC-BY attribution, retrieval date, duration, optional loop points, SHA-256 checksum and file size.
- Validation rejects duplicate IDs, unsafe filenames, malformed source/date/checksum metadata, invalid loop ranges and CC-BY assets without attribution.
- Added an immutable catalog and resolver that fail closed when an asset is missing. No unverified placeholder can be treated as a playable asset.
- No actual audio assets were imported, downloaded or licensed. Existing world/environment IDs remain logical references until a real, reviewed manifest is supplied.
- Added `AmbientAssetCatalogTest.kt` for lookup, missing-asset rejection, duplicate IDs, attribution and loop metadata. Tests remain unexecuted pending consolidated QA.
- Commits:
  - `12acc70f2729da10961a5bf2ae1c81167c9f6658` — asset catalog contract.
  - `15a96f699972bbdc64f9fcec75129897e16a9d00` — metadata validation hardening.
  - `d580056e955a3b9ad3d848df04f8e16814e6affb` — catalog tests.

### Next ambient integration

Define the engine-facing playback contract and a bounded mixer/session controller: layer start/stop, one-shot scheduling, crossfades, per-layer gain/pan, music/ambient balance and lifecycle. Keep decoding, disk/network work and allocation out of any real-time audio callback. Do not connect this to the YouTube Music player or add unlicensed audio.

## Source integration progress — isolated ambient playback contract

- Added `domain/ambient/AmbientPlaybackContract.kt` with an engine adapter boundary separate from Auralis' YouTube Music player and Media3 music session.
- Defined explicit STOPPED/PREPARING/PLAYING/PAUSED/STOPPING lifecycle states, scene mix plans, per-voice requests/stops and independent ambient mix settings.
- Added a pure coordinator that enforces a configurable bounded voice budget and one-shot budget before delegating scene changes or events to the platform engine.
- Ambient/music balance is represented as ambient-side gain only. The contract does not read, modify, duck or inspect the YouTube Music stream.
- Required platform implementations to prepare/decode/cache assets away from the real-time audio callback; the callback must only consume prepared buffers and bounded parameters.
- Added tests for mix delegation, scene plans, voice limits, one-shot capacity, engine refusal and release cleanup. Tests remain unexecuted until consolidated QA.
- No concrete audio backend, Android service, asset download, sound file, or production playback behavior was added. Those require a separately reviewed implementation and lifecycle/permission design.
- Commits:
  - `509099234ee822c631bc9ab04930670bb3c09f75` — engine contract and coordinator.
  - `eb3391fa9720b6d4316d78811499b152e264a04a` — contract tests.

### Next ambient integration

Design the concrete Android backend decision and lifecycle boundary: evaluate the current Media3/ExoPlayer music service without reusing it as the ambient renderer, then select a dedicated low-overhead mixer path with explicit audio focus, foreground-service and process-death behavior. Keep platform implementation separate from the pure domain contract until that decision is documented.

## Architecture decision — Android ambient rendering backend

- Added `docs/SHATSU_AMBIENT_ANDROID_BACKEND_DECISION.md`.
- Selected a dedicated Kotlin PCM mixer backed by streaming Android `AudioTrack` as the first Android backend. Oboe/AAudio is deferred unless profiling proves AudioTrack cannot meet the measured performance target.
- Rejected using multiple Media3/ExoPlayer instances as ambient voices: Adventuring Ambient remains separate from the YouTube Music player and MediaSession.
- Specified the asset repository, off-thread decoder/prepared voice pipeline, bounded preallocated mixer, AudioTrack adapter and explicit ambient service responsibilities.
- Defined shared app-level audio-focus arbitration so ambient does not request a competing focus gain while Shatsu music owns focus. Ambient-only playback must still respect other apps' focus.
- Defined explicit user-started foreground playback, notification controls, noisy-route pause, safe device recreation, and stop-on-process-death behavior. No automatic playback after process death or reboot.
- Defined initial budgets (12 voices, 3 one-shots), stereo spatial mapping without unsupported binaural claims, shared low-cost reverb, low-power mode and performance acceptance gates.
- This is an architecture decision only. No AudioTrack implementation, new service, manifest permission, notification, native dependency or runtime behavior was added.
- Commit: `fa40083b6512efbbfb17a68c74c64488cb086edc`.

### Next ambient implementation batch

Implement the asset repository contract and local asset integrity pipeline: map logical catalog IDs to app-private files, verify SHA-256 and size, represent availability and failure states, and provide bounded off-thread preparation hooks. Do not add network downloading or actual sound assets until source/license review and storage policy are complete.

## Adventuring Ambient — local asset repository

- Added `LocalAmbientAssetRepository` as an app-private, catalog-backed file store.
- Imports consume a supplied stream, write to a temporary file, enforce the manifest byte-size limit, verify SHA-256, and only then finalize the local file.
- Resolution exposes only files that pass both declared-size and checksum verification.
- Missing, altered, oversized, undersized and checksum-mismatched assets are rejected rather than silently substituted.
- Asset paths are canonicalized and constrained to the repository directory; the repository has no network client.
- File IO and hashing are synchronous by contract and must be called from an IO/worker dispatcher, never the audio render thread.
- Added local repository tests for import, verification, tampering, invalid manifest metadata and removal. Tests have not been run, in accordance with the deferred consolidated verification plan.
- No real ambient audio assets were downloaded or bundled. Catalog provenance and licensing remain mandatory before any asset is shipped.

## Adventuring Ambient — PCM preparation and bounded cache

- Added the canonical prepared PCM model: signed 16-bit interleaved stereo at 48 kHz.
- Added the `AmbientPcmDecoder` platform boundary. Concrete Android codec decoding is not yet implemented; this keeps source-format decoding separate from the render path.
- Added `PreparedAmbientVoice`, a reusable cursor that copies into caller-owned buffers without allocating, supports manifest-derived loop points and marks non-looping voices finished.
- Added a byte-bounded LRU cache for decoded PCM with deterministic eviction and accounting.
- Added tests for PCM reads, loop wrapping, LRU eviction, oversized assets and replacement accounting. Tests remain unexecuted pending the consolidated verification pass.
- The next implementation step is a concrete Android decoder that uses platform codecs off the render thread and normalizes supported source formats to the canonical PCM representation.

## Adventuring Ambient — Android codec decoding

- Added `AndroidMediaCodecAmbientPcmDecoder`, which decodes verified local audio files with Android `MediaExtractor` and `MediaCodec`.
- Supports decoded PCM16 and PCM-float output, mono or stereo source audio, and normalizes to 48 kHz stereo PCM16.
- Applies manifest loop-point metadata to the prepared PCM frame range.
- Decoder is synchronous by design and must run on a worker/IO dispatcher; it has no network access and must never run on the real-time audio callback.
- Added `AmbientVoicePreparationService` to connect catalog lookup, verified local-file resolution, decoding and byte-bounded cache reuse.
- Added tests for cache reuse and rejection of missing assets before decoding.
- Tests/builds remain deferred. Platform codec behavior, codec compatibility across Android devices, large-file memory limits and loop-boundary quality still require consolidated device verification.

## Adventuring Ambient — real-time PCM mixer foundation

- Added `AmbientPcmMixer`, a fixed-capacity 48 kHz stereo block mixer with preallocated voice slots and scratch/delay buffers.
- Supports multiple prepared voices, voice admission limits, per-voice gain, fade-in/fade-out envelopes, center/left/right/rear/distant positioning, shared low-pass filtering, shared delay/reverb feedback, and bounded soft clipping.
- Rendering writes into caller-owned PCM16 storage and does not allocate per frame. Voice preparation and cache access remain outside the render path.
- Added mixer tests covering output, voice limits, fade completion and acoustic-profile application.
- This is the DSP/mixing core only, not yet the production Android output engine. AudioTrack lifecycle, a bounded cross-thread command queue, device buffer sizing/underrun recovery, and music/audio-focus coordination remain pending.
- Acoustic reverb is currently a lightweight shared feedback-delay effect, not convolution reverb or a physically modeled room. Spatial positions are stereo panning approximations; true HRTF/binaural rendering is not implemented.
- No build or tests were run, per the deferred consolidated verification plan.

## Adventuring Ambient — Android AudioTrack output adapter

- Added `AndroidAudioTrackAmbientEngine` implementing the existing `AmbientPlaybackEngine` contract.
- Creates a native 48 kHz stereo PCM16 streaming `AudioTrack`, renders fixed 512-frame blocks on a dedicated audio-priority thread, and handles partial blocking writes.
- Added a bounded command queue. The render thread alone mutates the mixer; asset decoding/preparation runs on a separate single-thread executor and submits already-prepared voices to the render queue.
- Supports prepare/start/pause/resume/stop/release, scene voice preparation, one-shot preparation, mix updates and acoustic profile updates.
- AudioTrack uses media usage attributes so ambient output is treated as media audio. The engine does not access, decode, inspect, or change the YouTube Music stream or its player volume.
- The adapter is not yet wired to a user-facing Ambient screen or a dedicated foreground service. Background lifecycle, notification/controls, audio focus policy, route changes, interruption handling, command queue overflow recovery, underrun telemetry and device-specific buffer tuning remain outstanding.
- Stop currently uses a bounded caller-side wait while requesting silence; this needs refinement into a non-blocking asynchronous stop/fade lifecycle before production integration.
- No builds or tests run. AudioTrack behavior requires final physical-device verification.

## Adventuring Ambient — dedicated foreground service

- Added `AdventuringAmbientService` as a separate, non-exported Android foreground service with the `mediaPlayback` service type.
- Registered the service in the main manifest. Existing app-level `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permissions already cover this service; no new broad permissions were added.
- Added explicit start, pause, resume and stop actions, a low-importance notification channel, and notification controls that open Shatsu, pause/resume the soundscape, or stop it.
- Service returns `START_NOT_STICKY`; it does not restart ambient playback after process death and is not started on boot.
- Playback engine construction is provided through an explicit `engineFactory` registration point. The actual catalog/repository/cache factory is not yet registered by application startup, and the Ambient UI does not yet invoke this service. Until that integration exists, a start request safely exits rather than creating an unconfigured engine.
- Service control and engine stop work are dispatched away from the main thread. Final destruction and Android lifecycle behavior still require verification.
- Remaining integration: register the engine factory with real manifest/catalog assets, connect Ambient UI controls and selected scene state, request/handle Android 13+ notification permission in context, handle audio focus/interruption and device route changes, and add service-level lifecycle tests.
- No build or tests run, per the deferred consolidated verification plan.

## Ambient runtime composition

- Added `AndroidAmbientRuntimeFactory` to compose the verified local asset repository, MediaCodec decoder, 32 MiB prepared-PCM cache, voice preparation service and AudioTrack engine.
- Registered the runtime factory during `AuralisApplication.onCreate()`, so the service and app share a single explicit composition root rather than constructing partial dependencies in the service.
- The runtime requires a registered licensed catalog provider and rejects an empty catalog. This prevents a silent AudioTrack from being presented as active ambient playback.
- The licensed catalog provider and actual asset pack are not yet present. Until they are supplied, the service logs a clear error and exits without starting playback. This is intentional and safer than placeholder audio.
- Next integration work: define and load the versioned on-device asset manifest, package/import licensed assets, provide catalog resolution, and then wire the Ambient screen's selected world/environment/scene into service commands. Audio focus and route-change handling remain required before release.
- No build or tests run, per the deferred consolidated verification plan.

## Adventuring Ambient asset pack loader and installation

- Added `AndroidAmbientAssetPack` to load schema-versioned `assets/ambient/manifest.json` metadata and construct the immutable licensed catalog.
- Added parsing for stable asset IDs, filenames, formats, creator/source provenance, license and attribution, retrieval date, duration, loop points, SHA-256 and exact byte size. Existing domain validation rejects invalid metadata and requires attribution for CC-BY assets.
- Added bundled asset installation from `assets/ambient/audio/` into app-private storage. Existing files are reused only when both size and SHA-256 match; missing/corrupt files are imported and verified before the runtime can be created.
- Wired `AndroidAmbientRuntimeFactory` to load the pack, install/verify its assets, then compose the decoder, prepared-PCM cache, voice preparation and AudioTrack engine.
- Added `docs/SHATSU_AMBIENT_ASSET_PACK.md` documenting the manifest schema, directory layout, rights requirements and install behavior.
- Important limitation: no actual ambient audio files or populated manifest have been committed. We must not fabricate licenses, creators, source URLs, checksums or asset sizes. The loader is ready, but actual playback stays safely unavailable until real licensed assets are sourced and packed.
- Pack delivery is currently bundled with the app; no network download or automatic pack update was added. A secure downloadable update flow needs a separate design.
- No build or tests run, per the deferred consolidated verification plan.

## Adventuring Ambient world/environment composition batch

- Added `AmbientSceneComposer`, which combines a selected world theme with a physical environment into a complete scene containing world layers, environment layers, contextual layers, merged event pools, acoustic profile and journey weighting.
- Added explicit world/environment affinity maps for all nine worlds. Each world now has a curated set of plausible travel locations and weighted likelihoods rather than every world being allowed to visit every environment.
- Added contextual sound design examples: Cyberpunk caves gain subterranean power textures and pipe-pressure events; Enchanted Forest caves gain glowing-root textures and root-whisper events; Ancient Ruins underwater scenes gain flooded-stone layers and submerged-mechanism events; Space Odyssey exteriors gain orbital ambience and solar-wind events.
- Namespaced composed layer/event IDs as `world.`, `environment.` and `context.` to keep scene transitions collision-safe.
- Added `AmbientWorldJourneySession`, which wraps the seeded journey director and returns fully composed previous/current scene changes suitable for playback crossfades.
- Added `AmbientSceneComposerTest` coverage for every world's scene combinations, distinct theme identity under the same environment, merged/namespaced event pools, unsupported pair rejection, weighted journey choices and composed journey transitions.
- Added `docs/SHATSU_AMBIENT_SCENE_COMPOSITION.md` documenting composition, world travel affinities and asset readiness.
- Important remaining integration: the composer currently defines logical asset IDs and returns complete scene models; the live service/UI scheduler still needs to consume these models and translate scene changes into `AmbientSceneMixPlan` voice diffs. Actual licensed sound files are still not present.
- No build or tests run, per the deferred consolidated verification plan.


## Adventuring Ambient journey-to-playback integration

- Added `AmbientJourneyPlaybackController` to connect the world-scoped journey session, scene composer, event director and playback coordinator.
- Starting a journey now submits a composed initial scene with world/environment layers and acoustic profile to the playback engine.
- Environment transitions diff stable layer IDs, fade out removed layers, fade in newly introduced layers, and apply the new environment's acoustic profile through the existing scene contract.
- The controller advances from an explicit caller-supplied monotonic time via `tick`; it owns no hidden scheduler or background thread. A lifecycle-aware service/UI owner must call it while playback is active.
- Scene event pools are passed into a world/environment-scoped event director. Eligible events become non-looping signature-event voice requests, while the playback coordinator continues enforcing the hard voice and one-shot limits.
- Added unit tests for initial scene submission, transition timing/layer-plan updates and stop behavior. Tests/builds remain deferred to the consolidated verification pass.
- Remaining integration: the Android foreground service still needs to own and tick this controller, expose selected world/mix settings through service commands, and handle audio focus/device interruptions. Real audio playback also remains unavailable until the manifest contains legitimate licensed assets.
- Follow-up hardening: the journey controller now retains a selected future event until its scheduled time, marks it played only when due, and consults the coordinator's active one-shot count before scheduling more events.
- Foreground-service integration: the service now creates a world-scoped journey controller after the AudioTrack engine starts, accepts an optional world ID on start, ticks the journey on a service-owned scheduled executor, and pauses/cancels/resumes/stops the ticker with playback lifecycle. The default world is Medieval Fantasy until the Ambient UI passes a selected world. Runtime still fails closed without a populated licensed asset pack. No build/tests run.
