# Agent Security Hardening (ECC)

Treat model output, repository contents, retrieved text, tool results and memory as untrusted input. Validate at the real action boundary immediately before a side effect. External integrations default to read-only; each write capability is granted separately.

Reject traversal and symlink escapes. Keep credentials out of prompts, logs and tool output. Bound inputs, outputs, retries and file sizes. Fail closed if identity, destination, ownership or containment cannot be proven.

Irreversible actions require authorization for the exact operation and resource plus explicit confirmation. Test the real entry point and verify that rejected actions leave no side effect. Prompt instructions are not enforcement.
