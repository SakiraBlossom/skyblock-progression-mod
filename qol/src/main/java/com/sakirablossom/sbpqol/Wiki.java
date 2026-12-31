package com.sakirablossom.sbpqol;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Point at an item in a menu and press the wiki key: a line appears in your chat with a link that looks the item up in the SkyBlock
 * wiki. The mod never opens your browser: you click the link yourself, and the game asks before it opens, as with any link in chat.
 */
public final class Wiki {
	private Wiki() {}

	static final String SEARCH = "https://hypixelskyblock.minecraft.wiki/w/Special:Search?search=";
	static KeyMapping key;
	/** For the tests: the last link that was put in the chat. */
	public static String testLast = "";

	/** What to look up for an item's name: without its stars and signs, a pet as "... Pet", a minion without its tier. */
	public static String term(String name, String firstLine, boolean book) {
		String s = name.replaceAll("\u00A7.", "").trim();
		if (book && s.equals("Enchanted Book") && !firstLine.isBlank()) s = firstLine.replaceAll(" (?:[IVXLCDM]+|\\d{1,2})$", "");
		boolean pet = s.matches("^\\[Lvl \\d+] .*");
		s = s.replaceAll("^\\[Lvl \\d+] ", "").replaceAll("[^\\p{L}\\p{N} '.\\-]", " ").replaceAll("\\s+", " ").trim();
		if (s.contains("Minion")) s = s.replaceAll(" (?:[IVXLCDM]+|\\d{1,2})$", "");
		return pet && !s.endsWith(" Pet") ? s + " Pet" : s;
	}

	public static String url(String term) { return SEARCH + URLEncoder.encode(term, StandardCharsets.UTF_8); }

	/** A key went down in a menu while the mouse was over an item. True when it was the wiki key and a link went into the chat. */
	public static boolean pressed(KeyEvent e, ItemStack st) {
		if (key == null || !QolMod.config().wiki || !QolMod.onSkyblock() || st.isEmpty() || !key.matches(e)) return false;
		var lore = st.get(DataComponents.LORE);
		String first = lore == null || lore.lines().isEmpty() ? "" : lore.lines().get(0).getString().replaceAll("\u00A7.", "").trim();
		String term = term(st.getHoverName().getString(), first, BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().equals("enchanted_book"));
		if (term.isEmpty()) return false;
		String url = url(term);
		testLast = url;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.sendSystemMessage(Component.literal("\u00A7d[QOL] \u00A7fWiki: ").append(Component.literal(term + " (click to open)")
			.setStyle(Style.EMPTY.withColor(0x6FD8F2).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(URI.create(url))).withHoverEvent(new HoverEvent.ShowText(Component.literal(url))))));
		return true;
	}
}
