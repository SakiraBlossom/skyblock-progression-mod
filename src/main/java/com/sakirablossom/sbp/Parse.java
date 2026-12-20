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

	/** "Wheat IX" in a "... Collections" menu -> ["Wheat", 9]. */
	public static Object[] collectionItem(String name) {
		Matcher m = Pattern.compile("^(.+?) ([IVXLCDM]+)$").matcher(name);
		if (!m.matches()) return null;
		int lvl = level(m.group(2));
		return lvl > 0 ? new Object[]{m.group(1), lvl} : null;
	}
}
