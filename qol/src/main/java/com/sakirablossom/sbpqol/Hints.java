package com.sakirablossom.sbpqol;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;

import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Small answers in your own chat to riddles an NPC asks. For now: Fetchur in the Dwarven Mines, who asks for a different item every
 * day in a riddle ("theyre yellow and see through"). When he has spoken, a line under his says which item he means.
 * Off until you switch it on. Nothing is sent to anyone; the line is only on your screen.
 */
public final class Hints {
	private Hints() {}

	private static final Pattern FETCHUR = Pattern.compile("^\\[NPC] Fetchur: (?:its|theyre|it's|they're) ([a-zA-Z, '\\-]+)$");
	/** His riddles and the item each one means. */
	private static final Map<String, String> WANTS = Map.ofEntries(
		Map.entry("yellow and see through", "Yellow Stained Glass (20 of it)"), Map.entry("circular and sometimes moves", "a Compass"), Map.entry("expensive minerals", "Mithril"),
		Map.entry("useful during celebrations", "a Firework Rocket"), Map.entry("hot and gives energy", "a Coffee (Cheap, Decent or Black)"), Map.entry("tall and can be opened", "any wooden Door or an Iron Door"),
		Map.entry("brown and fluffy", "Rabbit's Foot"), Map.entry("explosive but more than usual", "Superboom TNT"), Map.entry("wearable and grows", "a Pumpkin"),
		Map.entry("shiny and makes sparks", "Flint and Steel"), Map.entry("green and some dudes trade stuff for it", "Emeralds"), Map.entry("red and soft", "Red Wool"));
	private static String waiting;
	/** For the tests: the last answer given. */
	public static String testLast = "";

	/** What Fetchur means with a riddle line, or null when the line is none of his. */
	public static String fetchur(String line) {
		Matcher m = FETCHUR.matcher(line.replaceAll("\u00A7.", "").trim());
		return m.find() ? WANTS.get(m.group(1).trim().toLowerCase(Locale.ROOT)) : null;
	}

	/** A line arrives in the chat. The answer is written a moment later, so it stands under his line. */
	static void chat(String line) {
		if (!QolMod.config().fetchur || !QolMod.onSkyblock()) return;
		String item = fetchur(line);
		if (item != null) waiting = item;
	}

	static void tick(Minecraft mc) {
		if (waiting == null || mc.player == null) return;
		String item = waiting;
		waiting = null;
		testLast = item;
		String url = Wiki.url("Fetchur");
		mc.player.sendSystemMessage(Component.literal("\u00A7d[QOL] \u00A7fFetchur wants \u00A7e" + item + "\u00A7f. ").append(Component.literal("How many? (wiki)")
			.setStyle(Style.EMPTY.withColor(0x6FD8F2).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(URI.create(url))).withHoverEvent(new HoverEvent.ShowText(Component.literal(url))))));
	}
}
