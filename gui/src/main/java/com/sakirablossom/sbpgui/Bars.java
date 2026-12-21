package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws the health and mana bars pixel by pixel (own art, no texture files). A bar is 20 high; its width follows the length setting. */
public final class Bars {
	public static final int HEIGHT = 20;

	/** Bar length: ten segments of this many pixels. */
	public enum Length {
		SHORT("Short", 11), NORMAL("Normal", 16), LONG("Long", 21);
		public final String label;
		final int seg;
		Length(String label, int seg) { this.label = label; this.seg = seg; }
		public Length next() { return values()[(ordinal() + 1) % values().length]; }
	}

	/** Segment size that still fits into the given width. */
	public static int fit(Length l, int room) { return Math.clamp((room - 30) / 10, 11, l.seg); }
	public static int width(int seg) { return 30 + 10 * seg; }
	/** Middle of the filled part, where the number goes. */
	public static int middle(int seg) { return 8 + 5 * seg; }

	public enum Style {
		FRAMED("Framed"), HEARTS("Hearts");
		public final String label;
		Style(String label) { this.label = label; }
		public Style next() { return values()[(ordinal() + 1) % values().length]; }
	}

	/** Looks that come with more maximum health. */
	public enum Look {
		ROSE("Rose", 0, 0xE8435A), EMBER("Ember", 500, 0xF0782A), HONEY("Honey", 1000, 0xF2BD2E),
		BLOSSOM("Blossom", 2000, 0xFF7FB4), STARLIGHT("Starlight", 5000, 0x9A6BF0), PRISMATIC("Prismatic", 10000, 0xEC5FD2);
		public final String label;
		public final int from;
		final int color;
		Look(String label, int from, int color) { this.label = label; this.from = from; this.color = color; }
		public static Look of(int maxHealth) {
			Look best = ROSE;
			for (Look l : values()) if (maxHealth >= l.from) best = l;
			return best;
		}
	}

	/** Looks that come with more maximum mana. */
	public enum ManaLook {
		DROP("Drop", 0, 0x3F8DF0), TIDE("Tide", 500, 0x22B8C4), FROST("Frost", 1000, 0x8FD0F5),
		MOONLIGHT("Moonlight", 2500, 0x5661DE), STORM("Storm", 5000, 0x8A4DF0), COSMIC("Cosmic", 10000, 0x5B3FD6);
		public final String label;
		public final int from;
		final int color;
		ManaLook(String label, int from, int color) { this.label = label; this.from = from; this.color = color; }
		public static ManaLook of(int maxMana) {
			ManaLook best = DROP;
			for (ManaLook l : values()) if (maxMana >= l.from) best = l;
			return best;
		}
	}

	private static final int HOLE = 0x140E1A, DEAD = 12;

	private Bars() {}

	/** How far the low health look is: 0 = healthy, 1 = fully dark red. */
	public static float drain(float part, int fadeStart) {
		float start = fadeStart / 100f;
		return Math.clamp((start - part) / (start * .85f), 0f, 1f);
	}

	/** numberWidth: how wide the number on the bar is, so stars and flames keep that spot free (0 = no number). */
	public static void health(GuiGraphicsExtractor g, int x, int y, int seg, Style style, Look look, float part, int fadeStart, int numberWidth) {
		draw(g, x, y, seg, style, look, ManaLook.DROP, part, drain(part, fadeStart), true, numberWidth);
	}

	public static void mana(GuiGraphicsExtractor g, int x, int y, int seg, Style style, ManaLook look, float part, int numberWidth) {
		draw(g, x, y, seg, style, Look.ROSE, look, part, 0, false, numberWidth);
	}

	private static void draw(GuiGraphicsExtractor g, int ox, int oy, int seg, Style st, Look look, ManaLook mana, float part, float k, boolean hp, int numberWidth) {
		part = Math.clamp(part, 0f, 1f);
		int tier = hp ? look.ordinal() : mana.ordinal();
		if (st == Style.HEARTS) { hearts(g, ox + width(seg) - 140, oy, tier, part, k, hp); return; }

		// dark glass, then the liquid of this level; it empties from the left and slowly flows
		int full = 10 * seg, x0 = ox + 8, x1 = x0 + full, y0 = oy + 5;
		g.fill(x0, y0, x1, y0 + 10, 0xFF000000 | HOLE);
		g.fill(x0, y0 + 7, x1, y0 + 10, 0xFF241A2E);
		int fx = x1 - (part <= 0 ? 0 : Math.max(1, Math.round(full * part)));
		int flow = (int) (System.currentTimeMillis() / 140 % 64);
		Skin.liquid(g, fx, y0, x1 - fx, tier + (hp ? 0 : 6), fx - x0 - flow, 1);
		if (k > 0) Skin.liquid(g, fx, y0, x1 - fx, DEAD, fx - x0, k);
		if (numberWidth > 0) { int m = ox + middle(seg), a = Math.max(x0, m - numberWidth / 2 - 3), b = Math.min(x1, m + numberWidth / 2 + 3); g.fill(a, y0 + 1, b, y0 + 9, 0x48100814); }
		for (int i = 1; i < 10; i++) { int x = x0 + i * seg; g.fill(x, y0, x + 1, y0 + 3, 0x70100814); g.fill(x, y0 + 8, x + 1, y0 + 10, 0x70100814); }
		if (fx < x1 && fx > x0) { g.fill(fx, y0, fx + 1, y0 + 10, 0xFFFFFFFF); g.fill(fx + 1, y0, fx + 2, y0 + 10, 0x80FFFFFF); g.fill(fx - 1, y0 + 1, fx, y0 + 9, 0x50FFFFFF); }

		// the frame of the theme, with the heart or drop of this level in its round end piece
		Skin.now().barFrame(g, ox, oy, full);
		int cx = x1 + 3, cy = oy + (hp ? 3 : 2);
		Skin.vital(g, cx, cy, 128 + tier * 32, hp ? 0 : 32, 32, 32, 1);
		if (k > 0) Skin.vital(g, cx, cy, 128 + 6 * 32, 0, 32, 32, k);
	}

	/** Classic row of ten hearts or drops, 14 pixels apart. */
	private static void hearts(GuiGraphicsExtractor g, int ox, int oy, int tier, float part, float k, boolean hp) {
		int v = hp ? 64 : 84;
		for (int i = 0; i < 10; i++) {
			float f = Math.clamp(part * 10 - i, 0f, 1f);
			int x = ox + 2 + i * 14, y = oy + 4, w = 2 * Math.round(f * 9);
			Skin.vital(g, x, y, 128 + 6 * 20, v, 18, 18, 1);
			if (f <= 0) continue;
			Skin.vital(g, x, y, 128 + tier * 20, v, w, 18, 1);
			Skin.vital(g, x, y, 128 + 7 * 20, v, w, 18, k);
		}
	}

	static int mix(int a, int b, float k) {
		int r = 0;
		for (int s = 0; s <= 16; s += 8) r |= Math.round(((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
		return r;
	}
}
