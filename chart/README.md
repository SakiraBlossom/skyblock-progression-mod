# Skyblock Progression Chart

The chart from [skyblockprogression.com](https://skyblockprogression.com) as a quest book inside the
game, for **Hypixel SkyBlock Ironman** on Fabric (Minecraft 26.2 and newer).

Fan-made. Not affiliated with Hypixel or Mojang. Mods are used on Hypixel at your own risk.

## What it does

- **J** opens the quest book: your next steps, NPC quests and the whole chart. You can tick steps there.
- **M** opens the map page: our own drawings of the islands with their characters and where you stand.
  You have to open it; nothing of it stays on the screen while you play. In a dungeon the same key
  makes the dungeon map of the GUI mod big.
- It knows what you have done from the Skyblock Progression tracker mod on the same PC and from the
  steps you tick yourself.

Both keys can be changed in Options > Controls.

## Mapping the roads

`/sbpchart map` switches the mapping mode on. Walk the roads of an island like you always do, and the mod writes
them down as a small street map: where roads meet it joins them, and roads it knows are not written twice.
**N** pauses, **U** takes back the last bit, **Delete** takes away the red road you look at (with Shift up to the next
crossings). The files are in `config/skyblock-progression-roads`, one for each island. They hold only where you
walked, and they stay on your computer.

## Helping with the roads (only if you say yes)

When you enter SkyBlock, the mod asks once: "Help us map the roads?" If you say yes, it notes where you walk on the
public islands and sends it to skyblockprogression.com every few minutes, so the trail can learn the roads. It is
anonymous: the name of the island and the points of your way, nothing else. No name, no ID, no account, no chat. Never
your own island, your Garden or dungeons. `/sbpchart roads` opens the question again, to stop or to start.

## What it never does

- It only shows things. It never clicks, moves or sends chat or commands.
- It sends nothing to anyone, except the roads you walk, and those only after you said yes (see above). (Sending your ticks to the website is the tracker mod's job, and only
  after you allowed it there.)
- The map shows fixed places and yourself, never other players, mobs or anything read from the world.

## License

MIT. NPC names and positions come from
[NotEnoughUpdates-REPO](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) (MIT license).
All maps, frames and icons are drawn for this project.
