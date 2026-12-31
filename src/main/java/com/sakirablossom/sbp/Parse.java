package com.sakirablossom.sbp;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure text reading (no game classes), so it can be tested on its own. */
public final class Parse {
	public static final Set<String> ALL_SKILLS = Set.of("farming", "mining", "combat", "foraging", "fishing", "enchanting", "alchemy", "taming", "carpentry", "runecrafting", "social", "hunting");

	// ---------- chat ----------
	public static final Pattern PROFILE_MSG = Pattern.compile("^You are playing on profile: (\\S+)(.*)$");
	public static final Pattern PROFILE_ID = Pattern.compile("^Profile ID: ([0-9a-fA-F-]{32,36})\\s*$");
	private static final Pattern LEVEL_TOKEN = Pattern.compile("^([IVXLCDM]+|\\d+)$");

	/** "SKILL LEVEL UP Farming XIV➜XV" -> ["farming", 15]; null if the line isn't one. Anchored at the start, so player chat can't fake it. */
	public static Object[] skillLevelUp(String line) {
		String t = line.trim();
		if (!t.startsWith("SKILL LEVEL UP ")) return null;
		String[] w = t.substring(15).replace("\u279C", " ").replace("->", " ").trim().split("\\s+");
		if (w.length < 2) return null;
		String skill = w[0].toLowerCase(Locale.ROOT);
		int lvl = level(w[w.length - 1]);
		return ALL_SKILLS.contains(skill) && lvl > 0 ? new Object[]{skill, lvl} : null;
	}

	/** "COLLECTION LEVEL UP Raw Chicken V➜VI" -> ["Raw Chicken", 6]; null if the line isn't one. */
	public static Object[] collectionLevelUp(String line) {
		String t = line.trim();
		if (!t.startsWith("COLLECTION LEVEL UP ")) return null;
		String[] w = t.substring(20).replace("\u279C", " ").replace("->", " ").trim().split("\\s+");
		StringBuilder name = new StringBuilder();
		int i = 0;
		for (; i < w.length && !LEVEL_TOKEN.matcher(w[i]).matches(); i++) name.append(i == 0 ? "" : " ").append(w[i]);
		if (i == w.length || name.isEmpty()) return null;
		int lvl = level(w[w.length - 1]);
		return lvl > 0 ? new Object[]{name.toString(), lvl} : null;
	}

	/** Roman numeral or number -> int (0 if neither). */
	public static int level(String s) {
		if (s == null || s.isEmpty()) return 0;
		if (s.chars().allMatch(Character::isDigit)) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 0; } }
		int total = 0, prev = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) { case 'I' -> 1; case 'V' -> 5; case 'X' -> 10; case 'L' -> 50; case 'C' -> 100; case 'D' -> 500; case 'M' -> 1000; default -> -1; };
			if (v < 0) return 0;
			total += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return total;
	}

	/** "Farming XXV" in the Skills menu -> ["farming", 25]. */
	public static Object[] skillItem(String name) {
		Matcher m = Pattern.compile("^([A-Za-z]+) ([IVXLCDM]+|\\d+)$").matcher(name);
		if (!m.matches()) return null;
		String skill = m.group(1).toLowerCase(Locale.ROOT);
		int lvl = level(m.group(2));
		return ALL_SKILLS.contains(skill) && lvl > 0 ? new Object[]{skill, lvl} : null;
	}

	// ---------- slayers ----------
	private static final Pattern SLAYER_SIDE = Pattern.compile("^(Revenant Horror|Atoned Horror|Tarantula Broodfather|Conjoined Brood|Sven Packmaster|Voidgloom Seraph|Inferno Demonlord|Riftstalker Bloodfiend|Bloodfiend) (V|IV|III|II|I|[1-5])$");
	private static final Pattern SLAYER_LVL = Pattern.compile("^(Wolf|Zombie|Spider|Enderman|Blaze|Vampire) Slayer LVL (\\d) - (?:Next LVL in [\\d,]+ XP!|LVL MAXED OUT!)$");
	private static final Pattern SLAYER_UP = Pattern.compile("^LVL UP! \\S+ (Wolf|Zombie|Spider|Enderman|Blaze|Vampire) Slayer LVL (\\d)!?$");

	private static String slayerKey(String boss) {
		if (boss.contains("Horror")) return "zombie";
		if (boss.contains("Brood")) return "spider";
		if (boss.startsWith("Sven")) return "wolf";
		if (boss.startsWith("Voidgloom")) return "enderman";
		if (boss.startsWith("Inferno")) return "blaze";
		return "vampire";
	}

	/** Sidebar line "Revenant Horror IV" while a slayer quest runs -> ["zombie", 4]; null for other lines. */
	public static Object[] slayerQuest(String sidebarLine) {
		Matcher m = SLAYER_SIDE.matcher(sidebarLine.trim());
		return m.matches() ? new Object[]{slayerKey(m.group(1)), level(m.group(2))} : null;
	}

	/** "Zombie Slayer LVL 6 - Next LVL in 3,560 XP!" or "LVL UP! ➜ Zombie Slayer LVL 7!" -> ["zombie", 7]. The whole line must be it, so player chat can't fake it. */
	public static Object[] slayerLevel(String line) {
		String t = line.trim();
		Matcher m = SLAYER_LVL.matcher(t);
		if (!m.matches()) { m = SLAYER_UP.matcher(t); if (!m.matches()) return null; }
		return new Object[]{m.group(1).toLowerCase(Locale.ROOT), Integer.parseInt(m.group(2))};
	}

	/** "started" when a slayer quest begins, "slain" when its boss is down, "" for other lines. */
	public static String slayerEvent(String line) {
		return switch (line.trim()) {
			case "SLAYER QUEST STARTED!" -> "started";
			case "NICE! SLAYER BOSS SLAIN!", "SLAYER QUEST COMPLETE!" -> "slain";
			default -> "";
		};
	}

	// ---------- dungeons ----------
	private static final Pattern FLOOR = Pattern.compile("The Catacombs \\(([EFM])(\\d?)\\)");
	private static final Pattern DEFEATED = Pattern.compile("^\u2620 Defeated (.+) in \\d+m \\d+s(?: \\(NEW RECORD!\\))?$");
	private static final Pattern CLASS = Pattern.compile("^\\[\\d+] (?:\\[[^\\]]+] )?(\\w{2,16})\\b.*\\((Healer|Mage|Berserk|Archer|Tank) ([IVXLCDM]+|\\d+)\\)$");

	/** Sidebar line with "The Catacombs (F3)" -> "F3" ("E" for the entrance, "M5" for master mode); "" for other lines. */
	public static String floor(String sidebarLine) {
		Matcher m = FLOOR.matcher(sidebarLine);
		return m.find() ? m.group(1) + m.group(2) : "";
	}

	/** "☠ Defeated The Professor in 05m 12s" at the end of a run -> 3 (the floor of that boss); 0 for the entrance, other bosses and other lines. */
	public static int floorCleared(String line) {
		Matcher m = DEFEATED.matcher(line.trim());
		if (!m.matches()) return 0;
		String boss = m.group(1);
		if (boss.equals("Bonzo")) return 1;
		if (boss.equals("Scarf")) return 2;
		if (boss.equals("The Professor")) return 3;
		if (boss.equals("Thorn")) return 4;
		if (boss.equals("Livid")) return 5;
		if (boss.equals("Sadan")) return 6;
		return boss.contains("Necron") ? 7 : 0;
	}

	/** Your own line in the player list of a dungeon, "[212] [MVP+] You (Mage XXIV)" -> ["mage", 24]; null for other lines and other players. */
	public static Object[] classLine(String tabLine, String myName) {
		Matcher m = CLASS.matcher(tabLine.trim());
		if (!m.matches() || !m.group(1).equals(myName)) return null;
		int lvl = level(m.group(3));
		return lvl > 0 ? new Object[]{m.group(2).toLowerCase(Locale.ROOT), lvl} : null;
	}

	// ---------- SkyBlock level, minions, places ----------
	private static final Pattern SB_LEVEL = Pattern.compile("^Level \\d+ \\S+ \\[(\\d+)]$");
	/** Your own line in the player list, "[212] \u2665 [MVP+] You" (emblem and rank only if you have them) -> 212; 0 for other lines and other players. */
	private static final Pattern TAB_LEVEL = Pattern.compile("^\\[(\\d{1,3})] (?:[^\\sA-Za-z0-9_\\[]{1,3} )?(?:\\[[A-Z+]+] )?([A-Za-z0-9_]{1,16})(?: .*)?$");
	public static int tabLevel(String tabLine, String myName) {
		Matcher m = TAB_LEVEL.matcher(tabLine.trim());
		return !myName.isEmpty() && m.matches() && m.group(2).equals(myName) ? Integer.parseInt(m.group(1)) : 0;
	}
	/** In the SkyBlock Menu: "Your SkyBlock Level: [85]" -> 85; 0 for other lines. */
	private static final Pattern MENU_LEVEL = Pattern.compile("^(?:Your )?SkyBlock Level: ?\\[?(\\d{1,3})]?$");
	public static int menuLevel(String loreLine) {
		Matcher m = MENU_LEVEL.matcher(loreLine.trim());
		return m.matches() ? Integer.parseInt(m.group(1)) : 0;
	}
	private static final Pattern MINION_TAB = Pattern.compile("^\\d+x (.+) ([XVI]+|\\d{1,2}) \\[.*]$"), MINION_ITEM = Pattern.compile("^(.+) Minion ([IVXLCDM]+|\\d{1,2})$");
	private static final Pattern AREA = Pattern.compile("^Area: (.+)$");

	/** The line after "SKYBLOCK LEVEL UP": "Level 26 ➡ [27]" -> 27; 0 for other lines. */
	public static int skyblockLevel(String line) {
		Matcher m = SB_LEVEL.matcher(line.trim());
		return m.matches() ? Integer.parseInt(m.group(1)) : 0;
	}

	/** A minion in the player list of your island, "2x Cobblestone XI [ACTIVE]" -> ["Cobblestone", 11]. */
	public static Object[] minionTab(String tabLine) {
		Matcher m = MINION_TAB.matcher(tabLine.trim());
		if (!m.matches()) return null;
		int t = level(m.group(2));
		return t > 0 ? new Object[]{m.group(1), t} : null;
	}

	private static final Pattern PET_ITEM = Pattern.compile("^\\[Lvl (\\d+)] (.+)$"), MYTHIC = Pattern.compile("^(?:\\S )?MYTHIC\\b.*");

	/** A pet as the game names it, "[Lvl 87] Mooshroom Cow" -> ["Mooshroom Cow", 87]; signs after the name (a skin's star) are dropped. */
	public static Object[] petItem(String itemName) {
		Matcher m = PET_ITEM.matcher(itemName.trim());
		if (!m.matches()) return null;
		String name = m.group(2).replaceAll("[^\\p{L}\\p{N} '\\-]", "").trim();
		int lvl = level(m.group(1));
		return name.isEmpty() || lvl <= 0 ? null : new Object[]{name, lvl};
	}

	/** Does an item's description say it is MYTHIC? (The rarity stands on a line of its own, sometimes with one sign in front.) */
	public static boolean mythic(java.util.List<String> lore) {
		for (String l : lore) if (MYTHIC.matcher(l.trim()).matches()) return true;
		return false;
	}

	/** A minion item you hold, "Cobblestone Minion IV" -> ["Cobblestone", 4]. */
	public static Object[] minionItem(String itemName) {
		Matcher m = MINION_ITEM.matcher(itemName.trim());
		if (!m.matches()) return null;
		int t = level(m.group(2));
		return t > 0 ? new Object[]{m.group(1), t} : null;
	}

	/** "Area: Dwarven Mines" in the player list -> "Dwarven Mines"; "" for other lines. */
	public static String area(String tabLine) {
		Matcher m = AREA.matcher(tabLine.trim());
		return m.matches() ? m.group(1).trim() : "";
	}

	/** "Wheat IX" in a "... Collections" menu -> ["Wheat", 9]. With Hypixel's setting "Roman Numerals" off it says "Wheat 9". */
	public static Object[] collectionItem(String name) {
		Matcher m = Pattern.compile("^(.+?) ([IVXLCDM]+|\\d{1,3})$").matcher(name);
		if (!m.matches()) return null;
		int lvl = level(m.group(2));
		return lvl > 0 ? new Object[]{m.group(1), lvl} : null;
	}
}
