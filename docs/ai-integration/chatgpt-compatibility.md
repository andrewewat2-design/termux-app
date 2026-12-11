# ChatGPT and MCP connection compatibility

Status: research note, 2026-12-11.

## The important distinction

A Termux APK can contain an AI agent and expose a local or remote protocol. That does not automatically make the APK a ChatGPT plugin. ChatGPT must separately be able to connect to the MCP server, and the phone-side agent must have a secure path to that server.

## Current ChatGPT custom MCP constraints

OpenAI's current ChatGPT Help Center documentation states that custom MCP server connections and full MCP support are available for ChatGPT Business and Enterprise/Edu workspaces on ChatGPT web. Custom MCP connections are not documented as available for Free accounts, and the Help Center says custom MCP connections cannot be configured from ChatGPT mobile.

Sources:
- https://help.openai.com/en/articles/12584461-connecting-custom-mcp-servers-in-chatgpt
- https://developers.openai.com/api/docs/guides/custom-mcp-server

The OpenAI API also supports remote MCP servers and Secure MCP Tunnel for supported API workflows:
- https://developers.openai.com/api/docs/guides/tools-connectors-mcp
- https://developers.openai.com/api/docs/guides/secure-mcp-tunnels

API support is not the same thing as adding a custom app to a personal ChatGPT account. An API-based client would require its own API access, billing and application integration.

## Product requirement

Keep the Termux-side protocol standards-based and client-neutral. Do not hard-code the app around a single ChatGPT account feature.

Keep the Termux MCP server independent from the tunnel implementation. The preferred first protocol is MCP stdio, with diagnostics on stderr only; a tunnel runtime can launch the local MCP process when its Android runtime is supported. Do not ship tunnel credentials inside the APK.\n\nSupported paths should be kept distinct:
1. ChatGPT custom MCP app, only when the user's ChatGPT workspace/account supports custom MCP and configuration is done on web.
2. OpenAI API application using the Responses API MCP integration, requiring separate API credentials and billing.
3. Another MCP-compatible client, with its own authentication and security review.

The Android app must work as a useful local AI Workspace even when none of these remote paths is available.

## No false promise

Do not claim that installing the APK will connect ChatGPT automatically. Do not ask the user to expose an unauthenticated public MCP endpoint. Do not put OpenAI API keys in the APK, GitHub repository, Termux shell history or logs. The phone-side policy engine remains authoritative regardless of which client is used.
