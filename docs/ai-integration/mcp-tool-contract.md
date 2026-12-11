# Termux MCP tool contract

Status: proposed V1 contract; no remote tool execution is enabled yet.

## Purpose

Expose the user's real Termux workspace to an authorized MCP client through small, auditable tools. This contract is client-neutral: it does not assume ChatGPT, OpenAI API, or any particular model provider.

The MCP server is an interface to Termux, not a replacement shell and not a general-purpose remote administration daemon.

## Tool groups

### Discovery and health

- `termux_status()`: app version, Android API level, Termux environment health, connection state and whether the user has enabled remote access. Never return secrets, environment dumps or full paths outside approved workspaces.
- `termux_capabilities()`: tool names, operation limits, configured workspace IDs and approval requirements.
- `workspaces_list()`: stable workspace IDs, user-defined labels and permitted capability flags. Do not enumerate the entire home directory.

### Workspace files

- `workspace_list(workspace_id, relative_path, limit)`
- `workspace_read(workspace_id, relative_path, max_bytes)`
- `workspace_search(workspace_id, query, relative_path, max_results)`

All paths are relative to a user-selected workspace root. Resolve canonical paths before access; reject absolute paths, traversal, symlink escapes, device files and paths outside the root. Enforce file-size, result-count and output limits. Exclude known secret/config locations by default, including SSH keys, Git credentials, API keys, shell history and app-private credential stores. The user may explicitly add a narrow file exception locally.

### Git inspection

- `git_status(workspace_id)`
- `git_diff(workspace_id, path?, max_bytes)`
- `git_log(workspace_id, limit)`
- `git_branches(workspace_id)`

V1 is read-only for Git. Commit, push, checkout, reset, clean and remote changes are not silently exposed as convenience operations. Each future mutation must be a distinct approval-gated operation with a preview.

### Jobs and command execution

- `job_start(workspace_id, executable_id, arguments, timeout_seconds, output_limit_bytes)`
- `job_status(job_id)`
- `job_output(job_id, cursor, max_bytes)`
- `job_cancel(job_id)`

The executable must resolve through a local allowlist. Arguments are passed as an argument vector, never concatenated into a shell command. Every job is tied to one workspace, has a hard timeout and output cap, and is recorded in the local audit log. Long-running jobs require a visible Android foreground-service notification while active.

For V1, arbitrary shell interpreters (for example, `sh -c`, `bash -c`, `su`, or nested command evaluators) are denied. The first executable allowlist should be deliberately small and expanded only after testing.

### Proposed mutations

- `file_write_proposal(workspace_id, relative_path, content_or_patch, expected_sha256)`
- `operation_approval_status(approval_id)`
- `operation_approve(approval_id)`
- `operation_deny(approval_id)`

A proposal is inert until the user approves it in the Android UI. Approval is one-time, short-lived, bound to the exact operation, workspace, path, content hash and requesting client. Any changed argument invalidates the approval. The approval screen shows the diff and target before confirmation.

Package installation, Git mutation, deletion, network access and privilege changes remain denied in the initial release. They must not be enabled merely by a generic approval flag.

## Authorization and isolation

1. Pairing is initiated and confirmed on the Android device. No remote caller can pair itself.
2. Each client receives a distinct revocable identity; permissions are per client and per workspace.
3. Requests include unique IDs, short expiry, replay protection and bounded payloads.
4. The local policy engine checks every request immediately before access or execution.
5. Disconnect, revoke-client and revoke-all actions are available in the Android UI.
6. No API keys, tunnel runtime keys, Git tokens or SSH credentials are returned by any tool.
7. Tool results are redacted, size-limited and audited. Do not log secret values or raw authorization headers.
8. The phone is the policy authority even when a cloud tunnel or remote model is compromised.

## Transport

- Preferred first local transport: MCP stdio, with JSON-RPC on stdin/stdout and diagnostics only on stderr.
- Secure MCP Tunnel may launch or connect to this local server, but is optional and must be independently verified on Android/Termux.
- If Streamable HTTP is implemented for another client, bind only to loopback, validate Origin, require authentication and keep it disabled by default.
- Never expose an unauthenticated public endpoint or open an inbound port on the phone.

## Failure behavior

Fail closed on unknown tools, malformed input, invalid paths, stale approvals, missing workspace grants, authentication failures, policy errors and unexpected process state. On tunnel loss, cancel or safely mark in-flight operations; never replay a mutation automatically. Keep job status and audit history available locally.

## Acceptance tests

- A paired client can discover tools but an unpaired client cannot.
- Status and capability discovery disclose no secret values.
- Workspace reads cannot escape via ../, absolute paths or symlinks.
- File and output limits are enforced.
- Git inspection is read-only.
- Arbitrary shell strings and denied executables are rejected.
- A proposed write does not change a file before explicit local approval.
- Approval is single-use, expires and cannot be reused with modified content.
- Client revocation takes effect immediately.
- Job timeout, cancellation and output truncation work.
- Disconnect and app restart do not silently resume privileged work.
- All denial and approval decisions are auditable without recording secrets.

## Explicit non-goals

- Remote access to the entire Android filesystem.
- Root or privilege escalation.
- Arbitrary unattended shell execution.
- Reading contacts, messages, photos, browser data or other app-private data.
- Treating the MCP tunnel as a substitute for local authorization.
- Provider-specific tool semantics in the Termux server.
