# Android Clean Architecture (ECC)

Keep Android layers explicit: app, presentation, domain, data and core. Presentation depends on domain; data implements domain repository interfaces; domain stays free of Android framework and persistence DTOs.

Use focused use cases, repository interfaces, typed errors and structured coroutines. Keep business logic out of Activities and ViewModels. The app owns the agent session lifecycle, visible Stop control and permission prompts. Phone MCP remains a separately permissioned device-control adapter.
