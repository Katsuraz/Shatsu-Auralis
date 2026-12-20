# Shatsu Design Implementation Map

Updated: 2026-12-21
Branch: shatsu/product-foundation
Status: source inspection only; no UI implementation or runtime verification.

## Purpose
This document maps the existing Android Compose design owners to the Shatsu visual system and records the compatibility rules that must be preserved during implementation.

## 1. Theme and color ownership

| Concern | Source owner | Current behavior | Shatsu decision |
|---|---|---|---|
| Base colors | android/app/src/main/java/com/auralis/music/ui/theme/Color.kt | Auralis dark neutral surfaces, violet/cyan/rose accents, glass tokens, semantic colors and light palette. | Retune these tokens in place. Do not create a parallel Shatsu palette. |
| Compose theme | ui/theme/Theme.kt | Material 3 schemes, artwork palette generation, composition locals, dark/light behavior and window integration. | Rebrand the existing theme pipeline; do not add a second provider. |
| Artwork palette cache | ui/theme/ArtworkPaletteCache.kt | Existing cache supplies extracted artwork palette data. | Reuse it. Keep artwork influence primarily in player atmosphere and accent roles. |
| Artwork-aware wrappers | ui/theme/ArtworkThemed.kt | Existing artwork-aware helpers are available. | Reuse them; keep core navigation and text colors stable. |
| Theme settings UI | ui/screens/ThemeAndColorsScreen.kt | Existing preview and selection flow supports curated palettes, dynamic theme and surface-style choices. | Restyle and simplify, but derive previews from the production scheme factory. |
| Theme persistence | data/datastore/AppearanceSettingsDataStore.kt | Preferences DataStore named auralis_appearance_settings. | Preserve the store and existing keys during the Shatsu transition. |

### Preference compatibility contract

AppearanceSettingsDataStore maps preferences into AppearanceSettings and applies defaults only when keys are absent. updateSettings writes the established keys.

Important keys:
- Theme: app_theme, color_palette, dynamic_theme, dynamic_icon_colors.
- Surfaces: liquid_glass, frosted_liquid_glass, frost_glass, light_glass, progressive_header_blur.
- Mini-player: mini_player_design, legacy new_mini_player_design, pure_black_mini_player, mini_player_bg_style.
- Player: player_design, legacy new_player_design, player_bg_style, hide_player_thumbnail, crop_album_art, animated_covers, inline-lyrics flags and slider/button settings.
- Navigation/layout: default_open_tab, slim_bottom_nav_bar, listen_together_in_top_bar, display_density, grid_cell_size.
- Motion: motion_style, motion_speed, motion_touch, motion_blur, motion_reduced.

The store already normalizes legacy mini-player/player booleans into newer design strings. Keep those readers during migration. New Shatsu preferences must be additive, have safe defaults and use an idempotent migration marker if migration is required. Never reinterpret an old value to mean a different visual mode. Do not migrate account, catalog, playback or library data as part of theme work.

## 2. Typography and fonts

Primary Android typography owner: ui/theme/Type.kt.

Current families:
- Outfit for display, headings, titles and prominent track text.
- Plus Jakarta Sans for body, labels and dense interface content.

Android resources include res/font/bbh_bartle_regular.ttf, but it is not the primary Material typography family in Type.kt. Desktop resources separately bundle Outfit, Nunito and Plus Jakarta Sans files; those do not provide Android offline font coverage.

Shatsu decision:
- Retain Outfit + Plus Jakarta Sans as the baseline while applying the Shatsu hierarchy.
- Audit Google Fonts provider availability and fallback behavior; do not assume a network font fetch always succeeds on first launch.
- If offline reliability requires bundled fonts, add licensed files and register them explicitly in Android resources after license review.
- Do not make BBH Bartle the default UI face solely because it is bundled.

## 3. Navigation shell and dock

Primary owners:
- ui/AuralisApp.kt: root Compose shell, destination selection, on-demand ViewModel creation, overlays and global Back handling.
- ui/AppDestination.kt: current enum has HOME, EXPLORE and LIBRARY.
- ui/components/BottomChrome and LocalBottomChrome: shared bottom chrome/inset coordination.
- ui/components/MiniPlayer.kt: compatibility wrapper.
- ui/player/MiniPlayer.kt: actual mini-player renderer and interactions.

Current shell facts:
- Top-level destinations are Home, Explore and Library.
- Selected destination is rememberSaveable; detail origin and visited destination state are separate. This is not a full Navigation Compose back stack.
- Search and Library ViewModels are lazily created when those areas are entered.
- Bottom chrome reserves a configurable dock inset (56dp slim / 68dp standard in the inspected path) and separately accounts for mini-player height.
- Root Back handling prioritizes expanded player, Stats, History, Profile, Together, nested Search details and then destination return.
- Mini-player height is design-dependent: 68dp standard and 132dp expanded.

Shatsu implementation contract:
1. Keep AuralisApp as the shell integration point initially; do not introduce a second root shell.
2. Map Listen, Search, Library, Together and Ambient to stable destination identifiers.
3. Preserve lazy ViewModel creation and save/restore behavior; add stable per-destination state before retiring old enum values.
4. Keep Together room state and Connect device state separate.
5. Keep current landscape Ambient Mode player presentation distinct from the new Adventuring Ambient feature.
6. Preserve bottom inset coordination, system bars, Android Back and system media entry points.
7. Do not collapse overlays into one stack until their state owners and Back precedence are mapped.

## 4. Mini-player

Actual renderer: ui/player/MiniPlayer.kt.
Compatibility facade: ui/components/MiniPlayer.kt.

The renderer supports artwork, progress, play/pause, title/artist, queue swipe, vertical dismiss, favorite, add-to-playlist, optional Connect affordance and shared-element transition hooks. It reads LocalAppearanceSettings and stored mini-player design/background/sensitivity values.

Shatsu direction:
- Retain one persistent, compact mini-player as the default.
- Keep playback controls limited and predictable; avoid crowding it with secondary actions.
- Keep the compatibility wrapper until all call sites are migrated.
- Preserve progress draw-phase optimization, swipe semantics, queue identity and shared transitions.
- Hide/remove affordances only after tracing callbacks and accessibility labels.

## 5. Now Playing, lyrics and queue

Primary owner: ui/player/NowPlayingModal.kt (over 3,000 lines).

Supporting owners:
- ui/player/NowPlayingTabHost.kt: Player/Lyrics/Queue tab composition and transitions.
- ui/player/InlinePlayerLyrics.kt: fixed-height current-line preview shared across player designs.
- ui/player/PlayerQueueReorder.kt: optimistic reorder and reconciliation with authoritative queue snapshots.
- ui/lyrics/SyncedLyricsView.kt and supporting renderers: synchronized lyric presentation.
- ui/player/AdaptivePlayerLayout.kt, ClassicPlayerView.kt, ImmersivePlayerView.kt and PlayerBackgroundRenderer.kt: player layout and visual variants.

Observed constraints:
- Now Playing exposes Player, Lyrics and Queue tabs.
- Selected tab is saveable.
- Queue reorder remains optimistic until the player publishes the authoritative queue snapshot.
- Inline lyric preview reserves a fixed slot so line wrapping does not shift artwork/title/controls.
- Player background can derive from artwork palette; palette/background updates are isolated to reduce unrelated recomposition.
- Listen Together guest mode restricts track selection and transport behavior.
- Now Playing has its own Back handler; root shell has separate Back priorities.

Shatsu implementation contract:
- Treat Player, Lyrics and Queue as one coherent Now Playing experience.
- Keep lyric sync and queue mutation semantics untouched during visual refactoring.
- Extract smaller composables only when state ownership and callbacks are explicit.
- Preserve active-track authority during partial pager swipes.
- Preserve guest restrictions, queue reorder reconciliation and playback callbacks.
- Do not use Ambient Mode as a substitute for Adventuring Ambient.

## 6. Motion, glass and accessibility

Shared utilities include ui/theme/Motion.kt, InterfaceMotion.kt, ReducedEffects.kt, TouchIndication.kt, ui/glass modifiers/locals, Haze/backdrop integrations and BottomChrome inset helpers.

Tune these shared systems rather than adding per-screen animation constants. Every blur/glass treatment needs an opaque or reduced-effects fallback. Respect reduced motion, contrast, touch targets, font scaling and screen-reader labels. Artwork tints must be checked against both light and dark surfaces.

## 7. Recommended implementation order

1. Retune Color.kt and theme scheme generation in Theme.kt; preserve semantic roles and palette cache.
2. Retain the type hierarchy, verify provider fallback, and decide whether Android fonts need bundling after license review.
3. Restyle ThemeAndColorsScreen.kt using the same scheme factory; preserve preference keys and values.
4. Define stable Shatsu destinations and route-state mapping; add Together/Ambient entry points without premature removal of legacy destinations.
5. Implement the five-item dock in the existing shell and preserve mini-player/inset calculations.
6. Simplify the actual mini-player renderer while retaining the compatibility facade and callbacks.
7. Establish Shatsu Now Playing hierarchy around existing state and tab host.
8. Apply shared typography/surfaces to lyrics and queue while preserving timing, gestures, reorder and room permissions.
9. Audit reduced motion, font scale, contrast, blur fallback and recomposition boundaries.
10. Defer builds and runtime tests until integrations are complete, then run consolidated verification.

## 8. Open items before UI implementation

- Complete Theme.kt branch-by-branch review is still required before editing.
- Trace the full ThemeAndColorsScreen preview/interaction/save flow before simplifying settings.
- Identify exact bottom dock composable and all destination content branches in AuralisApp.kt before replacement.
- Map all Now Playing callback flows; the main file is very large.
- Verify Google Fonts fallback and Android font licensing.
- Deep links, notification PendingIntents, Android Auto browse tree and per-tab restoration remain open platform audit items.

## Verification record

Source files inspected on shatsu/product-foundation through GitHub. No UI source was changed. No Gradle build, tests, emulator run, APK generation, account migration, backend deployment or production configuration change was performed.
