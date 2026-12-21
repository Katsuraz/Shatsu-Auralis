package com.auralis.music.domain.ambient

/**
 * A resolved scene combines a world identity with a physical environment.
 *
 * World layers establish the fantasy/cyberpunk/ocean identity; environment layers and acoustics
 * describe the current location. IDs are namespaced so a transition can diff old/new voices
 * without accidentally stopping a layer shared by both halves of the scene.
 */
data class AmbientComposedScene(
    val world: AmbientWorld,
    val environment: AmbientEnvironment,
    val description: String,
    val acousticProfile: AmbientAcousticProfile,
    val layers: List<AmbientLayerDefinition>,
    val events: List<AmbientEventDefinition>,
    val transitionWeight: Int,
    val minimumStayMs: Long,
    val maximumStayMs: Long
) {
    init {
        require(layers.isNotEmpty())
        require(layers.map { it.id }.distinct().size == layers.size)
        require(events.map { it.id }.distinct().size == events.size)
        require(transitionWeight > 0)
        require(minimumStayMs >= 0L && maximumStayMs >= minimumStayMs)
    }
}

data class AmbientWorldEnvironmentAffinity(
    val environment: AmbientEnvironment,
    val weight: Int,
    val extraLayers: List<AmbientLayerDefinition> = emptyList(),
    val extraEvents: List<AmbientEventDefinition> = emptyList()
) {
    init { require(weight > 0) }
}

/**
 * Produces complete world/environment combinations and the journey director's weighted route.
 *
 * Affinities are deliberately explicit: a world may visit unusual places, but common locations
 * receive higher weights. A world preset never gets copied into every environment's asset IDs;
 * it remains a separate layer set, so e.g. a cyberpunk cave retains cyberpunk machinery under
 * cave acoustics and cave events.
 */
object AmbientSceneComposer {
    private fun affinity(
        environment: AmbientEnvironment,
        weight: Int,
        layers: List<AmbientLayerDefinition> = emptyList(),
        events: List<AmbientEventDefinition> = emptyList()
    ) = AmbientWorldEnvironmentAffinity(environment, weight, layers, events)

    private fun layer(id: String, role: AmbientLayerRole, assetId: String, gain: Float = .45f,
                      position: AmbientPosition = AmbientPosition.CENTER) =
        AmbientLayerDefinition(id, role, assetId, gain, position)

    private fun event(id: String, assetId: String, weight: Int, cooldownMs: Long,
                      position: AmbientPosition = AmbientPosition.DISTANT) =
        AmbientEventDefinition(id, assetId, weight, cooldownMs, position = position)

    private val affinities: Map<AmbientWorld, List<AmbientWorldEnvironmentAffinity>> = mapOf(
        AmbientWorld.MEDIEVAL_FANTASY to listOf(
            affinity(AmbientEnvironment.OPEN_AIR, 5),
            affinity(AmbientEnvironment.FOREST_PATH, 5),
            affinity(AmbientEnvironment.DENSE_FOREST, 4),
            affinity(AmbientEnvironment.CAVE, 3),
            affinity(AmbientEnvironment.SETTLEMENT, 4),
            affinity(AmbientEnvironment.TAVERN_INTERIOR, 3),
            affinity(AmbientEnvironment.RUINS_INTERIOR, 3),
            affinity(AmbientEnvironment.MOUNTAIN_PASS, 3),
            affinity(AmbientEnvironment.SHIP_DECK, 2),
            affinity(AmbientEnvironment.UNDERWATER, 1)
        ),
        AmbientWorld.CYBERPUNK to listOf(
            affinity(AmbientEnvironment.SETTLEMENT, 6,
                listOf(layer("neon_signs", AmbientLayerRole.DISTANT_ACTIVITY, "cyberpunk.neon_signs")),
                listOf(event("drone_patrol", "cyberpunk.drone_patrol", 3, 75_000))),
            affinity(AmbientEnvironment.OPEN_AIR, 4),
            affinity(AmbientEnvironment.CAVE, 2,
                listOf(layer("subterranean_power", AmbientLayerRole.TEXTURE, "cyberpunk.subterranean_power")),
                listOf(event("pipe_pressure", "cyberpunk.pipe_pressure", 2, 90_000))),
            affinity(AmbientEnvironment.RUINS_INTERIOR, 2),
            affinity(AmbientEnvironment.SHIP_DECK, 2),
            affinity(AmbientEnvironment.SPACECRAFT_INTERIOR, 4)
        ),
        AmbientWorld.ENCHANTED_FOREST to listOf(
            affinity(AmbientEnvironment.FOREST_PATH, 6),
            affinity(AmbientEnvironment.DENSE_FOREST, 6),
            affinity(AmbientEnvironment.OPEN_AIR, 3),
            affinity(AmbientEnvironment.CAVE, 3,
                listOf(layer("glowing_roots", AmbientLayerRole.TEXTURE, "forest.glowing_roots")),
                listOf(event("root_whisper", "forest.root_whisper", 2, 100_000))),
            affinity(AmbientEnvironment.UNDERWATER, 2),
            affinity(AmbientEnvironment.RUINS_INTERIOR, 2),
            affinity(AmbientEnvironment.MOUNTAIN_PASS, 1)
        ),
        AmbientWorld.ANCIENT_RUINS to listOf(
            affinity(AmbientEnvironment.RUINS_INTERIOR, 6),
            affinity(AmbientEnvironment.CAVE, 5),
            affinity(AmbientEnvironment.OPEN_AIR, 3),
            affinity(AmbientEnvironment.DENSE_FOREST, 2),
            affinity(AmbientEnvironment.SETTLEMENT, 2),
            affinity(AmbientEnvironment.UNDERWATER, 2,
                listOf(layer("flooded_stone", AmbientLayerRole.TEXTURE, "ruins.flooded_stone")),
                listOf(event("submerged_mechanism", "ruins.submerged_mechanism", 2, 110_000)))
        ),
        AmbientWorld.OCEAN_VOYAGE to listOf(
            affinity(AmbientEnvironment.SHIP_DECK, 6),
            affinity(AmbientEnvironment.OPEN_AIR, 4),
            affinity(AmbientEnvironment.UNDERWATER, 5),
            affinity(AmbientEnvironment.SETTLEMENT, 2),
            affinity(AmbientEnvironment.CAVE, 1)
        ),
        AmbientWorld.DESERT_NOMAD to listOf(
            affinity(AmbientEnvironment.DESERT_DUNES, 7),
            affinity(AmbientEnvironment.OPEN_AIR, 4),
            affinity(AmbientEnvironment.SETTLEMENT, 3),
            affinity(AmbientEnvironment.CAVE, 2),
            affinity(AmbientEnvironment.MOUNTAIN_PASS, 2)
        ),
        AmbientWorld.SNOWBOUND to listOf(
            affinity(AmbientEnvironment.OPEN_AIR, 4),
            affinity(AmbientEnvironment.MOUNTAIN_PASS, 5),
            affinity(AmbientEnvironment.SNOW_CAVERN, 5),
            affinity(AmbientEnvironment.DENSE_FOREST, 3),
            affinity(AmbientEnvironment.SETTLEMENT, 2),
            affinity(AmbientEnvironment.CAVE, 2)
        ),
        AmbientWorld.COZY_TAVERN to listOf(
            affinity(AmbientEnvironment.TAVERN_INTERIOR, 7),
            affinity(AmbientEnvironment.SETTLEMENT, 4),
            affinity(AmbientEnvironment.OPEN_AIR, 2),
            affinity(AmbientEnvironment.SHIP_DECK, 1)
        ),
        AmbientWorld.SPACE_ODYSSEY to listOf(
            affinity(AmbientEnvironment.SPACECRAFT_INTERIOR, 7),
            affinity(AmbientEnvironment.OPEN_AIR, 3,
                listOf(layer("orbital_exterior", AmbientLayerRole.BED, "space.orbital_exterior")),
                listOf(event("solar_wind", "space.solar_wind", 3, 90_000))),
            affinity(AmbientEnvironment.CAVE, 1,
                listOf(layer("alien_cavern", AmbientLayerRole.TEXTURE, "space.alien_cavern")),
                listOf(event("crystal_resonance", "space.crystal_resonance", 2, 100_000))),
            affinity(AmbientEnvironment.UNDERWATER, 1)
        )
    )

    fun compose(world: AmbientWorld, environment: AmbientEnvironment): AmbientComposedScene {
        val preset = AmbientWorldPresets.get(world)
        val environmentScene = AmbientEnvironmentDefaults.get(environment)
        val affinity = affinities.getValue(world).firstOrNull { it.environment == environment }
            ?: throw IllegalArgumentException("${environment.id} is not a supported journey location for ${world.id}")

        val worldLayers = preset.layers.map { it.copy(id = "world.${it.id}") }
        val environmentLayers = environmentScene.layers.map { it.copy(id = "environment.${it.id}") }
        val affinityLayers = affinity.extraLayers.map { it.copy(id = "context.${it.id}") }
        val layers = worldLayers + environmentLayers + affinityLayers

        val worldEvents = preset.events.map { it.copy(id = "world.${it.id}") }
        val environmentEvents = environmentScene.events.map { it.copy(id = "environment.${it.id}") }
        val contextualEvents = affinity.extraEvents.map { it.copy(id = "context.${it.id}") }

        return AmbientComposedScene(
            world = world,
            environment = environment,
            description = "${preset.description} ${environmentScene.description}",
            acousticProfile = environmentScene.acousticProfile,
            layers = layers,
            events = worldEvents + environmentEvents + contextualEvents,
            transitionWeight = affinity.weight,
            minimumStayMs = environmentScene.minimumStayMs,
            maximumStayMs = environmentScene.maximumStayMs
        )
    }

    fun journeyScenes(world: AmbientWorld): List<AmbientEnvironmentScene> =
        affinities.getValue(world).map { affinity ->
            val composed = compose(world, affinity.environment)
            AmbientEnvironmentScene(
                environment = composed.environment,
                description = composed.description,
                acousticProfile = composed.acousticProfile,
                layers = composed.layers,
                events = composed.events,
                transitionWeight = composed.transitionWeight,
                minimumStayMs = composed.minimumStayMs,
                maximumStayMs = composed.maximumStayMs
            )
        }

    fun supportedEnvironments(world: AmbientWorld): List<AmbientEnvironment> =
        affinities.getValue(world).map { it.environment }
}

/** A world-scoped journey session that returns fully composed scenes, not bare locations. */
data class AmbientJourneySceneChange(
    val previous: AmbientComposedScene?,
    val current: AmbientComposedScene,
    val changedAtMs: Long
)

class AmbientWorldJourneySession(
    val world: AmbientWorld,
    seed: Long
) {
    private val director = AmbientJourneyDirector(
        scenes = AmbientSceneComposer.journeyScenes(world),
        seed = seed
    )

    private var activeScene: AmbientComposedScene? = null

    fun currentScene(): AmbientComposedScene? = activeScene

    fun begin(nowMs: Long): AmbientJourneySceneChange {
        val transition = director.begin(nowMs)
        val next = AmbientSceneComposer.compose(world, transition.to)
        activeScene = next
        return AmbientJourneySceneChange(null, next, transition.scheduledAtMs)
    }

    fun poll(nowMs: Long): AmbientJourneySceneChange? {
        val transition = director.poll(nowMs) ?: return null
        val previous = activeScene
        val next = AmbientSceneComposer.compose(world, transition.to)
        activeScene = next
        return AmbientJourneySceneChange(previous, next, transition.scheduledAtMs)
    }
}
