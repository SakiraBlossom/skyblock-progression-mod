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
		HEARTS("Hearts", 0, 0, 0),
		BLOSSOM("Blossom", 0x4A2C2A, 0x8A5A43, 0xB98563),
		CRYSTAL("Crystal", 0x123640, 0x5FA9B5, 0xC9F3F0),
		GOLD("Gold", 0x4B2D16, 0xD9992F, 0xFFE08A);
		public final String label;
		final int dark, mid, light;
		Style(String label, int dark, int mid, int light) { this.label = label; this.dark = dark; this.mid = mid; this.light = light; }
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

	private static final int[] GALAXY = {0x2F6BE8, 0x3F55E0, 0x5148D8, 0x673FD2, 0x7E3BCE, 0x9A3CCB, 0xB545C6, 0xC94FB4, 0xB545C6, 0x9A3CCB};
	private static final int BLOOD = 0x8A1420, HOLE = 0x1C1622, WHITE = 0xFFFFFF;
	private static final int[] RAINBOW = {0xE8435A, 0xF0782A, 0xF2BD2E, 0x8FCE4A, 0x3FC28A, 0x38BCD0, 0x3F8DF0, 0x7A6BF0, 0xB85FE0, 0xF06AB0};
	private static final int[][] CRACK_CAP = {{9, 6}, {9, 7}, {8, 8}, {7, 9}, {8, 10}, {9, 11}, {8, 12}, {8, 13}};
	private static final int[][] CRACK_HEART = {{4, 1}, {3, 2}, {4, 3}, {3, 4}, {4, 5}};
	private static final String[] HEART = {".aa..aa.", "acaaaaab", "aaaaaaab", "aaaaaaab", ".aaaaab.", "..aaab..", "...ab..."};
	private static final String[] DROP = {"...a....", "...aa...", "..caab..", ".caaaab.", ".caaaab.", ".aaaaab.", "..aabb.."};
	private static final String[] CAP_HEART = {"aaa..aaa.", "aaaaaaaaa", "aaaaaaaaa", "aaaaaaaaa", "aaaaaaaaa", ".aaaaaaa.", "..aaaaa..", "...aaa...", "....a...."};
	private static final String[] CAP_DROP = {"....a....", "....aa...", "...aaa...", "...aaaa..", "..aaaaa..", ".aaaaaab.", ".caaaaab.", ".caaaaab.", ".aaaaabb.", "..aabbb.."};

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
		int base = hp ? mix(look.color, BLOOD, k) : mana.color;
		int shine = mix(WHITE, BLOOD, k);
		int[] rainbow = hp ? look == Look.PRISMATIC ? RAINBOW : null : mana == ManaLook.COSMIC ? GALAXY : null;
		int tier = hp ? look.ordinal() : mana.ordinal();
		if (st == Style.HEARTS) { hearts(g, ox + width(seg) - 140, oy, tier, part, k, hp, base, shine, rainbow); return; }

		// frame
		int full = 10 * seg, x0 = 8, x1 = x0 + full, y0 = hp ? 5 : 6, y1 = hp ? 15 : 14, h = y1 - y0;
		px(g, ox, oy, x0 - 3, y0 - 3, full + 6, h + 6, st.dark);
		px(g, ox, oy, x0 - 2, y0 - 2, full + 4, h + 4, st.mid);
		px(g, ox, oy, x0 - 2, y0 - 2, full + 4, 1, st.light);
		px(g, ox, oy, x0, y0, full, h, HOLE);

		// fill: ten segments, emptying from the left
		int fx = x1 - (part <= 0 ? 0 : Math.max(1, Math.round(full * part)));
		for (int i = 0; i < 10; i++) {
			int a = Math.max(fx, x1 - (i + 1) * seg), w = x1 - i * seg - a;
			if (w <= 0) continue;
			int c = rainbow != null ? mix(rainbow[i], BLOOD, k) : base;
			px(g, ox, oy, a, y0, w, h, c);
			px(g, ox, oy, a, y0 + 1, w, 2, mix(c, WHITE, .45f));
			px(g, ox, oy, a, y1 - 2, w, 2, mix(c, 0, .32f));
		}
		for (int i = 1; i < 10; i++) {
			int x = x0 + i * seg;
			px(g, ox, oy, x, y0, 1, h, x > fx ? mix(rainbow != null ? mix(rainbow[9 - i], BLOOD, k) : base, 0, .32f) : 0x33283C);
		}
		if (fx < x1) px(g, ox, oy, fx, y0, 1, h, WHITE);
		for (int i = 0; i < 10; i++) {
			int x = x1 - (i + 1) * seg + (seg - 5) / 2;
			boolean underNumber = numberWidth > 0 && x + 5 > middle(seg) - numberWidth / 2 - 2 && x < middle(seg) + numberWidth / 2 + 2;
			if (x <= fx || underNumber) continue;
			if (hp) pattern(g, ox, oy, look, x, y0, y1, k, shine);
			else manaPattern(g, ox + x, oy + y0, mana, i);
		}

		// decoration
		switch (st) {
			case BLOSSOM -> {
				for (int p : new int[]{22, 58, 92}) { int x = spot(p, seg); px(g, ox, oy, x, y1 + 2, 7, 1, 0x6FBF62); px(g, ox, oy, x + 2, y1 + 3, 3, 1, 0x4F9A50); }
				flower(g, ox + 3, oy + 1); flower(g, ox + spot(44, seg), oy); flower(g, ox + spot(80, seg), oy + y1);
			}
			case CRYSTAL -> {
				px(g, ox, oy, x0 - 5, y0 - 3, 2, h + 6, st.mid); px(g, ox, oy, x0 - 7, y0 - 1, 2, h + 2, st.mid);
				px(g, ox, oy, x0 - 8, y0 + 2, 1, h - 4, st.mid); px(g, ox, oy, x0 - 5, y0, 2, h, st.light);
				for (int p : new int[]{36, 72}) { int x = spot(p, seg); px(g, ox, oy, x, y0 - 4, 7, 1, st.light); px(g, ox, oy, x + 1, y0 - 5, 5, 1, st.light); }
			}
			case GOLD -> {
				px(g, ox, oy, x0 - 6, y0 - 3, 3, h + 6, st.mid); px(g, ox, oy, x0 - 8, y0 - 1, 2, h + 2, st.mid); px(g, ox, oy, x0 - 6, y0 + 1, 2, h - 2, st.light);
				for (int p : new int[]{30, 62, 94}) { int x = spot(p, seg); px(g, ox, oy, x, y0 - 4, 4, 2, st.light); px(g, ox, oy, x, y1 + 2, 4, 2, st.mid); }
			}
			default -> {}
		}
		cap(g, ox + x1 + 2, oy, st, tier, base, k, hp);
	}

	/** Decorations keep their place when the bar gets longer. */
	private static int spot(int x, int seg) { return 8 + (x - 8) * seg / 11; }

	/** The round end piece with the heart or drop. */
	private static void cap(GuiGraphicsExtractor g, int x, int y, Style st, int tier, int base, float k, boolean hp) {
		px(g, x, y, 3, 0, 12, 20, st.dark); px(g, x, y, 1, 1, 16, 18, st.dark); px(g, x, y, -1, 3, 20, 14, st.dark);
		px(g, x, y, 4, 1, 10, 18, st.mid); px(g, x, y, 2, 2, 14, 16, st.mid); px(g, x, y, 0, 4, 18, 12, st.mid);
		px(g, x, y, 4, 1, 10, 1, st.light); px(g, x, y, 2, 2, 2, 1, st.light);
		px(g, x, y, 4, 3, 10, 14, HOLE); px(g, x, y, 3, 4, 12, 12, HOLE); px(g, x, y, 2, 5, 14, 10, HOLE);
		if (hp) capHeart(g, x, y, base, k);
		else sprite(g, x + 5, y + 4, CAP_DROP, 0, 9, base);
		if (tier >= 3) { int c = mix(WHITE, HOLE, k); px(g, x, y, 13, 3, 1, 4, c); px(g, x, y, 12, 4, 3, 1, c); }
		if (tier >= 4) {
			int c = mix(hp ? 0xFFE08A : 0xD8E6FF, st.mid, k);   // gold crown for health, silver for mana
			px(g, x, y, 5, 2, 8, 1, c); px(g, x, y, 5, 0, 1, 2, c); px(g, x, y, 12, 0, 1, 2, c); px(g, x, y, 8, 0, 2, 2, c); px(g, x, y, 6, 1, 1, 1, c); px(g, x, y, 11, 1, 1, 1, c);
		}
	}

	private static void capHeart(GuiGraphicsExtractor g, int x, int y, int base, float k) {
		sprite(g, x + 5, y + 6, CAP_HEART, 0, 9, base);
		px(g, x, y, 6, 7, 2, 2, mix(base, WHITE, .45f));
		int d = mix(base, 0, .32f);
		px(g, x, y, 13, 7, 1, 4, d); px(g, x, y, 12, 11, 1, 1, d); px(g, x, y, 11, 12, 1, 1, d); px(g, x, y, 10, 13, 1, 1, d);
		int n = (int) Math.ceil(k * CRACK_CAP.length);
		for (int i = 0; i < n; i++) px(g, x, y, CRACK_CAP[i][0], CRACK_CAP[i][1] + 1, k > .7f && i < 6 ? 2 : 1, 1, HOLE);
	}

	/** Small pictures inside the mana bar: waves, snowflakes, moons, lightning and stars. The bar is 8 pixels high. */
	private static void manaPattern(GuiGraphicsExtractor g, int x, int y, ManaLook look, int i) {
		switch (look) {
			case TIDE -> { int c = 0xBFF6F2; px(g, x, y, 0, 4, 1, 1, c); px(g, x, y, 1, 3, 2, 1, c); px(g, x, y, 3, 4, 1, 1, c); px(g, x, y, 4, 5, 2, 1, c); }
			case FROST -> { px(g, x, y, 2, 2, 1, 5, WHITE); px(g, x, y, 0, 4, 5, 1, WHITE); px(g, x, y, 1, 3, 1, 1, WHITE); px(g, x, y, 3, 3, 1, 1, WHITE); px(g, x, y, 1, 5, 1, 1, WHITE); px(g, x, y, 3, 5, 1, 1, WHITE); }
			case MOONLIGHT -> {
				int c = 0xFFF3C4;
				if (i % 2 == 0) { px(g, x, y, 1, 2, 2, 1, c); px(g, x, y, 0, 3, 2, 3, c); px(g, x, y, 1, 6, 2, 1, c); px(g, x, y, 3, 5, 1, 1, c); }
				else { px(g, x, y, 1, 3, 1, 1, WHITE); px(g, x, y, 3, 5, 1, 1, 0xC9D0FF); }
			}
			case STORM -> { int c = 0xFFE96B; px(g, x, y, 2, 1, 2, 1, c); px(g, x, y, 1, 2, 2, 1, c); px(g, x, y, 0, 3, 4, 1, c); px(g, x, y, 2, 4, 1, 1, c); px(g, x, y, 1, 5, 1, 1, c); px(g, x, y, 0, 6, 1, 1, c); }
			case COSMIC -> {
				if (i % 2 == 0) { px(g, x, y, 2, 2, 1, 5, WHITE); px(g, x, y, 0, 4, 5, 1, WHITE); }
				else { px(g, x, y, 0, 3, 1, 1, 0xFFD6F2); px(g, x, y, 3, 2, 1, 1, WHITE); px(g, x, y, 2, 5, 1, 1, 0xBFE0FF); px(g, x, y, 4, 5, 1, 1, WHITE); }
			}
			default -> {}
		}
	}

	private static void pattern(GuiGraphicsExtractor g, int ox, int oy, Look look, int x, int y0, int y1, float k, int shine) {
		switch (look) {
			case EMBER -> { int c = mix(0xFFD36B, BLOOD, k); px(g, ox, oy, x, y1 - 4, 1, 3, c); px(g, ox, oy, x + 1, y1 - 6, 1, 5, c); px(g, ox, oy, x + 2, y1 - 3, 1, 2, mix(0xFFF1B8, BLOOD, k)); }
			case HONEY -> { px(g, ox, oy, x + 3, y0 + 3, 1, 1, shine); px(g, ox, oy, x + 2, y0 + 4, 1, 2, shine); px(g, ox, oy, x + 1, y0 + 6, 1, 1, shine); }
			case BLOSSOM -> { px(g, ox, oy, x + 1, y0 + 3, 1, 3, shine); px(g, ox, oy, x, y0 + 4, 3, 1, shine); px(g, ox, oy, x + 1, y0 + 4, 1, 1, mix(0xFFE27A, BLOOD, k)); }
			case STARLIGHT, PRISMATIC -> { px(g, ox, oy, x + 2, y0 + 2, 1, 5, shine); px(g, ox, oy, x, y0 + 4, 5, 1, shine); }
			default -> {}
		}
	}

	/** Classic row of ten hearts or drops, 14 pixels apart. */
	private static void hearts(GuiGraphicsExtractor g, int ox, int oy, int tier, float part, float k, boolean hp, int base, int shine, int[] rainbow) {
		for (int i = 0; i < 10; i++) {
			float f = Math.clamp(part * 10 - i, 0f, 1f);
			int x = ox + 2 + i * 14, y = oy + 5, full = (int) Math.ceil(f * 8);
			sprite(g, x, y, hp ? HEART : DROP, 0, 8, 0x4A3F50);
			if (f <= 0) continue;
			sprite(g, x, y, hp ? HEART : DROP, 0, full, rainbow != null ? mix(rainbow[i], BLOOD, k) : base);
			if (hp && f == 1 && tier > 0) px(g, x, y, 2, 2, 2, 1, shine);
			if (f == 1 && tier >= 3 && k < .6f) { px(g, x, y, 7, -1, 1, 3, shine); px(g, x, y, 6, 0, 3, 1, shine); }
			int n = (int) Math.ceil(k * CRACK_HEART.length);
			for (int c = 0; c < n; c++) if (CRACK_HEART[c][0] < full) px(g, x, y, CRACK_HEART[c][0], CRACK_HEART[c][1], 1, 1, 0x2A1018);
		}
	}

	private static void flower(GuiGraphicsExtractor g, int x, int y) {
		int p = 0xFF9EC4;
		px(g, x, y, 1, 0, 2, 2, p); px(g, x, y, 4, 0, 2, 2, p); px(g, x, y, 1, 3, 2, 2, p); px(g, x, y, 4, 3, 2, 2, p); px(g, x, y, 2, 1, 3, 3, p);
		px(g, x, y, 3, 2, 1, 1, 0xFFE27A);
	}

	/** Pixel picture: a = color, b = darker, c = lighter. Equal pixels in a row are drawn as one piece. */
	private static void sprite(GuiGraphicsExtractor g, int x, int y, String[] rows, int from, int to, int color) {
		for (int r = 0; r < rows.length; r++) {
			String s = rows[r];
			for (int c = from; c < Math.min(to, s.length()); ) {
				char ch = s.charAt(c);
				int e = c + 1;
				while (e < Math.min(to, s.length()) && s.charAt(e) == ch) e++;
				if (ch != '.') px(g, x, y, c, r, e - c, 1, ch == 'a' ? color : ch == 'b' ? mix(color, 0, .35f) : mix(color, WHITE, .55f));
				c = e;
			}
		}
	}

	private static void px(GuiGraphicsExtractor g, int ox, int oy, int x, int y, int w, int h, int rgb) {
		g.fill(ox + x, oy + y, ox + x + w, oy + y + h, 0xFF000000 | rgb);
	}

	static int mix(int a, int b, float k) {
		int r = 0;
		for (int s = 0; s <= 16; s += 8) r |= Math.round(((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
		return r;
	}
}
