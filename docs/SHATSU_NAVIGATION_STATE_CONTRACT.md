# Shatsu Navigation State and Restoration Contract

Updated: 2026-12-21
Branch: `shatsu/product-foundation`
Status: implementation contract; source integration not yet started.

## 1. State ownership

Navigation state is split into four scopes. Do not place feature lifecycle state inside the selected-tab composable.

| Scope | State | Owner / persistence |
|---|---|---|
| App shell | Selected top-level destination, route origin, navigation history | Root app shell; save selected destination and only the small stable route metadata needed for restoration. |
| Nested destination | Search query/result detail stack; Library collection/playlist detail; Downloads selection | Existing Search/Library ViewModels and repositories. Preserve their state owners; serialize only stable IDs and validated query state when required. |
| Global presentation | Now Playing, profile/settings, history/stats, transient menus and sheets | Root shell. Persist only deliberate durable presentation state; transient menus, dialogs and stale sheets reset closed after process death. |
| Feature session | Current playback queue/session, Together room/session, Ambient engine/session | Existing domain/service owners. These remain alive independently of the visible destination and are not recreated merely by tab switching. |

## 2. Stable destination identifiers

Use explicit stable string IDs, never enum ordinals:

| Shatsu destination | Stable ID | Legacy mapping |
|---|---|---|
| Listen | `listen` | `home`, `HOME` |
| Search | `search` | `explore`, `EXPLORE` |
| Library | `library` | `LIBRARY` |
| Together | `together` | no legacy top-level destination |
| Ambient | `ambient` | no legacy top-level destination |

Parsing is case-normalized and allowlisted. Unknown values do not navigate and must not crash; use the saved destination or fresh-launch default. Keep persistence migration additive and retain existing appearance preference keys.

## 3. Launch precedence

Resolve launch input once per new activity intent, not on every recomposition:

1. **Validated explicit entry route** from an app-owned notification or future verified deep link. Examples: updater, Library Downloads, a validated playlist/job detail, or an explicit room invitation.
2. **Restored saved shell state** when no explicit route was requested.
3. **Persisted default-open-tab preference** only when no restorable shell state exists.
4. **Listen** as the safe fallback for invalid/missing preference values.

A media-session/lock-screen tap carries no app route and therefore follows steps 2–4. It must not override the user's selected destination.

The current updater intent is a special case and should remain supported through the parser. Unknown FCM-provided strings must be ignored, not mapped to arbitrary internal screens.

## 4. Nested route restoration

- Search: retain query, filters and selected detail while the user visits another top-level tab in the same process. On same-tab re-tap, pop to Search root as current behavior intends. After process death, restore a detail only when its stable entity ID can be reloaded; otherwise return to Search with the query preserved.
- Library: retain selected collection/playlist detail while switching tabs. Same-tab re-tap returns to Library root. Downloads notification entry opens Library and then resolves the job ID against the local download store; a missing/expired job falls back to Downloads root with a non-blocking explanation.
- Artist/album origin: preserve the originating destination for Back, but never persist a transient object reference. Persist only a stable origin ID and validated entity ID if restoration is implemented.
- Back: transient modal/sheet first; player-owned modal actions next; nested Search/Library detail; global profile/settings/history/stats to recorded origin; then top-level navigation policy. The top-level fallback is Listen.

## 5. Feature-session invariants

### Playback
- Player and MediaSession remain global and independent of selected destination.
- Playback notification/session activity opens the app without an entry route, restoring the last valid shell state.
- Queue and playback resumption remain owned by the existing player/service path. Tab changes must not stop, recreate or clear playback.

### Together
- Together is a top-level destination, but room lifecycle remains owned by Listen Together manager/ViewModel/repository.
- Switching tabs must not leave a room, change host/guest role, clear queue, reset approval state or discard room synchronization.
- Re-entering Together reattaches to the existing room state. Process recreation rehydrates through the existing room/session recovery contract; do not trust a saved room ID without membership/permission validation.
- Connect remote-device handoff remains separate from Together.

### Adventuring Ambient
- Ambient is a top-level destination for world selection, mix controls and the explicit active soundscape session.
- The ambient engine/service owns playback state independently from Compose tab visibility. Switching tabs must not stop an explicitly playing soundscape.
- Process recovery must be conservative: restore UI/session metadata only if the engine can safely reattach; never silently start soundscape playback after process death or reboot without an explicit product-approved resume policy.
- The existing Now Playing Ambient Mode is still a player presentation and is not this destination.

## 6. Transient state and process death

Do not restore stale transient state after process recreation: popup menus, open context menus, recognition overlays, pending confirmation dialogs, half-completed animation state or an unvalidated invitation/job route. Expanded Now Playing may follow the existing saveable behavior only if the player is still available; otherwise collapse to the mini-player/underlying destination.

Persisted shell values must be schema-tolerant:
- Unknown destination ID -> Listen.
- Unknown nested route type -> owning destination root.
- Missing entity/job/room -> safe root with an explanatory state.
- Invalid or unauthorized room -> leave room session unchanged only if the existing manager validates it; otherwise clear the stale navigation request, not the user's stored account data.
- Invalid ambient session reference -> Ambient selection screen, playback stopped.

## 7. Implementation sequence

1. Add stable Shatsu destination IDs and a legacy parser/mapping without changing existing behavior.
2. Introduce a typed `AppEntryRoute` parser at the activity boundary for updater and download entries; keep Discord OAuth callback separate.
3. Add Together and Ambient as destinations while retaining existing feature state owners.
4. Update root routing and dock definitions together; define per-tab same-tab re-tap behavior.
5. Make nested route/origin restoration explicit and testable without replacing the entire navigation framework.
6. Preserve media-session, Android Auto, notification and download action contracts.
7. Apply the Shatsu design tokens to the integrated shell and destination surfaces.
8. Defer runtime/build verification to the single consolidated QA phase.

## 8. Required consolidated regression tests

- Legacy destination IDs and preference values map correctly.
- Valid updater/download entry routes override saved destination exactly once.
- Unknown FCM route values cannot navigate to arbitrary screens.
- Media-session launch restores selected destination.
- Search and Library same-tab re-tap and nested Back behavior remain correct.
- Switching tabs preserves Together room role/session and Ambient engine session.
- Process recreation does not silently start Ambient or resurrect stale transient overlays.
- Missing/unauthorized room, job or entity IDs fall back safely.
- Player and MediaSession remain active across all top-level destination transitions.

## 9. Non-goals and safety boundaries

- No full Navigation Compose rewrite in this batch.
- No change to Android Auto's music-only browse tree.
- No new public app-link URI scheme until ownership, verification and callback routing are designed.
- No changes to FCM server payloads, production notification IDs, backend protocols or exported manifest components.
- No account migration, release, deployment, APK build or interim test cycle.
