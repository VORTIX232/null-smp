# Project Null SMP — Server NPC Manager

**Version:** 1.0.0  
**Target:** Paper 1.20.6 · Java 21  
**Plugin name:** `ProjectNullSMP`

This is a server-side rewrite of the earlier Node.js/Mineflayer project. The previous project connected external Minecraft client accounts. This edition creates lightweight, server-side **ArmorStand NPC markers** instead. They are visible training/group markers, not real player entities and do not have player skins, inventories, chat, or combat AI.

## Requirements

- Paper server 1.20.6 (Spigot-compatible API may work, but Paper is the declared target).
- Java 21 on the server.
- Gradle 8.x to build from source.

The earlier ZIP did not specify Paper/Spigot or a Java version. Paper 1.20.6 + Java 21 is therefore an explicit build target, not a claim about the user's host.

## Build

From the project root, run:

```bash
gradle build
```

The plugin JAR will be created in `build/libs/ProjectNullSMP-1.0.0.jar`. Upload that JAR to the server's `plugins` folder and restart Paper.

## Commands

All management commands require `projectnull.admin` (default: operators).

| Command | Purpose |
|---|---|
| `/nullnpc help` | Show help |
| `/nullnpc list` | Show groups and NPC counts |
| `/nullnpc create <group> <name>` | Create an NPC at your location |
| `/nullnpc follow <group> <online-player>` | Move the group's NPCs into a small ring around a player |
| `/nullnpc stop <group\|all>` | Stop group movement immediately |
| `/nullnpc delete <group>` | Remove one group and its NPCs |
| `/nullnpc clear` | Emergency stop and remove all Project Null NPCs |
| `/nullnpc reload` | Reload `config.yml` |

Alias: `/pnpc`.

`projectnull.use` is available for basic use/status permission (default: everyone); `/nullnpc list` does not require admin.

## Configuration

`plugins/ProjectNullSMP/config.yml`:

- `settings.max-npcs`: global cap (default 20).
- `settings.follow-range`: maximum distance at which a group follows (default 12 blocks). NPCs do not chase across worlds or from farther away.
- `settings.follow-speed`: per-update movement step, clamped to a safe range.
- `settings.update-period-ticks`: update interval (default 10 ticks).
- `settings.remove-leftovers-on-start`: remove tagged NPCs left from a previous abnormal stop.
- `settings.remove-on-disable`: remove NPCs when the plugin disables/reloads.
- `settings.name-visible`: show NPC names.

## Safety and lifecycle

- No real client connections, mass joins, player impersonation, automatic attacks, or PvP behavior.
- NPC count is capped before creation.
- Movement is limited to a short range, same world, and passable blocks.
- `/nullnpc clear` is the immediate stop-and-remove command.
- NPCs are tagged with plugin-owned persistent data. Startup cleanup removes leftovers after crashes; normal disable cleanup removes them on reload/shutdown.
- Groups are in memory only and intentionally do not persist across restarts.
- Logs contain only lifecycle/count information; no player chat or personal data is collected.

## Current limitations

These are ArmorStand-based markers, not Citizens player NPCs. They cannot use player skins, hold/use items, chat, or fight. Follow movement is intentionally simple and not a full pathfinder; blocked terrain can prevent movement. A full Citizens integration should only be added after confirming the exact server build and Citizens version.

## Manual test checklist

1. Start a Paper 1.20.6 test server on Java 21 and confirm `ProjectNullSMP` enables without errors.
2. As a non-operator, try `create`, `follow`, `delete`, and `clear`; each must be denied.
3. As an operator, create NPCs in two groups and verify `/nullnpc list` counts them.
4. Set `max-npcs: 2`; verify a third creation is refused.
5. Follow a nearby online player, then run `/nullnpc stop all`; verify movement stops.
6. Run `/nullnpc delete <group>` and `/nullnpc clear`; verify the corresponding NPCs disappear.
7. Restart the server and verify no Project Null NPCs remain.
8. Temporarily set `remove-on-disable: false`, stop the plugin/server, then verify `remove-leftovers-on-start: true` cleans tagged leftovers on next startup.

## Migration note

The source project was Node.js 22 + Mineflayer 4.30.0 with pathfinder and Minecraft 1.20.6 configured. It had no `plugin.yml`, Java source, Maven/Gradle build, or Paper API dependency. Its client-bot code cannot run inside a Paper plugin. This project preserves the management concept and safe group controls, but reimplements them using the server API. The original Node.js ZIP is not embedded into this plugin package.
