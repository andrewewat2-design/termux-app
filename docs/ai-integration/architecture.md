# AI-integrated Termux: architecture and implementation plan

Status: design baseline (2026-12-11). No AI transport or command execution is enabled by this document.

## Product objective

Build a maintainable, installable Termux-derived Android application that preserves the upstream terminal experience and adds an optional, user-controlled AI workspace. The Android app is the product; the companion protocol/connector is a supporting component.

The first release must not require root, must not expose a public inbound listener, and must not silently execute remote commands.

## Repository and upstream audit

- Upstream: https://github.com/termux/termux-app
- This fork contains the complete tracked application repository tree at the time of inspection: 346 blob files and 161 tree entries/directories (507 total entries, including directories).
- The fork's `master` was four commits behind upstream `master` at inspection. The implementation branch is based on upstream commit `5dbc6ec29fd927ebdf82f54e1d75b05682703369` so the work starts from the current upstream tree rather than layering new work on the stale fork branch.
- The app repository contains the Android UI, terminal emulator/view, shared library, Gradle build, native bootstrap loader and workflows. It does **not** contain the complete Termux package ecosystem. Packages live in `termux/termux-packages`; bootstrap archives are generated/downloaded as part of the build.
- Preserve upstream notices, licenses, attribution and source history. Review every upstream change before rebasing future updates.

## Relevant existing architecture

- Android app module: `app`.
- Terminal implementation modules: `terminal-emulator`, `terminal-view`.
- Shared integration/constants module: `termux-shared`.
- `TermuxActivity` owns the interactive terminal UI and session presentation.
- `TermuxService` manages terminal sessions and command lifecycle.
- `RunCommandService` is the existing external-app/plugin command entry point. It is guarded by the Termux RUN_COMMAND permission and user-controlled external-app policy. It is a useful compatibility reference, not permission to expose an unrestricted remote shell.
- The app build selects a bootstrap package variant. The bootstrap must match the app's package identity and compiled Termux paths.

## Product correction: remote Termux operation

The primary requirement is that a compatible AI client can operate the user's actual Termux environment through discoverable tools, in the same general way a GitHub connector exposes repository operations. The AI Workspace screen is the pairing, permission, approval and audit control plane; it is not merely an in-app chat window.

The phone-side MCP server is the stable interface. Keep it client-neutral so ChatGPT, other MCP clients and future local agents can use the same tool contract. Do not couple filesystem or command execution to a single model provider.

### MCP and tunnel topology\n\nThe companion implementation lives in https://github.com/andrewewat2-design/termux-ai-bridge. Its first read-only MCP stdio prototype exposes status, configured workspaces, bounded file listing/reads and Git status. It is separate from the Android app so protocol code can be tested independently. The prototype and its tests are not yet verified by CI or on Android/Termux.

- Implement the Termux tool server as a separate, testable component with the standard MCP JSON-RPC tool interface.
- Prefer MCP stdio between the tunnel runtime and the local server for the first Secure MCP Tunnel integration. This avoids opening a local TCP listener.
- The server must also be transport-adaptable for other MCP clients. If Streamable HTTP is ever enabled locally, bind only to 127.0.0.1, validate Origin, authenticate every request and never bind to 0.0.0.0.
- Secure MCP Tunnel is a transport/relay, not an authorization layer. The Termux-side policy and approval queue remain authoritative.
- Run the MCP server and tunnel runtime inside the same Android/Termux trust boundary. The Android foreground service supervises their lifecycle only while the user has explicitly enabled a connection.
- Do not assume the upstream tunnel-client Linux ARM64 release is a drop-in Android binary. The upstream troubleshooting guide explicitly documents Android/Termux DNS resolver differences and says those diagnostics do not establish Android support. Test the exact runtime on-device; if incompatible, evaluate a Go SDK Android build or a separately hosted relay without weakening the security model.
- Keep the first release useful without OpenAI tunnel access: local MCP stdio and a compatible local MCP client must remain possible.

### Tool contract

The initial tool surface is specified in `docs/ai-integration/mcp-tool-contract.md`. Tools are narrow and workspace-scoped:
- status/capability discovery and connection health;
- list configured workspaces and bounded file listing/reading/search;
- Git status, diff, log and branch inspection;
- start, inspect, stream bounded output from and cancel approved jobs;
- propose file writes/patches and command executions for explicit approval;
- package installation and Git mutations only through separately approved operations.

Do not expose a generic unrestricted shell tool in the first release. A future command tool must accept a structured executable, argument array, workspace, timeout and output limit, not a raw shell string. It must use a visible approval record for every execution.

## Proposed user experience

Add an **AI Workspace** entry to the Termux navigation/menu and settings, without replacing the terminal or changing its default startup behavior.

The AI Workspace should expose:
1. Connection state and pairing status.
2. A visible, revocable list of paired AI clients/devices.
3. Workspace allowlist and per-workspace permissions.
4. Request inbox with operation, target, reason, expiry and proposed effects.
5. Explicit approval/deny for every privileged action.
6. Audit history with redaction and export controls.
7. Emergency disconnect / revoke all sessions.

The feature is opt-in and disabled until the user completes local setup and pairing.

## Component boundaries

### Android application

Add a small Android-native AI integration package under the app module:
- UI/activity or fragment for pairing, policies, approvals and audit.
- A foreground service only while an authenticated connection is actively needed, with a persistent notification and explicit stop control.
- A local policy/approval layer that is the final authority for every operation.
- A narrow adapter to existing Termux session/command APIs. Do not create a second shell implementation.
- A local state store for device keys, pairing state, allowlists, pending approvals and audit records. Use Android Keystore for non-exportable device key material where supported.

Do not put model API keys, Git credentials, SSH keys or cloud secrets in the APK, Android resources, Termux environment, or logs.

### Local agent and protocol

Keep the protocol implementation separate from Android UI code so it can be tested independently and reused by other clients. Use typed operations, bounded inputs/outputs, request IDs, expiry, nonce/replay protection and authenticated device identity. Use standard cryptographic primitives and reviewed libraries; do not invent cryptography.

Initial operation tiers:
- Tier 0: health/status and capability discovery.
- Tier 1: allowlisted metadata and bounded file reads.
- Tier 2: file writes and patch application — approval required.
- Tier 3: shell commands, package installs, deletion, Git commit/push, network access and privilege changes — approval required, narrowly scoped and initially disabled.

No arbitrary command string may be executed merely because it arrived over a connection. Commands must be represented as typed, policy-checked operations with an explicit working directory, executable allowlist, argument bounds, timeout, output cap and approval.

### Remote connection / AI client

The phone must initiate an authenticated outbound TLS connection when remote connectivity is enabled. No inbound public listener, port forwarding, unauthenticated LAN socket or SSH tunnel is part of the default design.

A ChatGPT-compatible integration requires a separately reachable, supported connector/MCP endpoint or another client that can speak the protocol. Installing an APK cannot install a private plugin into ChatGPT itself. The remote connector/relay must be independently authenticated, rate-limited, privacy-reviewed and designed so it cannot bypass phone-side approval. If a supported ChatGPT connector cannot be configured for the user's account, provide a compatible external client path rather than claiming native ChatGPT access.

## Package identity and migration: release blocker

Do not change `applicationId`, `TERMUX_PACKAGE_NAME`, bootstrap paths or shared-user identity casually.

A fork that keeps `com.termux` may conflict with an existing Termux installation if signing certificates differ. A fork that uses a new application ID needs a bootstrap and package build compiled for the new Termux data/prefix paths; stock Termux packages cannot simply be mixed with a custom package identity. The user must not be asked to uninstall their working Termux until a verified backup/restore and migration path exists.

Before selecting the distribution strategy, establish the installed Termux source/signing identity and choose between:
- same package ID + compatible signing key, with a verified update path; or
- distinct package ID + custom bootstrap/package repository and migration plan.

The first implementation must not risk existing Termux home data.

## Build and verification strategy

Use the upstream Gradle wrapper and upstream GitHub Actions build workflow as the baseline. Build debug APKs in CI for the supported package variants and architectures, and attach SHA-256 checksums. Do not call a debug APK a production release. A production release requires a private release signing key that is not committed to GitHub and a reproducible, documented signing process.

Verification gates:
1. Source audit and upstream sync.
2. Build unchanged baseline APK from this branch.
3. Unit tests and Android lint/static checks.
4. Add AI UI/policy model with no transport; test policy decisions.
5. Add local-only adapter; test against a disposable Termux session.
6. Add pairing and outbound transport; security review and replay/revocation tests.
7. Add connector integration and end-to-end tests.
8. Install/update/rollback and data-preservation tests on a physical Android device.
9. Publish only after checksum, signing, permission and migration checks pass.

## Non-goals for initial release

- Root access or privilege escalation.
- Autonomous unrestricted shell.
- Background execution without a visible service/notification when Android requires one.
- Reading arbitrary personal files, contacts, messages, photos, credentials or app data.
- Automatic commits, pushes, package installs or deletion.
- Claiming that a local Android app can directly attach itself as a plugin to ChatGPT.

## Initial milestones

- M0: upstream source audit, baseline build and package-identity decision.
- M1: native AI Workspace UI, local policy engine, audit log and tests; transport disabled.
- M2: harden and test the companion MCP server, then integrate its local agent adapter and explicit approval queue.
- M3: authenticated pairing and outbound transport.
- M4: compatible remote connector and end-to-end validation.
- M5: signed APK, migration/restore, physical-device test and release.
