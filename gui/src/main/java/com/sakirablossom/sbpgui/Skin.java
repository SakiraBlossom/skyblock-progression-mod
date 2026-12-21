package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The hand-drawn themes. Pictures have two pixels per GUI pixel, so all sizes in the files are double. */
public enum Skin {
	BLOSSOM("Blossom", 0xFFF1E4, 0xE8B9C8, 0xFF9EC4, true, 0),
	GOLD("Gold", 0xFFF3CF, 0xD8BD7A, 0xFFD15C, true, 0),
	CRYSTAL("Crystal", 0xE9FFFB, 0x9ED6D8, 0x7FF0E4, true, 0),
	STORYBOOK("Storybook", 0x4A2B33, 0x8A5F4D, 0xC8453F, false, 0),
	// Unlocked with your rank on the chart, one per rank.
	MEADOW("Meadow", 0xF4FFE6, 0xBCD9A0, 0xC8F07A, true, 1),
	OCEAN("Ocean", 0xEBF5FF, 0xA3C2EE, 0x7FC4FF, true, 2),
	FROST("Frost", 0xF5FCFF, 0xB5D6EA, 0xC6F1FF, true, 3),
	AMETHYST("Amethyst", 0xF8EFFF, 0xCBABEC, 0xD79CFF, true, 4),
	HONEY("Honey", 0xFFF6DC, 0xE6C27D, 0xFFC93C, true, 5),
	EMBER("Ember", 0xFFF0E6, 0xE0A08A, 0xFF8A4A, true, 6),
	NIGHT("Blossom Night", 0xF3F0FF, 0xB4B2E2, 0xFF9EDB, true, 7),
	DRAGON("Dragon", 0xFFEEF0, 0xD99AA4, 0xFF5A68, true, 8),
	SUPERIOR("Starlight", 0xFFFDF2, 0xE0D6B8, 0xFFE98A, true, 9);

	/** Same order as in icons.png. */
	public enum Icon { STORAGE, ACCESSORY, SACKS, QUIVER, POTION, FISHING, CRAFTING, QUESTS, COLLECTIONS, SKILLS, RECIPES, PETS, WARDROBE, TRAVEL, CALENDAR, TRADES, MENU, COIN, BANK, CHARACTER, CLOSE, VANILLA, CHECK, LOCK }

	private static final Identifier ICONS = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/icons.png");
	public final String label;
	/** Text colors on this theme's panels. */
	public final int text, soft, accent;
	public final boolean dark;
	/** Rank on the chart that unlocks this theme: 0 = free, 1 = Apprentice ... 9 = Superior. */
	public final int rank;
	private final Identifier tex;

	Skin(String label, int text, int soft, int accent, boolean dark, int rank) {
		this.label = label; this.text = 0xFF000000 | text; this.soft = 0xFF000000 | soft; this.accent = 0xFF000000 | accent; this.dark = dark; this.rank = rank;
		tex = Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");
	}

	private static Skin current = BLOSSOM;
	public static Skin now() { return current; }
	public static void use(Skin s) { current = s; }
	public Skin next() { return values()[(ordinal() + 1) % values().length]; }

	/** Draws a part of the theme picture; x and y in GUI pixels, the rest in picture pixels. */
	private void part(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
		if (w > 0 && h > 0) g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, w / 2, h / 2, w, h, 256, 256);
	}

	/** Stretches a picture to any size: corners stay, edges and middle repeat. */
	private void nine(GuiGraphicsExtractor g, int x, int y, int w, int h, int u, int v, int sw, int sh, int c) {
		int W = w * 2, H = h * 2, mw = sw - 2 * c, mh = sh - 2 * c;
		for (int py = 0; py < H; ) {
			int sv, dh;
			if (py < c) { sv = v; dh = c; } else if (py >= H - c) { sv = v + sh - c; dh = c; } else { sv = v + c; dh = Math.min(mh, H - c - py); }
			for (int px = 0; px < W; ) {
				int su, dw;
				if (px < c) { su = u; dw = c; } else if (px >= W - c) { su = u + sw - c; dw = c; } else { su = u + c; dw = Math.min(mw, W - c - px); }
				part(g, x + px / 2, y + py / 2, su, sv, dw, dh);
				px += dw;
			}
			py += dh;
		}
	}

	public void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		nine(g, x, y, w, h, 0, 0, 96, 96, 24);
		int o = this == BLOSSOM ? 2 : this == STORYBOOK ? 3 : this == GOLD ? 2 : 1;
		part(g, x - o, y - o, 0, 144, 32, 32); part(g, x + w - 16 + o, y - o, 32, 144, 32, 32);
		part(g, x - o, y + h - 16 + o, 64, 144, 32, 32); part(g, x + w - 16 + o, y + h - 16 + o, 96, 144, 32, 32);
	}

	/** A calm panel with a thin frame, for everything around item slots. */
	public void soft(GuiGraphicsExtractor g, int x, int y, int w, int h) { nine(g, x, y, w, h, 0, 192, 48, 48, 12); }

	/** Ribbon for titles, 16 high. */
	public void plate(GuiGraphicsExtractor g, int x, int y, int w) { nine(g, x, y, w, 16, 192, 48, 64, 32, 20); }
	public void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) { nine(g, x, y, w, h, hover ? 144 : 96, 48, 48, 40, 8); }
	public void slot(GuiGraphicsExtractor g, int x, int y) { part(g, x, y, 96, 0, 36, 36); }
	public void bigSlot(GuiGraphicsExtractor g, int x, int y, boolean selected) { part(g, x, y, selected ? 176 : 132, 0, 44, 44); }
	public void arrow(GuiGraphicsExtractor g, int x, int y) { part(g, x, y, 160, 96, 44, 28); }
	public void divider(GuiGraphicsExtractor g, int x, int y, int w) { int c = 61 * 2; if (w * 2 >= c) part(g, x + w / 2 - 30, y, 0, 180, 122, 8); }

	/** Frame around a health or mana bar whose filled part starts 8 to the right and is "full" wide. */
	void barFrame(GuiGraphicsExtractor g, int x, int y, int full) {
		part(g, x, y, 0, 96, 40, 40);
		for (int px = 20; px < 6 + full; px += 8) part(g, x + px, y, 40, 96, Math.min(8, 6 + full - px) * 2, 40);
		part(g, x + 6 + full, y, 56, 96, 52, 40);
	}

	void heart(GuiGraphicsExtractor g, int x, int y, int rgb) { g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 108, 96, 12, 11, 24, 22, 256, 256, 0xFF000000 | lift(rgb)); }
	void drop(GuiGraphicsExtractor g, int x, int y, int rgb) { g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 136, 96, 10, 13, 20, 26, 256, 256, 0xFF000000 | lift(rgb)); }
	/** Defense shield, 16 x 16. */
	static void shield(GuiGraphicsExtractor g, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("skyblock-progression-gui", "textures/gui/tips.png"), x, y, 80, 232, 16, 16, 16, 16, 256, 256); }

	/** The picture is light gray, so the color needs a little more light. */
	private static int lift(int rgb) { return mix(rgb, 0xFFFFFF, .16f); }

	static int mix(int a, int b, float k) {
		int r = 0;
		for (int s = 0; s <= 16; s += 8) r |= Math.round(((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
		return r;
	}

	/** Ribbon text: dark on the two light ribbons. */
	public int ribbonText() { return this == FROST || this == SUPERIOR ? 0xFF2B3350 : 0xFFFFFFFF; }

	public static void icon(GuiGraphicsExtractor g, Icon i, int x, int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, y, i.ordinal() % 8 * 32, i.ordinal() / 8 * 32, 16, 16, 32, 32, 256, 128);
	}
}
