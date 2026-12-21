# Shatsu Platform Navigation Audit

Updated: 2026-12-21
Branch: `shatsu/product-foundation`
Scope: Android manifest, activity entry handling, Compose destination restoration, media-session entry points, Android Auto browse tree and download notifications.

## Findings

### 1. Android activity and external entry points

- `MainActivity` is exported, uses `singleTask`, and is the target of the enabled launcher alias. Multiple disabled launcher aliases target the same activity for alternate icons.
- The manifest does not declare a general HTTPS app-link or custom Shatsu deep-link intent filter on `MainActivity`.
- `MainActivity.extractNavDestination()` accepts the extras `NAV_DESTINATION`, `nav_destination`, or `destination`. Firebase-style message extras are interpreted as an updater entry.
- `onNewIntent()` updates the activity intent and a Compose-observed navigation destination, then handles the playlist retry intent.
- The only inspected browsable custom-scheme callback is Discord Social SDK's `discord-1553114990909591732` authentication callback. It is not a Shatsu navigation route.
- `TvActivity` is separately exported for the Leanback launcher. The manifest also declares optional Android Automotive metadata.

**Implication:** Shatsu should introduce a typed, validated internal entry-route model before adding any external links. Keep Discord OAuth callback routing isolated from app destinations. Do not treat arbitrary intent strings as trusted route names.

### 2. Destination restoration and route state

- `AppDestination` currently defines only `HOME`, `EXPLORE`, and `LIBRARY`.
- `AuralisApp` derives the initial destination from the persisted `defaultOpenTab` appearance preference.
- `currentDestination` is held in `rememberSaveable`, so Compose can restore the selected top-level tab after activity/process recreation when saved state is available.
- `detailOriginDestination` and `visitedDestinations` use ordinary `remember`, not saveable state. They are not equivalent to a durable nested navigation back stack.
- The default-tab preference is applied once using `hasAppliedDefaultTab`; this should be considered when defining launch-intent precedence and restoring a prior selected destination.
- MainActivity forwards a changed intent destination to the app, but the observed code maps the special updater route; there is no comprehensive typed destination parser for all Shatsu surfaces.

**Implication:** Keep top-level destination restoration separate from nested detail stacks and transient overlays. Define explicit precedence: valid external entry route first when intentionally requested, otherwise restore saved destination, and only apply default-open-tab preference on a genuinely fresh navigation state. Avoid overwriting restored state on every recomposition or notification tap.

### 3. Media session and lock-screen entry

- `AuralisMediaService` is an exported `MediaLibraryService` with Media3 library and legacy browser service actions.
- It builds a `MediaLibrarySession` around a forwarding player and supplies a session activity PendingIntent targeting `MainActivity` (or `TvActivity` in TV mode).
- The session activity PendingIntent uses request code 0, immutable/update-current flags, and `SINGLE_TOP | CLEAR_TOP`. It currently opens the app without a Shatsu-specific destination extra.
- The service includes explicit playback commands and custom Android Auto commands. Playback is owned by the audio-player/service path, not by whichever Compose destination is visible.
- An idle-session timeout persists the queue before releasing the self-controller and stopping the service; an active Together room prevents this idle shutdown.

**Implication:** Preserve the media session's app-opening contract while allowing the activity to restore the user's last app destination. Do not route lock-screen taps to Ambient or Together by default. Keep media playback lifecycle independent from tab visibility.

### 4. Android Auto browse tree

- Android Auto is backed by `SurfaceLibrary` and `AuralisSessionCallback` in the media service, not by Compose's bottom navigation.
- The root and child browse callbacks expose music-oriented sections including Quick Picks, Recent, Favorites, Library, Playlists, Downloads, Artists, Albums, Top Played and Recent Searches, with browsing behavior varying for car/system UI controllers.
- Search, voice-search resolution, playlist/collection browsing, playback selection, shuffle/radio and car-specific custom commands are handled by the media library callback.
- The inspected root tree contains no Adventuring Ambient soundscape destinations and no Listen Together room-management destination.

**Implication:** Keep Android Auto focused on music discovery and playback. Do not expose Ambient worlds or Together room administration in the car browse tree as part of the five-tab phone navigation redesign. Preserve current media IDs, browse IDs, command names and queue-selection behavior unless a separately versioned compatibility change is designed.

### 5. Notification and download entry points

- Playlist download notifications open `MainActivity` with `PLAYLIST_DOWNLOAD_JOB_ID`; pause, resume, cancel and retry use an internal non-exported action receiver with immutable PendingIntents.
- The current download content intent does not set a Shatsu destination. It relies on the app's normal launch/restoration path.
- MainActivity also recognizes retry intent data and handles it when a new intent arrives.
- Firebase messaging service is non-exported. MainActivity currently interprets Firebase-style launch extras as an updater entry; exact FCM payload producers and every notification construction site still need a repository-wide call-site audit.
- Media playback notification/session activity opens MainActivity or TvActivity through the media session PendingIntent.

**Implication:** Define notification entry semantics explicitly: download notifications should open Library > Downloads (or the exact job detail surface); updater notifications should open the updater; playback notifications should restore the app without hijacking the current destination. Use stable, validated route IDs and unique PendingIntent identity where distinct payloads must coexist.

## Shatsu destination contract

| Destination | Entry and behavior | State/lifecycle contract |
|---|---|---|
| Listen | Default/fresh-launch destination; home/discovery listening surface. | Restorable top-level destination. Player remains global. |
| Search | Search and nested artist/album/search results. | Query and nested detail state should survive temporary overlay/player transitions; same-tab re-tap returns to Search root. |
| Library | Playlists, favorites, downloads, history/library collections. | Download notification should deep-open Downloads/job context. Preserve playlist IDs and local data. |
| Together | First-class top-level destination for room discovery, create/join and active room controls. | Room session remains owned by Listen Together manager and survives tab changes. Separate Connect remote-device selection. Host/guest permission rules remain authoritative. |
| Ambient | First-class top-level destination for Adventuring Ambient world selection, soundscape controls and active ambient session. | Distinct from existing Now Playing Ambient Mode presentation. Start/stop ambient playback only through explicit user action; keep ambient audio service/lifecycle independent of music playback and avoid fake keepalive. |
| Settings/Profile | Global destination/surface reachable consistently from profile/avatar entry. | Settings should not consume a primary tab slot. Preserve legacy preference keys and account compatibility. |

## Back and launch precedence

1. Close the topmost transient modal/sheet first.
2. Collapse expanded Now Playing before leaving the current underlying route, unless a modal inside the player owns Back.
3. Pop nested Search/Library detail state to its root.
4. Return from a global Profile/Settings/History/Stats surface to its recorded origin.
5. For top-level tabs, return to the previously visited tab according to the defined navigation policy, then fall back to Listen.
6. A validated explicit notification/deep-link route may open its intended surface; ordinary launcher/media-session entry should restore the last valid destination.
7. Process recreation must restore selected destination and supported nested route state without resurrecting stale transient overlays or invalid room/job IDs.

## Implementation safeguards

- Introduce a typed route/entry model and a single intent parser. Reject unknown values and validate IDs before navigation.
- Keep OAuth callback handling separate from Shatsu app routing.
- Use stable route identifiers; do not serialize enum ordinal values into notifications or external URLs.
- Use unique PendingIntent request codes or data URIs when two notifications need different extras/actions. Keep action receivers non-exported unless an external platform contract requires otherwise.
- Keep Android Auto's MediaLibraryService browse tree independent from Compose destinations.
- Preserve media-session notification, queue, playback-resumption and car browse contracts during UI changes.
- Treat Together and Ambient as independent feature state owners, not disposable tab-local state.
- Do not add Ambient to Android Auto without a separate safety/usability review.
- Do not change exported flags, permissions, URI schemes, production notification payloads or backend protocols without auditing all producers/consumers and explicit approval.

## Open verification items

- Repository-wide inventory of every PendingIntent, notification builder, FCM payload producer, shortcut/widget intent and third-party callback.
- Exact Android Auto controller behavior on supported head units and the app's browse tree tests.
- Full Back behavior and saved-state restoration for nested Search/Library, player, Together and Ambient surfaces.
- Notification collision behavior across multiple download jobs and updater/playback notifications.
- Deep-link validation, verified app links, task-stack behavior and process-death recovery.
- Runtime verification is deferred to the consolidated QA phase; this audit is source inspection only.

## Source owners inspected

- `android/app/src/main/AndroidManifest.xml`
- `android/app/src/main/java/com/auralis/music/MainActivity.kt`
- `android/app/src/main/java/com/auralis/music/ui/AppDestination.kt`
- `android/app/src/main/java/com/auralis/music/ui/AuralisApp.kt`
- `android/app/src/main/java/com/auralis/music/service/AuralisMediaService.kt`
- `android/app/src/main/java/com/auralis/music/data/download/PlaylistDownloadNotifications.kt`

No source implementation, tests, builds, APKs, production notification payloads, backend services or account data were changed.


## Follow-up: notification producers and PendingIntent identity

The first pass above has now been extended with the concrete notification producers visible in the Android source tree.

### Confirmed producers and launch semantics

| Producer | Intent target / action | Identity and payload | Shatsu handling |
|---|---|---|---|
| Media3 playback session | MainActivity, or TvActivity in TV mode | Session activity PendingIntent, request code 0, immutable + update-current, SINGLE_TOP + CLEAR_TOP; no route extra | Restore the last valid app destination; never force Listen, Together or Ambient. |
| Playlist download progress / paused / finished | MainActivity | Per-job request code derived from job ID; job ID extra; immutable + update-current; retry uses a separate retry request slot | Open Library > Downloads and select the validated job when that destination is implemented. |
| Playlist download pause/resume/cancel/retry | Internal PlaylistDownloadActionReceiver | Broadcast PendingIntents use per-job request code plus action slot; receiver is non-exported; immutable + update-current | Keep actions as service/job operations, not top-level navigation. Preserve job/action validation. |
| Firebase update / announcement notification | MainActivity | Current implementation uses fixed request code 2001 and fixed notification ID 9002; nav_destination data value is copied to NAV_DESTINATION; immutable + update-current | Replace raw string routing with a small allowlisted entry-route parser. Updater is the only currently established route. |

### FCM-specific findings

- AuralisFirebaseMessagingService subscribes to app_updates and announcements topics.
- onMessageReceived() chooses nav_destination from the data payload, defaulting to updater, and forwards it as an intent extra.
- The notification uses one fixed notification ID and one fixed PendingIntent request code. This means later notifications can replace/update the earlier notification and PendingIntent payload; this is acceptable only if the product intentionally treats these as a single update/announcement slot.
- The nav_destination value is currently not validated at the notification producer. Validation must happen at the activity boundary, and producer-side allowlisting should be added when the payload contract is updated.
- No server-side FCM payload producer was inspected in this pass. The Android client establishes the consumer contract only.

### Inventory boundary and unresolved items

- Confirmed Android manifest entry points include MainActivity, TvActivity, Discord Social SDK's custom-scheme authentication callback, MediaLibraryService, MediaButtonReceiver, Firebase messaging service, playlist download job service, internal download action receiver, FileProvider and the Connect presence service.
- The inspected main Android source tree contains a playlist download notification producer, Firebase update/announcement notification producer and Media3 media-session notification/session activity path.
- The repository tree did not expose a dedicated Android home-screen widget or app-shortcut implementation in the paths reviewed. This is a source-tree observation, not proof that no platform-generated or library-provided shortcut exists.
- Discord OAuth callback is a third-party authentication callback, not a Shatsu deep link. Keep it separate from app route parsing.
- No general app-link/custom URI scheme for Shatsu is declared on MainActivity.
- GitHub's code-search endpoint returned no usable code-search matches in this audit session; this section is based on the concrete source files listed below, not a claim that every PendingIntent call site across every platform module has been exhaustively enumerated.
- AppUpdateWorker and the playlist download action receiver do not create activity navigation PendingIntents in the inspected source. The worker is not an independent app-route producer.

### Route and notification implementation contract

1. Define a sealed/typed AppEntryRoute with a strict parser for the existing updater route and future first-party routes. Unknown or malformed values fall back to normal restoration.
2. Give notification entry routes explicit, stable IDs (for example library_downloads plus an opaque job ID), never enum ordinals or arbitrary Compose route strings.
3. Preserve notification action identity. For multiple download jobs, content/action PendingIntents must remain unique by stable request identity or data URI; do not accidentally collapse distinct jobs into the same token.
4. Keep playback session activity PendingIntent route-free so lock-screen/media taps restore the current app state.
5. Treat the FCM update/announcement notification as a single replaceable slot unless a product requirement says otherwise. If notifications become individually addressable, use stable per-message IDs and distinct PendingIntent identities.
6. Validate opaque job IDs against the local download-job store before navigating to a job detail surface. A notification extra is input, not proof the job exists.
7. Keep download action receivers non-exported and preserve immutable PendingIntent flags.
8. Do not add Ambient or Together as notification defaults. Explicit room invitations or ambient-session controls require their own separately reviewed notification semantics.

### Additional source owners inspected

- android/app/src/main/java/com/auralis/music/service/AuralisFirebaseMessagingService.kt
- android/app/src/main/java/com/auralis/music/service/AppUpdateWorker.kt
- android/app/src/main/java/com/auralis/music/data/download/PlaylistDownloadActionReceiver.kt
- android/app/src/main/java/com/auralis/music/data/sync/RoomActivity.kt
- android/app/src/main/java/com/auralis/music/ui/tv/TvActivity.kt
- android/app/src/main/java/com/auralis/music/data/download/PlaylistDownloadNotifications.kt

This follow-up remains source inspection only. No payload producer, notification, manifest, activity, receiver, backend, account data, tests, build or APK was changed.
