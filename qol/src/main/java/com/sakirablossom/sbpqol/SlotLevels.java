package com.sakirablossom.sbpqol;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small number in the corner of a slot for everything that carries a level in its name: a pet ("[Lvl 87] Wolf" shows 87), a minion,
 * a skill or a collection ("Farming XXV" shows 25), a potion, an enchanted book. Nothing new is found out: the number is already in
 * the item's name, it just can be read without hovering.
 */
public final class SlotLevels {
	private SlotLevels() {}

	private static final Pattern PET = Pattern.compile("^\\[Lvl (\\d+)] "), ENDS = Pattern.compile(" ([IVXLCDM]+)$"), POTION = Pattern.compile(" ([IVXLCDM]+) (?:Splash )?Potion$"),
		ROMAN = Pattern.compile("^M{0,3}(?:CM|CD|D?C{0,3})(?:XC|XL|L?X{0,3})(?:IX|IV|V?I{0,3})$");
	private static final Map<ItemStack, String> SEEN = new IdentityHashMap<>();

	/** A Roman numeral as a number, or 0 when it is none. */
	static int roman(String s) {
		if (s.isEmpty() || !ROMAN.matcher(s).matches()) return 0;
		int n = 0, last = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) { case 'I' -> 1; case 'V' -> 5; case 'X' -> 10; case 'L' -> 50; case 'C' -> 100; case 'D' -> 500; default -> 1000; };
			if (v < last) n -= v; else { n += v; last = v; }
		}
		return n;
	}

	/**
	 * The level to show for an item, from its name (and for an enchanted book the first line of its description). Empty: none.
	 * A golden number (the text starts with !) is a pet at its highest level.
	 */
	public static String of(String name, String firstLine, boolean book) {
		Matcher m = PET.matcher(name);
		if (m.find()) return (m.group(1).equals("100") || m.group(1).equals("200") ? "!" : "") + m.group(1);
		if (book && name.equals("Enchanted Book")) { m = ENDS.matcher(firstLine); return m.find() && roman(m.group(1)) > 0 ? String.valueOf(roman(m.group(1))) : ""; }
		m = POTION.matcher(name);
		if (!m.find()) m = ENDS.matcher(name);
		else m.reset();
		// a lone C, D or M at the end is a letter ("Vitamin C"), not a level; a lone L is level 50
		if (m.find() && !m.group(1).matches("[CDM]")) { int n = roman(m.group(1)); if (n > 0 && n <= 500 && name.length() > m.group(1).length() + 3) return String.valueOf(n); }
		return "";
	}

	private static String clean(Component c) { return c.getString().replaceAll("\u00A7.", "").trim(); }

	private static String of(ItemStack st) {
		if (SEEN.size() > 600) SEEN.clear();
		return SEEN.computeIfAbsent(st, s -> {
			var lore = s.get(DataComponents.LORE);
			String first = lore == null || lore.lines().isEmpty() ? "" : clean(lore.lines().get(0));
			return of(clean(s.getHoverName()), first, BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals("enchanted_book"));
		});
	}

	/** Drawn over a slot of an open menu, after its item. */
	public static void draw(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
		if (st.isEmpty() || !QolMod.config().slotLevels || !QolMod.onSkyblock()) return;
		String level = of(st);
		if (level.isEmpty()) return;
		boolean gold = level.startsWith("!");
		if (gold) level = level.substring(1);
		Minecraft mc = Minecraft.getInstance();
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(.75f, .75f);
		int wide = mc.font.width(level);
		g.fill(-1, -1, wide + 1, 8, 0xB0101016);                              // a small dark plate, so the number reads on any item
		g.text(mc.font, level, 0, 0, gold ? 0xFFFFC531 : 0xFFFFFFFF, false);
		g.pose().popMatrix();
	}
}
