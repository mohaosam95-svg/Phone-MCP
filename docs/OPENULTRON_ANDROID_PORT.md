# OpenUltron Android port plan

This repository is the Android host for the Open-sky Phone MCP edition. OpenUltron is pinned as a source dependency so its Android implementation can be reviewed and ported without replacing Phone MCP or introducing a second launcher application.

## Pinned upstream source

- Repository: https://github.com/codeWithNitish01/OpenUltron
- Commit: `655b514d8ec42af41abf13d066d8156e2bfff2e7`
- Local path: `integrations/openultron`
- License: Apache-2.0. Preserve upstream `LICENSE`, `NOTICE`, OpenJarvis attribution and any notices attached to copied files.

Initialize it with:

```bash
git submodule update --init --recursive integrations/openultron
git -C integrations/openultron rev-parse HEAD
```

## Relevant upstream Android implementation

The pinned source contains a Tauri Android application in `integrations/openultron/android`:
- `BrainPlugin.kt`: optional cloud inference and local Gemma 4 E2B through LiteRT-LM, model download and SHA-256 verification, cancellation, CPU fallback after GPU failures.
- `VoicePlugin.kt`: Android speech recognition, text-to-speech and QR scanning helpers.
- The upstream Android guide says Gemma is approximately 2.5 GB and recommends a phone with at least 6 GB RAM. It reports emulator testing only, not a physical-device validation, and says no APK is published yet.

These Kotlin classes are Tauri plugins. Phone MCP is a native Android application and does not currently use the Tauri plugin runtime. Do not copy these files into `src/main` unchanged or add a Tauri runtime just to make them compile.

## Required port into the existing single APK

1. Keep the existing `OpenSkyAgentActivity`, `BridgeService`, AIDL service, one launcher activity and current application ID. Phone MCP remains the sole owner of Android screen/control permissions.
2. Port the brain into a native Android service/repository abstraction. Preserve the upstream model URL pin, expected byte size and SHA-256 check; never load a partial or unverified model.
3. Add an explicit **On this phone (offline)** setup choice. Download only after user confirmation and on Wi-Fi; show progress, storage requirement, cancellation and retry. Do not bundle the 2.5 GB model in the APK.
4. Implement LiteRT-LM lifecycle, GPU-to-CPU fallback, bounded memory use and cancellation in a worker. Close the engine on shutdown and release model resources safely.
5. Adapt the OpenUltron prompt/agent to Phone MCP's existing typed tool definitions. It must not gain arbitrary shell execution, unrestricted filesystem access or permission bypasses. File writes stay workspace-scoped and require the existing user opt-in.
6. Reuse the current live-frame subscription for vision. Pass only a fresh, session-matched frame; stop the subscription on Stop, session change, permission revocation and Activity destruction.
7. Port Android speech/TTS to the current UI without introducing a second app identity, duplicate settings store or duplicate microphone permission prompts.
8. Keep cloud keys optional, encrypted with Android Keystore, provider-scoped and opt-in. Never silently fall back from offline Gemma to a cloud provider.

## Current status

This commit only pins the upstream source and records the native-port contract. It does not claim that Gemma, Ultron voice or the OpenUltron agent is already compiled into Phone MCP. The existing Android app still requires a provider API key for its current agent. No Android build or physical-device test has been performed for this port.

## Verification gates

- [ ] Port and unit-test the model download state machine, checksum mismatch, insufficient storage and interrupted download.
- [ ] Verify LiteRT-LM CPU and GPU paths and low-memory behavior on a physical Android device.
- [ ] Verify Stop cancels both inference and pending Phone MCP actions.
- [ ] Verify camera frames are session-bound and are not retained after the session ends.
- [ ] Verify cloud fallback never happens without an explicit user choice.
- [ ] Build debug and signed release APKs; inspect manifest, package ID, launcher count and APK contents.
- [ ] Run instrumentation tests and a physical-device smoke test before release.
