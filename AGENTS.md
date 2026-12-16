# FuyaoUI 项目约定

Apply the [Android integration rules](skills/fuyao-app-ui/SKILL.md#android-contract) and relevant [design](docs/AppDesign.md). Check component source, deps & consumers. Maintain shared requirements in that skill with matching references and acceptance criteria. Keep preview changes local and implementation details expanded. Report library build, consumer verification and manual QA separately.
Keep theme sources and IDs flat. Group selectors by era on one page. Preserve IDs/preferences, share drawing by capability. MD3 follows official Compose Material 3, miuix follows Fuyao Keyboard settings. Retain vintage assets, provenance, licenses & conversion notes.
Reuse the app shell or embed shared settings in the host graph. One measured title per screen. Keep primary actions on the same row and consume top insets once. Pin sampling workspaces. Check miuix compile and runtime versions.
Progressive blur reaches the status edge, follows scroll offset, persists mid-list and clears at the top. Keep titles/actions/fixed previews sharp. No divider, hard shadow, solid mask, theme gradient or duplicate native fade.
Use shared glass toolbar actions and the original Photos glass tabs. Host owns routes, edits and eligible sampling layers. Never sample HDR originals, video, export canvas or bar itself. Plain navigation must build and work without effects.

Public-safe rules only: relative paths, sanitized examples. Keep personal settings, credentials, device IDs, internal endpoints and ops notes out. Check diff and references before commit. Preserve safety checks.
