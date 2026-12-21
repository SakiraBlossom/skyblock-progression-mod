package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A star with four rounded petals (shape by Sakira). It grows from the center until the next level, with the level inside. */
final class XpStar {
	static final int SIZE = 39;
	private static final int R = 18, MID = SIZE / 2;
	/** For each pixel: how big the star has to be (0..1) to reach it; above 1 = outside. */
	private static final float[][] REACH = reach();

	private XpStar() {}

	/** Is this point (in star radii) inside the star? */
	private static boolean in(double x, double y) { return petal(Math.abs(x), Math.abs(y)) || petal(Math.abs(y), Math.abs(x)); }

	private static boolean petal(double side, double along) {
		double notch = .36, half = .43;
		if (along > 1) return false;
		return side <= (along <= notch ? notch : half * (1 - Math.pow((along - notch) / (1 - notch), 1.7)));
	}

	private static float[][] reach() {
		float[][] s = new float[SIZE][SIZE];
		for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
			double dx = (x - MID) / (R + .4), dy = (y - MID) / (R + .4), lo = 0, hi = 4;
			for (int i = 0; i < 20; i++) { double m = (lo + hi) / 2; if (m > 0 && in(dx / m, dy / m)) hi = m; else lo = m; }
			s[y][x] = (float) hi;
		}
		return s;
	}

	private static boolean inside(int x, int y) { return x >= 0 && y >= 0 && x < SIZE && y < SIZE && REACH[y][x] <= 1; }

	static void draw(GuiGraphicsExtractor g, int ox, int oy, float progress, int level) {
		progress = Math.clamp(progress, 0f, 1f);
		for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; ) {
			int c = color(x, y, progress), e = x + 1;
			while (e < SIZE && color(e, y, progress) == c) e++;
			if (c != 0) g.fill(ox + x, oy + y, ox + e, oy + y + 1, c);
			x = e;
		}
		Minecraft mc = Minecraft.getInstance();
		String t = Integer.toString(level);
		int tx = ox + MID + 1 - mc.font.width(t) / 2, ty = oy + MID - 3;
		for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) if (dx != 0 || dy != 0) g.text(mc.font, t, tx + dx, ty + dy, 0xFF10282D, false);
		g.text(mc.font, t, tx, ty, 0xFFFFFFFF, false);
	}

	private static int color(int x, int y, float progress) {
		boolean near = inside(x - 1, y) && inside(x + 1, y) && inside(x, y - 1) && inside(x, y + 1);
		if (!inside(x, y)) return inside(x - 1, y) || inside(x + 1, y) || inside(x, y - 1) || inside(x, y + 1) ? 0xFF10282D : 0;
		if (!near) return 0xFF000000 | Bars.mix(0x4C9298, 0xE6F9A8, progress);
		float r = REACH[y][x];
		if (progress <= 0 || r > progress) return 0xE61C1622;
		if (progress < 1 && r > progress - .07f) return 0xFFF4FFD0;                       // bright growing edge
		int dx = x - MID, dy = y - MID;
		boolean light = Math.abs(dy) > Math.abs(dx) ? dx < 0 : dy < 0;                     // each petal has a light and a dark half
		return light ? 0xFFA6E65A : 0xFF78BE38;
	}
}
