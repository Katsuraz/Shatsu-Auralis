# Shatsu Navigation and Screen Inventory

Updated: 2026-12-21
Branch: shatsu/product-foundation
Status: source-level inventory from the current Android Compose shell; runtime and deep-link coverage not yet verified.

## 1. Current top-level navigation

The current app shell uses three destinations in ui/AppDestination.kt:

| Current destination | Current screen | ViewModel behavior | Shatsu direction |
|---|---|---|---|
| HOME | HomeScreen | HomeViewModel eager | Reframe as Listen: personalized listening home and discovery entry. |
| EXPLORE | ExploreScreen | SearchViewModel lazy on entry | Search: preserve search, artist/album detail and recognition entry. |
| LIBRARY | LibraryScreen | LibraryViewModel lazy on entry | Library: preserve playlists, favorites, downloads and nested collections. |

The shell keeps a saveable selected destination, an origin destination for detail/back behavior, and a visited-destination list. This is not a full Navigation Compose back stack. Back from a top-level non-Home tab currently returns to its recorded origin or Home.

## 2. Current screen and overlay inventory

### Persistent playback surfaces
- Mini player / bottom dock: shown when a track is available. Its style, height, glass/frost treatment and collapse-on-scroll depend on appearance settings and overlays.
- Expanded Now Playing: modal/full-screen player sheet, controlled by saveable state and animated progress. It can be restored open after process recreation.
- Existing Ambient Mode: separate full-screen dialog, currently landscape-oriented, with artwork, transport controls, volume and synchronized lyrics. Despite its name, this is a player presentation mode, not the planned Adventuring Ambient soundscape feature. Keep the naming/domain distinction explicit.
- Inline lyrics: available from player/song presentation actions and can expand the player.

### Home-origin overlays
- Profile/account hub: opened from the home header. Contains account identity, YouTube account, playlist import, Discord integration and nested settings. Its BackHandler closes nested pages before dismissing the profile.
- History: independent overlay.
- Stats / Wrapped: stats overlay, with separate Wrapped state.
- Home more-options menu: floating popup with its own BackHandler and scrim.
- Create playlist and mini-player track-options surfaces.

### Together and social
- Listen Together: separate room sheet/overlay with lobby and active-room states. Its ViewModel is created lazily.
- Listen Together popup: a distinct compact popup state also exists; preserve its difference until UX consolidation.
- Connect picker / remote-device UI: separate remote-device control state. This is not the same feature as Listen Together.

### Search and discovery detail states
- Search has selected-artist, selected-album and detail-stack states. Back closes nested detail before leaving Search.
- Artist and album pages can be opened from Explore and song/album presentation flows. Preserve origin context.
- Music recognition opens a full-screen modal from Search and can return a recognized track or search query to playback/search.

### Library nested states
- Library supports selected playlist and smart-collection states, including a Downloaded collection. These are nested page states, not top-level destinations.
- Home's Open Downloads action navigates to Library and selects the Downloaded smart collection.
- Preserve playlist and collection context on Back.

### Settings and account subpages
Settings is currently reached inside Profile. It has pushed sections for Appearance; Player and audio (including Sound Studio and lossless-source settings); Content; Lyrics and translation; Privacy; Storage; Downloads; Android Auto; Backup and restore; Updater; About; and system app settings.

Profile also has nested YouTube account, Discord integration and playlist-import pages. The Shatsu design should keep account and settings discoverable from one consistent entry, but may simplify the current nesting if every destination remains reachable.

### Onboarding and update flows
- Welcome/onboarding is gated before the main app shell based on account/onboarding state.
- Updater can be opened by an initial navigation argument ("updater") or from an update offer.
- Update offers are dialogs that can transition into the updater screen.
- Preserve update handoff behavior; do not conflate external package installer return with an in-app route.

## 3. Current Back behavior observed

The app-shell BackHandler currently prioritizes:
1. Collapse expanded player.
2. Close Stats.
3. Close History.
4. Close Profile.
5. Close Listen Together.
6. Close Search nested detail (artist/album/detail stack).
7. Return from a non-Home top-level destination to its origin destination or Home.

Additional surfaces own their own BackHandlers: Home more-options; Profile nested pages; Settings sections/imported-lyrics dialog; Listen Together internals; recognition and screen-specific dialogs.

Back is currently a composition of multiple handlers and local state, not one centrally declared route stack. Redesign needs one explicit precedence model and predictive Back verification, especially when detail, profile/settings, player and room surfaces overlap.

## 4. External entry points to preserve

These are platform/service entry points rather than bottom navigation destinations:
- Main launcher activity and selectable launcher aliases.
- TV/Leanback activity.
- MediaLibraryService and MediaBrowserService integration.
- MediaButtonReceiver for hardware/headset/media controls.
- Android Auto / automotive browsing metadata.
- Notification and media-session actions.
- Discord Social SDK authentication callback.
- Firebase messaging service.
- FileProvider share/open intents.
- Updater/package installation handoff.
- Any verified app links/deep links and notification intents found in the remaining manifest/source pass.

No external entry point should be removed because its screen is not a primary tab. Before route refactoring, inspect intent creation sites and manifest filters and record supported URI/action contracts.

## 5. Proposed Shatsu information architecture

Use five clear destinations:
1. Listen — personalized home, recent activity, moods and curated entry points.
2. Search — catalog search, discovery, artist/album pages and recognition.
3. Library — playlists, saved music, history entry, downloads and collections.
4. Together — dedicated home for joining/creating rooms and returning to an active room.
5. Ambient — Adventuring Ambient worlds, active soundscape and custom mixes.

Persistent global surfaces:
- One compact mini player above the navigation dock while music is active.
- A consistent profile/settings entry reachable from the Listen header and optionally a common top-level account affordance.
- Expanded Now Playing accessible from mini player and media notification.
- Avoid duplicating global search on every destination unless usability evidence supports it.

Rationale:
- Together and Ambient are currently hidden in overlays/modes; promoting them gives Shatsu's social and immersive identity clear discoverability.
- Existing Ambient Mode should be renamed in the product model to avoid colliding with Adventuring Ambient.
- History, Stats/Wrapped, settings, artist/album details and library collections remain nested destinations, not bottom-bar items.
- Keep the dock and player visually quiet so primary destinations remain legible.

This is a proposed information architecture, not a decision about exact iconography, bar style or pixel dimensions.

## 6. Proposed route/back-stack rules

- Each primary destination owns its nested navigation state; switching tabs should preserve each tab's scroll/detail state where practical.
- Search artist/album/detail navigation pushes onto Search's stack and Back pops one level.
- Library playlist/collection navigation pushes onto Library's stack and Back returns to prior collection/list.
- Together opens to lobby when not in a room and active room when already joined. Leaving a room is explicit, never a side effect of tab switching.
- Ambient opens to last selected world or world picker. Back from an active scene returns to Ambient context; stopping ambience is a distinct explicit action.
- Now Playing is global above any destination. Back collapses it to mini player without resetting the underlying tab.
- Profile/settings is a global nested stack. Back closes deepest settings/account page, then profile, then returns to exact prior destination.
- History and Stats return to their originating destination.
- Modal dialogs close before their parent route.
- Platform entry points resolve into the correct feature without creating duplicate route instances.
- Predictive Back must reveal the actual destination, not merely fade a full-screen overlay.

## 7. Route inventory still required before implementation

- [ ] Extract every startActivity, PendingIntent, navigation argument and URI/deep-link parser.
- [ ] Inventory notification actions and media-session custom commands.
- [ ] Trace Android Auto browse tree and route selection.
- [ ] Verify TV/Leanback and Discord auth callback entry points.
- [ ] Trace updater external installer return path.
- [ ] Enumerate nested artist/album, playlist, smart-collection, settings and profile subroutes.
- [ ] Record exact tab-switch state retention and process-restoration behavior.
- [ ] Decide whether desktop navigation is deferred or shares the Shatsu route model.

## 8. Design implementation boundary

Do not start broad UI edits from this inventory alone. Next define:
- Shatsu color/type/spacing/radius/elevation tokens.
- Artwork palette extraction and contrast fallback rules.
- Surface hierarchy (base, elevated, overlay, glass/frost) and blur budget.
- Icon family and selected/unselected navigation states.
- Motion durations/easing plus reduced-motion mapping.
- Mini-player and Now Playing behavior at compact/expanded sizes.
- Ambient world cards and active scene controls as distinct from the existing landscape player mode.
- Accessibility sizes, touch targets, semantics, contrast and screen-reader order.

No source implementation, builds, tests, APKs, deployments, releases, account migrations or production mutations were performed for this inventory.
