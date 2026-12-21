package com.sakirablossom.dubbing;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One thing a character says: "[NPC] Jerry: Hello!", and the same for [BOSS] and [CROWD] Your own name becomes {player}, so everybody gets the same file name. */
public record Line(String npc, String text) {
	private static final Pattern SPOKEN = Pattern.compile("^\\[(?:NPC|BOSS|CROWD)] ([^:]{1,40}): (.+)$");

	public static Line of(String chat, String player) {
		Matcher m = SPOKEN.matcher(chat.replaceAll("\u00A7.", "").trim());
		if (!m.find()) return null;
		String t = m.group(2).trim();
		if (!player.isEmpty()) t = t.replaceAll("\\b" + Pattern.quote(player) + "\\b", "{player}");
		return new Line(m.group(1).trim(), t);
	}

	static String slug(String s) { return s.toLowerCase(Locale.ROOT).replace("{player}", "").replaceAll("['\u2019]", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", ""); }

	/** For example "jerry/hello-there-friend_3fa9.wav": first words of the line and a short code that keeps lines apart. */
	public String file() {
		String[] w = slug(text).split("-");
		String start = String.join("-", java.util.Arrays.copyOf(w, Math.min(6, w.length)));
		return slug(npc) + "/" + start + "_" + String.format("%04x", text.toLowerCase(Locale.ROOT).hashCode() & 0xFFFF) + ".wav";
	}
}
