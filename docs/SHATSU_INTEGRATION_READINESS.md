# Shatsu Integration Readiness

Updated: 2026-12-21
Branch: `shatsu/product-foundation`
Status: **Readiness contract drafted; source audit baseline established, not runtime-verified.**

This document closes the initial architecture/dependency audit as a planning baseline. It is not a claim that every subsystem is production-ready. Open source-level questions, legal review, and all runtime verification remain explicit gates.

## 1. Non-negotiable compatibility contracts

### Local data
- Treat Room database `auralis_music.db` schema v12 as the current legacy baseline.
- Preserve existing track, playlist, playlist-track, saved artist/album, history, play-count, search-history, lyrics, negative-lyrics and playback-event records.
- Treat track IDs, playlist IDs, download filenames/metadata keys and restored account IDs as opaque identifiers. Do not regenerate or rename them during UI or provider work.
- Preserve playlist order, duplicate entries, custom metadata and references during any import or conversion.
- Never rely on `fallbackToDestructiveMigration()` as an acceptable user-data migration strategy. Before a schema change, enumerate all supported upgrade paths, add explicit migrations and verify preservation. Do not remove the fallback until the replacement policy is deliberate and tested.

### Provider and playback identity
- YouTube Music is the only active catalog direction in Shatsu.
- Legacy Spotify session state and Spotify IDs are compatibility data until a separately verified migration/deprecation step. Hiding an old provider must not silently sign the user out, clear credentials, delete imported playlists or invalidate lyric matches.
- Keep catalog identity, local library identity and playback identity distinct. Any cross-provider mapping must be additive, provenance-aware, confidence-scored and reversible.
- Do not alter the existing unofficial YouTube stream-resolution implementation as part of visual or navigation work. It requires a dedicated call-graph, policy and resilience review. Do not add DRM/Premium bypass, stream proxying, hidden ad blocking or extraction workarounds.

### Accounts and cloud protocols
- Firebase Auth UID remains the account identity boundary unless a future migration is explicitly approved.
- Account/library sync, Connect and Listen Together are separate systems with distinct authorization, persistence and lifecycle semantics. Do not merge their responsibilities.
- Preserve Cloudflare Worker route contracts, Durable Object identity/routing, staging/production namespace separation, Firestore security rules and the library migration authority fence.
- Preserve operation IDs/idempotency, revisions/epochs, ownership checks, account isolation, payload limits and monotonic playback/listening semantics.
- Together guest participation is not equivalent to an authenticated account. Keep guest permissions constrained.
- Never point local development at production, deploy Workers, edit production Firebase/Firestore configuration, migrate accounts or mutate live data without explicit approval.

### Media and external integrations
- Preserve Media3 MediaSession/MediaLibraryService platform entry points, media buttons, Android Auto browsing and notification actions when navigation is redesigned.
- Preserve background playback lifecycle, audio focus/interruption handling, queue restoration and service notification behavior.
- Keep Sound Studio's processor chain separate from the new Ambient source. Ambient must not inspect, extract, proxy or process the music stream.
- Preserve existing permission-backed features only when their UX, consent and lifecycle are implemented. Do not request microphone access until a user explicitly invokes voice search or recognition.

## 2. Final verification gates

All gates below are for the single consolidated verification phase after planned feature integration. Do not create interim APKs or require repeated user testing.

### Install, upgrade and local-data matrix
- Fresh install with no account; first launch, onboarding, local playback and local library.
- Upgrade from the current Auralis/Shatsu-compatible database baseline, including populated Room v12 data.
- Upgrade with old Spotify catalog preference/session state present; verify no crash, sign-out, data deletion or accidental provider reactivation.
- Mixed legacy playlists: duplicates, order, unavailable matches, ambiguous matches, custom titles/artwork and opaque IDs.
- Existing downloads: file/metadata identity, offline listing, playback failure messaging and storage permissions across supported Android versions.
- Database migration failure/rollback behavior; no destructive fallback data loss.
- Account restore and cloud merge with old IDs, offline edits, retries, duplicate operations and revision conflicts.

### Playback and system integration
- Cold start, warm start, process death, task removal, service recreation and queue restoration.
- Lock-screen and notification controls; headset/media buttons; audio focus loss/gain; phone call/alarm interruptions; Bluetooth connect/disconnect; wired headset unplug.
- Playback while app is backgrounded and screen is off; notification permission denied/granted; Android Auto browse/control.
- Stream resolution failure, expired/invalid response, network loss/recovery and unsupported media states. Verify honest errors and no false success.
- API-level checks across min SDK 24 through target SDK 35, with focused tests for Android 13 notification permission and Android 14+ foreground-service/job restrictions.

### Feature compatibility
- Lyrics provider fallback, cached lyrics, TTML/LRC parsing, word/syllable timing, translation/romanization, duet/speaker layout, seek synchronization and track-ID matching.
- Listen Together host/guest roles, queue permission checks, approval, reconnect, heartbeat, drift correction, room expiry, anonymous guest boundaries and Firestore compatibility.
- Connect device presence, handoff ownership/lease/version transitions, disconnect and recovery.
- Sound Studio processor ordering, bypass, settings persistence, audio-session lifecycle, CPU/battery cost and interaction with playback controls.
- Adventuring Ambient scene scheduling, anti-repeat/cooldowns, silence gaps, voice limits, music balance, spatial fallback, audio focus, Bluetooth and 60-minute soak; prove Ambient remains independent from music data.
- Accessibility, reduced motion, large text, contrast, screen readers, RTL/locales and low-memory behavior.

### Backend and security
- Firebase emulator rules: account isolation, ownership, anonymous guest restrictions, schema/size validation and migration fence.
- Worker tests: auth/token expiry, replay/idempotency, quota/rate limits, account-scoped routing, migration/import, settings, stats and Together lifecycle.
- Staging-only integration checks for Connect/library/Together after local tests; no production deployment or live-data mutation.
- Verify account deletion and credential/session cleanup semantics; current audit flagged incomplete immediate token revocation/account-deletion handling.

## 3. Non-deploying CI proposal

Add CI only after repository build prerequisites and license constraints are reproducible. Workflow must be validation-only and must not contain deploy, release, publish, Firebase mutation, Worker deployment or production secret steps.

Recommended jobs:
1. Repository hygiene: whitespace, formatting, generated-file checks and secret scanning.
2. Android static checks and lint.
3. Android unit tests and shared Kotlin tests.
4. Cloudflare Worker Node test suite.
5. Firestore emulator rules tests.
6. Dependency inventory and license/notice report, including native artifacts and bundled assets.
7. Debug assembly after integration; release-variant configuration/signing validation must use externally supplied secrets and must never fall back to debug signing for a public release.
8. Artifact retention only for explicitly requested internal QA builds; no automatic public release.

CI should use pinned tool versions, least-privilege permissions, read-only tokens where possible, dependency caching with integrity checks and no production credentials. Keep platform-specific desktop jobs separate from the Android critical path.

## 4. Manifest and component review disposition

The manifest currently declares network, storage compatibility, network-state/change, wake lock, foreground-service base/media-playback/connected-device/data-sync, user-initiated jobs, notifications, microphone, audio-settings and package-install permissions.

| Item | Source-level disposition | Required closure evidence |
|---|---|---|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Core network functionality | Retain; validate error/offline behavior. |
| `RECORD_AUDIO` | Feature-backed by voice search/music recognition | Verify runtime consent, user-visible active state, cancellation and recorder release. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Owned by MediaLibraryService | Verify platform media integration and Android 14+ behavior. |
| `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Owned by ConnectPresenceService | Verify service start conditions, notification/stop behavior and API requirements. |
| `FOREGROUND_SERVICE_DATA_SYNC` | WorkManager foreground service declared as dataSync | Trace every foreground worker and confirm service type/use meets current platform rules. |
| `RUN_USER_INITIATED_JOBS` | PlaylistDownloadJobService declared with BIND_JOB_SERVICE and non-exported | Verify scheduling/cancellation/progress and API 34+ behavior. |
| `CHANGE_NETWORK_STATE` | Likely unnecessary; observed monitor reads state | Search complete source for network mutation APIs; remove only in a dedicated tested change. |
| `WAKE_LOCK` | Not yet fully mapped | Identify acquire/release owners and timeout/exception cleanup. |
| `MODIFY_AUDIO_SETTINGS` | Not yet fully mapped | Map AudioManager/routing calls and prove the permission is required. |
| `REQUEST_INSTALL_PACKAGES` | Not yet fully mapped | Trace update/install handoff; assess whether a store/browser handoff can replace package installation. |
| `WRITE_EXTERNAL_STORAGE` (max API 28) | Legacy compatibility | Verify legacy export/download path and scoped-storage behavior; remove only after compatibility check. |
| Exported activities/receivers/services | Media platform entry points and launcher aliases intentionally exported; internal services/providers non-exported | Validate every exported component's intent filters, permission and input validation after route redesign. |
| Cleartext traffic | Application-wide `usesCleartextTraffic=true` | Inventory every HTTP endpoint/consumer, then constrain or remove cleartext in a separate change with local endpoint compatibility verified. |

This is not authorization to remove permissions or components in this document.

## 5. Release and reproducibility blockers

- **Signing:** current release build configuration was observed using debug signing. Public release signing must be separately configured with externally managed secrets and verified without committing keystores/passwords.
- **Cleartext:** global cleartext allowance requires a complete endpoint audit and a narrowly scoped remediation.
- **Embedded values:** BuildConfig provider/client values are extractable from the APK; do not treat embedded client identifiers/secrets as confidential. Move true secrets server-side and rotate exposed credentials as appropriate.
- **Firebase configuration:** real `google-services.json` stays local/secret-managed; only example config belongs in the repository.
- **Native/local SDKs:** Discord Social SDK/WebRTC local JARs, CMake and NDK requirements must have documented, authorized, reproducible acquisition. Do not commit proprietary binaries without permission.
- **Licensing/notices:** GPL-3.0 obligations and all dependency, transitive, native, font, icon, artwork and sound licenses require a generated inventory and human review. Ambient audio must be original/commissioned/CC0 or otherwise properly licensed with required attribution and source records.
- **Privacy:** account deletion, token/session revocation, analytics/listening history retention and microphone use need explicit user-facing behavior and backend verification.
- **Distribution/update:** package identity, update/install path and permission policy must be decided before release.
- **Third-party playback:** unofficial YouTube integration has reliability and policy risk; document supported behavior and avoid adding circumvention mechanisms.

## 6. Audit completion status

**Established and documented**
- Fork/branch baseline and project workflow constraints.
- Initial app architecture, playback/catalog/provider relationships, local data identity, lyrics, Together/Connect separation, Sound Studio chain and backend boundaries.
- Provider migration risks and legacy Spotify data-preservation requirements.
- Dependency/build configuration baseline, local/native SDK constraints, project license and known release blockers.
- Initial manifest permission and exported-component inventory, with several concrete service owners.

**Still open**
- Exact call-site closure for WAKE_LOCK, MODIFY_AUDIO_SETTINGS, REQUEST_INSTALL_PACKAGES, DATA_SYNC and legacy storage.
- Complete navigation/deep-link/back-stack and player lifecycle verification.
- Full resolved dependency/native/asset license inventory.
- Complete Worker/Firestore rule edge-case review and account deletion/revocation design.
- Runtime validation, all automated tests and physical-device QA.
- Final YouTube playback integration policy/resilience decision.

Batch 1 is therefore **closed as an architecture/readiness baseline only**, not as a production-readiness sign-off. These open items remain tracked gates for their owning implementation batches and final verification.

## 7. Immediate next phase

Begin Batch 2: Shatsu visual identity and navigation architecture. First produce a route/back-stack inventory and screen hierarchy, then define design tokens, typography, surfaces, artwork color behavior, motion/accessibility rules and player surfaces. Keep this phase focused on architecture/specification before broad UI implementation. Preserve all external media/service entry points listed above.

No APKs, tests, deployments, releases, account migrations or production mutations were performed in this readiness batch.
