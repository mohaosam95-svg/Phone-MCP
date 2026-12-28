# Agent Harness Construction (ECC)

Agent quality depends on action-space quality, observation quality, recovery quality and context budgeting. Prefer narrow typed tools with strict schemas and deterministic outputs. Avoid catch-all tools.

Tool results should contain status, summary, data, next actions and artifact identifiers. Errors should explain the cause, safe retry condition and stop condition without exposing secrets.

Use a hybrid architecture: model-driven planning for uncertain work and typed tool execution for deterministic actions. Load specialist guidance only when relevant. Track completion rate, retries and verified outcomes.
