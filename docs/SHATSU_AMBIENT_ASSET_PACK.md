# Adventuring Ambient asset pack

The Android runtime loads a versioned sound pack from the app's bundled assets:

```text
android/app/src/main/assets/ambient/
  manifest.json
  audio/
    <manifest fileName values>
```

## Manifest schema 1

The root object contains:

- `schemaVersion`: integer, currently `1`.
- `packVersion`: human-readable asset-pack version.
- `assets`: non-empty array of provenance and integrity records.

Each asset record contains:

| Field | Meaning |
|---|---|
| `assetId` | Stable ID used by ambient world/event definitions |
| `fileName` | Single file name under `audio/`, no subdirectories |
| `format` | `OGG`, `WAV`, `FLAC`, or `MP3` |
| `creator` | Original creator or commissioning source |
| `sourceUrl` | HTTPS source/provenance URL |
| `license` | `CC0`, `CC_BY`, `COMMISSIONED`, or `OWNED` |
| `licenseName` | Human-readable license name |
| `attribution` | Required for `CC_BY` |
| `retrievedOn` | ISO date, `YYYY-MM-DD` |
| `durationMs` | Declared source duration |
| `loopStartMs`, `loopEndMs` | Optional paired loop boundaries |
| `sha256` | SHA-256 of the exact bundled file |
| `sizeBytes` | Exact bundled file size |

Example record (replace every placeholder with verified source metadata and actual file values):

```json
{
  "assetId": "forest.wind",
  "fileName": "forest_wind.ogg",
  "format": "OGG",
  "creator": "Creator name",
  "sourceUrl": "https://example.org/source-page",
  "license": "CC0",
  "licenseName": "CC0 1.0 Universal",
  "attribution": null,
  "retrievedOn": "2026-12-21",
  "durationMs": 30000,
  "loopStartMs": 0,
  "loopEndMs": 30000,
  "sha256": "<64-character SHA-256>",
  "sizeBytes": 12345
}
```

Do not commit placeholder metadata or fabricated checksums. Every sound must have documented reusable rights before it enters the pack. Prefer original/commissioned/CC0 assets; CC-BY assets must carry attribution suitable for an in-app credits screen.

## Install and integrity behavior

When ambient playback is explicitly started, the runtime:

1. Parses and validates the manifest into an immutable catalog.
2. Creates the app-private `filesDir/ambient-assets` repository.
3. Reuses existing files only when both size and SHA-256 match.
4. Imports bundled files through a temporary file, verifies byte count and SHA-256, then finalizes the copy.
5. Refuses to create the playback engine if any declared asset is missing or invalid.

The installer does not download from source URLs and does not contact third-party servers. Pack updates are delivered with an app update for now. A future downloadable pack updater must have a separate signed/versioned update design and must not weaken these integrity checks.

## Current status

The loader, schema validation, app-private installation and runtime integration are implemented. The repository does not yet contain real audio files or a populated manifest. Playback therefore remains intentionally unavailable until licensed source assets and their exact metadata are added.
