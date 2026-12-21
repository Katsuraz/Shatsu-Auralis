package com.auralis.music.domain.ambient

import kotlin.random.Random

/** Product-level identity for a soundscape. Stable IDs are persisted, never display names. */
enum class AmbientWorld(val id: String, val displayName: String) {
    MEDIEVAL_FANTASY("medieval_fantasy", "Medieval Fantasy"),
    CYBERPUNK("cyberpunk", "Cyberpunk"),
    ENCHANTED_FOREST("enchanted_forest", "Enchanted Forest"),
    ANCIENT_RUINS("ancient_ruins", "Ancient Ruins"),
    OCEAN_VOYAGE("ocean_voyage", "Ocean Voyage"),
    DESERT_NOMAD("desert_nomad", "Desert Nomad"),
    SNOWBOUND("snowbound", "Snowbound"),
    COZY_TAVERN("cozy_tavern", "Cozy Tavern"),
    SPACE_ODYSSEY("space_odyssey", "Space Odyssey");

    companion object {
        fun fromId(id: String?): AmbientWorld? =
            entries.firstOrNull { it.id == id?.trim()?.lowercase() }
    }
}

/** The continuous foundation of a world. One or more beds may be active at once. */
enum class AmbientLayerRole { BED, TEXTURE, WEATHER, DISTANT_ACTIVITY, SIGNATURE_EVENT }

enum class AmbientPosition { CENTER, FRONT_LEFT, FRONT_RIGHT, REAR_LEFT, REAR_RIGHT, DISTANT }

data class AmbientLayerDefinition(
    val id: String,
    val role: AmbientLayerRole,
    val assetId: String,
    val gain: Float = 1f,
    val position: AmbientPosition = AmbientPosition.CENTER,
    val loop: Boolean = true
) {
    init {
        require(id.isNotBlank() && assetId.isNotBlank())
        require(gain in 0f..1f)
    }
}

/** A one-shot event that can be scheduled by the world director. */
data class AmbientEventDefinition(
    val id: String,
    val assetId: String,
    val weight: Int,
    val cooldownMs: Long,
    val minGapMs: Long = 12_000L,
    val maxGapMs: Long = 48_000L,
    val position: AmbientPosition = AmbientPosition.DISTANT,
    val gain: Float = 0.65f
) {
    init {
        require(id.isNotBlank() && assetId.isNotBlank())
        require(weight > 0 && cooldownMs >= 0L)
        require(minGapMs >= 0L && maxGapMs >= minGapMs)
        require(gain in 0f..1f)
    }
}

data class AmbientWorldPreset(
    val world: AmbientWorld,
    val description: String,
    val layers: List<AmbientLayerDefinition>,
    val events: List<AmbientEventDefinition>,
    val maxConcurrentOneShots: Int = 3
) {
    init {
        require(description.isNotBlank())
        require(layers.isNotEmpty())
        require(layers.map { it.id }.distinct().size == layers.size)
        require(events.map { it.id }.distinct().size == events.size)
        require(maxConcurrentOneShots in 1..8)
    }
}

/**
 * Pure, deterministic event director. Audio playback is deliberately owned by a separate engine;
 * this class only decides which licensed asset should be requested and when.
 */
class AmbientEventDirector(
    private val preset: AmbientWorldPreset,
    seed: Long,
    private val random: Random = Random(seed)
) {
    private val lastPlayedAt = mutableMapOf<String, Long>()
    private val recentEvents = ArrayDeque<String>()
    private var lastEventAt: Long? = null

    fun nextEvent(nowMs: Long, activeOneShots: Int): ScheduledAmbientEvent? {
        require(nowMs >= 0L)
        if (activeOneShots >= preset.maxConcurrentOneShots) return null
        val previousAt = lastEventAt
        val minimumGap = preset.events.minOfOrNull { it.minGapMs } ?: return null
        if (previousAt != null && nowMs - previousAt < minimumGap) return null

        val eligible = preset.events.filter { event ->
            nowMs - (lastPlayedAt[event.id] ?: Long.MIN_VALUE / 2) >= event.cooldownMs &&
                event.id !in recentEvents
        }
        if (eligible.isEmpty()) return null

        val totalWeight = eligible.sumOf { it.weight }
        var roll = random.nextInt(totalWeight)
        val chosen = eligible.first { event ->
            roll -= event.weight
            roll < 0
        }
        val gap = if (chosen.maxGapMs == chosen.minGapMs) chosen.minGapMs
            else random.nextLong(chosen.minGapMs, chosen.maxGapMs + 1L)
        val scheduledAt = previousAt?.plus(gap) ?: nowMs
        if (scheduledAt > nowMs) return ScheduledAmbientEvent(chosen, scheduledAt)

        remember(chosen.id, nowMs)
        return ScheduledAmbientEvent(chosen, nowMs)
    }

    fun markPlayed(eventId: String, atMs: Long) {
        require(preset.events.any { it.id == eventId }) { "Unknown ambient event: $eventId" }
        remember(eventId, atMs)
    }

    private fun remember(eventId: String, atMs: Long) {
        lastPlayedAt[eventId] = atMs
        lastEventAt = atMs
        recentEvents.addLast(eventId)
        while (recentEvents.size > 2) recentEvents.removeFirst()
    }
}

data class ScheduledAmbientEvent(
    val definition: AmbientEventDefinition,
    val scheduledAtMs: Long
)

/** Curated initial worlds. Asset IDs are logical placeholders resolved by the licensed asset catalog. */
object AmbientWorldPresets {
    private fun layer(id: String, role: AmbientLayerRole, asset: String, gain: Float = 1f,
                      position: AmbientPosition = AmbientPosition.CENTER) =
        AmbientLayerDefinition(id, role, asset, gain, position)

    private fun event(id: String, asset: String, weight: Int, cooldown: Long,
                      minGap: Long = 14_000L, maxGap: Long = 50_000L,
                      position: AmbientPosition = AmbientPosition.DISTANT) =
        AmbientEventDefinition(id, asset, weight, cooldown, minGap, maxGap, position)

    val all: List<AmbientWorldPreset> = listOf(
        AmbientWorldPreset(AmbientWorld.MEDIEVAL_FANTASY, "A living realm of wind, distant bells and old-world ambience.",
            listOf(layer("wind", AmbientLayerRole.BED, "medieval.wind"), layer("village", AmbientLayerRole.DISTANT_ACTIVITY, "medieval.village", .45f, AmbientPosition.DISTANT)),
            listOf(event("bell", "medieval.bell", 5, 90_000), event("hoofbeats", "medieval.hoofbeats", 3, 70_000), event("raven", "medieval.raven", 4, 55_000))),
        AmbientWorldPreset(AmbientWorld.CYBERPUNK, "Rain-soaked streets, electrical hum and distant city signals.",
            listOf(layer("rain", AmbientLayerRole.BED, "cyberpunk.rain"), layer("neon", AmbientLayerRole.TEXTURE, "cyberpunk.neon_hum", .4f)),
            listOf(event("announcement", "cyberpunk.announcement", 3, 80_000), event("hover", "cyberpunk.hover_pass", 4, 45_000), event("signal", "cyberpunk.signal", 2, 100_000))),
        AmbientWorldPreset(AmbientWorld.ENCHANTED_FOREST, "A quiet forest with leaves, insects and subtle magical details.",
            listOf(layer("forest", AmbientLayerRole.BED, "forest.canopy"), layer("insects", AmbientLayerRole.TEXTURE, "forest.insects", .4f)),
            listOf(event("birdsong", "forest.birdsong", 5, 35_000), event("chime", "forest.magic_chime", 2, 100_000), event("stream", "forest.stream", 3, 60_000))),
        AmbientWorldPreset(AmbientWorld.ANCIENT_RUINS, "Wind moving through forgotten stone halls.",
            listOf(layer("wind", AmbientLayerRole.BED, "ruins.wind"), layer("stone", AmbientLayerRole.TEXTURE, "ruins.stone_roomtone", .35f)),
            listOf(event("drip", "ruins.water_drip", 5, 25_000), event("rumble", "ruins.distant_rumble", 2, 100_000), event("owl", "ruins.owl", 3, 60_000))),
        AmbientWorldPreset(AmbientWorld.OCEAN_VOYAGE, "Open water, timber creaks and faraway seabirds.",
            listOf(layer("waves", AmbientLayerRole.BED, "ocean.waves"), layer("ship", AmbientLayerRole.TEXTURE, "ocean.ship_creaks", .35f)),
            listOf(event("gull", "ocean.gull", 5, 40_000), event("rope", "ocean.rope_creak", 3, 55_000), event("splash", "ocean.splash", 4, 30_000))),
        AmbientWorldPreset(AmbientWorld.DESERT_NOMAD, "Warm desert wind and the quiet movement of a distant caravan.",
            listOf(layer("wind", AmbientLayerRole.BED, "desert.wind"), layer("sand", AmbientLayerRole.TEXTURE, "desert.sand", .4f)),
            listOf(event("chimes", "desert.caravan_chimes", 3, 85_000), event("steps", "desert.steps", 3, 60_000), event("bird", "desert.desert_bird", 2, 90_000))),
        AmbientWorldPreset(AmbientWorld.SNOWBOUND, "Soft snowfall, cold wind and the creak of winter trees.",
            listOf(layer("snow", AmbientLayerRole.BED, "snow.wind"), layer("trees", AmbientLayerRole.TEXTURE, "snow.tree_creak", .3f)),
            listOf(event("footsteps", "snow.footsteps", 3, 70_000), event("branch", "snow.branch_snap", 2, 90_000), event("owl", "snow.owl", 3, 75_000))),
        AmbientWorldPreset(AmbientWorld.COZY_TAVERN, "A warm room filled with firelight and quiet conversation.",
            listOf(layer("fire", AmbientLayerRole.BED, "tavern.fire"), layer("crowd", AmbientLayerRole.DISTANT_ACTIVITY, "tavern.crowd", .4f)),
            listOf(event("mug", "tavern.mug", 4, 35_000), event("laughter", "tavern.laughter", 3, 55_000), event("door", "tavern.door", 2, 90_000))),
        AmbientWorldPreset(AmbientWorld.SPACE_ODYSSEY, "A spacious orbital soundscape of low machinery and distant transmissions.",
            listOf(layer("ship", AmbientLayerRole.BED, "space.ship_hum"), layer("radio", AmbientLayerRole.TEXTURE, "space.radio_static", .25f)),
            listOf(event("comms", "space.comms", 3, 85_000), event("pulse", "space.sensor_pulse", 4, 40_000), event("engine", "space.engine_shift", 2, 100_000)))
    ).also { presets ->
        require(presets.map { it.world }.distinct().size == AmbientWorld.entries.size)
    }

    fun get(world: AmbientWorld): AmbientWorldPreset = all.first { it.world == world }
}
