package com.auralis.music.domain.ambient

import kotlin.random.Random


/** The environment the adventurer currently inhabits, independent of the selected world theme. */
enum class AmbientEnvironment(val id: String, val displayName: String) {
    OPEN_AIR("open_air", "Open Air"),
    UNDERWATER("underwater", "Underwater"),
    CAVE("cave", "Cave"),
    FOREST_PATH("forest_path", "Forest Path"),
    DENSE_FOREST("dense_forest", "Dense Forest"),
    RUINS_INTERIOR("ruins_interior", "Ruins Interior"),
    SETTLEMENT("settlement", "Settlement"),
    TAVERN_INTERIOR("tavern_interior", "Tavern Interior"),
    SHIP_DECK("ship_deck", "Ship Deck"),
    MOUNTAIN_PASS("mountain_pass", "Mountain Pass"),
    DESERT_DUNES("desert_dunes", "Desert Dunes"),
    SNOW_CAVERN("snow_cavern", "Snow Cavern"),
    SPACECRAFT_INTERIOR("spacecraft_interior", "Spacecraft Interior")
}

/** Acoustic behavior is applied by the playback engine, not by the event director. */
data class AmbientAcousticProfile(
    val reverbMix: Float,
    val reverbDecaySeconds: Float,
    val highFrequencyDamping: Float,
    val occlusion: Float,
    val lowPassHz: Int? = null,
    val stereoWidth: Float = 1f
) {
    init {
        require(reverbMix in 0f..1f)
        require(reverbDecaySeconds in 0f..12f)
        require(highFrequencyDamping in 0f..1f)
        require(occlusion in 0f..1f)
        require(lowPassHz == null || lowPassHz in 200..20_000)
        require(stereoWidth in 0f..1f)
    }
}

data class AmbientEnvironmentScene(
    val environment: AmbientEnvironment,
    val description: String,
    val acousticProfile: AmbientAcousticProfile,
    val layers: List<AmbientLayerDefinition>,
    val events: List<AmbientEventDefinition>,
    val transitionWeight: Int = 1,
    val minimumStayMs: Long = 45_000L,
    val maximumStayMs: Long = 180_000L
) {
    init {
        require(description.isNotBlank())
        require(layers.isNotEmpty())
        require(events.isNotEmpty())
        require(transitionWeight > 0)
        require(minimumStayMs >= 0L && maximumStayMs >= minimumStayMs)
    }
}

data class AmbientSceneTransition(
    val from: AmbientEnvironment?,
    val to: AmbientEnvironment,
    val scheduledAtMs: Long
)

/**
 * Chooses the next environment within a world. It avoids immediate scene repetition and
 * schedules a transition after a randomized stay; it never starts or manipulates audio itself.
 */
class AmbientJourneyDirector(
    private val scenes: List<AmbientEnvironmentScene>,
    seed: Long,
    private val random: Random = Random(seed)
) {
    private var current: AmbientEnvironment? = null
    private var nextTransitionAt: Long? = null
    private val recent = ArrayDeque<AmbientEnvironment>()

    init {
        require(scenes.isNotEmpty())
        require(scenes.map { it.environment }.distinct().size == scenes.size)
    }

    fun currentEnvironment(): AmbientEnvironment? = current

    fun begin(nowMs: Long): AmbientSceneTransition {
        require(nowMs >= 0L)
        val scene = chooseScene(excludeCurrent = false)
        current = scene.environment
        scheduleNext(scene, nowMs)
        return AmbientSceneTransition(null, scene.environment, nowMs)
    }

    fun poll(nowMs: Long): AmbientSceneTransition? {
        require(nowMs >= 0L)
        val dueAt = nextTransitionAt ?: return null
        if (nowMs < dueAt) return null
        val previous = current
        val next = chooseScene(excludeCurrent = true)
        current = next.environment
        scheduleNext(next, nowMs)
        return AmbientSceneTransition(previous, next.environment, nowMs)
    }

    private fun chooseScene(excludeCurrent: Boolean): AmbientEnvironmentScene {
        var candidates = scenes.filter { it.environment !in recent }
        if (excludeCurrent) candidates = candidates.filter { it.environment != current }
        if (candidates.isEmpty()) candidates = scenes.filter { !excludeCurrent || it.environment != current }
        if (candidates.isEmpty()) candidates = scenes
        val total = candidates.sumOf { it.transitionWeight }
        var roll = random.nextInt(total)
        val chosen = candidates.first { scene ->
            roll -= scene.transitionWeight
            roll < 0
        }
        recent.addLast(chosen.environment)
        while (recent.size > 2) recent.removeFirst()
        return chosen
    }

    private fun scheduleNext(scene: AmbientEnvironmentScene, nowMs: Long) {
        val stay = if (scene.maximumStayMs == scene.minimumStayMs) scene.minimumStayMs
            else random.nextLong(scene.minimumStayMs, scene.maximumStayMs + 1L)
        nextTransitionAt = nowMs + stay
    }
}

/** Initial reusable environment profiles. Worlds can provide their own event/layer variants. */
object AmbientEnvironmentDefaults {
    private fun scene(
        environment: AmbientEnvironment,
        description: String,
        reverb: Float,
        decay: Float,
        damping: Float,
        occlusion: Float,
        lowPass: Int? = null,
        width: Float = 1f,
        weight: Int = 1,
        bed: String,
        events: List<AmbientEventDefinition>
    ) = AmbientEnvironmentScene(
        environment, description,
        AmbientAcousticProfile(reverb, decay, damping, occlusion, lowPass, width),
        listOf(AmbientLayerDefinition("bed", AmbientLayerRole.BED, bed)),
        events,
        transitionWeight = weight
    )

    val all = listOf(
        scene(AmbientEnvironment.OPEN_AIR, "Wide, exposed space with clear distant detail.", .12f, 1.2f, .15f, .05f,
            weight = 5, bed = "environment.open_air",
            events = listOf(AmbientEventDefinition("open_birds", "environment.birds", 4, 35_000),
                AmbientEventDefinition("open_wind", "environment.wind_gust", 3, 25_000))),
        scene(AmbientEnvironment.UNDERWATER, "Submerged ambience with softened highs and muffled distant movement.", .32f, 3.8f, .82f, .35f,
            lowPass = 1_800, width = .72f, weight = 2, bed = "environment.underwater",
            events = listOf(AmbientEventDefinition("underwater_bubbles", "environment.bubbles", 5, 20_000),
                AmbientEventDefinition("underwater_creak", "environment.deep_creak", 2, 75_000))),
        scene(AmbientEnvironment.CAVE, "Enclosed stone space with long reflections and distant drips.", .72f, 5.5f, .48f, .25f,
            lowPass = 7_000, width = .82f, weight = 3, bed = "environment.cave",
            events = listOf(AmbientEventDefinition("cave_drip", "environment.cave_drip", 5, 18_000),
                AmbientEventDefinition("cave_rumble", "environment.cave_rumble", 2, 95_000))),
        scene(AmbientEnvironment.FOREST_PATH, "A leafy trail with close foliage and wildlife.", .2f, 1.8f, .2f, .08f,
            weight = 4, bed = "environment.forest_path",
            events = listOf(AmbientEventDefinition("forest_steps", "environment.forest_steps", 3, 45_000),
                AmbientEventDefinition("forest_birds", "environment.forest_birds", 5, 25_000))),
        scene(AmbientEnvironment.DENSE_FOREST, "A sheltered forest interior with close leaves and filtered sound.", .38f, 2.8f, .38f, .18f,
            width = .9f, weight = 3, bed = "environment.dense_forest",
            events = listOf(AmbientEventDefinition("forest_branch", "environment.branch_snap", 3, 50_000),
                AmbientEventDefinition("forest_wildlife", "environment.wildlife", 4, 35_000))),
        scene(AmbientEnvironment.RUINS_INTERIOR, "An ancient enclosed structure with hollow stone reflections.", .68f, 5.2f, .5f, .28f,
            lowPass = 6_500, width = .85f, weight = 2, bed = "environment.ruins",
            events = listOf(AmbientEventDefinition("ruins_echo", "environment.ruins_echo", 3, 65_000),
                AmbientEventDefinition("ruins_stone", "environment.stone_shift", 4, 45_000))),
        scene(AmbientEnvironment.SETTLEMENT, "An inhabited outdoor place with distant voices and activity.", .18f, 1.6f, .18f, .06f,
            weight = 3, bed = "environment.settlement",
            events = listOf(AmbientEventDefinition("settlement_bell", "environment.settlement_bell", 2, 90_000),
                AmbientEventDefinition("settlement_cart", "environment.cart_pass", 3, 60_000))),
        scene(AmbientEnvironment.TAVERN_INTERIOR, "A warm enclosed room with close conversation and room tone.", .42f, 2.6f, .35f, .12f,
            weight = 2, bed = "environment.tavern",
            events = listOf(AmbientEventDefinition("tavern_mug", "environment.mug_clink", 4, 30_000),
                AmbientEventDefinition("tavern_door", "environment.tavern_door", 2, 75_000))),
        scene(AmbientEnvironment.SHIP_DECK, "Open deck ambience with water, rigging and moving timber.", .22f, 1.9f, .2f, .08f,
            weight = 2, bed = "environment.ship_deck",
            events = listOf(AmbientEventDefinition("deck_rope", "environment.rope_creak", 4, 35_000),
                AmbientEventDefinition("deck_wave", "environment.wave_splash", 4, 25_000))),
        scene(AmbientEnvironment.MOUNTAIN_PASS, "Exposed high ground with strong wind and distant calls.", .15f, 1.4f, .12f, .04f,
            weight = 2, bed = "environment.mountain_pass",
            events = listOf(AmbientEventDefinition("mountain_gust", "environment.mountain_gust", 5, 25_000),
                AmbientEventDefinition("mountain_call", "environment.distant_call", 2, 80_000))),
        scene(AmbientEnvironment.DESERT_DUNES, "Open desert with shifting sand and sparse distant wildlife.", .1f, 1.1f, .1f, .03f,
            weight = 2, bed = "environment.desert_dunes",
            events = listOf(AmbientEventDefinition("desert_gust", "environment.sand_gust", 5, 25_000),
                AmbientEventDefinition("desert_bird", "environment.desert_bird", 2, 90_000))),
        scene(AmbientEnvironment.SNOW_CAVERN, "A cold enclosed space with muted wind and icy resonance.", .62f, 4.6f, .7f, .3f,
            lowPass = 4_500, width = .78f, weight = 1, bed = "environment.snow_cavern",
            events = listOf(AmbientEventDefinition("ice_crack", "environment.ice_crack", 3, 65_000),
                AmbientEventDefinition("snow_drip", "environment.snow_drip", 4, 30_000))),
        scene(AmbientEnvironment.SPACECRAFT_INTERIOR, "A sealed futuristic interior with controlled mechanical ambience.", .3f, 2.2f, .3f, .2f,
            lowPass = 8_000, width = .8f, weight = 2, bed = "environment.spacecraft",
            events = listOf(AmbientEventDefinition("ship_hum_shift", "environment.ship_hum_shift", 4, 45_000),
                AmbientEventDefinition("ship_comms", "environment.ship_comms", 2, 85_000)))
    )

    fun get(environment: AmbientEnvironment): AmbientEnvironmentScene =
        all.first { it.environment == environment }
}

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
