# Open-sky live Android screen stream — engineering log

Status: implementation in progress. This is a project-owned integration branch; no upstream repository is modified.

## Verified baseline (2026-12-21)

- Android control already runs in a Shizuku-owned separate virtual display (VirtualEngine), with a distinct display ID and guarded input.
- The display is rendered into an ImageReader (RGBA_8888, 720×1280, three buffers).
- PreviewFrames.accept(Image) retains the latest producer image and only copies/encodes it when a local preview asks for a frame.
- PreviewActivity prefers a compositor SurfaceControl mirror. Its fallback requests previewFrame repeatedly and decodes Base64 JPEG. The fallback loop schedules another request after 40 ms.
- The relay already has an authenticated phone WebSocket transport for command/control messages. That is not, by itself, a video-frame stream.
- Existing PNG/MP4 capture functions are separate user-requested media features and must remain available; they are not the live AI stream.

## Bugs / gaps recorded

| ID | Observed gap | Required correction | Verification |
|---|---|---|---|
| LIVE-001 | Open-sky agent obtains screen context through discrete snapshot/screenshot operations. | Add a session-bound live frame channel and consume frames while the agent is open; keep command execution on the existing guarded lane. | Frames arrive continuously without repeated MCP snapshot calls. |
| LIVE-002 | Local preview fallback polls previewFrame and sends Base64 JPEG per request. | Replace polling for the Open-sky path with producer-driven frame delivery, bounded latest-frame buffering and backpressure. | No unbounded queue; stale frames are dropped; measured latency and frame rate recorded. |
| LIVE-003 | The phone WebSocket carries commands; no verified live media protocol is wired to Open-sky. | Add an authenticated, session-scoped media stream over the relay; do not assume the command socket is a video stream. | Unauthorized session, package mismatch, expired lease and revoked permission all close/reject media. |
| LIVE-004 | PreviewFrames currently has one-shot pending futures and JPEG encoding on demand. | Add a lifecycle-safe frame subscription/consumer with explicit start/stop, latest-frame semantics and bounded encoding work. | Stop, disconnect, session end and service death release images, buffers and subscriptions. |
| LIVE-005 | A live stream could accidentally outlive the APK/agent screen. | Tie stream lease to the foreground Open-sky activity and Phone-MCP session; stop on activity close, Stop, takeover, disconnect or lease expiry. | Lifecycle tests and Android device test. |
| LIVE-006 | Current evidence does not establish that the agent model receives video continuously. | Implement a real media transport and a vision-consumption adapter; never label repeated still-image requests as live video. | End-to-end test with timestamps, frame sequence IDs and latency metrics. |

## Safety and compatibility invariants

- No physical-display fallback; only the owned non-primary virtual display is eligible.
- Preserve Shizuku, accessibility, package capture grants, protected-window and secure-layer restrictions.
- Never accept model-generated shell commands.
- No background/boot-time stream. Open-sky foreground activity owns the stream.
- Commands remain subject to fresh target observations, cancellation and user approval.
- Keep existing PNG/MP4 capture as explicit user actions; they are not used for the live transport.
- Never silently downgrade to repeated screenshot polling. If live transport fails, report it and require an explicit user choice to use a still snapshot.

## Implementation sequence

1. Producer-side frame subscription in the Shizuku display engine.
2. Authenticated binary/media frame relay with strict session/package ownership and backpressure.
3. Open-sky Android client subscription and lifecycle cancellation.
4. Vision adapter with explicit provider capability handling; distinguish video-capable providers from frame-sampling adapters.
5. Tests for lease revocation, stale frame dropping, disconnect/reconnect, lifecycle cleanup and access denial.
6. Measure end-to-end frame latency/FPS on a real Android device; report untested platforms honestly.

## Change log

- 2026-12-21: Created this log after verifying the current branch. Confirmed the 40 ms preview polling fallback and absence of a verified Open-sky live media path. No upstream repository was contacted or changed.
- 2026-12-21: Added a producer-driven PreviewFrames subscriber foundation: 10 fps cap, one latest-frame slot, asynchronous single-worker delivery and listener cleanup on session clear. This is not yet wired through Binder, the relay or the Open-sky agent; end-to-end live viewing is not complete.