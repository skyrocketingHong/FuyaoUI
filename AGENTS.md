# FuyaoUI 项目约定

Read relevant [skill references](skills/fuyao-app-ui/SKILL.md) and [design](FuyaoUI设计与实施方案.md). Check actual component source, deps & consumers. Sync skill references and acceptance criteria for component/theme/bar contract changes. Report library build, consumer verification and manual QA separately.
Keep themes flat across themes/, registry and selector. Preserve IDs/preferences, share drawing by capability. MD3 follows official Compose Material 3, miuix follows Fuyao Keyboard settings. Retain vintage assets, provenance, licenses & conversion notes.
Progressive blur on content scrolling under top edge, fade into body, disappear at rest. Keep titles/actions/fixed previews sharp. No divider, hard shadow, solid mask, theme gradient or duplicate native fade.
FuyaoUI navigation owns glass bottom bar. Host owns routes, edits and eligible sampling layers. Never sample HDR originals, video, export canvas or bar itself. Plain navigation must build and work without effects.

Public-safe rules only: relative paths, sanitized examples. Keep personal settings, credentials, device IDs, internal endpoints and ops notes out. Check diff and references before commit. Preserve safety checks.
