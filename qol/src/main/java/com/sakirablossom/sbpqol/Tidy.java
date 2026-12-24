package com.sakirablossom.sbpqol;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Keeps lines out of the chat that only repeat what you just saw happen: "This ability is on cooldown", "You healed yourself", a
 * teleport pad saying where it took you. Each kind can be switched on its own. Nothing is answered or sent; a line is shown or not.
 */
public final class Tidy {
	private Tidy() {}

	/** One kind of line: its name on the settings page, what it covers, whether it is hidden unless you say otherwise, and how to know it. */
	public record Kind(String id, String label, String help, boolean byDefault, Pattern lines) {}

	private static final String NUM = "[\\d,.]+";
	static final Map<String, Kind> KINDS = new LinkedHashMap<>();
	private static void kind(String id, String label, String help, boolean byDefault, String lines) { KINDS.put(id, new Kind(id, label, help, byDefault, Pattern.compile(lines))); }
	static {
		kind("ability", "Abilities", "\"This ability is on cooldown\", \"No more charges\", \"There are blocks in the way!\" and the lines that say how much damage Implosion, Molten Wave or the Spirit Sceptre did.", true,
			"^(?:This ability is on cooldown for \\d+s\\.|No more charges, next one in \\d+s!|There are blocks in the way!|Your (?:Implosion|Molten Wave|Spirit Sceptre) hit \\d+ enem(?:y|ies) for " + NUM + " damage\\.)$");
		kind("heal", "Healing", "\"You healed yourself for ... health!\" and \"... healed you for ... health!\".", true,
			"^(?:You healed yourself for " + NUM + " health!|\\w{2,16} healed you for " + NUM + " health!)$");
		kind("pads", "Teleport pads", "\"Warped from the ... Teleport Pad to the ... Teleport Pad!\" on your island.", true,
			"^(?:Warped from the .+ Teleport Pad to the .+ Teleport Pad!|This Teleport Pad does not have a destination set!)$");
		kind("combo", "Kill combo", "\"+5 Kill Combo\" and \"Your Kill Combo has expired!\".", true,
			"^(?:\\+\\d+ Kill Combo.*|Your Kill Combo has expired! You reached a \\d+ Kill Combo!)$");
		kind("buffs", "Daily buffs", "The lines each new SkyBlock day about your Sky Mall, Lottery or Beekeeper buff. They tell you which buff you got, so they stay unless you hide them.", false,
			"^(?:New day! Your (?:Sky Mall|Lottery|Beekeeper) buff changed!|New buff: .+|You can disable this messaging by toggling .+ in your /hot[mf]!)$");
		kind("autopet", "Autopet", "\"Autopet equipped your ...! VIEW RULE\".", false, "^Autopet equipped your .+! VIEW RULE$");
		kind("digging", "Dungeonbreaker", "\"A mystical force prevents you from digging ...\" and \"You don't have enough charges to break this block right now!\".", false,
			"^(?:A mystical force prevents you .+!|You don't have enough charges to break this block right now!)$");
	}

	/** For the tests: how many lines were kept out so far. */
	public static int testHidden;

	static boolean hidden(Kind k) { Boolean b = QolMod.config().tidy.get(k.id()); return b == null ? k.byDefault() : b; }
	static void flip(Kind k) { QolMod.config().tidy.put(k.id(), !hidden(k)); }

	/** Should this line of chat stay out? Only in SkyBlock, and never a line a player wrote (those have a name and a colon in front). */
	public static boolean hide(String raw) {
		if (!QolMod.onSkyblock()) return false;
		String s = raw.replaceAll("\u00A7.", "").trim();
		if (s.isEmpty()) return false;
		for (Kind k : KINDS.values()) if (hidden(k) && k.lines().matcher(s).matches()) { testHidden++; return true; }
		return false;
	}
}
