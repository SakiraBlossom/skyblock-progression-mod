# Skyblock Progression Optimizations

Speed-ups for busy places and dungeons, and a sign that says who lags, on **Hypixel SkyBlock** (Fabric, Minecraft 26.2 and newer), made to
sit next to the well-known speed mods, not to replace them.

Type `/sbpopt` in the game for the settings.

Fan-made. Not affiliated with Hypixel or Mojang. Mods are used on Hypixel at your own risk.

## What is in it

| Part | What it does | At the start |
|---|---|---|
| Crowd limit | In SkyBlock only the nearest 30 real players are drawn. NPCs are never hidden. | on |
| Particle limit | When very many particles appear in the same moment, the far ones are left out. | on (Normal) |
| Others' fishing lines | The fishing lines and bobbers of other players are not drawn. | off |
| Dungeon boost | Only in dungeons. **Normal**: mobs that are already dying, falling blocks and arrows stuck in walls are not drawn. **Heavy**: also no damage numbers, no far-away heads and fewer particles. | Normal |
| Lag sign | A small sign that says who lags while it happens: Hypixel, your connection or your PC. | on |
| Lag summary | One line in your own chat after a dungeon run: how many seconds were lost, and to whom. | on |

A lagging server cannot be fixed from your side by any mod. That is what the sign is for: it tells you
whether there is something you can do. It only listens to when things arrive; it never sends anything,
not even a ping.

`/sbpopt check` writes down what your game is busy with (`logs/skyblock-progression-lag.txt`). Type it
once to begin and once more to end. The file stays on your computer.

Nothing is hidden that you could not also lose by standing further away: only what your own computer
draws changes. Nothing is sent, clicked or automated.

## The pack

`Skyblock-Progression-26.2.mrpack` (built with every version) holds all Skyblock Progression mods and
the speed mods they were tested with: Sodium, Lithium, FerriteCore, ImmediatelyFast, Entity Culling,
BadOptimizations, Sodium Extra, Reese's Sodium Options and Mod Menu. Those mods belong to their own authors and are
downloaded from Modrinth when you import the pack. `PACK.txt` next to it lists the exact versions.

## License

MIT.
