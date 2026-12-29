package com.sakirablossom.sbpqol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** What is switched on, kept in config/skyblock-progression-qol.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("skyblock-progression-qol.json");

	/** The zoom key works. */
	public boolean zoom = true;
	/** How many times closer things look when the zoom key goes down. The mouse wheel changes it while the key is held. */
	public double zoomTimes = 4;
	/** The next zoom starts where the mouse wheel left the last one. Off: every zoom starts at zoomTimes. */
	public boolean zoomKeeps = true;
	/** The cursor stays in its place when one menu closes and the next one opens. */
	public boolean cursor = true;
	/** The mouse wheel on an accessory in your inventory opens the accessory bag (see Accessory). */
	public boolean accessoryClick = true;
	/** The buttons over the chat box that pick where you talk. */
	public boolean chatButtons = true;
	/** The "Show" button beside them: only one chat's lines stay on screen while it is on. */
	public boolean chatView = true;
	/** A small number on the slot of everything that has a level in its name. */
	public boolean slotLevels = true;
	/** Item locks: the lock key in menus, the padlock, and the clicks a lock stops. */
	public boolean locks = true;
	/** More lines under an item's text: its Bazaar and NPC price (read from Hypixel's public lists), and the date it was made. */
	public boolean prices = true, obtained = true;
	/** What a dungeon reward chest is worth minus what it costs: in its menu, and over the chest once you looked inside. */
	public boolean chestProfit = true;
	/** What is locked (see Locks.keyOf). */
	public java.util.Set<String> locked = new java.util.LinkedHashSet<>();
	/** Says which item Fetchur's riddle of the day means. A helper, so off until you switch it on. */
	public boolean fetchur = false;
	/** The one line that says where the settings are has been shown. */
	public boolean greeted = false;
	/** The wiki key in menus. */
	public boolean wiki = true;
	/** Pins for places written in the chat ("x: 1, y: 2, z: 3"), and the key that writes yours. */
	public boolean spots = true;
	/** A line with the way you look (yaw and pitch), for farming. */
	public boolean noteAngles = false;
	/** Full brightness: dark places are lit as with Night Vision. */
	public boolean bright = false;
	/** How many lines the chat keeps (the game's own number is 100), and whether a line that repeats the one before it is folded into it. */
	public int chatLines = 1000;
	public boolean chatFold = true;
	/** The small list at the left edge: commissions, the slayer quest, the fishing line. */
	public boolean noteCommissions = true, noteSlayer = true, noteFishing = true;
	/** Events of the SkyBlock calendar on the list: 0 none, 1 the yearly ones when they are near or running, 2 all of them all the time (the hourly ones too). */
	public int noteEvents = 1;
	/** A line with the SkyBlock date and time of day (counted from the clock). */
	public boolean noteClock = false;
	/** Where the list sits: 0 the free side (right with the GUI mod, top left without), 1 top left, 2 right. */
	public int notePlace = 0;
	/** Your own short commands and command keys. */
	public boolean shortcuts = true;
	/** What you type (shortFrom) and what goes out in its place (shortTo), pair by pair. */
	public String[] shortFrom = {"/dh", "/gd", "/fg", "", "", ""}, shortTo = {"/warp dungeon_hub", "/warp garden", "/warp forge", "", "", ""};
	/** The command of each command key. The keys themselves are bound in Options > Controls. */
	public String[] keyCommand = {"/pets", "/wardrobe", "/storage", "/equipment"};

	private static String[] sized(String[] a, int n) {
		String[] out = new String[n];
		for (int i = 0; i < n; i++) out[i] = a != null && i < a.length && a[i] != null ? a[i] : "";
		return out;
	}
	/** Chat tidy-up: for each kind of line, whether it is hidden. A kind that is not in here follows its own default. */
	public java.util.Map<String, Boolean> tidy = new java.util.HashMap<>();

	static Config load() {
		try {
			if (Files.exists(FILE)) { Config c = GSON.fromJson(Files.readString(FILE), Config.class); if (c != null) { c.zoomTimes = Math.clamp(c.zoomTimes, Zoom.LEAST, Zoom.MOST); if (c.tidy == null) c.tidy = new java.util.HashMap<>(); if (c.locked == null) c.locked = new java.util.LinkedHashSet<>();
				c.shortFrom = sized(c.shortFrom, Shortcuts.COMMANDS); c.shortTo = sized(c.shortTo, Shortcuts.COMMANDS); c.keyCommand = sized(c.keyCommand, Shortcuts.KEYS); return c; } }
		} catch (Exception e) { QolMod.LOG.warn("Could not read {}: {}", FILE, e.toString()); }
		return new Config();
	}

	void save() {
		try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, GSON.toJson(this)); }
		catch (Exception e) { QolMod.LOG.warn("Could not write {}: {}", FILE, e.toString()); }
	}
}
