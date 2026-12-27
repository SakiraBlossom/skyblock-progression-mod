package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Health and mana as Hypixel shows them above the hotbar, e.g. "248/310❤     40❈ Defense     126/140✎ Mana". */
public final class Stats {
	// Hypixel uses its own icons (U+E010 health, U+E003 mana); the older ❤ and ✎ still work too.
	static final Pattern HEALTH = Pattern.compile("([\\d,]+)/([\\d,]+)[\u2764\uE010]");
	static final Pattern MANA = Pattern.compile("([\\d,]+)/([\\d,]+)[\u270E\uE003]");
	static final Pattern DEFENSE = Pattern.compile("([\\d,]+)[\u2748\uE008]");
	private static final Pattern SECRETS = Pattern.compile("^\\s*\\d{1,2}/\\d{1,2} Secrets\\s*$");
	private static final long FRESH_MS = 10_000;

	public int health, maxHealth, mana, maxMana, defense;
	private long healthAt, manaAt;

	public void read(String bar) {
		String s = bar.replaceAll("\u00A7.", "");
		long now = System.currentTimeMillis();
		Matcher m = HEALTH.matcher(s);
		if (m.find()) { health = num(m.group(1)); maxHealth = num(m.group(2)); healthAt = now; }
		m = DEFENSE.matcher(s);
		if (m.find()) defense = num(m.group(1));
		m = MANA.matcher(s);
		if (m.find()) { mana = num(m.group(1)); maxMana = num(m.group(2)); manaAt = now; }
	}

	/** The same text without the health and mana parts, because the bars show those, and without the defense when it has its own bar. Everything else stays. */
	public static String without(String bar, boolean defenseBar) { return without(bar, defenseBar, false); }
	/** With the dungeon map on, "4/7 Secrets" goes too: the map has the number that is left in every room. */
	public static String without(String bar, boolean defenseBar, boolean map) {
		StringBuilder out = new StringBuilder();
		for (String part : bar.split(" {2,}")) {
			String plain = part.replaceAll("\u00A7.", "");
			if (HEALTH.matcher(plain).find() || MANA.matcher(plain).find() || defenseBar && DEFENSE.matcher(plain).find() || map && SECRETS.matcher(plain).matches()) continue;
			if (out.length() > 0) out.append("     ");
			out.append(part);
		}
		return out.toString().trim();
	}

	public boolean knowsHealth() { return maxHealth > 0 && System.currentTimeMillis() - healthAt < FRESH_MS; }
	public boolean knowsMana() { return maxMana > 0 && System.currentTimeMillis() - manaAt < FRESH_MS; }

	/** 0..1. Uses the game's own hearts when they are more up to date than the text. */
	public float healthPart(Minecraft mc) {
		if (mc.player != null && mc.player.getMaxHealth() > 0) {
			float hearts = mc.player.getHealth() / mc.player.getMaxHealth();
			return Math.clamp(hearts, 0f, 1f);
		}
		return knowsHealth() ? Math.clamp((float) health / maxHealth, 0f, 1f) : 1f;
	}

	/** The number to show: follows the hearts between two updates; keeps extra (absorption) health. */
	public int healthNow(Minecraft mc) {
		return health > maxHealth ? health : Math.round(healthPart(mc) * maxHealth);
	}

	public float manaPart() { return knowsMana() ? Math.clamp((float) mana / maxMana, 0f, 1f) : 1f; }

	private static int num(String s) {
		try { return Integer.parseInt(s.replace(",", "")); } catch (NumberFormatException e) { return 0; }
	}
}
