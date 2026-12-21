# Shatsu Adventuring Ambient — Android Backend Decision

Status: Accepted architecture direction; implementation remains pending  
Scope: Android ambient rendering, service ownership, audio focus and lifecycle  
Related: `SHATSU_PRODUCT_BLUEPRINT.md`, `SHATSU_ARCHITECTURE_AUDIT.md`, `AmbientPlaybackContract.kt`

## Decision summary

Use a dedicated PCM mixer backed initially by Android `AudioTrack` in streaming mode. Keep the mixer and asset pipeline behind `AmbientPlaybackEngine`. Do not use the existing YouTube/Media3 player as an ambient renderer, and do not add Oboe/AAudio native code in the first implementation.

The initial target is a modest, bounded ambient scene: up to 12 prepared voices, with a smaller one-shot budget. This is background soundscape playback, not a rhythm instrument or ultra-low-latency live instrument. The complexity and ABI footprint of a native Oboe backend are not justified before device profiling demonstrates a real limitation.

## Backend comparison

| Candidate | Benefits | Costs / risks | Decision |
|---|---|---|---|
| Android AudioTrack | Native Android API, PCM streaming, no new native dependency, straightforward Kotlin lifecycle and broad device support | Mixer, resampling, buffering and effects are our responsibility; callback/thread discipline is essential | **Initial backend** |
| Oboe / AAudio | Lower-latency native path, explicit stream tuning and native callback model | C++/JNI/NDK complexity, ABI and device compatibility work, more difficult lifecycle/debugging; latency advantage is not central to ambient playback | Revisit only after profiling |
| Media3 / ExoPlayer per layer | Existing dependency, familiar media lifecycle and codecs | Many independent players add overhead and synchronization complexity; effect routing and bounded multi-voice mixing are awkward; risks coupling ambient to music session | Reject as renderer |
| WebView / Web Audio | Flexible prototype sound graph | WebView lifecycle/background reliability and resource overhead are unsuitable for production Android soundscapes | Reject for Android production |

## Proposed Android components

1. **AmbientAssetRepository**
   - Resolves catalog IDs to app-private local files.
   - Verifies SHA-256 before first use and after any replacement.
   - Performs file IO, download/import, metadata parsing and decode preparation on IO/worker dispatchers.
   - Does not fetch network assets from the audio rendering thread.
   - Rejects missing, checksum-mismatched or unlicensed catalog entries.

2. **AmbientPcmDecoder / PreparedVoice**
   - Decodes supported source formats into a normalized PCM representation before playback.
   - Initial internal format: signed 16-bit PCM, stereo, 48 kHz unless device capability/profiling requires a negotiated alternative.
   - Prepared buffers carry loop points and metadata; looping is performed by the mixer rather than repeatedly reopening files.
   - Resampling and channel conversion happen before the render loop or in bounded preallocated processing.

3. **AmbientPcmMixer**
   - Owns a fixed-capacity voice table and preallocated output buffers.
   - Mixes beds, textures, weather, distant activity and one-shots.
   - Applies per-voice gain/pan, scene acoustic profile and master ambient gain.
   - Uses shared effect buses rather than one expensive reverb instance per voice.
   - Uses a bounded algorithmic reverb first; convolution is optional later if CPU/memory budgets permit.
   - No allocations, locks, file IO, network IO, logging or coroutine work in the render loop.
   - No unbounded queues. Commands are copied into a bounded, thread-safe command queue outside the render loop.

4. **AudioTrackAmbientEngine**
   - Implements `AmbientPlaybackEngine`.
   - Owns one streaming `AudioTrack` and a dedicated high-priority rendering thread.
   - Uses blocking writes to a properly sized PCM buffer initially; evaluate callback alternatives only if measured underruns require them.
   - Handles write errors, dead objects, route changes and device recreation without leaking threads or tracks.
   - Reports engine state to the coordinator on a non-render thread.

5. **AmbientPlaybackService**
   - Owns the engine while ambient playback is active in the background.
   - Starts only after an explicit user play action; never auto-starts after process death or reboot.
   - Uses foreground-service type `mediaPlayback` while audible playback is active, with an ongoing notification and clear Stop action.
   - Stops foreground mode and service when playback stops and the engine is released.
   - Does not own Compose UI state. UI binds to a repository/controller that exposes state via Flow.
   - Does not share the YouTube MediaSession's player instance or queue.

## Audio focus and coexistence

- The ambient renderer must never inspect, decode, capture, record, duck or otherwise process the YouTube Music stream.
- When Shatsu music is playing, ambient is a secondary output mixed acoustically by the listener's device, not digitally mixed into the music player. Do not request a second exclusive focus gain that interrupts the app's own music session.
- A single app-level audio-focus policy must arbitrate music and ambient. If music owns focus, ambient follows music's interruption/pause policy. If ambient is playing alone, request focus with a policy appropriate to a non-transient media experience and abandon it on stop.
- On external transient focus loss, pause or fade ambient according to the shared app policy; on permanent loss, stop it and release output resources. Do not blindly resume after a competing app takes permanent focus.
- Handle noisy route changes (headphones unplugged) conservatively: pause ambient, do not unexpectedly play through speakers.
- Bluetooth and wired route changes must recreate or reconfigure AudioTrack safely. Preserve user-selected mix and current scene where possible.
- Audio focus arbitration must be implemented with the existing music player's focus handling in mind; do not add a competing independent focus manager.

## Foreground service and notification

- The ambient service is started only from a user-visible play action while the app is eligible to start foreground work.
- Notification should identify the selected world/environment and provide Pause/Resume and Stop actions. It must not impersonate a music track or replace the Media3 music metadata.
- Request notification permission through the existing app permission UX where required; service startup and playback behavior must remain explicit if permission is denied.
- Android 14+ mediaPlayback foreground-service type and manifest declaration must be verified against the final target SDK and device behavior.
- Do not add `RECORD_AUDIO`, microphone capture, wake-lock loops or a generic always-on service for ambient playback.
- Process death is a stop, not a silent auto-resume. Persist preferences and last selected world only; do not persist an active playback flag as permission to restart.

## Resource and performance budgets

- Initial cap: 12 total voices and 3 concurrent one-shots, configurable downward on constrained devices.
- Decode/cache outside the render thread; use a bounded cache with explicit memory accounting and eviction.
- No per-frame object creation. Reuse arrays/buffers and precompute filter coefficients when parameters change.
- Avoid per-voice convolution. Use shared reverb buses and low-cost filters.
- Scene transitions should crossfade beds over a configurable interval and avoid doubling the entire old/new scene beyond the voice cap.
- Provide a low-power mode that reduces voice count, disables expensive spatial/reverb processing and uses simpler filtering.
- Measure CPU, memory, underruns, battery drain and thermal behavior on low-end hardware before raising budgets.

## Spatial and acoustic behavior

- Initial spatial model: stereo pan and distance attenuation, with center/left/right/rear positions mapped conservatively to stereo. Do not claim true binaural 3D without a tested HRTF implementation.
- Environment profile controls shared reverb send/decay, high-frequency damping, low-pass and occlusion.
- Underwater and enclosed scenes should transition filter/reverb parameters gradually to avoid clicks.
- World identity selects the source/event palette; environment identity controls acoustic and spatial context. Both are combined in the scene planner.
- Music remains untouched; ambient output gain and mix are user-controlled independently.

## Failure and lifecycle rules

- Asset missing, license invalid or checksum mismatch: skip the voice and surface a recoverable asset issue; never substitute an unknown file.
- AudioTrack initialization/write failure: transition to stopped/error, release the track/thread and expose a retry action.
- Audio focus loss: follow the shared policy above.
- Service destroyed: stop and release engine, clear active voice state, do not auto-restart.
- App process recreated: restore selection and mix preferences only; require explicit user action to play.
- Pause/resume retains the prepared scene only while service and resources remain valid; after resource loss, rebuild prepared voices off-thread.

## Implementation sequence

1. Implement local asset repository and manifest-to-file verification.
2. Implement decoder/prepared voice abstraction and bounded cache.
3. Implement mixer core with deterministic offline PCM tests.
4. Implement AudioTrack adapter and device-route handling.
5. Add shared audio-focus arbitration with the existing AuralisAudioPlayer.
6. Add explicit AmbientPlaybackService, notification and permission handling.
7. Wire UI state and scene director only after service/engine behavior is stable.
8. Run consolidated unit, instrumentation, device, interruption, battery and long-session QA. Do not produce interim APKs.

## Acceptance gates

- Ambient can play alone in foreground and background after explicit user action.
- Ambient can coexist with Shatsu music without modifying or intercepting the music stream.
- Music pause/stop and ambient pause/stop are independent, except where shared audio-focus policy requires coordinated pause.
- Stop releases AudioTrack and rendering thread promptly.
- No auto-resume after process death or reboot.
- Scene crossfade does not exceed configured voice limits or produce audible discontinuities.
- No file/network/decode work occurs on the render thread.
- No audible output is routed to speakers after a noisy unplug event without an explicit user resume.
- A 60-minute soak test on low-end hardware shows no runaway memory growth, thread leaks or persistent underruns.
