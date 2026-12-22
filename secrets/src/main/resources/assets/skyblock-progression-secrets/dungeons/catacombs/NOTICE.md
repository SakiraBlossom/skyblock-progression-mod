# Where these files come from

The room files in this folder (`*.skeleton` and `*.json`) are copied unchanged from
[Skyblocker](https://github.com/SkyblockerMod/Skyblocker) (commit a82a6ab, folder
`src/main/resources/assets/skyblocker/dungeons/catacombs`), which is licensed under the LGPL-3.0.
Many of them are derived from the [Dungeon Rooms Mod](https://github.com/Quantizr/DungeonRoomsMod),
Copyright 2021 Quantizr(_risk), licensed under the GPL-3.0. See `attribution.md` (from Skyblocker).

`index.txt` is a plain list of the file names and was added for this mod.

For three dungeon puzzles (Quiz, Ice Path, Water Board) this mod also uses facts from Skyblocker
(its classes `Trivia`, `IcePath`, `Waterboard` and `WaterboardOneFlow`): where the answers, the board
and the levers are inside their rooms, which answers of the quiz are right, and how the four boards
of the Water Board are told apart. The file `../watertimes.json` (the moments at which to pull each
lever of the Water Board) is copied unchanged from Skyblocker
(`src/main/resources/assets/skyblocker/dungeons/watertimes.json`), LGPL-3.0.
The code that uses these facts (`Puzzles.java`) was written for this mod.

The numbers of fairy souls for the quiz (how many there are in total and on each island) are counted from
`constants/fairy_souls.json` of the NotEnoughUpdates data repository
(https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO, MIT License, Copyright (c) 2020 Moulberry),
as it was in December 2026. Only the numbers are used; the file itself is not included.

Because of these licenses, this whole add-on mod is licensed under the GNU General Public License,
version 3. The full text is in the file `LICENSE_skyblock-progression-secrets` in the .jar and in
`secrets/LICENSE` in the source: https://github.com/SakiraBlossom/skyblock-progression-mod
