# OpenUltron cloud integration for Android

This repository is the Android host for the Open-sky Phone MCP edition. OpenUltron is pinned as a source dependency for attribution and review, while the Android app connects to a deployed OpenUltron API server. There is no offline model in this integration.

## Pinned upstream source

- Repository: https://github.com/codeWithNitish01/OpenUltron
- Commit: `655b514d8ec42af41abf13d066d8156e2bfff2e7`
- Local path: `integrations/openultron`
- License: Apache-2.0. Preserve upstream `LICENSE`, `NOTICE`, OpenJarvis attribution and notices when redistributing or modifying source.

Initialize it with:

```bash
git submodule update --init --recursive integrations/openultron
git -C integrations/openultron rev-parse HEAD
```

## Runtime architecture

- OpenUltron runs on a trusted server with HTTPS and a configured **cloud** inference provider.
- The Android app sends chat-completion requests to `https://YOUR_HOST/v1/chat/completions`.
- The Android user enters the exact model ID returned by `GET /v1/models`.
- The server API key is stored encrypted with Android Keystore and sent using `Authorization: Bearer`.
- No Gemma, LiteRT-LM, Ollama or other local inference model is downloaded or bundled on the phone.
- The Android app keeps its existing bounded agent loop and typed Phone MCP tool executor. OpenUltron supplies model inference; the phone app alone executes its own typed tools and checks Android permissions.

OpenUltron's upstream `src/ultron/server/routes.py` explicitly routes requests containing client-supplied `tools` to the direct engine path instead of its server-side agent. This preserves the Phone MCP tool-call contract and avoids silently substituting OpenUltron's separate desktop/server tool set. OpenUltron can still use its configured cloud inference engines.

## Deploy and connect

1. Deploy OpenUltron on a trusted host with TLS. Install its server extra and configure a cloud inference provider on that host according to the upstream configuration guide.
2. Configure server authentication with `OPENJARVIS_API_KEY` or `[server.auth].api_key`. Do not expose an unauthenticated API to the public internet.
3. Start the server behind HTTPS and ensure the public endpoint forwards `/v1/chat/completions`, `/v1/models` and `/health`.
4. Read the actual model ID from `GET /v1/models`; do not guess the model name.
5. In Open-sky Android, open **Ajustes** and enter the HTTPS endpoint ending in `/v1/chat/completions`, the exact model ID and the server API key.
6. Select a Phone MCP workspace folder. Workspace writes remain disabled until the user explicitly authorizes them. Start a phone-control session separately and grant the requested Android permissions.

The Android app requires an HTTPS URL, a model ID and a server API key. The key is encrypted using Android Keystore. It is not copied into logs or source code.

## Security and limits

- Keep provider credentials on the OpenUltron host; only the server access key is entered on Android.
- Use TLS. The Android client intentionally rejects plain HTTP endpoints.
- Bind the Ultron service to loopback behind a reverse proxy where possible; expose only the authenticated HTTPS proxy.
- Never pass arbitrary shell execution, unrestricted filesystem access or permission bypasses to the model.
- Phone MCP remains the sole owner of screen/control permissions. One launcher app and one device-control bridge are retained.
- The existing Android voice input and text-to-speech controls remain the mobile voice interface. The desktop HUD and Windows Pilot are not embedded into this native Activity.

## Verification gates

- [ ] Verify the deployed OpenUltron server returns the model ID through `GET /v1/models`.
- [ ] Verify missing and invalid server keys are rejected.
- [ ] Verify cloud model responses preserve client-supplied Phone MCP tool calls.
- [ ] Verify Stop cancels inference and pending Phone MCP actions.
- [ ] Verify live frames are session-bound and are not retained after the session ends.
- [ ] Build debug and signed release APKs; inspect manifest, package ID, launcher count and APK contents.
- [ ] Run instrumentation tests and a physical-device smoke test before release.

This source change configures the Android client for OpenUltron's cloud API contract. It does not claim that a server has been deployed for the user, that credentials have been provisioned, or that a physical-device test has passed.
