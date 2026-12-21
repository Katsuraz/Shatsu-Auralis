# Shatsu UI Component Implementation Contract

Updated: 2026-12-21
Branch: shatsu/product-foundation
Status: source-level contract; no UI code changed.

## 1. Theme settings interaction contract

Source: android/app/src/main/java/com/auralis/music/ui/screens/ThemeAndColorsScreen.kt.

- rememberThemePreview(settings) is the preview scheme factory. It observes ArtworkPaletteCache.currentPalette and uses the selected theme/palette, Material You colors where available, and dynamicColorSchemeFromSeed.
- Theme mode and palette choices call onUpdateSettings immediately. Theme mode wraps the update in ThemeCrossfade.
- Pure AMOLED and Dynamic theme switches also update AppearanceSettings immediately.
- AppSurfaceStyle uses a separate pendingStyle state and a 180ms debounce before onAppStyleChange. onDispose flushes a pending unsaved style.
- ThemePreviewCard is a bespoke miniature player/dock preview, not a live instance of the actual AuralisFloatingDock or player. It currently contains hard-coded preview metadata and hand-built preview geometry.

Implementation contract:
1. Keep one shared scheme factory for app theme and preview. Avoid preview-only color math drifting from the production theme.
2. Preserve immediate setting updates for discrete theme/palette choices unless the UX intentionally introduces an explicit Apply action.
3. Preserve pending-style debounce and dispose flush, or replace with an equally reliable persistence flow.
4. Replace hard-coded preview copy with Shatsu-branded sample content, but label it as illustrative; do not present sample track data as live playback.
5. Keep all existing appearance keys readable. Any new Shatsu theme option must have an explicit mapping and safe fallback.

## 2. Exact navigation dock boundary

The actual dock is android/app/src/main/java/com/auralis/music/ui/components/AuralisFloatingDock.kt, rendered by the Scaffold bottomBar in ui/AuralisApp.kt.

Current component contract:
- Inputs: currentDestination, hazeState, artworkUrl, isPlaylistDetailOpen, onDestinationClick, onToggleHomeMenu, onCreatePlaylist, onExpandRequest.
- It renders three DockTabItem entries: HOME, EXPLORE, LIBRARY.
- The right-side action changes contextually: Home menu on Home; create playlist on Library root; it is hidden on playlist detail and other destinations.
- Dock height is 46dp in slim mode and 56dp in standard mode. The outer shell separately applies playerNavigationBarInsets.
- Dock minimize/collapse is coordinated through LocalDockCollapse and the shared mini-player/dock motion state. A minimized dock tap expands rather than navigating; long-press behavior is distinct.
- AuralisApp hides the dock for selected overlay screens and fades/translates it while Now Playing expands.

Implementation contract:
1. Retain AuralisFloatingDock as the first implementation target; do not build a parallel Shatsu dock.
2. Replace the three tab definitions with five stable Shatsu destinations only after AppDestination and root content routing are updated together.
3. Define destination-specific actions for Listen, Search, Library, Together and Ambient. Do not reuse Home menu/create-playlist behavior for new tabs.
4. Keep right-side contextual actions explicit and accessible. Profile/settings should have a stable global entry point outside this contextual action.
5. Preserve collapse gestures, dock motion, artwork blur source, insets, selected-state semantics and reduced-motion behavior.
6. Keep dock visibility rules explicit for profile/history/player overlays and decide deliberately whether Together/Ambient are top-level pages or overlays before changing those rules.

## 3. Root shell routing boundary

Source: ui/AuralisApp.kt.

- navigateToDestination handles same-tab re-tap by popping Search detail or Library detail state.
- A destination change closes several global overlays and clears recognition modal state.
- Artist/album details can preserve a detailOriginDestination and route through Explore.
- Search and Library ViewModels are lazily created; ListenTogetherViewModel is created when needed.
- Root owns the expanded player, Together sheet/popup, profile/history/stats/wrapped and the existing landscape Ambient Mode overlay.

Implementation contract:
- Keep existing state owners while adding new destination routing.
- Define a stable route table and explicit same-tab re-tap behavior for every new destination.
- Together route must preserve room lifecycle and permissions; it must not be coupled to Connect remote device state.
- Adventuring Ambient must have its own destination state and engine lifecycle; the existing isAmbientOpen presentation is not equivalent.
- Avoid converting the entire root to a new navigation framework in the same change as the visual redesign. A focused state/route adapter is lower risk.

## 4. Now Playing public callback contract

Source: ui/player/NowPlayingModal.kt.

The modal is a large presentation coordinator and exposes callbacks for:
- Transport: play/pause, seek, next, previous, shuffle, repeat, playback speed and sleep timer.
- Queue: select, swipe-to-select, reorder, remove, play-next and add-to-queue, including track-specific variants.
- Library: favorite state/toggle, playlist add/create, pin state and pin action.
- Lyrics: offset change, manual search, provider selection and lyrics clock source.
- Navigation/integration: album click, artist click, audio quality, audio output, Listen Together and dismiss.
- Permissions: followHostOnly constrains guest carousel selection and transport behavior.

Implementation contract:
1. Treat this callback list as the behavioral API for visual refactors. Preserve parameters and defaults until callers are migrated deliberately.
2. Do not move queue/track authority into UI-only state.
3. Preserve guest restrictions, lyrics seeking/autoplay behavior, provider selection, audio output, room controls and dismiss semantics.
4. Extract composables by feature surface (header/artwork, mode switcher, player controls, lyrics, queue) while keeping callbacks explicit and state ownership documented.
5. Avoid changing pager/queue selection behavior during pure visual work.

## 5. Player/Lyrics/Queue tab host

Source: ui/player/NowPlayingTabHost.kt.

- It keeps prepared tabs composed in a mutable built list.
- Tabs are lazily added and then remain composed to avoid rebuilding large queue/lyrics surfaces on every switch.
- It animates slide, opacity and scale; reduced motion switches transitions to snap.
- NowPlayingModal owns currentTab and its saveable state. The host owns presentation/transition state, not playback state.

Implementation contract:
- Preserve lazy composition and tab retention until profiling demonstrates a better approach.
- Keep selected tab state above the host so player modal recreation behavior remains intentional.
- Retain reduced-motion transition behavior.
- Keep Lyrics and Queue available from the same Now Playing shell; do not split them into independent top-level destinations.

## 6. Component-level implementation sequence

1. Create stable Shatsu destination definitions and route mapping with legacy destination compatibility.
2. Update AuralisFloatingDock to five destinations and define all destination actions.
3. Update AuralisApp root routing and overlay visibility in the same coherent change.
4. Restyle ThemeAndColorsScreen preview and settings controls, preserving save semantics and preference keys.
5. Extract/refine Now Playing composables around existing callback API and tab host.
6. Apply Shatsu tokens to player, lyrics and queue surfaces without changing behavior.
7. Reconcile platform entry points and accessibility before final verification.

## 7. Required regression coverage before consolidated QA

Existing navigation tests include NavigationBackstackTest, NavigationParityUnitTest, PlayerCollapseNavigationRaceTest, SearchViewModelNavigationTest and DockInputBlockingRegressionTest. BottomChromePaddingTest covers inset calculation. PlayerQueueReorderTest covers queue reorder behavior.

Add/update focused tests for:
- Every Shatsu destination route and same-tab re-tap behavior.
- Overlay Back precedence and destination restoration.
- Dock hidden/minimized/expanded behavior with mini-player transitions.
- Theme preference read/write compatibility and legacy player/mini-player preference normalization.
- Theme preview parity with the production scheme for curated, dynamic, AMOLED and light modes.
- Together guest transport restrictions after route changes.
- Player tab, lyric tab and queue tab state restoration and queue reorder reconciliation.

These tests are planned gates only; none were run for this document.

## Verification record

Inspected ThemeAndColorsScreen, AuralisApp, AuralisFloatingDock, BottomChrome, NowPlayingModal, NowPlayingTabHost and AppDestination on shatsu/product-foundation. No source code, tests, builds, APKs, account data, backend configuration or production services were changed.
