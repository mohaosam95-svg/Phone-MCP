# Open-sky live Android screen stream — engineering log

Status: Binder live-frame path is now wired from the Shizuku-owned ImageReader producer into the Open-sky Android agent. End-to-end device verification and relay transport are still pending. This is a project-owned integration branch; no upstream repository is modified.

## Verified baseline (2026-12-21)

- Android control already runs in a Shizuku-owned separate virtual display (VirtualEngine), with a distinct display ID and guarded input.
- The display is rendered into an ImageReader (RGBA_8888, 720×1280, three buffers).
- PreviewFrames.accept(Image) retains the latest producer image and copies/encodes only for an explicit reader or active live subscriber.
- The Open-sky agent now subscribes through the authenticated Shizuku Binder service; the callback is session/package bound and delivers JPEG frames with monotonic timestamps and sequence numbers. The app process retains only the latest pending frame.
- PreviewActivity prefers a compositor SurfaceControl mirror. Its fallback requests previewFrame repeatedly and decodes Base64 JPEG. The fallback loop schedules another request after 40 ms.
- The relay already has an authenticated phone WebSocket transport for command/control messages. That is not, by itself, a video-frame stream.
- Existing PNG/MP4 capture functions are separate user-requested media features and must remain available; they are not the live AI stream.

## Bugs / gaps recorded

| ID | Observed gap | Required correction | Verification |
|---|---|---|---|
| LIVE-001 | Open-sky agent obtains screen context through discrete snapshot/screenshot operations. | Add a session-bound live frame channel and consume frames while the agent is open; keep command execution on the existing guarded lane. | Frames arrive continuously without repeated MCP snapshot calls. |
| LIVE-002 | Local preview fallback polls previewFrame and sends Base64 JPEG per request. | Replace polling for the Open-sky path with producer-driven frame delivery, bounded latest-frame buffering and backpressure. | No unbounded queue; stale frames are dropped; measured latency and frame rate recorded. |
| LIVE-003 | The phone WebSocket carries commands; it is not the live media transport. | For the on-device Open-sky agent, use the existing authenticated Shizuku Binder boundary to deliver session-bound live frames. A remote relay media transport remains a separate future requirement. | Binder callback is installed only by the owning APK; session/package/lease and capture grants are checked before subscription. |
| LIVE-004 | PreviewFrames initially had one-shot pending futures and JPEG encoding on demand. | Added lifecycle-safe subscribe/unsubscribe, one latest-frame slot and asynchronous bounded delivery; wired it through VirtualEngine, SessionEngineManager, AIDL and BackgroundClient. | Stop/session end clears producer resources; the app callback keeps only the newest pending frame. Device stress testing remains pending. |
| LIVE-005 | A live stream could accidentally outlive the APK/agent screen. | Tie stream lease to the foreground Open-sky activity and Phone-MCP session; stop on activity close, Stop, takeover, disconnect or lease expiry. | Lifecycle tests and Android device test. |
| LIVE-006 | Most chat-completion providers do not accept native video streams. | Open-sky now attaches a fresh sampled image from the live producer to subsequent model turns using the standard image_url content format. This is live-stream frame sampling, not native video input. A vision-capable model is required. | Model request path is implemented; provider compatibility and real-device latency/FPS are not yet verified. |

## Safety and compatibility invariants

- No physical-display fallback; only the owned non-primary virtual display is eligible.
- Preserve Shizuku, accessibility, package capture grants, protected-window and secure-layer restrictions.
- Never accept model-generated shell commands.
- No background/boot-time stream. Open-sky foreground activity owns the stream.
- Commands remain subject to fresh target observations, cancellation and user approval.
- Keep existing PNG/MP4 capture as explicit user actions; they are not used for the live transport.
- Never silently downgrade to repeated screenshot polling. If live transport fails, report it and require an explicit user choice to use a still snapshot.

## Implementation sequence

1. [Implemented] Producer-side frame subscription in the Shizuku display engine.
2. [Implemented for on-device use] Session-bound AIDL callback; the command WebSocket is not misrepresented as media transport.
3. [Implemented] Open-sky Android client subscription, latest-frame backpressure and stop-on-activity-close behavior.
4. [Implemented] Vision adapter sends sampled live frames in image_url turns; native video remains provider-dependent.
5. [Pending] Tests for lease revocation, stale frame dropping, disconnect/reconnect, lifecycle cleanup and access denial.
6. [Pending] Measure end-to-end frame latency/FPS on a real Android device; verify on the user's tablet.

## Change log

- 2026-12-21: Created this log after verifying the current branch. Confirmed the 40 ms preview polling fallback and absence of a verified Open-sky live media path. No upstream repository was contacted or changed.
- 2026-12-21: Added a producer-driven PreviewFrames subscriber foundation: 10 fps cap, one latest-frame slot, asynchronous single-worker delivery and listener cleanup on session clear.
- 2026-12-21: Wired the producer through `VirtualEngine` → `SessionEngineManager` → Shizuku AIDL → `BackgroundClient` → `OpenSkyAgentActivity`. The agent now receives sequenced live JPEG frames and attaches a fresh sample to vision-capable model turns. This avoids repeated `previewFrame` RPC polling. It is not native video input, has not yet been device-tested, and is not a remote WebSocket media relay.