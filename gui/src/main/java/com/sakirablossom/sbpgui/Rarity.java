package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** SkyBlock's item rarities. Each one has its own color, and the higher ones get fancier frames, so they differ in shape too. */
public enum Rarity {
	COMMON("Common", 0xD8D8E0), UNCOMMON("Uncommon", 0x5BE05B), RARE("Rare", 0x5B7CFF), EPIC("Epic", 0xB04CF0), LEGENDARY("Legendary", 0xFFB01F),
	MYTHIC("Mythic", 0xFF6BE8), DIVINE("Divine", 0x5BE8FF), ULTIMATE("Ultimate", 0xC02020), SPECIAL("Special", 0xFF5A5A), VERY_SPECIAL("Very Special", 0xFF3B6B);

	private static final Pattern LINE = Pattern.compile("^(?:\\S )?(?:SHINY )?(COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|ULTIMATE|SUPREME|VERY SPECIAL|SPECIAL)(?: [A-Z' ]+)?(?: \\S)?$");
	public final String label;
	public final int color;

	Rarity(String label, int color) { this.label = label; this.color = color; }

	/** Reads the rarity line at the end of the description ("LEGENDARY SWORD"). Null for menu buttons and vanilla items. */
	static Rarity of(List<String> lore) {
		for (int i = lore.size() - 1; i >= 0; i--) {
			Matcher m = LINE.matcher(lore.get(i).trim());
			if (m.find()) return m.group(1).equals("SUPREME") ? DIVINE : valueOf(m.group(1).replace(' ', '_'));
		}
		return null;
	}

	/** The place behind a 16 x 16 item: colored light, and a frame that gets richer with the rarity. */
	void slot(GuiGraphicsExtractor g, int x, int y) {
		int c = 0xFF000000 | color, soft = 0x90000000 | color, n = ordinal();
		if (this != COMMON) g.fillGradient(x, y, x + 16, y + 16, 0x18000000 | color, 0x80000000 | color);
		if (this == COMMON) { corners(g, x, y, 1, 0xA0D8D8E0); return; }
		if (n <= RARE.ordinal()) { g.fill(x - 1, y + 16, x + 17, y + 17, c); if (this == RARE) corners(g, x, y, 4, c); return; }
		// Epic and better: a full frame
		g.outline(x - 1, y - 1, 18, 18, this == EPIC ? soft : c);
		corners(g, x, y, 5, c);
		if (n < LEGENDARY.ordinal()) return;
		int light = 0xFF000000 | Skin.mix(color, 0xFFFFFF, .65f);
		diamond(g, x - 1, y - 1, light); diamond(g, x + 16, y - 1, light); diamond(g, x - 1, y + 16, light); diamond(g, x + 16, y + 16, light);
		// a glint that walks around the frame
		int at = (int) (System.currentTimeMillis() / 45 % 144);
		for (int k = 0; k < (n >= MYTHIC.ordinal() ? 2 : 1); k++) glint(g, x - 1, y - 1, (at + k * 34) % 144);
	}

	private static void glint(GuiGraphicsExtractor g, int x, int y, int at) {
		if (at >= 68) return;
		for (int i = 0; i < 4; i++) {
			int p = Math.floorMod(at - i, 68), side = p / 17, q = p % 17, px = side == 0 ? q : side == 1 ? 17 : side == 2 ? 17 - q : 0, py = side == 0 ? 0 : side == 1 ? q : side == 2 ? 17 : 17 - q;
			g.fill(x + px, y + py, x + px + 1, y + py + 1, 0xFFFFFF | (0xE0 - i * 0x34) << 24);
		}
	}

	private static void diamond(GuiGraphicsExtractor g, int x, int y, int c) { g.fill(x, y - 1, x + 1, y + 2, c); g.fill(x - 1, y, x + 2, y + 1, c); }

	private static void corners(GuiGraphicsExtractor g, int x, int y, int l, int c) {
		int a = x - 1, b = y - 1, d = x + 17, e = y + 17;
		g.fill(a, b, a + l, b + 1, c); g.fill(a, b, a + 1, b + l, c); g.fill(d - l, b, d, b + 1, c); g.fill(d - 1, b, d, b + l, c);
		g.fill(a, e - 1, a + l, e, c); g.fill(a, e - l, a + 1, e, c); g.fill(d - l, e - 1, d, e, c); g.fill(d - 1, e - l, d, e, c);
	}
}
