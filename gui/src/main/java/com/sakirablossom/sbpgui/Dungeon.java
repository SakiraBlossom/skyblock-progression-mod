package com.sakirablossom.sbpgui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The dungeon corner under your bars: Hypixel's own map of the run, your team (alive or dead) and how the run is going.
 * Everything here is what Hypixel shows you anyway: the map item in your last hotbar slot, the sidebar and the player list.
 * Nothing is looked up in the world, and nothing is shown that those three don't say.
 */
public final class Dungeon {
	private static final Pattern MATE = Pattern.compile("^\\[\\d+] (?:\\[[^\\]]+] )?(\\w{2,16})\\b.*\\((\\w+)(?: ([IVXLCDM0-9]+))?\\)$");
	private static final Pattern SIDE = Pattern.compile("^\\[(\\w)] (\\w{2,16}) (?:([\\d,.]+[kKmM]?) ?\\u2764|(DEAD))");
	private static final Pattern PUZZLE = Pattern.compile("^(.+?): \\[(.)](?: .*)?$");
	private static final Pattern GHOST = Pattern.compile("^\\u2620 (\\w{2,16}) .*became a ghost"), REVIVED = Pattern.compile("^\\u2763 (\\w{2,16}) was revived");
	/** The lines about the room you are in: an add-on's own, and its hints for the room's puzzle while the puzzle helpers are on. */
	private static List<Object[]> roomLines() {
		List<Object[]> lines = Extras.lines(), hints = Finders.hintLines();
		if (hints.isEmpty()) return lines;
		List<Object[]> all = new ArrayList<>(lines);
		all.addAll(hints);
		return all;
	}

	private static final Map<String, Integer> KINDS = Map.of("Healer", 0xD98BFF, "Mage", 0x6FD8F2, "Berserk", 0xFF9A4D, "Archer", 0xF2C94E, "Tank", 0x6FD070);
	private static final Map<String, String> LETTERS = Map.of("H", "Healer", "M", "Mage", "B", "Berserk", "A", "Archer", "T", "Tank");

	record Mate(String name, String kind, boolean dead, String health) {}
	private static List<Mate> team = List.of();
	private static List<String[]> puzzles = List.of();
	private static String time = "", cleared = "", secrets = "", crypts = "", deaths = "", me = "";
	/** For the score: the floor ("F3"), the rooms done, the secrets in percent, and what chat said about the Watcher and the mimic. */
	private static String floor = "";
	private static int roomsDone;
	private static double secretsPart;
	private static boolean watcherDone, mimicDead, bossBegun;
	private static final Pattern TOLD = Pattern.compile("^(?:Party > )?(?:\\[[^\\]]+\\] )?\\w{2,16}: .*(Mimic|Prince|Bat) (?:[Kk]illed|[Dd]ead)!?$");
	private static final Pattern LIVID_DEAD = Pattern.compile("^\\[BOSS\\] \\w+ Livid: Impossible!");
	private static final Pattern BOSS_TALKS = Pattern.compile("^\\[BOSS\\] (?:Bonzo|Scarf|The Professor|Thorn|Livid|Sadan|Maxor): ");

	/**
	 * Only looks: on the floors with a mimic (6 and 7), a baby zombie without any armor that dies near you is the mimic. Hypixel gives two
	 * points for it and says so nowhere, so the score line has to see it for itself (or hear of it from a teammate's mod in party chat).
	 */
	static void watch(Minecraft mc) {
		if (mimicDead || mc.level == null || !floor.matches("[FM][67]")) return;
		for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof net.minecraft.world.entity.monster.zombie.Zombie z) || !z.isBaby() || !z.isDeadOrDying()) continue;
			boolean bare = true;
			for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.values()) if (slot.isArmor() && !z.getItemBySlot(slot).isEmpty()) bare = false;
			if (bare) { mimicDead = true; return; }
		}
	}
	private static final Pattern BRACKETS = Pattern.compile("\\((\\d{1,3})\\)");
	private static final Pattern FLOOR = Pattern.compile("The Catacombs \\(([EFM]\\d?)\\)");

	private static boolean reachedS, reachedSPlus;
	private static long reachedAt;

	/**
	 * One short line with what the run needs next, for people who are new to dungeons. It is put together from what Hypixel has
	 * already told your team in the chat (a key was picked up, the blood door is open, the Watcher is done) and the score line.
	 */
	static String next() {
		if (time.isEmpty() || bossBegun) return "";
		if (!bloodOpen) {
			if (bloodKey) return "Next: open the blood door";
			if (witherKey) return "Next: open a wither door";
			return "Next: find the key for the next door";
		}
		if (!watcherDone) return "Next: clear the blood room";
		int sc = score();
		return sc >= 270 ? "Next: the boss" : "Next: secrets and puzzles, then the boss";
	}
	public static String testNext() { return next(); }

	/**
	 * The first time in a run that the score gets to S (270) and to S+ (300): a ring, and the score line blinks for a moment, so
	 * you know when the run is good enough to go to the boss. Says which was reached just now ("S", "S+"), or nothing.
	 */
	static String reach(int score) {
		String what = "";
		if (score >= 300 && !reachedSPlus) { reachedSPlus = reachedS = true; what = "S+"; }
		else if (score >= 270 && !reachedS) { reachedS = true; what = "S"; }
		if (!what.isEmpty()) {
			reachedAt = System.currentTimeMillis();
			if (what.equals("S+") && GuiMod.config().scoreSign) LevelUp.rank();
			Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, what.equals("S+") ? 1.3f : 1f));
		}
		return what;
	}
	/** Only for the tests: a new run, and what reaching these scores one after the other does. */
	public static String testReach(int... scores) {
		reachedS = reachedSPlus = false;
		StringBuilder b = new StringBuilder();
		for (int s : scores) b.append(s).append(':').append(reach(s)).append(' ');
		reachedS = reachedSPlus = false; reachedAt = 0;
		return b.toString().trim();
	}

	/** /sbpgui dungeon: what the mod has read of the run, on your own screen. Handy when a line of the dungeon corner does not show. */
	static List<String> status() {
		if (time.isEmpty() && team.isEmpty() && floor.isEmpty()) return List.of("\u00A7d[GUI] \u00A7fNo dungeon run is read right now (the board at the side shows no run).");
		int solved = 0, shutWither = 0, shutBlood = 0;
		for (String[] p : puzzles) if (p[1].equals("\u2714")) solved++;
		for (Door d : shutDoors) if (d.blood()) shutBlood++; else shutWither++;
		int sc = score();
		String missing = scoreMissing(), next = next();
		return List.of(
			"\u00A7d[GUI] \u00A7fFloor " + (floor.isEmpty() ? "?" : floor) + ", time " + (time.isEmpty() ? "?" : time) + ", cleared " + (cleared.isEmpty() ? "?" : cleared) + ", rooms done " + roomsDone + ", secrets " + (secrets.isEmpty() ? "?" : secrets) + ", crypts " + (crypts.isEmpty() ? "?" : crypts) + ", deaths " + (deaths.isEmpty() ? "0" : deaths) + ", puzzles " + puzzles.size() + " (" + solved + " solved), team " + team.size() + ".",
			"\u00A7d[GUI] \u00A7f" + (sc < 0 ? "No score yet (it needs the floor, the cleared percent and the rooms done)." : "Score about " + sc + " (" + Score.grade(sc) + ").") + (missing.isEmpty() ? "" : " For more points: " + missing + ".") + (next.isEmpty() ? "" : " " + next + "."),
			"\u00A7d[GUI] \u00A7fShut doors seen: " + shutWither + " wither, " + shutBlood + " blood. Wither key: " + (witherKey ? "yes" : "no") + ", blood key: " + (bloodKey ? "yes" : "no") + ", blood door open: " + (bloodOpen ? "yes" : "no") + ", Watcher done: " + (watcherDone ? "yes" : "no") + ", boss begun: " + (bossBegun ? "yes" : "no") + ", mimic: " + (mimicDead ? "dead" : "not seen") + ", map: " + (drawn ? "found" : "not found") + ".");
	}
	public static String testStatus() { return String.join(" / ", status()).replaceAll("\u00A7.", ""); }

	/** What still costs points in this run ("secrets 23/50%, 2 puzzles, crypts 3/5"), or nothing. */
	static String scoreMissing() {
		try {
			int cr = crypts.isEmpty() ? 0 : Integer.parseInt(crypts.replaceAll("[^0-9]", "")), open = 0;
			for (String[] p : puzzles) if (!p[1].equals("\u2714")) open++;
			return Score.missing(floor, secretsPart, cr, open, Score.seconds(time));
		} catch (NumberFormatException e) { return ""; }
	}

	/** The score the run stands at right now by Hypixel's rules, or -1 while it cannot be told. */
	static int score() {
		try {
			int pct = cleared.isEmpty() ? 0 : Integer.parseInt(cleared.replaceAll("[^0-9]", ""));
			int cr = crypts.isEmpty() ? 0 : Integer.parseInt(crypts.replaceAll("[^0-9]", "")), dd = deaths.isEmpty() ? 0 : Integer.parseInt(deaths.replaceAll("[^0-9]", ""));
			int open = 0;
			for (String[] p : puzzles) if (!p[1].equals("\u2714")) open++;
			// the blood room and the boss are sure to come. Hypixel counts a room a few seconds after it is done: until its number went up, it is still to come
			boolean blood = watcherDone && (roomsDone > bloodRooms || System.currentTimeMillis() - bloodAt > 5500), boss = floor.equals("E") || bossBegun && (roomsDone > bossRooms || System.currentTimeMillis() - bossAt > 5500);
			return Score.total(floor, Score.seconds(time), pct, roomsDone, (blood ? 0 : 1) + (boss ? 0 : 1), secretsPart, cr, Math.max(dd, died), open, extra());
		} catch (NumberFormatException e) { return -1; }
	}
	/** Points on top of the crypts. The mimic of Floor VI and VII: 2, and it must be dead when all secrets are found, because one is inside of it. A prince and a bat with their attributes: 1 each. Paul as mayor: 10. */
	private static int extra() { return (floor.matches("[FM][67]") && (mimicDead || secretsPart >= 100) ? 2 : 0) + (princeDead ? 1 : 0) + (batDead ? 1 : 0) + (Mayor.ezpz() ? 10 : 0); }
	private static boolean princeDead, batDead;
	/** How many deaths the chat told of: the player list says it later. */
	private static int died;
	/** When the Watcher was done and when the boss began, and how many rooms Hypixel counted at that moment. */
	private static long bloodAt, bossAt;
	private static int bloodRooms, bossRooms;
	/** Hypixel's own score so far: the number in brackets after "Cleared: 62%". It knows nothing of the rooms that are still sure to come. */
	private static int official = -1;
	/** A new run. */
	private static void fresh() { bloodOpen = witherKey = bloodKey = watcherDone = mimicDead = princeDead = batDead = bossBegun = reachedS = reachedSPlus = false; died = bloodRooms = bossRooms = 0; bloodAt = bossAt = steady = 0; official = -1; scoreNoted = ""; }
	private static long steady, scoreAt;
	private static String scoreNoted = "";
	/** 270 and 300 only count when they are still there a second later: the numbers of the player list and of the board do not change in the same moment. */
	private static void reachSteady(int score) {
		long now = System.currentTimeMillis();
		if (score < (reachedS ? 300 : 270)) { steady = 0; return; }
		if (steady == 0) steady = now;
		if (now - steady > 1000 && !reach(score).isEmpty()) { steady = 0; noteScore("reached"); }
	}
	/** One line in the game's log with everything the score was made of, so a wrong one can be explained. */
	private static void noteScore(String why) {
		if (GuiMod.pretend || floor.isEmpty()) return;
		String what = "score about " + score() + ", Hypixel so far " + official + ", floor " + floor + ", time " + time + ", cleared " + cleared + ", rooms " + roomsDone + ", secrets " + secrets + ", crypts " + crypts + ", deaths " + deaths + "/" + died + ", puzzles " + puzzles.stream().map(p -> p[1]).toList()
			+ (mimicDead ? ", mimic" : "") + (princeDead ? ", prince" : "") + (batDead ? ", bat" : "") + (Mayor.ezpz() ? ", Paul" : "") + (watcherDone ? ", blood done" : "") + (bossBegun ? ", at the boss" : "");
		if (what.equals(scoreNoted)) return;
		scoreNoted = what;
		GuiMod.LOG.info("[Skyblock Progression GUI] {}: {}", why, what);
	}
	private static final Map<String, Long> GHOSTS = new HashMap<>();
	/** Set by the automatic tests, so the made-up run stays. */
	private static boolean frozen = false;

	private Dungeon() {}

	private static String clean(String s) { return s.replaceAll("\u00A7.", "").replaceAll("[\\uD800-\\uDFFF\\u200B-\\u200F\\uFE0F]", "").trim(); }
	private static String after(String s) { return s.substring(s.indexOf(':') + 1).trim(); }

	static void read(Minecraft mc) {
		if (mc.getConnection() == null || mc.player == null) return;
		gone = 0;
		if (run == null) run = mc.level;
		MapItemSavedData d = data(mc);
		if (d != null) { paint(d); anchor(mc, d); doors(mc, d); note(mc, d); }
		if (frozen) return;
		List<PlayerInfo> all = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
		all.sort(Comparator.comparing((PlayerInfo p) -> p.getTeam() == null ? "" : p.getTeam().getName()).thenComparing(p -> p.getProfile().name(), String.CASE_INSENSITIVE_ORDER));      // the order you see them in
		List<String> tab = new ArrayList<>();
		for (PlayerInfo p : all) if (p.getTabListDisplayName() != null) tab.add(p.getTabListDisplayName().getString());
		feed(tab, Side.lines(mc), mc.player.getGameProfile().name());
	}

	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII"}, BOSSES = {"", "Bonzo", "Scarf", "The Professor", "Thorn", "Livid", "Sadan", "The Wither Lords"};
	/** The floor in words, with the boss who waits at its end: "Floor I: Bonzo". */
	static String floorName() {
		if (floor.isEmpty()) return "";
		if (floor.startsWith("E")) return "Entrance: The Watcher";
		int n = floor.length() > 1 && Character.isDigit(floor.charAt(1)) ? floor.charAt(1) - '0' : 0;
		return n < 1 || n > 7 ? "" : (floor.charAt(0) == 'M' ? "Master Floor " : "Floor ") + ROMAN[n] + ": " + BOSSES[n];
	}
	public static String testFloor() { return floorName(); }
	/** The floor's boss has spoken: you are in the boss room. */
	static boolean atBoss() { return bossBegun; }
	/** The squares of the map's grid whose rooms are cleared, and those whose rooms can drop the key your team needs next (see KeyRooms). */
	private static java.util.Set<Integer> clearedCells = java.util.Set.of(), keyCells = java.util.Set.of();
	private static boolean in(java.util.Set<Integer> cells, double x, double z) {
		if (cells.isEmpty() || !exact()) return false;
		int pitch = roomPx + 4, i = Math.floorDiv(originX - phaseX, pitch) + Math.floorDiv((int) Math.floor(x + 8.5), 32), j = Math.floorDiv(originY - phaseY, pitch) + Math.floorDiv((int) Math.floor(z + 8.5), 32);
		return i >= 0 && j >= 0 && cells.contains(KeyRooms.cell(i, j));
	}
	/** Hypixel's map shows a check mark on the room at this place: every mob in it is dead. */
	static boolean clearedAt(double x, double z) { return in(clearedCells, x, z); }
	/** The room at this place can drop the key for the next locked door. */
	static boolean keyRoomAt(double x, double z) { return in(keyCells, x, z); }
	/** For /sbpgui finders. */
	static String keyStatus() {
		return !exact() ? "the map is not read yet, so no room is known to hold a key" : bloodOpen ? "all doors are open, no key is needed" : witherKey || bloodKey ? "your team has the key already" : keyCells.isEmpty() ? "no room on the map can hold the next key" : "the key is in one of the rooms with " + keyCells.size() + " squares on the map";
	}
	/** "F5" on Floor V, "M5" on its master floor, "E" in the entrance. */
	static String floorCode() { return floor; }
	/** The list beside the screen does not name the dungeon: Hypixel sometimes rebuilds it, so only five seconds without it, or another world, mean that you left. */
	static void away(Minecraft mc) { if (!frozen && mc.level == run && ++gone < 10) return; leave(); }
	private static int gone;
	static void leave() { if (frozen) return; team = List.of(); puzzles = List.of(); time = cleared = secrets = crypts = deaths = floor = ""; roomsDone = 0; secretsPart = 0; fresh(); GHOSTS.clear(); last = null; run = null; unanchor(); run = null; }

	/** Only read, never changed: someone died or is back. The player list says the same a few seconds later. */
	public static void chat(String text) {
		String s = clean(text);
		Matcher m;
		if (s.equals("The BLOOD DOOR has been opened!")) { bloodOpen = true; bloodKey = false; }
		else if (s.startsWith("[BOSS] The Watcher: You have proven yourself")) { if (!watcherDone) { bloodAt = System.currentTimeMillis(); bloodRooms = roomsDone; } watcherDone = true; }      // the blood room is done
		else if (LIVID_DEAD.matcher(s).find()) GuiMod.LOG.info("[Skyblock Progression GUI] Livid is dead: floor {}, boss {}, {}", floor, bossBegun, Livid.status());
		else if (BOSS_TALKS.matcher(s).find()) { if (!bossBegun) { bossAt = System.currentTimeMillis(); bossRooms = roomsDone; } bossBegun = true; }      // the floor's boss speaks: the fight has begun
		else if (s.equals("A Prince falls. +1 Bonus Score")) princeDead = true;
		else if (s.equals("A Bat has been slain. +1 Bonus Score")) batDead = true;
		else if ((m = TOLD.matcher(s)).find()) { switch (m.group(1)) { case "Mimic" -> mimicDead = true; case "Prince" -> princeDead = true; default -> batDead = true; } }     // what teammates' mods say in party chat
		else if (s.startsWith("Team Score: ")) noteScore("the run is over, " + s);
		else if (!s.contains(": ")) {                                   // not what a player wrote: a key was picked up, or used on a door
			if (KEY_WITHER.matcher(s).find()) witherKey = true;
			else if (KEY_BLOOD.matcher(s).find()) bloodKey = true;
			else if (WITHER_OPENED.matcher(s).find()) witherKey = false;
		}
		if ((m = GHOST.matcher(s)).find()) { died++; GHOSTS.put(m.group(1).equals("You") ? me : m.group(1), System.currentTimeMillis()); }
		else if ((m = REVIVED.matcher(s)).find()) GHOSTS.remove(m.group(1));
	}

	static void feed(List<String> tab, List<String> side, String self) {
		me = self;
		Map<String, String> kinds = new LinkedHashMap<>(), health = new HashMap<>(), letters = new HashMap<>();
		List<String[]> pz = new ArrayList<>();
		String t = "", c = "", count = "", part = "", cr = "", dd = "", fl = "";
		int rooms = 0;
		for (String raw : tab) {
			String l = clean(raw);
			Matcher m = MATE.matcher(l);
			if (m.find()) { kinds.put(m.group(1), m.group(2)); continue; }
			m = PUZZLE.matcher(l);
			if (m.find() && "\u2726\u2714\u2716".contains(m.group(2))) pz.add(new String[]{m.group(1).trim(), m.group(2)});
			else if (l.startsWith("Secrets Found:")) { if (l.endsWith("%")) part = after(l); else count = after(l); }
			else if (l.trim().startsWith("Completed Rooms:")) { try { rooms = Integer.parseInt(after(l).replaceAll("[^0-9]", "")); } catch (NumberFormatException e) { /* not a number this time */ } }
			else if (l.startsWith("Crypts:")) cr = after(l);
			else if (l.startsWith("Team Deaths:") || l.startsWith("Deaths:")) dd = after(l).replaceAll("[()]", "");
		}
		for (String raw : side) {
			String l = clean(raw);
			Matcher where = FLOOR.matcher(l);
			if (where.find()) fl = where.group(1);
			if (l.startsWith("Time Elapsed:")) t = after(l);
			else if (l.startsWith("Cleared:")) { c = after(l).split(" ")[0]; Matcher b = BRACKETS.matcher(l); if (b.find()) official = Integer.parseInt(b.group(1)); }
			else { Matcher m = SIDE.matcher(l); if (m.find()) { health.put(m.group(2), m.group(4) != null ? "DEAD" : m.group(3)); letters.put(m.group(2), m.group(1)); } }
		}
		if (kinds.isEmpty()) for (String n : health.keySet()) kinds.put(n, "");
		long now = System.currentTimeMillis();
		List<Mate> out = new ArrayList<>();
		for (var e : kinds.entrySet()) {
			String n = e.getKey(), k = e.getValue(), hp = "", letter = "";
			if (n.equals(self)) continue;
			for (var h : health.entrySet()) if (h.getKey().equals(n) || n.startsWith(h.getKey()) || h.getKey().startsWith(n)) { hp = h.getValue(); letter = letters.get(h.getKey()); }
			Long ghost = GHOSTS.get(n);
			boolean dead = k.equals("DEAD") || hp.equals("DEAD") || ghost != null && now - ghost < 6000;
			if (!KINDS.containsKey(k)) k = LETTERS.getOrDefault(letter, "");
			out.add(new Mate(n, k, dead, dead ? "" : hp));
		}
		team = out; puzzles = pz; time = t; cleared = c; crypts = cr; deaths = dd;
		floor = fl; roomsDone = rooms;
		try { secretsPart = part.isEmpty() ? 0 : Double.parseDouble(part.replace("%", "").trim()); } catch (NumberFormatException e) { secretsPart = 0; }
		secrets = count.isEmpty() ? part : part.isEmpty() ? count : count + " (" + part + ")";
		if (GuiMod.config().scoreSign || GuiMod.config().dungeonScore) { Mayor.ask(); reachSteady(score()); }              // also when the dungeon corner is not on the screen
		if (now - scoreAt > 30_000 && score() >= 0) { scoreAt = now; noteScore("so far"); }
	}

	// ---------- Hypixel's map ----------

	private static final Identifier MAP = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "dungeon_map");
	private static DynamicTexture picture;
	private static MapId last;
	private static int stamp = 0;
	private static boolean drawn = false;

	/** The map Hypixel puts in your last hotbar slot in every run. */
	private static MapItemSavedData data(Minecraft mc) {
		ItemStack st = mc.player.getInventory().getItem(8);
		MapId id = st.is(net.minecraft.world.item.Items.FILLED_MAP) ? st.get(DataComponents.MAP_ID) : null;
		if (id != null && (!id.equals(last) || mc.level != run)) unanchor();                   // a new run has a new map
		if (id != null) last = id;
		return last == null || mc.level == null ? null : MapItem.getSavedData(last, mc.level);
	}

	private static long noted = 0;
	private static int notedStamp = 0;

	/**
	 * Writes what Hypixel's map says into one small text file in the game's logs folder (skyblock-progression-dungeon-map.txt, replaced each time,
	 * at most every 20 seconds). When the mod draws a room or a door wrong, this file shows what the map really said.
	 */
	private static void note(Minecraft mc, MapItemSavedData d) {
		long now = System.currentTimeMillis();
		int h = Arrays.hashCode(d.colors);
		if (frozen || GuiMod.pretend || h == notedStamp || now - noted < 20000) return;
		noted = now; notedStamp = h;
		try {
			StringBuilder b = new StringBuilder("Skyblock Progression GUI: Hypixel's dungeon map as the mod read it. Color numbers as two letters each, 128 in a row.\n");
			b.append("rooms are ").append(roomPx).append(" wide, their grid starts at ").append(phaseX).append(' ').append(phaseY).append("; lined up with the world: ").append(exact())
				.append(" (").append(originX).append(' ').append(originY).append(", ").append(votes).append(" votes); blood door open: ").append(bloodOpen).append("; wither doors seen open: ").append(OPEN_DOORS.size()).append('\n');
			b.append("you stand at ").append(Math.round(mc.player.getX() * 10) / 10.0).append(' ').append(Math.round(mc.player.getZ() * 10) / 10.0).append(", looking ").append(Math.round(mc.player.getYRot())).append('\n');
			for (MapDecoration m : d.getDecorations()) b.append(m.type().value().equals(MapDecorationTypes.FRAME.value()) ? "your mark " : "a mark ").append(m.x()).append(' ').append(m.y()).append(' ').append(m.rot()).append('\n');
			for (int y = 0; y < 128; y++) {
				for (int x = 0; x < 128; x++) { int v = d.colors[x + y * 128] & 255; b.append(v == 0 ? ".." : String.format("%02x", v)); }
				b.append('\n');
			}
			// the score card at the end of a run is a map too: it gets a file of its own, so the note about the run's map stays
			java.nio.file.Files.writeString(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("logs").resolve(roomPx > 0 ? "skyblock-progression-dungeon-map.txt" : "skyblock-progression-dungeon-end.txt"), b);
		} catch (Exception e) { /* only a note for later; never in the way of the game */ }
	}

	private static final MapArt ART = new MapArt();
	/** The small signs that go on top of the map, upright: not discovered, locked, cleared ... */
	private static List<MapArt.Mark> signs = List.of();
	private static int[] palette;
	/** Hypixel said in chat that the blood door is open. */
	private static boolean bloodOpen = false;
	/**
	 * The wither doors that are open, each by its place on the map. Hypixel's map keeps a wither door black after it was opened, so the
	 * world itself is asked: a locked wither door is a wall of coal blocks in the doorway, an open one is gone.
	 */
	private static final Set<Long> OPEN_DOORS = new HashSet<>();
	private static long doorsLooked;
	/** For the tests: look at the world for doors although the test world is no dungeon. */
	public static boolean testDoorCheck;

	/** A door that is still shut: the middle of its top edge in the world, and whether it is the blood door. */
	record Door(double x, double y, double z, boolean blood) {}
	private static List<Door> shutDoors = List.of();
	/** Hypixel said in chat that the team picked up a key, and no door was opened with it yet. */
	private static boolean witherKey, bloodKey;
	private static final Pattern KEY_WITHER = Pattern.compile("has obtained Wither Key!$|^A Wither Key was picked up!$|^RIGHT CLICK on a WITHER door to open it\\."),
		KEY_BLOOD = Pattern.compile("has obtained Blood Key!$|^A Blood Key was picked up!$|^RIGHT CLICK on the BLOOD DOOR to open it\\."),
		WITHER_OPENED = Pattern.compile("^(?:\\[[^\\]]+\\] )?\\w{2,16} opened a WITHER door!$");
	/** The doors Hypixel's map shows as locked and that are still shut, for the markers. */
	static List<Door> shutDoors() { return shutDoors; }
	static boolean keyFor(boolean blood) { return blood ? bloodKey : witherKey; }
	/** For the tests: every door shut again and no key. */
	public static void testDoorsReset() { OPEN_DOORS.clear(); fresh(); shutDoors = List.of(); clearedCells = keyCells = java.util.Set.of(); doorsLooked = 0; stamp = 0; }

	/**
	 * Once a second: the doors Hypixel's map shows as locked (black for a wither door, red for the blood door). One whose doorway is loaded
	 * and empty is open from now on, and the map is drawn again without its lock; the others are kept, with their place in the world.
	 */
	private static void doors(Minecraft mc, MapItemSavedData d) {
		long now = System.currentTimeMillis();
		if (now - doorsLooked < 1000 || mc.level == null) return;
		doorsLooked = now;
		if (!exact()) { shutDoors = List.of(); doorNote("not lined up with the world yet (rooms " + roomPx + " wide, " + votes + " votes)"); return; }
		boolean look = !GuiMod.pretend || testDoorCheck;
		List<Door> shut = new ArrayList<>();
		// for the log: every doorway Hypixel's map shows (which square, to the east or south, its color), and what was made of the black and red ones
		StringBuilder gaps = new StringBuilder(), special = new StringBuilder();
		int size = roomPx, pitch = size + 4;
		for (int y = phaseY; y + size <= 128; y += pitch) for (int x = phaseX; x + size <= 128; x += pitch) for (int dir = 0; dir < 2; dir++) {
			int mx = dir == 0 ? x + size + 1 : x + size / 2, my = dir == 0 ? y + size / 2 : y + size + 1;
			if (mx >= 128 || my >= 128) continue;
			int color = d.colors[mx + my * 128] & 255;
			// rooms are 32 blocks apart; a door is three blocks wide and thick and four high (69 to 72), around the one row of blocks between two rooms, in the middle of their side
			int i = Math.floorDiv(x - originX, pitch), j = Math.floorDiv(y - originY, pitch), wx = dir == 0 ? i * 32 + 23 : i * 32 + 7, wz = dir == 0 ? j * 32 + 7 : j * 32 + 23;
			if (color != 0) gaps.append(' ').append(i + 6).append(',').append(j + 6).append(dir == 0 ? 'E' : 'S').append(color);
			if (color != MapArt.WITHER && color != MapArt.BLOOD) continue;
			boolean blood = color == MapArt.BLOOD;
			long key = (long) mx << 32 | my;
			special.append(' ').append(blood ? "blood " : "wither ").append(i + 6).append(',').append(j + 6).append(dir == 0 ? 'E' : 'S').append(" at ").append(wx).append(' ').append(wz);
			if (blood ? bloodOpen : OPEN_DOORS.contains(key)) { special.append(" (known open)"); continue; }
			if (look && mc.level.hasChunk(wx >> 4, wz >> 4)) {
				boolean there = false;
				if (blood) { for (int wy = 69; wy <= 72; wy++) if (!mc.level.getBlockState(new net.minecraft.core.BlockPos(wx, wy, wz)).isAir()) there = true; }
				else for (int wy = 68; wy <= 73; wy++) for (int o = -1; o <= 1; o++) if (mc.level.getBlockState(new net.minecraft.core.BlockPos(dir == 0 ? wx : wx + o, wy, dir == 0 ? wz + o : wz)).is(net.minecraft.world.level.block.Blocks.COAL_BLOCK)) there = true;
				special.append(" [").append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(new net.minecraft.core.BlockPos(wx, 69, wz)).getBlock()).getPath()).append(there ? "] shut" : "] open");
				if (!there) { if (blood) bloodOpen = true; else OPEN_DOORS.add(key); stamp = 0; continue; }
			} else special.append(look ? " [not loaded] shut" : " [not looked at] shut");
			shut.add(new Door(wx + .5, 73.3, wz + .5, blood));
		}
		shutDoors = shut;
		KeyRooms keys = new KeyRooms(d.colors, roomPx, phaseX, phaseY);
		clearedCells = keys.cleared();
		keyCells = keys.find(OPEN_DOORS, witherKey, bloodKey || bloodOpen);
		doorNote("lined up (" + votes + " votes), rooms " + roomPx + " wide, grid " + phaseX + " " + phaseY + ", origin " + originX + " " + originY + "; doorways on the map:" + (gaps.isEmpty() ? " none" : gaps) + "; black and red ones:" + (special.isEmpty() ? " none" : special) + "; shut " + shut.size() + ", keys " + (witherKey ? "wither " : "") + (bloodKey ? "blood" : ""));
	}

	private static String doorNoted = "";
	/** Says in the game's log what the mod makes of the doors, each time that changes: when a door is marked wrong, the log shows why. */
	private static void doorNote(String what) {
		String same = what.replaceFirst("\\(\\d+ votes\\)", "");                    // the votes go up all the time and say nothing new
		if (same.equals(doorNoted) || GuiMod.pretend) return;
		doorNoted = same;
		GuiMod.LOG.info("[Skyblock Progression GUI] doors: {}", what);
	}

	/**
	 * Makes the picture of the map, only when Hypixel's has changed: drawn again by us in four times the detail (rooms, doors,
	 * locked doors, rooms nobody has seen) in the look you chose, Stone or Ink; or, when you chose Hypixel's own look or the map can't be read, its own pixels.
	 */
	private static void paint(MapItemSavedData d) {
		if (roomPx == 0) grid(d.colors);
		int look = GuiMod.config().mapLook;
		int h = java.util.Objects.hash(Arrays.hashCode(d.colors), roomPx, phaseX, phaseY, look, OPEN_DOORS.size());
		if (h == stamp && picture != null) return;
		stamp = h;
		// an open wither door is an ordinary doorway: on the copy the map is drawn from, its black becomes the color of a plain door
		byte[] colors = d.colors;
		if (!OPEN_DOORS.isEmpty()) {
			colors = colors.clone();
			for (long k : OPEN_DOORS) {
				int mx = (int) (k >> 32), my = (int) k;
				for (int y = Math.max(0, my - 4); y <= Math.min(127, my + 4); y++) for (int x = Math.max(0, mx - 4); x <= Math.min(127, mx + 4); x++) if ((colors[x + y * 128] & 255) == MapArt.WITHER) colors[x + y * 128] = (byte) MapArt.ROOM;
			}
		}
		if (picture == null) { picture = new DynamicTexture(() -> "Skyblock Progression dungeon map", MapArt.S, MapArt.S, true); Minecraft.getInstance().getTextureManager().register(MAP, picture); }
		NativeImage px = picture.getPixels();
		if (px == null) return;
		if (palette == null) {
			palette = new int[256];
			for (int i = 0; i < 256; i++) { int m = MapColor.getColorFromPackedId(i); palette[i] = m >>> 24 != 0 ? m | 0xFF000000 : 0; }
		}
		boolean ours = false;
		try { ours = (look == MapArt.STONE || look == MapArt.INK) && roomPx > 0 && ART.draw(colors, roomPx, phaseX, phaseY, look); }
		catch (RuntimeException e) { GuiMod.LOG.warn("Couldn't draw the dungeon map again, showing Hypixel's picture", e); }
		signs = ours ? List.copyOf(ART.marks) : List.of();
		for (int y = 0; y < MapArt.S; y++) for (int x = 0; x < MapArt.S; x++)
			px.setPixel(x, y, ours ? ART.argb[x + y * MapArt.S] : palette[d.colors[x / MapArt.K + y / MapArt.K * 128] & 255]);
		boolean any = false;
		int x0 = 128, y0 = 128, x1 = -1, y1 = -1;
		for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) {
			if (palette[d.colors[x + y * 128] & 255] == 0) continue;
			any = true;
			x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
		}
		picture.upload();
		drawn = any;
		if (!any) return;
		// the round map looks at the middle of everything found so far, from as close as still shows all of it
		boxX0 = x0; boxY0 = y0; boxX1 = x1 + 1; boxY1 = y1 + 1;
		midX = (x0 + x1 + 1) / 2f; midY = (y0 + y1 + 1) / 2f;
		float far = 0;
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
			if (d.colors[x + y * 128] == 0) continue;
			float dx = Math.abs(x + .5f - midX) + .5f, dy = Math.abs(y + .5f - midY) + .5f;
			far = Math.max(far, dx * dx + dy * dy);
		}
		reach = Math.clamp((float) Math.sqrt(far), 24f, 91f);
	}

	// ---------- the round map ----------

	private static final Identifier ROUND = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "dungeon_map_round");
	/** How wide the ring around the round map is, in pixels of your monitor: a compass ring with room for its ticks and letters. */
	private static int rim(int across) { return Math.max(15, Math.round(across * .055f)); }
	/** How far the four triangular points stand out beyond the ring, in pixels of your monitor. The ring is that much smaller, so they stay inside the map's place. */
	private static int spike(int across) { return Math.max(8, Math.round(across * .044f)); }
	private static final int GOLD = 0xFFF2C94E, NORTH = 0xFFFF6B5E, INK = 0xFF17121C;

	/** A color between two others. */
	private static int blend(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t), gr = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t), bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | gr << 8 | bl;
	}
	private static DynamicTexture disc;
	private static int discSize = 0, discStamp = 0;
	/** The middle of everything drawn on Hypixel's map, how far it reaches from there, and the box around it (all in its pixels). */
	private static float midX = 64, midY = 64, reach = 64;
	private static int boxX0 = 0, boxY0 = 0, boxX1 = 128, boxY1 = 128;
	/** What the round map looks at right now, and how close (screen pixels for one pixel of Hypixel's map; 0 = not set yet). Both slide. */
	private static float viewX = 64, viewY = 64, viewZoom = 0;
	private static float turnNow = 0;

	/**
	 * The round plate, painted once for a size and a theme: in the left half the dark disc that lies under the picture,
	 * in the right half the compass ring that goes over it (a dark band with a beaded line of your theme's color at its outer edge and a gold line at its inner edge).
	 * The ticks and letters of the ring turn with the map, so they are drawn each time, not painted here.
	 */
	private static void plate(int across) {
		int now = java.util.Objects.hash(across, Skin.now().ordinal());
		if (disc != null && now == discStamp) return;
		if (disc == null || discSize != across) {
			disc = new DynamicTexture(() -> "Skyblock Progression round dungeon map", across * 2, across, true);
			Minecraft.getInstance().getTextureManager().register(ROUND, disc);
			discSize = across;
		}
		NativeImage px = disc.getPixels();
		if (px == null) return;
		int rim = Skin.now().soft | 0xFF000000, band = rim(across);
		float c = across / 2f, r = c - .5f - spike(across);
		for (int v = 0; v < across; v++) for (int u = 0; u < across; u++) {
			float dx = u + .5f - c, dy = v + .5f - c, far = (float) Math.sqrt(dx * dx + dy * dy);
			px.setPixel(u, v, far < r - 2 ? 0x9A140E1A : 0);
			int col = 0;
			if (far <= r + .5f && far > r - band) {
				float edge = Math.clamp(r + .5f - far, 0f, 1f);
				// from the outside in: a dark edge, a beaded line (light and darker pieces in turn, like a cord), the dark band, and a gold line where the ring meets the map
				boolean bead = (int) Math.floor((Math.toDegrees(Math.atan2(dx, -dy)) + 360) / 3) % 2 == 0;
				int base = far > r - 1 ? INK : far > r - 3 ? (bead ? rim : blend(rim, INK, .55f)) : far <= r - band + 1 ? GOLD : INK;
				col = edge < 1 ? (int) (255 * edge) << 24 | base & 0xFFFFFF : base;
			}
			px.setPixel(across + u, v, col);
		}
		disc.upload();
		discStamp = now;
	}

	/**
	 * Hypixel's map picture inside the plate. It is cut into thin strips that together make a disc, and the graphics card
	 * moves, turns and enlarges them, so turning the map costs nothing. Each strip lies one step over the next, so no gaps show.
	 * zoom: screen units for one pixel of Hypixel's map. real: the same in pixels of your monitor. radius: of the disc, in screen units.
	 */
	private static void picture(GuiGraphicsExtractor g, float cx, float cy, float zoom, float real, float lookX, float lookY, float turn, float radius) {
		int sub = Math.clamp((int) Math.ceil(real / 1.5f), 2, 8), full = 128 * sub;
		float unit = zoom / sub, mx = lookX * sub, my = lookY * sub, r = radius / unit, r2 = r * r;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(turn);
		g.pose().scale(unit, unit);
		g.pose().translate(-mx, -my);
		int top = Math.max(boxY0 * sub, (int) Math.floor(my - r)), bottom = Math.min(boxY1 * sub, (int) Math.ceil(my + r));
		for (int row = top; row < bottom; row++) {
			float a = row + .5f - my, b = a + 1, most = Math.max(a * a, b * b);
			boolean last = row + 1 >= bottom;
			float rest = r2 - (last ? a * a : most);
			if (rest <= 0) continue;
			float half = (float) Math.sqrt(rest);
			int x0 = Math.max(boxX0 * sub, Math.round(mx - half)), x1 = Math.min(boxX1 * sub, Math.round(mx + half)), h = last ? 1 : 2;
			if (x1 > x0) g.blit(RenderPipelines.GUI_TEXTURED, MAP, x0, row, x0, row, x1 - x0, h, x1 - x0, h, full, full);
		}
		g.pose().popMatrix();
	}

	private static Identifier face(Minecraft mc, String name) {
		PlayerInfo p = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(name);
		return (p != null ? p.getSkin() : DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)))).body().texturePath();
	}

	private static void head(GuiGraphicsExtractor g, Identifier face, int x, int y, int edge) {
		g.fill(x - 1, y - 1, x + 9, y + 9, edge);
		g.blit(RenderPipelines.GUI_TEXTURED, face, x, y, 8, 8, 8, 8, 8, 8, 64, 64);
		g.blit(RenderPipelines.GUI_TEXTURED, face, x, y, 40, 8, 8, 8, 8, 8, 64, 64);
	}

	// ---------- where you stand on the map ----------

	private static final byte ENTRANCE = 30;
	private static final Map<Long, Integer> VOTES = new HashMap<>();
	private static final Map<String, float[]> GLIDE = new HashMap<>();
	private static final List<String> SPOTS = new ArrayList<>();
	private static int roomPx = 0, phaseX, phaseY, originX, originY, votes;
	private static long lastDraw = 0;

	/** The world this run is in: every run has one of its own. */
	private static Object run;
	/** Another map than before. In the boss room Hypixel gives you a new one too, so what happened in this run is only forgotten in another world. */
	private static void unanchor() {
		roomPx = 0; votes = 0; VOTES.clear(); GLIDE.clear(); viewZoom = 0; shutDoors = List.of(); clearedCells = keyCells = java.util.Set.of(); OPEN_DOORS.clear();
		Object here = Minecraft.getInstance().level;
		if (here == run && here != null) return;
		run = here;
		fresh();
	}

	/** The green entrance is always on the map: its top edge tells how big the rooms are drawn and where their grid starts. */
	private static boolean grid(byte[] c) {
		for (int y = 0; y < 112; y++) for (int x = 0; x < 112; x++) {
			if (c[x + y * 128] != ENTRANCE || x > 0 && c[x - 1 + y * 128] == ENTRANCE || y > 0 && c[x + (y - 1) * 128] == ENTRANCE) continue;
			int n = 0;
			while (x + n < 128 && c[x + n + y * 128] == ENTRANCE) n++;
			if (n == 16 || n == 18) { roomPx = n; phaseX = x % (n + 4); phaseY = y % (n + 4); return true; }
		}
		return false;
	}

	/**
	 * Lines Hypixel's map up with the world, so your own head can follow you without the short wait the map has.
	 * Rooms are 32 blocks apart, and your own mark on the map says which square you are in. The mark is a little late
	 * when you run, so the answer it gives most often counts.
	 */
	private static void anchor(Minecraft mc, MapItemSavedData d) {
		if (roomPx == 0 && !grid(d.colors)) return;
		float[] self = null;
		for (MapDecoration m : d.getDecorations()) if (m.type().value().equals(MapDecorationTypes.FRAME.value())) self = new float[]{m.x() / 2f + 64, m.y() / 2f + 64};
		if (self == null) return;
		int pitch = roomPx + 4;
		double x = mc.player.getX(), z = mc.player.getZ();
		int i = Math.floorDiv((int) Math.floor(x + 8.5), 32), j = Math.floorDiv((int) Math.floor(z + 8.5), 32);
		double ex = self[0] + (i * 32 - 8 - x) * pitch / 32.0, ey = self[1] + (j * 32 - 8 - z) * pitch / 32.0;
		int ox = phaseX + (int) Math.round((ex - phaseX) / pitch) * pitch - i * pitch, oy = phaseY + (int) Math.round((ey - phaseY) / pitch) * pitch - j * pitch;
		int n = VOTES.merge((long) ox << 32 | oy & 0xFFFFFFFFL, 1, Integer::sum);
		if (n > votes) { votes = n; originX = ox; originY = oy; }
	}
	/** Sure enough to draw you where you really stand. */
	private static boolean exact() { return roomPx > 0 && votes >= 3; }

	/** Where you are in pixels of Hypixel's map: exactly once the map is lined up with the world, else where Hypixel's own mark is; null without either. */
	private static float[] self(Minecraft mc, MapItemSavedData d) {
		if (exact()) { double pitch = roomPx + 4; return new float[]{(float) (originX + (mc.player.getX() + 8) * pitch / 32.0), (float) (originY + (mc.player.getZ() + 8) * pitch / 32.0)}; }
		for (MapDecoration m : d.getDecorations()) if (m.type().value().equals(MapDecorationTypes.FRAME.value())) return new float[]{m.x() / 2f + 64, m.y() / 2f + 64};
		return null;
	}

	/** Hypixel moves the marks of your team in small jumps; this lets a head slide there instead. A big jump (a leap) is not slid. */
	private static float[] glide(String key, float x, float y, float dt) {
		float[] p = GLIDE.get(key);
		if (p == null || Math.abs(p[0] - x) + Math.abs(p[1] - y) > 24) { p = new float[]{x, y}; GLIDE.put(key, p); return p; }
		float k = Math.min(1f, dt * 7f);
		p[0] += (x - p[0]) * k; p[1] += (y - p[1]) * k;
		return p;
	}

	/**
	 * Where Hypixel's map is on your screen. The round map looks at one of its pixels (lookX, lookY), which sits in the middle (cx, cy),
	 * and may be turned; the square one is just moved and enlarged.
	 */
	private record View(boolean round, float cx, float cy, float lookX, float lookY, float zoom, float turn, float cos, float sin, float rad, float left, float top, int size) {
		float x(float mx, float my) { return cx + ((mx - lookX) * cos - (my - lookY) * sin) * zoom; }
		float y(float mx, float my) { return cy + ((mx - lookX) * sin + (my - lookY) * cos) * zoom; }
		boolean has(float gx, float gy, float inset) {
			if (round) return Math.hypot(gx - cx, gy - cy) <= rad - inset;
			return gx >= left && gy >= top && gx <= left + size && gy <= top + size;
		}
	}

	/** One head on the map, with a small dot in front of it for the way that player looks. Places are in pixels of Hypixel's map. */
	private static void spot(GuiGraphicsExtractor g, Minecraft mc, View w, String name, float mx, float my, float deg, int edge) {
		float px = w.x(mx, my), py = w.y(mx, my);
		if (w.round) {                                                       // on a round map a head never leaves the plate: it waits at the rim
			double far = Math.hypot(px - w.cx, py - w.cy), most = w.rad - 4;
			if (far > most) { px = w.cx + (float) ((px - w.cx) * most / far); py = w.cy + (float) ((py - w.cy) * most / far); }
		} else if (!w.has(px, py, 0)) return;
		SPOTS.add((name.isEmpty() ? "?" : name) + ":" + Math.round(mx) + "," + Math.round(my));
		g.pose().pushMatrix();
		g.pose().translate(px, py);
		if (name.isEmpty()) g.fill(-2, -2, 2, 2, edge);
		else {
			double a = Math.toRadians(deg) + w.turn;
			int tx = (int) Math.round(-Math.sin(a) * 7), ty = (int) Math.round(Math.cos(a) * 7);
			g.fill(tx - 1, ty - 1, tx + 1, ty + 1, edge);
			head(g, face(mc, name), -4, -4, edge);
		}
		g.pose().popMatrix();
	}

	private static final String[] ASK = {".###.", "#...#", "....#", "...#.", "..#..", ".....", "..#.."}, LOCK = {".###.", "#...#", "#####", "##.##", "##.##", "#####"},
		CHECK = {"......#", ".....##", "#...##.", "##.##..", ".###...", "..#...."}, CROSS = {"#...#", ".#.#.", "..#..", ".#.#.", "#...#"};
	private static String shownSigns = "", shownPictures = "";

	/** The picture of each kind of room that is not an ordinary one: entrance (a doorway), puzzle (a question mark), trap (a warning sign), mini-boss (a skull), fairy (a winged heart), blood (a drop). */
	private static final Map<Character, String[]> ROOM_PICS = Map.of(
		'e', new String[]{"..#####..", ".#######.", ".##...##.", ".#.....#.", ".#.....#.", ".#...#.#.", ".#.....#.", ".#.....#.", "#########"},
		'p', new String[]{"..#####..", ".##...##.", ".##...##.", ".....##..", "....##...", "...##....", "...##....", ".........", "...##...."},
		't', new String[]{"....#....", "...###...", "...#.#...", "..##.##..", "..##.##..", ".#######.", ".###.###.", "#########", "........."},
		'm', new String[]{".#######.", "#########", "#..###..#", "#..###..#", "####.####", ".#######.", ".#.#.#.#.", ".#.#.#.#.", "........."},
		'f', new String[]{".........", "##.....##", "###.#.###", "#########", ".#######.", "..#####..", "...###...", "....#....", "........."},
		'b', new String[]{"....#....", "...###...", "...###...", "..#####..", ".#######.", ".#######.", ".#######.", "..#####..", "...###..."});
	/** A puzzle room that is known by name shows its own puzzle in place of the question mark. */
	private static final Map<String, String[]> PUZZLE_PICS = Map.ofEntries(
		Map.entry("blaze", new String[]{"#.#...#.#", ".#######.", ".#.###.#.", ".#######.", ".##...##.", ".#######.", "#.......#", ".#.....#.", "#.......#"}),
		Map.entry("water", new String[]{"....#....", "...###...", "..#####..", ".#######.", ".#.#####.", ".#.#####.", ".##.####.", "..#####..", "...###..."}),
		Map.entry("quiz", new String[]{"..#####..", ".##...##.", ".##...##.", ".....##..", "....##...", "...##....", "...##....", ".........", "...##...."}),
		Map.entry("tictactoe", new String[]{"..#...#..", "..#...#..", "#########", "..#...#..", "..#...#..", "..#...#..", "#########", "..#...#..", "..#...#.."}),
		Map.entry("creeper", new String[]{".........", ".##...##.", ".##...##.", "...###...", "..#####..", "..#####..", "..#...#..", ".........", "........."}),
		Map.entry("teleport", new String[]{"..#####..", ".#.....#.", "#..###..#", "#.#...#.#", "#.#.#.#.#", "#.#...#.#", "#..###..#", ".#.....#.", "..#####.."}),
		Map.entry("icefill", new String[]{"....#....", ".#..#..#.", "..#.#.#..", "...###...", "#########", "...###...", "..#.#.#..", ".#..#..#.", "....#...."}),
		Map.entry("icepath", new String[]{".........", ".........", "..#####..", ".########", "##.#####.", ".########", "..#.#.#..", ".........", "........."}),
		Map.entry("boulder", new String[]{"...###...", ".#######.", ".##.####.", "#######.#", "###.#####", "#########", ".####.##.", ".#######.", "...###..."}),
		Map.entry("weirdos", new String[]{".........", ".#######.", "#########", "#.......#", "####.####", "#..#.#..#", "#.......#", "#########", "........."}));

	private static final String[][] DIGITS = {
		{".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."}, {"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."}, {".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"},
		{".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."}, {"...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."}, {"#####", "#....", "####.", "....#", "....#", "#...#", ".###."},
		{"..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."}, {"#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."}, {".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."},
		{".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."}};

	/** A small picture made of dots, drawn upright with a dark edge, its middle at x, y. dot: how big one of its dots is on the screen. */
	private static void dots(GuiGraphicsExtractor g, String[] rows, int color, float x, float y, float dot) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(dot, dot);
		g.pose().translate(-rows[0].length() / 2f, -rows.length / 2f);
		Baked b = Baked.of(java.util.List.of(rows, color), rows[0].length() + 2, rows.length + 2);
		if (b.empty()) for (int pass = 0; pass < 2; pass++) for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
			if (rows[j].charAt(i) != '#') continue;
			if (pass == 0) b.fill(i, j, i + 3, j + 3, 0xFF17121C); else b.fill(i + 1, j + 1, i + 2, j + 2, color);
		}
		b.draw(g, -1, -1);
		g.pose().popMatrix();
	}

	/** One small sign. cell: how big a room is on the screen right now. */
	private static void sign(GuiGraphicsExtractor g, char kind, float x, float y, float cell) {
		String[] rows = kind == '?' ? ASK : kind == 'L' || kind == 'B' ? LOCK : kind == 'X' ? CROSS : CHECK;
		int color = kind == '?' ? 0xFFC9C9D6 : kind == 'L' ? 0xFFF2C94E : kind == 'B' ? 0xFFFFE2A6 : kind == 'G' ? 0xFF57E05A : kind == 'X' ? 0xFFFF5A4F : 0xFFFFFFFF;
		boolean door = kind == 'L' || kind == 'B';
		dots(g, rows, color, x, y, (door ? cell * 3 / 8f * .8f : cell * .40f) / rows.length);
	}

	/** A number on a room: how many secrets are still left in it. */
	private static void number(GuiGraphicsExtractor g, int n, int color, float x, float y, float cell) {
		String t = Integer.toString(Math.clamp(n, 0, 99));
		float dot = cell * .46f / 7;
		for (int i = 0; i < t.length(); i++) dots(g, DIGITS[t.charAt(i) - '0'], color, x + (i - (t.length() - 1) / 2f) * 6 * dot, y, dot);
	}

	/** What an add-on's text on a room says about its secrets: how many are left, or -1 when it is some other text. */
	private static int left(String t) {
		try {
			if (t.equals("\u2714")) return 0;
			int slash = t.indexOf('/');
			return slash < 0 ? Integer.parseInt(t) : Math.max(0, Integer.parseInt(t.substring(slash + 1)) - Integer.parseInt(t.substring(0, slash)));       // "1/4": one of four found
		} catch (NumberFormatException e) { return -1; }
	}

	/** How big the map is drawn: small, normal, large and huge. */
	static final String[] SIZE_NAMES = {"Small", "Normal", "Large", "Huge"}, ZOOM_NAMES = {"All rooms", "Close", "Closer", "Closest"}, LOOK_NAMES = {"Stone", "Ink", "As Hypixel"};
	/** How many rooms fit across the round map on each zoom step (the first step shows them all). */
	private static final float[] ROOMS_ACROSS = {0, 4.5f, 3.3f, 2.4f};
	private static final float[] SIZES = {.8f, 1f, 1.3f, 1.65f};

	private static int boxX, boxY, boxSize;
	private static long boxAt;
	/** Where the map is on the screen right now: left, top and how wide and high it is; null while no map is shown. Markers at the edge of the screen keep out of it. */
	static int[] mapBox() { return System.currentTimeMillis() - boxAt < 300 ? new int[]{boxX, boxY, boxSize} : null; }

	private static boolean bigMap;
	/**
	 * The key for the map (M, it belongs to the chart mod) was pressed in a dungeon: the dungeon map is shown big in the middle of the
	 * screen, and put away again at the next press or with Esc. You stand still while it is up, as with any other map.
	 */
	public static void toggleBig() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof BigMapScreen) mc.gui.setScreen(null);
		else if (mc.gui.screen() == null) { bigMap = true; mc.gui.setScreen(new BigMapScreen()); }
	}
	/** The widest the round map gets, in pixels of the screen (the tests make it smaller). */
	public static int mostAcross = 1024;
	/** For the tests. */
	public static boolean testBig() { return bigMap; }
	public static String testMiddle() {
		int[] b = mapBox();
		var w = Minecraft.getInstance().getWindow();
		if (b == null) return "no map";
		int dx = b[0] * 2 + b[2] - w.getGuiScaledWidth(), dy = b[1] * 2 + b[2] - w.getGuiScaledHeight();
		return (Math.abs(dx) <= 2 && Math.abs(dy) <= 2 ? "middle" : "off") + " " + dx + " " + dy + " size " + b[2];
	}

	/** Returns the y under the map. large: as big as the space allows, and always with every room found so far. */
	private static int map(GuiGraphicsExtractor g, Minecraft mc, int right, int y, int space, boolean large) {
		MapItemSavedData d = data(mc);
		if (d == null || picture == null || !drawn) return y;
		int s = (int) mc.getWindow().getGuiScale(), n = Math.max(1, Math.round(s * .66f));
		float big = large ? 50f : SIZES[Math.clamp(GuiMod.config().plateSize, 0, SIZES.length - 1)];
		long now = System.nanoTime();
		float dt = Math.clamp((now - lastDraw) / 1e9f, 0f, .1f);
		lastDraw = now;
		Skin k = Skin.now();
		View w;
		boolean round = GuiMod.config().roundMap;
		int plateX = 0, across = 0;
		if (round) {
			// as big as you chose, but never over the box at the bottom of the screen
			across = Math.max(96, Math.min(Math.min(mostAcross, space * s), Math.round(128 * n * 1.17f * big))) & ~1;
			int size = (int) Math.ceil(across / (float) s), x = right - size;
			if (large) { x = (g.guiWidth() - size) / 2; y = (g.guiHeight() - size) / 2; }      // on a big screen it is smaller than the space for it: still in the middle
			plateX = x;
			// All rooms: the middle of everything found, as close as still shows all of it. The closer steps show a few rooms around you, and the picture follows you.
			int band = rim(across);
			float inner = across / 2f - band - spike(across), lookX = midX, lookY = midY, zoom = inner / reach;
			int near = large ? 0 : Math.clamp(GuiMod.config().mapNear, 0, ROOMS_ACROSS.length - 1);
			float want = near == 0 ? 0 : across / (ROOMS_ACROSS[near] * (roomPx > 0 ? roomPx + 4 : 20));
			if (want > zoom) {
				float[] at = self(mc, d);
				if (at != null) { lookX = at[0]; lookY = at[1]; zoom = want; }
			}
			if (viewZoom == 0) { viewX = lookX; viewY = lookY; viewZoom = zoom; }
			viewX += (lookX - viewX) * Math.min(1f, dt * 10f); viewY += (lookY - viewY) * Math.min(1f, dt * 10f); viewZoom += (zoom - viewZoom) * Math.min(1f, dt * 5f);
			if (Math.abs(zoom - viewZoom) < .01f) viewZoom = zoom;
			zoom = viewZoom;
			// Turned so that the way you look is up (North stays up when you switched that off).
			float turn = GuiMod.config().mapTurn ? (float) Math.toRadians(180 - mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true))) : 0;
			turnNow = turn;
			float mid = across / 2f / s;
			plate(across);
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale(1f / s, 1f / s);
			g.blit(RenderPipelines.GUI_TEXTURED, ROUND, 0, 0, 0, 0, across, across, across, across, across * 2, across);
			g.pose().popMatrix();
			picture(g, x + mid, y + mid, zoom / s, zoom, viewX, viewY, turn, (inner + band / 2f) / s);
			w = new View(true, x + mid, y + mid, viewX, viewY, zoom / s, turn, (float) Math.cos(turn), (float) Math.sin(turn), inner / s, x, y, size);
			boxX = x; boxY = y; boxSize = size; boxAt = System.currentTimeMillis();
		} else {
			n = Math.max(1, Math.min(Math.round(n * big), space * s / 128));
			int size = (int) Math.ceil(128f * n / s), x = right - size;
			if (large) { x = (g.guiWidth() - size) / 2; y = (g.guiHeight() - size) / 2; }
			boxX = x; boxY = y; boxSize = size; boxAt = System.currentTimeMillis();
			g.fill(x - 2, y - 2, right + 2, y + size + 2, 0x70120D18);
			g.outline(x - 3, y - 3, size + 6, size + 6, 0xB0000000 | k.soft & 0xFFFFFF);
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().scale((float) n / s, (float) n / s);
			g.blit(RenderPipelines.GUI_TEXTURED, MAP, 0, 0, 0, 0, 128, 128, 128, 128, 128, 128);
			g.pose().popMatrix();
			w = new View(false, x, y, 0, 0, (float) n / s, 0, 1, 0, 0, x, y, size);
		}
		// the small signs: a question mark on rooms nobody has seen, a lock on a locked door, Hypixel's check marks. They stay upright when the map turns.
		// Where an add-on knows how many secrets a room has, one number stands in the room in place of Hypixel's white check: the secrets still left.
		// It counts down, and at none left (or when Hypixel itself draws its green check) it becomes the green check mark.
		float cell = (roomPx > 0 ? roomPx : 16) * w.zoom;
		List<Object[]> labels = Extras.labels();
		Map<Integer, String> puzzleOf = new HashMap<>();
		Map<Integer, Integer> numberOf = new HashMap<>();
		int[] rooms = new int[labels.size()];
		float[] spots = new float[labels.size() * 2];
		for (int i = 0; i < rooms.length; i++) {
			Object[] l = labels.get(i);
			float lmx = ((Number) l[0]).floatValue(), lmy = ((Number) l[1]).floatValue();
			if (l.length > 4) { float part = ((Number) l[4]).floatValue() / 2f - 2; lmx += part; lmy += part; }       // the add-on said how big the room is: the middle
			spots[i * 2] = lmx; spots[i * 2 + 1] = lmy;
			rooms[i] = signs.isEmpty() || left(String.valueOf(l[2])) < 0 ? -1 : ART.roomAt(lmx, lmy);
			if (!signs.isEmpty() && String.valueOf(l[2]).startsWith("#")) puzzleOf.put(ART.roomAt(lmx, lmy), String.valueOf(l[2]).substring(1));    // an add-on knows which puzzle this room is
			if (rooms[i] >= 0) numberOf.put(rooms[i], i);
		}
		// what Hypixel itself says about each room (a white check, a green one, a red cross), and which rooms show the picture of their kind
		Map<Integer, Character> state = new HashMap<>();
		Set<Integer> pictured = new HashSet<>();
		for (MapArt.Mark m : signs) {
			if (m.room() >= 0 && (m.kind() == 'W' || m.kind() == 'G' || m.kind() == 'X')) state.put(m.room(), m.kind());
			if (ROOM_PICS.containsKey(m.kind())) pictured.add(m.room());
		}
		char[] says = new char[rooms.length];                                   // what Hypixel itself has drawn into that room
		shownSigns = "";
		next:
		for (MapArt.Mark m : signs) {
			if (m.kind() == 'B' && bloodOpen || ROOM_PICS.containsKey(m.kind())) continue;      // the pictures come last, when all about their room is known
			if (m.room() >= 0 && (m.kind() == 'W' || m.kind() == 'G')) for (int i = 0; i < rooms.length; i++) if (rooms[i] == m.room()) { says[i] = m.kind(); continue next; }
			if (m.room() >= 0 && m.kind() == 'X') for (int i = 0; i < rooms.length; i++) if (rooms[i] == m.room()) says[i] = 'X';
			shownSigns += m.kind();
			if (pictured.contains(m.room()) && (m.kind() == 'W' || m.kind() == 'G' || m.kind() == 'X')) continue;      // that room's picture says it with its color
			float gx = w.x(m.x(), m.y()), gy = w.y(m.x(), m.y());
			if (w.has(gx, gy, 3)) sign(g, m.kind(), gx, gy, cell);
		}
		float half = Math.max(1, Math.round(s * .5f)) / (float) s;
		for (int i = 0; i < rooms.length; i++) {
			Object[] l = labels.get(i);
			float lx = w.x(spots[i * 2], spots[i * 2 + 1]), ly = w.y(spots[i * 2], spots[i * 2 + 1]);
			String t = String.valueOf(l[2]);
			int left = left(t);
			if (says[i] == 'X' || t.startsWith("#")) continue;                    // a failed puzzle keeps its cross; a puzzle's name is shown as its picture
			if (left >= 0) {
				boolean done = left == 0 || says[i] == 'G', picture = pictured.contains(rooms[i]);
				shownSigns += done ? 'G' : (char) ('0' + Math.min(9, left));
				if (!w.has(lx, ly, 3)) continue;
				if (done) { if (!picture) sign(g, 'G', lx, ly, cell); }               // a room with a picture turns the picture green
				else if (picture) number(g, left, (Integer) l[3], lx + cell * .21f, ly, cell * .72f);      // the picture stands to the left of it
				else number(g, left, (Integer) l[3], lx, ly, cell);
				continue;
			}
			if (!w.has(lx, ly, 6)) continue;                                      // any other text: small, as it is
			boolean middle = l.length > 4;
			g.pose().pushMatrix();
			g.pose().translate(middle ? lx - mc.font.width(t) * half / 2f : lx, middle ? ly - 3.5f * half : ly);
			g.pose().scale(half, half);
			g.text(mc.font, t, 0, 0, (Integer) l[3], true);
			g.pose().popMatrix();
		}
		// the picture of each room's kind: white while the room is open, pale green when it is cleared, green when all is done, red when a puzzle failed
		List<String> pictures = new ArrayList<>();
		for (MapArt.Mark m : signs) {
			String[] rows = ROOM_PICS.get(m.kind());
			if (rows == null) continue;
			String puzzle = m.kind() == 'p' ? puzzleOf.get(m.room()) : null;
			if (puzzle != null && PUZZLE_PICS.containsKey(puzzle)) rows = PUZZLE_PICS.get(puzzle); else puzzle = null;
			pictures.add(puzzle != null ? "p:" + puzzle : String.valueOf(m.kind()));
			Character st = state.get(m.room());
			Integer li = numberOf.get(m.room());
			int color = st == null ? 0xFFFFFFFF : st == 'G' ? 0xFF57E05A : st == 'X' ? 0xFFFF5A4F : 0xFFC4F2C8;
			boolean beside = false;
			if (li != null && says[li] != 'X') { if (left(String.valueOf(labels.get(li)[2])) == 0 || says[li] == 'G') color = 0xFF57E05A; else beside = true; }
			float gx = w.x(m.x(), m.y()), gy = w.y(m.x(), m.y());
			if (w.has(gx, gy, 3)) dots(g, rows, color, beside ? gx - cell * .23f : gx, gy, cell * (beside ? .36f : .5f) / 9);
		}
		java.util.Collections.sort(pictures);
		shownPictures = String.join(",", pictures);
		if (round) {                                                         // the ring goes over the picture
			g.pose().pushMatrix();
			g.pose().translate(plateX, y);
			g.pose().scale(1f / s, 1f / s);
			g.blit(RenderPipelines.GUI_TEXTURED, ROUND, 0, 0, across, 0, across, across, across, across, across * 2, across);
			g.pose().popMatrix();
			// the compass ring. Along its outer edge a fine scale: a tick every 5 degrees, longer every 15. In the band N, E, S, W, the four
			// directions between them and the degrees every 30. Outside it four triangular points towards N, E, S and W. All of it turns with the map;
			// the letters stay upright.
			int band = rim(across), out = across / 2 - spike(across), soft = k.soft | 0xFF000000, dim = blend(soft, INK, .5f);
			g.pose().pushMatrix();
			g.pose().translate(w.cx, w.cy);
			g.pose().scale(1f / s, 1f / s);
			for (int deg = 0; deg < 360; deg += 5) {
				g.pose().pushMatrix();
				g.pose().rotate(w.turn + (float) Math.toRadians(deg));
				if (deg % 90 != 0) g.fill(0, -out + 4, 1, -out + (deg % 15 == 0 ? 8 : 6), deg % 15 == 0 ? soft : dim);
				if (deg % 90 == 0) {                                        // a triangular point on the outside of the ring, towards N, E, S and W: light on one side, darker on the other, red for north
					int len = spike(across), col = deg == 0 ? NORTH : soft, shade = blend(col, INK, .45f);
					for (int i = -1; i <= len; i++) { int wide = Math.round((len - i) * .6f) + 1; g.fill(-wide, -out - i - 1, wide + 1, -out - i, INK); }
					for (int i = 0; i < len; i++) { int wide = Math.round((len - 1 - i) * .6f); g.fill(-wide, -out - i - 1, 0, -out - i, col); g.fill(0, -out - i - 1, wide + 1, -out - i, shade); }
				}
				g.pose().popMatrix();
			}
			// a gold arrow just inside the ring: where you are looking. On a map that turns with you that is always the top;
			// on a map with north up the arrow goes round the ring as you turn.
			g.pose().pushMatrix();
			g.pose().rotate(w.turn + (float) Math.toRadians(mc.player.getViewYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)) + 180));
			int arrow = spike(across) + 3, nose = -out + band + 1, goldDark = blend(GOLD, INK, .4f);
			for (int i = -1; i <= arrow; i++) { int wide = Math.round(Math.max(0, i) * .75f) + 1; g.fill(-wide, nose + i, wide + 1, nose + i + 1, INK); }
			for (int i = 0; i < arrow; i++) {
				int wide = Math.round(i * .75f), cut = i > arrow * .55f ? Math.round((i - arrow * .55f) * 1.5f) : -1;      // a notch in its back makes it an arrow head
				if (cut >= wide) continue;
				g.fill(-wide, nose + i, -Math.max(cut, 0), nose + i + 1, GOLD);
				g.fill(cut < 0 ? 0 : cut + 1, nose + i, wide + 1, nose + i + 1, goldDark);
			}
			g.pose().popMatrix();
			g.pose().popMatrix();
			float ring = (out - 8 - (band - 9) / 2f - .5f) / s, tiny = Math.max(1, Math.round(s * .4f)) / (float) s;
			for (int deg = 0; deg < 360; deg += 15) {
				boolean cardinal = deg % 90 == 0;
				String t = cardinal ? "NESW".substring(deg / 90, deg / 90 + 1) : deg % 45 == 0 ? new String[]{"NE", "SE", "SW", "NW"}[deg / 90] : deg % 30 == 0 ? Integer.toString(deg) : null;
				if (t == null) continue;
				double a = w.turn + Math.toRadians(deg);
				float far = cardinal ? (out - band / 2f) / s : ring;              // N, E, S, W sit in the middle of the band; the small ones a little further in, clear of the ticks
				float tx = w.cx + (float) Math.sin(a) * far, ty = w.cy - (float) Math.cos(a) * far, size = cardinal ? half : tiny;
				g.pose().pushMatrix();
				g.pose().translate(tx - (mc.font.width(t) - 1) * size / 2f, ty - 3.5f * size);
				g.pose().scale(size, size);
				if (cardinal) for (int ox = -1; ox <= 1; ox++) for (int oy = -1; oy <= 1; oy++) if (ox != 0 || oy != 0) g.text(mc.font, t, ox, oy, INK, false);
				g.text(mc.font, t, 0, 0, deg == 0 ? NORTH : cardinal ? 0xFFF0ECE4 : soft, false);
				g.pose().popMatrix();
			}
		}
		// Where everyone is: the marks Hypixel puts on its map, you and then your team in the order of the player list.
		// Your own head follows you exactly once the map is lined up with the world; your team stays where Hypixel's marks say.
		int i = 0, extra = 0;
		List<Mate> alive = team.stream().filter(m -> !m.dead).toList();
		boolean exact = exact();
		SPOTS.clear();
		for (MapDecoration m : d.getDecorations()) {
			boolean self = m.type().value().equals(MapDecorationTypes.FRAME.value());
			if (self && exact) continue;
			Mate mate = self || i >= alive.size() ? null : alive.get(i++);
			String name = self ? me : mate == null ? "" : mate.name;
			float mx = m.x() / 2f + 64, my = m.y() / 2f + 64;
			if (!self) { float[] p = glide(name.isEmpty() ? "#" + extra++ : name, mx, my, dt); mx = p[0]; my = p[1]; }
			spot(g, mc, w, name, mx, my, m.rot() * 22.5f, self ? 0xFFFFFFFF : 0xFF000000 | (mate == null ? 0x8C8494 : KINDS.getOrDefault(mate.kind, 0xBFB6C8)));
		}
		if (exact) {
			double pitch = roomPx + 4;
			spot(g, mc, w, me, (float) (originX + (mc.player.getX() + 8) * pitch / 32.0), (float) (originY + (mc.player.getZ() + 8) * pitch / 32.0), mc.player.getYRot(), 0xFFFFFFFF);
		}
		return y + w.size + 7;
	}

	// ---------- the corner ----------

	static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Config c = GuiMod.config();
		if (bigMap && (mc.player == null || !Side.dungeon || !(mc.gui.screen() instanceof BigMapScreen))) {
			bigMap = false;
			if (mc.gui.screen() instanceof BigMapScreen b) b.over = true;      // the run ended while the map was up: it closes itself at its next tick
		}
		if (mc.player == null || !Side.dungeon || mc.gui.screen() instanceof SbScreen<?>) return;
		int right = g.guiWidth() - 8, y = HudView.barsBottom() + 4, low = g.guiHeight() - 60;
		if (bigMap) {                                                        // the big map in the middle takes the place of the small one
			int side = Math.min(g.guiWidth(), g.guiHeight()) - 40;
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x66000000);
			map(g, mc, (g.guiWidth() + side) / 2, (g.guiHeight() - side) / 2, side, true);
		} else if (c.dungeonMap && !BossBars.fighting) {
			int top = y, under = map(g, mc, right, y, g.guiHeight() - 46 - y, false);
			// A big map leaves no room under it: then your team and the run stand to the left of it instead.
			int lines = (floor.isEmpty() ? 0 : 12) + team.size() * 11 + 2 + 8 * (roomLines().size() + 2 + (c.dungeonScore ? 2 : 0) + (c.dungeonTips ? 1 : 0) + puzzles.size());
			if (under > top && c.dungeonInfo && under + lines > low) { right -= under - top - 7 + 8; y = top + 2; } else y = under;
		}
		if (!c.dungeonInfo) return;
		Font f = mc.font;
		String where = floorName();
		if (!where.isEmpty()) { g.text(f, where, right - f.width(where), y, 0xFFFFD24A, true); y += 12; }
		for (Mate m : team) {
			if (y + 10 > low) return;
			String v = m.dead ? "DEAD" : m.health.isEmpty() ? "" : m.health + "\u2764", tag = m.kind.isEmpty() ? "" : m.kind.substring(0, 1);
			int room = 150 - 20 - f.width(v) - 6;
			String name = f.width(m.name) <= room ? m.name : f.plainSubstrByWidth(m.name, room - 4) + "..";
			int x = right - Math.max(96, 20 + f.width(name) + 6 + f.width(v));
			head(g, face(mc, m.name), x, y, 0xFF000000 | KINDS.getOrDefault(m.kind, 0x8C8494));
			if (m.dead) g.fill(x, y, x + 8, y + 8, 0xB0140E1A);
			g.text(f, tag, x + 12, y, 0xFF000000 | KINDS.getOrDefault(m.kind, 0xBFB6C8), true);
			g.text(f, name, x + 20, y, m.dead ? 0xFF8C8494 : 0xFFFFFFFF, true);
			g.text(f, v, right - f.width(v), y, m.dead ? 0xFFFF5F5F : 0xFFFF9A9A, true);
			y += 11;
		}
		if (!team.isEmpty()) y += 2;
		for (Object[] l : roomLines()) y = small(g, f, String.valueOf(l[0]), right, y, (Integer) l[1], low);      // the room you are in
		y = small(g, f, join(time, cleared.isEmpty() ? "" : "Cleared " + cleared), right, y, 0xFFEDE4F4, low);
		y = small(g, f, join(secrets.isEmpty() ? "" : "Secrets " + secrets, crypts.isEmpty() ? "" : "Crypts " + crypts, deaths.isEmpty() ? "" : "Deaths " + deaths), right, y, 0xFFCFC4DA, low);
		int score = GuiMod.config().dungeonScore || GuiMod.config().scoreSign ? score() : -1;
		if (frozen) reachSteady(score);                                      // a made-up run of the tests
		if (score >= 0 && GuiMod.config().dungeonScore) {
			long since = System.currentTimeMillis() - reachedAt;
			boolean blink = since < 4000 && since / 250 % 2 == 0;      // just reached S or S+
			y = small(g, f, "Score about " + score + " (" + Score.grade(score) + ")" + (since < 4000 ? " reached" : ""), right, y, blink ? 0xFFFFFFFF : Score.color(score), low);
			String missing = score < 300 ? scoreMissing() : "";
			if (!missing.isEmpty()) y = small(g, f, "For more points: " + missing, right, y, 0xFFA89CB6, low);
		}
		String next = GuiMod.config().dungeonTips ? next() : "";
		if (!next.isEmpty()) y = small(g, f, next, right, y, 0xFF8FD8F0, low);
		if (GuiMod.config().livid() && !Livid.line().isEmpty()) y = small(g, f, Livid.line(), right, y, Livid.TEXT[Livid.color()], low);
		for (String[] p : puzzles) {
			int col = p[1].equals("\u2714") ? 0xFF8FE36A : p[1].equals("\u2716") ? 0xFFFF7A6E : 0xFFFFD86B;
			y = small(g, f, p[1] + " " + p[0], right, y, col, low);
		}
	}

	private static String join(String... parts) {
		StringBuilder b = new StringBuilder();
		for (String p : parts) if (!p.isEmpty()) b.append(b.isEmpty() ? "" : "  \u00B7  ").append(p);
		return b.toString();
	}

	/** One line of small print, ending at the right edge. */
	private static int small(GuiGraphicsExtractor g, Font f, String s, int right, int y, int color, int low) {
		if (s.isEmpty() || y + 8 > low) return y;
		float k = Skin.fine();
		g.pose().pushMatrix();
		g.pose().translate(right - (float) Math.ceil(f.width(s) * k), y);
		g.pose().scale(k, k);
		g.text(f, s, 0, 0, color, true);
		g.pose().popMatrix();
		return y + 8;
	}

	/** For the automatic tests: a made-up run. */
	public static void testFeed(List<String> tab, List<String> side, String self) { frozen = false; feed(tab, side, self); frozen = true; }
	public static boolean testBoss() { return bossBegun; }
	public static void testEnd() { frozen = false; leave(); }
	public static String testTeam() { StringBuilder b = new StringBuilder(); for (Mate m : team) b.append(m.name).append(':').append(m.kind).append(':').append(m.dead ? "dead" : m.health).append(' '); return b.toString().trim() + " | " + time + " | " + cleared + " | " + secrets + " | " + crypts + " | " + deaths + " | " + puzzles.size(); }
	public static boolean testCleared(double x, double z) { return clearedAt(x, z); }
	public static boolean testKeyRoom(double x, double z) { return keyRoomAt(x, z); }
	/** For the tests: the rooms of this map that can drop the next key, each square as column and row. */
	public static String testKeyRooms(byte[] colors, int size, int phaseX, int phaseY, boolean wither, boolean blood, long... open) {
		java.util.Set<Long> doors = new java.util.HashSet<>();
		for (long o : open) doors.add(o);
		return new java.util.TreeSet<>(new KeyRooms(colors, size, phaseX, phaseY).find(doors, wither, blood)).stream().map(k -> (k >> 8) + "," + (k & 255)).collect(java.util.stream.Collectors.joining(" "));
	}
	public static boolean testMap() { return drawn; }
	/** The heads on the map as they were drawn last: name and place in pixels of Hypixel's map, and "exact" when your own head follows you. */
	public static String testScore() { int sc = score(); return floor + " " + roomsDone + " rooms -> " + sc + (sc >= 0 ? " " + Score.grade(sc) : "") + " | " + scoreMissing(); }
	public static String testSpots() { return String.join(" ", SPOTS) + (exact() ? " exact" : ""); }
	/** Only for the tests: numbers on rooms as the Secrets add-on would hand them over (x, y on the map, text, color, room size). */
	public static void testLabels(List<Object[]> labels) { Extras.testLabels = labels; }
	/** The signs on the map as they were drawn last: one letter each (? L B W G X, and a digit for the secrets left in a room), sorted. */
	/** The room pictures on the map as they were drawn last, sorted: e p t m f b for the kinds of room, and "p:water" for a puzzle known by name. */
	public static String testPictures() { return shownPictures; }
	public static String testSigns() { char[] c = shownSigns.toCharArray(); Arrays.sort(c); return new String(c); }
	/** How far the round map is turned right now, in degrees (0 = north is up). */
	public static int testTurn() { return Math.floorMod(Math.round((float) Math.toDegrees(turnNow)), 360); }
}
