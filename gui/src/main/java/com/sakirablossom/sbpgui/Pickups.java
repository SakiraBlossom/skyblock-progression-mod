package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A short list of what just went into or out of your bag. It only compares your own inventory with a moment ago. */
final class Pickups {
	private static final long STAYS = 3500, FADES = 700;
	private static final int MAX = 7;

	private static final class Entry { String name; ItemStack icon; long count; long at; boolean coin; }
	private static final List<Entry> LIST = new ArrayList<>();
	private static Map<String, Integer> before;
	private static Object level;
	/** The purse a moment ago, from Hypixel's sidebar. Not forgotten in menus, so buying something shows when you close the shop. */
	private static double purse = -1;

	private Pickups() {}

	static void look(Minecraft mc) {
		coins();
		// Moving things around in a menu is no pickup, and a new island starts from scratch.
		if (mc.player == null || !GuiMod.active() || !GuiMod.config().pickups || mc.gui.screen() != null || level != mc.level) { before = null; level = mc.level; return; }
		Map<String, Integer> now = new HashMap<>();
		Map<String, ItemStack> icons = new HashMap<>();
		var inv = mc.player.getInventory();
		for (int i = 0; i < 36; i++) {
			ItemStack st = inv.getItem(i);
			if (st.isEmpty() || i == 8) continue;                     // slot 9 is the SkyBlock menu
			String n = Items.name(st);
			now.merge(n, st.getCount(), Integer::sum);
			icons.putIfAbsent(n, st);
		}
		if (before != null) {
			Map<String, Integer> diff = new HashMap<>();
			now.forEach((n, c) -> { int d = c - before.getOrDefault(n, 0); if (d != 0) diff.put(n, d); });
			before.forEach((n, c) -> { if (!now.containsKey(n)) diff.put(n, -c); });
			if (diff.size() <= 9) diff.forEach((n, d) -> add(n, d, icons.get(n)));       // more at once is a reload, not a pickup
		}
		before = now;
	}

	private static void coins() {
		if (!GuiMod.active() || !GuiMod.config().pickups) { purse = -1; return; }
		double now;
		try { now = Side.purse.isEmpty() ? -1 : Double.parseDouble(Side.purse.replace(",", "")); } catch (NumberFormatException e) { return; }
		if (now < 0) return;
		long d = Math.round(now - purse);
		if (purse >= 0 && d != 0) {
			Entry e = put("Coins", d, null);
			e.coin = true;
		}
		purse = now;
	}

	private static void add(String name, long d, ItemStack icon) { put(name, d, icon); }

	private static Entry put(String name, long d, ItemStack icon) {
		for (Entry e : LIST) if (e.name.equals(name) && Long.signum(e.count) == Long.signum(d)) { e.count += d; e.at = System.currentTimeMillis(); return e; }
		Entry e = new Entry();
		e.name = name; e.count = d; e.at = System.currentTimeMillis(); e.icon = icon == null ? ItemStack.EMPTY : icon.copy();
		LIST.add(e);
		if (LIST.size() > MAX) LIST.removeFirst();
		return e;
	}

	static void draw(GuiGraphicsExtractor g, Minecraft mc) {
		long now = System.currentTimeMillis();
		LIST.removeIf(e -> now - e.at > STAYS + FADES || e.count == 0);
		int rows = 0, good = 0, bad = 0;
		for (var f : mc.player.getActiveEffects()) if (f.showIcon()) { if (f.getEffect().value().isBeneficial()) good++; else bad++; }
		rows = (good > 0 ? 1 : 0) + (bad > 0 ? 1 : 0);
		int y = 46 + rows * 26;                                // under the potion effects
		for (Entry e : LIST) {
			long age = now - e.at;
			float k = age < STAYS ? 1 : 1 - (float) (age - STAYS) / FADES;
			int al = (int) (255 * k), x = 9 - (int) ((1 - k) * 12);
			if (al < 10) continue;
			if (e.coin) { g.pose().pushMatrix(); g.pose().translate(x, y - 1); g.pose().scale(.625f, .625f); Skin.icon(g, Skin.Icon.COIN, 0, 0); g.pose().popMatrix(); }
			else if (!e.icon.isEmpty()) { g.pose().pushMatrix(); g.pose().translate(x, y - 1); g.pose().scale(.625f, .625f); g.item(e.icon, 0, 0); g.pose().popMatrix(); }
			Rarity r = Items.rarity(e.icon);
			String n = (e.count > 0 ? "+" : "") + String.format(java.util.Locale.ROOT, "%,d", e.count);
			g.text(mc.font, n, x + 13, y, al << 24 | (e.count > 0 ? 0x8FE36A : 0xFF7A6E), true);
			g.text(mc.font, e.name, x + 17 + mc.font.width(n), y, al << 24 | (e.coin ? 0xFFD54A : r == null ? 0xFFFFFF : Skin.mix(r.color, 0xFFFFFF, .25f)), true);
			y += 11;
		}
	}
}
