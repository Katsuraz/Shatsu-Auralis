package com.auralis.music.domain.ambient

/**
 * Drives a complete world journey into the playback coordinator.
 *
 * Call [begin] once when the user starts a world and [tick] from a lifecycle-aware scheduler
 * while playback is active. The controller owns no threads or clocks, which keeps time and
 * randomness deterministic in tests and prevents hidden background work.
 */
class AmbientJourneyPlaybackController(
    private val world: AmbientWorld,
    private val playback: AmbientPlaybackCoordinator,
    seed: Long,
    private val mixSettings: AmbientMixSettings = AmbientMixSettings()
) {
    private val journey = AmbientWorldJourneySession(world, seed)
    private var eventDirector: AmbientEventDirector? = null
    private var eventSequence = 0L
    private var pendingEvent: ScheduledAmbientEvent? = null
    private var activeLayerIds = emptySet<String>()
    private var started = false

    fun begin(nowMs: Long): AmbientComposedScene {
        require(!started) { "Journey has already begun" }
        playback.updateMix(mixSettings)
        val change = journey.begin(nowMs)
        applyScene(change.previous, change.current)
        eventDirector = directorFor(change.current, seedFor(change.current.environment))
        started = true
        return change.current
    }

    /** Advances environmental travel and schedules at most one one-shot event per tick. */
    fun tick(nowMs: Long): AmbientComposedScene? {
        require(started) { "Begin the journey before ticking it" }
        require(nowMs >= 0L)
        val change = journey.poll(nowMs)
        if (change != null) {
            applyScene(change.previous, change.current)
            pendingEvent = null
            eventDirector = directorFor(change.current, seedFor(change.current.environment))
        }

        val director = eventDirector ?: return change?.current
        if (pendingEvent == null) {
            pendingEvent = director.nextEvent(nowMs, playback.activeOneShotCount())
        }
        val scheduled = pendingEvent
        if (scheduled != null && scheduled.scheduledAtMs <= nowMs) {
            val event = scheduled.definition
            director.markPlayed(event.id, nowMs)
            pendingEvent = null
            val request = AmbientVoiceRequest(
                voiceId = "event.${event.id}.${eventSequence++}",
                assetId = event.assetId,
                role = AmbientLayerRole.SIGNATURE_EVENT,
                gain = event.gain,
                position = event.position,
                loop = false,
                fadeInMs = 180L
            )
            playback.playOneShot(request)
        }
        return change?.current
    }

    fun currentScene(): AmbientComposedScene? = if (started) journey.currentScene() else null

    fun stop(fadeOutMs: Long = 500L) {
        playback.stop(fadeOutMs)
        activeLayerIds = emptySet()
        eventDirector = null
        pendingEvent = null
        started = false
    }

    private fun applyScene(previous: AmbientComposedScene?, current: AmbientComposedScene) {
        val nextLayers = current.layers.associateBy { it.id }
        val stops = activeLayerIds
            .filterNot { it in nextLayers }
            .map { AmbientVoiceStop(it, mixSettings.crossfadeMs) }
        val starts = current.layers
            .filterNot { it.id in activeLayerIds }
            .map { layer ->
                AmbientVoiceRequest(
                    voiceId = layer.id,
                    assetId = layer.assetId,
                    role = layer.role,
                    gain = layer.gain,
                    position = layer.position,
                    loop = layer.loop,
                    fadeInMs = mixSettings.crossfadeMs
                )
            }
        playback.applyScene(
            AmbientSceneMixPlan(
                environment = current.environment,
                acousticProfile = current.acousticProfile,
                startVoices = starts,
                stopVoices = stops,
                crossfadeMs = mixSettings.crossfadeMs
            )
        )
        activeLayerIds = nextLayers.keys
    }

    private fun directorFor(scene: AmbientComposedScene, seed: Long) = AmbientEventDirector(
        preset = AmbientWorldPreset(
            world = scene.world,
            description = scene.description,
            layers = scene.layers,
            events = scene.events,
            maxConcurrentOneShots = mixSettings.maxOneShots.coerceAtLeast(1)
        ),
        seed = seed
    )

    private fun seedFor(environment: AmbientEnvironment): Long =
        world.id.hashCode().toLong() * 31L + environment.id.hashCode().toLong()
}
