package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small helpers for items: names, descriptions, rarity color and progress. */
final class Items {
	private static final Pattern PERCENT = Pattern.compile("([\\d.]+)%");
	/** Minecraft's color codes 0-f. */
	private static final int[] CLASSIC = {0, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};
	private static final Pattern RARITY = Pattern.compile("\\b(?:UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SUPREME|SPECIAL)\\b");
	private record Info(int glow, float progress) {}
	private static final Map<ItemStack, Info> CACHE = new IdentityHashMap<>();

	private Items() {}

	static String name(ItemStack st) { return st.getHoverName().getString().replaceAll("\u00A7.", "").trim(); }

	static List<String> lore(ItemStack st) {
		List<String> out = new ArrayList<>();
		var lore = st.get(DataComponents.LORE);
		if (lore != null) for (Component c : lore.lines()) out.add(c.getString().replaceAll("\u00A7.", ""));
		return out;
	}

	/** Nameless black glass panes that menus use as empty background. */
	static boolean filler(ItemStack st) {
		return !st.isEmpty() && BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().equals("black_stained_glass_pane") && name(st).isEmpty();
	}

	private static Info info(ItemStack st) {
		if (CACHE.size() > 400) CACHE.clear();
		return CACHE.computeIfAbsent(st, s -> {
			float p = -1;
			for (String l : lore(s)) if (l.contains("Progress")) { Matcher m = PERCENT.matcher(l); if (m.find()) { try { p = Math.clamp(Float.parseFloat(m.group(1)) / 100f, 0f, 1f); } catch (NumberFormatException e) { /* not a number */ } break; } }
			return new Info(rarity(s) ? color(s.getHoverName()) : -1, p);
		});
	}

	/** Real items end with their rarity; menu buttons don't. */
	private static boolean rarity(ItemStack st) {
		List<String> l = lore(st);
		for (int i = l.size() - 1; i >= 0; i--) if (!l.get(i).isBlank()) return RARITY.matcher(l.get(i)).find();
		return false;
	}

	/** Color of the item's name (its rarity), or -1. */
	private static int color(Component c) {
		if (c.getStyle().getColor() != null) return c.getStyle().getColor().getValue();
		for (Component s : c.getSiblings()) { int k = color(s); if (k >= 0) return k; }
		Matcher m = Pattern.compile("\u00A7([0-9a-f])").matcher(c.getString());
		return m.find() ? CLASSIC[Integer.parseInt(m.group(1), 16)] : -1;
	}

	/** Soft light in the item's rarity color behind it. White and gray names get none. */
	static void glow(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
		if (st.isEmpty()) return;
		int c = info(st).glow();
		if (c < 0 || c == 0xFFFFFF || c == 0xAAAAAA || c == 0x555555) return;
		g.fillGradient(x, y, x + 16, y + 16, 0x12000000 | c, 0x70000000 | c);
	}

	/** Progress in the description (0..1), or -1. */
	static float part(ItemStack st) { return st.isEmpty() ? -1 : info(st).progress(); }

	/** A small bar for everything that shows "Progress ...%" in its description: skills, collections, slayers and more. */
	static void progress(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
		if (st.isEmpty()) return;
		float p = info(st).progress();
		if (p < 0) return;
		g.fill(x + 1, y + 13, x + 15, y + 16, 0xFF1C1622);
		int w = Math.round(12 * p);
		if (w > 0) { g.fill(x + 2, y + 14, x + 2 + w, y + 15, p >= 1 ? 0xFFFFD15C : 0xFF7CCB4A); }
	}
}
