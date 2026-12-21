# Shatsu Product Blueprint

Status: Draft baseline
Date: 2026-12-21
Base: Auralis Android application
Brand: Shatsu

## Product definition

Shatsu is a native Android music experience centered on YouTube Music playback, expressive synchronized lyrics, social listening, sound customization and immersive Adventuring Ambient worlds. Auralis supplies a mature technical foundation. Shatsu supplies the product identity, visual direction and selected signature experiences from Shatsu Music.

## Experience goals

- Minimal navigation with a clear information hierarchy.
- Premium visual quality without clutter or excessive glass/blur effects.
- Fast, stable playback with a persistent player and dependable background behavior.
- Lyrics that feel like part of the music experience, not a separate utility.
- Social listening that is easy to create, join and control.
- Adventuring Ambient that creates a believable surrounding world while music remains the focus.
- Settings that expose meaningful controls without overwhelming users.

## Proposed top-level navigation

The exact route mapping is pending a source audit, but the intended user-facing information architecture is:

1. **Listen** — personalized home, recently played and curated discovery.
2. **Search** — native YouTube Music search, browse and entity pages.
3. **Library** — liked songs, playlists, albums/artists, downloads and history.
4. **Together** — create/join rooms, members, shared queue and room controls.
5. **Ambient** — world presets, active soundscape, mix and custom scenes.

The persistent mini-player remains available across primary destinations. Full player surfaces expose queue, lyrics and playback controls. Settings and account are reached from a consistent profile/settings entry rather than competing with the primary navigation.

## Core product modules

| Module | Foundation to preserve | Shatsu work |
|---|---|---|
| Playback | Media3, audio service, MediaSession, queue and cache | Shatsu player identity, reliability audit, UX polish |
| Catalog | YouTube Music search and entity metadata | Make YouTube Music the only active catalog |
| Lyrics | Multi-provider lyric retrieval, TTML/LRC parsing, sync engine | Shatsu visual presentation and signature lyric experience |
| Library | Room, DataStore, playlists, downloads, history | Simplify navigation and remove unsupported provider coupling safely |
| Together | Room sync, permissions, queue, recovery | Shatsu branding, room UX, preserve protocol behavior |
| Sound Studio | Existing DSP/effects/mixer | Audit performance and integrate cohesive controls |
| Adventuring Ambient | New subsystem | Native scene engine, scheduler, licensed asset library, spatial/acoustic rendering |
| Appearance | Compose, artwork palettes, glass/surfaces/motion | Define Shatsu design system and accessible presets |
| Accounts/sync | Existing account and cloud sync | Preserve data and credentials boundaries; audit before changing |
| Desktop | Existing Compose Multiplatform modules | Defer scope decision until Android foundation is mapped |

## Navigation principles

- Five or fewer primary destinations.
- One obvious primary action per screen.
- Keep search immediately reachable.
- Avoid duplicate destinations for the same content.
- Use bottom navigation only where it remains legible and ergonomic; validate compact-device behavior.
- Player is persistent but visually subordinate until expanded.
- Ambient should be a first-class experience, not hidden inside a miscellaneous settings page.
- All important actions need visible loading, empty, error and success states.

## Visual principles

- Shatsu's own palette and iconography, informed by Shatsu Music.
- Deep, calm surfaces with restrained violet/lavender accents; use artwork-derived colors as contextual accents rather than repainting every screen.
- Soft glass and blur only where they improve hierarchy; provide reduced-motion and battery-friendly alternatives.
- Strong typography, consistent spacing, clear contrast and touch targets.
- Motion should communicate state transitions and playback, not delay interaction.
- Keep controls visually consistent across mini-player, full player, queue, lyrics, rooms and ambient.

## Adventuring Ambient scope

Initial world presets:
- Medieval Fantasy
- Cyberpunk
- Enchanted Forest
- Ancient Ruins
- Ocean Voyage
- Desert Nomad
- Snowbound
- Cozy Tavern
- Space Odyssey

Adventure journey system:
- A world preset is a theme, not a fixed location. During a session, the listener can move through a randomized sequence of environments that fit that world.
- Environment examples include open air, underwater, caves, forest paths, dense forest, ancient interiors, settlements, tavern interiors, ship decks, mountain passes, desert dunes, snow caverns and spacecraft interiors.
- Scene transitions use weighted selection, randomized dwell times, anti-repeat memory and transition pacing. They should feel like travelling, not abrupt playlist shuffling.
- Transitions may be suggested by the world journey director and optionally exposed as user-controlled journey styles (guided, balanced, calmer, more surprising). Do not force frequent scene changes.
- Each environment changes its own ambience beds, event pool, spatial placement and acoustic profile. Entering a cave should introduce enclosed reflections and distant drips; going underwater should soften high frequencies, narrow/alter spatial cues and introduce bubbles or submerged movement; emerging into open air should restore width, clarity and distant wildlife.
- World identity and environment identity are separate: the same cave can sound different in a medieval fantasy, cyberpunk or space-adventure journey.

Engine requirements:
- Weighted event pools, cooldowns, seeded randomization, anti-repeat memory and quiet gaps.
- Layered beds, ambience, one-shots and rare signature events, selected by both world and current environment.
- Stereo pan and distance attenuation baseline; optional platform spatial audio only when supported.
- Reverb/occlusion/filtering profiles per environment with low-power fallbacks.
- Manual per-layer controls and conservative music-to-ambience balance.
- Separate audio path; no inspection, extraction or transformation of the YouTube Music stream.
- Asset provenance manifest including creator, source URL, license, attribution, retrieval date, edits, duration, loop points and checksum.
- No ripped game, film, streaming or YouTube sound effects.

## Provider policy

YouTube Music is the sole active music catalog/playback provider direction. Spotify/Audius must not remain selectable as active providers in Shatsu. Before removing existing code, audit:
- Spotify catalog selection and fallback.
- Spotify playlist import and external account linking.
- Imported playlist metadata and persisted provider IDs.
- Migration paths for existing libraries.
- Lyrics providers whose names or data sources mention Spotify but which may only use metadata matching.
- Any backend or sync schemas that encode provider IDs.

Do not remove migration/import compatibility until the data impact is understood. No fake search fallback or silent provider substitution.

## Non-goals and prohibited shortcuts

- No app rebuild on every batch.
- No WebView-based replacement of the native Compose architecture.
- No audio extraction or stream proxying.
- No DRM or Premium bypass.
- No fabricated music catalog results, sync state, playback state or visualizer output.
- No bundled audio without documented rights.
- No credentials or local production configuration committed to Git.
- No production deployment, account migration or release without explicit approval.

## Definition of integrated

A feature is not considered integrated merely because a screen or button exists. It must have:
- a documented user flow,
- a real implementation path,
- persistence/lifecycle behavior where applicable,
- error and empty states,
- accessibility and reduced-motion considerations,
- tests or a clearly stated manual verification case,
- dependencies and permissions documented,
- no regressions to existing foundation features.

The APK is built only once the integrated feature inventory is complete and the consolidated QA batch begins.
