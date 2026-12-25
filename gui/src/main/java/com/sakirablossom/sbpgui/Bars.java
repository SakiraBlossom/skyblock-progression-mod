package com.sakirablossom.sbpgui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws the health and mana bars pixel by pixel (own art, no texture files). A bar is 26 high; its width follows the length setting. */
public final class Bars {
	public static final int HEIGHT = 26;

	/** Bar length: ten segments of this many pixels. */
	public enum Length {
		SHORT("Short", 11), NORMAL("Normal", 16), LONG("Long", 21);
		public final String label;
		final int seg;
		Length(String label, int seg) { this.label = label; this.seg = seg; }
		public Length next() { return values()[(ordinal() + 1) % values().length]; }
	}

	/** Segment size that still fits into the given width. */
	public static int fit(Length l, int room) { return Math.clamp((room - 32) / 10, 11, l.seg); }
	public static int width(int seg) { return 32 + 10 * seg; }
	/** Middle of the filled part, where the number goes. */
	public static int middle(int seg) { return 8 + 5 * seg; }

	public enum Style {
		FRAMED("Framed"), HEARTS("Hearts");
		public final String label;
		Style(String label) { this.label = label; }
		/** Hearts and drops instead of bars. */
		public boolean hearts() { return this != FRAMED; }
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

	private static final int HOLE = 0x140E1A;

	private Bars() {}

	/** How far the low health look is: 0 = healthy, 1 = fully dark red. */
	public static float drain(float part, int fadeStart) {
		float start = fadeStart / 100f;
		return Math.clamp((start - part) / (start * .85f), 0f, 1f);
	}

	/** numberWidth: how wide the number on the bar is, so stars and flames keep that spot free (0 = no number). */
	public static void health(GuiGraphicsExtractor g, int x, int y, int seg, Look look, float part, int fadeStart, int numberWidth) {
		draw(g, x, y, seg, look, ManaLook.DROP, part, drain(part, fadeStart), true, numberWidth);
	}

	public static void mana(GuiGraphicsExtractor g, int x, int y, int seg, ManaLook look, float part, int numberWidth) {
		draw(g, x, y, seg, Look.ROSE, look, part, 0, false, numberWidth);
	}

	private static void draw(GuiGraphicsExtractor g, int ox, int oy, int seg, Look look, ManaLook mana, float part, float k, boolean hp, int numberWidth) {
		part = Math.clamp(part, 0f, 1f);
		int tier = hp ? look.ordinal() : mana.ordinal();

		// dark glass, then the liquid of this level; it empties from the left and slowly flows
		int full = 10 * seg, x0 = ox + 8, x1 = x0 + full, y0 = oy + 8;
		g.fill(x0, y0, x1, y0 + 10, 0xFF000000 | HOLE);
		g.fill(x0, y0 + 7, x1, y0 + 10, 0xFF241A2E);
		int fx = x1 - (part <= 0 ? 0 : Math.max(1, Math.round(full * part))), step = Skin.broken(k);
		float time = System.currentTimeMillis() % 6_400_000 / 160f;
		if (part > 0) {
			Skin.liquid(g, x0, y0, full, tier + (hp ? 0 : 6), -time, 1);
			Skin.cracks(g, fx, x1, y0, step);
			g.fill(x0, y0, fx, y0 + 10, 0xFF000000 | HOLE);
			g.fill(x0, y0 + 7, fx, y0 + 10, 0xFF241A2E);
			if (fx > x0) g.fill(fx, y0, fx + 1, y0 + 10, 0xFFFFFFFF);
		}

		// the liquid runs into the round window at the end, and the heart or drop of this level floats in it
		int all = tier + (hp ? 0 : 6), cy = oy + (hp ? 4 : 3);
		Skin.orb(g, x1, oy + 3, all, full + (int) Math.floor(-time), part <= 0);
		if (hp) Skin.orbCracks(g, x1, oy + 3, 6, step);
		Skin.now().barFrame(g, ox, oy, full);
		Skin.gem(g, x1, cy, all);
		if (hp) Skin.orbCracks(g, x1, cy, tier, step);
	}

	/** A row of ten hearts and a row of ten drops, each in a holder of its own. What you are losing shrinks and fades. */
	static void hearts(GuiGraphicsExtractor g, int x, int y, Look look, float part, ManaLook mana, float manaPart) {
		Skin.now().sockets(g, x, y, look.color, mana.color);
		for (int i = 0; i < 10; i++) one(g, x + 11 + i * 16, y + 4, look.ordinal(), part * 10 - i, i);
		for (int i = 0; i < 10; i++) one(g, x + 11 + i * 16, y + 25, 6 + mana.ordinal(), manaPart * 10 - i, -1);
	}
	/** Both bars as one piece: the mana bar is shorter and hangs from the round window of the health bar. */
	static void both(GuiGraphicsExtractor g, int x, int y, int seg, Look look, float part, int fadeStart, ManaLook mana, float manaPart) {
		int cx = x + 18 + 10 * seg, cy = y + 13;
		Skin.now().joint(g, cx, cy, false);
		health(g, x, y, seg, look, part, fadeStart, 0);
		mana(g, x + 10 * (seg - small(seg)), y + 24, small(seg), mana, manaPart, 0);
		Skin.now().joint(g, cx, cy, true);
	}
	static int small(int seg) { return Math.round(seg * .75f); }

	/**
	 * The slim defense bar (SakiraBlossom's wish, after a picture of such a bar): the bar frame's own top and bottom, a thin strip of steel between
	 * them, the shield at its start and the number on it. The strip shows how much damage the defense takes off: defense / (defense + 100).
	 * It is lit like the liquid of the other bars: a shaded row under the edge, the light row, the base, the dark row.
	 */
	static final int DEFENSE_HIGH = 12;
	static int defensePieces(int seg) { return Math.max(3, Math.min(7, (10 * seg - 16) / 8)); }
	static void defense(GuiGraphicsExtractor g, int x, int y, int pieces, int defense) {
		int w = pieces * 8, filled = Math.max(1, Math.round(w * (defense / (defense + 100f)))), line = ManaVat.line(Skin.now());
		Skin.now().slimFrame(g, x, y, pieces);
		g.fill(x, y + 4, x + w, y + 8, 0xFF000000 | HOLE);
		g.fill(x, y + 4, x + filled, y + 5, 0xFFAEB8C6);
		g.fill(x, y + 5, x + filled, y + 6, 0xFFE6ECF4);
		g.fill(x, y + 6, x + filled, y + 7, 0xFF9AA5B6);
		g.fill(x, y + 7, x + filled, y + 8, 0xFF5A6476);
		g.fill(x - 1, y, x, y + DEFENSE_HIGH, line);
		g.fill(x + w, y, x + w + 1, y + DEFENSE_HIGH, line);
		Skin.shield(g, x - 18, y - 2);
	}

	/** The mana vat hangs under the health bar: how far down its picture starts, and how far it sticks out past the right end of the bar. */
	static final int VAT_DOWN = 25, VAT_MORE = 4;
	/** Where the vat's picture starts when the health bar is drawn at x, y. It hangs under the middle of the round window (half a pixel beside it: the window is an even number of pixels wide, the vat an odd number); its ring starts on the row where the window's frame ends, so the window stays a whole circle. */
	static int vatX(int x, int seg) { return x + 18 + 10 * seg - ManaVat.CX - 1; }
	static int vatY(int y) { return y + VAT_DOWN; }
	/** The health bar with the mana vat dangling from it, in place of a mana bar. */
	static void withVat(GuiGraphicsExtractor g, int x, int y, int seg, Look look, float part, int fadeStart, ManaLook mana, float manaPart) {
		health(g, x, y, seg, look, part, fadeStart, 0);
		ManaVat.draw(g, vatX(x, seg), vatY(y), mana, manaPart);
	}
	/** left: how much of this heart and the ones after it is still there. The heartbeat runs through the row like a wave. */
	private static void one(GuiGraphicsExtractor g, int x, int y, int look, float left, int beat) {
		if (left <= .02f) return;
		int size = left >= .98f ? 1 : 7 - (int) (left * 6);
		long t = beat < 0 ? 999 : Math.floorMod(System.currentTimeMillis() - beat * 90L, 2200L);
		int swell = t < 70 ? 1 : t < 200 ? 2 : t < 290 ? 1 : 0;
		Skin.heart(g, x - 3, y - 3, look, size, swell, left >= .98f ? 1 : .45f + .55f * left);
	}

	static int mix(int a, int b, float k) {
		int r = 0;
		for (int s = 0; s <= 16; s += 8) r |= Math.round(((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
		return r;
	}
}
