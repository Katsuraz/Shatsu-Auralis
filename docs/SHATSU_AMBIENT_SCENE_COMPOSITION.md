# Adventuring Ambient world and environment composition

A Shatsu adventure is the combination of a **world theme** and a **physical environment**. They are separate dimensions and must not be flattened into one list of static presets.

## Composition model

Each composed scene contains:

- World layers: the persistent identity of the selected theme.
- Environment layers: the acoustic/location bed and environmental texture.
- Context layers: optional details unique to a particular world/location pairing.
- World events: signature events belonging to the selected theme.
- Environment events: events belonging to the current physical location.
- Context events: optional events unique to the world/location pairing.
- Environment acoustic profile: reverb, damping, occlusion, low-pass and stereo-width settings.
- Journey weight and dwell-time bounds.

Layer and event IDs are namespaced (`world.`, `environment.`, `context.`) to make scene diffs and crossfades deterministic and avoid collisions.

## World travel affinities

The world affinity table controls which locations can appear and how likely they are. It is intentionally authored rather than allowing every world to visit every environment indiscriminately.

Examples:

- Medieval Fantasy favors forest paths, dense forests, open air, settlements, caves and ruins, with occasional taverns, mountain passes and ship decks.
- Cyberpunk favors settlements and spacecraft interiors, while caves can become powered subterranean infrastructure.
- Enchanted Forest favors forest paths and dense forest; caves gain glowing roots and rare root-whisper events.
- Ancient Ruins favors ruins interiors and caves, including flooded stone chambers.
- Ocean Voyage favors ship decks, underwater exploration and open air.
- Desert Nomad favors dunes, open air, settlements and mountain passes.
- Snowbound favors mountain passes, snow caverns, open air and sheltered forests.
- Cozy Tavern centers on tavern interiors and nearby settlements.
- Space Odyssey centers on spacecraft interiors, with orbital exteriors and rare alien caverns.

An unsupported pairing is rejected rather than silently generating a mismatched scene.

## Journey session

`AmbientWorldJourneySession` owns a seeded `AmbientJourneyDirector` for one selected world. It returns fully composed scene changes, retaining the previous scene so the playback layer can calculate voice diffs and crossfades.

The director still controls randomized dwell time, weighted selection and recent-scene avoidance. The session does not perform audio IO; it supplies the complete next scene to the playback coordinator.

## Asset readiness

Asset IDs are logical references only. The composer does not invent or bundle audio. Every referenced ID must eventually resolve through the versioned, provenance-aware asset manifest. Before release, a catalog validation pass must report every referenced world, environment and contextual asset ID that is missing from the installed pack.
