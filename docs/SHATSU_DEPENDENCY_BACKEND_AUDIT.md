# Shatsu dependency and backend audit

Status: source/configuration audit only. No builds, tests, deployments, Firebase changes, Worker changes, credential changes, or production writes were performed.

Scope reviewed:
- Android Gradle catalog and application build configuration
- Android manifest permissions and exported component declarations
- Shared multiplatform module build configuration
- Firebase Firestore rules, indexes, emulator test files and deployment notes
- Cloudflare Worker package, Wrangler configuration, protocol and authentication entry points
- Android account sync, restore, stats sync, Listen Together and Connect entry points
- Repository workflow and license/notice file inventory

## 1. Backend topology

The codebase has three distinct cloud systems. Keep them isolated in the Shatsu architecture and UI:

| System | Client/server path | Responsibility | Compatibility boundary |
|---|---|---|---|
| Account/library sync | Android AccountSyncHub / LibraryCloudClient; Worker `/v1/library`; Firestore legacy library | Favorites, playlists, saved artists/albums, pins, migration authority and durable library operations | Account identity is the verified Firebase UID; old Firestore clients coexist with the Worker migration fence |
| Connect | Android AuralisConnect; Worker `/v1/connect`; per-account Durable Object | Cross-device playback ownership, queue, session, device presence and playback intent | Firebase ID token authentication; device IDs are client-selected identifiers, not hardware attestation |
| Listen Together | Android ListenTogetherCloud; Worker `/v1/together`; Firestore fallback | Room playback, members, recommendations and room state | Existing Firestore rooms remain joinable; anonymous Firebase users are allowed for room participation |

Account sync and Listen Together use HTTPS Worker origins; Connect uses WSS. Android build configuration rejects missing/non-production endpoints for the normal variant and defines a separate `syncPilot` application variant with staging endpoints. Do not change endpoint selection, rollout flags, namespace bindings, Firebase project identity, or Worker configuration as part of a UI redesign.

The Worker uses Cloudflare Durable Objects for Connect accounts, library accounts and Listen Together rooms, plus a legacy library budget object. Wrangler config includes distinct production and staging namespaces and rate limits. The Worker verifies Firebase ID tokens before routing to account-scoped objects. The account is derived from the verified token, not accepted from a client-supplied UID.

## 2. Authentication and data ownership

- Firebase Auth is the identity source for account sync and Connect.
- Connect refuses anonymous accounts; Listen Together can accept anonymous participants.
- Android AccountSyncHub only requests an ID token for the currently signed-in, non-anonymous user whose UID matches the requested account.
- Account restore is transactional and tracks which library items were introduced by account restore so sign-out cleanup can avoid deleting locally created/imported content.
- Stats sync stores listening events by UTC day and uses stable event keys/overlap windows to reconcile ongoing listens.
- Listen Together falls back to Firestore when its Worker endpoint is not enabled or a legacy room needs it.
- The library migration uses a server-only Firestore `libraryAuthority/{uid}` fence. Firestore rules deny clients access to that authority document and prevent legacy clients from changing fenced library fields.

**Shatsu requirement:** do not make the local database, Firestore, or Worker independently authoritative for the same data. Preserve the existing ownership/authority model and document which system wins for each data type before changing sync.

## 3. Security and rollout findings

### Positive controls already present
- Firestore rules scope account documents to the authenticated UID and deny collection-wide user listing.
- Connect rules require a real non-anonymous account and validate device/session/queue/intent shapes and version/ownership transitions.
- Listen Together room creation is host-bound; room listing is denied; member writes are scoped to the caller's member ID.
- The Worker authenticates Firebase tokens before routing and scopes Durable Objects by verified UID or room identity.
- Worker rate limits exist for Connect upgrades, library requests and Together upgrades.
- Staging has separate Durable Object namespaces and a staging-only identity secret path.
- Firestore emulator tests cover Connect rules and library migration fencing.
- Deployment documentation explicitly marks the Connect intent rules change as not deployed and gives a review/test/rollback procedure.

### Risks and required follow-up
1. **Global cleartext traffic:** the main Android application sets `android:usesCleartextTraffic="true"`. This is broader than a local-development exception. Inventory every HTTP consumer and local endpoint first, then replace with a narrowly scoped network security configuration or remove it only after compatibility tests.
2. **Release signing:** the Android `release` build type currently signs with the debug signing config. This must not be used for a public release. Establish a secure release-signing workflow using externally supplied signing credentials; never commit a keystore or passwords.
3. **BuildConfig credentials:** YouTube and Spotify client values are inserted into generated BuildConfig constants. Anything embedded in an APK is extractable; a client secret must not be treated as confidential. The Shatsu provider migration should remove Spotify from active product use only after the legacy import/data compatibility plan is complete. Review whether any remaining client credential should be public, restricted, or moved server-side.
4. **Production configuration is mandatory:** normal Android builds require production WSS and HTTPS Worker origins. The staging variant is explicitly separate. Keep staging endpoints out of public release builds.
5. **Worker configuration contains project identifiers and namespace IDs:** these are deployment configuration, not credentials, but any change to them is an infrastructure migration and must not be made casually.
6. **Firebase config:** the repository contains only a placeholder `google-services.example.json`; the real Firebase config is expected to remain local/ignored. Never add the real file or service credentials to the repository.
7. **Account deletion and token revocation:** Connect protocol notes that an already-issued Firebase token may retain access until expiry and that account deletion is not implemented in the client. Preserve this documented limitation; do not imply immediate revocation or deletion support.
8. **Rules and backend are coupled:** changing Firestore document shapes or Worker protocol requires compatibility tests for released clients, emulator rules tests and a staged rollout/rollback plan.

No production deployment or live Firebase rules inspection was performed during this audit.

## 4. Android permission and component inventory

The main manifest currently declares:
- Network: `INTERNET`, `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE`
- Storage compatibility: `WRITE_EXTERNAL_STORAGE` capped at API 28
- Playback/background: `WAKE_LOCK`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- Other foreground service types: `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `RUN_USER_INITIATED_JOBS`
- Notifications: `POST_NOTIFICATIONS`
- Audio: `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS`
- Package installation: `REQUEST_INSTALL_PACKAGES`

The manifest also declares package/intent queries for Custom Tabs, Discord RPC, speech recognition, Google music recognition and TTS. The main media service is exported for platform media integration; Connect presence service and Firebase messaging service are not exported. A FileProvider is non-exported. Several launcher aliases are exported to expose selectable launcher icons.

Do not remove permissions based only on the manifest. Before changing them, map each permission to the feature and runtime call site:
- `RECORD_AUDIO`: identify the exact music recognition/voice capture feature and its consent path.
- `REQUEST_INSTALL_PACKAGES`: identify the in-app update/install flow and whether a browser/store handoff can replace it.
- `CHANGE_NETWORK_STATE`: verify whether any code actually changes network state; network monitoring alone usually needs only network-state access.
- `FOREGROUND_SERVICE_CONNECTED_DEVICE` and `FOREGROUND_SERVICE_DATA_SYNC`: confirm corresponding service types and Android version requirements.
- `WRITE_EXTERNAL_STORAGE`: verify legacy download/export paths and scoped-storage behavior.
- `MODIFY_AUDIO_SETTINGS`: map audio routing/effects and media-session behavior.
- `RUN_USER_INITIATED_JOBS`: verify use of the corresponding platform API.

The manifest has multiple exported activities/receivers for launcher, media, automotive and platform entry points. Any redesign of deep links, notification actions, media buttons, Android Auto or launcher aliases must preserve the required external entry points while keeping internal components non-exported.

## 5. Dependency and build baseline

Observed versions in the version catalog:
- Android Gradle Plugin 8.7.3; Kotlin 2.0.21; KSP 2.0.21-1.0.27; Google Services plugin 4.4.4.
- Compose Multiplatform 1.7.3; Compose BOM 2024.12.01; Material 3 1.3.1.
- Media3 1.5.0; Room 2.6.1; DataStore 1.1.1.
- OkHttp 4.12.0; Coroutines 1.9.0; Kotlin serialization 1.7.3.
- Firebase BOM 33.7.0; Credentials 1.3.0; Google ID 1.1.1.
- WorkManager 2.9.1; Coil 2.7.0; Coil 3.0.4 in the shared module.

Notable direct app dependencies include Media3 ExoPlayer/session/UI/common/OkHttp datasource/Transformer and HLS; Room; DataStore; OkHttp/logging; Coroutines; Firebase Auth/Firestore/Realtime Database/Messaging; Android Credentials/Google ID; WorkManager; Rhino; NewPipe Extractor; Tinypinyin; a vendored Zemer cipher module; reorderable UI; AndroidX Browser; Coil/Palette; and local Discord SDK JARs.

The shared multiplatform module includes Compose runtime, collection, Coroutines, serialization, OkHttp, Tinypinyin, Kuromoji IPADIC and org.json (compileOnly on Android, implementation on desktop). Keep Android and desktop dependency scopes distinct.

### Local/native dependencies
- `android/app/libs/discord_partner_sdk.jar` and `libwebrtc.jar` are referenced as local files. The source comment identifies them as Discord's official Android Social SDK and WebRTC native support. They are not reproducible from the Maven catalog alone; preserve the required local acquisition and licensing instructions, and do not commit private/vendor binaries without authorization.
- The app uses external native build/CMake and NDK 27.2.12479018. Native ABI packaging materially affects APK size.
- The local Discord SDK is a release reproducibility and licensing checkpoint, not a reason to remove Discord features without product approval.

### License and notices
- The repository root license is GPL-3.0. Auralis-derived Shatsu distributions must preserve applicable license notices and source-code obligations.
- The tree includes separate Zemer Cipher LICENSE/NOTICE files and bundled third-party notices for Kuromoji and Kawarp-related assets. Android packaging currently excludes some generic META-INF license files while merging Kuromoji CONTRIBUTORS; verify a complete in-app/redistributed third-party notices inventory before release.
- Dependency-level license review is still required for every resolved artifact, transitive dependency, native binary, font, icon, sound and artwork. This audit did not resolve the complete dependency graph or legal status of every asset.

## 6. CI and verification status

The inspected `.github` directory contains only `.github/FUNDING.yml`; no GitHub Actions workflow files were found in the branch tree. This is a source-tree observation, not a check of every external CI service.

Existing automated coverage includes:
- Firestore emulator rules tests for Connect and library migration fences.
- Cloudflare Worker Node tests for auth, protocol/core logic, library migration, settings, listening stats and Together.
- Android unit tests and shared/desktop tests across playback, Connect, sync and UI behavior.

No tests were run as part of this audit, consistent with the project decision to defer builds and consolidated testing until feature integration is complete. Before the final integrated build, add or confirm CI that runs formatting/static checks, Android unit tests, shared tests, Firestore emulator rules tests, and Worker tests without deploying.

## 7. Decisions for Shatsu

1. Keep the three backend systems separate in domain boundaries and observability: account/library, Connect, and Together.
2. Keep Firebase Auth as the identity provider unless a separately approved migration plan replaces it.
3. Keep YouTube Music as the active catalog direction, but do not delete Spotify legacy data or code until source-aware identity, import conversion, lyrics matching, download identity and rollback are addressed in the provider migration plan.
4. Treat the current production Worker endpoints, Firebase project, Firestore rules, Durable Object namespaces and rollout flags as protected infrastructure.
5. Do not commit secrets, Firebase service credentials, local.properties, .env files, signing keys or local Discord binaries.
6. Defer broad permission cleanup, cleartext tightening and release-signing changes until each is mapped and can be handled in a dedicated, verified change set.
7. No app build, tests, deployment or production mutation in this batch.

## 8. Remaining audit work

- Complete call-site mapping for every manifest permission and exported component.
- Resolve the full Gradle dependency graph and generate a dependency/license inventory, including native ABIs and assets.
- Inspect the full Worker route handlers and Firestore rules tests for edge cases around account deletion, token expiry, replay, quota and legacy-client compatibility.
- Verify whether GitHub CI is absent or hosted externally; if absent, propose a non-deploying CI workflow.
- Reconcile Shatsu product features against these backend contracts before source implementation.

## 9. Permission call-site follow-up

This pass inspected concrete feature implementations and separated permissions with direct evidence from those that still need a complete call-site search. The following are source-level findings, not runtime verification.

| Permission | Evidence / likely owner | Audit disposition |
|---|---|---|
| `RECORD_AUDIO` | `AudioRecognitionManager` owns voice search and music identification; it uses Android `SpeechRecognizer` and `AudioRecord`. | Feature-backed. Keep only with clear user-initiated permission flow, visible listening state, and stop/release behavior. Verify the UI requests permission immediately before capture. |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | `ConnectPresenceService` calls `startForeground` with `FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE`; it exists to maintain the signed-in account's Connect handoff/presence while the task remains in Recents. | Feature-backed. Keep service non-sticky and user-visible; ensure Android 14+ service-type prerequisites and notification behavior are satisfied. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | `AuralisMediaService` is the MediaLibraryService/MediaSession playback owner. | Core playback permission. Preserve background playback and media controls. |
| `FOREGROUND_SERVICE_DATA_SYNC` | Manifest declaration exists, but this pass did not establish a matching service declaration/start path. | Unverified. Trace service type and all WorkManager/JobScheduler paths before retaining or removing. |
| `RUN_USER_INITIATED_JOBS` | `PlaylistDownloadJobService` is an API 34+ JobService for user-initiated playlist downloads and publishes progress/completion notifications. | Feature-backed. Verify its JobScheduler scheduling call, job constraints, persisted user intent, and cancellation path. |
| `REQUEST_INSTALL_PACKAGES` | `UpdateChecker` retrieves release metadata and APK URLs; this pass did not yet verify the installer handoff path. | Unverified. Find the exact install intent/PackageInstaller flow and confirm Play distribution policy before retaining. |
| `CHANGE_NETWORK_STATE` | `ConnectivityMonitor` registers a default network callback and reads capabilities; the inspected code does not change network selection/state. | Likely unnecessary, but do not remove until whole-branch call-site search is done. `ACCESS_NETWORK_STATE` is the permission that directly matches the inspected monitor. |
| `MODIFY_AUDIO_SETTINGS` | Audio output/effects and routing surfaces exist, but the complete platform API call map was not completed. | Keep pending targeted audit of AudioManager, routing, volume and effects calls. |
| `WRITE_EXTERNAL_STORAGE` (max API 28) | Legacy external-storage compatibility declaration; download/export implementation not fully traced here. | Verify legacy API 28 path and modern scoped-storage behavior before removal. |
| `WAKE_LOCK` | Playback and background operations are present; exact acquisition/release sites were not mapped in this pass. | Core candidate, but require balanced acquire/release and bounded lifetime evidence. |
| `POST_NOTIFICATIONS` | Foreground playback, Connect presence, downloads and update notifications use notification channels/builders. | Feature-backed on Android 13+; ensure runtime request is contextual and denial degrades gracefully. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | API/network clients and ConnectivityMonitor. | Core network permissions. |

### Component and exported-surface checks
- `ConnectPresenceService` is non-exported, non-sticky and not boot-started; this avoids advertising a phantom device after the app task is closed.
- `AuralisMediaService` is exported for Android media/platform integration. Preserve its MediaLibraryService intent filters and permission boundaries.
- Firebase messaging service is non-exported.
- FileProvider is non-exported.
- Launcher aliases are exported intentionally; verify every alias target and intent filter during UI/package-identity changes.
- `PlaylistDownloadJobService` is a platform JobService. Verify it remains non-exported and protected by the required JobService permission in the manifest.
- Automotive/TV and media receivers are platform integration surfaces; do not remove them as unused UI merely because they are not visible in the phone navigation.

## 10. Backend edge-case review

### Worker authentication and account isolation
- Worker routes authenticate the bearer Firebase ID token before selecting the account object; UID is taken from verified claims and passed through trusted internal headers.
- Library admin routes are unavailable (404) unless the server-only admin secret is configured. Migration begin additionally checks a pilot allowlist.
- Listen Together explicitly allows anonymous Firebase identities for guest participation; Connect and library routes use non-anonymous authentication.
- Tokens are checked at connection and expiry is carried to Durable Objects; sockets are closed/filtered when expired on relevant events. As already documented, this does not provide immediate revocation of a still-valid token.
- Connect device identifiers are account-scoped but client-selected. They are not proof of a physical device and should not be presented as such in UI or security claims.

### Library and data integrity
- Library edits are persisted before acknowledgement, use operation IDs for duplicate detection, revisions/epochs for concurrency, bounded operation payloads and bounded push deltas.
- Library migration has a server-controlled authority state and a Firestore write fence, plus explicit export/verify/import/commit/abort/rollback actions. Treat migration as an operational workflow with backups and operator review, not an app-startup side effect.
- Listening events are keyed by timestamp and track ID, merged by maximum listened duration, and bounded per day and per push. Preserve stable event IDs, UTC day bucketing and clear-before semantics.
- Account restore and local Room migration remain independent compatibility layers; do not conflate cloud-library migration with local database schema migration.

### Listen Together
- Worker assigns one Durable Object per room code and one active socket per user per room; replaced sockets lose command authority.
- Room state is stored in Durable Object SQLite; transient playback/presence fields use socket attachments to survive hibernation without writing every heartbeat.
- Empty rooms are cleaned up after a bounded interval and stale-host rooms are closed after a longer threshold.
- Firestore remains a compatibility/fallback path. Any client UI changes must not imply every room is hosted by Cloudflare or that old Firestore rooms are migrated automatically.
- Room codes are identifiers, not secrets; access control comes from Firebase authentication and the room protocol's membership/host checks. Avoid exposing room metadata in logs or analytics.

### Firestore test coverage
- Existing emulator suites cover Connect ownership/lease/version transitions, cross-account isolation, anonymous guest denial for Connect, document shape/size limits, playback intent monotonicity, and the library migration fence against old-client writes.
- Worker test script covers auth, Connect core/server, library storage/bridge/migration/automatic import, settings, listening history and Together core/server.
- Test source presence is not evidence of passing status. These suites were not executed in this batch.

## 11. Integration readiness consequences

Before source implementation or a consolidated build:
1. Produce an exact manifest permission-to-call-site table for every remaining permission, including the install handoff and audio routing APIs.
2. Verify all declared services/receivers/providers are correctly exported, protected and typed for target SDK 35.
3. Add non-deploying CI for Android/shared tests, Worker tests and Firestore emulator rules tests if no external CI exists.
4. Add dependency/license report generation and an explicit inventory for local Discord SDK binaries, native ABIs, fonts, artwork and sound assets.
5. Decide distribution channel and update strategy before retaining `REQUEST_INSTALL_PACKAGES`; Play Store policy differs from direct APK distribution.
6. Keep current backend protocol and database compatibility unchanged during UI and brand integration.
