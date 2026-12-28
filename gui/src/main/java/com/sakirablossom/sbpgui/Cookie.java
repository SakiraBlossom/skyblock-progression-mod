package com.sakirablossom.sbpgui;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Is the Cookie Buff on? Hypixel opens the quiver, the potion bag and the accessory bag by command only with it; "Your Bags" opens without. Only read from
 * the text under the player list ("Cookie Buff", then the time that is left or "Not active!"), or learned when Hypixel refuses a command.
 */
public final class Cookie {
	private static final Pattern BUFF = Pattern.compile("Cookie Buff\\s*\\n\\s*(\\S[^\\n]*)");
	/** These three open by command only with the buff. */
	static final Set<String> NEEDED = Set.of("accessories", "quiver", "potionbag");
	private static Boolean on = null;
	private static long asked = 0, refused = 0;

	private Cookie() {}

	/** The text under the player list changed. */
	public static void footer(String text) {
		Matcher m = BUFF.matcher(text == null ? "" : text.replaceAll("\u00A7.", ""));
		on = m.find() ? !m.group(1).startsWith("Not") : null;
	}

	/** Hypixel's answer right after a command that needs the buff. */
	public static void chat(String text) {
		String t = text.replaceAll("\u00A7.", "");
		if (t.contains("Cookie Buff") && !t.contains(": ") && System.currentTimeMillis() - asked < 3000) refused = System.currentTimeMillis();
	}

	/** The buff is off for sure. When we can't tell, the short command gets its try. */
	public static boolean off() { return on != null && !on || System.currentTimeMillis() - refused < 600_000 && (on == null || !on); }

	/** What a click on a bag button sends. */
	public static String bag(String command) { return NEEDED.contains(command) ? way(command) : command; }

	/** The command that really opens the bag: with the buff its own, without it "Your Bags". Still one click, one command. */
	public static String way(String command) { if (off()) return "bags"; asked = System.currentTimeMillis(); return command; }
}
