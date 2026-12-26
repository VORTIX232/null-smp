# Migration from v2.8

The inspected v2.8 archive contains `index.js`, `config.json`, `package.json`, and `README.txt`. It declares Node.js >=22 and depends on Mineflayer, mineflayer-pathfinder, and minecraft-data. It configures Minecraft 1.20.6 but does not identify the server implementation.

The old runtime uses `mineflayer.createBot()` and maintains client connections. A Paper plugin is loaded by the server JVM and cannot execute that Node.js code directly. Consequently this rewrite keeps the project identity and the group-management idea, but replaces the runtime with Paper API entities. Commands are namespaced under `/nullnpc` to avoid pretending every old Mineflayer command has an equivalent server-side operation.

Old functions with no safe/meaningful ArmorStand equivalent (chat, inventory drops, combat, real player clones, player pathfinder behavior) are deliberately not ported.
