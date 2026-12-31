# Skyblock Progression mod

A small Fabric mod for **Minecraft 26.2, 26.3 and 26.4** that ticks your steps while you play **Hypixel SkyBlock Ironman**. You see them in the quest book of the [chart mod](chart/README.md), and, if you want, on your chart on [skyblockprogression.com](https://skyblockprogression.com).

**You don't need an account.** Everything is kept on your PC. Signing in on the website is optional and only copies your ticks there.

Fan-made. Not affiliated with Hypixel or Mojang.

## What it does

- Reads what the game already shows you: chat lines like `SKILL LEVEL UP` and `COLLECTION LEVEL UP`, the sidebar, the tab list, and menus **you** open (Skills, Collections, Pets, Accessory Bag, Ender Chest, Backpacks).
- Turns that into step IDs and keeps them on your PC. If you signed in, it sends **only those step IDs** (plus your Minecraft name/ID and the SkyBlock profile ID) to skyblockprogression.com.
- Only works on Ironman profiles, and only ever **adds** ticks.

## What it never does

- No clicking, moving, sending chat or commands, or playing for you.
- Never touches your Minecraft login: your name and ID are read from your player in the world. Never asks for or sees any password; you sign in by clicking **Allow** on the website in your own browser.
- Never sends your chat, inventory or anything else to the website.

## Install (Modrinth App)

1. Make a **Fabric** instance for your Minecraft version (26.2, 26.3 or 26.4: the ones Hypixel SkyBlock lets in).
2. Add **Fabric API** from the Modrinth content browser.
3. Take the zip for your Minecraft version from the Releases page, unpack it, and add the `.jar` files with *Add content → From file*.
4. Join Hypixel SkyBlock and play. That's all.
5. Optional: if you also want the ticks on the website, type `/sbp login` and click **Allow** there.

## Commands

| Command | What it does |
|---|---|
| `/sbp` | Status: profile, steps found, signed in or not |
| `/sbp login` | Optional: copy your ticks to the website, too (sign in with your browser) |
| `/sbp logout` | Sign out on this PC |
| `/sbp debug` | Tell me everything you recognize |
| `/sbp resend` | Send all known steps again |
| `/sbp reset` | Start this profile over: the steps, skills and collections the mod knows, and your ticks in the quest book. It asks first; `/sbp reset undo` brings everything back. The website stays as it is |

## Building

`./gradlew build` (Java 25). For another version than 26.2: `./gradlew build -Pminecraft_version=26.4.1 -Pfabric_api_version=0.170.1+26.4.1`. GitHub Actions builds the `.jar` files for every version Hypixel SkyBlock lets in, and plays the game tests on each of them. How one code base fits all of them: [port/README.md](port/README.md).

The step rules (`src/main/resources/sbp-rules.json`) are made from the website's `tree-data.js` with `node tools/make-rules.js path/to/tree-data.js`.
The tree in the quest book (`chart/src/main/resources/tree.json`) has the same shape as on the website: `python3 tools/tree/export.py path/to/website chart/src/main/resources/tree.json`.

## License

MIT

## Credits

NPC names and positions on the map come from [NotEnoughUpdates-REPO](https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO) (MIT license). All frames, icons, ornaments and maps are drawn for this project.
