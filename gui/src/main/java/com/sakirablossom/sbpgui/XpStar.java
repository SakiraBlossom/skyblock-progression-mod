package com.sakirablossom.sbpgui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A four-pointed star that fills from the bottom until the next level, with the level inside. */
final class XpStar {
	static final int SIZE = 39;
	private static final int R = 18, MID = SIZE / 2;
	private static final int OUTSIDE = 0, OUTLINE = 1, RIM = 2, INSIDE = 3;
	private static final int[][] SHAPE = shape();

	private XpStar() {}

	private static boolean in(int x, int y) {
		double a = Math.abs(x - MID) / (R + .5), b = Math.abs(y - MID) / (R + .5);
		return Math.pow(a, .72) + Math.pow(b, .72) <= 1;
	}

	private static int[][] shape() {
		int[][] s = new int[SIZE][SIZE];
		for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
			boolean me = in(x, y), all = in(x - 1, y) && in(x + 1, y) && in(x, y - 1) && in(x, y + 1), any = in(x - 1, y) || in(x + 1, y) || in(x, y - 1) || in(x, y + 1);
			s[y][x] = me ? all ? INSIDE : RIM : any ? OUTLINE : OUTSIDE;
		}
		return s;
	}

	static void draw(GuiGraphicsExtractor g, int ox, int oy, float progress, int level) {
		progress = Math.clamp(progress, 0f, 1f);
		int surface = MID + R - 1 - Math.round(progress * (2 * R - 2));   // rows below this are filled
		for (int y = 0; y < SIZE; y++) {
			boolean full = progress > 0 && y >= surface;
			for (int x = 0; x < SIZE; ) {
				int c = color(x, y, full, full && y == surface && progress < 1), e = x + 1;
				while (e < SIZE && color(e, y, full, full && y == surface && progress < 1) == c) e++;
				if (c != 0) g.fill(ox + x, oy + y, ox + e, oy + y + 1, c);
				x = e;
			}
		}
		Minecraft mc = Minecraft.getInstance();
		String t = Integer.toString(level);
		int tx = ox + MID + 1 - mc.font.width(t) / 2, ty = oy + MID - 3;
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(mc.font, t, tx + d[0], ty + d[1], 0xFF10282D, false);
		g.text(mc.font, t, tx, ty, 0xFFFFFFFF, false);
	}

	private static int color(int x, int y, boolean full, boolean surface) {
		return switch (SHAPE[y][x]) {
			case OUTLINE -> 0xFF10282D;
			case RIM -> full ? 0xFFE6F9A8 : 0xFF4C9298;
			case INSIDE -> !full ? 0xE61C1622 : surface ? 0xFFF4FFD0 : x < MID == y < MID ? 0xFF9BE04E : 0xFF7CC43A;
			default -> 0;
		};
	}
}
