# Shatsu Provider and Legacy Data Migration Plan

Updated: 2026-12-21
Repository: `Katsuraz/Shatsu-Auralis`
Branch: `shatsu/product-foundation`
Status: **Planning only. No provider code or user data changed.**

## 1. Objective

Make YouTube Music the only active music catalog experience in Shatsu while preserving the user's existing library, imported playlists, downloads, listening history, lyrics cache and cloud-synced data.

This is a compatibility and data-integrity migration, not a bulk string replacement. Existing track and playlist IDs are currently opaque identifiers used by multiple subsystems. A provider change must not silently rewrite those IDs or orphan associated records.

## 2. Source findings

### Active provider selection

- `CatalogSettingsStore` defines `CatalogSource.YOUTUBE_MUSIC` and `CatalogSource.SPOTIFY`.
- The selected source is persisted in SharedPreferences under `auralis_catalog`, key `source`.
- Default selection is YouTube Music.
- `CatalogSearchRepository` delegates to YouTube by default and conditionally uses Spotify catalog search, artist pages and album/playlist track retrieval.
- Spotify catalog tracks are data/catalog identities; the current product model describes their audio as resolved through YouTube matching.
- The Spotify UI is therefore not just a settings toggle. It selects a separate catalog implementation and affects result IDs and metadata.

### Spotify-specific storage and import

- `SpotifySession` persists cookies, access token, expiry, account label, user ID and avatar URL in private preferences named `auralis_spotify_session`.
- `SpotifyLibrary` reads account playlists and Liked Songs.
- `SpotifyPlaylistImporter` imports playlist, album and track links and can match imported tracks against YouTube recordings.
- Spotify playlist import paths exist in both Android and shared code.
- `SpotifyCatalog` and `SpotifyCatalogClient` provide Spotify search, artist and album catalog data.
- Track matching in `AudioStreamResolver` recognizes persisted aliases such as `sp_` and `spotify:`.
- `LyricsClient` forwards a Spotify ID into lyrics provider search; `LyricsEntity` stores `spotifyTrackId`.
- Account restore stores tracks and playlist records as opaque string IDs. It does not impose a provider-specific normalized ID scheme.
- Download metadata stores the logical track ID as the file/metadata key. Changing the ID would disconnect the downloaded audio and artwork from its metadata.

### Audius

The recursive repository path scan found no Audius-named source paths. This does not establish whether generic records imported from other sources exist in user backups. Do not add Audius-specific migration logic without evidence.

## 3. Data classes and migration posture

| Data class | Observed identity / storage | Required posture |
|---|---|---|
| YouTube Music catalog results | YouTube/video-oriented IDs and source metadata | Keep as the active catalog identity |
| Spotify catalog results | Spotify URIs such as `spotify:track:`, `spotify:artist:`, `spotify:album:` | Stop creating new active Spotify catalog records; retain compatibility for existing records |
| Imported Spotify playlists | Playlist IDs plus imported Track IDs | Preserve playlist and track IDs until explicit conversion succeeds |
| Local custom playlists | Opaque playlist ID and ordered track cross refs | Never rewrite IDs as a side effect of hiding Spotify |
| Favorites/history/play counts | Track ID foreign-keyed to local tracks | Preserve original ID and associated rows |
| Saved artists/albums | Opaque source IDs | Retain old rows; convert only with verified mapping |
| Lyrics cache | Track key, provider, cached timing data, optional Spotify track ID | Keep cache usable; treat Spotify ID as legacy matching metadata |
| Downloads | Logical Track ID is the filename/metadata identity | Never rename/delete files during provider UI removal |
| Cloud library | Opaque string IDs in playlists/favorites/albums/artists | Keep schema backward compatible |
| Queue / playback restoration | Persisted track models and IDs | Preserve until playback resolver compatibility is proven |

## 4. Proposed migration stages

### Stage A — Hide active Spotify catalog without destructive cleanup

1. Make the Shatsu catalog choice unambiguously YouTube Music-only.
2. Remove Spotify from active catalog selection and related new-user-facing settings.
3. Keep old preference parsing tolerant: if `source=SPOTIFY` exists, safely select YouTube Music without deleting the preference namespace or any Spotify session data.
4. Keep Spotify-specific model parsing and legacy ID recognition available to the compatibility layer.
5. Do not call `SpotifySession.signOut()` automatically. Removing a provider from the active UI is not user consent to erase credentials or browser cookies.
6. Do not remove Spotify import implementation until the product explicitly decides whether legacy link imports remain supported.

Acceptance:
- Existing install with `source=SPOTIFY` launches into YouTube Music without crashing.
- Existing library, queue, favorites, playlists, history, downloads and lyrics cache remain readable.
- No automatic session deletion or cloud overwrite occurs.
- New catalog searches use only YouTube Music.

### Stage B — Introduce explicit source identity and mapping boundaries

Before converting any data, define an internal source-aware identity model. It must distinguish:
- Local stable record identity.
- Original external provider identity.
- Resolved playback identity.
- Optional cross-provider recording match.
- Metadata provenance.

Do not assume title/artist/duration is a unique key. Matching needs confidence thresholds and a user-review path for ambiguous recordings.

The mapping must be reversible and idempotent. Re-running a migration must not duplicate playlist tracks or overwrite user-edited titles/artwork.

### Stage C — Preserve and optionally convert legacy Spotify imports

1. Inventory all local IDs beginning with `spotify:` or `sp_`, plus IDs whose source enum is not YouTube.
2. Separate locally imported Spotify playlist content from active Spotify account sync.
3. For each imported track, attempt a verified YouTube Music catalog match using normalized title, credited artists, duration and release context.
4. Preserve original ID and metadata as provenance even when a YouTube match is found.
5. If a confident match exists, attach a new YouTube playback/catalog reference; do not overwrite the stable local playlist record identity.
6. If a match is ambiguous or absent, retain the legacy record as unavailable/imported metadata and ask the user before replacing it.
7. Preserve playlist order, duplicate recordings, custom titles, descriptions, cover choices and creation timestamps.

Acceptance:
- Migration can be interrupted and resumed.
- Duplicate songs and intentional repeated playlist entries remain in their original positions.
- A track with no confident match is not silently dropped.
- Existing downloaded audio remains linked to the original logical ID.

### Stage D — Cloud sync compatibility

- Keep cloud document field names and old payload parsers stable until server contracts are versioned.
- Do not rewrite cloud records from a client-side migration without an explicit versioned protocol.
- Add additive fields for source/provenance only after backend schema and rules are reviewed.
- Ensure older clients can ignore new fields and newer clients can parse old documents.
- Reconcile account restore, account sign-out cleanup and locally imported content before any ID conversion.
- Never overwrite cloud library state simply because the new app no longer exposes Spotify.

### Stage E — Remove obsolete code only after migration coverage

Spotify implementation can be removed only when:
- No supported import workflow requires it.
- Existing records remain readable without Spotify classes.
- No playback resolver, lyrics provider, download, account restore or shared module depends on Spotify IDs/classes.
- Migration has a verified rollback or backup strategy.
- Tests cover fresh install, upgrade from Spotify-selected install, mixed playlists, downloaded legacy tracks, offline mode, cloud restore and sign-out.

## 5. Spotify account/session handling

The session contains authentication material in private app preferences. Product removal must distinguish:
- Hide provider from navigation/settings.
- Stop making Spotify requests.
- User-requested sign-out and credential cleanup.
- Migration or retention of Spotify-derived library records.

Recommended first release behavior:
- No Spotify sign-in prompt or active catalog controls.
- No new Spotify API requests from normal Shatsu flows.
- Do not silently erase session cookies/tokens.
- Provide a deliberate cleanup action only if the product later needs one, with a clear explanation of what is and is not deleted.
- Do not transfer Spotify credentials to any new service.

## 6. Lyrics compatibility

The lyrics stack is multi-provider and has independent source ranking, caching, timing alignment and imported lyric support. Spotify is currently one optional matching hint, not the whole lyrics source.

Required actions:
- Preserve `spotifyTrackId` as nullable legacy metadata in the current schema until migration policy is settled.
- Keep `LyricsSearchQuery.spotifyId` optional while legacy cache and imported tracks may reference it.
- Prefer stable track identity and verified recording metadata for new YouTube Music searches.
- Never invalidate word/syllable timing caches merely because Spotify is hidden.
- Keep user-selected lyric provider preferences and imported lyrics independent from catalog provider selection.

## 7. Download compatibility

Downloads use logical track IDs for audio file paths and JSON metadata. The resolver may have alternate IDs, but the download store explicitly treats logical IDs as stable.

Rules:
- Do not rename files based on newly resolved YouTube IDs.
- Do not delete legacy download records as part of provider removal.
- Keep artwork, lyrics-choice flags, cover-choice flags and individual-track membership tied to the existing logical ID.
- A later migration may add a resolved YouTube ID as metadata, but must not change the primary download key.

## 8. Rollback and backup requirements

Before any data-changing release:
1. Add a versioned export/backup of local library metadata and relevant preferences.
2. Preserve the current database and download metadata format until new code has passed upgrade tests.
3. Record migration version and per-record completion state.
4. Make mapping writes transactional where possible.
5. Make file/metadata updates atomic and recoverable.
6. Keep old IDs and provenance so rollback can restore the prior view.
7. Do not use Room destructive fallback as a migration mechanism.

## 9. Required tests

### Unit tests
- Old catalog preference value falls back to YouTube Music.
- Source-aware IDs parse Spotify and YouTube identities without collision.
- Mapping is deterministic, idempotent and reversible.
- Ambiguous/no-match tracks are retained.
- Playlist order and duplicates are preserved.
- Download logical IDs remain stable.
- Lyrics cache keys and optional Spotify metadata remain readable.

### Instrumentation / upgrade tests
- Fresh install.
- Upgrade with Spotify catalog selected.
- Upgrade with Spotify session present.
- Mixed YouTube/Spotify imported playlist.
- Spotify-derived favorite and saved album/artist.
- Downloaded legacy track and artwork.
- Queue restoration containing legacy IDs.
- Lyrics cache containing `spotifyTrackId`.
- Offline launch and playback of downloaded tracks.
- Account restore and sign-out cleanup.

### Cloud compatibility tests
- Old client payload read by new server.
- New additive payload read by old client.
- Account restore does not duplicate or drop imported playlists.
- No provider-removal migration triggers an implicit cloud overwrite.

## 10. Decisions and open questions

| Question | Proposed decision | Status |
|---|---|---|
| Active catalog | YouTube Music only | Product direction confirmed |
| Spotify selection UI | Remove from active experience | Planned, not implemented |
| Spotify link import | Preserve until product scope decision | Open |
| Existing Spotify playlists | Retain; offer verified conversion later | Proposed |
| Spotify session | Stop active use; don't auto-delete | Proposed |
| Lyrics Spotify ID | Keep as legacy nullable field | Proposed |
| Download IDs | Immutable logical identity | Required |
| Cloud schema | Additive/versioned only | Required |
| Audius | No integration evidenced in source tree | Initial scan only |

## 11. Implementation gate

This document is not authorization to delete Spotify code, clear sessions, rewrite IDs, change database schema or modify cloud data. Those actions require the remaining source audit, explicit implementation specifications, migration tests and a rollback plan.
