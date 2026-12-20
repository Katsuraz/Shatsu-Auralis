# Shatsu Visual System Specification

Updated: 2026-12-21
Branch: shatsu/product-foundation
Status: design specification; not yet implemented or device-validated.

## 1. Design intent

Shatsu should feel calm, intimate, premium and music-first. The interface should have a strong identity without competing with album art, lyrics or playback.

Core principles:
- Quiet structure, expressive content.
- Deep obsidian foundations with a restrained violet/lavender signature.
- Artwork colors are contextual accents, never the foundation of the entire app.
- Clear hierarchy before blur, glow or decoration.
- Consistent controls across player, queue, lyrics, Together and Ambient.
- Fast, direct interaction. Motion explains state; it does not delay it.
- Every visual effect has a low-power and reduced-motion fallback.

## 2. Brand palette

The following are proposed Shatsu semantic tokens. Values are starting points for implementation and must be contrast-checked in code before release.

### Dark foundation (default)

| Token | Hex | Usage |
|---|---|---|
| shatsu.canvas | #09080F | App root/background |
| shatsu.surface | #11101A | Main content surface |
| shatsu.surfaceRaised | #191725 | Cards, sheets and persistent player |
| shatsu.surfaceElevated | #211E30 | Menus, dialogs and high-elevation controls |
| shatsu.surfaceTinted | #28233A | Selected/active containers |
| shatsu.textPrimary | #F5F2FA | Primary text |
| shatsu.textSecondary | #B9B2C8 | Supporting text |
| shatsu.textMuted | #898198 | Tertiary labels; never essential instructions |
| shatsu.outline | #494356 | Visible borders |
| shatsu.divider | #302B3B | Subtle separators |
| shatsu.primary | #B69AFF | Main lavender action/accent |
| shatsu.primaryStrong | #9670F5 | Strong active/focus accent |
| shatsu.primaryContainer | #34264F | Selected controls and chips |
| shatsu.onPrimaryContainer | #F0E8FF | Text/icons on primary container |
| shatsu.secondary | #D4C4F5 | Secondary accent |
| shatsu.tertiary | #A9C7F7 | Rare complementary accent |
| shatsu.success | #79D6B0 | Success only |
| shatsu.warning | #F2C77D | Warning only |
| shatsu.error | #FF8D9B | Error/destructive states |

Avoid pure black as the only surface and avoid using the accent on every icon. Most content should remain neutral.

### Light theme

Light mode should be a deliberate warm-neutral companion, not a direct inversion:
- Canvas: #F7F5FA
- Main surface: #FFFFFF
- Raised surface: #F0EDF6
- Elevated surface: #E8E3F0
- Primary text: #211B2B
- Secondary text: #5F586B
- Muted text: #777080
- Primary accent: #7452C8
- Primary container: #E9DFFF
- Outline: #827A8D

The same semantic token names must be used in both themes. Verify text/icon contrast on every surface combination; do not assume a palette pair is accessible because it looks balanced.

## 3. Artwork-reactive color behavior

Artwork-derived color is a temporary accent layer, not a full theme replacement.

Rules:
1. Extract a stable dominant/accent color from the currently playing artwork, using the existing palette extraction/cache where possible.
2. Normalize extreme saturation and brightness before use.
3. Preserve neutral canvas, surfaces and primary text colors.
4. Apply the artwork accent only to a limited set of elements: player bloom/tint, progress indicator, selected lyric emphasis, subtle artwork halo and optional active scene detail.
5. Keep navigation, settings, dialogs, error states and core controls on the stable Shatsu brand palette.
6. Monochrome artwork produces a silver/neutral accent rather than inventing a strong hue.
7. Missing/invalid artwork returns to the Shatsu lavender default.
8. Crossfade palette changes gently; do not flash or animate the whole screen when tracks change.
9. Respect a user setting to disable artwork-reactive color entirely.
10. Never allow artwork color to determine text color without contrast validation.

The current Auralis dynamic palette engine already extracts artwork colors and has monochrome handling. Reuse/adapt it instead of adding a second extractor. The existing Auralis curated palette list and green-toned base values should not remain visible as Shatsu branding without an explicit compatibility decision.

## 4. Typography

Use a compact, readable hierarchy with a single primary sans family already shipped by the app where licensing and script coverage permit. Do not add a font download dependency or bundle a new commercial font without license review.

| Style | Size / line height | Weight | Usage |
|---|---:|---:|---|
| Display | 32 / 38sp | Semibold | Rare hero title, world title |
| Headline | 26 / 32sp | Semibold | Screen and player title |
| Title large | 22 / 28sp | Semibold | Section title |
| Title medium | 18 / 24sp | Medium | Card/row title |
| Title small | 16 / 22sp | Medium | Compact title |
| Body large | 16 / 24sp | Regular | Primary supporting copy |
| Body | 14 / 20sp | Regular | Default body and list metadata |
| Body small | 12 / 16sp | Regular | Secondary metadata |
| Label large | 14 / 20sp | Medium | Main button |
| Label | 12 / 16sp | Medium | Chips and navigation |
| Label small | 11 / 14sp | Medium | Dense metadata only |

Rules:
- Prefer sentence case.
- Use tabular numerals for time, duration and counters.
- Song and artist titles must scale/wrap without clipping.
- Do not use ultra-light weights for essential text.
- Support system font scaling; allow rows and player labels to grow rather than truncating essential controls.
- Lyrics use a separate expressive scale system but must remain readable at large font settings.

## 5. Shape, spacing and elevation

### Spacing scale
Use a 4dp base rhythm: 4, 8, 12, 16, 20, 24, 32, 40 and 48dp. Prefer 16dp horizontal screen padding on compact phones and allow responsive insets on wider layouts.

### Shape scale
- Small controls/chips: 10dp
- Input fields and compact cards: 14dp
- Standard cards/sheets: 20dp
- Hero artwork/player cards: 24dp
- Full-screen modal top corners: 28dp
- Pills: fully rounded only for compact status/selection elements

Avoid nesting multiple rounded containers inside one another. Prefer spacing and tonal contrast over borders around every card.

### Elevation
Use tonal elevation first. Shadows are subtle and reserved for floating controls/sheets. No persistent neon glow around ordinary cards.

## 6. Surface and glass hierarchy

| Layer | Treatment | Allowed use |
|---|---|---|
| Base | Opaque canvas | Main background |
| Content | Opaque/tonal surface | Lists, settings, standard cards |
| Raised | Slightly lighter/darker opaque surface | Mini-player, grouped content |
| Overlay | Opaque elevated surface with scrim | Menus, dialogs, sheets |
| Glass | Translucent tint + hairline border + bounded blur | Only floating mini-player/player overlays when backdrop is stable |

Glass rules:
- Never use blur as the only separator or to carry text contrast.
- Blur must be bounded to the smallest useful region and capped on low-memory/low-power devices.
- Provide an opaque fallback for reduced transparency, low-end GPU, battery saver and unsupported rendering.
- Avoid stacked blur layers and animated full-screen blur.
- Keep the base content legible through translucent surfaces.
- No glass treatment on every list row, settings group or navigation item.

## 7. Navigation dock

The five destinations are Listen, Search, Library, Together and Ambient.

Behavior:
- Use a stable bottom navigation dock with icon plus short label on compact phones; labels remain visible to reduce ambiguity.
- Selected state uses a restrained lavender indicator/container and stronger icon/label weight.
- Unselected state is neutral secondary text/icon.
- No animated bouncing icons, oversized labels or decorative glow.
- Dock remains above system navigation/gesture insets and supports edge-to-edge layout.
- When the mini-player is visible, it sits directly above the dock as a separate, clearly tappable region.
- Ensure Together/Ambient remain reachable without horizontal scrolling.
- On narrow screens, reduce internal padding before removing labels. If the five destinations cannot fit accessibly, use a documented adaptive pattern rather than tiny icons.
- Preserve each tab's nested state when switching tabs.
- Add accessible selected semantics and descriptive labels; never communicate selection by color alone.

## 8. Mini-player

The mini-player is a persistent, subordinate control surface:
- One compact row: artwork, title/artist, playback state/action and progress affordance.
- Artwork should be clear but not dominate; title and artist should truncate gracefully.
- Tapping the main content opens Now Playing. Playback control remains a separate touch target.
- Avoid adding secondary buttons such as like, queue, lyrics or device picker to the compact row by default.
- Show an understated progress line; do not use an animated visualizer unless it is driven by real playback data.
- While loading/buffering, show a truthful state and prevent duplicate play actions.
- When no track is loaded, remove the mini-player rather than showing a fake empty player.
- Maintain minimum 48dp touch targets and accessible action names.
- Respect bottom insets and avoid overlap with snackbars, keyboard or system navigation.

## 9. Now Playing

Now Playing is a global surface that can open above any primary destination:
- Hero artwork is the visual anchor, with restrained artwork-derived tint.
- Track title and artist have clear hierarchy and robust long-text behavior.
- Primary transport controls are centered and visually dominant; secondary actions are grouped and quieter.
- Queue and lyrics are first-class destinations within the player, not hidden behind ambiguous icons.
- Lyrics preserve current word/syllable timing and translation behavior. Active-line emphasis must not reduce inactive-line readability below accessible contrast.
- Player background may use a subtle artwork gradient, but text/control contrast must be protected by a stable scrim or surface.
- Back collapses Now Playing to the mini-player and restores the exact underlying destination.
- Preserve MediaSession actions, lock-screen controls, notification controls, Android Auto and headset/media-button behavior regardless of UI state.
- Landscape player presentation must be named distinctly from Adventuring Ambient.

## 10. Motion system

Motion is short, purposeful and interruptible.

| Token | Duration | Use |
|---|---:|---|
| motion.quick | 100ms | Press/selection feedback |
| motion.standard | 180ms | Small state and content transitions |
| motion.emphasis | 260ms | Sheet/destination transition |
| motion.long | 360ms | Rare hero/artwork transition |

- Use standard ease-out for entering and ease-in for leaving; spring only when it communicates physical sheet movement.
- Avoid perpetual decorative motion.
- Stop or reduce nonessential animations when app is backgrounded or battery saver is active.
- Reduced motion removes parallax, large shared-axis movement, pulsing glow and decorative scale effects; state changes remain immediate and clear.
- Animations must be interruptible and must not block playback controls or Back.
- Keep lyric synchronization driven by media timestamps, not UI animation clocks.

## 11. Iconography and interaction

- Use one consistent rounded-line icon family with matching optical weight.
- Icons are paired with text labels in primary navigation and essential actions.
- Avoid mixing emoji, filled and outline styles arbitrarily.
- Use explicit labels/tooltips for icon-only secondary controls.
- Touch targets at least 48dp; maintain spacing between destructive and ordinary actions.
- Destructive actions require confirmation when data loss or room/session termination is involved.
- Focus, pressed, selected, disabled, loading and error states must be visually distinct.

## 12. Accessibility and responsive behavior

- Meet WCAG AA contrast targets for normal text (4.5:1) and large text (3:1); verify controls/focus indicators separately.
- Support Android font scaling through at least 200% without clipped essential actions.
- Minimum 48dp touch targets; do not shrink navigation to fit.
- TalkBack order follows visual hierarchy; artwork has meaningful description when informative and decorative semantics when not.
- Every icon-only action has a content description.
- Provide visible keyboard/focus states for external keyboard and desktop compatibility where applicable.
- Honor system reduced animation where available and provide an in-app reduce-motion preference if the existing settings architecture supports it.
- Do not rely on color alone for playing/selected/error/connection states.
- Respect system display cutouts, gesture navigation, landscape, split-screen and large font layouts.
- Test low-end GPU/low-memory behavior with blur disabled and artwork palette extraction throttled/cached.

## 13. Theme settings and migration

Expose a small set of understandable choices:
- Theme: System / Dark / Light.
- Accent behavior: Shatsu Lavender / Artwork Reactive.
- Effects: Standard / Reduced (blur, glow and motion reduction).
Do not expose dozens of raw color sliders in the first release.

Persist settings with stable keys and defaults. Existing Auralis theme/palette preferences must be read compatibly and mapped without resetting user choices unexpectedly. Keep legacy values available for rollback until migration is tested. Do not delete old settings or change DataStore keys in this specification phase.

## 14. Implementation sequence and acceptance gates

1. Map current theme settings, typography and palette persistence keys.
2. Introduce semantic Shatsu tokens and Material color schemes without deleting Auralis compatibility values prematurely.
3. Adapt artwork palette application to accent-only behavior with stable contrast.
4. Implement typography, shapes, spacing and surface tokens.
5. Apply dock and player surfaces.
6. Apply shared components to Listen, Search, Library, Together and Ambient.
7. Complete accessibility/reduced-motion pass and visual QA on compact and large screens.

Acceptance:
- No unreadable text across dark/light/artwork palettes.
- No visual palette flash on track changes.
- Artwork does not recolor settings/navigation globally.
- Glass has an opaque fallback and bounded GPU cost.
- Navigation labels and 48dp targets remain usable on compact phones.
- Player controls remain functional and accessible across overlays and platform media entry points.
- Theme preference migration preserves the user's prior intent.
- No fake states, visualizer data or playback controls.

No source implementation, builds, tests, APKs, deployments, releases, account migrations or production changes were performed for this specification.
