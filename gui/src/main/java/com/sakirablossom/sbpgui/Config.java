package com.sakirablossom.sbpgui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Settings, saved in config/skyblock-progression-gui.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-gui.json");

	public boolean enabled = true;
	/** Counts up when a default changes. */
	public int version = 0;
	public Skin skin = Skin.WOOD;
	/** List of items you just picked up, under the hotbar. */
	public boolean pickups = true;
	/** In a dungeon run: your team and the run under your bars, and Hypixel's own map above them. */
	public boolean dungeonInfo = true, dungeonMap = true;
	/** A line with the score the run stands at, worked out by Hypixel's rules from what the player list shows. */
	public boolean dungeonScore = true;
	/** A line that says what the run needs next ("Next: clear the blood room"), for people who are new to dungeons. */
	public boolean dungeonTips = true;
	/** The map on a round plate (true) or as the plain square. */
	public boolean roundMap = true;
	/** How big the dungeon map is: 0 small, 1 normal, 2 large, 3 huge. */
	public int plateSize = 1;
	/** How close the round map looks: 0 all rooms found, then 1 close, 2 closer and 3 closest (on those the picture follows you). */
	public int mapNear = 2;
	/** How the rooms and doors of the map are drawn: 0 Stone, 1 Ink (both drawn again by us in more detail), 2 as Hypixel draws them. */
	public int mapLook = 0;
	/**
	 * The finders: a marker over things that are easy to miss. All off until you choose them (Hypixel's rules don't say whether helpers like these are OK).
	 * Puzzles: the next blaze of the Blaze puzzle. Mushrooms: glowing mushrooms. Bugs: invisibugs on Galatea. Plants: lushlilacs and full sea lumies on Galatea.
	 */
	public boolean findPuzzles = false, findMushrooms = false, findBugs = false, findPlants = false;
	/** The finder for the eggs of Hoppity's Hunt. */
	public boolean findEggs = false;
	/** Finders: a marker over the shy animals of Galatea and the Torrhus Canyon. */
	public boolean findCritters = false;
	/** Markers on the creatures of the Mythological Ritual (Cretan Bull, Minotaur, Minos Inquisitor ...). */
	public boolean findMyths = false;
	/** The Bouncy Beach Ball (Year of the Seal): a line for where it flies and a ring where it comes down. */
	public boolean findBall = false;
	/** Dungeon: a marker on screen for every secret of the room you are in, when an add-on knows them. */
	public boolean secretMarkers = true;
	/** Dungeon: a marker over every mob that must be killed (the ones with a star in their name), over the mini-bosses and over bats. */
	public boolean mobMarkers = false;
	/** Dungeon: the mask over the real Livid of Floor V. -1 until you choose: then it goes with the mob markers. */
	public int livid = -1;
	public boolean livid() { return livid < 0 ? mobMarkers : livid > 0; }
	/** Dungeon: a sign on the screen the moment the score gets to 300 (S+). */
	public boolean scoreSign = true;
	/** What shows when a skill, a collection or the SkyBlock level goes up: 0 nothing, 1 a ribbon, 2 the seal, 3 a small sign. */
	public int levelUp = 1;
	/** Dungeon: name tags that dead mobs left hanging in the air are not drawn. */
	public boolean hideDeadTags = true;
	/** Stars and skulls in every room, not only where the next key can be. */
	public boolean mobsEverywhere = false;
	/** In a dungeon: a marker over every door that is still locked. */
	public boolean doorMarkers = false;
	/** Finders: ender nodes in The End and the corpses of the Glacite Mineshafts. */
	public boolean findMining = false;
	/** The finders' markers can be seen from anywhere, also through walls. Off: a marker behind a wall is hidden, like the thing itself. */
	public boolean findEverywhere = true;
	/** A marker that is far away gets a tall beam of light, so its place shows from a distance. */
	public boolean markerBeams = true;
	/** How the finders' markers look: 0 a pin (dark plate with an arrow), 1 the picture alone with a small arrow. */
	public int findLook = 0;
	/** What the items of some finders look like in the game (which item, which look), as the game last showed them. Filled in by the mod. */
	public java.util.Map<String, String> findItems = new java.util.HashMap<>();
	/** The round map turns so that the way you look is up. */
	public boolean mapTurn = true;
	/** Notes for the three experiments of the Experimentation Table. Off until you switch it on. */
	public boolean experiments = false;
	/** Hypixel's own list at the right edge. Its place, coins and objective are in our box. */
	public boolean sidebar = false;
	/** How the step you follow shows while you play. */
	public enum Quest {
		BOX("Box"), BAR("Bar"), OFF("Off");
		public final String label;
		Quest(String label) { this.label = label; }
		public Quest next() { return values()[(ordinal() + 1) % values().length]; }
	}
	public Quest quest = Quest.BOX;
	/** Show your character in the inventory. */
	public boolean character = false;
	public Bars.Style style = Bars.Style.FRAMED;
	public Bars.Length length = Bars.Length.NORMAL;
	/** The recipe window beside the crafting grid, and the pale recipe in the grid. */
	public boolean recipes = true;
	/** "Select an option: [...]" of the characters in the middle of the screen instead of the chat. */
	public boolean npcTalk = true;
	/** A slim bar for defense under your health. */
	public boolean defenseBar = true;
	/** The world behind an open inventory or menu is blurred a little, like behind the pause menu. */
	public boolean menuBlur = true;
	/** The pause screen on SkyBlock as signs that hang from chains. false: the game's own look. */
	public boolean pauseSigns = true;
	/** Storage and Sack of Sacks: all pages in one window instead of page by page. */
	public boolean storeWindow = true;
	/** The signs of the pause screen sway a little, as if a soft wind blew. */
	public boolean pauseWind = true;
	/** false: the health and mana numbers only show while you point at a bar with a menu open. */
	public boolean numbers = true;
	/** Health (in %) where the slow change to the low health look begins. */
	public int fadeStart = 75;
	/** true: keep the best look ever reached. false: follow the maximum health of right now. */
	public boolean keepBestLook = true;
	public int bestMaxHealth = 0;
	public int bestMaxMana = 0;
	/** Best rank reached on the chart (0 = Novice ... 9 = Superior); unlocks themes. */
	public int bestRank = 0;

	public static Config load() {
		try {
			if (Files.exists(FILE)) {
				Config c = GSON.fromJson(Files.readString(FILE), Config.class);
				if (c != null) {
					if (c.style == null) c.style = Bars.Style.FRAMED;   // also for settings from older versions
					if (c.skin == null) c.skin = Skin.WOOD;
					if (c.version < 1 && c.skin == Skin.BLOSSOM) c.skin = Skin.WOOD;      // Blossom was the default before Wood
					if (c.version < 1) { c.version = 1; c.save(); }
					if (c.quest == null) c.quest = Quest.BOX;
					if (c.length == null) c.length = Bars.Length.NORMAL;
					c.fadeStart = Math.clamp(c.fadeStart, 10, 90);
					c.levelUp = Math.clamp(c.levelUp, 0, 3);
					if (c.skin.rank > c.bestRank) c.skin = Skin.WOOD;
					return c;
				}
			}
		} catch (Exception e) { GuiMod.LOG.warn("Couldn't read the settings, using the defaults", e); }
		Config fresh = new Config();
		fresh.version = 1;
		return fresh;
	}

	public void save() {
		try { Files.writeString(FILE, GSON.toJson(this)); }
		catch (Exception e) { GuiMod.LOG.warn("Couldn't save the settings", e); }
	}
}
